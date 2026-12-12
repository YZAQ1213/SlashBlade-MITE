package com.slashblade.mite.mixin;

import com.slashblade.mite.ItemBlade;
import com.slashblade.mite.client.BladeHandRenderer;

import net.minecraft.EntityLivingBase;
import net.minecraft.ItemStack;
import net.minecraft.Minecraft;
import net.minecraft.RenderPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 第三人称：在玩家实体模型空间里按原版位置画出腰间的刀鞘与刀柄。 */
@Mixin(RenderPlayer.class)
public class RenderPlayerMixin {
    @Inject(method = "renderEquippedItems", at = @At("HEAD"))
    private void slashblade$drawBlade(EntityLivingBase entity, float partialTicks, CallbackInfo ci) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc == null || mc.thePlayer == null || entity != mc.thePlayer || mc.gameSettings.thirdPersonView == 0) {
            return;
        }
        ItemStack held = entity.getHeldItemStack();
        if (held != null && held.getItem() instanceof ItemBlade) {
            BladeHandRenderer.renderOnBody(held, entity, partialTicks);
        }
    }
}
