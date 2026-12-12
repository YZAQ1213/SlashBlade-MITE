# 07 — SlashBlade 1.6.2 → MITE 1.6.4 移植可行性评估

> 源码：`SlashBlade-1.6.2.zip`（150 条目，Forge 1.6.2 工程）
> 解压位置：`sb-src/SlashBlade-1.6.2/`
> 目标平台：MITE 1.6.4 R196 + FishModLoader 3.4.4 + Java 17
> 结论日期：2026-12-12

---

## 一、结论先行

**技术可行，但不是"改包/换依赖"级别的移植，而是"重写 40%~50%"的移植。**

- 没有任何一处是**死路**：Forge 提供的注册点/事件/渲染钩子，MITE 平台要么有对应的 FML 事件，要么可以用 mixin 补出来（同实例的 TwilightForest-MITE 就是先例：它用 mixin 注入了 `RenderItem`、`RenderPlayer`、`ItemRenderer`、`GuiIngame`、`Minecraft`、`PlayerControllerMP`）。
- 工作量主体在三块：**物品核心逻辑（组合技/耐久/NBT）**、**OBJ 模型渲染管线**、**伤害系统对接**。
- 粗略估算：**完整功能移植 15~20 人日**；**可玩 MVP（1 把刀 + 组合技 + 基础渲染）5~7 人日**。
- 许可证无阻碍：`resources/readme.txt` 写明「自己責任の下に…好きにするべし」（随意使用、不负责任），冲击波源码借自蛍光塗料氏的无铭剑且同条件。

---

## 二、源码规模与模块分布

50 个 `.java`，共 10,104 行；资源 5,046,160 字节（大量 `.obj`/`.mqo` 模型与贴图）。

| 模块 | 文件 | 行数 | Forge API 命中 | 说明 |
|---|---|---|---|---|
| 物品核心 | `ItemSlashBlade`(1987) / `ItemRendererBaseWeapon`(1029) / 5 个子类 | 3554 | 46 | 组合技状态机、伤害、NBT、耐久、渲染 |
| 实体与特效 | `EntityPhantomSword`(686) / `EntityDrive`(504) / `EntityDirectAttackDummy`(488) / `EntityBladeStand`(244) / 3 个渲染器 | 2418 | 18 | 纯客户端视觉实体为主 |
| 入口/配置 | `SlashBlade`(905) / `InitProxy` / `InitProxyClient` / `ConfigEntityListManager` / `asm/Transformer` | 1848 | 176 | Forge 注册与配置的重灾区 |
| 配方 | 5 个 `IRecipe` + `RecipeBladeSoulUpgrade` | 654 | 12 | 依赖 OreDictionary 与自定义 IRecipe |
| 能力/UI | `StylishRankManager`(285) / `StylishRankRenderer`(139) / `JustGuard`(125) | 549 | 8 | HUD 评级 + 格挡判定 |
| 必杀技 | `specialattack/*`（Drive/SlashDimension/Spear/WaveEdge） | 348 | 0 | 纯逻辑，几乎可直接搬 |
| 命名刀/其它 | `named/*` 7 个、`asm/CorePlugin` 等 | 726 | — | 依赖掉落事件与配置 |

---

## 三、目标平台（MITE + FML 3.4.4）到底提供什么

反编译 `FishModLoader-v3.4.4.jar`（7194 条目、6746 个 class）与 `1.6.4-MITE.jar-3.4.4.jar`（1868 个 class，**全部拍平在 `net.minecraft.*` 单包**，无 `cpw.mods.fml`、无 `net.minecraftforge`）后确认：

### 3.1 可直接使用的 FML 注册点（`net.xiaoyu233.fml.reload.event`）

| 事件 | 关键方法 | 用途 |
|---|---|---|
| `ItemRegistryEvent` | `register(namespace, resourceLocation, unlocalizedName, Item[, CreativeTabs])` | 物品注册 |
| `RecipeRegistryEvent` | `registerShapedRecipe(ItemStack, boolean, Object...)` / `registerShapelessRecipe(...)` | 工作台配方（**仅这两种**） |
| `EntityRegisterEvent` | `register(Class<? extends Entity>, ...)` | 4 个自定义实体 |
| `EntityRendererRegistryEvent` | `register(Class<? extends Entity>, net.minecraft.Render)` | 实体渲染器（**唯一**的自定义渲染注册点） |
| `PacketRegisterEvent` | `register(boolean, boolean, Class<?>)` | 自定义网络包 |
| `MITEEvents` | `EventBus MITE_EVENT_BUS` + `@Subscribe` | Guava EventBus，注册类事件 |
| `LanguageResourceReloadEvent` | — | 语言文件 |
| `RecipeModifyEvent` / `SmeltRecipeRegistryEvent` / `AchievementRegistryEvent` / `CommandRegisterEvent` / `PlayerLoggedInEvent` / `SoundsRegisterEvent` / `TileEntityRegisterEvent` / `HandleChatCommandEvent` | — | 其它 |

配置系统：`net.xiaoyu233.fml.config.{Config, ConfigCategory, ConfigEntry, RangedConfigEntry, ConfigRegistry, ConfigRoot}`。

### 3.2 平台**没有**、必须替代的东西

| Forge 设施 | MITE/FML 现状 | 替代方案 |
|---|---|---|
| `GameRegistry` | 无 | 上表 `ItemRegistryEvent` / `BlockRegistryEvent` / `EntityRegisterEvent` |
| `OreDictionary` | 无 | 配方改为**具体物品/材质的 ItemStack**；MITE 用 `Item.getMaterial(...)` 体系 |
| `Configuration`/`Property` | 无 | `net.xiaoyu233.fml.config.Config` |
| `MinecraftForge.EVENT_BUS`（LivingHurt / LivingDrops / PlayerDestroyItem / RenderPlayer / RenderWorldLast / Tick） | 无 | **mixin** 注入 `EntityLivingBase`/`EntityPlayer`/`RenderPlayer`/`Minecraft` |
| `ITickHandler`/`TickRegistry`（客户端 tick、HUD、按键） | 无 | mixin `Minecraft.runTick` / `GuiIngame.renderGameOverlay`（TwilightForest 的 `MinecraftMixin`/`GuiIngameMixin` 先例） |
| `KeyBindingRegistry` | 无 | mixin `GameSettings`/`Minecraft` 添加 `KeyBinding` |
| `MinecraftForgeClient.registerItemRenderer` / `IItemRenderer` | **无任何物品渲染注册点** | mixin `ItemRenderer.renderItem`（第一人称）、`RenderItem.doRenderItem`（掉落物）、`RenderItem.renderItemIntoGUI`（GUI/EMI）、`RenderPlayer.renderEquippedItems`（背后挂刀） |
| `IModelCustom`/`WavefrontObject`/`ObjModelLoader` | 无（MITE 只有 `ModelBase`/`ModelRenderer`） | **自研/移植 OBJ 加载器**（Forge 版约 700 行）或改用 `ModelBase` 方块模型 |
| `ShapedOreRecipe`/`ShapelessOreRecipe` | 无 | `RecipeRegistryEvent` + 具体物品 |
| 自定义 `IRecipe`（5 个） | 无注册点 | mixin `CraftingManager`/`InventoryCrafting`，或改为 MITE 铁砧（`BlockAnvil`/`registerAnvil`）流程 |
| `ChestGenHooks` | 无 | mixin 宝箱生成或删除该内容 |
| `IThrowableEntity` | 无 | 删掉接口（自定义实体本就不走原版投掷） |
| `net.minecraft.launchwrapper.IClassTransformer` | `net.xiaoyu233.fml.asm.IClassTransformer` + 官方 mixin | 253 行 ASM 全部改写为 mixin |

### 3.3 MITE 核心类的签名差异（照名字改不够，必须改语义）

- `Item`：`onItemRightClick(EntityPlayer, float, boolean)`（不是 `ItemStack, World, EntityPlayer`）；`onBlockDestroyed(BlockBreakInfo)`；`onUpdate(ItemStack, World, Entity, int, boolean)`；`addInformation(..., Slot)`；
  - **有** `hitEntity(ItemStack, EntityLivingBase, EntityLivingBase)`（可承接 `onLeftClickEntity` 的逻辑）、`getItemInUseAction(ItemStack, EntityPlayer)`→`EnumItemInUseAction{EAT,DRINK,BLOCK,BOW}`、`getMaxItemUseDuration(ItemStack)`、`onPlayerStoppedUsing(...)`、`getItemAttributeModifiers()`→Guava `Multimap`、`getScaledDamage(float)`、`getMeleeDamageBonus()`、`setReachBonus(float)`；
  - **没有** `onLeftClickEntity`、`onEntitySwing`、`onUsingItemTick`、`setDamage(ItemStack,int)`、`getIsRepairable`、`canHarvestBlock`、`EnumAction`。
- `ItemSword`：`protected ItemSword(int, Material)`；有 `getBaseDamageVsEntity()`、`getBaseDecayRateForAttackingEntity(ItemStack)`、`getNumComponentsForDurability()`。
- `ItemStack`：`getItemDamage`/`getItemSubtype`/`getRemainingDurability`/`tryDamageItem(World,int,boolean)`→`ItemDamageResult`；没有 1.6.4 的"耐久条即 damage"直读语义。
- 实体伤害：`EntityLivingBase.attackEntityFrom(Damage)`→`EntityDamageResult`（**不是 `DamageSource, float`**）；`Damage`/`DamageSource`（`protected DamageSource(String)`，可自定义）/`EntityDamageResult` 全套自研；`getHealth/setHealth` 是 `final`。
- 属性：`Attribute`/`AttributeModifier`/`SharedMonsterAttributes` **类名与 1.6.4 一致**，但属主地图在 `BaseAttributeMap`，代码基本可按名迁移。
- `FurnaceRecipes.addSmelting(int, ItemStack)` 只有两参。
- 客户端：`ItemRenderer.renderItem(EntityLivingBase, ItemStack, int)`（第一人称）、`RenderItem.doRenderItem / renderItemIntoGUI`、`RenderPlayer.renderEquippedItems(EntityLivingBase, float)`（**ASM 注入目标方法在 MITE 里存在**）、`GuiIngame.renderGameOverlay`、`KeyBinding` 类仍在。

源码中的调用频次（改写工作量指示）：`getItemDamage` 13、`setItemDamage` 20、`getDamageVsEntity` 18、`AttributeModifier` 20、`setDamage(` 4、`onLeftClickEntity` 3、`onEntitySwing` 2、`getItemUseAction` 1、`getIsRepairable` 8、`attackEntityFrom` 10、`getItemAttributeModifiers` 2、`SharedMonsterAttributes` 7、`PotionEffect` 10、`onUpdate` 10。

---

## 四、逐模块移植难度与映射（含行号锚点）

### A. 入口/注册/配置 —— 难度 B（1.5~2 人日）
- `SlashBlade.java:101` `Configuration mainConfiguration`、`:121` `new Configuration(...)`、`:185` `GameRegistry.registerItem`、`:268-323` `OreDictionary` 相关 → 改 FML `Config` + `ItemRegistryEvent` + 具体物品配方。
- `InitProxyClient.java:26-32` 7 次 `registerItemRenderer`、`:36` `TickRegistry`、`:39-43` `RenderingRegistry.registerEntityRenderingHandler`、`:45-48` `KeyHandler` → 物品渲染改 mixin，实体渲染改 `EntityRendererRegistryEvent`，tick/按键改 mixin。
- `@Mod`/`@NetworkMod`/`@SidedProxy` 全部删除，换 `ModInitializer` + `fml.mod.json`。
- **可直接复用**我们创生之剑工程的：`fml.mod.json` 规范、`*_*.mixins.json` 规范（`mixins` 列表，不要写 `client`）、`build_mod.py` javac 直编流水线、`launch_bg.py` 启动脚本、创造栏 tab（RustedIronCore `GlacierCreativeTabs`）。

### B. 物品核心 `ItemSlashBlade` —— 难度 C（4~6 人日）
- 组合技状态机：`:622 onLeftClickEntity` → 改 `hitEntity` 或 mixin `EntityPlayer.attackTargetEntityWithCurrentItem`；`:662 onItemRightClick` 签名换 `(EntityPlayer, float, boolean)`；`:712 onUsingItemTick` 不存在 → 用 `onUpdate(ItemStack, World, Entity, int, boolean)` 计时 + `getItemInUseAction` 返回 `BLOCK`/`getMaxItemUseDuration` + `onPlayerStoppedUsing` 收招，或 mixin 物品使用逻辑。
- 追加伤害：`:429 hitEntity` 里对目标 `attackEntityFrom(new Damage(customSource, amount))`；自定义 `DamageSource` 用 protected 构造器派生（原工程里自带 `DamageSourceAccessHelper`，说明 1.6.2 上也是绕过构造器限制）。
- 属性：`:463 getItemAttributeModifiers` 映射到 `net.minecraft.Attribute`/`AttributeModifier`（`SharedMonsterAttributes.attackDamage` 等）。
- 耐久：`setMaxDamage` 在 MITE 是 `final`（我们用 `setMaxDamage(6400000)` 已验证可行），但 `setItemDamage` 语义与 MITE 的"剩余耐久 + 品质/等级"体系冲突；MITE 物品自带**装备等级/经验**（创生之剑 tooltip 已见"装备等级:0/15"），可考虑把 SlashBlade 的"魂（ProudSoul）"直接并入这套等级系统，反而更贴合 MITE 设定。
- 附魔/音效/粒子：可基本保留（`Enchantment`、`World.playSound*`、`spawnParticle` 均在）。

### C. 渲染管线 —— 难度 C（3~4 人日）
- `ItemRendererBaseWeapon.java` 1029 行依赖 Forge `IItemRenderer` + `IModelCustom`（`renderAll`/`renderPart`），无平台替代。
- 资源 5MB 的 `.obj`/`.mqo` + `blade.png` 贴图 → 需要 OBJ 解析器；**建议直接移植 Forge 1.6.2 的 `WavefrontObject`**（约 700 行，接口只需 `renderAll`/`renderPart`，改动量小）。
- 4 个渲染入口（第一人称 / 掉落物 / GUI 图标 / 装备在背后）分别用 4 个 mixin 注入，TwilightForest 已验证同样手法可行。
- 原 ASM（`asm/Transformer.java` 253 行）只是"在 `RenderPlayer.renderEquippedItems` 方法头插入背后挂刀渲染"，MITE 里同名方法存在 → 改成 `@Inject(at=@At("HEAD"))` 即可，半天。

### D. 实体与特效 —— 难度 B（2~3 人日）
- 3 个战斗实体 + 刀架实体共 2418 行；`moveEntity`/`motionX`/`worldObj`/`setDead`/`riddenByEntity` 等字段方法 MITE 全有，主要改 `attackEntityFrom` 签名与 `entityInit` 的数据监听（MITE 的 `DataWatcher` 仍在）。
- 注册：`EntityRegisterEvent` + `EntityRendererRegistryEvent`（`net.minecraft.Render`）。
- 原工程**没有** `IPacketHandler`/`Packet250`，实体是客户端自生成的视觉效果；MITE 端可沿用（单人）；若要多人才需要 `PacketRegisterEvent`。

### E. 配方 —— 难度 B（1.5 人日）
- 5 个自定义 `IRecipe`（升级/唤醒/修复/包裹/调位）在 FML 只有 shaped/shapeless 的情况下**无注册点**：mixin `CraftingManager` 或改用 MITE 铁砧（`BlockAnvil` 已存在，`ItemRegistryEvent.registerAnvil` 可注册）。
- 所有 `OreDictionary` 引用（`:1852,1893` 等）换成具体物品（MITE 有自己的材料体系 `Material`）。

### F. 能力/UI/按键 —— 难度 B（1.5~2 人日）
- `StylishRankRenderer`（HUD）→ mixin `GuiIngame.renderGameOverlay`；`KeyHandler` → mixin `Minecraft`/`GameSettings` 添加键位；`JustGuard` 需要拦 `EntityPlayer.attackEntityFrom` 做格挡判定（mixin）。

### G. 命名刀/杂项 —— 难度 B（1 人日）
- 掉落事件 → mixin `EntityLivingBase.onDeath`/`dropFewItems`；`LoadEvent` → `MITEEvents`；`ConfigEntityListManager` → FML `Config`；`ChestGenHooks` → 删除或 mixin。

---

## 五、三个必须先做决策的技术点（真正的风险）

1. **OBJ 渲染管线**：平台没有 Forge 的模型加载器与物品渲染注册点。
   - 方案 A（推荐）：移植 `WavefrontObject` + 4 个 mixin 注入点，保留原模型资产与美术效果。
   - 方案 B：改用 `ModelBase` 立方体模型，改动美术、效果降级。
2. **伤害/战斗对接**：MITE 的 `Damage`/`EntityDamageResult`/`Attribute`/`reach`/攻速体系与 1.6.4 完全不同。
   - 组合技的"额外伤害"可以直接构造 `Damage` 打出；但**基础攻击力、耐久消耗、附魔收益、护甲穿透**必须按 MITE 的数值曲线重做一遍（类似我们给创生之剑设置 `getBaseDamageVsEntity` 的方式）。
   - 入口需要确认：`Item.hitEntity` 在 MITE 的攻击流程里是否被调用（需实测），否则用 mixin `EntityPlayer.attackTargetEntityWithCurrentItem`。
3. **右键蓄力/居合**：MITE 没有 `EnumAction`，只有 `EnumItemInUseAction{EAT,DRINK,BLOCK,BOW}`。
   - 可选：`onItemRightClick` 返回 true + `getMaxItemUseDuration` + `onUpdate` 自身计时 + `onPlayerStoppedUsing` 收招；或 mixin `ItemStack` 使用状态机。这是**交互核心**，必须先定架构，否则后面组合技要返工。

---

## 六、推荐分期路线

| 阶段 | 内容 | 预估 |
|---|---|---|
| P0 骨架 | mod 初始化、12 个物品注册、创造栏 tab、lang、基础属性与耐久、无 ore dict 的配方 | 1~2 天 |
| P1 战斗核心 | 组合技序列、攻击入口、追加伤害、音效、魂/等级 NBT、右键蓄力方案 | 3~4 天 |
| P2 渲染 | OBJ loader + 第一人称/掉落/GUI/背后挂刀 4 个 mixin | 3~4 天 |
| P3 特效实体 | EntityDrive / PhantomSword / Dummy / BladeStand + 渲染器 + 注册 | 2~3 天 |
| P4 能力/UI/命名刀 | 评级 HUD、JustGuard、按键、named 刀、宝箱/铁砧 | 2~3 天 |
| P5 打磨 | 数值平衡、EMI/WAILA 兼容、配置、多人同步 | 1~2 天 |
| **合计** | | **15~20 天** |

**MVP 切片（建议先做）**：P0 + P1 的"1 把无名刀 + 两段组合技 + 正确贴图/图标"，先验证战斗手感与伤害入口，再投入渲染与实体。

---

## 七、许可证

`resources/readme.txt`：利用条件为「自己責任の下に…好きにするべし。私は責任はとらぬ。」（自行负责、随意使用、作者不担责）；冲击波源码借自蛍光塗料氏的无铭剣，同样"自由使用"。→ 移植与再发布无许可障碍，建议在 `fml.mod.json` 的 authors 中同时标注 flammpfeil 与蛍光塗料。

---

## 八、参考证据

- 平台 API 清单：`javap` 于 `FishModLoader-v3.4.4.jar` 与 `1.6.4-MITE.jar-3.4.4.jar`（`Item`、`ItemSword`、`DamageSource`、`Damage`、`ItemRenderer`、`RenderItem`、`GuiIngame`、`KeyBinding`、`EntityRegisterEvent`、`EntityRendererRegistryEvent`、`PacketRegisterEvent`、`RecipeRegistryEvent`、`SharedMonsterAttributes`）。
- 移植先例：`MITE-1.6.4-R196/.minecraft/mods/TwilightForest-MITE-1.0.2.jar` 的 `twilightforest.client.mixins.json`（`RenderItemMixin`、`RenderPlayerMixin`、`ItemRendererMixin`、`GuiIngameMixin`、`MinecraftMixin`、`PlayerControllerMPMixin`）与 `mite-itf-reborn` 的 100+ mixin 列表。
- 源码行号锚点见第四节。


---

## 九、GeckoLib-MITE 作为渲染前置的评估（2026-12-12 追加）

**结论：可以作为"模型 + 动画"的底座，但它本身不是拔刀剑模型渲染器——item 渲染层与资产转换都得自己做。**

### 9.1 实测 jar 边界（`GeckoLib-MITE-1.0.0.jar`，2745 条目 / 2206 class）

- `software/bernie/geckolib3` 只有 131 个 class：
  - geo 解析：`Converter`/`RawGeoModel`/`RawGeometryTree`/`GeoBuilder`/`GeoModel`/`GeoBone`/`GeoCube`/`GeoQuad`
  - 动画：`AnimationController`/`AnimationProcessor`/keyframe/easing/Molang/`GeckoLibCache`
  - 渲染：`GeoEntityRenderer`（extends `RendererLivingEntity`）、`GeoReplacedEntityRenderer`（伪实体替换）、`GeoLayerRenderer`、`IGeoRenderer`（默认 Tessellator 绘制实现）
  - 兼容层：`net/geckominecraft/client/renderer/GlStateManager`、`LegacyV2Adapter`、`BlockPos`/`Vec3i`
- **没有**：任何 item 类、`GeoItemRenderer`、注册入口、资源加载器（`GeckoLibCache` 需使用方自行 `getGeoModels().put(...)`）。
- 上游 GeckoLib 1.12 分支其实有 `GeoItemRenderer`（约 90 行，基于 `TileEntityItemStackRenderer`），**本移植没有打包**——可以按 MIT 拷过来改造。
- 依赖 `fishmodloader>=3.4.2`、`rusted_iron_core>=1.5.5`（当前实例 3.4.4 / 1.6.1 均满足），MIT；自带 accessWidener。仓库 `docs/EXTRACTION.md` 自述"剩余工作：方法签名适配 + parser fixtures + client render smoke test"，即生产验证只有 YSM 一条线。

### 9.2 YSM 的接线范式（可直接抄）

- `CustomPlayerRenderer extends GeoReplacedEntityRenderer<CustomPlayerEntity>`：用一个不入世界的伪实体做 animatable，再由 mixin 顶替玩家渲染。
- `ClientModelManager.registerGeo()`：`Converter.fromJsonString(json)` → `RawGeometryTree.parseHierarchy` → `GeoBuilder.getGeoBuilder(domain).constructGeoModel(...)` → `GeckoLibCache.getGeoModels().put(id, model)`，约 40 行；模型来自自定义包（含解密），不走原版资源加载。
- `ysmu.mixins.json`：`mixins`=`[EntityPlayerMixin, ServerConfigurationManagerMixin]`，`client`=`[GuiIngameMixin, ImageBufferDownloadMixin, ItemRendererAccessor, TextureManagerAccessor, MixinItemRenderer, RenderPlayerMixin]`；`fml.mod.json` 里 `depends.geckolib_mite >= 1.0.0`。
- 即：**GeckoLib 负责解析/动画/骨骼变换/绘制，模组自己负责注册、资源、渲染入口。**

### 9.3 接到拔刀剑上的三块缺口

1. **item 渲染（1~2 天）**：MITE 没有 `TileEntityItemStackRenderer`，只能在 `ItemRenderer.renderItem` 做 mixin——javap 验证 `RenderPlayer.renderEquippedItems` 第 126 条指令正是调它，所以**第一人称与第三人称手持同一个注入点**；掉落物走 `RenderItem.doRenderItem`；背后挂刀走 `RenderPlayer.renderEquippedItems` HEAD；刀架有 `TileEntitySpecialRenderer` 可用。animatable 用 Item/ItemStack 包一层（参考上游 `GeoItemRenderer.render`）。
2. **模型资产（大头）**：GeckoLib 只吃 Bedrock `geo.json`，**不能读 .obj/.mqo**。原 mod 共 15 个网格：`blade.obj`（644 顶点/1005 面）、`agito`（1364/2057）、`muramasa`（1418/2215）、`sange`（196KB）、`yamato`、`yasha`、`stand`。全部要在 Blockbench 里方块化重做：默认刀 0.5~1 天/把，雕花名刀 1~1.5 天/把。写脚本把 OBJ 自动切成 cube 集合理论可行，但 `sange`/`muramasa` 这种细节会严重劣化，不建议。
3. **动画（0.5 天/套）**：原 mod 是代码驱动的三角函数摆动，不能迁移；GeckoLib 需要 Blockbench 关键帧 JSON。换来的是居合/收刀/待机等连贯动作。

### 9.4 与"OBJ 直渲"路线的对比（MVP = 1 把无名刀 + 组合技 + 手持渲染）

| 项 | 方案 B：OBJ 直渲 | 方案 A：GeckoLib + geo.json |
|---|---|---|
| 依赖 | 无 | `geckolib_mite` + `rusted_iron_core` |
| 模型 | 现成 15 个网格直接用 | 1 把刀重做 0.5~1d，其余 6~7 把各约 1d |
| 渲染接入 | 移植 `WavefrontObject` ~700 行 + mixin，2~3d | 移植 `GeoItemRenderer` + item mixin，1~2d |
| 动画 | 原代码摆动，0 | 关键帧 0.5d/套 + 状态机自写 |
| 实体特效 | 自写 Render，1~2d | 继承 `GeoEntityRenderer`，0.5d |
| MVP 合计 | 5~7d | 7~10d（模型是大头） |
| 长期 | 模型 100% 保真、无依赖 | 与 YSM 生态一致，骨骼/动画扩展容易 |

**推荐**：先跑通玩法选 B；要"能展示模型动画的拔刀剑"（居合、收刀、幻影剑连段）且接受重做模型选 A，并先做垂直切片（重做 `blade.geo.json` + 移植 GeoItemRenderer + ItemRenderer mixin + 1 个挥砍动画，2~3 天）再铺开。不要把同一把刀同时挂两套管线（GL 变换/贴图绑定会翻倍维护）。

### 9.5 风险

- GeckoLib-MITE 1.0.0 的 item 渲染路径无人验证过；cache 未填充时 `AnimatedGeoModel.getModel` 直接抛 `GeoModelException("Could not find model.")`，模型/动画的生命周期（资源重载、贴图注册）必须自己管。
- 它自带 accessWidener，与其它 mod 同时 widen 同一类时的合并行为需实测。
- `GeoModel` 是 cube-based，表达不了原刀身的非立方体雕刻——这是美术妥协，不是 bug。
