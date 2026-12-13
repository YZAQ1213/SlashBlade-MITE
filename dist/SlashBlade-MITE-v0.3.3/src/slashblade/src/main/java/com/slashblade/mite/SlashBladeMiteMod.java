package com.slashblade.mite;

import net.fabricmc.api.ModInitializer;
import net.xiaoyu233.fml.ModResourceManager;
import net.xiaoyu233.fml.reload.event.MITEEvents;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * 拔刀剑（SlashBlade 1.6.2）向 MITE 1.6.4 移植的实验性开端。
 *
 * 本轮只做“物品注册 + 贴图 + 数值适配”：
 *  - 刀和耀魂材料作为独立物品注册，各有 16x16 图标；
 *  - 数值按 MITE 的材质阶梯重新映射（面板伤害取同材质 MITE 剑，耐久取材质耐久 x 800）；
 *  - 居合/技能/耀魂锻造体系与 3D 刀模型渲染暂不实现。
 */
public class SlashBladeMiteMod implements ModInitializer {
    public static final String MOD_ID = "slashblade";
    public static final Logger LOGGER = LogManager.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        LOGGER.info("[slashblade] BUILD-MARKER-0827 初始化（物品 + 贴图 + 数值）...");
        ModResourceManager.addResourcePackDomain(MOD_ID);
        MITEEvents.MITE_EVENT_BUS.register(new SlashBladeRegistry());
        MITEEvents.MITE_EVENT_BUS.register(new BladeRecipes());
        LOGGER.info("[slashblade] 物品 / 配方事件监听已挂载");
    }
}