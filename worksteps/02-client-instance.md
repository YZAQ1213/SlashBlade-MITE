# S03–S04、S08 客户端实例核查

## S03 目录级体检

```bash
ls -la MITE/reference            # 18 个 txt 数据表
find .fml -maxdepth 3            # remappedJars 内 1 个 jar
ls -la logs                      # 只有 latest.log
ls -la versions/1.6.4-MITE/     # jar + json + natives-windows-x86_64
du -sh assets libraries          # assets 256M / libraries 47M
ls -la resourcepacks             # MITE Resource Pack 1.6.4.zip (6.2MB, 2026-10-15)
```

## S04 配置与版本清单

`config/fishmodloader.json` 关键项（已启用）：

| 项 | 值 | 含义 |
|---|---|---|
| `Fix.TNTFix` | true | 修复 TNT 刷物品 |
| `Server.allowClientMods` | true | 允许客户端 mod（如坐标器） |
| `Client.fpsLimit` | 120 | FPS 上限 |
| `Debug.dev_env` | true | 开发环境自动开 MITE DEV |
| `Debug.print_entity_damage_info` | true | 输出实体伤害信息 |
| `Debug.DumpClass.dumpClass` | false | 不导出 Mixin 处理后的类 |
| `Debug.DumpClass.dumpStages.MIXIN` | true | 仅 MIXIN 阶段 dump |

`versions/1.6.4-MITE/1.6.4-MITE.json`：

- `id = 1.6.4-MITE`，`mainClass = net.xiaoyu233.fml.relaunch.client.Main`
- `type = release`，`releaseTime = 2013-09-19T11-52-37-04:00`
- **没有 `javaVersion` 字段**（启动器需自行指定 Java 17，日志显示实际就是 17）
- 库清单含 jopt-simple 5.0.4、guava 32.1.2-jre、commons-lang3 3.14.0、commons-io 2.15.1、gson 2.11.0、fastutil 8.5.12 等

## S08 运行证据（logs/latest.log）

时间线（2026-12-12 11:56）：

```
[11:56:31] Mapped jar cache not found, remapping with TinyRemapper on FML version 3.4.4
[11:56:32] Minecraft jar has successfully remapped
[11:56:33] Loading 3 mods: fishmodloader 3.4.4 / java 17 / minecraft 1.6.4-mite
[11:56:33] SpongePowered MIXIN Subsystem Version=0.8.5 ... FishModLoader-v3.4.4.jar
[11:56:33] Compatibility level set to JAVA_17
[11:56:34] Starting minecraft client version 1.6.4-MITE (R196)
[11:56:34] Setting user: Jade_Q
[11:56:35] LWJGL Version: 2.9.4
[11:56:35] Writing reference files... [failed]
[11:56:38] Realms: Server not available!
[11:56:39] Stopping!
```

结论：

- 实例**确实能启动**（Mixin 96 个配置全部注册成功，AW 生效，资源包加载完成）。
- 只加载了 3 个"mod"，即加载器自身、Java、Minecraft，**没有任何第三方模组**。
- `Writing reference files... [failed]` 与 `MITE/reference/item_reach.txt` 为 0 字节对应（低危）。
- `Realms: Server not available!` 是 MITE 联网检查的正常噪声。
