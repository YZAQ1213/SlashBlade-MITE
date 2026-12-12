package com.slashblade.mite.mixin;

import com.slashblade.mite.ItemBlade;
import com.slashblade.mite.client.DroppedBladeRenderer;

import net.minecraft.EntityItem;
import net.minecraft.ItemStack;
import net.minecraft.RenderItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 掉在地上的拔刀剑改画 3D 模型（原版只画 2D 图标）。 */
@Mixin(RenderItem.class)
public class RenderItemMixin {
    @Inject(method = "doRenderItem", at = @At("HEAD"), cancellable = true)
    private void slashblade$renderDroppedBlade(EntityItem entity, double x, double y, double z, float yaw, float partialTicks, CallbackInfo ci) {
        ItemStack stack = entity == null ? null : entity.getEntityItem();
        if (stack == null || !(stack.getItem() instanceof ItemBlade)) {
            return;
        }
        ci.cancel();
        DroppedBladeRenderer.doRender((ItemBlade) stack.getItem(), entity, x, y, z, partialTicks);
    }
}
