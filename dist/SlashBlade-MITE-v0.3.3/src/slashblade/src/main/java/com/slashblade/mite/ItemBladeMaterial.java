package com.slashblade.mite;

import net.minecraft.Item;

/**
 * 耀魂材料/刀鞘等非武器物品。MITE 把 Item 的构造函数收窄成 protected，
 * 因此这里提供一个公开构造的子类供注册使用。
 */
public class ItemBladeMaterial extends Item {
    public ItemBladeMaterial(int itemId, String textureName) {
        super(itemId, textureName);
    }
}
