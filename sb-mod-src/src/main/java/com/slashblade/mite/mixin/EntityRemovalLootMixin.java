package com.slashblade.mite.mixin;

import com.slashblade.mite.BladeLoot;
import net.minecraft.Entity;
import net.minecraft.EntityZombie;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 实体被移除的瞬间（{@code setDead} 头部）分发战利品：
 * 普通僵尸掉手里的锈刀、暮色牛头人/米诺陶/九头蛇掉各自的刀。
 */
@Mixin(Entity.class)
public class EntityRemovalLootMixin {
    @Inject(method = "setDead", at = @At("HEAD"))
    private void slashblade$lootOnRemove(CallbackInfo ci) {
        BladeLoot.onEntityRemoved((Entity) (Object) this);
    }
}
