# S09 工具链 / 缓存 / 网络

## 本机 JDK 与 Gradle

```
which java   -> C:/Program Files (x86)/Common Files/Oracle/Java/java8path/java.exe   # Java 8 !
which gradle -> E:/gradle/gradle-9.4.1/bin/gradle.bat
ls "/c/Program Files/Java" -> jdk-17, jdk-21, jdk1.8.0_202, jre1.8.0_513, latest
```

因此编译任何 `options.release = 17` 的工程前必须：

```bash
export JAVA_HOME="C:/Program Files/Java/jdk-17"
```

## Gradle 缓存现状（`~/.gradle`）

- `caches/modules-2/files-2.1/` 已含：`com.github.MinecraftIsTooEasy/fml-loom/0.1`、`net.fabricmc/*`（access-widener、tiny-remapper、mapping-io、stitch、mercury、lorenz-tiny）、`com.paulscode`、`org.lwjgl.lwjgl`、`org.ow2.asm`、`it.unimi.dsi`、`org.apache.*` 等。
- **未缓存**：`com.github.MinecraftIsTooEasy:FishModLoader` 本体、`RustedIronCore`、`com.mojang:minecraft`。
- `wrapper/dists/` 只有 `gradle-8.5-bin`（对应示例模板）；FML master 要的 9.5.1 未缓存。
- `jdks/` 为空。

## 网络探测（2026-12-12 12:00）

| 目标 | HTTP |
|---|---|
| `https://maven.limingzxc.top/repository/maven-public/` | 200 |
| `https://mirrors.cloud.tencent.com/gradle/` | 200 |
| `.../com/github/MinecraftIsTooEasy/FishModLoader/3.4.3/FishModLoader-3.4.3.jar` | **200** |
| 同上 `3.4.4` | **404** |
| 同上 `4.0.0` | **404** |
| `.../RustedIronCore/1.5.5/RustedIronCore-1.5.5.jar` | **200** |

`maven-metadata.xml`（FishModLoader）：`latest/release = 3.4.3`，可选版本 **3.4.2 / 3.4.3**。

## 由此确定的三套版本号

| 来源 | 版本 |
|---|---|
| 实例运行时（libraries 内 jar + 日志） | **3.4.4** |
| 公共 Maven（mod 构建实际可解析） | **3.4.3**（最新） |
| `FishModLoader-master` 源码 `gradle.properties` | **4.0.0**（未发布） |

开发 mod 时以 3.4.3 为编译目标最稳（示例模板也是 3.4.3，运行时 3.4.4 满足 `>=3.4.0`）。
