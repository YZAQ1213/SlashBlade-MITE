package com.slashblade.mite.mixin;

import com.slashblade.mite.BladeSoul;
import com.slashblade.mite.BladeSwordType;
import com.slashblade.mite.ItemBlade;
import com.slashblade.mite.SlashBladeMiteMod;
import com.slashblade.mite.SlashBladeRegistry;
import com.slashblade.mite.block.TileEntityBladeStand;
import com.slashblade.mite.client.BladeRankHud;

import net.minecraft.Enchantment;
import net.minecraft.EnchantmentHelper;
import net.minecraft.GuiIngame;
import net.minecraft.ItemStack;
import net.minecraft.MathHelper;
import net.minecraft.Minecraft;
import net.minecraft.TileEntity;
import net.minecraft.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 把风格等级 HUD 挂到原版 HUD 绘制的最后一步。 */
@Mixin(GuiIngame.class)
public class GuiIngameMixin {
    /** 仅开发期用：-Dslashblade.debug.stand=1 时在玩家面前摆好两个刀挂台，方便核对渲染。 */
    private static boolean slashblade$standDebugDone;
    /** 仅开发期用：-Dslashblade.debug.soul=1 时校验耀魂附魔池与转移规则。 */
    private static boolean slashblade$soulDebugDone;
    /** 不依赖世界/服务端，直接在客户端跑一遍纯逻辑自检。 */
    private static void slashblade$soulDebug() {
        if (System.getProperty("slashblade.debug.soul") == null || slashblade$soulDebugDone) {
            return;
        }
        slashblade$soulDebugDone = true;
        ItemStack blade = new ItemStack(SlashBladeRegistry.BLADES[1], 1);
        BladeSwordType.addIntTag(blade, BladeSwordType.KEY_PROUD_SOUL, 100);
        ItemStack soul = new ItemStack(SlashBladeRegistry.tinyBladeSoul, 1);
        soul.addEnchantment(Enchantment.sharpness, 2);
        int applied = BladeSoul.transferEnchantments(blade, soul);
        StringBuilder names = new StringBuilder();
        Enchantment[] pool = BladeSoul.weaponEnchantments();
        for (Enchantment enchantment : pool) {
            if (names.length() > 0) {
                names.append(',');
            }
            names.append(enchantment.effectId).append(':').append(enchantment.getClass().getSimpleName());
        }
        SlashBladeMiteMod.LOGGER.info("[slashblade] DEBUG soul: 池大小={} 转移条数={} 锋利等级={} ProudSoul={} 池={}",
                Integer.valueOf(pool.length), Integer.valueOf(applied),
                Integer.valueOf(EnchantmentHelper.getEnchantmentLevel(Enchantment.sharpness, blade)),
                Integer.valueOf(BladeSwordType.intTag(blade, BladeSwordType.KEY_PROUD_SOUL)), names.toString());
    }

    @Inject(method = "renderGameOverlay", at = @At("RETURN"))
    private void slashblade$rankHud(float partialTicks, boolean hasScreen, int mouseX, int mouseY, CallbackInfo ci) {
        BladeRankHud.render();
        slashblade$soulDebug();
        if (System.getProperty("slashblade.debug.stand") == null || slashblade$standDebugDone) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        if (mc == null || mc.thePlayer == null || mc.theWorld == null) {
            return;
        }
        slashblade$standDebugDone = true;
        World w = mc.theWorld;
        mc.thePlayer.rotationYaw = 180.0F;
        mc.thePlayer.rotationPitch = 12.0F;
        int y = MathHelper.floor_double(mc.thePlayer.posY);
        int px = MathHelper.floor_double(mc.thePlayer.posX);
        int pz = MathHelper.floor_double(mc.thePlayer.posZ);
        int x1 = px - 1;
        int z1 = pz - 3;
        int x2 = px + 1;
        int z2 = pz - 3;
        w.setBlock(x1, y, z1, SlashBladeRegistry.standFlat.blockID);
        w.setBlock(x2, y, z2, SlashBladeRegistry.standUpright.blockID);
        TileEntity te = w.getBlockTileEntity(x1, y, z1);
        if (te instanceof TileEntityBladeStand) {
            ((TileEntityBladeStand) te).setBladeStack(new ItemStack(SlashBladeRegistry.BLADES[0], 1));
        }
        TileEntity te2 = w.getBlockTileEntity(x2, y, z2);
        if (te2 instanceof TileEntityBladeStand) {
            ((TileEntityBladeStand) te2).setBladeStack(new ItemStack(SlashBladeRegistry.BLADES[1], 1));
        }
    }
}