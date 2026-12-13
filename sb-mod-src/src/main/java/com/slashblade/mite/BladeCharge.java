package com.slashblade.mite;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.EntityPlayer;
import net.minecraft.ItemStack;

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
            // TEMP DBG
            org.apache.logging.log4j.LogManager.getLogger("slashblade").info("[sadb] release ticks=" + s.ticks
                    + " canUse=" + canUse + " sa=" + s.saId + " stack=" + stack + " item="
                    + (stack == null ? "null" : stack.getItem().getUnlocalizedName()) + " types="
                    + BladeSwordType.of(stack));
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
            }
        }
    }

    /**
     * 满蓄力（收刀入鞘的瞬间）：只放金属声。
     * 火花改由 BladeHandRenderer.drawTsubaSparks 直接画在刀镡上，跟着模型走、不会漂。
     */
    private static void readyEffect(EntityPlayer player) {
        SAUtil.sound(player, "random.orb", 0.8F, 0.55F);
        SAUtil.sound(player, "random.click", 0.6F, 1.6F);
    }
}