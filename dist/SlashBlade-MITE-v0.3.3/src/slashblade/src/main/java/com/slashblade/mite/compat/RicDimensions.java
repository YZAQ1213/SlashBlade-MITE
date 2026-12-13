package com.slashblade.mite.compat;

import java.lang.reflect.Method;

/**
 * RustedIronCore 兼容补丁。
 *
 * <p>RIC 1.6.x 的 {@code AdvancementEvents.onPlayerCrossDimension} 里直接写
 * {@code event.to().id()}，而 {@code Dimension.fromId(int)} 只认得 RIC 自己注册过的维度
 * （原版三界 + 它自己的），暮色森林这类自己注册维度的 mod 一旦跨进去就是 null → NPE 崩游戏。
 * 这里在玩家真正跨维度之前，把目标维度补注册进 RIC 的静态维度表，避免崩溃。
 *
 * <p>整个类全部走反射，没装 RIC 时静默跳过，不给模组引入硬依赖。
 */
public final class RicDimensions {
    private static final org.apache.logging.log4j.Logger LOGGER =
            org.apache.logging.log4j.LogManager.getLogger("slashblade");

    private static boolean resolved;
    private static Method fromId;
    private static Method register;

    private RicDimensions() {
    }

    /** 把目标维度 id 补注册进 RIC（已经存在就什么都不做）。 */
    public static void ensure(int dimensionId) {
        if (!resolve()) {
            return;
        }
        try {
            if (fromId.invoke(null, dimensionId) != null) {
                return;
            }
            register.invoke(null, "modded_dimension_" + dimensionId, dimensionId);
            LOGGER.info("[compat] 已向 RustedIronCore 补注册维度 id=" + dimensionId);
        } catch (Throwable t) {
            LOGGER.warn("[compat] 补注册维度 id=" + dimensionId + " 失败：" + t);
        }
    }

    private static boolean resolve() {
        if (resolved) {
            return register != null;
        }
        resolved = true;
        try {
            Class<?> cls = Class.forName("moddedmite.rustedironcore.api.world.Dimension");
            fromId = cls.getMethod("fromId", int.class);
            register = cls.getMethod("register", String.class, int.class);
            return true;
        } catch (Throwable t) {
            return false;
        }
    }
}
