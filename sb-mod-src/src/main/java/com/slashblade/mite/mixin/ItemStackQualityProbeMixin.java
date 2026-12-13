package com.slashblade.mite.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.EnumQuality;
import net.minecraft.Item;
import net.minecraft.ItemStack;

/**
 * 临时调试：定位读存档时 setQuality(null) 崩溃的物品。
 * 见 crash-2026-12-13_08.06.02-server.txt（EnumQuality.isHigherThan NPE）。
 */
@Mixin(ItemStack.class)
public abstract class ItemStackQualityProbeMixin {
    @Inject(method = "setQuality", at = @At("HEAD"))
    private void slashblade$probeQuality(EnumQuality q, CallbackInfoReturnable<ItemStack> cir) {
        ItemStack self = (ItemStack) (Object) this;
        Item it = self.getItem();
        if (q != null || it == null || !it.hasQuality()) {
            return;
        }
        EnumQuality max = null;
        try {
            max = it.getMaxQuality();
        } catch (Throwable t) {
            System.out.println("QUALITY_PROBE exception " + t);
        }
        if (max == null) {
            System.out.println("QUALITY_PROBE hit itemID=" + it.itemID
                    + " cls=" + it.getClass().getName()
                    + " unloc=" + it.getUnlocalizedName()
                    + " display=" + it.getItemDisplayName(self));
        }
    }
}
