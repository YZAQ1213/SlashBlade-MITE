package com.mitefix;

import net.fabricmc.api.ModInitializer;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * MITE 崩溃修复（独立 mod）。
 *
 * 存在的意义：MITE 1.6.4 的原版指令 /xp、/day、/level ... 在 CommandHandler 里直接
 * Integer.valueOf(substring(...))，没有任何 try/catch，参数里多一个空格就抛
 * NumberFormatException，把集成服务器线程打穿、客户端跟着退出。
 *
 * 这类修补不属于任何具体内容 mod，所以单独放在这里；本 mod 不做别的事。
 */
public class MiteFixMod implements ModInitializer {
    public static final String MOD_ID = "mitefix";
    public static final Logger LOGGER = LogManager.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        LOGGER.info("[mitefix] 指令崩溃防护已加载");
    }
}
