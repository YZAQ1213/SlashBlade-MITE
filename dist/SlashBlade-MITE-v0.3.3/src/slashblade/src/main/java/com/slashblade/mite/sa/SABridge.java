package com.slashblade.mite.sa;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.EntityPlayer;
import net.minecraft.ItemStack;
import net.minecraft.World;

import com.slashblade.mite.ItemBlade;

/**
 * 客户端 → 服务端的 SA 请求中转。
 *
 * <p>MITE 1.6.4 的"停止使用物品"只发生在客户端：{@code Minecraft} 松右键时调
 * {@code EntityPlayer.stopUsingItem()}，它无条件调 {@code onPlayerStoppedUsing}，
 * 但客户端之后 {@code clearItemInUse()} 不会给服务端发包，所以服务端永远收不到这个回调。
 * 反过来，服务端若自己 {@code setHeldItemInUse()} 会一直处于"格挡"状态，
 * 而 {@code Damage.applyTargetDefenseModifiers} 会把受到的伤害减半。
 *
 * <p>所以：客户端 {@code onPlayerStoppedUsing} 里只登记请求（不碰世界），
 * 服务端 {@code ItemBlade.onUpdate}（同一个 JVM，走的是服务端线程）再把请求取出来，
 * 用服务端的 ItemStack 真正放技能。多人专用服务器上客户端与服务端不在同一进程，
 * 这里不会生效 —— 目前目标环境是单人生存，够用。
 */
public final class SABridge {
    private static final org.apache.logging.log4j.Logger LOGGER =
            org.apache.logging.log4j.LogManager.getLogger("slashblade-sa");
    /** 请求超过这个毫秒数就作废（防止某个请求因为刀被丢出而永远挂着）。 */
    private static final long TIMEOUT_MS = 3000L;

    /**
     * 客户端与服务端是同一个 JVM 里的两个 EntityPlayer 实例（entityId 不同），
     * 只有用户名一致，所以按用户名登记。
     */
    private static final Map<String, Request> PENDING = new ConcurrentHashMap<String, Request>();

    private SABridge() {
    }

    private static final class Request {
        final int saId;
        final boolean just;
        final long time;

        Request(int saId, boolean just) {
            this.saId = saId;
            this.just = just;
            this.time = System.currentTimeMillis();
        }
    }

    /** 客户端调用：登记一次 SA 请求。 */
    public static void request(EntityPlayer clientPlayer, int saId, boolean just) {
        if (clientPlayer == null) {
            return;
        }
        PENDING.put(clientPlayer.getEntityName(), new Request(saId, just));
        LOGGER.info("[sa] request sa={} just={} player={}", saId, just, clientPlayer.getEntityName());
    }

    /**
     * 服务端调用：取出并执行该玩家的请求。
     *
     * @param stack     服务端手上的刀
     * @param player    服务端玩家（{@code worldObj.isRemote == false}）
     * @param defaultSa 刀自带的默认 SA（物品上没写 SpecialAttackType 时用）
     */
    public static void drainServer(ItemStack stack, EntityPlayer player, int defaultSa) {
        if (player == null || stack == null || player.worldObj == null || player.worldObj.isRemote) {
            return;
        }
        Request request = PENDING.remove(player.getEntityName());
        if (request == null) {
            return;
        }
        if (System.currentTimeMillis() - request.time > TIMEOUT_MS) {
            return;
        }
        if (player.isDead || !player.isEntityAlive()) {
            return;
        }
        // 服务端再验一次：封刀 / 封印刀 / 折断刀不能放 SA（客户端放行判定之外的第二道闸）
        if (!(stack.getItem() instanceof ItemBlade)
                || !((ItemBlade) stack.getItem()).canUseSpecialAttackNow(stack, player)) {
            return;
        }
        int saId = request.saId >= 0 ? request.saId : defaultSa;
        SpecialAttackBase sa = SpecialAttacks.get(saId);
        World world = player.worldObj;
        try {
            if (request.just && sa.isJustSpecialAttack()) {
                sa.doJustSpacialAttack(stack, player);
            } else {
                sa.doSpacialAttack(stack, player);
            }
            LOGGER.info("[sa] fired {} ({}){} by {}", sa.key(), sa.zhName(),
                    request.just ? " just" : "", player.getEntityName());
        } catch (RuntimeException e) {
            LOGGER.error("[sa] " + sa.key() + " failed", e);
        }
    }
}