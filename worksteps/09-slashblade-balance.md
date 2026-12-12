# 09 · 拔刀剑：攻击力修复与分级/耐久重做

日期：2026-12-12
轮次：第五轮（用户需求 m01768）

## 一、问题

1. 拔刀剑面板显示正常，但实战只造成 **空手 1 点伤害**。
2. 分级与数值过弱：T1~T4 全部沿用原版 MITE 曲线（铁剑 8/6400、秘银 9/51200、艾德曼 10/204800），而实例里还有 ITE/ITF 的振金武器（振金剑 13 / 409600），拔刀剑没有任何存在意义。
3. 1.6.2 源码缺少 1.7.10 才有的联动掉落（末影龙、九头蛇、娜迦、米诺陶/米诺菇、凋灵）。

## 二、攻击力=1 的根因

MITE 的近战伤害只走属性：

```
EntityPlayer.calcRawMeleeDamageVs(target)
  → SharedMonsterAttributes.attackDamage 的数值（Tool modifier）
```

`ItemTool` 构造器里有这一行：

```java
this.damageVsEntity = this.getCombinedDamageVsEntity();
```

它在 `super(...)` 之后、**子类字段赋值之前**执行。`ItemBlade` 覆写了 `getBaseDamageVsEntity()` 返回字段 `baseDamage`，此时该字段还是 0，于是 `damageVsEntity = 0`，属性加成 0，只剩空手 1。

修复（两处）：

```java
// sb-mod-src/.../ItemBlade.java
this.setMaxDamage(maxDurability);
this.damageVsEntity = baseDamage;   // ← 新增，字段在 ItemTool 中是 protected float

// mod-src/.../ItemChuangShengSword.java（创生之剑同样中招）
this.damageVsEntity = ATTACK_DAMAGE;
```

并把注册日志改成直接打印 attribute modifier，便于以后自检：

```java
item.getItemAttributeModifiers()
    .get(SharedMonsterAttributes.attackDamage.getAttributeUnlocalizedName())
```

## 三、新分级与数值

面板 = attackDamage 加成（MITE 铁剑 8 为基准），耐久 = average 品质基础值，实际耐久还要乘品质倍率（wretched 0.5 / poor 0.75 / average 1.0 / fine 1.5 / excellent 2.0 / superb 2.5 / masterwork 3.0 / legendary 3.5）。

| 阶 | 刀 | 面板 | 耐久 | 材质 |
|---|---|---|---|---|
| T1 | 无名刀「木偶」 | 5.0 | 600 | wood |
| T1 | 无名刀「竹光」 | 6.0 | 1 200 | wood |
| T1 | 名刀「银纸竹光」 | 7.0 | 2 400 | iron |
| T2 | 无铭「无名」 | 8.5 | 8 000 | iron |
| T2 | 利刀「白鞘」 | 9.0 | 12 000 | iron |
| T2 | 木刀「铁刀木」 | 9.5 | 16 000 | iron |
| T2 | 鄂门（锈） | 7.0 | 4 000 | iron |
| T3 | 鄂门 | 10.5 | 32 000 | ancient_metal |
| T3 | 鄂门（封印） | 11.0 | 51 200 | ancient_metal |
| T3 | 结月刀「付丧」 | 11.5 | 51 200 | ancient_metal |
| T3 | 「千鹤」村正 | 12.0 | 76 800 | ancient_metal |
| T3 | 散华 | 12.5 | 76 800 | mithril |
| T3 | 狐月刀「白狐」 | 12.5 | 102 400 | mithril |
| T3 | 狐月刀「黑狐」 | 12.5 | 102 400 | mithril |
| T3 | 夜叉 | 13.0 | 102 400 | mithril |
| T4 | 大蛇鄂门 | 14.0 | 204 800 | mithril |
| T4 | 阎魔刀 | 16.0 | 512 000 | adamantium |
| T4 | 折断的阎魔刀 | 7.0 | 100 | iron |

对照：原版铁剑 8/6 400、秘银 9/51 200、艾德曼 10/204 800、ITE 振金剑 13/409 600。阎魔刀在面板与耐久上都是天花板，符合"末影龙掉落的断刃 → 觉醒后最强"的设定。

## 四、构建与验证

```
python build_sbmod.py   # javac rc=0，slashblade-0.1.0.jar 18 292 B → mods/
python build_mod.py     # chuangsheng-1.0.0.jar 8 198 B → mods/
```

启动（39 mods）后日志逐条给出属性，全部非 0：

```
itemID=26266 ... 面板=5.0  [AttributeModifier{amount=5.0, operation=0, ...}]
...
itemID=26282 ... 面板=16.0 [AttributeModifier{amount=16.0, operation=0, ...}]
itemID=26283 ... 面板=7.0  [AttributeModifier{amount=7.0, operation=0, ...}]
```

进入存档后创造栏"拔刀剑"分类 23 格显示正常，tooltip 仍是「名称 / Average Quality / 装备等级:0/15 / 装备经验:0/150」——MITE 的物品 tooltip 不显示攻击数值，因此以属性日志为准。

## 五、从 1.7.10 提取的移植资料

源码：`_sb17/SlashBlade-1.7`（50+ java，新增 ability/gui/network/stats 包）。

- 面板公式：`ItemSlashBlade(ToolMaterial, float defaultBaseAttackModifier)`，属性里写的是 defaultBaseAttackModifier，实际面板 = 4 + ToolMaterial.damageVsEntity（EMERALD 3 / IRON 2 / STONE 1 / WOOD 0）。
- 名刀耐久：Yamato/Tukumo 40、Agito 60、Sange/Yasha/Tagayasan/Koseki 70、Doutanuki/Tizuru 50（1.7.10 的耐久是"点数"，不能直接搬）。
- 掉落表（DropEventHandler）：
  - EnderDragon / HEE Dragon → yamato.broken（100%）
  - TwilightForest Hydra → orotiagito.rust（30%）
  - TwilightForest Naga → agito.rust（30%）
  - TwilightForest Minotaur 5% / Minoshroom 20% → PSYasha（夜叉）
  - WitherBoss → PSSange（散华，必须手持拔刀剑击杀）
  - Zombie（配置）→ Doutanuki
  - 掉刀时若 NBT 无 IsNoStandDrop，生成发光刀架 EntityBladeStand 而不是掉落物。
- 1.7.10 基础包没有"鸦杀/金刚/大太刀/枯石/胴田貫"等，那些属于 `@SlashBlade_ui/` 里的扩展内容。

## 六、下一步（未做）

1. boss 掉落接线（FML 事件或 mixin EntityLivingBase.onDeath），以及刀架物品/方块的表现。
2. 配方：等用户构思，用 MITE 已有材料（燧石/铜/银/金/锈铁/铁/远古金属/秘银/艾德曼 + 耀魂）重组发展阶段。
3. 品质随机：覆写 getDefaultQuality()，让高阶刀出生即 fine/masterwork。
4. 断裂、刀铭、居合/技能、耀魂体系、3D 渲染仍按前面文档的方案搁置。
