package moddedmite.ohmycommands.util;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import net.minecraft.BiomeGenBase;
import net.minecraft.Block;
import net.minecraft.CommandBase;
import net.minecraft.Curse;
import net.minecraft.Enchantment;
import net.minecraft.EntityList;
import net.minecraft.ICommandSender;
import net.minecraft.Item;
import net.minecraft.Potion;

/**
 * 修补版：原版把所有内部名硬切 substring(5/7/12)（假设都有 item. / potion. / enchantment. 前缀），
 * 遇到长度不足的内部名（实测 "mesh"，长 4）直接 StringIndexOutOfBoundsException，
 * 而调用点在"按键 -> 补全请求"路径上，会崩掉整个集成服务器。
 * 这里统一走 safe()：切不出来就当空串（该条目只是不出现在补全里），其余逻辑保持原样。
 */
public class NameIDTranslator {
    private static String safe(String value, int begin) {
        if (value == null) {
            return "";
        }
        return value.length() >= begin ? value.substring(begin) : "";
    }

    public static BiomeGenBase getBiomeByText(ICommandSender iCommandSender, String text) {
        for (BiomeGenBase biomeGenBase : BiomeGenBase.biomeList) {
            if (biomeGenBase == null || !biomeGenBase.biomeName.replace(" ", "").equalsIgnoreCase(text)) continue;
            return biomeGenBase;
        }
        return BiomeGenBase.biomeList[CommandBase.parseInt((ICommandSender)iCommandSender, (String)text)];
    }

    public static String[] getBiomeTexts() {
        return (String[])Arrays.stream(BiomeGenBase.biomeList).filter(Objects::nonNull).map(x -> x.biomeName.replace(" ", "")).filter(x -> !x.startsWith("Sky") && !x.startsWith("Hell") && !x.startsWith("Underworld")).toArray(String[]::new);
    }

    public static Enchantment getEnchantmentByText(ICommandSender iCommandSender, String text) {
        for (Enchantment enchantment : Enchantment.enchantmentsList) {
            if (enchantment == null || !safe(enchantment.getName().replace(" ", ""), 12).equalsIgnoreCase(text)) continue;
            return enchantment;
        }
        return Enchantment.enchantmentsList[CommandBase.parseInt((ICommandSender)iCommandSender, (String)text)];
    }

    public static String[] getEnchantmentTexts() {
        return (String[])Arrays.stream(Enchantment.enchantmentsList).filter(Objects::nonNull).map(x -> x.getName().replace(" ", "")).map(x -> safe(x, 12)).toArray(String[]::new);
    }

    public static String[] filterEnchantmentTexts(Item item) {
        return (String[])Arrays.stream(Enchantment.enchantmentsList).filter(Objects::nonNull).filter(enchantment -> enchantment.canEnchantItem(item)).map(x -> x.getName().replace(" ", "")).map(x -> safe(x, 12)).toArray(String[]::new);
    }

    public static int getBlockIDByText(ICommandSender iCommandSender, String text) {
        for (Block block : Block.blocksList) {
            if (block == null || !safe(block.getUnlocalizedName().replace(" ", ""), 5).equalsIgnoreCase(text)) continue;
            return block.blockID;
        }
        return CommandBase.parseInt((ICommandSender)iCommandSender, (String)text);
    }

    public static String[] getBlockTexts() {
        return (String[])Arrays.stream(Block.blocksList).filter(Objects::nonNull).map(x -> x.getUnlocalizedName().replace(" ", "")).map(x -> safe(x, 5)).toArray(String[]::new);
    }

    public static Item getItemByText(ICommandSender iCommandSender, String text) {
        for (Item item : Item.itemsList) {
            if (item == null) continue;
            return item;
        }
        return Item.getItem((int)CommandBase.parseInt((ICommandSender)iCommandSender, (String)text));
    }

    public static String[] getStackTexts() {
        return (String[])Arrays.stream(Item.itemsList).filter(Objects::nonNull).map(x -> x.getUnlocalizedName().replace(" ", "")).map(x -> safe(x, 5)).toArray(String[]::new);
    }

    public static Potion getEffectIdByText(ICommandSender iCommandSender, String text) {
        for (Potion potionType : Potion.potionTypes) {
            if (potionType == null || !safe(potionType.getName().replace(" ", ""), 7).equalsIgnoreCase(text)) continue;
            return potionType;
        }
        return Potion.potionTypes[CommandBase.parseInt((ICommandSender)iCommandSender, (String)text)];
    }

    public static String[] getEffectTexts() {
        return (String[])Arrays.stream(Potion.potionTypes).filter(Objects::nonNull).map(x -> x.getName().replace(" ", "")).map(x -> safe(x, 7)).toArray(String[]::new);
    }

    public static String[] getEntityTexts() {
        List entries = EntityList.entries;
        return (String[])entries.stream().map(x -> ((net.minecraft.EntityListEntry)x).name).toArray(String[]::new);
    }

    public static Curse getCurseByText(ICommandSender iCommandSender, String text) {
        for (Curse curse : Curse.cursesList) {
            if (curse == null || !curse.key.equalsIgnoreCase(text)) continue;
            return curse;
        }
        return Curse.cursesList[CommandBase.parseIntBounded((ICommandSender)iCommandSender, (String)text, (int)0, (int)Curse.cursesList.length)];
    }

    public static String[] getCurseTexts() {
        return (String[])Arrays.stream(Curse.cursesList).filter(Objects::nonNull).map(x -> x.key).toArray(String[]::new);
    }
}
