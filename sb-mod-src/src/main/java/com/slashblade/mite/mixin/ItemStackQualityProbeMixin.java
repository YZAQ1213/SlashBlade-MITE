package com.slashblade.mite.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.EnumQuality;
import net.minecraft.Item;
import net.minecraft.ItemStack;

/** 临时调试：定位读存档时 setQuality 崩溃的物品（getMaxQuality 返回 null）。 */
@Mixin(ItemStack.class)
public abstract class ItemStackQualityProbeMixin {
    private static final org.apache.logging.log4j.Logger PROBE =
            org.apache.logging.log4j.LogManager.getLogger("slashblade-probe");

    @Inject(method = "setQuality", at = @At("HEAD"))
    private void slashblade$probeQuality(EnumQuality q, CallbackInfoReturnable<ItemStack> cir) {
        ItemStack self = (ItemStack) (Object) this;
        Item it = self.getItem();
        PROBE.info("setQuality called q={} item={} cls={} unloc={} hasQ={}", q,
                it == null ? "null" : Integer.valueOf(it.itemID),
                it == null ? "null" : it.getClass().getName(),
                it == null ? "null" : it.getUnlocalizedName(),
                it != null && it.hasQuality());
        if (it != null && it.hasQuality()) {
            try {
                PROBE.info("  -> maxQuality={} defaultQuality={}", it.getMaxQuality(), it.getDefaultQuality());
            } catch (Throwable t) {
                PROBE.info("  -> quality lookup threw {}", t.toString());
            }
        }
    }
}
