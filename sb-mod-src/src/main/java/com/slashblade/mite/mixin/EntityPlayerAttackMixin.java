package com.slashblade.mite.mixin;

import java.util.EnumSet;

import com.slashblade.mite.BladeCombo;
import com.slashblade.mite.BladeGuard;
import com.slashblade.mite.BladeStyle;
import com.slashblade.mite.BladeSwordType;
import com.slashblade.mite.ItemBlade;

import net.minecraft.Damage;
import net.minecraft.Entity;
import net.minecraft.EntityDamageResult;
import net.minecraft.EntityPlayer;
import net.minecraft.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 左键攻击：走原版 onLeftClickEntity 逻辑（1.7.10 ItemSlashBlade:1110-1147）。
 * MITE 的 Item 没有 onLeftClickEntity，只能注入 EntityPlayer.attackTargetEntityWithCurrentItem。
 *
 * 另外两处是 1.6.2 伤害体系的落点：
 *   · 风格等级折算后的总伤害（updateAttackAmplifier :863-899）
 *   · 受伤掉半级风格进度（StylishRankManager :235-251）
 */
@Mixin(EntityPlayer.class)
public class EntityPlayerAttackMixin {
    @Inject(method = "attackTargetEntityWithCurrentItem", at = @At("HEAD"), cancellable = true)
    private void slashblade$combo(Entity target, CallbackInfo ci) {
        EntityPlayer self = (EntityPlayer) (Object) this;
        ItemStack held = self.getHeldItemStack();
        if (held != null && held.getItem() instanceof ItemBlade) {
            if (BladeCombo.leftClick(self, target)) {
                ci.cancel();
            }
        }
    }

    @Inject(method = "calcRawMeleeDamageVs(Lnet/minecraft/Entity;ZZ)F", at = @At("RETURN"), cancellable = true)
    private void slashblade$rankDamage(Entity target, boolean flag1, boolean flag2, CallbackInfoReturnable<Float> cir) {
        EntityPlayer self = (EntityPlayer) (Object) this;
        ItemStack held = self.getHeldItemStack();
        if (held == null || !(held.getItem() instanceof ItemBlade)) {
            return;
        }
        if (BladeSwordType.of(held).contains(BladeSwordType.Broken)
                || BladeSwordType.of(held).contains(BladeSwordType.Sealed)) {
            // 折断/封印：绝对 1 点（按比例折算会被面板/附魔放大，达不到“伤害降低至 1”）
            cir.setReturnValue(Float.valueOf(1.0F));
            return;
        }
        float base = ((ItemBlade) held.getItem()).getBladeBaseDamage();
        if (base <= 0.0F) {
            return;
        }
        float desired = BladeStyle.weaponDamage(self, held, base);
        if (desired == base) {
            return;
        }
        Float raw = cir.getReturnValue();
        if (raw == null) {
            return;
        }
        cir.setReturnValue(raw.floatValue() * (desired / base));
    }

    /**
     * 受伤：先判“见切り格挡”（1.7.10 JustGuard），挡住就直接让 attackEntityFrom 返回 null
     * （MITE 里 null 就是取消伤害），挡不住才走风格掉点。
     */
    @Inject(method = "attackEntityFrom(Lnet/minecraft/Damage;)Lnet/minecraft/EntityDamageResult;", at = @At("HEAD"), cancellable = true)
    private void slashblade$onHurt(Damage damage, CallbackInfoReturnable<EntityDamageResult> cir) {
        EntityPlayer self = (EntityPlayer) (Object) this;
        if (BladeGuard.tryGuard(self, damage)) {
            cir.setReturnValue(null);
            cir.cancel();
            return;
        }
        BladeStyle.onHurt(self);
    }
}
