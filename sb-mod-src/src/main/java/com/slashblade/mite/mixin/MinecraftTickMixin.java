package com.slashblade.mite.mixin;

import com.slashblade.mite.BladeCharge;
import com.slashblade.mite.ItemBlade;

import net.minecraft.EntityPlayer;
import net.minecraft.ItemStack;
import net.minecraft.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 客户端每 tick 推进「居合蓄力」。
 *
 * <p>为什么不用 {@code Item.onUpdate}：MITE 的客户端不会对“只拿在手上、没被使用中”的
 * ItemStack 调 onUpdate（服务端才调），所以蓄力的 tick 计数必须挂在渲染/逻辑主循环上。
 */
@Mixin(Minecraft.class)
public abstract class MinecraftTickMixin {
    private static int slashblade$n;

    @Inject(method = "runTick", at = @At("TAIL"))
    private void slashblade$chargeTick(CallbackInfo ci) {
        if ((++slashblade$n % 20) == 0) {
            Minecraft mc0 = (Minecraft) (Object) this;
            EntityPlayer p0 = mc0.thePlayer;
            ItemStack st0 = p0 == null ? null : p0.getHeldItemStack();
            com.slashblade.mite.SlashBladeMiteMod.LOGGER.info("[slashblade-dbg] runTick n=" + slashblade$n
                    + " screen=" + (mc0.currentScreen == null ? "null" : mc0.currentScreen.getClass().getSimpleName())
                    + " held=" + (st0 == null ? "null" : st0.getItem().getClass().getName())
                    + " isBlade=" + (st0 != null && st0.getItem() instanceof ItemBlade)
                    + " charging=" + (p0 != null && com.slashblade.mite.BladeCharge.isCharging(p0)));
        }
        Minecraft mc = (Minecraft) (Object) this;
        if (mc.thePlayer == null || mc.theWorld == null || mc.currentScreen != null) {
            if (mc.thePlayer != null) {
                BladeCharge.reset(mc.thePlayer);
            }
            return;
        }
        EntityPlayer player = mc.thePlayer;
        ItemStack stack = player.getHeldItemStack();
        if (stack == null || !(stack.getItem() instanceof ItemBlade)) {
            BladeCharge.reset(player);
            return;
        }
        ItemBlade blade = (ItemBlade) stack.getItem();
        boolean pressed = mc.gameSettings != null && mc.gameSettings.keyBindUseItem.pressed;
        BladeCharge.tick(player, stack, pressed, blade.canUseSpecialAttackNow(stack, player));
    }
}