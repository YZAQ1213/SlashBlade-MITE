# worksteps — MITE 工作区核查工作步骤

本文件夹记录 `D:\MITEbuildmod` 工作区首轮核查的**完整工作步骤**：每一步的目的、实际执行的命令、得到的证据、以及结论。目的是让任何人都能按文件复现这次核查，或在下一轮工作中直接引用结论。

## 目录结构

| 文件 | 内容 |
|---|---|
| `README.md` | 本文件：环境快照、步骤总览、结论摘要 |
| `01-workspace-scan.md` | 步骤 S01–S02：工作目录与实例目录树扫描 |
| `02-client-instance.md` | 步骤 S03–S04、S08：客户端实例（版本、加载器、日志、参考数据） |
| `03-archives.md` | 步骤 S05–S07、S10：三个压缩包的结构与关键文件精读 |
| `04-toolchain-network.md` | 步骤 S09：JDK / Gradle / 依赖缓存 / 网络可达性 |
| `05-cleanup-conclusion.md` | 步骤 S11–S12：数据核验、清理、总体结论与下一步 |
| `inventory.md` | 本次核查得到的文件清单与数据表（可直接查阅） |
| `steps.json` | 机器可读的步骤索引 |
| `scripts/inspect_zip.py` | 复现用：列出 zip 条目 / 读取指定成员 |
| `scripts/inventory.py` | 复现用：重新生成 inventory 的原始数据 |
| `06-mod-chuangsheng.md` | 第二轮：创生之剑 mod 的实现、构建、安装、三个问题的根因与修复 |
| `07-slashblade-portability.md` | 第三轮：SlashBlade 1.6.2 移植到 MITE 的可行性评估（规模、API 映射、难度分级、路线） |
| `08-slashblade-mite-items.md` | 第四轮：拔刀剑物品注册（18 刀 + 5 材料、16×16 贴图、面板/耐久数值、构建与游戏内验证） |
| `09-slashblade-balance.md` | 第五轮：攻击力=1 的根因修复、T1–T4 分级与耐久重做、1.7.10 数值与掉落对照 |
| `10-slashblade-ui-catalog.md` | 第六轮：UI 贴图换成 `SlashBlade_ui/`（32×32 共 39 张）、名称对齐 1.7.10、目录补全到 32 刀 + 7 材料、创造栏图标改大太刀 |
| `assets/` | 06 文档引用的截图（创造栏 tab、贴图朝向对比） |

## 环境快照

- 会话工作目录：`D:\MITEbuildmod`
- 文件沙箱：danger-full-access（未受限制）
- 审批策略：本会话不弹审批（需要审批的动作会被自动拒绝）
- 运行时长/时间：2026-12-12 11:58 – 12:00（Asia/Shanghai）
- 临时 Python：`C:\Users\YZAQ\.dsh\dsh-runtimes\dsh-primary-runtime\dependencies\python\python.exe`（3.12.14）
- 系统 `python`（PATH）：可用
- JDK：`C:\Program Files\Java\jdk-17`、`jdk-21`、`jdk1.8.0_202`（PATH 中的 `java` 是 **Java 8**）
- Gradle：`E:\gradle\gradle-9.4.1\bin\gradle.bat`；Gradle 用户目录 `~/.gradle`
- 无 `unzip` 命令，zip 一律用 Python `zipfile` 读取

## 步骤总览

| 步骤 | 目的 | 主要命令/手段 | 关键结论 |
|---|---|---|---|
| S01 | 确认工作目录与根目录内容 | `working_directory`、`ls -la` | 根目录 4 项：3 个 zip + 1 个实例 |
| S02 | 扫描实例目录树 | `find MITE-1.6.4-R196 -maxdepth 2` | `.minecraft` 下 12 个标准子目录 |
| S03 | 查看 mods / MITE / versions / config | `ls`、`find` | `mods` 为空；`MITE/reference` 18 个 txt；实例含 jar+json+natives |
| S04 | 读加载器配置与版本清单 | `cat`、json 解析 | FML 配置项、mainClass、无 javaVersion 字段 |
| S05 | 探测本机工具链 | `which java/gradle`、`java -version` | java=8，gradle=9.4.1，`~/.gradle` 存在 |
| S06 | 列出三个 zip 的顶层结构 | `zipfile` | 1135 / 41 / 150 项 |
| S07 | 精读三个工程的构建配置 | `zipfile.read` | 版本号不一致、缺 `libs/`、SlashBlade 是 Forge 1.6.2 |
| S08 | 验证实例可运行证据 | `logs/latest.log`、目录体积 | FML 3.4.4 + Java 17 启动成功 |
| S09 | 依赖缓存与网络可达性 | `curl -w '%{http_code}'`、`ls ~/.gradle` | Maven 上只有 3.4.2/3.4.3；Gradle 只缓存 8.5 |
| S10 | jar 内容探针 | `zipfile` 成员检查 | 客户端 jar 混淆；`.fml/remappedJars` 可直接编译 |
| S11 | MITE 参考数据核验 | `wc -l` | 5303 行；`item_reach.txt` 为 0 字节 |
| S12 | 清理临时脚本 | `rm -f`、`ls` | 根目录恢复原状 |

## 结论摘要（一句话版）

工作区已具备**「客户端可运行 + 参考数据齐全 + 模组模板与加载器源码齐备」**的基础，但**没有解压任何工程、没有编译产物**；三个 zip 中只有 `fish-example-mod-main` 能直接按现状构建（loader 3.4.3，与运行时的 3.4.4 兼容），`FishModLoader-master`（4.0.0）缺 `libs/1.6.4-MITE.jar` 且需 Gradle 9.5.1，`SlashBlade` 是 Forge 1.6.2 工程、属于移植而非编译。

## 未完成 / 待确认项

1. 三个 zip 均未解压，还没有可执行 `gradlew` 的工程目录。
2. `FishModLoader-master` 若要构建，需把 `.fml/remappedJars/1.6.4-MITE.jar-3.4.4.jar` 复制为 `libs/1.6.4-MITE.jar`。
3. 加载器版本存在三套数字（运行时 3.4.4 / Maven 最新 3.4.3 / master 源码 4.0.0），需确认以哪套为准。
4. `MITE/reference/item_reach.txt` 为空（日志中 `Writing reference files... [failed]`）。
5. SlashBlade 移植工作量尚未评估。

---

## 第二轮：创生之剑 mod（详见 `06-mod-chuangsheng.md`）

首轮核查之后，按 `fish-example-mod-main` 的思路实现了一个完整可用的 mod，并经过两轮问题修复后游戏内验证通过。

| 步骤 | 目的 | 主要手段 | 关键结论 |
|---|---|---|---|
| S13 | 搭出 mod 骨架并编译 | 手写 `fml.mod.json` + javac 直编（不走 Gradle） | 反混淆 jar + FishModLoader jar 可直接作 classpath，`-proc:none` 必需 |
| S14 | 物品/配方注册 + 图标 | `ItemRegistryEvent` / `RecipeRegistryEvent` | 图标名必须带命名空间，否则去 minecraft 域找而报 Missing resource |
| S15 | 启动验证（含世界内截图） | `launch_bg.py` 复现 HMCL 启动命令 | 需解压 natives；日志 `itemID=26256`，创造栏 Combat 可见 |
| S16 | 排查"无独立分类 + 分页错位" | CFR 反编译 RustedIronCore / 原版 GUI | 实例用 RustedIronCore 的 `GlacierCreativeTabs` 分页机制，必须走它的 API |
| S17 | 改用 GlacierCreativeTabs 并重构建 | 4 个 java 文件、删掉 Unsafe/mixin 方案 | 自动分配 tab=19，位于第 2 页，分页排列正常 |
| S18 | 贴图水平镜像 + 逐图核对 | Pillow `FLIP_LEFT_RIGHT`，与原版剑对比 | 游戏内朝右上，与原版剑一致 |
| S19 | 触及距离改为 5 | 覆盖两个 getReachBonus + mixin 拦截 final 的方块版 | 三种触及距离均为 5.00，日志验证 |

---

## 第三轮：SlashBlade 移植评估（详见 `07-slashblade-portability.md`）

用户要求评估把 `SlashBlade-1.6.2.zip`（Forge 1.6.2 的拔刀剑 mod）移植到 MITE 1.6.4 / FishModLoader 的可行性。本轮只做评估，没有改动 mod 代码。

| 步骤 | 目的 | 主要手段 | 关键结论 |
|---|---|---|---|
| S20 | 解压并清点源码 | Python zipfile 解压到 `sb-src/`，统计行数/体积 | 50 文件 10104 行，资源 5.05MB（OBJ/MQO） |
| S21 | 清点 Forge API 依赖 | 正则统计 + import 归类 | 400 处命中；入口/配置最集中，渲染与注册点缺口最大 |
| S22 | 比对 MITE/FML 真实 API | `javap` 反编译 jar + FML 事件类 | 无物品渲染注册点/无 tick/无按键事件，但有实体注册、实体渲染、数据包、配置、mixin |
| S23 | 查移植先例并产出结论 | 解析 TwilightForest / ITF 的 mixins.json | 同类需求已有 mixin 先例 → **可行但属重写级移植，约 15~20 人日，MVP 5~7 人日** |
| S24 | 评估 GeckoLib-MITE 能否作渲染前置 | 解包 jar + `javap` 渲染类 + 读 GeckoLib-MITE / YSM 源码 | 可用作模型/动画底座，但无 item 渲染器、不读 OBJ；使用方需自填 `GeckoLibCache` 并为 `ItemRenderer` 写 mixin |

---

## 第四轮：拔刀剑物品注册（详见 `08-slashblade-mite-items.md`）

用户决定先抛开 GeckoLib，优先把拔刀剑物品注册进游戏，贴图与数值先做，居合/技能/耀魂体系暂缓。

| 步骤 | 目的 | 主要手段 | 关键结论 |
|---|---|---|---|
| S25 | 搭工程与物品类 | `ItemBlade` / `ItemBladeMaterial` / `CreativeTabSlashBlade` + javac 直编 | Item、ItemSword 构造为 protected 必须写子类；耐久自存 |
| S26 | 注册 18 刀 + 5 材料 | `ItemRegistryEvent` + GlacierCreativeTabs | itemID 26266–26283，tab=25（第 3 页） |
| S27 | 生成 23 张 16×16 图标 | Pillow 模板重着色 + 断刀变体 | 23 张贴图全部命中，无 Missing resource |
| S28 | 构建安装 | `build_sbmod.py` | jar 18024 B / 5 class，装入 mods/ |
| S29 | 游戏内验证 | 启动 + 创造栏截图 + 日志 | “拔刀剑”tab 可见，23 格图标与中文名正常 |
| S30 | 记录告警与延后项 | 日志筛查 | 3 类非致命告警；配方/刀铭/断裂/居合/耀魂/3D 延后 |

---

## 第五轮：拔刀剑数值修复与重做（详见 `09-slashblade-balance.md`）

用户反馈拔刀剑只造成空手 1 点伤害、分级与耐久偏弱，要求按 1.7.10 设定重做并高于 ITE 振金武器。

| 步骤 | 目的 | 主要手段 | 关键结论 |
|---|---|---|---|
| S31 | 定位攻击力=1 | `javap` EntityPlayer / ItemTool | `ItemTool` 构造器在子类字段赋值前读 `getCombinedDamageVsEntity()` → 属性加成 0 |
| S32 | 修复赋值 | 构造器末尾补 `this.damageVsEntity = baseDamage` | 创生之剑同样中招，一并修复；日志改打印 attribute modifier |
| S33 | 重做分级与耐久 | T1 竹木 / T2 铁器 / T3 古代金属 / T4 终盘 | 面板 5.0~16.0，耐久 600~512000，阎魔刀为天花板（超振金 13/409600） |
| S34 | 构建安装并验证 | `build_sbmod.py` + 启动读日志 | 18 条 AttributeModifier 全为设定值（修复前均为 0） |
| S35 | 清点 1.7.10 | 读 `_sb17` 的 ItemSlashBlade / named/* / DropEventHandler | 面板=4+ToolMaterial 伤害；掉落表与发光刀架机制已提取 |

---

## 第六轮：UI 贴图替换与 1.7.10 目录补全（详见 `10-slashblade-ui-catalog.md`）

用户要求贴图改用工作区 `SlashBlade_ui/`、名称对齐 1.7.10、创造栏图标用大太刀，并用 1.7.10 源码与模组本体补全物品目录（配方/技能暂缓）。

| 步骤 | 目的 | 主要手段 | 关键结论 |
|---|---|---|---|
| S36 | 勘察 UI 素材 | 读 `SlashBlade_ui/` 36 个文件 | 35 PNG + 1 GIF，全部 128×128；徽章式构图，16×16 会糊，定 32×32 |
| S37 | 抽 1.7.10 名称 | `SlashBlade-mc1.7.10-r88.jar` 内 `zh_CN.lang` | 208 行键值，含 `§1鄂门§f`、`§c大蛇鄂门§f` 等颜色码，导出为 `_zh1710.lang` |
| S38 | 生成 39 张图标 | `tools/gen_icons_v2.py`（裁边→正方形→LANCZOS 32×32）+ 3 张染色派生 | 图集按 PNG 实际宽高建精灵，32×32 正常加载，无 Missing resource |
| S39 | 补全目录 | 重写 `SlashBladeRegistry`（BLADES 数组 32 刀 + 7 材料） | itemID 26266–26304，T1–T4 与露台系齐全 |
| S40 | 名称与 tab 图标 | 重写 zh_CN/en_US 各 40 条；`BLADES[0]` 改为大太刀 | 中文名与 1.7.10 一致；tab 图标自动变大太刀 |
| S41 | 构建与验证 | `build_sbmod.py`（修 GBK 解码 bug）+ 启动读日志 + 游戏内截图 | jar 114519 B；32 条 AttributeModifier 全对；创造栏第 3 页「拔刀剑」面板 39 格正常 |

| 11 | [11-slashblade-recipes.md](11-slashblade-recipes.md) | 拔刀剑 33 条配方、五档工作台门槛、耀魂材料与振金联动刀 |

---

## 第七轮：配方设计（详见 `11-slashblade-recipes.md`）

按 m02386 把 33 把刀做成 燧石→铁→远古金属→秘银→艾德曼 五档配方树，并追加振金联动刀。

| 步骤 | 目的 | 主要手段 | 关键结论 |
|---|---|---|---|
| S42 | 拆解门槛与时长模型 | `javap` ShapedRecipes / Material / Item | 门槛只由输出物材质推导；时长=各材料难度之和 |
| S43 | 设计五档配方树 | 1.7.10 原式 + 耀魂材料重组 | 33 条刀配方，时长 185 → 259160 |
| S44 | 耀魂材料与熔炼 | 4 条材料配方 + `FurnaceRecipes` | 碎片→铁锭→宝珠→结晶→偏八面体 |
| S45 | 修材料难度告警 | `applyComponentDifficulties()` | 25 条告警清零 |
| S46 | 修工作台门槛 | `CraftingManagerMixin` + `benchOverride` | 木石系补燧石；山吹→铁、金刚→远古金属、折断阎魔刀→艾德曼 |
| S47 | 振金联动刀 | 木偶 UI 重着色 + 振金锭配方 | 13.0 / 409600 / adamantium |
| S48 | 构建与游戏内验证 | 启动自检日志 + EMI 截图 | 33 条门槛/时长全对，jar 124486 B |
