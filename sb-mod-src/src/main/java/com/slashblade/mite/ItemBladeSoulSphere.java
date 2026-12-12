package com.slashblade.mite;

import java.util.List;

import com.slashblade.mite.sa.SpecialAttacks;

import net.minecraft.CreativeTabs;
import net.minecraft.EntityPlayer;
import net.minecraft.EnumChatFormatting;
import net.minecraft.ItemStack;
import net.minecraft.Slot;

/**
 * 耀魂宝珠（1.7.10 ItemSWaeponMaterial 的 damage=2 分支）。
 *
 * <p>带 {@code SpecialAttackType} 的宝珠是「技能宝珠」：把它喂给刀挂台上的刀，
 * 就能让刀改用这颗珠子记录的 SA（对应 1.7.10 里用宝珠左键刀挂台）。
 * 创造栏里每个 SA 各有一颗这样的球。
 */
public class ItemBladeSoulSphere extends ItemBladeMaterial {
    public ItemBladeSoulSphere(int itemId) {
        super(itemId, "slashblade:sphere_bladesoul");
    }

    /**
     * 创造出「带 SA 的球」：和普通球是同一个物品，只靠 NBT 区分。
     *
     * <p>用实例而不是 {@code SlashBladeRegistry.sphereBladeSoul} —— EMI 会在注册刚结束时
     * 从另一个线程调 getSubItems，那时静态字段还没赋值。
     */
    public ItemStack saSphere(int saId) {
        ItemStack stack = new ItemStack(this, 1);
        SpecialAttacks.setId(stack, saId);
        return stack;
    }

    @Override
    @SuppressWarnings({ "rawtypes", "unchecked" })
    public void getSubItems(int itemID, CreativeTabs tab, List list) {
        list.add(new ItemStack(this, 1));
        if (tab != this.getCreativeTab()) {
            return;
        }
        // 每个 SA 一颗技能宝珠（1.7.10 在创造栏里就是这么铺的）
        for (int i = 0; i < SpecialAttacks.size(); i++) {
            list.add(this.saSphere(i));
        }
    }

    @Override
    @SuppressWarnings({ "rawtypes", "unchecked" })
    public void addInformation(ItemStack stack, EntityPlayer player, List info, boolean extended, Slot slot) {
        super.addInformation(stack, player, info, extended, slot);
        int id = SpecialAttacks.idOf(stack);
        if (id >= 0) {
            info.add(EnumChatFormatting.AQUA + "SA : " + SpecialAttacks.nameOf(id));
            info.add(EnumChatFormatting.DARK_GRAY + "放到刀挂台上喂给刀，就能换掉它的 SA");
        }
    }
}
