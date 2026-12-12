package com.chuangsheng.mixin;

import com.chuangsheng.ItemChuangShengSword;
import net.minecraft.Block;
import net.minecraft.Item;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Item#getReachBonus(Block, int) 在 MITE 里是 final，而且只会对"有效方块"返回加成。
 * 创生之剑要对方块恒定 5 格触及，所以直接在这一层拦截。
 */
@Mixin(Item.class)
public abstract class ItemReachMixin {
    @Inject(method = "getReachBonus(Lnet/minecraft/Block;I)F", at = @At("HEAD"), cancellable = true)
    private void chuangsheng$overrideBlockReachBonus(Block block, int metadata, CallbackInfoReturnable<Float> cir) {
        if ((Object) this instanceof ItemChuangShengSword) {
            cir.setReturnValue(ItemChuangShengSword.BLOCK_REACH_BONUS);
        }
    }
}
