package com.slashblade.mite;

import huix.glacier.api.extension.creativetab.GlacierCreativeTabs;

/**
 * 拔刀剑专属创造模式分类（由 RustedIronCore 的扩展分页机制自动排队）。
 */
public class CreativeTabSlashBlade extends GlacierCreativeTabs {
    public CreativeTabSlashBlade() {
        super(SlashBladeMiteMod.MOD_ID);
    }

    @Override
    public int getTabIconItemIndex() {
        ItemBlade icon = SlashBladeRegistry.BLADES.length > 0 ? SlashBladeRegistry.BLADES[0] : null;
        return icon == null ? 1 : icon.itemID;
    }
}
