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

    /**
     * 每 tick 顺手把玩家当前所在维度补进 RIC。
     *
     * <p>只靠 travelToDimension 的 HEAD 还不够：如果玩家是**带着存档直接出生在暮色**里的
     * （上次没走传送门出去就退了游戏），RIC 的 from 侧在第一次跨维度时仍然是 null。
     * 这里每 tick 一次，ensure() 命中已知维度时只是两次 map 查询，开销可以忽略。
     */
    @Inject(method = "onUpdateEntity", at = @At("HEAD"))
    private void slashblade$registerCurrentDimension(CallbackInfo ci) {
        RicDimensions.ensure(((Entity) (Object) this).dimension);
    }

    @Inject(method = "travelToDimension", at = @At("HEAD"))
    private void slashblade$registerTargetDimension(int dimensionId, CallbackInfo ci) {
        // 目标维度（原版 from 侧可能也缺，一起补）
        RicDimensions.ensure(dimensionId);
        // 玩家当前所在维度：RIC 的事件里 from() 同样没有判空，从暮色往回走时会崩在 from() 上
        RicDimensions.ensure(((Entity) (Object) this).dimension);
    }
}