# SlashBlade-MITE 工作区备忘（给下一位接手的 agent / 自己）

## 这是什么
把 SlashBlade 1.7.10 移植到 MITE 1.6.4（FishModLoader 3.4.4）。工作区 `D:/MITEbuildmod`，
客户端实例 `MITE-1.6.4-R196/.minecraft`（HMCL 实例，已在用，不要动它内部 json）。

## 仓库与推送（重要）
- 远程：https://github.com/YZAQ1213/SlashBlade-MITE （分支 `main`）
- **`github.com:443` 在本机被网络阻断**（TCP 能连，TLS 握手被重置），`api.github.com` 正常。
  系统里注册表写着代理 127.0.0.1:7897 但默认没开。
- 所以推送走 `python push_github.py`：用 Git Data API（blobs → trees → commits → 更新 ref），
  保留提交原文与作者时间。它会读 `.github_token`（**已在 .gitignore，不入库**）或 `GITHUB_TOKEN`。
- 不要用 `git push`，会卡 20 秒后失败。
- **约定 1：每编译出一个版本就提交一次并推送**（用户 2026-12-13 要求）。已接进 `build_sbmod.py` 的 `publish()`：
  编译成功 → `git add -A` → 有改动才 commit（"构建版本 YYYY-MM-DD HH:MM"）→ 调 push_github.py。
- **约定 2：验证过能进游戏、功能正常的版本，冻结成独立分支 `stable-<版本号>`**（用户 2026-12-13 要求）。
  版本号写在仓库根 `VERSION`；构建时加 `--stable` 就会推完 main 之后顺手建/更新 `stable-<VERSION>` 分支：
  ```bash
  python build_sbmod.py --stable 0.2.0   # 也可以用 python push_github.py --stable 0.2.0 单独建分支
  ```
  `stable-*` 分支只增不改（force 更新同名分支除外），回退时 `git fetch` 后 checkout 对应分支即可。
- `.gitignore` 里 `*.png` 曾把模组全部贴图挡在库外，已加 `!sb-mod-src/src/main/resources/**/*.png` 等放行。

## 构建 / 运行
```bash
cd /d/MITEbuildmod && python build_sbmod.py > _b.log 2>&1   # 产物装到 mods/slashblade-0.1.0.jar
powershell -NoProfile -Command "Get-Process java | Stop-Process -Force"
python launch_bg.py                                          # 约 80 秒到主菜单
```
- javac 报错是 GBK：`python -c "d=open('_b.log','rb').read().decode('gbk','replace'); print(d)"`
- CP = .fml/remappedJars/1.6.4-MITE.jar-3.4.4.jar + mods/rustedironcore-1.6.1.jar + FishModLoader-v3.4.4.jar + guava + lwjgl
- 进世界：Singleplayer(1288,751) → 世界「新的世界」(1183,615) → Play Selected(1168,911)；窗口 origin 每次会变，先 `screen_view window:"Minecraft"` 读。
- **杀 java 进程不会存档**：要落盘必须走暂停菜单 → Save and Quit to Title，否则改动（含实体删除）丢失。

## 代码结构（sb-mod-src/src/main/java/com/slashblade/mite/）
- `SlashBladeRegistry`：33 把刀的属性表（名字/伤害/耐久/材质）+ 创造栏 tab
- `ItemBlade`：刀物品；触及 = 1.5 + 0.5×材质档（木3.0 … 艾德曼6.0）
- `BladeRecipes`：配方，斜向剑形统一为 `"  M"," M ","X  "`（右上材料/中间材料/左下刀）
- `BladeCombo` / `BladeSoul` / `BladeStyle` / `BladeAnim`：连击、耀魂、剑技、动作
- `block/BlockBladeStand` + `TileEntityBladeStand`：刀挂台方块（横置半格 / 竖置 1.5 格）
- `entity/EntityStuckBlade`：插地刀实体（右键拾取；客户端按 dataWatcher 判可交互，服务端才用 bladeStack）
- `client/RenderStuckBlade`、`BladeHandRenderer`、`BladeStandRenderer`：渲染（OBJ 模型在 assets/slashblade/model）
- 蓄力火花**不是粒子**：`BladeHandRenderer.drawTsubaSparks` 在刀镡（模型原点）处用 Tessellator 画加法混合星芒，
  跟着渲染矩阵走所以永远贴刀；坐标不用另算（世界粒子会被 EntityFX 的 +0.1 初速度和遮挡带偏/藏起来）
- mixin 7 个：CraftingManager / EntityPlayerAttack / GuiIngame / GuiRepair / ItemRenderer / ItemStackDamage / RenderPlayer (+EntityItem/RenderManager)

## 调试开关
`SB_JVMARG="-Dslashblade.debug.soul=1" python launch_bg.py` 之类；`stuck` / `cleanup` 两个脚手架已删除，需要时再临时加。

## 已知噪音（不是我们的 bug）
- EMI: `Error reading config ... Path.getParent() is null`；NER 的 EntityBat NPE
- MITE: `getExclusiveMaterial: no material defined for ...`（耀魂材料无材质）、`getTarget: unsure how to handle`
- Waila 给自定义实体画血量心（无开关）

## 踩过的坑（重要）
- **不要在游戏运行时重新构建/覆盖 mods 里的 jar**：类加载器会读到半截 zip，报 `ZipFile invalid LOC header` 然后崩游戏。先杀 java 再 build。
- **RIC 1.6.x 的跨维度事件不判空**（`AdvancementEvents.onPlayerCrossDimension` 直接 `from().id()/to().id()`），
  暮色这类自注册维度的模组一跨就 NPE。已由 `compat/RicDimensions` + `mixin/ServerPlayerTravelMixin` 兜住
  （travelToDimension HEAD 注册目标维度、onUpdateEntity HEAD 注册当前维度，全反射、无硬依赖）。

## 待办
- 刀挂台配方游戏内验证（横置 "FFF"、竖置 "F","S"）
- 耀魂右击交互、连击体系待用户手测