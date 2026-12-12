package com.slashblade.mite;

import com.google.common.eventbus.Subscribe;
import net.minecraft.Block;
import net.minecraft.FurnaceRecipes;
import net.minecraft.Item;
import net.minecraft.ItemStack;
import net.minecraft.Material;
import net.xiaoyu233.fml.reload.event.RecipeRegistryEvent;

/**
 * 拔刀剑配方树（MITE 工作台等级 + 1.7.10 原配方的再设计）。
 *
 * 工作台门槛默认由 RecipeHelper 按“输出物材质”推导：
 *   铁 → 铁工作台、远古金属 → 远古金属工作台、秘银 → 秘银工作台、艾德曼 → 艾德曼工作台。
 * 木系 / 石系刀不含金属，RecipeHelper 不会设门槛，由 CraftingManagerMixin 统一补成
 * Material.flint（背包不能合成，燧石工作台及以上可合成）。
 *
 * 配方材料优先用 MITE 已有物品，按“燧石 → 铁 → 远古金属/秘银 → 艾德曼”的发展曲线递进，
 * 而不是原版的木-铁-钻石三段式。
 */
public class BladeRecipes {
    @Subscribe
    public void onRecipeRegistry(RecipeRegistryEvent event) {
        applyComponentDifficulties();

        ItemBlade[] b = SlashBladeRegistry.BLADES;

        // ---- 刀挂台 ----
        if (SlashBladeRegistry.standFlat != null) {
            shaped(event, new ItemStack(SlashBladeRegistry.standFlat, 1), true,
                    "FFF", 'F', Block.fence);
            shaped(event, new ItemStack(SlashBladeRegistry.standUpright, 1), true,
                    "F", "S", 'F', Block.fence, 'S', Item.stick);
        }

        // ---- 常用材料 ----
        ItemStack log = new ItemStack(Block.wood, 1, (int) Short.MAX_VALUE);
        ItemStack planks = new ItemStack(Block.planks, 1, (int) Short.MAX_VALUE);
        ItemStack cobble = new ItemStack(Block.cobblestone);
        ItemStack iron = new ItemStack(Item.ingotIron);
        ItemStack gold = new ItemStack(Item.ingotGold);
        ItemStack mithril = new ItemStack(Item.ingotMithril);
        ItemStack adamantium = new ItemStack(Item.ingotAdamantium);
        ItemStack sphere = new ItemStack(SlashBladeRegistry.sphereBladeSoul);
        ItemStack crystal = new ItemStack(SlashBladeRegistry.crystalBladeSoul);
        ItemStack proudSoul = new ItemStack(SlashBladeRegistry.proudSoul);
        ItemStack leather = new ItemStack(Item.leather);

        // ============================================================
        // 燧石工作台（木系 / 石系，无金属成分）
        // ============================================================
        // 无铭刀「木偶」：木棒（MITE 的木系短兵器，相当于“木剑”）+ 原木×2
        // 摆法对齐 1.7.10 原式（右上原木 / 中间原木 / 左下方木棒，斜向剑形）
        shaped(event, b[1], true, "  W", " W ", "X  ",
                'W', log, 'X', new ItemStack(Item.clubWood));
        // 大太刀「」：木偶×2
        shaped(event, b[0], true, " X ", " X ",
                'X', new ItemStack(b[1]));
        // 无铭刀「竹光」：大太刀 + 木棍×2
        shaped(event, b[2], true, "  S", " S ", "X  ",
                'S', new ItemStack(Item.stick), 'X', new ItemStack(b[0]));
        // 「击柝」露台：木偶 + 木板×2
        shaped(event, b[26], true, "  P", " P ", "X  ",
                'P', planks, 'X', new ItemStack(b[1]));
        // 「锐岩」露台：击柝 + 圆石×2
        shaped(event, b[27], true, "  C", " C ", "X  ",
                'C', cobble, 'X', new ItemStack(b[26]));
        // 鞘：木板×3 + 皮革
        shaped(event, SlashBladeRegistry.scabbard, true, "PPP", " L ",
                'P', planks, 'L', leather);

        // ============================================================
        // 铁工作台
        // ============================================================
        // 名刀「银纸竹光」：竹光 + 铁锭 + 线 + 纸（1.7.10 的 TI/SXK/PS 简化）
        shaped(event, b[3], true, " I ", "SX ", "P  ",
                'I', iron, 'S', new ItemStack(Item.silk), 'X', new ItemStack(b[2]),
                'P', new ItemStack(Item.paper));
        // 利刀「无名」红玉：银纸竹光 + 红石×2
        shaped(event, b[31], true, "  R", " R ", "X  ",
                'R', new ItemStack(Item.redstone), 'X', new ItemStack(b[3]));
        // 利刀「白鞘」：木偶 + 铁锭×2 + 金锭（1.7.10 原式）
        shaped(event, b[5], true, "  I", " I ", "XG ",
                'I', iron, 'X', new ItemStack(b[1]), 'G', gold);
        // 无铭「无名」：白鞘 + 烈焰棒 + 青金石块 + 煤炭块 + 线 + 金锭（1.7.10 原式）
        shaped(event, b[4], true, " B ", "L#C", "SG ",
                'B', new ItemStack(Item.blazeRod), 'L', new ItemStack(Block.blockLapis),
                '#', new ItemStack(b[5]), 'C', new ItemStack(Block.coalBlock),
                'S', new ItemStack(Item.silk), 'G', gold);
        // 木刀「铁刀木」：白鞘 + 原木×2 + 耀魂碎片
        shaped(event, b[6], true, "  W", " W ", "XP ",
                'W', log, 'X', new ItemStack(b[5]), 'P', proudSoul);
        // 刚剑「胴田貫」：白鞘 + 铁锭×2 + 耀魂铁锭
        shaped(event, b[7], true, " I ", "IXI", " D ",
                'I', iron, 'X', new ItemStack(b[5]),
                'D', new ItemStack(SlashBladeRegistry.ingotBladeSoul));
        // 锈刀：铁锭×2 + 燧石
        shaped(event, b[8], true, " I ", "IFI",
                'I', iron, 'F', new ItemStack(Item.flint));
        // 无鞘的锈刀：锈刀去掉刀鞘
        shaped(event, b[9], true, "X", "F",
                'X', new ItemStack(b[8]), 'F', new ItemStack(Item.flint));
        // 折断的锈刀：无鞘的锈刀再断一次
        shaped(event, b[10], true, "XF",
                'X', new ItemStack(b[9]), 'F', new ItemStack(Item.flint));
        // 鄂门(锈)：无鞘的锈刀 + 耀魂宝珠×4
        shaped(event, b[11], true, " P ", "PXP", " P ",
                'P', sphere, 'X', new ItemStack(b[9]));

        // ============================================================
        // 远古金属工作台
        // ============================================================
        // 鄂门：鄂门(锈) + 耀魂宝珠×4
        shaped(event, b[12], true, " P ", "PXP", " P ",
                'P', sphere, 'X', new ItemStack(b[11]));
        // 鄂门(封印)：鄂门 + 耀魂宝珠×4
        shaped(event, b[13], true, " P ", "PXP", " P ",
                'P', sphere, 'X', new ItemStack(b[12]));
        // 结月刀「付丧」：白鞘 + 绿宝石块 + 钻石块 + 金块 + 耀魂宝珠（1.7.10 的 ESD/RBL/ISG 重排）
        shaped(event, b[14], true, "E D", " X ", "S G",
                'E', new ItemStack(Block.blockEmerald), 'D', new ItemStack(Block.blockDiamond),
                'X', new ItemStack(b[5]), 'S', sphere, 'G', new ItemStack(Block.blockGold));
        // 「千鹤」村正：付丧 + 耀魂宝珠×4 + 青金石块
        shaped(event, b[15], true, " P ", "PXL", " P ",
                'P', sphere, 'X', new ItemStack(b[14]), 'L', new ItemStack(Block.blockLapis));
        // 枯石大刀：铁刀木 + 圆石×3 + 耀魂碎片
        shaped(event, b[16], true, " C ", "CXC", " P ",
                'C', cobble, 'X', new ItemStack(b[6]), 'P', proudSoul);

        // ============================================================
        // 秘银工作台
        // ============================================================
        // 大蛇鄂门(锈)：鄂门 + 黑曜石×2 + 耀魂宝珠
        shaped(event, b[22], true, "O O", "OXO", " P ",
                'O', new ItemStack(Block.obsidian), 'X', new ItemStack(b[12]), 'P', sphere);
        // 散华：村正 + 耀魂宝珠×8
        shaped(event, b[17], true, "PPP", "PXP", "PPP",
                'P', sphere, 'X', new ItemStack(b[15]));
        // 狐月刀「白狐」：散华 + 耀魂结晶×4
        shaped(event, b[18], true, " P ", "PXP", " P ",
                'P', crystal, 'X', new ItemStack(b[17]));
        // 狐月刀「黑狐」：白狐 + 煤炭块×4
        shaped(event, b[19], true, "C C", " X ", "C C",
                'C', new ItemStack(Block.coalBlock), 'X', new ItemStack(b[18]));
        // 夜叉：白狐 + 耀魂结晶×4
        shaped(event, b[20], true, " P ", "PXP", " P ",
                'P', crystal, 'X', new ItemStack(b[18]));
        // 「夜叉」鬼哭：夜叉 + 耀魂结晶×8
        shaped(event, b[21], true, "PPP", "PXP", "PPP",
                'P', crystal, 'X', new ItemStack(b[20]));
        // 大蛇鄂门：大蛇鄂门(锈) + 耀魂宝珠×4 + 秘银锭×4
        shaped(event, b[23], true, "MPM", "PXP", "MPM",
                'M', mithril, 'P', sphere, 'X', new ItemStack(b[22]));
        // 利刀「铁」露台：锐岩 + 铁锭×2
        shaped(event, b[28], true, "  I", " I ", "X  ",
                'I', iron, 'X', new ItemStack(b[27]));
        // 名刀「金刚」露台：铁露台 + 钻石×2
        shaped(event, b[29], true, "  D", " D ", "X  ",
                'D', new ItemStack(Item.diamond), 'X', new ItemStack(b[28]));
        // 宝刀「山吹」露台：锐岩 + 金锭×2
        shaped(event, b[30], true, "  G", " G ", "X  ",
                'G', gold, 'X', new ItemStack(b[27]));

        // ============================================================
        // 艾德曼工作台
        // ============================================================
        // 折断的阎魔刀（临时配方；将来改为末影龙掉落）
        shaped(event, b[25], true, "A A", " C ",
                'A', adamantium, 'C', crystal);
        // 魔剑「阎魔刀」：折断的阎魔刀 + 耀魂结晶×4 + 艾德曼锭×4
        shaped(event, b[24], true, "CAC", "AXA", "CAC",
                'C', crystal, 'A', adamantium, 'X', new ItemStack(b[25]));

        // ============================================================
        // 耀魂材料
        // ============================================================
        // 耀魂碎片：破碎的耀魂×2
        shaped(event, SlashBladeRegistry.proudSoul, true, "XX",
                'X', new ItemStack(SlashBladeRegistry.tinyBladeSoul));
        // 耀魂铁锭：耀魂碎片×4 + 铁锭
        shaped(event, SlashBladeRegistry.ingotBladeSoul, true, " P ", "PIP", " P ",
                'P', proudSoul, 'I', iron);
        // 耀魂结晶：耀魂宝珠×4
        shaped(event, SlashBladeRegistry.crystalBladeSoul, true, "SS", "SS",
                'S', sphere);
        // 耀偏方三八面体：耀魂结晶×4
        shaped(event, SlashBladeRegistry.octahedronBladeSoul, true, "CC", "CC",
                'C', crystal);

        // 耀魂宝珠：熔炼耀魂铁锭（1.7.10 原式）
        FurnaceRecipes.smelting().addSmelting(SlashBladeRegistry.ingotBladeSoul.itemID,
                new ItemStack(SlashBladeRegistry.sphereBladeSoul));

        // ============================================================
        // 联动：无上快刀[振金]（需要 MITE-ITE 的振金锭）
        // ============================================================
        ItemStack vibraniumIngot = findVibraniumIngot();
        if (vibraniumIngot == null) {
            SlashBladeMiteMod.LOGGER.warn("[slashblade] 未找到振金锭，跳过「无上快刀[振金]」配方");
        } else {
            shaped(event, b[32], true, "VCV", "CXC", "VCV",
                    'V', vibraniumIngot, 'C', crystal, 'X', new ItemStack(b[23]));
            SlashBladeMiteMod.LOGGER.info("[slashblade] 已注册振金联动配方（振金锭={}）",
                    vibraniumIngot.getItem().getUnlocalizedName());
        }

        SlashBladeMiteMod.LOGGER.info("[slashblade] 配方注册完成：{} 个有序 / {} 个无序",
                event.getShapedRecipes().size(), event.getShapelessRecipe().size());
    }

    /**
     * MITE 的合成时长 = 各材料 crafting difficulty 之和；材料必须先声明自身难度，
     * 否则 RecipeHelper 会报 "component crafting difficulty not set"。
     * 数值参照 MITE 原版尺度：木板 80、原木 120、圆石 200、石头 240、铁锭约 800。
     * 耀魂系按“碎片→铁锭→宝珠→结晶→偏方三八面体”逐级约 ×2~×4。
     */
    private static void applyComponentDifficulties() {
        SlashBladeRegistry.scabbard.setCraftingDifficultyAsComponent(300F);
        SlashBladeRegistry.tinyBladeSoul.setCraftingDifficultyAsComponent(200F);
        SlashBladeRegistry.proudSoul.setCraftingDifficultyAsComponent(400F);
        SlashBladeRegistry.ingotBladeSoul.setCraftingDifficultyAsComponent(1200F);
        SlashBladeRegistry.sphereBladeSoul.setCraftingDifficultyAsComponent(1200F);
        SlashBladeRegistry.crystalBladeSoul.setCraftingDifficultyAsComponent(2400F);
        SlashBladeRegistry.octahedronBladeSoul.setCraftingDifficultyAsComponent(4800F);
        // 破碎的耀魂只来自怪物掉落，没有配方，必须直接声明“最低获得难度”
        SlashBladeRegistry.tinyBladeSoul.setLowestCraftingDifficultyToProduce(200F);
    }

    private static void shaped(RecipeRegistryEvent event, Item item, boolean include, Object... shape) {
        event.registerShapedRecipe(new ItemStack(item, 1), include, shape);
    }

    private static void shaped(RecipeRegistryEvent event, ItemStack out, boolean include, Object... shape) {
        event.registerShapedRecipe(out, include, shape);
    }

    /** 在物品表里找 MITE-ITE 的振金锭（unlocalized name = vibranium）。 */
    private static ItemStack findVibraniumIngot() {
        Item[] items = Item.itemsList;
        for (int i = 256; i < items.length; i++) {
            Item item = items[i];
            if (item == null) continue;
            String name = item.getUnlocalizedName();
            if ("vibranium".equals(name) || "item.vibranium".equals(name)) {
                return new ItemStack(item, 1);
            }
        }
        return null;
    }
}