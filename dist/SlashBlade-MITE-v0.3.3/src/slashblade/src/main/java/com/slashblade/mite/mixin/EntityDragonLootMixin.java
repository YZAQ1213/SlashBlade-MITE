package com.slashblade.mite.mixin;

import com.slashblade.mite.BladeLoot;
import net.minecraft.EntityDragon;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 末影龙死亡动画结束时（onDeathUpdate 里 createEnderPortal 建好传送门与龙蛋之后），
 * 在龙蛋正上方生成「折断的阎魔刀」。
 */
@Mixin(EntityDragon.class)
public class EntityDragonLootMixin {
    @Inject(method = "onDeathUpdate", at = @At("TAIL"))
    private void slashblade$dropYamatoAboveEgg(CallbackInfo ci) {
        EntityDragon dragon = (EntityDragon) (Object) this;
        if (dragon.deathTicks >= 200) {
            BladeLoot.dropYamatoAboveEgg(dragon);
        }
    }
}
