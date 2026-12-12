# 08 拔刀剑物品注册（贴图 + 数值适配）

> 用户指令（原文）："那就先抛开geckolib，先把拔刀剑的物品注册进游戏，优先做贴图外加数值适配，特殊攻击方式（居合，技能，耀魂体系）暂时搁置"。
>
> 本轮只做**物品注册 + 16×16 贴图 + 面板/耐久数值**；配方、锻造、铭刻、断裂、耀魂、居合、3D 渲染全部留到后续轮次。GeckoLib 渲染路线已在 07 文档第九节评估并暂时搁置。

## 一、数值映射总表

设计依据 `C:/Users/YZAQ/Desktop/修改方案.txt`（MITE 伤害 = 面板 + 乘区；耐久是真实资源；品质只乘耐久），并对照 `MITE/reference/damage_vs_entity.txt` 与 `item_durability.txt`：铁剑 8 / 6400，金·铜·银 6~7 / 3200，秘银 9 / 51200，艾德曼 10 / 204800，锈铁 6 / 2400，远古金属 8 / 12800。

### 18 把刀（itemID 26266–26283，注册序）

| itemID | texture | 中文名 | 面板 | 耐久 | Material | 原 mod 数据 |
|---|---|---|---|---|---|---|
| 26266 | blade | 无铭「无名」 | 7 | 3200 | iron | 铁，4+绿宝石 |
| 26267 | blade_wood | 无名刀「木偶」 | 3 | 400 | wood | 木，60 |
| 26268 | blade_bamboo | 无名刀「竹光」 | 4 | 500 | wood | 竹，50 |
| 26269 | blade_silverbamboo | 名刀「银纸竹光」 | 5 | 700 | iron | 银竹，40 |
| 26270 | blade_white | 利刀「白鞘」 | 6 | 1600 | iron | 白鞘，70 |
| 26271 | blade_tagayasan | 木刀「铁刀木」 | 6 | 2400 | iron | 铁刀木，70 |
| 26272 | blade_yamato | 魔剑「阎魔刀」 | 9 | 12800 | diamond | 绿宝石，40 |
| 26273 | blade_yamato_broken | 折断的阎魔刀 | 4 | 1 | iron | 折断形态 |
| 26274 | blade_tukumo | 结月刀「付丧」 | 8 | 9600 | diamond | 绿宝石，40 |
| 26275 | blade_agito | 鄂门 | 8 | 9600 | diamond | 铁，60 |
| 26276 | blade_agito_rust | 鄂门（锈） | 6 | 2400 | iron | 石，60 |
| 26277 | blade_orotiagito | 大蛇鄂门 | 10 | 19200 | diamond | 绿宝石，60 |
| 26278 | blade_orotiagito_seald | 鄂门（封印） | 7 | 6400 | iron | 铁，60 |
| 26279 | blade_sange | 散华 | 9 | 12800 | diamond | 铁，70 |
| 26280 | blade_yasha | 夜叉 | 9 | 12800 | diamond | 铁，70 |
| 26281 | blade_muramasa | 「千鹤」村正 | 9 | 12800 | diamond | 铁，50 |
| 26282 | blade_fox_white | 狐月刀「白狐」 | 9 | 12800 | diamond | 白狐 |
| 26283 | blade_fox_black | 狐月刀「黑狐」 | 9 | 12800 | diamond | 黑狐 |

耐久按“材质台阶 × 原 mod 相对强度”给出：木/竹类 400~700（对齐木剑），铁级 1600~6400（铁剑 6400），钻石级名刀 9600~19200（秘银 51200 / 艾德曼 204800 仍在上方留梯度）。面板全部落在 MITE 现有区间（燧石 2 ~ 艾德曼 10），最高的大蛇鄂门 10 与艾德曼剑持平。

### 5 个材料/道具（同一创造栏）

| texture | 中文名 | 堆叠 | 说明 |
|---|---|---|---|
| scabbard | 鞘 | 1 | 原 mod 耐久 40，本轮 setMaxDamage 未生效（见告警） |
| proudsoul | 刀之耀魂 | 64 | 沿用原 mod 贴图 |
| ingot_bladesoul | 耀魂铁锭 | 64 | 自绘 |
| sphere_bladesoul | 耀魂宝珠 | 64 | 自绘 |
| tinyps | 小团刀之耀魂 | 64 | 沿用原 mod 贴图，unlocalized 名 slashblade_tiny_bladesoul |

## 二、贴图方案

原 mod 的刀是 3D `IItemRenderer`（OBJ 模型），没有 16×16 图标。本轮采用与“创生之剑”统一的 2D 图标风格：

1. 模板：`mod-src/src/main/resources/assets/chuangsheng/textures/items/chuangsheng_zhijian.png`（黑描边 + 2px 刀身 + 宝石点 + 缠柄）。
2. 重着色：按每个材质的调色板替换刀身/宝石/柄色（钢灰、木棕、竹绿、紫、暗红、锈棕等），刀身左上缘自动提亮一档制造高光。
3. `blade_yamato_broken` 变体：截掉刀尖并加锯齿缺口。
4. 另绘：鞘（黑鞘+金箍）、耀魂铁锭（金色锭）、耀魂宝珠（紫色球）。
5. 生成器：`sb-mod-src/tools/gen_icons.py`（Pillow），输出 23 张 16×16 PNG 到 `sb-mod-src/src/main/resources/assets/slashblade/textures/items/`。

## 三、工程结构

```
sb-mod-src/
├─ src/main/java/com/slashblade/mite/
│  ├─ SlashBladeMiteMod.java   ModInitializer；addResourcePackDomain("slashblade")；注册事件总线
│  ├─ SlashBladeRegistry.java  @Subscribe onItemRegistry；nextId 从 26010 起；18 刀 + 5 材料
│  ├─ ItemBlade.java           extends ItemSword；覆盖 getBaseDamageVsEntity/getCombinedDamageVsEntity；自存 bladeDurability
│  ├─ ItemBladeMaterial.java   extends Item；public 构造，绕开 protected 的 Item 构造
│  └─ CreativeTabSlashBlade.java extends GlacierCreativeTabs("slashblade")
├─ src/main/resources/
│  ├─ fml.mod.json             id slashblade / 0.1.0 / depends fishmodloader、rusted_iron_core、minecraft、java
│  └─ assets/slashblade/       lang(zh_CN,en_US)、icon.png、textures/items/*.png(23)
└─ tools/gen_icons.py
```

关键点：

- MITE 的 `Item(int,String)` / `ItemSword(int,Material)` 构造都是 **protected**，外部包必须先写子类（本工程的 `ItemBladeMaterial`、`ItemBlade`）。
- `Item.getMaxDamage` 只有 `(EnumQuality)` 与 `(ItemStack)` 两个重载，没有无参版；耐久由子类自己保存。
- 注册时 resourceLocation 必须带命名空间 `slashblade:<texture>`，否则贴图会去 minecraft 域找并报 Missing resource（创生之剑轮次已踩过）。
- 创造栏走实例自带的 RustedIronCore `GlacierCreativeTabs`，自动分页；本轮自动分配到 **tab=25**（创造栏第 3 页）。

## 四、构建

`D:/MITEbuildmod/build_sbmod.py`（与 `build_mod.py` 同构，不走 Gradle）：

- javac：`C:/Program Files/Java/jdk-17/bin/javac.exe -proc:none -encoding UTF-8 -source 17 -target 17`
- classpath：`.minecraft/.fml/remappedJars/1.6.4-MITE.jar-3.4.4.jar` + `mods/rustedironcore-1.6.1.jar` + `FishModLoader-v3.4.4.jar` + `guava-14.0.jar` + `lwjgl-2.9.4-nightly-20150209.jar`
- 产物：`sb-mod-src/build/slashblade-0.1.0.jar`（18024 B，5 个 class），自动复制到 `MITE-1.6.4-R196/.minecraft/mods/slashblade-0.1.0.jar`

## 五、启动与游戏内验证（2026-12-12 14:11）

日志（`MITE-1.6.4-R196/.minecraft/logs/latest.log`）：

- 第 2 行 `Loading 39 mods:`，第 35 行 `- slashblade 0.1.0`
- `[slashblade] 已注册 18 把刀 + 5 个材料/鞘，创造栏 tab=25`
- `itemID=26266 item.slashblade_blade 面板=7.0 耐久=3200` … `itemID=26283 … 面板=9.0 耐久=12800`（与上表一致）
- 无 `Missing resource: textures/items/...`，说明 23 张贴图路径全部正确

游戏内（创造模式存档“新的世界”）：

- 创造栏分页 `< 1/3 >`：第 3 页顶部第 4 个 tab 的图标是一把刀，悬停提示 **“拔刀剑”**；面板标题同为“拔刀剑”。
- 面板内容：18 把刀 + 5 个材料共 23 格，图标为彩色刀身（钢/木/竹/紫/暗红/锈/白），broken 为锯齿断刀。
- 悬停第一把刀：**无铭「无名」 / Average Quality / 装备等级:0/15 / 装备经验:0/150** —— 中文名与 MITE 品质框都正常。

截图：

- `assets/08-tab-page3.png`：第 3 页 tab 列表（刀 tab 在顶部第 4 格）
- `assets/08-slashblade-tab.png`：选中“拔刀剑”分类 + 悬停 tooltip
- `assets/08-tab-items-zoom.png`：面板放大图（图标细节）

## 六、已知告警（都不影响玩法）

| 日志 | 原因 | 影响 |
|---|---|---|
| `setMaxDamage: called for non-damageable item item.slashblade_scabbard.name` | 普通 `Item` 不是 damageable，`setMaxDamage(40)` 被拒 | 鞘没有耐久条；堆叠已限 1 |
| `Warning: No materials defined for item.slashblade_scabbard/proudsoul/ingot_bladesoul/sphere_bladesoul/tiny_bladesoul` | 5 个非工具物品没有 Material 归属 | 仅日志；这些物品本不参与材质/品质系统 |
| `item.slashblade_*.name [26266..26283] is repairable but its lowest_crafting_difficulty_to_produce cannot be determined` ×18 | 刀具可修理（有耐久）但没注册配方，MITE 推算不出最低合成难度 | 仅日志；注册配方后自然消失 |

## 七、未做项 / 下一步

1. **配方**：原 mod 是“耀魂铁锭 + 材料”的合成与升级链，需要先定 MITE 版本的材料来源，本轮未注册任何配方。
2. **刀铭与乘区**：封/印/妖三档铭刻、连击评级乘区（B-SS/SSS/Limit）需要战斗事件与 NBT，属于后续轮次。
3. **断裂机制**：耐久 1 点进入断裂形态、30% 双倍耐久消耗，需要 `Item.hitEntity` / 耐久事件接线。
4. **居合与必杀技**：原实现依赖 Forge 的 `onEntitySwing`/`onUpdate` 与自定义按键，MITE 无对应事件，需要 mixin `EntityPlayer.attackTargetEntityWithCurrentItem` 与自建按键。
5. **耀魂体系**（proudsoul 掉落/强化）：实体死亡掉落与 NBT 强化，未做。
6. **3D 渲染**：本轮是 16×16 2D 图标；OBJ 直渲或 GeckoLib-MITE 路线见 07 文档第九节，成本 5~10 人日。

## 八、复现步骤

```bash
# 1) 生成图标（可选，仓库已含成品）
python sb-mod-src/tools/gen_icons.py
# 2) 构建并安装
python build_sbmod.py
# 3) 启动（复用 HMCL 的 classpath / natives）
python launch_bg.py
# 4) 进创造模式世界 → E → 创造栏翻到第 3 页 → 点“拔刀剑” tab
```
