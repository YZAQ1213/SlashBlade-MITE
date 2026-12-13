package com.slashblade.mite.mixin;

import com.slashblade.mite.client.RenderDrive;
import com.slashblade.mite.client.RenderPhantomSword;
import com.slashblade.mite.client.RenderSlashDimension;
import com.slashblade.mite.client.RenderStuckBlade;
import com.slashblade.mite.entity.EntityDrive;
import com.slashblade.mite.entity.EntityPhantomSword;
import com.slashblade.mite.entity.EntitySlashDimension;
import com.slashblade.mite.entity.EntityStuckBlade;

import net.minecraft.Entity;
import net.minecraft.Render;
import net.minecraft.RenderManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 实体的渲染器注册。
 *
 * FishModLoader 的 EntityRendererRegistryEvent 在 RenderManager 初始化时 post，但那个时机
 * 早于本 mod 的 MITE 事件订阅（实测监听器没被回调，剑气不渲染），所以这里直接在
 * RenderManager.getEntityRenderObject 里给出 RenderDrive，绕开初始化顺序问题。
 */
@Mixin(RenderManager.class)
public class RenderManagerMixin {

    @Unique
    private static final RenderDrive slashblade$driveRenderer = new RenderDrive();

    @Unique
    private static final RenderStuckBlade slashblade$stuckBladeRenderer = new RenderStuckBlade();

    @Unique
    private static final RenderSlashDimension slashblade$slashDimensionRenderer = new RenderSlashDimension();

    @Unique
    private static final RenderPhantomSword slashblade$phantomSwordRenderer = new RenderPhantomSword();

    @Inject(method = "getEntityRenderObject", at = @At("HEAD"), cancellable = true)
    private void slashblade$driveRenderObject(Entity entity, CallbackInfoReturnable<Render> cir) {
        if (entity instanceof EntitySlashDimension) {
            slashblade$slashDimensionRenderer.setRenderManager((RenderManager) (Object) this);
            cir.setReturnValue(slashblade$slashDimensionRenderer);
            return;
        }
        if (entity instanceof EntityPhantomSword) {
            slashblade$phantomSwordRenderer.setRenderManager((RenderManager) (Object) this);
            cir.setReturnValue(slashblade$phantomSwordRenderer);
            return;
        }
        if (entity instanceof EntityDrive) {
            slashblade$driveRenderer.setRenderManager((RenderManager) (Object) this);
            cir.setReturnValue(slashblade$driveRenderer);
            return;
        }
        if (entity instanceof EntityStuckBlade) {
            slashblade$stuckBladeRenderer.setRenderManager((RenderManager) (Object) this);
            cir.setReturnValue(slashblade$stuckBladeRenderer);
        }
    }
}