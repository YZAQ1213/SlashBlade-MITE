package com.slashblade.mite;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;

import net.minecraft.EntityPlayer;
import net.minecraft.ItemStack;

/**
 * 1.6.2 StylishRankManager（:24-233）的移植：风格等级（D~SSS）、加点冷却、伤害折算。
 *
 * 原版把等级写进玩家 NBT 并用聊天消息同步给客户端画 HUD。MITE 是 1.6.4，既没有
 * Forge 的 getEntityData()，也去掉了聊天框，所以这里用同 JVM 静态表按玩家名保存：
 * 服务端写、客户端 HUD 直接读，单人游戏天然一致（专用服务器上只有服务端有值）。
 */
public final class BladeStyle {
    /** 1.6.2 :79，每一级的点数跨度。 */
    public static final int RANK_RANGE = 100;
    public static final String[] RANK_TEXT = { "D", "C", "B", "A", "S", "SS", "SSS" };
    /** 1.6.2 :173 / 1.7.10 :153，精炼基础值。 */
    public static final float REFINE_BASE = 10.0F;

    /** 1.6.2 :86-88 的冷却常量。 */
    private static final int COOL_INIT = 20;
    private static final int COOL_ADD = 10;
    private static final int COOL_MAX = 30;
    /** 1.6.2 StylishRankRenderer:81，字母常显 20*3 tick。 */
    public static final int TEXT_SHOW_TICKS = 60;
    /** 1.7.10 StylishRankRenderer:107，整块 HUD 只在最后一次加点后 120 tick 内画。 */
    public static final int BAR_SHOW_TICKS = 120;

    /** 1.6.2 AttackTypes（:30-65）：招式带来的风格点数权重。 */
    public enum AttackType {
        None(0.0F),
        Saya1(0.3F),
        Saya2(0.3F),
        Battou(0.5F),
        IaiBattou(-0.5F),
        Kiriage(0.3F),
        Kiriorosi(0.4F),
        Iai(0.3F),
        JumpBattou(0.4F),
        SlashDim(0.6F),
        SlashDimMagic(-0.1F),
        Drive(0.5F),
        Spear(-0.2F),
        QuickDrive(0.2F),
        PhantomSword(0.2F),
        BreakPhantomSword(0.1F),
        JustGuard(1.0F),
        Noutou(-1.5F),
        DestructObject(-0.1F);

        public final float factor;

        AttackType(float factor) {
            this.factor = factor;
        }
    }

    private static final class State {
        int point;
        long lastUpdate;
        AttackType lastType = AttackType.None;
        final long[] cool = new long[AttackType.values().length];
    }

    private static final Map<String, State> STATES = new HashMap<String, State>();

    private BladeStyle() {
    }

    private static State state(EntityPlayer player) {
        String name = player.getEntityName();
        if (name == null) {
            name = "player";
        }
        State state = STATES.get(name);
        if (state == null) {
            state = new State();
            STATES.put(name, state);
        }
        return state;
    }

    /* ----------------------------------------------------------------- 等级 */

    /** 1.6.2 :98-115：读点数并按“最后一次加点后的 tick 差”实时衰减。 */
    public static int rankPoint(EntityPlayer player) {
        if (player == null) {
            return 0;
        }
        State state = state(player);
        long now = player.worldObj.getTotalWorldTime();
        int point = state.point;
        long decay = Math.max(0L, now - state.lastUpdate);
        if (decay < RANK_RANGE * 2) {
            point -= (int) decay;
        } else {
            point = 0;
        }
        return Math.max(0, point);
    }

    /** 1.6.2 :126-137：rank = ceil(point / 100)，夹在 0..7。 */
    public static int rank(EntityPlayer player) {
        return rankOf(rankPoint(player));
    }

    public static int rankOf(int point) {
        int rank = (int) Math.ceil(point / (float) RANK_RANGE);
        return Math.max(0, Math.min(RANK_TEXT.length, rank));
    }

    public static String rankText(int rank) {
        return rank <= 0 ? "" : RANK_TEXT[Math.min(rank - 1, RANK_TEXT.length - 1)];
    }

    /** 1.6.2 :117-124：本级进度 0..1，给 HUD 的进度条用。 */
    public static float progress(EntityPlayer player) {
        return (rankPoint(player) % RANK_RANGE) / (float) RANK_RANGE;
    }

    /** 1.7.10 StylishRankRenderer:99-101：加过点后 60 tick 内显示等级字母。 */
    public static boolean showRankText(EntityPlayer player) {
        return recentlyActive(player, TEXT_SHOW_TICKS);
    }

    /**
     * 1.7.10 StylishRankRenderer:107：整块 HUD（字母 + 进度条）只在最后一次加点后
     * 120 tick（6 秒）内显示，之后再打架才重新出现——否则会像没有源头的幽灵 UI 一样常驻。
     */
    public static boolean showRankBar(EntityPlayer player) {
        return recentlyActive(player, BAR_SHOW_TICKS);
    }

    private static boolean recentlyActive(EntityPlayer player, int window) {
        if (player == null) {
            return false;
        }
        State state = player.getEntityName() == null ? null : STATES.get(player.getEntityName());
        if (state == null || state.lastUpdate <= 0L) {
            return false;
        }
        long now = player.worldObj.getTotalWorldTime();
        return rank(player) > 0 && now < state.lastUpdate + window;
    }

    /* ----------------------------------------------------------- 加点与减点 */

    /** 招式命中前记录“这一刀算哪种招式”（1.6.2 :146-149）。 */
    public static void setNextAttackType(EntityPlayer player, AttackType type) {
        if (player == null || type == null) {
            return;
        }
        state(player).lastType = type;
    }

    public static AttackType lastAttackType(EntityPlayer player) {
        return player == null ? AttackType.None : state(player).lastType;
    }

    /** 1.6.2 :151-158：命中后按记录的类型加点（由 ItemBlade.hitEntity 转进来）。 */
    public static void doAttack(EntityPlayer player) {
        if (player == null) {
            return;
        }
        addRankPoint(player, state(player).lastType);
    }

    /** 1.6.2 :160-194：冷却衰减。服务端权威，客户端直接返回，避免两份状态互相覆盖。 */
    private static void addRankPoint(EntityPlayer player, AttackType type) {
        if (player == null || type == null || player.worldObj.isRemote) {
            return;
        }
        State state = state(player);
        int value = (int) (RANK_RANGE * type.factor);
        if (value == 0) {
            return;
        }
        if (value < 0) {
            value = Math.abs(value);
        } else {
            int index = type.ordinal();
            long now = player.worldObj.getTotalWorldTime();
            long last = state.cool[index];
            if (last < now) {
                state.cool[index] = now + COOL_INIT;
            } else if ((last - now) < COOL_INIT) {
                value /= 2;
                state.cool[index] = Math.min(now + COOL_MAX, last + COOL_ADD);
            } else {
                value = 1;
                state.cool[index] = now + COOL_MAX;
            }
        }
        int total = rankPoint(player) + value;
        total = Math.max(0, Math.min(RANK_TEXT.length * RANK_RANGE, total));
        state.point = total;
        state.lastUpdate = player.worldObj.getTotalWorldTime();
    }

    /** 1.6.2 :235-251：玩家受伤扣半级进度。 */
    public static void onHurt(EntityPlayer player) {
        if (player == null || player.worldObj.isRemote) {
            return;
        }
        State state = state(player);
        state.lastUpdate = Math.max(0L, state.lastUpdate - RANK_RANGE / 2);
        state.point = Math.max(0, state.point);
    }

    /* --------------------------------------------------------------- 伤害 */

    /**
     * 1.6.2 :863-899 updateAttackAmplifier 的总伤害：
     *   rank&lt;3 / 折断 / 封印 → 恒 2 点；
     *   SSS（rank 7）或 S 以上且已「修罗」→ base + min(1 + 等级加成, 精炼基础 + 修补次数)。
     * 其余情况就是刀本身的面板伤害。
     */
    public static float weaponDamage(EntityPlayer player, ItemStack stack, float baseDamage) {
        EnumSet<BladeSwordType> types = BladeSwordType.of(stack);
        int rank = rank(player);
        // 折断/封印：1.7.10 的折断刀只造成固定 1 点伤害（用户要求：伤害降低至 1）
        if (types.contains(BladeSwordType.Broken) || types.contains(BladeSwordType.Sealed)) {
            return 1.0F;
        }
        if (rank < 3) {
            return 2.0F;
        }
        if (rank >= 7 || (rank >= 5 && types.contains(BladeSwordType.FiercerEdge))) {
            float level = player.getExperienceLevel();
            float bonus = 1.0F + (level < 15.0F ? level * 0.5F
                    : level < 30.0F ? 3.0F + level * 0.45F
                    : 7.0F + 0.4F * level);
            float max = REFINE_BASE + BladeSwordType.intTag(stack, BladeSwordType.KEY_REPAIR_COUNT);
            return baseDamage + Math.min(bonus, max);
        }
        return baseDamage;
    }

    /**
     * 1.6.2 :1038-1082：鞘打（Saya）的固定伤害，不走武器面板。
     * MITE 没有 Forge 的 EnumToolMaterial.STONE.getDamageVsEntity()（=1），这里直接写 1。
     */
    public static float sayaDamage(EntityPlayer player, ItemStack stack, float targetHealth) {
        EnumSet<BladeSwordType> types = BladeSwordType.of(stack);
        int rank = rank(player);
        float attack = 2.0F;
        if (rank >= 3 && !types.contains(BladeSwordType.Broken)) {
            attack = 4.0F + 1.0F;
            if (types.contains(BladeSwordType.FiercerEdge)) {
                float base = ((ItemBlade) stack.getItem()).getBladeBaseDamage();
                attack += Math.max(0.0F, weaponDamage(player, stack, base) - base) * 0.5F;
            }
        }
        return Math.max(0.0F, Math.min(attack, targetHealth - 1.0F));
    }
}