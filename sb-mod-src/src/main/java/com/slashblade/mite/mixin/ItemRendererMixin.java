package com.slashblade.mite.mixin;

import com.slashblade.mite.ItemBlade;
import com.slashblade.mite.client.BladeHandRenderer;
import net.minecraft.EntityLivingBase;
import net.minecraft.ItemRenderer;
import net.minecraft.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 手持拔刀剑时用刀身模型替换平面图标（UI 图标不受影响）。 */
@Mixin(ItemRenderer.class)
public abstract class ItemRendererMixin {
    /** 第三人称：改由 RendererLivingEntityMixin 在实体模型空间里画，这里直接屏蔽平面图标。 */
    @Inject(method = "renderItem", at = @At("HEAD"), cancellable = true)
    private void slashblade$renderEquipped(EntityLivingBase entity, ItemStack stack, int pass, CallbackInfo ci) {
        if (stack != null && stack.getItem() instanceof ItemBlade) {
            ci.cancel();
        }
    }

    /** 第一人称：在摄像机坐标系里自绘，位置完全可控。 */
    @Inject(method = "renderItemInFirstPerson", at = @At("HEAD"))
    private void slashblade$renderFirstPerson(float partialTicks, CallbackInfo ci) {
        BladeHandRenderer.renderFirstPerson(partialTicks);
    }
}
