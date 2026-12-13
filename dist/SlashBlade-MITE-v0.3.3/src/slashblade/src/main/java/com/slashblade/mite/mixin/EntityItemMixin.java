package com.slashblade.mite.mixin;

import com.slashblade.mite.ItemBlade;
import com.slashblade.mite.entity.EntityStuckBlade;

import net.minecraft.EntityItem;
import net.minecraft.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 掉落物形态转换：拔刀剑的物品实体在第一个 tick 就换成插地实体（1.7.10
 * ItemSlashBlade.onEntityItemUpdate 的移植）。服务端执行，替换后原物品实体立即销毁。
 */
@Mixin(EntityItem.class)
public class EntityItemMixin {

    @Inject(method = "onUpdate", at = @At("HEAD"), cancellable = true)
    private void slashblade$becomeStuckBlade(CallbackInfo ci) {
        EntityItem self = (EntityItem) (Object) this;
        if (self.worldObj == null || self.worldObj.isRemote || self.isDead) {
            return;
        }
        ItemStack stack = self.getEntityItem();
        if (stack == null || !(stack.getItem() instanceof ItemBlade)) {
            return;
        }
        EntityStuckBlade blade = EntityStuckBlade.spawn(self.worldObj, self.posX, self.posY, self.posZ, stack);
        blade.motionX = self.motionX;
        blade.motionY = self.motionY;
        blade.motionZ = self.motionZ;
        self.setDead();
        ci.cancel();
    }
}
