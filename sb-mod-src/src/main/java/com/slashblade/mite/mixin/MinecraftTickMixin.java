package com.slashblade.mite.mixin;

import com.slashblade.mite.BladeCharge;
import com.slashblade.mite.ItemBlade;

import net.minecraft.EntityPlayer;
import net.minecraft.ItemStack;
import net.minecraft.Minecraft;
import net.minecraft.ServerPlayer;
import net.minecraft.server.MinecraftServer;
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
    private static boolean slashblade$tfTested;
    private static int slashblade$tfTestPhase;
    private static int slashblade$tfTestWait;

    @Inject(method = "runTick", at = @At("TAIL"))
    private void slashblade$chargeTick(CallbackInfo ci) {
        Minecraft mc = (Minecraft) (Object) this;
        String tfTest = System.getProperty("slashblade.tf.test");
        if (tfTest != null) {
            MinecraftServer server = MinecraftServer.getServer();
            if (server != null && !server.getConfigurationManager().playerEntityList.isEmpty()) {
                ServerPlayer sp = (ServerPlayer) server.getConfigurationManager().playerEntityList.get(0);
                if (slashblade$tfTestPhase == 0 && !slashblade$tfTested) {
                    slashblade$tfTested = true;
                    slashblade$tfTestPhase = 1;
                    int id = Integer.parseInt(tfTest);
                    sp.travelToDimension(id);
                    System.out.println("[tftest] phase1 travelToDimension(" + id + ") requested");
                } else if (slashblade$tfTestPhase == 1 && sp.dimension == Integer.parseInt(tfTest)
                        && ++slashblade$tfTestWait > 200) {
                    slashblade$tfTestPhase = 2;
                    sp.travelToDimension(0);
                    System.out.println("[tftest] phase2 travelToDimension(0) from dim=" + sp.dimension);
                }
            }
        }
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