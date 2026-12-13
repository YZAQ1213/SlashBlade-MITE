package com.slashblade.mite.mixin;

import com.slashblade.mite.BladeLoot;
import net.minecraft.EntityZombie;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 普通僵尸生成时，按概率让它手里握着「锈刀」或「折断的锈刀」。 */
@Mixin(EntityZombie.class)
public class EntityZombieEquipMixin {
    @Inject(method = "addRandomEquipment", at = @At("TAIL"))
    private void slashblade$equipZombieBlade(CallbackInfo ci) {
        BladeLoot.equipZombie((EntityZombie) (Object) this);
    }
}
