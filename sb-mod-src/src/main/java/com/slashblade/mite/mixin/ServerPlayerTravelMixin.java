package com.slashblade.mite.mixin;

import com.slashblade.mite.compat.RicDimensions;

import net.minecraft.Entity;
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
        // 目标维度（原版 from 侧可能也缺，一起补）
        RicDimensions.ensure(dimensionId);
        // 玩家当前所在维度：RIC 的事件里 from() 同样没有判空，从暮色往回走时会崩在 from() 上
        RicDimensions.ensure(((Entity) (Object) this).dimension);
    }
}