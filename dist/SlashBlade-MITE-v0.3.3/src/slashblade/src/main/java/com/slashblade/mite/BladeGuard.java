package com.slashblade.mite;

import java.util.HashMap;
import java.util.Map;

import org.apache.logging.log4j.LogManager;

import net.minecraft.Damage;
import net.minecraft.DamageSource;
import net.minecraft.EntityPlayer;
import net.minecraft.ItemStack;
import net.minecraft.NBTTagCompound;
import net.minecraft.World;

/**
 * 1.7.10 {@code mods.flammpfeil.slashblade.ability.JustGuard}（见切り）的移植：
 * 拿着拔刀剑连按（或按住）右键时，有一小段“格挡窗口”，窗口内受到近战/投掷物伤害会被整个吃掉，
 * 并接一个约 5 tick 的定身硬直 + 反手连招。
 *
 * <p>原版（1.7.10 JustGuard.java）：
 * <ul>
 *   <li>{@code ItemSlashBlade.onItemRightClick} 第一行 {@code setJustGuardState(player)}：
 *       {@code hurtTicks = min(20, max(0, hurtResistantTime - maxHurtResistantTime/2))}，
 *       然后把 {@code SBChargeStart = worldTime + hurtTicks} 写进玩家 NBT。
 *       右键按住时原版每 4 tick 会再调一次 onItemRightClick，窗口因此一直刷新。</li>
 *   <li>{@code LivingHurtEvent}：玩家正在蓄力、手里是拔刀剑、且
 *       {@code 0 < SBChargeStart && now - SBChargeStart < activeTicks(7)} → 整次伤害取消。</li>
 *   <li>取消后清掉插在身上的箭、速度清零、播放 {@code mob.blaze.hit}、
 *       把连招设成 Saya2（空中 Iai）、加风格点，{@code SBChargeStart} 设成 -5：
 *       接下来 5 tick 由 {@code LivingUpdateEvent} 把玩家钉在原地。</li>
 * </ul>
 *
 * <p>移植差异：
 * <ul>
 *   <li>MITE-ITE 劫持了 {@code itemInUse}（服务端进这个状态会让所有伤害减半），
 *       所以不用 {@code isUsingItem()}，格挡窗口完全由“右键刷新”的时间戳决定。</li>
 *   <li>MITE 的 {@code Entity} 没有 {@code getEntityData()}，状态放同 JVM 静态表、按玩家名索引
 *       （{@link BladeStyle}/{@link BladeCharge} 都是这个做法；单人游戏客户端与服务端共享静态字段）。</li>
 *   <li>只挡“有人负责的攻击 + 投掷物”：坠落、火焰、溺水、饥饿这类没有攻击者的伤害照常吃
 *       （原版会把坠落伤害也挡掉，那对 MITE 太破坏平衡）。</li>
 *   <li><b>不改写 posY</b>：原版硬直期间会把 {@code posY} 钉到 {@code 格挡瞬间的 Y + 0.5} 并
 *       {@code setPositionAndUpdate}，在 MITE 里这会让角色出现莫名其妙的纵向位移
 *       （而且状态一旦没走完 5 tick 就会用上一处旧坐标拽人）。这里只每 tick 清水平/垂直速度，
 *       位置完全交给物理，硬直照样“钉住”，但绝不会瞬移。</li>
 * </ul>
 */
public final class BladeGuard {
    /** 1.7.10 JustGuard.activeTicks：右键后 7 tick 内有效。 */
    public static final int ACTIVE_TICKS = 7;
    /** 1.7.10 JustGuard.interval = -5：格挡成功后硬直 5 tick。 */
    public static final int HOLD_TICKS = 5;

    private static final Map<String, State> STATES = new HashMap<String, State>();

    private static final org.apache.logging.log4j.Logger LOG = LogManager.getLogger("slashblade");

    private BladeGuard() {
    }

    private static final class State {
        /** &gt;0 = 窗口结束时刻；&lt;=0 = 不在窗口内。 */
        long chargeStart;
        /** 硬直结束时刻（世界时间）。用时间戳而不是计数器，中途没跑到也不会留下残值。 */
        long holdUntil;
    }

    private static String key(EntityPlayer player) {
        String name = player.getEntityName();
        return name == null ? "player" : name;
    }

    private static State state(EntityPlayer player) {
        String key = key(player);
        State state = STATES.get(key);
        if (state == null) {
            state = new State();
            STATES.put(key, state);
        }
        return state;
    }

    private static long now(EntityPlayer player) {
        return player == null || player.worldObj == null ? 0L : player.worldObj.getTotalWorldTime();
    }

    /**
     * 右键（以及按住右键时每 4 tick 的重复调用）：刷新格挡窗口。
     *
     * <p>放在 {@code ItemBlade.onItemRightClick} 最前面，早于“正在蓄力就早退”的分支，
     * 否则按住右键时窗口只会在第一下打开。
     */
    public static void press(EntityPlayer player) {
        if (player == null || player.worldObj == null) {
            return;
        }
        State state = state(player);
        long time = now(player);
        if (state.holdUntil > time) {
            // 硬直中不刷新（1.7.10：atJustGuard 为真时 setJustGuardState 直接不动）
            return;
        }
        int hurtTicks = Math.min(20, Math.max(0,
                player.hurtResistantTime - (int) (player.maxHurtResistantTime / 2.0F)));
        state.chargeStart = time + hurtTicks;
    }

    /**
     * 服务端：这一击能不能被格挡。能挡就当场把效果做完并返回 true，调用方直接把伤害丢掉
     * （{@code EntityPlayer.attackEntityFrom} 返回 null 即取消，创造/安全区就是这么做的）。
     */
    public static boolean tryGuard(EntityPlayer player, Damage damage) {
        if (player == null || damage == null) {
            return false;
        }
        World world = player.worldObj;
        if (world == null || world.isRemote) {
            return false;
        }
        ItemStack stack = player.getHeldItemStack();
        if (stack == null || !(stack.getItem() instanceof ItemBlade)) {
            return false;
        }
        DamageSource source = damage.getSource();
        if (source == null) {
            return false;
        }
        // 有攻击者的攻击 / 投掷物才挡；环境伤害（坠落、火焰、溺水…）不挡
        boolean guardable = source.getResponsibleEntity() != null || source.isProjectile();
        if (!guardable) {
            return false;
        }
        if (source.getResponsibleEntity() == null && source.isUnblockable()) {
            return false;
        }
        State state = state(player);
        long time = now(player);
        if (state.holdUntil > time || !(0L < state.chargeStart && time - state.chargeStart < ACTIVE_TICKS)) {
            return false;
        }
        guard(player, stack, state, time);
        return true;
    }

    private static void guard(EntityPlayer player, ItemStack stack, State state, long time) {
        World world = player.worldObj;
        // 无敌 20 tick（原版 UntouchableTime.setUntouchableTime(el, 20)）
        player.hurtResistantTime = player.maxHurtResistantTime;
        // 清掉插在身上的箭
        player.setArrowCountInEntity(-1);
        // 定身：速度清零（位置不动，见类注释里对原版 posY 钉法的取舍）
        player.motionX = 0.0D;
        player.motionY = 0.0D;
        player.motionZ = 0.0D;
        player.fallDistance = 0.0F;
        state.holdUntil = time + HOLD_TICKS;
        state.chargeStart = 0L;
        LOG.info("[guard] " + player.getEntityName() + " blocked " + player.hurtResistantTime
                + " onGround=" + player.onGround + " y=" + player.posY);
        // 连招：地面 Saya2 / 空中 Iai（1.6.2 JustGuard 的写法），松手正好接反手一刀
        NBTTagCompound tag = stack.getTagCompound();
        if (tag != null) {
            BladeCombo.setCombo(tag, player.onGround ? BladeCombo.Seq.Saya2 : BladeCombo.Seq.Iai);
        }
        world.playSoundAtEntity(player, "mob.blaze.hit", 1.0F, 1.0F);
        BladeStyle.setNextAttackType(player, BladeStyle.AttackType.JustGuard);
        BladeStyle.doAttack(player);
    }

    /** 服务端每 tick（{@code ItemBlade.onUpdate} 里调）：硬直期间把玩家的速度清掉。 */
    public static void tickServer(EntityPlayer player) {
        if (player == null || player.worldObj == null || player.worldObj.isRemote) {
            return;
        }
        State state = STATES.get(key(player));
        if (state == null || state.holdUntil <= now(player)) {
            return;
        }
        player.motionX = 0.0D;
        player.motionY = 0.0D;
        player.motionZ = 0.0D;
        player.fallDistance = 0.0F;
    }

    /** 客户端：表现层同样清速度（服务端才是权威）。 */
    public static void tickClient(EntityPlayer player) {
        if (player == null) {
            return;
        }
        State state = STATES.get(key(player));
        if (state == null || state.holdUntil <= now(player)) {
            return;
        }
        player.motionX = 0.0D;
        player.motionY = 0.0D;
        player.motionZ = 0.0D;
    }
}
