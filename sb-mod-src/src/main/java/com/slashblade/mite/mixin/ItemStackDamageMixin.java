package com.slashblade.mite.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.slashblade.mite.BladeSwordType;
import com.slashblade.mite.ItemBlade;

import net.minecraft.DamageSource;
import net.minecraft.EntityLivingBase;
import net.minecraft.ItemDamageResult;
import net.minecraft.ItemStack;

/**
 * 折断刀不再掉耐久：MITE 的耐久扣减入口是
 * {@code ItemStack.tryDamageItem(DamageSource, int, EntityLivingBase)}（ItemStack.java:376），
 * 折断态已经在 maxDamage（耐久 0），继续扣就会反复触发"损毁"回调、把 NBT 反复重置，
 * 所以这里直接短路返回 null（MITE 视 null 为"没扣到耐久"）。
 */
@Mixin(ItemStack.class)
public abstract class ItemStackDamageMixin {
    /**
     * 改名后的刀只显示玩家输入的名字。
     *
     * MITE 的 {@code getMITEStyleDisplayName()} 把所有改过名的物品显示成
     * {@code 基础名 "自定义名"}，放在拔刀剑上就成了"无铭刀「木偶」 "没有实现修复""，
     * 看起来像两次改名被拼接在一起。这里让拔刀剑直接返回 NBT 里的自定义名。
     */
    @Inject(method = "getMITEStyleDisplayName", at = @At("HEAD"), cancellable = true)
    private void slashblade$plainCustomName(CallbackInfoReturnable<String> cir) {
        ItemStack self = (ItemStack) (Object) this;
        if (self.getItem() instanceof ItemBlade && self.hasDisplayName()) {
            cir.setReturnValue(self.getDisplayName());
        }
    }

    @Inject(method = "tryDamageItem(Lnet/minecraft/DamageSource;ILnet/minecraft/EntityLivingBase;)Lnet/minecraft/ItemDamageResult;",
            at = @At("HEAD"), cancellable = true)
    private void slashblade$noDamageWhenBroken(DamageSource source, int amount, EntityLivingBase owner,
            CallbackInfoReturnable<ItemDamageResult> cir) {
        ItemStack self = (ItemStack) (Object) this;
        if (self.getItem() instanceof ItemBlade && BladeSwordType.flag(self, BladeSwordType.KEY_BROKEN)) {
            cir.setReturnValue(null);
        }
    }
}
