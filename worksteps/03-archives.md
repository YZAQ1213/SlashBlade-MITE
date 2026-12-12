# S05–S07、S10 压缩包核查

## S05 工具链前置

没有 `unzip`，因此所有 zip 操作用 Python `zipfile`（见 `scripts/`）。

## S06 三个 zip 的结构

| zip | 条目数 | 结构 |
|---|---|---|
| `FishModLoader-master.zip` | 1135 | `src/`(1118) + `gradle/` + 4 个 gradle 文件 + README/ChangeLogCN/VERSION |
| `fish-example-mod-main.zip` | 41 | `src/`(19) + `run/`(3) + `gradle/` + `.github/` |
| `SlashBlade-1.6.2.zip` | 150 | `common/`(73) + `resources/`(73) + build.xml + README |

## S07 关键文件精读

### FishModLoader-master

- `README.md`：Mixin 驱动的 MITE 1.6.4 R196 加载器；v1→v2 迁移工具 `net.xiaoyu233.fml.util.ModRemapper`。
- `VERSION.txt` = `B0.1.3`
- `gradle.properties`：`version=4.0.0`、`group=net.xiaoyu233`、`org.gradle.jvmargs=-Xmx2G`
- `build.gradle` 依赖：`implementation files('libs/1.6.4-MITE.jar')` ← **zip 内无 libs/**
  以及，shaded：gson 2.11.0、guava 33.4.8-jre、access-widener 2.1.0、tiny-remapper 0.9.0、mapping-io 0.7.1、log4j 2.25.1、lwjgl 2.9.0、asm 9.9.1、sat4j 2.3.6；launchLibs：jopt-simple、jinput 2.0.9 等。
- wrapper：`gradle-9.5.1-bin.zip`（官方源）
- `tasks.gradle`：`localJar: file("libs/1.6.4-MITE.jar")`、`-Dminecraft.client.jar=libs/1.6.4-MITE.jar`
- 源码包分布（`net/xiaoyu233/fml/` 下）：`api`(23)、`asm`(3)、`classloading`(15)、`config`(12)、`mapping`(4)、`mixin`(7)、`modfixer`(6)、`network`(2)、`relaunch`(10)、`reload`(149)、`util`(20)；资源含 `mappings.tiny`、`migrate.tiny`、`fishmodloader.accesswidener`、`fishmodloader.mixin.json`。

### fish-example-mod-main（官方模板）

- `build.gradle`：`id 'fml-loom' version '0.1'`；`minecraft com.mojang:minecraft:${minecraft_version}`；`fml com.github.MinecraftIsTooEasy:FishModLoader:${loader_version}`；`implementation ... RustedIronCore:1.5.5`；`loom { accessWidenerPath ...; mergedMinecraftJar(); setFML(fmlResolvedFile); dependencies.add("mappings", fmlMCPMappings()) }`；`options.release = 17`；`source/targetCompatibility = VERSION_17`。
- `gradle.properties`：`minecraft_version=1.6.4-MITE`、`yarn_mappings=1.6.4`、**`loader_version=3.4.3`**、`mod_version=1.0.0`、`mod_id=modid`、`archives_base_name=modid`、`maven_group=org.moddedmite`、`username=Dev`。
- wrapper：`gradle-8.5-bin.zip`（**腾讯云镜像** `mirrors.cloud.tencent.com`）。
- 入口点（`fml.mod.json`）：`main: com.example.ExampleMod`、`registry: com.example.register.ExampleRegistryInit`；`depends: fishmodloader>=3.4.0, minecraft=1.6.4-mite, java>=17, rusted_iron_core>=1.3.5`。
- 示例代码用 `net.xiaoyu233.fml.ModResourceManager`、`net.xiaoyu233.fml.reload.event.MITEEvents`，Mixin 目标 `net.minecraft.server.MinecraftServer#loadAllWorlds`。
- `run/resourcepacks/` 自带 MITE 资源包，可直接调试客户端。

### SlashBlade-1.6.2

- `build.xml`：`mc.version=1.6.2`、`forge.version=9.10.1.871`、`ccobf.version=1.0.0.15`，modid `slashblade`，包 `flammpfeil.slashblade`。
- 源码使用 `cpw.mods.fml.*`（Forge）与 `net.minecraft.block.Block`（Forge/MCP 名），**不是 MITE 的 `net.minecraft.Block`**。
- 结构：`common/mods/flammpfeil/slashblade/**`（含 `asm/Transformer.java` 及 `.bak/.backup`）、`resources/assets/flammpfeil.slashblade/`（obj/mqo/xcf/png、三语 lang）。
- 结论：这是 **Forge 1.6.2 模组源码**，用于 MITE 必须移植（包名映射、事件系统、@Mod 入口、ASM Transformer 全部要改写）。

## S10 jar 内容探针

| jar | 条目 | 关键判断 |
|---|---|---|
| `versions/1.6.4-MITE/1.6.4-MITE.jar` (6.2MB) | 2757 | 混淆（`atp.class`、`atr.class`；**无** `net/minecraft/Block.class`） |
| `.fml/remappedJars/1.6.4-MITE.jar-3.4.4.jar` (7.0MB) | 2801 | **反混淆可编译**：有 `net/minecraft/Block.class`，不含 `net/xiaoyu233` |
| `libraries/.../v3.4.4/FishModLoader-v3.4.4.jar` (10.7MB) | 7194 | 含 `fml/api/*`、`MITEEvents.class`、`ModResourceManager.class` |

用途：`.fml/remappedJars` 那份即"开发用 MITE 包"，可直接补作 FML 源码的 `libs/1.6.4-MITE.jar`。
