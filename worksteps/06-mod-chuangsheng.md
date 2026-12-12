# 06 创生之剑 mod：实现、构建、安装与两次问题修复

本文件记录"创生之剑"mod 从零实现到游戏内验证通过的完整过程，含两个后续问题的根因与修复：①创造栏没有独立分类、②分页创造栏第 2/3 页 UI 错位。

## 1. 需求（用户下达）

| 项目 | 要求 |
|---|---|
| 物品 | 创生之剑（Sword of Creation） |
| 耐久 | 6,400,000 |
| 攻击力 | 10,000,000 |
| 配方 | 2 个钻石块 + 1 个原木，摆法与钻石剑一致（钻石块占钻石位、原木占木棍位） |
| 工作台 | 铁工作台及以上 |
| 贴图 | 工作区 `chuangshengzhijian.png`（16×16 RGBA） |
| 加载器 | FishModLoader 3.4.4 / MC 1.6.4-MITE / Java 17 |
| 其他 | 创造栏需要独立分类 tab；贴图朝向与手持一致 |

## 2. 源码结构（D:\MITEbuildmod\mod-src）

```
src/main/java/com/chuangsheng/
  ChuangShengMod.java         ModInitializer：addResourcePackDomain + 注册 ModRegistry
  ModRegistry.java            物品与配方注册事件
  ItemChuangShengSword.java   extends ItemSword（Material.iron）
  CreativeTabChuangSheng.java extends GlacierCreativeTabs（RustedIronCore 提供）
src/main/resources/
  fml.mod.json                id=chuangsheng, entrypoints.main, depends
  assets/chuangsheng/textures/items/chuangsheng_zhijian.png
  assets/chuangsheng/icon.png
  assets/chuangsheng/lang/zh_CN.json / en_US.json（物品名 + itemGroup.chuangsheng）
```

关键实现细节：

- 物品 id 取 `26000`（Item 构造参数，实际 itemID = 256 + 26000 = 26256），避开 MITE 内置 id；
- 攻击力通过覆写 `getBaseDamageVsEntity()` 与 `getCombinedDamageVsEntity()` 返回 10,000,000F，`setMaxDamage(6400000)`；
- 材质选 `Material.iron` 而非 diamond：MITE 的 `RecipeHelper.addRecipe` 依据输出物品材质的金属硬度决定工作台等级需求，iron 恰好对应"铁工作台及以上"；
- 图标注册必须带命名空间：`event.register(MOD_ID, "chuangsheng:chuangsheng_zhijian", "chuangshengSword", item)`。FML 的 `getTexturePrefix()` 恒为空串，传裸名会去 `minecraft` 域找 `textures/items/chuangsheng_zhijian.png` 并报 Missing resource；
- 配方 `registerShapedRecipe(result, true, "X","X","S", 'X'=Block.blockDiamond, 'S'=Block.wood)`；Block 参数在 `CraftingManager.addRecipe` 中转为 `new ItemStack(block,1,Short.MAX_VALUE)`，所以任意原木都算。

## 3. 构建与安装

`D:\MITEbuildmod\build_mod.py`：

- javac：`C:\Program Files\Java\jdk-17\bin\javac.exe`，`-encoding UTF-8 -source 17 -target 17 -proc:none`
- classpath：`.fml/remappedJars/1.6.4-MITE.jar-3.4.4.jar`（反混淆 MC）+ `FishModLoader-v3.4.4.jar`（fml api / MITEEvents / ModResourceManager）+ `guava-14.0.jar` + `lwjgl-2.9.4-nightly-20150209.jar` + `mods/rustedironcore-1.6.1.jar`（GlacierCreativeTabs）
- 输出 `mod-src/build/chuangsheng-1.0.0.jar`，并直接复制到实例 `mods/`

> `-proc:none` 必须有：FML 自带 SpongePowered Mixin 注解处理器会报 "No default obfuscation environment was specified"。

## 4. 启动验证方法

`launch_bg.py` 直接复现 HMCL 的启动命令：从 `versions/1.6.4-MITE/1.6.4-MITE.json` 拼 classpath 与 `minecraftArguments`，把 `libraries/**/*natives-windows*.jar` 解到独立 `_natives_<epoch>` 目录（固定目录会因 dll 占用报 FileExistsError），再以 `net.xiaoyu233.fml.relaunch.client.Main` 启动。不提取 natives 会报 `UnsatisfiedLinkError: no lwjgl64 in java.library.path`。

游戏内验证手段：桌面截图（窗口 origin 853,480，点击坐标 = origin + 图像像素）+ 读 `.minecraft/logs/latest.log` 的 `[chuangsheng]` 行。

## 5. 问题一：没有独立创造栏分类

**现象**：物品能注册、能在 Combat 分类里看到，但创造栏没有"创生之剑"分类 tab。

**根因**：原版 `CreativeTabs.creativeTabArray` 长度为 12 且 0–11 全被原版占用；实例装了 RustedIronCore，它用 `GlacierCreativeTabs` 把所有 tab 收进自己的 `ArrayList` 并接管 `GuiContainerCreative` 实现分页显示。只把自己的 tab 塞进 `creativeTabArray`、不放进 RustedIronCore 的列表，就永远不会被绘制。

**修复**：`CreativeTabChuangSheng extends GlacierCreativeTabs`，构造 `super("chuangsheng")`，覆写 `getTabIconItemIndex()` 返回本 mod 剑的 itemID；`fml.mod.json` 增加 `"rusted_iron_core": ">=1.6.0"` 依赖。同时删掉了早期自写的 `CreativeTabHelper`（Unsafe 扩数组）与 `GuiCreativeTabMixin`。

## 6. 问题二：分页创造栏第 2/3 页 UI 错位

**根因**：RustedIronCore 的分页 GUI 用一个"页码 + 全局索引"计算规则：第 0 页是 12 个原版 tab，第 1 页起每页 10 个（`start = tabPage*10 + (tabPage!=0?2:0)`）。它**同时**把 `selectedTabIndex` 当作列表下标去取 tab（`newCreativeTabArray.get(selectedTabIndex)`）。如果某个 tab 的 `tabIndex` 与它在列表中的位置不一致，整页 tab 的位置就会整体错位。早期实现硬编码 `super(12, ...)` 并把数组扩到 13，正好制造了这种索引/位置不一致。

**修复**：让 `GlacierCreativeTabs` 构造自动分配 index（`IdUtilExtra.getNextCreativeID()`）并自动入列表，索引与位置天然一致。实测分配到的 tab=19，位于第 2 页底部第 3 格。

## 7. 问题三：贴图朝向

原图刃尖朝左上，手持与创造栏图标都朝右上（与原版剑一致），故用 Pillow 做水平镜像：

```python
img = Image.open("chuangshengzhijian.png").convert("RGBA")
img.transpose(Image.FLIP_LEFT_RIGHT).save("mod-src/src/main/resources/assets/chuangsheng/textures/items/chuangsheng_zhijian.png")
```

## 8. 最终验证结果（日志 + 截图）

- 日志：`[chuangsheng] 已注册物品 创生之剑 itemID=26256，专属创造栏 tab=19`、`[chuangsheng] 已注册配方：钻石块x2 + 原木x1（铁工作台及以上）`，无 CONFLICT、无 Missing resource；
- 创造栏顶部出现 `< 1/3 >` 分页；第 2 页共 10 个扩展 tab，本 mod 的剑 tab 在底部第 3 格；点击后标题"创生之剑"，格内 1 件物品，tooltip：创生之剑 / Average Quality / 装备等级:0/15 / 装备经验:0/158；
- 第 3 页排列整齐，无错位；
- 贴图在创造栏与手持视角均朝右上，与原版剑一致。

截图见 `assets/tab-selected.png`、`assets/texture-compare.png`。

## 9. 复现步骤

```bash
python build_mod.py                     # 编译 + 打包 + 安装到 mods/
python launch_bg.py                     # 启动客户端（窗口 origin 853,480）
# 游戏内：创造模式 → E → 点顶部 ">" 翻到 2/3 页 → 底部第 3 格
```

## 10. 触及距离 = 5（追加需求）

用户要求："MITE 拥有触及距离的设定，修改创生剑的触及距离为 5"。

### 10.1 MITE 的触及距离模型（反编译 `EntityPlayer`/`Item`/`MITEConstant`）

| 场景 | 公式 | 基础值 |
|---|---|---|
| 方块交互（挖掘/放置） | `MITEConstant.player_block_reach` + `Item#getReachBonus(Block,int)` | 2.75 |
| 近战攻击实体 | `MITEConstant.player_attack_reach` + `Item#getReachBonus()` + 高度修正 | 1.5 |
| 右键实体互动 | `MITEConstant.player_entity_interaction_reach` + `Item#getReachBonus(Entity)` | 2.5 |
| 创造模式 | 一律 5.0（`hasExtendedReach()`） | 5.0 |

另外：`ItemTool` 构造里默认 `setReachBonus(0.75f)`，且 `Item#getReachBonus(Block,int)` 是 **final**，只有 `isEffectiveAgainstBlock` 为真时才返回加成（所以工具只对自己擅长的方块获得额外距离；剑的默认加成只对地毯/树叶/植物等软方块生效）。

### 10.2 实现

要让三种场景都正好 5，需要分别覆盖：

- `getReachBonus()` → 3.5（攻击：1.5 + 3.5 = 5）
- `getReachBonus(Entity)` → 2.5（互动：2.5 + 2.5 = 5）
- `getReachBonus(Block,int)` 是 final，无法覆写 → 新增 mixin `com.chuangsheng.mixin.ItemReachMixin`，在 `@At("HEAD")` 拦截并仅对 `ItemChuangShengSword` 返回 2.25（方块：2.75 + 2.25 = 5）

mixin 配置 `resources/chuangsheng.mixins.json`（注意用 `mixins` 数组 + `minVersion`，这与示例 mod 一致；早前 Gui 的 mixin 没生效就是因为配置写成了 `"client": [...]` 且缺少 minVersion）：

```json
{
  "required": true,
  "minVersion": "0.8",
  "package": "com.chuangsheng.mixin",
  "compatibilityLevel": "JAVA_17",
  "target": "DEFAULT",
  "mixins": ["ItemReachMixin"],
  "injectors": { "defaultRequire": 1 }
}
```

### 10.3 验证

启动日志（`logs/latest.log`）：

```
Selecting config chuangsheng.mixins.json
Preparing chuangsheng.mixins.json (1)
Mixing ItemReachMixin from chuangsheng.mixins.json into net.minecraft.Item
[chuangsheng] 已注册物品 创生之剑 itemID=26256，专属创造栏 tab=19
[chuangsheng] 触及距离：方块 5.00（2.75 + 2.25），攻击 5.00（1.5 + 3.50），右键互动 5.00（2.5 + 2.50）
```

启动无异常，物品/配方/tab 均正常。创造模式下原本就是 5 格，实际差异体现在生存模式。
