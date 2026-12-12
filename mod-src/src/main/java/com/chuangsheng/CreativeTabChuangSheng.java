package com.chuangsheng;

import huix.glacier.api.extension.creativetab.GlacierCreativeTabs;

/**
 * 创生之剑专属创造模式分类。
 * 通过 RustedIronCore 的 GlacierCreativeTabs 注册，自动进入创造栏的扩展分页（第 2 页及以后），
 * 分页渲染与点击判定由 RustedIronCore 的 GuiContainerCreativeMixin 统一处理。
 */
public class CreativeTabChuangSheng extends GlacierCreativeTabs {
    public CreativeTabChuangSheng() {
        super("chuangsheng");
    }

    @Override
    public int getTabIconItemIndex() {
        return ModRegistry.chuangshengSword == null ? 1 : ModRegistry.chuangshengSword.itemID;
    }
}
