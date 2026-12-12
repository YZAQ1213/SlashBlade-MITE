# 第三方 / 原版崩溃修补记录

## OhMyCommands-3.0.1.jar（直接改 jar）

问题：`moddedmite.ohmycommands.util.NameIDTranslator` 对物品/方块/附魔/药水的内部名硬切
`substring(5)` / `substring(7)` / `substring(12)`，遇到短名（实测 `mesh`，长度 4）抛
`StringIndexOutOfBoundsException`。这段代码在“按键 → 补全请求”的路径上（RustedIronCore 的
C2SRequestChatSuggestions），所以输入 /give 之类就会崩掉集成服务器。

修法：把该类的 substring 全换成 `safe(s, n)`（切不出来返回空串），其余逻辑不动。

- 补丁源码：`fixes/ohmycommands/NameIDTranslator.java`
- 原始 jar 备份：`backup/OhMyCommands-3.0.1.jar.orig`
- 重新打补丁（若 OhMyCommands 升级后要再来一遍）：
  1. 用 remapped jar 编译补丁源码到 `patchout`：
     `javac -proc:none -encoding UTF-8 -source 17 -target 17 -cp <MC>/.fml/remappedJars/1.6.4-MITE.jar-3.4.4.jar -d patchout fixes/ohmycommands/NameIDTranslator.java`
     （源码的包目录需为 `moddedmite/ohmycommands/util/`）
  2. `cd patchout && jar uf <MC>/mods/OhMyCommands-3.0.1.jar moddedmite`
  3. `javap -p -cp <jar> moddedmite.ohmycommands.util.NameIDTranslator | grep safe` 确认已替换

## mitefix-1.0.0.jar（独立修复 mod）

问题：MITE 1.6.4 的 `CommandHandler.executeCommand` 对 /xp、/day、/level 等 13 条指令直接
`Integer.valueOf(par2Str.substring(n))`，无 try/catch；参数里多一个词（如 `/xp 9999 ChuangSheng`）
就抛 NumberFormatException 打穿服务端线程。属于游戏本体，无法改 jar，因此单独出 mod。

- 源码：`fixmod-src/`（MiteFixMod + mixin/CommandHandlerMixin）
- 构建：`python build_fixmod.py` → `<MC>/mods/mitefix-1.0.0.jar`
