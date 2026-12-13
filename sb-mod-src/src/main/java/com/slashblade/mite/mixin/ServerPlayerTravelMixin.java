package com.slashblade.mite.mixin;

import com.slashblade.mite.compat.RicDimensions;

import net.minecraft.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 跨维度之前先把目标维度补注册进 RustedIronCore。
 *
 * <p>注入点在 {@code ServerPlayer.travelToDimension} 的 HEAD：它在
 * {@code ServerConfigurationManager.transferPlayerToDimension} 之前执行，而 RIC 的崩溃
 * 正是在 transferPlayerToDimension 里抛的，所以这里一定早于它。
 */
@Mixin(ServerPlayer.class)
public class ServerPlayerTravelMixin {

    @Inject(method = "travelToDimension", at = @At("HEAD"))
    private void slashblade$registerTargetDimension(int dimensionId, CallbackInfo ci) {
        RicDimensions.ensure(dimensionId);
    }
}
