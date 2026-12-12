package com.chuangsheng;

import net.minecraft.Entity;
import net.minecraft.ItemSword;
import net.minecraft.Material;
import net.minecraft.MITEConstant;

/**
 * 创生之剑：耐久 6400000，攻击力 10000000，触及距离 5。
 * 材质使用 iron 以便 MITE 的 RecipeHelper 自动把工作台等级要求定为铁工作台及以上。
 *
 * MITE 的触及距离分三种：
 *  - 方块：MITEConstant.player_block_reach(2.75) + 物品的方块触及加成
 *  - 近战攻击：MITEConstant.player_attack_reach(1.5) + getReachBonus()
 *  - 右键实体互动：MITEConstant.player_entity_interaction_reach(2.5) + getReachBonus(Entity)
 * 方块版方法在 Item 里是 final，只能在 ItemReachMixin 里拦截。
 */
public class ItemChuangShengSword extends ItemSword {
    public static final int ITEM_ID = 26000;
    public static final int MAX_DURABILITY = 6400000;
    public static final float ATTACK_DAMAGE = 10000000.0F;
    public static final float REACH = 5.0F;

    public static final float BLOCK_REACH_BONUS = REACH - MITEConstant.player_block_reach;
    public static final float ATTACK_REACH_BONUS = REACH - MITEConstant.player_attack_reach;
    public static final float INTERACTION_REACH_BONUS = REACH - MITEConstant.player_entity_interaction_reach;

    public ItemChuangShengSword() {
        super(ITEM_ID, Material.iron);
        this.setMaxDamage(MAX_DURABILITY);
        // ItemTool 构造期用 getCombinedDamageVsEntity() 赋值，那时子类字段未初始化（读到 0），
        // attackDamage 属性因此为 0；必须在这里补写回来。
        this.damageVsEntity = ATTACK_DAMAGE;
        this.setUnlocalizedName("chuangshengSword");
    }

    @Override
    public float getBaseDamageVsEntity() {
        return ATTACK_DAMAGE;
    }

    @Override
    public float getCombinedDamageVsEntity() {
        return ATTACK_DAMAGE;
    }

    /** 近战攻击触及加成：1.5 + 3.5 = 5。 */
    @Override
    public float getReachBonus() {
        return ATTACK_REACH_BONUS;
    }

    /** 右键实体互动触及加成：2.5 + 2.5 = 5。 */
    @Override
    public float getReachBonus(Entity entity) {
        return INTERACTION_REACH_BONUS;
    }

    @Override
    public String getItemDisplayName(net.minecraft.ItemStack item_stack) {
        return "创生之剑";
    }
}
