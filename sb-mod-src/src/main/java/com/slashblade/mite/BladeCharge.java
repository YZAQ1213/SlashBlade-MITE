package com.slashblade.mite;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.EntityPlayer;
import net.minecraft.EnumParticle;
import net.minecraft.ItemStack;
import net.minecraft.World;

import com.slashblade.mite.sa.SABridge;
import com.slashblade.mite.sa.SAUtil;

/**
 * 居合蓄力（1.7.10 的“长按右键不出鞘 → 松手放 SA”）。
 *
 * <p>为什么不用 {@code setHeldItemInUse()}：MITE-ITE 2.0.30 的
 * {@code miteite.trans.item.ItemToolTrans} 把 {@code ItemTool.getItemInUseAction}
 * 改成“只有 DEFENCED 附魔才返回 BLOCK”，并把 {@code getMaxItemUseDuration} 压成 40，
 * 于是 {@code EntityPlayer.setHeldItemInUse()} 每次都报 “item has no inUseAction”。
 * 所以这里自己按 tick 记状态，客户端只轮询 {@code keyBindUseItem.pressed}。
 *
 * <p>状态只在客户端维护；松手时通过 {@link SABridge#request} 登记，
 * 服务端在 {@code ItemBlade.onUpdate} 里 {@link SABridge#drainServer} 真正放技能。
 */
public final class BladeCharge {
    /** 满蓄力（1.7.10 RequiredChargeTick 的等价物）。 */
    public static final int READY_TICK = 16;
    /** 满蓄力后这几 tick 内松手算“just”，伤害更高。 */
    public static final int JUST_TICK = 19;
    /** 蓄力上限，防止一直按着无限攒。 */
    public static final int MAX_TICK = 60;

    private static final Map<String, State> STATES = new HashMap<String, State>();

    private BladeCharge() {
    }

    private static final class State {
        int ticks;
        int saId;
        boolean ready;
    }

    public static boolean isCharging(EntityPlayer player) {
        return player != null && STATES.containsKey(player.getEntityName());
    }

    public static int ticks(EntityPlayer player) {
        State s = player == null ? null : STATES.get(player.getEntityName());
        return s == null ? 0 : s.ticks;
    }

    public static void reset(EntityPlayer player) {
        if (player != null) {
            STATES.remove(player.getEntityName());
        }
    }

    /** 右键按下：进入居合蓄力（重复按不会重开）。 */
    public static void press(EntityPlayer player, int saId) {
        if (player == null) {
            return;
        }
        State s = STATES.get(player.getEntityName());
        if (s == null) {
            s = new State();
            STATES.put(player.getEntityName(), s);
        }
        s.saId = saId;
    }

    /**
     * 每 tick 推进一次蓄力。
     *
     * @param pressed 右键是否仍按着（GUI 打开 / 换物品都当作松开）
     * @param canUse  这把刀现在能不能放 SA（非折断、非封刀、是妖刀或创造模式）
     */
    public static void tick(EntityPlayer player, ItemStack stack, boolean pressed, boolean canUse) {
        if (player == null) {
            return;
        }
        State s = STATES.get(player.getEntityName());
        if (s == null) {
            return;
        }
        if (!pressed || stack == null) {
            STATES.remove(player.getEntityName());
            if (!pressed && s.ticks > READY_TICK && canUse) {
                SABridge.request(player, s.saId, s.ticks < JUST_TICK);
            }
            return;
        }
        if (s.ticks < MAX_TICK) {
            ++s.ticks;
        }
        if (player.worldObj.isRemote) {
            if (!s.ready && s.ticks >= READY_TICK) {
                s.ready = true;
                readyEffect(player);
            } else if (!s.ready && s.ticks > 4 && (s.ticks & 3) == 0) {
                // 蓄力途中在刀鞘口攒一点灵气，读作“刀还没出鞘”
                glow(player, 2, 0.12D);
            }
        }
    }

    /** 刀镡（护手）坐标：身体前方 0.45 格、右手侧 0.28 格、离脚 1.02 格（腰/手高度，不再偏到头顶）。 */
    private static double[] tsuba(EntityPlayer player) {
        double yaw = Math.toRadians(player.rotationYaw);
        double fx = -Math.sin(yaw);
        double fz = Math.cos(yaw);
        double rx = Math.cos(yaw);
        double rz = Math.sin(yaw);
        return new double[]{
                player.posX + fx * 0.45D + rx * 0.28D,
                player.posY + 1.02D,
                player.posZ + fz * 0.45D + rz * 0.28D
        };
    }

    private static void glow(EntityPlayer player, int count, double spread) {
        double[] p = tsuba(player);
        SAUtil.particlesStill(player.worldObj, EnumParticle.fireworkSpark, p[0], p[1], p[2], count, spread);
    }

    /**
     * 满蓄力（收刀入鞘的瞬间）：刀镡处闪 3~5 颗烟花火箭尾迹 + 金属声。
     * 原版用 enchantmenttable 符号，这里按用户要求换成 fireworkSpark（烟花尾迹）。
     */
    private static void readyEffect(EntityPlayer player) {
        World world = player.worldObj;
        double[] p = tsuba(player);
        org.apache.logging.log4j.LogManager.getLogger("slashblade").info(
                "[dbg] tsuba=" + p[0] + "," + p[1] + "," + p[2] + " posY=" + player.posY
                + " yaw=" + player.rotationYaw + " pitch=" + player.rotationPitch);
        SAUtil.particlesStill(world, EnumParticle.fireworkSpark, p[0], p[1], p[2], 5, 0.10D);
        // TEMP 标定：灰烟分别放在脚(0.05)、镡(1.02)、头顶(2.0)，确认渲染高度到底对应哪个 y
        SAUtil.particlesStill(world, EnumParticle.largeexplode, p[0], player.posY + 0.05D, p[2], 1, 0.0D);
        SAUtil.particlesStill(world, EnumParticle.largeexplode, p[0], player.posY + 1.02D, p[2], 1, 0.0D);
        SAUtil.particlesStill(world, EnumParticle.largeexplode, p[0], player.posY + 2.00D, p[2], 1, 0.0D);
        SAUtil.sound(player, "random.orb", 0.8F, 0.55F);
        SAUtil.sound(player, "random.click", 0.6F, 1.6F);
    }
}