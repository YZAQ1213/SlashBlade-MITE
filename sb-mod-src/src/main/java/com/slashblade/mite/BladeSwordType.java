package com.slashblade.mite;

import java.util.EnumSet;

import net.minecraft.ItemStack;
import net.minecraft.NBTTagCompound;

/**
 * 1.6.2 ItemSlashBlade.SwordType（:805-860）的移植：一把刀的“状态类型”。
 * 它决定伤害（折断/封印锁 2 点、噬魂者/修罗加成）、判定盒大小，以及有没有刀鞘。
 *
 * 原版把这些状态写进刀的 NBT，这里沿用同样的键名，以后接妖刀/封印/耀魂系统时数值会自然生效。
 */
public enum BladeSwordType {
    Broken,
    Perfect,
    Enchanted,
    Bewitched,
    SoulEeater,
    FiercerEdge,
    NoScabbard,
    Sealed;

    public static final String KEY_BROKEN = "isBroken";
    public static final String KEY_NO_SCABBARD = "isNoScabbard";
    public static final String KEY_SEALED = "isSealed";
    /** 印刀标记：没有真实附魔、但原版注册时就当妖刀处理的刀（1.7.10 IsDefaultBewitched）。 */
    public static final String KEY_ENCHANTED = "isEnchanted";
    public static final String KEY_PROUD_SOUL = "ProudSoul";
    public static final String KEY_KILL_COUNT = "killCount";
    public static final String KEY_REPAIR_COUNT = "RepairCounter";

    /** 1.6.2 的 1000 点门槛。 */
    public static final int PROUD_SOUL_THRESHOLD = 1000;
    public static final int KILL_COUNT_THRESHOLD = 1000;

    public static EnumSet<BladeSwordType> of(ItemStack stack) {
        EnumSet<BladeSwordType> result = EnumSet.noneOf(BladeSwordType.class);
        if (stack == null || !(stack.getItem() instanceof ItemBlade)) {
            return result;
        }
        String visual = ((ItemBlade) stack.getItem()).getBladeVisualName();

        if (isVariant(visual, "_seald") || flag(stack, KEY_SEALED)) {
            result.add(Sealed);
        } else if (stack.isItemEnchanted() || flag(stack, KEY_ENCHANTED)) {
            result.add(Enchanted);
            if (stack.hasDisplayName()) {
                result.add(Bewitched);
            }
        }

        if (stack.getItemDamage() == 0 && !result.contains(Sealed)) {
            result.add(Perfect);
        }

        if (isVariant(visual, "_broken")) {
            // 我们自己的“折断刀”是独立物品，永远算折断，不走原版“满耐久即完美”的豁免
            result.add(Broken);
        } else if (flag(stack, KEY_BROKEN) && !result.contains(Perfect)) {
            result.add(Broken);
        }

        if (intTag(stack, KEY_PROUD_SOUL) >= PROUD_SOUL_THRESHOLD) {
            result.add(SoulEeater);
        }
        if (intTag(stack, KEY_KILL_COUNT) >= KILL_COUNT_THRESHOLD) {
            result.add(FiercerEdge);
        }
        if (isVariant(visual, "_naked") || flag(stack, KEY_NO_SCABBARD)) {
            result.add(NoScabbard);
        }
        return result;
    }

    public static boolean isVariant(String visualName, String suffix) {
        return visualName != null && visualName.endsWith(suffix);
    }

    public static int intTag(ItemStack stack, String key) {
        NBTTagCompound tag = stack == null ? null : stack.getTagCompound();
        return tag == null ? 0 : tag.getInteger(key);
    }

    public static void addIntTag(ItemStack stack, String key, int amount) {
        if (stack == null || amount == 0) {
            return;
        }
        NBTTagCompound tag = stack.getTagCompound();
        if (tag == null) {
            tag = new NBTTagCompound();
            stack.setTagCompound(tag);
        }
        tag.setInteger(key, Math.max(0, tag.getInteger(key) + amount));
    }

    public static boolean flag(ItemStack stack, String key) {
        NBTTagCompound tag = stack == null ? null : stack.getTagCompound();
        return tag != null && tag.getBoolean(key);
    }
}
