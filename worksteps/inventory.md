# 文件清单（核查结果）

## 根目录 `D:\MITEbuildmod`

| 名称 | 类型 | 大小 | 备注 |
|---|---|---|---|
| FishModLoader-master.zip | zip | 14,443,507 B | 加载器源码，1135 条目，version=4.0.0 |
| fish-example-mod-main.zip | zip | 5,970,782 B | 官方模组模板，41 条目 |
| SlashBlade-1.6.2.zip | zip | 1,763,499 B | Forge 1.6.2 模组源码，150 条目 |
| MITE-1.6.4-R196/ | 目录 | — | HMCL 客户端实例 |
| worksteps/ | 目录 | — | 本工作步骤归档 |

## 实例 `MITE-1.6.4-R196/.minecraft`

| 路径 | 体积/内容 |
|---|---|
| assets/ | 256 MB |
| libraries/ | 47 MB（含 FishModLoader-v3.4.4.jar 10.7MB） |
| versions/1.6.4-MITE/ | 1.6.4-MITE.jar 6.2MB（混淆）+ json + natives |
| .fml/remappedJars/ | 1.6.4-MITE.jar-3.4.4.jar 7.0MB（反混淆） |
| MITE/reference/ | 18 个 txt，5303 行 |
| resourcepacks/ | MITE Resource Pack 1.6.4.zip 6.2MB |
| mods/ | **空** |
| saves/ | **空** |
| logs/ | latest.log（2026-12-12 11:56 启动记录） |

## 压缩包内工程配置摘要

| 项目 | Gradle | Java | 加载器版本 | 其他关键依赖 |
|---|---|---|---|---|
| FishModLoader-master | 9.5.1（官方源） | — | 自身 4.0.0 | files('libs/1.6.4-MITE.jar') |
| fish-example-mod-main | 8.5（腾讯镜像） | release 17 | 3.4.3 | RustedIronCore 1.5.5、fml-loom 0.1 |
| SlashBlade-1.6.2 | Ant（build.xml） | — | Forge 9.10.1.871 / MC 1.6.2 | ccobf 1.0.0.15 |
