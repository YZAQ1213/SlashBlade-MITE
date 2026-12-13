package com.slashblade.mite;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;

import net.minecraft.Enchantment;
import net.minecraft.EnchantmentHelper;
import net.minecraft.Item;
import net.minecraft.ItemStack;

/**
 * 耀魂（ProudSoul 系材料）与拔刀剑之间的交互规则。
 *
 * <p>对应 1.7.10 的两段逻辑：
 * <ul>
 *   <li>{@code ItemSWaeponMaterial.onLeftClickEntity}（:346-409）：耀魂上的附魔转移到刀挂台上的刀，
 *       已有同级附魔则 +1 级，封顶该附魔最大等级；</li>
 *   <li>{@code ItemSlashBlade.dropItemDestructed}（:324-326）：刀断裂时掉落带随机附魔的破碎耀魂，
 *       随机池取「全部武器附魔」（1.7.10 {@code EnchantHelper.initEnchantmentList} 用
 *       {@code ench.type.canEnchantItem(Items.iron_sword)} 建池）。</li>
 * </ul>
 * 本模组另外把「无附魔耀魂」定义成可喂给刀补 ProudSoul 的燃料，数值按耀魂等级逐级翻倍。
 */
public final class BladeSoul {
    private BladeSoul() {
    }

    /** 全部武器附魔的缓存。 */
    private static Enchantment[] weaponEnchantments;

    /** 是否属于耀魂素材（耀魂碎片 / 破碎的耀魂 / 耀魂铁锭 / 宝珠 / 结晶 / 偏方三八面体）。 */
    public static boolean isSoul(ItemStack stack) {
        if (stack == null) {
            return false;
        }
        Item item = stack.getItem();
        return item != null && (item == SlashBladeRegistry.proudSoul
                || item == SlashBladeRegistry.tinyBladeSoul
                || item == SlashBladeRegistry.ingotBladeSoul
                || item == SlashBladeRegistry.sphereBladeSoul
                || item == SlashBladeRegistry.crystalBladeSoul
                || item == SlashBladeRegistry.octahedronBladeSoul);
    }

    /** 一颗耀魂能补的 ProudSoul。破碎的耀魂 50 起，每升一级材料翻倍。 */
    public static int valueOf(ItemStack soul) {
        if (soul == null) {
            return 0;
        }
        Item item = soul.getItem();
        if (item == SlashBladeRegistry.octahedronBladeSoul) {
            return 1600;
        }
        if (item == SlashBladeRegistry.crystalBladeSoul) {
            return 800;
        }
        if (item == SlashBladeRegistry.sphereBladeSoul) {
            return 400;
        }
        if (item == SlashBladeRegistry.ingotBladeSoul) {
            return 200;
        }
        if (item == SlashBladeRegistry.proudSoul) {
            return 100;
        }
        if (item == SlashBladeRegistry.tinyBladeSoul) {
            return 50;
        }
        return 0;
    }

    /**
     * 把耀魂上的附魔转移/强化到刀上：每条附魔等级 +1，封顶该附魔的最大等级。
     * 耀魂自身只读，调用方负责扣掉一颗。
     *
     * @return 实际提升的附魔条数（0 表示刀上这些附魔都已经满级）
     */
    public static int transferEnchantments(ItemStack blade, ItemStack soul) {
        if (blade == null || soul == null || !soul.isItemEnchanted()) {
            return 0;
        }
        Map bladeEnchants = EnchantmentHelper.getEnchantmentsMap(blade);
        Map soulEnchants = EnchantmentHelper.getEnchantmentsMap(soul);
        int applied = 0;
        for (Object key : soulEnchants.keySet()) {
            int id = ((Integer) key).intValue();
            if (id < 0 || id >= Enchantment.enchantmentsList.length) {
                continue;
            }
            Enchantment enchantment = Enchantment.enchantmentsList[id];
            if (enchantment == null) {
                continue;
            }
            int maxLevel = Math.max(1, enchantment.getNumLevels());
            int current = bladeEnchants.containsKey(Integer.valueOf(id))
                    ? ((Integer) bladeEnchants.get(Integer.valueOf(id))).intValue() : 0;
            if (current >= maxLevel) {
                continue;
            }
            int next = Math.min(maxLevel, Math.max(1, current + 1));
            bladeEnchants.put(Integer.valueOf(id), Integer.valueOf(next));
            applied++;
        }
        if (applied > 0) {
            EnchantmentHelper.setEnchantments(bladeEnchants, blade);
        }
        return applied;
    }

    /**
     * 耀魂随机附魔池 = 全部武器附魔：能附到铁剑上的都算，
     * 另外把 1.7.10 耀魂稀有池里的击退 / 耐久也算进来（MITE 把击退限制到了战锤类）。
     */
    public static Enchantment[] weaponEnchantments() {
        if (weaponEnchantments != null) {
            return weaponEnchantments;
        }
        List<Enchantment> pool = new ArrayList<Enchantment>();
        Item sampleSword = Item.swordIron;
        for (Enchantment enchantment : Enchantment.enchantmentsList) {
            if (enchantment == null || pool.contains(enchantment)) {
                continue;
            }
            boolean weapon = sampleSword != null && enchantment.canEnchantItem(sampleSword);
            if (weapon || enchantment == Enchantment.knockback || enchantment == Enchantment.unbreaking) {
                pool.add(enchantment);
            }
        }
        weaponEnchantments = pool.toArray(new Enchantment[pool.size()]);
        return weaponEnchantments;
    }

    /** 随机一条武器附魔（池空时返回 null）。 */
    public static Enchantment randomWeaponEnchantment(Random rand) {
        Enchantment[] pool = weaponEnchantments();
        return pool.length == 0 ? null : pool[rand.nextInt(pool.length)];
    }
}
