# 第十轮：拔刀剑 UI 贴图替换与 1.7.10 目录补全

日期：2026-12-12　工程：`D:/MITEbuildmod/sb-mod-src`（mod id `slashblade`，version 0.1.0）

## 一、本轮需求

| # | 需求 | 状态 |
|---|---|---|
| 1 | 物品栏贴图改用工作区 `SlashBlade_ui/` 里的图 | 完成（39 张，32×32） |
| 2 | 物品名称与 1.7.10 版本一致 | 完成（zh_CN/en_US 各 40 条） |
| 3 | 创造栏代表图标用「大太刀」 | 完成（tab 图标 = `BLADES[0]`） |
| 4 | 用 1.7.10 源码 + 模组本体补全物品目录（先不做配方/技能） | 完成（32 刀 + 7 材料） |

## 二、贴图来源与处理

- 来源：工作区 `D:/MITEbuildmod/SlashBlade_ui/`，35 张 PNG + 1 张 GIF（`锈刀「鄂门」.gif`），原始尺寸全部 128×128。
- 图形风格不是「一把刀」，而是徽章式构图：青色描边菱形底 + 橙色/金色内芯 + 交叉刀身与黑鞘，靠底色与刀身配色区分刀种。
- 尺寸决策：128→16 直缩会被 LANCZOS 抹成一根细线，32×32 仍能分辨刀身/鞘/宝石。MITE 的 `TextureMap` 用 `Stitcher(w,h,true)`、`TextureAtlasSprite.loadSprite` 从 PNG 读宽高，**支持非 16×16 精灵**，因此统一用 32×32。实测图集全部命中，无 Missing resource。
- 生成脚本 `sb-mod-src/tools/gen_icons_v2.py`：
  1. 读 128 PNG（GIF 取首帧）；
  2. 裁掉透明边、补 1px 边扩成正方形；
  3. LANCZOS 缩到 32×32；
  4. 输出到 `src/main/resources/assets/slashblade/textures/items/<基名>.png`。
- UI 里没有对应图的三张用染色派生：`blade_agito`（锈刀鄂门 × 120,150,210 45%）、`blade_orotiagito_seald`（大蛇鄂门 × 90,60,140 35%）、`blade_orotiagito_rust`（大蛇鄂门 × 150,90,45 45%）。

### UI 文件 → 贴图基名（36 条）

| UI 文件 | 基名 | | UI 文件 | 基名 |
|---|---|---|---|---|
| 大太刀「」 | blade_odachi | | 无铭刀「木偶」 | blade_wood |
| 无铭刀「竹光」 | blade_bamboo | | 名刀「银纸竹光」 | blade_silverbamboo |
| 利刀「白鞘」 | blade_white | | 无铭「无名」 | blade_named |
| 木刀「铁刀木」 | blade_tagayasan | | 刚剑「胴田貫」 | blade_doutanuki |
| 锈刀 | blade_sabigatana | | 无鞘的锈刀 | blade_sabigatana_naked |
| 折断的锈刀 | blade_sabigatana_broken | | 锈刀「鄂门」(gif) | blade_agito_rust |
| 大蛇鄂门 | blade_orotiagito | | 结月刀「付丧」 | blade_tukumo |
| 「千鹤」村正 | blade_muramasa | | 枯石大刀 | blade_koseki |
| 散华 | blade_sange | | 狐月刀「白狐」 | blade_fox_white |
| 狐月刀「黑狐」 | blade_fox_black | | 夜叉 | blade_yasha |
| 「夜叉」鬼哭 | blade_yasha_true | | 魔剑「阎魔刀」 | blade_yamato |
| 折断的阎魔刀 | blade_yamato_broken | | 「击柝」露台 | blade_wrap_wood |
| 「锐岩」露台 | blade_wrap_stone | | 利刀「铁」露台 | blade_wrap_iron |
| 名刀「金刚」露台 | blade_wrap_diamond | | 宝刀「山吹」露台 | blade_wrap_gold |
| 利刀「无名」红玉 | blade_wrap_bamboo | | 鞘 | scabbard |
| 耀魂碎片 | proudsoul | | 破碎耀魂 | tinyps |
| 耀魂铁锭 | ingot_bladesoul | | 耀魂宝珠 | sphere_bladesoul |
| 耀魂结晶 | crystal_bladesoul | | 耀偏方三八面体 | octahedron_bladesoul |

旧的手绘 16×16 图标（含 `blade.png`）已删除，目录只剩这 39 张。

## 三、名称对齐（1.7.10）

- 名称来源：`SlashBlade-mc1.7.10-r88.jar` 内 `assets/flammpfeil.slashblade/lang/zh_CN.lang`（208 行），已导出参考 `D:/MITEbuildmod/_zh1710.lang`。
- 写入 `assets/slashblade/lang/zh_CN.json` / `en_US.json` 各 40 条（1 条 `itemGroup.slashblade` + 39 条 `item.<unlocalized>.name`）。
- 中文名与 1.7.10 完全一致，含原来的颜色码：`§1鄂门§f`、`§c大蛇鄂门§f`、`§c鄂门§f(封印)`、`§c夜叉§f`。
- 英文名沿用 1.7.10 `en_US.lang` 的原文（`SlashBlade--`、`YAMATOOo!`、`brokenYAMATO`、`balkon-wood-` 等）。
- 物品 unlocalized 名与贴图基名一致：`slashblade_blade_<基名去掉 blade_ 前缀？否>` —— 实际是 `item.slashblade_<贴图基名>.name`，例如 `item.slashblade_blade_yamato.name`、`item.slashblade_sphere_bladesoul.name`。

## 四、目录补全（32 刀 + 7 材料）

继承 1.7.10 的命名与分级，只保留 MITE 侧的面板/耐久/材质三要素（配方、刀铭、断裂、居合、耀魂体系仍未做）。

| 级别 | 物品 | 面板 | 耐久 | 材质 |
|---|---|---|---|---|
| T1 竹木 | 大太刀「」 | 5.5 | 800 | wood |
| T1 | 无铭刀「木偶」 | 5.0 | 600 | wood |
| T1 | 无铭刀「竹光」 | 6.0 | 1200 | wood |
| T1 | 名刀「银纸竹光」 | 7.0 | 2400 | iron |
| T2 铁器 | 无铭「无名」 | 8.5 | 8000 | iron |
| T2 | 利刀「白鞘」 | 9.0 | 12000 | iron |
| T2 | 木刀「铁刀木」 | 9.5 | 16000 | iron |
| T2 | 刚剑「胴田貫」 | 9.0 | 20000 | iron |
| T2 | 锈刀 | 7.5 | 6000 | iron |
| T2 | 无鞘的锈刀 | 8.0 | 7000 | iron |
| T2 | 折断的锈刀 | 3.5 | 64 | iron |
| T2 | 鄂门（锈） | 8.5 | 8000 | iron |
| T3 古代金属 | 鄂门 | 10.5 | 32000 | ancient_metal |
| T3 | 鄂门（封印） | 11.0 | 51200 | ancient_metal |
| T3 | 结月刀「付丧」 | 11.5 | 51200 | ancient_metal |
| T3 | 「千鹤」村正 | 12.0 | 76800 | ancient_metal |
| T3 | 枯石大刀 | 10.0 | 24000 | ancient_metal |
| T3 | 散华 | 12.5 | 76800 | mithril |
| T3 | 狐月刀「白狐」 | 12.5 | 102400 | mithril |
| T3 | 狐月刀「黑狐」 | 12.5 | 102400 | mithril |
| T3 | 夜叉 | 13.0 | 102400 | mithril |
| T3 | 「夜叉」鬼哭 | 13.5 | 128000 | mithril |
| T3 | 大蛇鄂门（锈） | 12.0 | 64000 | mithril |
| T4 终盘 | 大蛇鄂门 | 14.0 | 204800 | mithril |
| T4 | 魔剑「阎魔刀」 | 16.0 | 512000 | adamantium |
| T4 | 折断的阎魔刀 | 7.0 | 100 | iron |
| 露台系 | 「击柝」露台 | 6.0 | 1200 | wood |
| 露台系 | 「锐岩」露台 | 7.0 | 2000 | stone |
| 露台系 | 利刀「铁」露台 | 9.0 | 12000 | iron |
| 露台系 | 名刀「金刚」露台 | 12.0 | 76800 | diamond |
| 露台系 | 宝刀「山吹」露台 | 8.5 | 6000 | gold |
| 露台系 | 利刀「无名」红玉 | 9.0 | 9600 | iron |
| 材料 | 鞘 / 耀魂碎片 / 破碎的耀魂 / 耀魂铁锭 / 耀魂宝珠 / 耀魂结晶 / 耀偏方三八面体 | — | 堆叠 1/64/64/64/64/64/16 | — |

对照基准：原版铁剑 8 / 6400，秘银剑 9 / 51200，艾德曼剑 10 / 204800，ITE 振金剑 13 / 409600。阎魔刀仍是全局天花板。

## 五、创造栏代表图标

`CreativeTabSlashBlade.getTabIconItemIndex()` 每次调用都读 `SlashBladeRegistry.BLADES[0].itemID`；`BLADES[0]` 现在是大太刀「」，所以 tab 图标自动从旧的「无名」换成大太刀（128 徽章缩到 32×32 后绘制，游戏内为橙金菱形）。

## 六、构建

`build_sbmod.py` 本轮修了一个编码问题：javac 在中文 Windows 上会输出 GBK 提示，原来用 `text=True` 解码会抛 `UnicodeDecodeError`（并导致后续 `r.stderr[-4000:]` 为 None 的 `TypeError`）。改成 `capture_output=True` 后手动 `decode("utf-8","replace")`。

```
sources: 5
javac rc= 0
jar rc= 0
jar size: 114519
installed -> D:/MITEbuildmod/MITE-1.6.4-R196/.minecraft/mods/slashblade-0.1.0.jar
```

## 七、游戏内验证（15:14 启动，39 mods）

- 日志：`[slashblade] 已注册 32 把刀 + 7 个材料/鞘，创造栏 tab=25`；itemID 26266–26304。
- 32 条 `AttributeModifier` 全部等于设定面板（大太刀 5.5 … 阎魔刀 16.0）。
- `Missing resource` 里没有任何 `slashblade` 条目 → 39 张 32×32 贴图全部被图集收录。
- 创造栏第 3 页顶部第 4 格为「拔刀剑」tab（图标 = 大太刀橙金菱形），点开后标题「拔刀剑」，面板 8×5 格：32 把刀 4 行 + 7 个材料 1 行。
- tooltip 抽查：无铭刀「木偶」、狐月刀「白狐」（装备经验 0/200）、折断的锈刀，中文名与 `Average Quality / 装备等级:0/15 / 装备经验` 均正常。
- 图片证据：`worksteps/assets/10-slashblade-tab.png`、`10-tab-panel.png`、`10-icons-zoom.png`。

### 仍存在的非致命告警

- `No materials defined for item.slashblade_<材料>`（7 条，非工具物品的正常提示）。
- `item.slashblade_blade_*.name [id] is repairable but its lowest_crafting_difficulty_to_produce cannot be determined`（32 条，因为还没注册配方）。

## 八、未做 / 下一步

1. 配方（等用户构思，尽量用 MITE 已有材料按发展阶段编排）。
2. Boss 掉落：末影龙→折断的阎魔刀、九头蛇→大蛇鄂门（锈）、娜迦→鄂门（锈）、米诺陶/米诺菇→夜叉、凋灵→散华；刀架 `EntityBladeStand` 发光掉落。
3. 鄂门（真）/ 大蛇鄂门（锈）/ 鄂门（封印）目前是染色派生图，等 UI 有素材再换。
4. 刀铭、断裂、居合/技能、耀魂体系。
5. 3D 渲染（OBJ 或 GeckoLib geo.json）仍未做，当前是 2D 图标。

## 九、复现

```bash
# 1) 从 SlashBlade_ui 重新生成 39 张 32×32 图标
python sb-mod-src/tools/gen_icons_v2.py
# 2) 构建并安装
python build_sbmod.py
# 3) 启动客户端
python launch_bg.py
```
