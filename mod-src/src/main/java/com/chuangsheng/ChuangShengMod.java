package com.chuangsheng;

import net.fabricmc.api.ModInitializer;
import net.xiaoyu233.fml.ModResourceManager;
import net.xiaoyu233.fml.reload.event.MITEEvents;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class ChuangShengMod implements ModInitializer {
    public static final String MOD_ID = "chuangsheng";
    public static final Logger LOGGER = LogManager.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        LOGGER.info("[chuangsheng] 创生之剑 mod 初始化...");
        ModResourceManager.addResourcePackDomain(MOD_ID);
        MITEEvents.MITE_EVENT_BUS.register(new ModRegistry());
        LOGGER.info("[chuangsheng] 物品/配方事件监听已注册");
    }
}
