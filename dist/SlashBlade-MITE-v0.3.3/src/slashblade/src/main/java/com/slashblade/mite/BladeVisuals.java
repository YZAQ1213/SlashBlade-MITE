package com.slashblade.mite;

import java.util.HashMap;
import java.util.Map;

/**
 * 每把刀对应的模型与贴图，取自官方 SlashBlade 1.7.10（SlashBlade-mc1.7.10-r88.jar）：
 * 原版每把刀的注册就是一对 (textureName, modelName)——
 *   textureName → assets/slashblade/textures/model/<textureName>.png
 *   modelName   → assets/slashblade/model/<modelName>.obj（该文件不存在时统一退化成 blade.obj）
 * 下面左值是本 mod 自己的刀名，右值就是原版那两个名字，一一对应抄自
 * mods/flammpfeil/slashblade/named/*.class 里的注册常量：
 *   Agito    -> (named/agito_false, named/agito) / (named/agito_rust, named/agito) /
 *               (named/agito_true, named/agito) / (named/orotiagito, named/agito) /
 *               (named/agito_rust_true, named/agito)
 *   Doutanuki-> 锈刀 (named/muramasa/sabigatana, named/muramasa/muramasa)
 *               胴田貫 (named/muramasa/doutanuki, named/muramasa/muramasa)
 *   Tizuru   -> 村正 (named/muramasa/muramasa, named/muramasa/muramasa)
 *   Koseki   -> 枯石大刀 (named/dios/koseki, named/dios/dios)
 *   Tukumo   -> 付丧 (named/a_tukumo, named/agito)
 *   Fox      -> 白狐/黑狐 (named/sange/white|black, named/sange/sange)
 *   PSSange  -> 散华 (named/sange/sange, named/sange/sange)
 *   PSYasha  -> 夜叉 (named/yasha/yasha, named/yasha/yasha)
 *               鬼哭 (named/yasha/yasha, named/yasha/yashaTrue)
 *   Yamato   -> 阎魔刀 (named/yamato, named/yamato)
 *   Tagayasan-> 铁刀木 (named/tagayasan, 无独立 obj → blade.obj)
 */
public final class BladeVisuals {
    private static final Map<String, String[]> MAP = new HashMap<String, String[]>();

    private BladeVisuals() {
    }

    private static void put(String modelName, String obj, String texture) {
        MAP.put(modelName, new String[] { obj, texture });
    }

    static {
        put("blade_odachi", "blade", "blade");
        put("blade_wood", "blade", "wood");
        put("blade_bamboo", "blade", "banboo");
        put("blade_silverbamboo", "blade", "silverbanboo");
        put("blade_named", "blade", "blade");
        put("blade_white", "blade", "white");
        put("blade_tagayasan", "blade", "named/tagayasan");
        put("blade_doutanuki", "named/muramasa/muramasa", "named/muramasa/doutanuki");
        put("blade_sabigatana", "named/muramasa/muramasa", "named/muramasa/sabigatana");
        put("blade_sabigatana_naked", "named/muramasa/muramasa", "named/muramasa/sabigatana");
        put("blade_sabigatana_broken", "named/muramasa/muramasa", "named/muramasa/sabigatana");
        put("blade_agito_rust", "named/agito", "named/agito_rust");
        put("blade_agito", "named/agito", "named/agito_false");
        put("blade_orotiagito_seald", "named/agito", "named/orotiagito");
        put("blade_tukumo", "named/agito", "named/a_tukumo");
        put("blade_muramasa", "named/muramasa/muramasa", "named/muramasa/muramasa");
        put("blade_koseki", "named/dios/dios", "named/dios/koseki");
        put("blade_sange", "named/sange/sange", "named/sange/sange");
        put("blade_fox_white", "named/sange/sange", "named/sange/white");
        put("blade_fox_black", "named/sange/sange", "named/sange/black");
        put("blade_yasha", "named/yasha/yasha", "named/yasha/yasha");
        put("blade_yasha_true", "named/yasha/yashaTrue", "named/yasha/yasha");
        put("blade_orotiagito_rust", "named/agito", "named/agito_rust_true");
        put("blade_orotiagito", "named/agito", "named/orotiagito");
        put("blade_yamato", "named/yamato", "named/yamato");
        put("blade_yamato_broken", "named/yamato", "named/yamato");
        put("blade_wrap_wood", "blade", "BalkonWood");
        put("blade_wrap_stone", "blade", "BalkonStone");
        put("blade_wrap_iron", "blade", "BalkonIron");
        put("blade_wrap_diamond", "blade", "BalkonDiamond");
        put("blade_wrap_gold", "blade", "BalkonGold");
        put("blade_wrap_bamboo", "blade", "BambooKatana");
        put("blade_vibranium", "blade", "named/vibranium");
    }

    private static String[] get(String modelName) {
        String[] v = modelName == null ? null : MAP.get(modelName);
        return v == null ? new String[] { "blade", "blade" } : v;
    }

    /** 模型名（相对 assets/slashblade/model/，不带 .obj）。 */
    public static String obj(String modelName) {
        return get(modelName)[0];
    }

    /** 贴图名（相对 assets/slashblade/textures/model/，不带 .png）。 */
    public static String texture(String modelName) {
        return get(modelName)[1];
    }
}
