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

    /** 鞘口坐标：身体前方 0.55 格、离脚 1.05 格（第三人称也在刀鞘位置附近）。 */
    private static double[] scabbard(EntityPlayer player) {
        double dx = -Math.sin(Math.toRadians(player.rotationYaw));
        double dz = Math.cos(Math.toRadians(player.rotationYaw));
        return new double[]{
                player.posX + dx * 0.55D,
                player.posY + 1.05D,
                player.posZ + dz * 0.55D
        };
    }

    private static void glow(EntityPlayer player, int count, double spread) {
        double[] p = scabbard(player);
        SAUtil.particles(player.worldObj, EnumParticle.enchantmenttable, p[0], p[1], p[2], count, spread);
    }

    /** 满蓄力：鞘口爆一小簇粒子 + 金属声，提示“可以松手了”。 */
    private static void readyEffect(EntityPlayer player) {
        World world = player.worldObj;
        double[] p = scabbard(player);
        SAUtil.particles(world, EnumParticle.enchantmenttable, p[0], p[1], p[2], 14, 0.3D);
        SAUtil.particles(world, EnumParticle.crit, p[0], p[1], p[2], 6, 0.18D);
        // 第一人称时鞘口在视野下方、容易被刀挡住，再在视线前方补一簇，保证“松手前必看得见”
        double fx = player.posX + (player.posY > 0 ? 0 : 0);
        double dx = -Math.sin(Math.toRadians(player.rotationYaw)) * 1.15D;
        double dz = Math.cos(Math.toRadians(player.rotationYaw)) * 1.15D;
        SAUtil.particles(world, EnumParticle.enchantmenttable, player.posX + dx, player.posY + 1.45D,
                player.posZ + dz, 10, 0.35D);
        SAUtil.particles(world, EnumParticle.flame, player.posX + dx, player.posY + 1.35D,
                player.posZ + dz, 4, 0.12D);
        SAUtil.sound(player, "random.orb", 0.8F, 0.55F);
        SAUtil.sound(player, "random.click", 0.6F, 1.6F);
    }
}