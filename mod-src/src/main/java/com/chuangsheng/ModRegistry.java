package com.chuangsheng;

import com.google.common.eventbus.Subscribe;
import net.minecraft.Block;
import net.minecraft.ItemStack;
import net.minecraft.MITEConstant;
import net.xiaoyu233.fml.reload.event.ItemRegistryEvent;
import net.xiaoyu233.fml.reload.event.RecipeRegistryEvent;

public class ModRegistry {
    public static ItemChuangShengSword chuangshengSword;
    public static CreativeTabChuangSheng creativeTab;

    @Subscribe
    public void onItemRegistry(ItemRegistryEvent event) {
        chuangshengSword = new ItemChuangShengSword();
        event.register(ChuangShengMod.MOD_ID, "chuangsheng:chuangsheng_zhijian", "chuangshengSword", chuangshengSword);
        creativeTab = new CreativeTabChuangSheng();
        chuangshengSword.setCreativeTab(creativeTab);
        ChuangShengMod.LOGGER.info("[chuangsheng] 已注册物品 创生之剑 itemID={}，专属创造栏 tab={}", chuangshengSword.itemID, creativeTab.getTabIndex());
        float blockBonus = chuangshengSword.getReachBonus(Block.stone, 0);
        float attackBonus = chuangshengSword.getReachBonus();
        float interactBonus = chuangshengSword.getReachBonus((net.minecraft.Entity) null);
        ChuangShengMod.LOGGER.info("[chuangsheng] 触及距离：方块 {}（{} + {}），攻击 {}（{} + {}），右键互动 {}（{} + {}）",
                String.format("%.2f", MITEConstant.player_block_reach + blockBonus), MITEConstant.player_block_reach, String.format("%.2f", blockBonus),
                String.format("%.2f", MITEConstant.player_attack_reach + attackBonus), MITEConstant.player_attack_reach, String.format("%.2f", attackBonus),
                String.format("%.2f", MITEConstant.player_entity_interaction_reach + interactBonus), MITEConstant.player_entity_interaction_reach, String.format("%.2f", interactBonus));
    }

    @Subscribe
    public void onRecipeRegistry(RecipeRegistryEvent event) {
        // 钻石剑摆法：中列自上而下 钻石块、钻石块、原木
        event.registerShapedRecipe(new ItemStack(chuangshengSword, 1), true,
                "X", "X", "S",
                Character.valueOf('X'), Block.blockDiamond,
                Character.valueOf('S'), Block.wood);
        ChuangShengMod.LOGGER.info("[chuangsheng] 已注册配方：钻石块x2 + 原木x1（铁工作台及以上）");
    }
}
