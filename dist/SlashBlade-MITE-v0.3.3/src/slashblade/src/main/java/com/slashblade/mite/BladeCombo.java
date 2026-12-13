package com.slashblade.mite;

import java.util.List;

import com.slashblade.mite.entity.EntityDrive;

import net.minecraft.AxisAlignedBB;
import net.minecraft.Damage;
import net.minecraft.DamageSource;
import net.minecraft.Enchantment;
import net.minecraft.EnchantmentHelper;
import net.minecraft.Entity;
import net.minecraft.EntityLivingBase;
import net.minecraft.EntityPlayer;
import net.minecraft.GameSettings;
import net.minecraft.ItemStack;
import net.minecraft.KeyBinding;
import net.minecraft.Minecraft;
import net.minecraft.MathHelper;
import net.minecraft.NBTTagCompound;
import net.minecraft.Vec3;
import net.minecraft.World;

/**
 * 拔刀剑的连招 / 收刀系统，逐行移植自 Flammpfeil SlashBlade：
 *   招式表、NBT 键、连招分支来自 1.7.10 ItemSlashBlade.java（:151-282、:747-882、:1110-1200、:1446-1520）；
 *   自动收刀复位来自 1.6.2 ItemSlashBlade.java（:1103-1163）。
 *
 * 原版用 NBT 记录“当前招式”，渲染器读 NBT + swingProgress 播放，
 * 所以动作不是靠计时器硬播的——这点必须照抄，否则会出现“一直播放”的问题。
 */
public final class BladeCombo {
    /* ---- 1.7.10 的 NBT 键名（保持一致，方便对照） ---- */
    public static final String KEY_COMBO = "comboSeq";
    public static final String KEY_LAST_ACTION = "lastActionTime";
    public static final String KEY_ON_CLICK = "onClick";
    public static final String KEY_CHARGED = "isCharged";
    /** 1.7.10 "onJumpAttacked"：这一跳里已经借过一次力，落地后复位。 */
    public static final String KEY_ON_JUMP_ATTACKED = "onJumpAttacked";
    /** 1.7.10 :281 / :282 */
    public static final int REQUIRED_CHARGE_TICK = 15;
    public static final int COMBO_INTERVAL = 4;

    /** 1.7.10 ItemSlashBlade.ComboSequence（useScabbard, swingAmplitude, swingDirection, isCharged, comboResetTicks）。 */
    public enum Seq {
        None(true, 0.0F, 0.0F, false, 0),
        Saya1(true, 200.0F, 5.0F, false, 20),
        Saya2(true, -200.0F, 5.0F, false, 20),
        Battou(false, 240.0F, 0.0F, false, 12),
        Noutou(false, -210.0F, 10.0F, false, 5),
        Kiriage(false, 260.0F, 70.0F, false, 20),
        Kiriorosi(false, -260.0F, 90.0F, false, 12),
        SlashDim(false, -220.0F, 10.0F, true, 8),
        Iai(false, 240.0F, 0.0F, false, 20),
        HiraTuki(false, 180.0F, 180.0F, false, 20),
        SlashEdge(false, 240.0F, 20.0F, false, 12),
        ReturnEdge(false, 250.0F, -160.0F, false, 12),
        SIai(false, 240.0F, 0.0F, false, 12),
        SSlashEdge(false, 240.0F, 20.0F, false, 25),
        SReturnEdge(false, 250.0F, -160.0F, false, 25),
        SSlashBlade(false, 200.0F, -315.0F, false, 25),
        AerialRave(false, 240.0F, 20.0F, false, 25),
        ASlashEdge(false, 240.0F, 20.0F, false, 25),
        AKiriorosi(false, 200.0F, -240.0F, false, 25),
        AKiriorosiB(false, 200.0F, -280.0F, false, 25),
        AKiriage(false, 240.0F, -70.0F, false, 12),
        AKiriorosiFinish(false, 200.0F, -270.0F, false, 25),
        RapidSlash(false, 600.0F, -380.0F, false, 12),
        RapidSlashEnd(false, 240.0F, 20.0F, false, 12),
        RisingStar(false, 250.0F, -160.0F, false, 12),
        HelmBraker(false, 200.0F, -270.0F, false, 25),
        Calibur(false, 600.0F, -380.0F, false, 25);

        public final boolean useScabbard;
        public final float swingAmplitude;
        public final float swingDirection;
        public final boolean isCharged;
        public final int comboResetTicks;

        Seq(boolean useScabbard, float swingAmplitude, float swingDirection, boolean isCharged, int comboResetTicks) {
            this.useScabbard = useScabbard;
            this.swingAmplitude = swingAmplitude;
            this.swingDirection = swingDirection;
            this.isCharged = isCharged;
            this.comboResetTicks = comboResetTicks;
        }

        private static final Seq[] ALL = values();

        public static Seq get(int ordinal) {
            return ordinal >= 0 && ordinal < ALL.length ? ALL[ordinal] : None;
        }
    }

    /** 调试：-Dslashblade.debug=1 时把每次招式推进打到日志里。 */
    private static final boolean DEBUG = System.getProperty("slashblade.debug") != null;

    private static void log(String message) {
        if (DEBUG) {
            System.out.println("[slashblade] " + message);
        }
    }

    /**
     * 右键按住时原版每 4 tick 会自动再调一次 onItemRightClick，连招会一直往前推。
     * 原版靠“松开再按”来节流，这里用一个 armed 标记：按下时消费掉，等鼠标键真正
     * 松开（每 tick 轮询一次）才重新允许下一次右键。
     */
    private static boolean rightArmedClient = true;
    private static boolean rightArmedServer = true;

    private static boolean mouseDown1() {
        try {
            return org.lwjgl.input.Mouse.isButtonDown(1);
        } catch (Throwable t) {
            // 专用服务器上没有 LWJGL：当作“始终松开”，退回原来的每按一次触发一次
            return false;
        }
    }

    private static boolean armed(boolean client) {
        return client ? rightArmedClient : rightArmedServer;
    }

    private static void setArmed(boolean client, boolean value) {
        if (client) {
            rightArmedClient = value;
        } else {
            rightArmedServer = value;
        }
    }

    /** 客户端与服务端在同一 JVM 里共享静态字段，所以按侧分别轮询，一次点击两边各消费一份。 */
    private static void pollMouse(boolean client) {
        if (!armed(client) && !mouseDown1()) {
            setArmed(client, true);
        }
    }

    /* --------------------------------------------------------- 移动键采样 */

    /**
     * 1.7.10 用 MessageMoveCommandState 网络包把 WASD/潜行同步给服务端，连招表靠它分流
     * （前+潜行→居合斩、后+潜行→上挑、空中后+潜行→Calibur…）。MITE 没有这套包系统，
     * 但单人游戏里客户端和服务端同进程，直接采客户端键盘、服务端读静态字段即可。
     */
    public static final int MCS_FORWARD = 1;
    public static final int MCS_BACK = 2;
    public static final int MCS_LEFT = 4;
    public static final int MCS_RIGHT = 8;
    public static final int MCS_SNEAK = 0x10;
    /** 1.7.10 :762，按下“后+潜行”后 7 tick 内还算数。 */
    private static final int TYPE_AHEAD_BUFFER = 7;

    private static int mcs = 0;
    private static long mcsForwardLast = -1000L;
    private static long mcsBackLast = -1000L;

    public static int mcs() {
        return mcs;
    }

    static void sampleInput(EntityPlayer player) {
        if (player == null || !player.worldObj.isRemote) {
            return;
        }
        int state = 0;
        try {
            Minecraft mc = Minecraft.getMinecraft();
            if (mc != null && mc.gameSettings != null) {
                GameSettings g = mc.gameSettings;
                if (isKeyDown(g.keyBindForward)) {
                    state |= MCS_FORWARD;
                }
                if (isKeyDown(g.keyBindBack)) {
                    state |= MCS_BACK;
                }
                if (isKeyDown(g.keyBindLeft)) {
                    state |= MCS_LEFT;
                }
                if (isKeyDown(g.keyBindRight)) {
                    state |= MCS_RIGHT;
                }
            }
        } catch (Throwable ignored) {
            // 没有 LWJGL（专用服务器）就当作没按键
        }
        if (player.isSneaking()) {
            state |= MCS_SNEAK;
        }
        long now = player.worldObj.getTotalWorldTime();
        if ((state & (MCS_FORWARD | MCS_SNEAK)) == (MCS_FORWARD | MCS_SNEAK)) {
            mcsForwardLast = now;
        }
        if ((state & (MCS_BACK | MCS_SNEAK)) == (MCS_BACK | MCS_SNEAK)) {
            mcsBackLast = now;
        }
        if (state != mcs) {
            log("mcs " + state + " (forward=" + mcsForwardLast + " back=" + mcsBackLast + " now=" + now + ")");
        }
        mcs = state;
    }

    private static boolean isKeyDown(KeyBinding binding) {
        if (binding == null) {
            return false;
        }
        return binding.isPressed() || (binding.keyCode >= 0 && org.lwjgl.input.Keyboard.isKeyDown(binding.keyCode));
    }

    private BladeCombo() {
    }

    /* ------------------------------------------------------------------ NBT */

    private static NBTTagCompound tag(ItemStack stack, boolean create) {
        if (stack == null) {
            return null;
        }
        NBTTagCompound t = stack.getTagCompound();
        if (t == null && create) {
            t = new NBTTagCompound();
            stack.setTagCompound(t);
        }
        return t;
    }

    public static Seq getCombo(ItemStack stack) {
        NBTTagCompound t = tag(stack, false);
        return t == null ? Seq.None : Seq.get(t.getInteger(KEY_COMBO));
    }

    public static Seq getCombo(NBTTagCompound t) {
        return t == null ? Seq.None : Seq.get(t.getInteger(KEY_COMBO));
    }

    public static void setCombo(NBTTagCompound t, Seq seq) {
        if (t == null) {
            return;
        }
        t.setInteger(KEY_COMBO, seq.ordinal());
        if (seq == Seq.None) {
            t.setBoolean(KEY_CHARGED, false);
        }
    }

    private static boolean onClick(NBTTagCompound t) {
        return t != null && t.getBoolean(KEY_ON_CLICK);
    }

    private static void setOnClick(NBTTagCompound t, boolean value) {
        if (t != null) {
            t.setBoolean(KEY_ON_CLICK, value);
        }
    }

    /* --------------------------------------------------------------- 连招表 */

    /**
     * 1.7.10 getNextComboSeq（:747-882）。rank / MCS 相关分支在 MITE 里没有对应系统，按其 fallback 处理。
     */
    /** 创造模式飞行时 onGround 恒为 false，此时应该走地面连招而不是空中连招。 */
    private static boolean airborne(EntityPlayer player) {
        if (player.onGround) {
            return false;
        }
        return player.capabilities == null || !player.capabilities.isFlying;
    }

    private static long lastAction(NBTTagCompound t) {
        return t == null ? 0L : t.getLong(KEY_LAST_ACTION);
    }

    /** 1.7.10 :730-745 的 AerialRave 招式映射表。 */
    private static Seq aerialRave(Seq current) {
        switch (current) {
            case Iai:
                return Seq.Battou;
            case AerialRave:
                return Seq.ASlashEdge;
            case ASlashEdge:
                return Seq.AKiriorosi;
            case AKiriorosi:
                return Seq.Battou;
            case AKiriorosiB:
                return Seq.AKiriage;
            case AKiriage:
                return Seq.AKiriorosiFinish;
            default:
                return null;
        }
    }

    /** 1.7.10 getNextComboSeq（:747-882）：完整分支，含移动键（MCS）与风格等级（rank）门槛。 */
    static Seq next(NBTTagCompound t, Seq current, boolean rightClick, EntityPlayer player) {
        ItemStack held = player.getHeldItemStack();
        if (held != null && BladeSwordType.of(held).contains(BladeSwordType.NoScabbard)) {
            // 无鞘刀收在鞘里，打不出连招（1.7.10 :751-752）
            return Seq.None;
        }
        long now = player.worldObj.getTotalWorldTime();

        if (airborne(player)) {
            int dash = MCS_FORWARD | MCS_SNEAK;
            if ((now - mcsBackLast) <= TYPE_AHEAD_BUFFER
                    && (mcs & dash) == dash
                    && current != Seq.Calibur
                    && (t == null || !t.getBoolean(KEY_ON_JUMP_ATTACKED))) {
                // 先“后+潜行”缓冲，再切“前+潜行”→ 空中 Calibur（1.7.10 :764-770）
                if (t != null) {
                    t.setBoolean(KEY_ON_JUMP_ATTACKED, true);
                }
                return Seq.Calibur;
            }
            if ((mcs & dash) == dash && current != Seq.HelmBraker) {
                return Seq.HelmBraker;
            }
            if (current == Seq.AKiriorosi && 7L < now - lastAction(t)) {
                current = Seq.AKiriorosiB;
            }
            Seq mapped = aerialRave(current);
            if (mapped != null) {
                return mapped;
            }
            return rightClick ? Seq.ASlashEdge : Seq.Iai;
        }

        if (rightClick) {
            int rapid = MCS_FORWARD | MCS_SNEAK;
            int upper = MCS_BACK | MCS_SNEAK;
            if ((mcs & rapid) == rapid && current != Seq.RapidSlash && current != Seq.RapidSlashEnd) {
                return Seq.RapidSlash;
            }
            if ((mcs & upper) == upper && current != Seq.Kiriage) {
                return Seq.Kiriage;
            }
            switch (current) {
                case RapidSlash:
                    return Seq.RapidSlashEnd;
                case Saya1:
                    return Seq.Saya2;
                case Saya2: {
                    // 1.7.10 :832-842：S 级以上且按得快才会出 SIai（居合）
                    int rank = BladeStyle.rank(player);
                    if (rank < 5 || (Seq.Saya2.comboResetTicks * 0.4) < (now - lastAction(t))) {
                        return Seq.Battou;
                    }
                    return Seq.SIai;
                }
                case Kiriage:
                    return (mcs & MCS_SNEAK) != 0 ? Seq.Saya1 : Seq.Kiriorosi;
                case SIai:
                    return Seq.SSlashEdge;
                case SSlashEdge:
                    return Seq.SReturnEdge;
                case SReturnEdge:
                    return Seq.SSlashBlade;
                default:
                    return Seq.Saya1;
            }
        }
        return current == Seq.Kiriage ? Seq.Kiriorosi : Seq.Kiriage;
    }

    /** 1.6.2 :1285-1329 updateStyleAttackType：这一招算哪种攻击类型（决定加多少风格点）。 */
    static BladeStyle.AttackType attackTypeOf(Seq seq, EntityPlayer player) {
        switch (seq) {
            case Kiriage:
                return BladeStyle.AttackType.Kiriage;
            case Kiriorosi:
                return BladeStyle.AttackType.Kiriorosi;
            case Iai:
                return BladeStyle.AttackType.Iai;
            case Battou: {
                ItemStack held = player.getHeldItemStack();
                java.util.EnumSet<BladeSwordType> types = BladeSwordType.of(held);
                if (types.contains(BladeSwordType.Bewitched) && types.contains(BladeSwordType.Perfect)) {
                    return BladeStyle.AttackType.IaiBattou;
                }
                return player.onGround ? BladeStyle.AttackType.Battou : BladeStyle.AttackType.JumpBattou;
            }
            case Saya1:
                return BladeStyle.AttackType.Saya1;
            case Saya2:
                return BladeStyle.AttackType.Saya2;
            case HiraTuki:
                return BladeStyle.AttackType.Kiriage;
            default:
                return BladeStyle.AttackType.None;
        }
    }

    /* --------------------------------------------------------------- 左键 */

    /**
     * 1.7.10 onLeftClickEntity（:1110-1147）。
     *
     * @return true 表示要取消这次原版攻击（原版是 return true 吃掉事件）
     */
    public static boolean leftClick(EntityPlayer player, Entity target) {
        ItemStack stack = player.getHeldItemStack();
        if (stack == null || !(stack.getItem() instanceof ItemBlade)) {
            return false;
        }
        NBTTagCompound t = tag(stack, true);
        if (onClick(t)) {
            return false;
        }
        if (target instanceof EntityLivingBase) {
            // 拔刀剑没有攻击间隔（原版 ItemSlashBlade 也不做节流）：把受击硬直清掉，让每一刀都真正结算。
            // 以前这里在原版受击无敌帧内直接 return true 取消攻击，导致狂点时一半的刀被吞掉、手感发卡。
            ((EntityLivingBase) target).hurtResistantTime = 0;
        }
        Seq next = next(t, getCombo(t), false, player);
        log("left " + getCombo(t) + " -> " + next + " air=" + airborne(player) + " remote=" + player.worldObj.isRemote
                + " rank=" + BladeStyle.rankText(BladeStyle.rank(player)) + "/" + BladeStyle.rankPoint(player)
                + " mcs=" + mcs);
        setCombo(t, next);
        BladeStyle.setNextAttackType(player, attackTypeOf(next, player));
        playerEffect(player, t, next);
        t.setLong(KEY_LAST_ACTION, player.worldObj.getTotalWorldTime());
        if (target != null) {
            target.hurtResistantTime = 0;
        }
        // 左键挥砍：S 及以上追加竖直剑气（roll 90，刀身与视线垂直面）。
        spawnDrive(player, stack, next, false);
        return false;
    }

    /* --------------------------------------------------------------- 右键 */

    /** 1.7.10 onItemRightClick（:1150）→ nextAttackSequence（:1179）→ doAttack（:1185）。 */
    public static boolean rightClick(EntityPlayer player) {
        ItemStack stack = player.getHeldItemStack();
        if (stack == null || !(stack.getItem() instanceof ItemBlade)) {
            return false;
        }
        boolean client = player.worldObj.isRemote;
        if (!armed(client)) {
            log("right ignored: button still held");
            return true;
        }
        setArmed(client, false);
        NBTTagCompound t = tag(stack, true);
        Seq next = next(t, getCombo(t), true, player);
        log("right " + getCombo(t) + " -> " + next + " air=" + airborne(player) + " remote=" + player.worldObj.isRemote);
        attack(player, t, next);
        return true;
    }

    private static void attack(EntityPlayer player, NBTTagCompound t, Seq seq) {
        World world = player.worldObj;
        t.setLong(KEY_LAST_ACTION, world.getTotalWorldTime());
        setOnClick(t, true);
        ItemStack stack = player.getHeldItemStack();
        try {
            setCombo(t, seq);
            BladeStyle.setNextAttackType(player, attackTypeOf(seq, player));
            playerEffect(player, t, seq);
            swing(player);
            // 右键挥砍：S 及以上追加倾斜剑气（鞘打两式不出剑气）。
            if (seq != Seq.Saya1 && seq != Seq.Saya2) {
                spawnDrive(player, stack, seq, true);
            }
            AxisAlignedBB box = boxOf(player, seq);
            if (box == null) {
                return;
            }
            @SuppressWarnings("unchecked")
            List<Entity> list = world.getEntitiesWithinAABB(Entity.class, box);
            int hits = 0;
            for (int i = 0; i < list.size(); i++) {
                Entity e = list.get(i);
                if (e == player || !(e instanceof EntityLivingBase) || !e.isEntityAlive()) {
                    continue;
                }
                EntityLivingBase living = (EntityLivingBase) e;
                hits++;
                if (seq == Seq.Saya1 || seq == Seq.Saya2) {
                    // 1.6.2 :1050-1081 鞘打：走固定伤害表，不吃武器面板
                    if (world.isRemote) {
                        continue;
                    }
                    float damage = BladeStyle.sayaDamage(player, stack, living.getHealth());
                    living.hurtResistantTime = 0;
                    living.attackEntityFrom(new Damage(DamageSource.causeMobDamage(player), damage));
                    if (stack != null) {
                        // 原版这里再手调一次 hitEntity：击退 + 风格加点都在里面
                        stack.hitEntity(living, player);
                    }
                } else {
                    living.hurtResistantTime = 0;
                    player.attackTargetEntityWithCurrentItem(e);
                    player.onCriticalHit(e);
                }
            }
            // 1.6.2 :1083-1087：妖刀拔刀斩额外崩 10 点耐久
            if (hits > 0 && seq == Seq.Battou && stack != null && !world.isRemote) {
                java.util.EnumSet<BladeSwordType> types = BladeSwordType.of(stack);
                if (types.contains(BladeSwordType.Bewitched) && types.contains(BladeSwordType.Perfect)) {
                    stack.tryDamageItem(DamageSource.causePlayerDamage(player), 10, player);
                }
            }
        } finally {
            setOnClick(t, false);
        }
    }

    /* --------------------------------------------------------------- 剑气 */

    /**
     * S（rank 5）及以上的挥砍甩出剑气，参数照 1.7.10 doAddAttack（:1284）：
     * speed 0.75、lifetime 20、multiHit=false（一道剑气只结算一次）。
     *
     * roll 也照原式算：{@code 90 - swingDirection}。向下劈（Kiriorosi，swingDirection=90）
     * 得到 roll 0，剑气的刀身平面与地面垂直、随视线方向飞出；拔刀斩（Battou，0）
     * 得到 roll 90，是横向的。右键的斜斩按 doSlashBladeAttack 取绝对值。
     */
    private static void spawnDrive(EntityPlayer player, ItemStack stack, Seq seq, boolean rightClick) {
        World world = player.worldObj;
        if (world.isRemote || stack == null || !(stack.getItem() instanceof ItemBlade) || seq == null) {
            return;
        }
        if (BladeStyle.rank(player) < 5) {
            return;
        }
        long now = world.getTotalWorldTime();
        if (now - lastDriveTick(player) < 6L) {
            return;
        }
        setLastDriveTick(player, now);
        float roll = 90.0F - (rightClick ? Math.abs(seq.swingDirection) : seq.swingDirection);
        ItemBlade blade = (ItemBlade) stack.getItem();
        float damage = BladeStyle.weaponDamage(player, stack, blade.getBladeBaseDamage());
        EntityDrive.spawn(world, player, Math.max(1.0F, damage), false, roll, 0.75F, 20);
        world.playSoundAtEntity(player, "random.bow", 0.6F, 1.0F + (world.rand.nextFloat() - world.rand.nextFloat()) * 0.2F);
    }

    /** 每名玩家上一次甩出剑气的 tick，避免同一下挥砍被重复结算。 */
    private static final java.util.Map<Integer, Long> DRIVE_TICKS = new java.util.HashMap<Integer, Long>();

    private static long lastDriveTick(EntityPlayer player) {
        Long value = DRIVE_TICKS.get(Integer.valueOf(player.entityId));
        return value == null ? -100L : value.longValue();
    }

    private static void setLastDriveTick(EntityPlayer player, long tick) {
        DRIVE_TICKS.put(Integer.valueOf(player.entityId), Long.valueOf(tick));
    }

    /**
     * 1.7.10 getBBofCombo（:1446-1520）简化版：沿视线方向偏移的判定盒。
     */
    private static AxisAlignedBB boxOf(EntityPlayer player, Seq seq) {
        AxisAlignedBB box = player.boundingBox.copy();
        if (box == null) {
            return null;
        }
        Vec3 look = player.getLookVec();
        double dx = look == null ? 0.0 : look.xCoord;
        double dz = look == null ? 0.0 : look.zCoord;
        double len = Math.sqrt(dx * dx + dz * dz);
        if (len < 1.0E-4) {
            double yaw = Math.toRadians(player.rotationYaw);
            dx = -Math.sin(yaw);
            dz = Math.cos(yaw);
            len = 1.0;
        }
        dx /= len;
        dz /= len;

        java.util.EnumSet<BladeSwordType> types = BladeSwordType.of(player.getHeldItemStack());
        boolean broken = types.contains(BladeSwordType.Broken);
        boolean bewitchedPerfect = types.contains(BladeSwordType.Bewitched)
                && types.contains(BladeSwordType.Perfect);

        switch (seq) {
            case Battou:
                if (broken) {
                    // 1.6.2 :772-775：折断的刀判定缩到贴身
                    return box.expand(1.0, 0.0, 1.0).offset(dx * 1.0, 0.0, dz * 1.0);
                }
                if (bewitchedPerfect) {
                    // 妖刀·完美：不偏移的大范围横扫
                    return box.expand(5.0, 0.25, 5.0);
                }
                return box.expand(2.0, 0.25, 2.0).offset(dx * 2.5, 0.0, dz * 2.5);
            case Iai:
            case SIai:
                return box.expand(2.0, 0.25, 2.0).offset(dx * 2.5, 0.0, dz * 2.5);
            case Saya1:
            case Saya2:
                return box.expand(1.2, 0.25, 1.2).offset(dx * 2.0, 0.0, dz * 2.0);
            default:
                return box.expand(1.2, 1.25, 1.2).offset(dx * 2.0, 0.5, dz * 2.0);
        }
    }

    private static void swing(EntityLivingBase entity) {
        entity.swingArm();
        if (!entity.worldObj.isRemote) {
            // 服务端 swingArm 不会同步给其他玩家，单人无所谓；这里只要动画在本地跑起来
            entity.isSwingInProgress = true;
            entity.swingProgressInt = 0;
        }
    }

    /* ----------------------------------------------------------- 自动收刀 */

    /**
     * 1.6.2 ItemSlashBlade.java:1103-1163：招式超时后自动接“收刀（Noutou）”，Noutou 结束归 None。
     * 由 ItemBlade.onUpdate 每 tick 调用。
     */
    public static void tick(ItemStack stack, World world, EntityPlayer player) {
        if (stack == null || world == null || player == null) {
            return;
        }
        sampleInput(player);
        pollMouse(world.isRemote);
        if (stack != player.getHeldItemStack()) {
            return;
        }
        NBTTagCompound t = tag(stack, false);
        if (t == null) {
            return;
        }
        if (player.onGround && t.getBoolean(KEY_ON_JUMP_ATTACKED)) {
            t.setBoolean(KEY_ON_JUMP_ATTACKED, false);
        }
        Seq combo = getCombo(t);
        if (combo == Seq.None) {
            return;
        }
        long now = world.getTotalWorldTime();
        long last = t.getLong(KEY_LAST_ACTION);
        int resetTicks = combo.comboResetTicks - (world.isRemote ? 1 : 0);
        if (last + resetTicks >= now) {
            return;
        }
        if (!combo.useScabbard && player.isSwingInProgress) {
            return;
        }
        if (player.isUsingItem()) {
            return;
        }
        if (combo == Seq.Noutou || combo.useScabbard || combo == Seq.SlashDim || combo == Seq.Iai
                || combo == Seq.SIai) {
            log("reset " + combo + " -> None");
            setCombo(t, Seq.None);
        } else {
            log("reset " + combo + " -> Noutou");
            t.setLong(KEY_LAST_ACTION, now);
            setCombo(t, Seq.Noutou);
            // 1.6.2 :57 Noutou 权重 -1.5：收刀会掉风格点
            BladeStyle.setNextAttackType(player, BladeStyle.AttackType.Noutou);
            BladeStyle.doAttack(player);
            swing(player);
        }
    }

    /* ------------------------------------------------------- 原版位移/击飞 */

    /**
     * 1.7.10 setPlayerEffect（:885-1107）：招式给玩家自身的位移。
     *
     * 原版一律先 motionY = 0 再 addVelocity，所以哪怕客户端和服务端各跑一次，
     * 竖直分量也不会叠加——照这个写法抄，双端调用是安全的。
     * 原版在这里还会调 UntouchableTime / UpthrustBlast / 音效，那些系统我们没有，跳过。
     */
    public static void playerEffect(EntityPlayer player, NBTTagCompound t, Seq seq) {
        if (player == null || t == null || seq == null) {
            return;
        }
        ItemStack stack = player.getHeldItemStack();
        int feather = stack == null ? 0 : EnchantmentHelper.getEnchantmentLevel(Enchantment.featherFalling, stack);
        boolean onJumpAttacked = t.getBoolean(KEY_ON_JUMP_ATTACKED);
        double yaw = Math.toRadians(player.rotationYaw);
        switch (seq) {
            case ASlashEdge:
            case AKiriorosi:
                player.fallDistance = 0.0F;
                if (!onJumpAttacked && feather == 0) {
                    player.motionY = 0.0;
                    player.addVelocity(0.0, 0.3, 0.0);
                }
                break;
            case AKiriage:
                player.fallDistance = 0.0F;
                player.motionY = 0.0;
                player.addVelocity(0.0, 0.7, 0.0);
                break;
            case AKiriorosiFinish:
                player.fallDistance = 0.0F;
                player.motionY = 0.0;
                player.addVelocity(0.0, 0.1, 0.0);
                break;
            case Iai:
                if (!player.onGround) {
                    player.fallDistance = 0.0F;
                    if (!onJumpAttacked && feather == 0) {
                        player.motionY = 0.0;
                        player.addVelocity(0.0, 0.3, 0.0);
                    }
                }
                break;
            case Battou:
                if (!player.onGround) {
                    player.fallDistance = 0.0F;
                    if (!onJumpAttacked) {
                        if (feather == 0) {
                            player.motionY = 0.0;
                            player.addVelocity(0.0, 0.2, 0.0);
                        }
                        t.setBoolean(KEY_ON_JUMP_ATTACKED, true);
                    }
                }
                break;
            case RapidSlash: {
                double dist = player.onGround ? 2.5 : 2.5 * 0.35;
                player.motionX = -Math.sin(yaw) * dist;
                player.motionZ = Math.cos(yaw) * dist;
                break;
            }
            case Calibur:
                player.motionX = -Math.sin(yaw) * 2.5;
                player.motionZ = Math.cos(yaw) * 2.5;
                break;
            default:
                break;
        }
        player.velocityChanged = true;
    }

    /** ItemBlade.hitEntity 转进来：对应 1.7.10 hitEntity → setImpactEffect。 */
    public static void onHit(ItemStack stack, EntityLivingBase target, EntityPlayer user) {
        if (stack == null || target == null || user == null) {
            return;
        }
        // 1.6.2 :430-445：先记击杀数，再套击中效果，最后按本招类型加风格点
        if (!user.worldObj.isRemote && target.getHealth() <= 0.0F) {
            BladeSwordType.addIntTag(stack, BladeSwordType.KEY_KILL_COUNT, 1);
            // 1.7.10 ability/SoulEater:56 / :1681：妖刀与噬魂刀击杀会把经验收进 ProudSoul（封印刀不收）
            java.util.EnumSet<BladeSwordType> types = BladeSwordType.of(stack);
            if (!types.contains(BladeSwordType.Sealed)
                    && (types.contains(BladeSwordType.Bewitched) || types.contains(BladeSwordType.SoulEeater))) {
                BladeSwordType.addIntTag(stack, BladeSwordType.KEY_PROUD_SOUL, 10);
            }
        }
        impactEffect(stack, target, user, getCombo(stack));
        BladeStyle.doAttack(user);
    }

    /**
     * 1.7.10 setImpactEffect（:442-634）：命中瞬间给目标的速度，也就是“击飞”的手感。
     * 原版的 setDaunting（畏惧状态）我们没有对应系统，略过。
     */
    public static void impactEffect(ItemStack stack, EntityLivingBase target, EntityLivingBase user, Seq seq) {
        if (target == null || user == null || seq == null) {
            return;
        }
        float sin = MathHelper.sin(user.rotationYaw * (float) Math.PI / 180.0F);
        float cos = MathHelper.cos(user.rotationYaw * (float) Math.PI / 180.0F);
        int feather = stack == null ? 0 : EnchantmentHelper.getEnchantmentLevel(Enchantment.featherFalling, stack);
        switch (seq) {
            case RisingStar:
            case Kiriage:
                target.onGround = false;
                target.motionX = 0.0;
                target.motionY = 0.0;
                target.motionZ = 0.0;
                target.addVelocity(0.0, 0.6, 0.0);
                break;
            case Kiriorosi: {
                if (0.0 < target.motionY) {
                    target.motionY = 0.0;
                }
                target.fallDistance += 4.0F;
                float knockbackFactor = 0.5F;
                target.addVelocity(-sin * knockbackFactor * 0.5F, -0.2, cos * knockbackFactor * 0.5F);
                target.hurtResistantTime = 0;
                break;
            }
            case HiraTuki:
            case ReturnEdge:
            case Battou: {
                float knockbackFactor = EnchantmentHelper.getKnockbackModifier(user, target);
                if (!(0 < knockbackFactor)) {
                    knockbackFactor = 1.5F;
                }
                target.motionX = 0.0;
                target.motionY = 0.0;
                target.motionZ = 0.0;
                target.addVelocity(-sin * knockbackFactor * 0.5F, 0.2, cos * knockbackFactor * 0.5F);
                break;
            }
            case Calibur:
            case RapidSlash:
            case SlashEdge:
            case SIai:
            case SSlashEdge:
            case SReturnEdge:
            case SSlashBlade:
            case Iai:
            case ASlashEdge:
            case AKiriorosi:
                target.motionX = 0.0;
                target.motionY = 0.0;
                target.motionZ = 0.0;
                target.addVelocity(0.0, 0 < feather ? 0.3 : 0.2, 0.0);
                break;
            case AKiriage:
                target.motionX = 0.0;
                target.motionY = 0.0;
                target.motionZ = 0.0;
                target.addVelocity(0.0, 0.7, 0.0);
                break;
            case AKiriorosiFinish:
                target.motionX = 0.0;
                target.motionY = 0.0;
                target.motionZ = 0.0;
                target.fallDistance += 4.0F;
                target.addVelocity(0.0, -0.8, 0.0);
                target.hurtResistantTime = 0;
                break;
            case HelmBraker:
                target.motionX = 0.0;
                target.motionY = 0.0;
                target.motionZ = 0.0;
                target.fallDistance += 5.0F;
                target.addVelocity(0.0, -1.0, 0.0);
                target.hurtResistantTime = 0;
                break;
            case Saya1:
            case Saya2:
            case SlashDim:
                target.motionX = 0.0;
                target.motionY = 0.0;
                target.motionZ = 0.0;
                break;
            default:
                break;
        }
    }

    /** 调试用（-Dslashblade.demo=1）：强制把某个招式写到刀上并挥一次手，方便逐帧核对。 */
    public static void demo(ItemStack stack, EntityLivingBase holder) {
        if (stack == null || !(stack.getItem() instanceof ItemBlade)) {
            return;
        }
        NBTTagCompound t = tag(stack, true);
        long slot = System.currentTimeMillis() / 1400L;
        Seq[] demo = DEMO[(int) (slot % DEMO.length)];
        Seq target = demo[(int) ((slot / DEMO.length) % demo.length)];
        if (target != getCombo(t)) {
            setCombo(t, target);
            t.setLong(KEY_LAST_ACTION, holder.worldObj.getTotalWorldTime());
            swing(holder);
        }
    }

    private static final Seq[][] DEMO = new Seq[][] {
            { Seq.Battou, Seq.Kiriage },
            { Seq.Saya1, Seq.Battou },
            { Seq.SlashEdge, Seq.Noutou },
            { Seq.Iai, Seq.Kiriorosi } };
}
