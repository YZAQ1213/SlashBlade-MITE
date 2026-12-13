package com.slashblade.mite;

import com.google.common.eventbus.Subscribe;
import com.slashblade.mite.block.BlockBladeStand;
import com.slashblade.mite.block.TileEntityBladeStand;
import com.slashblade.mite.client.BladeStandRenderer;
import com.slashblade.mite.client.RenderDrive;
import com.slashblade.mite.client.RenderStuckBlade;
import com.slashblade.mite.entity.EntityDrive;
import com.slashblade.mite.entity.EntityStuckBlade;
import net.minecraft.Block;
import net.minecraft.CreativeTabs;
import net.minecraft.Enchantment;
import net.minecraft.Item;
import net.minecraft.Material;
import net.minecraft.SharedMonsterAttributes;
import net.xiaoyu233.fml.reload.event.BlockRegistryEvent;
import net.xiaoyu233.fml.reload.event.EntityRegisterEvent;
import net.xiaoyu233.fml.reload.event.EntityRendererRegistryEvent;
import net.xiaoyu233.fml.reload.event.ItemRegistryEvent;
import net.xiaoyu233.fml.reload.event.TileEntityRegisterEvent;
import net.xiaoyu233.fml.reload.event.TileEntityRendererRegisterEvent;

/**
 * 拔刀剑物品注册（目录对齐 SlashBlade 1.7.10，名称取自其 zh_CN.lang）。
 *
 * 数值阶梯（对齐 MITE 材质曲线，但整体高于同阶段原版武器，终点超过 ITE 振金）：
 *   T1 竹木期   大太刀 5.5/800、木偶 5/600、竹光 6/1200、银纸竹光 7/2400
 *   T2 铁器期   无名 8.5/8000、白鞘 9/12000、铁刀木 9.5/16000、胴田貫 9/20000、
 *              锈刀 7.5/6000、无鞘的锈刀 8/7000、折断的锈刀 3.5/64、鄂门(锈) 8.5/8000
 *   T3 古代金属 鄂门 10.5/32000、鄂门(封印) 11/51200、付丧 11.5/51200、村正 12/76800、
 *              枯石大刀 10/24000、散华 12.5/76800、白狐/黑狐 12.5/102400、夜叉 13/102400、
 *              夜叉(真) 13.5/128000、大蛇鄂门(锈) 12/64000
 *   T4 秘银/艾德曼 大蛇鄂门 14/204800、阎魔刀 16/512000、折断的阎魔刀 7/100
 *   露台/红玉系列（鞘 + 原版材质刀）  击柝 6/1200(木)、锐岩 7/2000(石)、利刀铁 9/12000、
 *   联动 无上快刀[振金] 30/409600（材质艾德曼，需 MITE-ITE 振金锭）
 *              名刀金刚 12/76800(钻石)、宝刀山吹 8.5/6000(金)、利刀红玉 9/9600
 *
 * 参照：原版铁剑 8/6400、秘银剑 9/51200、艾德曼剑 10/204800、ITE 振金剑 13/409600
 * （材质 durability 铁 8 / 秘银 64 / 艾德曼 256 / 振金 512，剑耐久 = 4*2*durability*100）。
 * 材质同时决定 MITE 的品质上限、修理材料与铁砧/工作台强度要求。
 */
public class SlashBladeRegistry {
    public static ItemBlade[] BLADES = new ItemBlade[0];
    public static Item scabbard;
    public static Item proudSoul;
    public static Item ingotBladeSoul;
    public static Item sphereBladeSoul;
    public static Item tinyBladeSoul;
    public static Item crystalBladeSoul;
    public static Item octahedronBladeSoul;
    /** 振金联动刀（MITE-ITE 提供振金锭时才有配方）。 */
    public static ItemBlade vibraniumBlade;
    /** 刀挂台：横置（半格）/ 竖置（1.5 格）。 */
    public static BlockBladeStand standFlat;
    public static BlockBladeStand standUpright;

    private static CreativeTabSlashBlade tab;
    private static int nextId = 26010;

    @Subscribe
    public void onItemRegistry(ItemRegistryEvent event) {
        SlashBladeMiteMod.LOGGER.info("[slashblade-debug] onItemRegistry ENTER");
        tab = new CreativeTabSlashBlade();

        BLADES = new ItemBlade[]{
                // ---- T1 竹木期 ----
                blade(event, "blade_odachi",         5.5F,  800,    Material.wood,          "大太刀「」"),
                blade(event, "blade_wood",           5.0F,  600,    Material.wood,          "无铭刀「木偶」"),
                blade(event, "blade_bamboo",         6.0F,  1200,   Material.wood,          "无铭刀「竹光」"),
                blade(event, "blade_silverbamboo",   7.0F,  2400,   Material.iron,          "名刀「银纸竹光」"),
                // ---- T2 铁器期 ----
                blade(event, "blade_named",          8.5F,  8000,   Material.iron,          "无铭「无名」"),
                blade(event, "blade_white",          9.0F,  12000,  Material.iron,          "利刀「白鞘」"),
                blade(event, "blade_tagayasan",      9.5F,  16000,  Material.iron,          "木刀「铁刀木」"),
                blade(event, "blade_doutanuki",      9.0F,  20000,  Material.iron,          "刚剑「胴田貫」"),
                blade(event, "blade_sabigatana",     7.5F,  6000,   Material.iron,          "锈刀"),
                blade(event, "blade_sabigatana_naked",8.0F, 7000,   Material.iron,          "无鞘的锈刀"),
                blade(event, "blade_sabigatana_broken",3.5F,64,     Material.iron,          "折断的锈刀"),
                blade(event, "blade_agito_rust",     8.5F,  8000,   Material.iron,          "\u00a71鄂门\u00a7f（锈）"),
                // ---- T3 古代金属/秘银期 ----
                blade(event, "blade_agito",          10.5F, 32000,  Material.ancient_metal, "\u00a71鄂门\u00a7f"),
                blade(event, "blade_orotiagito_seald",11.0F,51200,  Material.ancient_metal, "\u00a7c鄂门\u00a7f（封印）"),
                blade(event, "blade_tukumo",         11.5F, 51200,  Material.ancient_metal, "结月刀「付丧」"),
                blade(event, "blade_muramasa",       12.0F, 76800,  Material.ancient_metal, "「千鹤」村正"),
                blade(event, "blade_koseki",         10.0F, 24000,  Material.ancient_metal, "枯石大刀"),
                blade(event, "blade_sange",          12.5F, 76800,  Material.mithril,       "散华"),
                blade(event, "blade_fox_white",      12.5F, 102400, Material.mithril,       "狐月刀「白狐」"),
                blade(event, "blade_fox_black",      12.5F, 102400, Material.mithril,       "狐月刀「黑狐」"),
                blade(event, "blade_yasha",          13.0F, 102400, Material.mithril,       "夜叉"),
                blade(event, "blade_yasha_true",     13.5F, 128000, Material.mithril,       "「夜叉」鬼哭"),
                blade(event, "blade_orotiagito_rust",12.0F, 64000,  Material.mithril,       "\u00a7c大蛇鄂门\u00a7f（锈）"),
                // ---- T4 终盘 ----
                blade(event, "blade_orotiagito",     14.0F, 204800, Material.mithril,       "\u00a7c大蛇鄂门\u00a7f"),
                blade(event, "blade_yamato",         16.0F, 512000, Material.adamantium,    "魔剑「阎魔刀」"),
                blade(event, "blade_yamato_broken",  7.0F,  100,    Material.iron,          "折断的阎魔刀"),
                // ---- 露台 / 红玉（鞘包裹原版材质刀）----
                blade(event, "blade_wrap_wood",      6.0F,  1200,   Material.wood,          "「击柝」露台"),
                blade(event, "blade_wrap_stone",     7.0F,  2000,   Material.stone,         "「锐岩」露台"),
                blade(event, "blade_wrap_iron",      9.0F,  12000,  Material.iron,          "利刀「铁」露台"),
                blade(event, "blade_wrap_diamond",   12.0F, 76800,  Material.diamond,       "名刀「金刚」露台"),
                blade(event, "blade_wrap_gold",      8.5F,  6000,   Material.gold,          "宝刀「山吹」露台"),
                blade(event, "blade_wrap_bamboo",    9.0F,  9600,   Material.iron,          "利刀「无名」红玉"),
                // ---- 联动：MITE-ITE 振金（面板 30：作为终盘刀，高于大蛇鄂门的 14 才配得上配方材料）----
                blade(event, "blade_vibranium",      30.0F, 409600, Material.adamantium,    "\u00a7b无上快刀[振金]\u00a7f"),
        };
        vibraniumBlade = BLADES[BLADES.length - 1];

        // 修补材料：木系刀用木板 / 圆石，符合 MITE“就地取材修刀”的手感
        Item planksItem = Item.itemsList[Block.planks.blockID];
        Item cobbleItem = Item.itemsList[Block.cobblestone.blockID];
        BLADES[0].setRepairItemOverride(cobbleItem);  // 大太刀「」
        BLADES[1].setRepairItemOverride(planksItem);  // 无铭刀「木偶」
        BLADES[2].setRepairItemOverride(planksItem);  // 无铭刀「竹光」
        BLADES[26].setRepairItemOverride(planksItem); // 「击柝」露台
        BLADES[27].setRepairItemOverride(cobbleItem); // 「锐岩」露台

        // 工作台门槛覆盖：金 / 钻石 / 折断阎魔刀的输出材质推导不出合适的等级
        BLADES[25].setBenchOverride(Material.adamantium);    // 折断的阎魔刀（配方吃艾德曼锭）
        BLADES[29].setBenchOverride(Material.ancient_metal); // 名刀「金刚」露台（钻石不进工作台等级表）
        BLADES[30].setBenchOverride(Material.iron);          // 宝刀「山吹」露台（金比铁软，门槛抬到铁）

        // 默认 SA：照抄 1.7.10 named/*.java 的 getSpecialAttackType（0 次元斩）
        BLADES[6].setDefaultSpecialAttack(1);   // 木刀「铁刀木」     幻影刃
        BLADES[7].setDefaultSpecialAttack(1);   // 刚剑「胴田貫」     幻影刃
        BLADES[8].setDefaultSpecialAttack(1);   // 锈刀              幻影刃
        BLADES[9].setDefaultSpecialAttack(1);   // 无鞘的锈刀         幻影刃
        BLADES[11].setDefaultSpecialAttack(2);  // 鄂门（锈）         波刀龙胆
        BLADES[12].setDefaultSpecialAttack(2);  // 鄂门              波刀龙胆
        BLADES[13].setDefaultSpecialAttack(2);  // 鄂门（封印）       波刀龙胆
        BLADES[14].setDefaultSpecialAttack(3);  // 结月刀「付丧」     居合斩
        BLADES[15].setDefaultSpecialAttack(1);  // 「千鹤」村正       幻影刃
        BLADES[16].setDefaultSpecialAttack(6);  // 枯石大刀          急襲幻影剣-衰破
        BLADES[17].setDefaultSpecialAttack(7);  // 散华              終焉桜
        BLADES[19].setDefaultSpecialAttack(4);  // 狐月刀「黑狐」     平突（白狐是 0 次元斩）
        BLADES[20].setDefaultSpecialAttack(4);  // 夜叉              平突
        BLADES[21].setDefaultSpecialAttack(5);  // 「夜叉」鬼哭       円刃
        BLADES[22].setDefaultSpecialAttack(2);  // 大蛇鄂门（锈）     波刀龙胆
        BLADES[23].setDefaultSpecialAttack(2);  // 大蛇鄂门          波刀龙胆
        BLADES[24].setDefaultSpecialAttack(0);  // 魔剑「阎魔刀」     次元斩
        BLADES[32].setDefaultSpecialAttack(8);  // 无上快刀[振金]     最大赌博（原版无对应，取 8）

        // ---- 妖刀 / 印刀：有默认 SA 的刀在原版注册时就带附魔（SwordType.Enchanted）----
        // 1.6.2 ItemSlashBlade :829 用 itemStack.isItemEnchanted() 判印刀，封刀与折断刀不算。
        // 这里给每把有默认 SA 的刀打上印刀标记，再按 1.7.10 named/*.java 补上具体附魔。
        for (ItemBlade b : BLADES) {
            if (b.getDefaultSpecialAttack() != 0) {
                b.setDefaultEnchanted(true);
            }
        }
        BLADES[6].setDefaultEnchants(   // 木刀「铁刀木」
                new Enchantment[]{Enchantment.unbreaking, Enchantment.smite}, new int[]{3, 3});
        BLADES[7].setDefaultEnchants(   // 刚剑「胴田貫」
                new Enchantment[]{Enchantment.unbreaking, Enchantment.sharpness}, new int[]{3, 2});
        BLADES[14].setDefaultEnchants(  // 结月刀「付丧」
                new Enchantment[]{Enchantment.sharpness, Enchantment.unbreaking, Enchantment.fireAspect},
                new int[]{4, 3, 2});
        BLADES[17].setDefaultEnchants(  // 散华
                new Enchantment[]{Enchantment.sharpness, Enchantment.unbreaking, Enchantment.looting},
                new int[]{3, 3, 2});
        BLADES[18].setDefaultEnchants(  // 狐月刀「白狐」
                new Enchantment[]{Enchantment.knockback, Enchantment.baneOfArthropods, Enchantment.unbreaking,
                        Enchantment.looting, Enchantment.fireAspect},
                new int[]{2, 2, 3, 3, 2});
        BLADES[19].setDefaultEnchants(  // 狐月刀「黑狐」
                new Enchantment[]{Enchantment.smite, Enchantment.knockback, Enchantment.fireAspect},
                new int[]{4, 2, 2});
        BLADES[20].setDefaultEnchants(  // 夜叉
                new Enchantment[]{Enchantment.sharpness, Enchantment.unbreaking}, new int[]{4, 3});
        BLADES[24].setDefaultEnchants(  // 魔剑「阎魔刀」
                new Enchantment[]{Enchantment.thorns, Enchantment.featherFalling, Enchantment.power,
                        Enchantment.punch},
                new int[]{1, 4, 5, 2});
        BLADES[32].setDefaultEnchants(  // 无上快刀[振金]
                new Enchantment[]{Enchantment.sharpness, Enchantment.unbreaking, Enchantment.looting},
                new int[]{5, 3, 3});

        scabbard = simple(event, "scabbard", "slashblade_scabbard", 1, "鞘");
        proudSoul = simple(event, "proudsoul", "slashblade_proudsoul", 64, "耀魂碎片");
        tinyBladeSoul = simple(event, "tinyps", "slashblade_tiny_bladesoul", 64, "破碎的耀魂");
        ingotBladeSoul = simple(event, "ingot_bladesoul", "slashblade_ingot_bladesoul", 64, "耀魂铁锭");
        ItemBladeSoulSphere sphere = new ItemBladeSoulSphere(nextId++);
        sphere.setUnlocalizedName("slashblade_sphere_bladesoul");
        sphere.setMaxStackSize(64);
        // 先赋静态字段再注册：EMI 的 reload 线程会在注册后立刻遍历 getSubItems
        sphereBladeSoul = sphere;
        event.register(SlashBladeMiteMod.MOD_ID, "slashblade:sphere_bladesoul", "slashblade_sphere_bladesoul", sphere);
        sphere.setCreativeTab(tab);
        crystalBladeSoul = simple(event, "crystal_bladesoul", "slashblade_crystal_bladesoul", 64, "耀魂结晶");
        octahedronBladeSoul = simple(event, "octahedron_bladesoul", "slashblade_octahedron_bladesoul", 16, "耀偏方三八面体");

        // 刀挂台方块：必须在 ItemRegistryEvent 里 new（ItemBlock 构造依赖 Block.blocksList[id]）
        int flatId = findFreeBlockId(3000);
        standFlat = new BlockBladeStand(flatId, false, "slashblade:blade_stand_flat");
        standFlat.setCreativeTab(tab);
        event.registerItemBlock(SlashBladeMiteMod.MOD_ID, "blade_stand_flat", "blade_stand_flat", standFlat);

        int uprightId = findFreeBlockId(flatId + 1);
        standUpright = new BlockBladeStand(uprightId, true, "slashblade:blade_stand_upright");
        standUpright.setCreativeTab(tab);
        event.registerItemBlock(SlashBladeMiteMod.MOD_ID, "blade_stand_upright", "blade_stand_upright", standUpright);
        SlashBladeMiteMod.LOGGER.info("[slashblade] 已注册刀挂台 blockID={}(横置) / {}(竖置)", flatId, uprightId);

        SlashBladeMiteMod.LOGGER.info("[slashblade] 已注册 {} 把刀 + 7 个材料/鞘，创造栏 tab={}",
                BLADES.length, tab.getTabIndex());
        for (ItemBlade b : BLADES) {
            SlashBladeMiteMod.LOGGER.info("[slashblade]   itemID={} {} 面板={} 耐久={} 触及加成={} 附加攻击属性={}",
                    b.itemID, b.getUnlocalizedName(), b.getBladeBaseDamage(), b.getBladeDurability(),
                    b.getReachBonus(),
                    b.getItemAttributeModifiers().get(SharedMonsterAttributes.attackDamage.getAttributeUnlocalizedName()));
        }
        SlashBladeMiteMod.LOGGER.info("[slashblade-debug] end of registry BLADES[0].itemID={} inst={} inListSame={} unloc={}",
                BLADES[0].itemID, System.identityHashCode(BLADES[0]),
                Item.itemsList[BLADES[0].itemID] == BLADES[0], BLADES[0].getUnlocalizedName());
    }

    @Subscribe
    public void onBlockRegistry(BlockRegistryEvent event) {
        if (standFlat != null) {
            event.registerBlock(SlashBladeMiteMod.MOD_ID, "blade_stand_flat", "blade_stand_flat", standFlat);
        }
        if (standUpright != null) {
            event.registerBlock(SlashBladeMiteMod.MOD_ID, "blade_stand_upright", "blade_stand_upright", standUpright);
        }
    }

    @Subscribe
    public void onTileEntityRegister(TileEntityRegisterEvent event) {
        event.register(TileEntityBladeStand.class, SlashBladeMiteMod.MOD_ID + ":blade_stand");
    }

    @Subscribe
    public void onTileEntityRendererRegister(TileEntityRendererRegisterEvent event) {
        event.register(TileEntityBladeStand.class, new BladeStandRenderer());
    }

    /** 剑气实体：id 必须 &lt; 32768（Packet24MobSpawn 用 short 传 type）。 */
    @Subscribe
    public void onEntityRegister(EntityRegisterEvent event) {
        event.register(EntityDrive.class, SlashBladeMiteMod.MOD_ID, "drive", 1201);
        event.register(EntityStuckBlade.class, SlashBladeMiteMod.MOD_ID, "stuck_blade", 1202);
    }

    @Subscribe
    public void onEntityRendererRegister(EntityRendererRegistryEvent event) {
        event.register(EntityDrive.class, new RenderDrive());
        event.register(EntityStuckBlade.class, new RenderStuckBlade());
    }

    /** 方块 id 与物品 id 在 MITE 里是同一套号段（ItemBlock.itemID == blockID），两边都要空。 */
    private static int findFreeBlockId(int start) {
        for (int id = start; id < Block.blocksList.length; id++) {
            if (Block.blocksList[id] == null && Item.itemsList[id] == null) {
                return id;
            }
        }
        throw new IllegalStateException("没有空闲的方块 id（从 " + start + " 开始）");
    }

    private ItemBlade blade(ItemRegistryEvent event, String texture, float damage, int durability,
                            Material material, String zhName) {
        SlashBladeMiteMod.LOGGER.info("[slashblade-debug] blade START {} nextId={} materialArg={} wood={} iron={}",
                texture, nextId, material, Material.wood, Material.iron);
        ItemBlade item;
        try {
            item = new ItemBlade(nextId++, damage, durability, material, "model/" + texture);
        } catch (Throwable t) {
            SlashBladeMiteMod.LOGGER.error("[slashblade-debug] blade ctor threw for " + texture, t);
            throw t;
        }
        item.setUnlocalizedName("slashblade_" + texture);
        event.register(SlashBladeMiteMod.MOD_ID, "slashblade:" + texture, "slashblade_" + texture, item);
        SlashBladeMiteMod.LOGGER.info("[slashblade-debug] blade {} itemID={} inst={} unloc={} sameInList={} mat0={}",
                texture, item.itemID, System.identityHashCode(item), item.getUnlocalizedName(),
                Item.itemsList[item.itemID] == item,
                item.hasMaterial(material));
        item.setCreativeTab(tab);
        return item;
    }

    private Item simple(ItemRegistryEvent event, String texture, String unlocalizedName,
                        int maxStack, String zhName) {
        Item item = new ItemBladeMaterial(nextId++, "slashblade:" + texture);
        item.setUnlocalizedName(unlocalizedName);
        item.setMaxStackSize(maxStack);
        event.register(SlashBladeMiteMod.MOD_ID, "slashblade:" + texture, unlocalizedName, item);
        item.setCreativeTab(tab);
        return item;
    }
}