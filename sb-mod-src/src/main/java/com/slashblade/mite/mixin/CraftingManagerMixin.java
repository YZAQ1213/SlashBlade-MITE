package com.slashblade.mite.mixin;

import com.slashblade.mite.ItemBlade;
import net.minecraft.CraftingManager;
import net.minecraft.ItemStack;
import net.minecraft.Material;
import net.minecraft.ShapedRecipes;
import net.minecraft.ShapelessRecipes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 拔刀剑的工作台门槛。
 *
 * RecipeHelper 只在“输出物含金属”时才设 material_to_check_tool_bench_hardness_against，
 * 木刀 / 石刀 / 钻石刀 / 金刀因此不带门槛（背包里就能合成），艾德曼刀等处也不一定合意。
 * 这里在 CraftingManager 构造完成时统一修正：
 *   1. ItemBlade 带 benchOverride 的，直接按覆盖值设置（山吹→铁、金刚→远古金属、折断阎魔刀→艾德曼）；
 *   2. 其余没有门槛的木/石系刀补成 Material.flint（背包不能合成，燧石工作台及以上可合成）。
 */
@Mixin(CraftingManager.class)
public class CraftingManagerMixin {
    @Inject(method = "<init>", at = @At("RETURN"))
    private void slashblade$gateBlades(CallbackInfo ci) {
        CraftingManager self = (CraftingManager) (Object) this;
        for (Object recipe : self.getRecipeList()) {
            if (recipe instanceof ShapedRecipes) {
                ShapedRecipes shaped = (ShapedRecipes) recipe;
                applyGate(shaped.getRecipeOutput(), shaped.getMaterialToCheckToolBenchHardnessAgainst(),
                        shaped::setMaterialToCheckToolBenchHardnessAgainst);
            } else if (recipe instanceof ShapelessRecipes) {
                ShapelessRecipes shapeless = (ShapelessRecipes) recipe;
                applyGate(shapeless.getRecipeOutput(), shapeless.getMaterialToCheckToolBenchHardnessAgainst(),
                        shapeless::setMaterialToCheckToolBenchHardnessAgainst);
            }
        }
        slashblade$dumpBladeRecipes(self);
    }

    private static void applyGate(ItemStack output, Material current, java.util.function.Consumer<Material> setter) {
        if (output == null || !(output.getItem() instanceof ItemBlade)) return;
        Material override = ((ItemBlade) output.getItem()).getBenchOverride();
        if (override != null) {
            if (current != override) setter.accept(override);
        } else if (current == null) {
            setter.accept(Material.flint);
        }
    }

    /** 启动自检：把本 mod 每条刀配方的“工作台门槛 / 合成时长”打进日志，方便核对发展曲线。 */
    private static void slashblade$dumpBladeRecipes(CraftingManager self) {
        int count = 0;
        for (Object recipe : self.getRecipeList()) {
            if (!(recipe instanceof ShapedRecipes)) continue;
            ShapedRecipes shaped = (ShapedRecipes) recipe;
            ItemStack out = shaped.getRecipeOutput();
            if (out == null || !(out.getItem() instanceof ItemBlade)) continue;
            Material bench = shaped.getMaterialToCheckToolBenchHardnessAgainst();
            count++;
            System.out.println("[slashblade] recipe#" + count
                    + " " + out.getItem().getUnlocalizedName()
                    + " bench=" + (bench == null ? "none" : bench.getCapitalizedName())
                    + " diff=" + shaped.getUnmodifiedDifficulty());
        }
        System.out.println("[slashblade] 刀配方自检：共 " + count + " 条");
    }
}
