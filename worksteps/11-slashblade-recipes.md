# 11 · 拔刀剑配方树（MITE 工作台等级 + 1.7.10 原式重设计）

> 轮次：第七轮（第 11 号文档）
> 需求来源：m02386 —— 大太刀/木偶归燧石台；无名、白鞘等以铁为原料的走铁台及以上；不接受原版木-铁-钻石三段跨度，要贴合 MITE 曲线并至少覆盖艾德曼；振金另做联动刀「无上快刀[振金]」（木偶 UI 改振金配色、数值同振金装备）；配方优先借用 1.7.10。
> 结论：33 条刀配方 + 4 条耀魂材料配方 + 1 条熔炼，门槛覆盖 燧石→铁→远古金属→秘银→艾德曼 五档，启动自检日志与 EMI 截图均可复核。

---

## 一、MITE 的两套约束

### 1. 工作台门槛

MITE 的配方门槛字段是 `ShapedRecipes.materialToCheckToolBenchHardnessAgainst`（`getMaterialToCheckToolBenchHardnessAgainst()`）。
FML 的 `ItemBlockRecipeRegistryMixin` 在 `CraftingManager` 构造时把事件里的配方交给 `CraftingManagerInvoker.addRecipe`，`CraftingManager.addRecipe` → `RecipeHelper.addRecipe` 会：

- 输出物**含金属**（`output_item.containsMetal()`）→ 门槛 = `output_item.getHardestMetalMaterial()`；
- 输出物**不含金属** → 门槛 `null`，也就是**背包里就能合成**。

所以只靠 `registerShapedRecipe` 无法让木刀限制在燧石台。本 mod 用 `CraftingManagerMixin`（`@Inject(method="<init>", at=@At("RETURN"))`）在配方表建好后统一修正：

1. `ItemBlade.benchOverride` 非 null → 直接按覆盖值写门槛；
2. 其余输出为 `ItemBlade` 且门槛为 null → 写 `Material.flint`（背包不可合成，燧石工作台及以上可合成）。

### 2. 合成时长（crafting difficulty）

MITE 的合成耗时 = 各材料 `crafting_difficulty_as_component` 之和（单位≈ticks，>100 后 `ticks=((d-100)^0.8)+100`，20 ticks/s）。材料不声明难度时日志会刷
`Warning: recipe for item.xxx, component crafting difficulty not set: item.xxx [id]`。

耀魂系七个材料因此显式声明（`BladeRecipes.applyComponentDifficulties()`）：

| 材料 | 组件难度 | 备注 |
|---|---|---|
| 鞘 | 300 | 木板×3 + 皮革 |
| 破碎的耀魂 | 200 | 只来自怪物掉落，另设 `setLowestCraftingDifficultyToProduce(200)` |
| 耀魂碎片 | 400 | 破碎的耀魂 ×2 |
| 耀魂铁锭 | 1200 | 碎片 ×4 + 铁锭 |
| 耀魂宝珠 | 1200 | 熔炼耀魂铁锭 |
| 耀魂结晶 | 2400 | 宝珠 ×4 |
| 耀偏方三八面体 | 4800 | 结晶 ×4 |

参照尺度：木板 80、原木 120、圆石 200、石头 240、青金石块 300、秘银块 57600、艾德曼块 230400。

---

## 二、配方全表（启动日志实测）

门槛与时长均取自 `[slashblade] recipe#N ...` 自检输出（`CraftingManagerMixin.slashblade$dumpBladeRecipes`）。

### 燧石工作台（5 条）

| 刀 | 配方（3×3） | 合成时长 |
|---|---|---|
| 无铭刀「木偶」 | `··#` / `·#·` / `S··`（木板 ×2 斜放 + 木棍） | 185 |
| 大太刀「」 | `W·W` / `·X·`（原木 ×2 + 木偶） | 425 |
| 无铭刀「竹光」 | `S·S` / `·X·`（木棍 ×2 + 大太刀） | 475 |
| 「击柝」露台 | `P·P` / `·X·`（木板 ×2 + 木偶） | 345 |
| 「锐岩」露台 | `C·C` / `·X·`（圆石 ×2 + 击柝） | 745 |

### 铁工作台（12 条）

| 刀 | 配方（3×3） | 合成时长 |
|---|---|---|
| 名刀「银纸竹光」 | `·I·` / `SX·` / `P··`（铁锭 + 线 + 竹光 + 纸） | 1325 |
| 利刀「无名」红玉 | `R·R` / `·X·`（红石 ×2 + 银纸竹光） | 1375 |
| 利刀「白鞘」 | `··I` / `·I·` / `XG·`（铁锭 ×2 + 金锭 + 木偶） | 2185 |
| 无铭「无名」 | `·B·` / `L#C` / `SG·`（烈焰棒 + 青金石块 + 白鞘 + 煤炭块 + 线 + 金锭） | 3230 |
| 木刀「铁刀木」 | `W·W` / `·X·` / `·P·`（原木 ×2 + 白鞘 + 耀魂碎片） | 2825 |
| 刚剑「胴田貫」 | `·I·` / `IXI` / `·D·`（铁锭 ×2 + 白鞘 + 耀魂铁锭） | 5785 |
| 锈刀 | `·I·` / `IFI`（铁锭 ×2 + 燧石） | 2500 |
| 无鞘的锈刀 | `X·` / `F·`（锈刀 + 燧石） | 2600 |
| 折断的锈刀 | `XF`（无鞘的锈刀 + 燧石） | 2700 |
| 鄂门(锈) | `·P·` / `PXP` / `·P·`（耀魂宝珠 ×4 + 无鞘的锈刀） | 7400 |
| 利刀「铁」露台 | `I·I` / `·X·`（铁锭 ×2 + 锐岩） | 2345 |
| 宝刀「山吹」露台 | `G·G` / `·X·`（金锭 ×2 + 锐岩；金比铁软，门槛由 `benchOverride` 抬到铁台） | 1545 |

### 远古金属工作台（6 条）

| 刀 | 配方（3×3） | 合成时长 |
|---|---|---|
| 鄂门 | `·P·` / `PXP` / `·P·`（宝珠 ×4 + 鄂门锈） | 12200 |
| 鄂门(封印) | `·P·` / `PXP` / `·P·`（宝珠 ×4 + 鄂门） | 17000 |
| 结月刀「付丧」 | `E·D` / `·X·` / `S·G`（绿宝石块 + 钻石块 + 白鞘 + 宝珠 + 金块） | 28585 |
| 「千鹤」村正 | `·P·` / `PXL` / `·P·`（宝珠 ×4 + 付丧 + 青金石块） | 32485 |
| 枯石大刀 | `·C·` / `CXC` / `·P·`（圆石 ×3 + 铁刀木 + 耀魂碎片） | 3825 |
| 名刀「金刚」露台 | `D·D` / `·X·`（钻石 ×2 + 铁露台；钻石不进工作台等级表，门槛由 `benchOverride` 定远古金属台） | 5545 |

### 秘银工作台（7 条）

| 刀 | 配方（3×3） | 合成时长 |
|---|---|---|
| 大蛇鄂门(锈) | `O·O` / `OXO` / `·P·`（黑曜石 ×2 + 鄂门 + 宝珠） | 14360 |
| 散华 | `PPP` / `PXP` / `PPP`（宝珠 ×8 + 村正） | 42085 |
| 狐月刀「白狐」 | `·P·` / `PXP` / `·P·`（结晶 ×4 + 散华） | 51685 |
| 狐月刀「黑狐」 | `C·C` / `·X·` / `C·C`（煤炭块 ×4 + 白狐） | 52165 |
| 夜叉 | `·P·` / `PXP` / `·P·`（结晶 ×4 + 白狐） | 61285 |
| 「夜叉」鬼哭 | `PPP` / `PXP` / `PPP`（结晶 ×8 + 夜叉） | 80485 |
| 大蛇鄂门 | `MPM` / `PXP` / `MPM`（秘银锭 ×4 + 宝珠 ×4 + 大蛇锈） | 44760 |

### 艾德曼工作台（3 条）

| 刀 | 配方（3×3） | 合成时长 |
|---|---|---|
| 折断的阎魔刀 | `A·A` / `·C·`（艾德曼锭 ×2 + 耀魂结晶；临时配方，将来改末影龙掉落） | 53600 |
| 魔剑「阎魔刀」 | `CAC` / `AXA` / `CAC`（结晶 ×4 + 艾德曼锭 ×4 + 折断阎魔刀） | 165600 |
| 无上快刀[振金] | `VCV` / `CXC` / `VCV`（振金锭 ×4 + 结晶 ×4 + 大蛇鄂门） | 259160 |

### 耀魂材料（不属于工作台等级）

| 产物 | 配方 | 备注 |
|---|---|---|
| 耀魂碎片 | 破碎的耀魂 ×2 | |
| 耀魂铁锭 | 碎片 ×4 + 铁锭（环） | |
| 耀魂宝珠 | 熔炼耀魂铁锭 | `FurnaceRecipes.addSmelting` |
| 耀魂结晶 | 宝珠 ×4 | |
| 耀偏方三八面体 | 结晶 ×4 | |

---

## 三、为什么这样排

- **材料就地取材**：MITE 没有竹子、没有木剑/石剑，1.7.10 的"木剑→竹光"链改写成 **木板/木棍/原木 → 木偶 → 大太刀 → 竹光**，全部落在燧石台。
- **不是木-铁-钻石三段**：真正的跳跃点是 **古代金属（远古金属）→ 秘银 → 艾德曼**。鄂门家族用"耀魂宝珠环"一级级升（锈→普通→封印），材质从铁升到远古金属；秘银段用黑曜石/秘银锭；艾德曼段才出现结晶大配方。
- **耀魂是贯穿主轴**：碎片（怪物掉落）→ 铁锭 → 宝珠（熔炼）→ 结晶 → 偏方三八面体，后面几把刀全靠它，符合"越晚越依赖掉落物"的 MITE 节奏。
- **合成时长递进**：185（木偶）→ 3.2k（无名）→ 12k（鄂门）→ 42k（散华）→ 165k（阎魔刀）→ 259k（振金刀），量级与原版秘银/艾德曼装备同阶。

---

## 四、修补材料（铁砧）

`ItemTool.getRepairCost()` 是 final，但 `Item.getRepairItem()` 可覆盖；`BlockAnvil.getIsRepairable` 只比较 Item 身份，所以：

| 刀 | 修补材料 |
|---|---|
| 大太刀「」 | 圆石 |
| 无铭刀「木偶」/「竹光」 | 木板 |
| 「击柝」露台 | 木板 |
| 「锐岩」露台 | 圆石 |

其余刀走 MITE 默认（按材质吃对应金属粒）。

---

## 五、联动刀「无上快刀[振金]」

- 数值：面板 **13.0**、耐久 **409600**、材质 `Material.adamantium` —— 与 MITE-ITE 振金剑同档（振金 `material.durability=512`、剑伤害 9，配 MITE 品质后为 13 / 409600）。
- 图标：`tools/gen_vibranium_icon.py` 取 `SlashBlade_ui/无铭刀「木偶」.png`，HSV 重着色（暖色 → 198~210° 电光蓝、青色描边提亮）→ 32×32。
- 配方：大蛇鄂门 + 振金锭 ×4 + 耀魂结晶 ×4（艾德曼工作台）—— 只有装了 MITE-ITE（`item.vibranium`）才会注册；找不到时只 warn 不报错。
- 名称带 `§b` 青色：`§b无上快刀[振金]§f`。

---

## 六、验证

1. **配方自检**（`latest.log` 1320–1352 行，16:18:16）：

```
[slashblade] recipe#1 item.slashblade_blade_wood bench=Flint diff=185.0
[slashblade] recipe#8 item.slashblade_blade_agito bench=Ancient Metal diff=12200.0
[slashblade] recipe#14 item.slashblade_blade_sange bench=Mithril diff=42085.0
[slashblade] recipe#20 item.slashblade_blade_yamato bench=Adamantium diff=165600.0
[slashblade] recipe#21 item.slashblade_blade_vibranium bench=Adamantium diff=259160.0
[slashblade] 刀配方自检：共 33 条
```

2. **Mixin 注入**：`Mixing CraftingManagerMixin from slashblade.mixins.json into net.minecraft.CraftingManager`。
3. **材料难度**：`component crafting difficulty not set` 里已无任何 `slashblade` 材料（剩余 14 条来自筛子/实用工艺等其它 mod）。
4. **游戏内 EMI**：
   - 无铭刀「木偶」= 木板 ×2 斜放 + 木棍（`assets/11-recipe-wood.png`）；
   - 无上快刀[振金] = 振金锭 ×4（四角）+ 耀魂结晶 ×4（四边）+ 大蛇鄂门（中），见 `assets/11-vibranium-recipe.png`；
   - 创造栏 tooltip：`无上快刀[振金] / Average Quality / 装备等级:0/15 / 装备经验:0/200`（`assets/11-vibranium-tooltip.png`），经验上限 200 与 409600 耐久对应。
5. **构建**：`python build_sbmod.py` → javac rc=0、jar 124486 B、装入 `MITE-1.6.4-R196/.minecraft/mods/slashblade-0.1.0.jar`。

---

## 七、未做 / 待办

- **Boss 掉落**：末影龙 → 折断的阎魔刀、九头蛇 → 大蛇鄂门(锈)、娜迦 → 鄂门(锈)、米诺陶/米诺菇 → 夜叉、凋灵 → 散华（需手持刀击杀），以及发光刀架 `EntityBladeStand`。当前"折断的阎魔刀"用临时配方顶上。
- **断裂系统**：耐久 1 点 → 折断变体、伤害降级、30% 双倍消耗。
- **刀铭 / 锻造 / 连击乘区**（方案见 `修改方案.txt`）。
- **居合、耀魂技能、评级 UI** 全部搁置。
- **模型**：手持 / 掉落物 / 第一三人称渲染（下一步）。
- 非致命告警：7 条 `No materials defined for item.slashblade_*`（材料物品没 `setMaterial`，与合成无关）。

---

## 八、复现

```bash
python build_sbmod.py                      # 编译 + 打包 + 安装到 mods/
python launch_bg.py                        # 启动客户端
grep -a "recipe#" MITE-1.6.4-R196/.minecraft/logs/latest.log
grep -a "component crafting difficulty not set" MITE-1.6.4-R196/.minecraft/logs/latest.log | grep -c slashblade
```

游戏内：创造栏第 3 页 → 「拔刀剑」tab → 悬停物品按 `R` 查看配方（EMI）。
