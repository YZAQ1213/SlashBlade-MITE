# S01–S02 工作目录与实例目录树

## S01 确认工作目录与根目录内容

目的：确认当前会话实际工作目录，以及用户"已经准备的文件"边界。

执行：

```ts
const cwd = await tools.working_directory({});   // D:\MITEbuildmod
await tools.ops_bash({ command: "ls -la", workdir: cwd.cwd });
```

结果（根目录仅 4 项）：

```
FishModLoader-master.zip          14,443,507 B
MITE-1.6.4-R196/                  (目录)
SlashBlade-1.6.2.zip               1,763,499 B
fish-example-mod-main.zip          5,970,782 B
```

结论：没有隐藏的 `build/`、`libs/`、`.git/` 或已解压工程，准备工作就是这 4 项。

## S02 扫描实例目录树

目的：摸清 `MITE-1.6.4-R196` 内部结构。

执行：

```bash
cd MITE-1.6.4-R196/.minecraft && ls -la mods
find MITE -maxdepth 2 | head -30
find versions -maxdepth 3 | head -40
find config -maxdepth 2 | head -40
```

观察到的子项：`.fml`、`.hmcl`、`assets`、`client.properties`、`config`、`libraries`、`logs`、`MITE`、`mods`、`options.txt`、`output-client-MITE.log`、`output-client.log`、`resourcepacks`、`saves`、`stats`、`versions`。

关键点：

- `mods/` **是空目录**（没有任何已安装或已产出的模组）。
- `saves/` 为空，说明客户端只是启动过、没进世界。
- `.fml/remappedJars/` 已生成 `1.6.4-MITE.jar-3.4.4.jar`（见 S10）。
