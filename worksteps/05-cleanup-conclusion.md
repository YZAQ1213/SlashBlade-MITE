# S11–S12 数据核验、清理与总体结论

## S11 MITE 参考数据核验

```bash
cd MITE-1.6.4-R196/.minecraft/MITE/reference && wc -l *.txt
```

| 文件 | 行数 | 文件 | 行数 |
|---|---|---|---|
| block_constants.txt | 223 | item_burn_time.txt | 231 |
| block_dissolve_time.txt | 382 | item_composting.txt | 74 |
| block_hardness.txt | 380 | item_durability.txt | 216 |
| block_material.txt | 380 | item_material.txt | 957 |
| block_metadata.txt | 223 | **item_reach.txt** | **0** |
| food_value.txt | 76 | item_recipes.txt | 985 |
| furnace_recipes.txt | 31 | item_subtypes.txt | 43 |
| harvest_level.txt | 288 | item_xp_reqs.txt | 167 |
| recipe_components.txt | 267 | silk_harvest.txt | 380 |

合计 5303 行。`block_hardness.txt` 示例：`Block[1] 石头: 240`、`Block[2] 草方块: 50`。
`item_reach.txt` 为空，与日志 `Writing reference files... [failed]` 一致，属加载器侧 dump 失败，可用其余数据继续工作。

## S12 清理

核查过程中在根目录写了 9 个一次性脚本（`_inspect_zips.py` 等），已全部删除：

```bash
rm -f _inspect_zips.py _read_zip_files.py _read_sb.py _read_gradle.py _read_ex.py \
      _read_pk.py _chk_jar.py _chk_api.py _chk_sb2.py
```

清理后根目录恢复为 4 项。需要复现时用 `scripts/` 里的正式脚本，不要再用一次性文件。

## 总体结论

1. **实例可用**：FML 3.4.4 + Java 17，R196，能启动到主菜单，资源包齐全；`mods/` 为空。
2. **开发素材齐备**：模板、加载器源码、参考数据、三个候选 mod 工程都在。
3. **唯一能"开箱即构"的是示例模板**（Gradle 8.5 已缓存、loader 3.4.3 可下载、JDK 17 已装）。
4. **FML master 不能直接构**：缺 `libs/1.6.4-MITE.jar`（可用 `.fml/remappedJars/1.6.4-MITE.jar-3.4.4.jar` 顶替）、需 Gradle 9.5.1、且 4.0.0 与运行时 3.4.4 存在 API 差异风险。
5. **SlashBlade 是移植项目**（Forge 1.6.2 → FishModLoader），需要先做包名/事件/入口/ASM 四类改造评估。

## 下一步（待用户决定）

- **A**：解压示例模板 → 改造成本人模组工程 → 跑一次 `gradlew build` 验证工具链。
- **B**：只解压归档三个包，整理目录。
- **C**：评估 / 推进 SlashBlade 到 MITE 的移植。
