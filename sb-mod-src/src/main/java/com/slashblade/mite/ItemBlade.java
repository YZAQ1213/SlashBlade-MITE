package com.slashblade.mite;

import java.util.EnumSet;
import java.util.List;
import java.util.Random;

import net.minecraft.Block;
import net.minecraft.CreativeTabs;
import net.minecraft.DamageSource;
import net.minecraft.Enchantment;
import net.minecraft.Entity;
import net.minecraft.EntityLivingBase;
import net.minecraft.EntityPlayer;
import net.minecraft.EntityXPOrb;
import net.minecraft.EnumChatFormatting;
import net.minecraft.Icon;
import net.minecraft.IconRegister;
import net.minecraft.Item;
import net.minecraft.ItemStack;
import net.minecraft.ItemSword;
import net.minecraft.Material;
import net.minecraft.Minecraft;
import net.minecraft.NBTTagCompound;
import net.minecraft.Slot;
import net.minecraft.World;

import com.slashblade.mite.sa.SABridge;
import com.slashblade.mite.sa.SpecialAttacks;

/**
 * 一把拔刀剑。
 *
 * MITE 的剑是 ItemTool 的子类：面板伤害真正生效的字段是 ItemTool.damageVsEntity
 * （ItemTool.getItemAttributeModifiers() 把它写进 SharedMonsterAttributes.attackDamage，
 * EntityPlayer.calcRawMeleeDamageVs() 只读这个属性）。ItemTool 构造函数里会用
 * getCombinedDamageVsEntity() 给该字段赋值，而那时子类字段还没初始化，所以必须在
 * super() 之后自己写一次 damageVsEntity，否则武器加成为 0，只剩空手的 1 点伤害。
 *
 * 修补：ItemTool.getRepairCost() 是 final（= 耐久组件数 * 2，恒 &gt; 0），
 * 但 Item.getRepairItem() 不是 final，可以按刀覆盖成圆石 / 木板 / 燧石，
 * 于是铁砧上就能用这些材料修补（BlockAnvil.getIsRepairable 只比较 Item 身份）。
 */
public class ItemBlade extends ItemSword {
    private final float baseDamage;
    private final int bladeDurability;
    /** 1.7.10 首次使用赠礼标记（本模组自定义）。 */
    private static final String KEY_FIRST_USE = "FirstUse";

    /** 铁砧修补材料；null 表示走 MITE 默认（按材质给对应金属粒）。 */
    private Item repairItemOverride;
    /** 工作台门槛覆盖；null 表示按输出材质推导（木/石系再由 mixin 补燧石）。 */
    private Material benchOverride;
    /** 刀本体材质，决定触及阶梯（木 3 → 铁 4 → 艾德曼 6）。 */
    private final Material bladeMaterial;

    /** 默认 SA（1.7.10 named/*.java 里每把刀自带的那一个），可被耀魂宝珠的 NBT 覆盖。 */
    private int defaultSpecialAttack = 0;

    /**
     * 默认附魔（1.7.10 named/*.java 里注册刀时写进 NBT 的真实附魔）。
     *
     * <p>原版的「妖刀 / 印刀」判据就是 {@code itemStack.isItemEnchanted()}：
     * 有附魔的刀算印刀，能放 SA；封刀（_seald）与折断刀不行。
     */
    private Enchantment[] defaultEnchants = new Enchantment[0];
    private int[] defaultEnchantLevels = new int[0];
    /** 有些刀在原版只写 IsDefaultBewitched、没有真实附魔，这里补一个 NBT 标记当印刀。 */
    private boolean defaultEnchanted = false;
    /** 默认 NBT 只写一次（NBT 里留痕，避免 onUpdate 反复加附魔）。 */
    private static final String KEY_DEFAULT_NBT = "DefaultNbt";

    /** 手持时用的刀身长条贴图（在 assets/slashblade/textures/items/model/ 下）。 */
    private final String modelTexture;
    private Icon bladeStripIcon;

    public ItemBlade(int itemId, float baseDamage, int maxDurability, Material material, String modelTexture) {
        super(itemId, material);
        SlashBladeMiteMod.LOGGER.info("[slashblade-debug] ctor itemId=" + itemId + " itemID=" + this.itemID
                        + " material=" + this.bladeMaterialOrUnknown(material) + " inst=" + System.identityHashCode(this)
                        + " inListSame=" + (Item.itemsList[this.itemID] == this),
                new Throwable("ctor caller"));
        this.baseDamage = baseDamage;
        this.bladeDurability = maxDurability;
        this.modelTexture = modelTexture;
        this.bladeMaterial = material;
        this.setMaxDamage(maxDurability);
        // 关键：覆盖 ItemTool 构造函数用旧值算出的 0
        this.damageVsEntity = baseDamage;
    }

    private String bladeMaterialOrUnknown(Material m) {
        try {
            Material first = (m != null) ? m : null;
            if (first == null) return "null-arg";
            return String.valueOf(first) + "/" + (this.hasMaterial(first) ? "has" : "missing");
        } catch (Throwable t) {
            return "err:" + t;
        }
    }

    /**
     * 每刀耐久消耗：木等级刀（600 耐久）约 40 刀，即 15 点/刀。
     *
     * <p>MITE 的 {@code ItemTool.getToolDecayFromAttackingEntity} 是
     * {@code max((int)(100 * getBaseDecayRateForAttackingEntity(stack)), 1)}，
     * 而 {@code ItemSword} 固定返回 0.5（= 50 点/刀，一把木偶只砍得动 12 刀）。
     * 这里取 0.15，得到 15 点/刀：木偶 600 / 15 = 40 刀，与 MITE 的强度曲线大致对齐
     * （MITE 木剑 400 耐久 / 50 = 8 刀，铁剑 6400 / 50 = 128 刀），耐久条的读数也不再是
     * 瞬间见底。高等级刀同理按比例拉长（阎魔刀 512000 / 15 ≈ 34000 刀）。
     */
    @Override
    public float getBaseDecayRateForAttackingEntity(ItemStack stack) {
        return 0.15F;
    }

    /** 同理：拿刀砍方块也按每方块 1 点（硬材质按硬度放大），不再按 100 倍崩。 */
    @Override
    public float getBaseDecayRateForBreakingBlock(Block block) {
        return 0.01F;
    }

    @Override
    public void registerIcons(IconRegister register) {
        super.registerIcons(register);
        this.bladeStripIcon = register.registerIcon("slashblade:" + this.modelTexture);
    }

    public Icon getBladeStripIcon() {
        return this.bladeStripIcon;
    }

    /** 模型名（"model/blade_wood" → "blade_wood"），用来查 BladeVisuals 里的 obj / 贴图。 */
    public String getBladeVisualName() {
        String m = this.modelTexture;
        return m != null && m.startsWith("model/") ? m.substring("model/".length()) : m;
    }

    public int getBladeDurability() {
        return bladeDurability;
    }

    public float getBladeBaseDamage() {
        return baseDamage;
    }

    public ItemBlade setRepairItemOverride(Item item) {
        this.repairItemOverride = item;
        return this;
    }

    /** 指定这把刀的工作台门槛（用于钻石/金/艾德曼这类 RecipeHelper 推导不合适的输出材质）。 */
    public ItemBlade setBenchOverride(Material material) {
        this.benchOverride = material;
        return this;
    }

    public Material getBenchOverride() {
        return this.benchOverride;
    }

    @Override
    public Item getRepairItem() {
        return this.repairItemOverride != null ? this.repairItemOverride : super.getRepairItem();
    }

    /**
     * 命中回调：原版 AttackTargetEntityWithCurrentItem 会先扣血再调 ItemStack.hitEntity，
     * 1.7.10 的 ItemSlashBlade.hitEntity 就是在这里套 setImpactEffect 的（击飞/砸地/上挑）。
     */
    @Override
    public boolean hitEntity(ItemStack stack, EntityLivingBase target, EntityLivingBase user) {
        boolean result = super.hitEntity(stack, target, user);
        if (user instanceof EntityPlayer) {
            BladeCombo.onHit(stack, target, (EntityPlayer) user);
            if (!user.worldObj.isRemote) {
                grantFirstUseSoul(stack, (EntityPlayer) user);
            }
        }
        return result;
    }

    /**
     * 触及距离：MITE 的攻击触及 = 1.5 + 高度差 + 物品加成，交互触及 = 2.5 + 高度差 + 物品加成。
     * 原版工具（含剑）加成是 0.75、木棍 0.5，拔刀剑更长，给到 1.5：
     * 攻击约 3 格、右键约 4 格。
     */
    @Override
    public float getReachBonus() {
        return REACH_BONUS_BASE + 0.5F * (float) getReachTier();
    }

    @Override
    public float getReachBonus(Entity entity) {
        return getReachBonus();
    }

    /** 1.5 是木刀的加成（MITE 攻击触及 = 1.5 + 高度差 + 加成 = 3 格），每升一级材质 +0.5。 */
    private static final float REACH_BONUS_BASE = 1.5F;

    /**
     * 材质阶梯：木 0 / 石·金 1 / 铁 2 / 钻石 3 / 远古金属 4 / 秘银 5 / 艾德曼 6。
     *
     * <p>对应攻击触及：木 3.0、石·金 3.5、铁 4.0、钻石 4.5、远古金属 5.0、秘银 5.5、艾德曼 6.0。
     * 也就是铁素材的拔刀剑比木刀多出 1 格，往上每一级继续递加。
     */
    public int getReachTier() {
        Material m = this.bladeMaterial;
        if (m == Material.adamantium) return 6;
        if (m == Material.mithril) return 5;
        if (m == Material.ancient_metal) return 4;
        if (m == Material.diamond) return 3;
        if (m == Material.iron) return 2;
        if (m == Material.stone || m == Material.gold) return 1;
        return 0;
    }

    public ItemBlade setDefaultSpecialAttack(int id) {
        this.defaultSpecialAttack = Math.max(0, Math.min(SpecialAttacks.size() - 1, id));
        return this;
    }

    public int getDefaultSpecialAttack() {
        return this.defaultSpecialAttack;
    }

    /** 默认附魔：{@code enchants[i]} 的等级是 {@code levels[i]}（两数组等长，null/0 跳过）。 */
    public ItemBlade setDefaultEnchants(Enchantment[] enchants, int[] levels) {
        this.defaultEnchants = enchants == null ? new Enchantment[0] : enchants;
        this.defaultEnchantLevels = levels == null ? new int[0] : levels;
        return this;
    }

    /** 只标“印刀”而没有真实附魔的刀（原版 IsDefaultBewitched 的等价物）。 */
    public ItemBlade setDefaultEnchanted(boolean enchanted) {
        this.defaultEnchanted = enchanted;
        return this;
    }

    /** 新建的刀（合成 / 铁砧产出 / 创造栏）默认带上妖刀该有的 NBT。 */
    @Override
    public void onCreated(ItemStack stack, World world, EntityPlayer player) {
        applyDefaultNbtOnce(stack);
    }

    /** 创造栏里给的刀也要带默认附魔，否则拿到的是一把“白板”妖刀。 */
    @Override
    public void getSubItems(int itemId, CreativeTabs tab, List list) {
        ItemStack stack = new ItemStack(this, 1);
        applyDefaultNbtOnce(stack);
        list.add(stack);
    }

    /** 幂等：只在第一次见到这把刀时写 NBT / 附魔。 */
    void applyDefaultNbtOnce(ItemStack stack) {
        if (stack == null) {
            return;
        }
        // Item 的构造器里会回调 getSubItems -> 这里，此时字段还没赋值（super 还没返回）
        if (this.defaultEnchants == null && !this.defaultEnchanted) {
            return;
        }
        NBTTagCompound tag = stack.getTagCompound();
        if (tag != null && tag.getBoolean(KEY_DEFAULT_NBT)) {
            return;
        }
        if (this.defaultEnchanted) {
            if (tag == null) {
                tag = new NBTTagCompound();
                stack.setTagCompound(tag);
            }
            tag.setBoolean(BladeSwordType.KEY_ENCHANTED, true);
        }
        int n = this.defaultEnchants == null || this.defaultEnchantLevels == null ? 0
                : Math.min(this.defaultEnchants.length, this.defaultEnchantLevels.length);
        for (int i = 0; i < n; ++i) {
            if (this.defaultEnchants[i] != null && this.defaultEnchantLevels[i] > 0) {
                stack.addEnchantment(this.defaultEnchants[i], this.defaultEnchantLevels[i]);
            }
        }
        tag = stack.getTagCompound();
        if (tag == null) {
            tag = new NBTTagCompound();
            stack.setTagCompound(tag);
        }
        tag.setBoolean(KEY_DEFAULT_NBT, true);
    }

    /** 这把刀实际使用的 SA：耀魂宝珠写进 NBT 的优先，否则用刀自带的默认值。 */
    public int getSpecialAttackId(ItemStack stack) {
        int id = SpecialAttacks.idOf(stack);
        return id >= 0 ? id : this.defaultSpecialAttack;
    }

    /**
     * 右键：先打一套原版连招（Saya1→Saya2→Battou / 空中 AerialRave 系），
     * 同时进入「蓄力」状态 —— 1.7.10 的 SA 是按住右键蓄力、松手时发动。
     *
     * <p>只有客户端 {@code setHeldItemInUse()}：服务端若也进这个状态，
     * {@code Damage.applyTargetDefenseModifiers} 会把它当成永久格挡，所有伤害减半。
     */
    @Override
    public boolean onItemRightClick(EntityPlayer player, float partialTick, boolean ctrlIsDown) {
        ItemStack stack = player.getHeldItemStack();
        // 格挡窗口要在“正在蓄力就早退”之前刷新：按住右键时原版每 4 tick 会再进来一次
        BladeGuard.press(player);
        // TEMP DBG
        org.apache.logging.log4j.LogManager.getLogger("slashblade").info("[sadb] press item="
                + getUnlocalizedName() + " sa=" + getSpecialAttackId(stack) + " ench=" + stack.isItemEnchanted()
                + " types=" + BladeSwordType.of(stack) + " client=" + player.worldObj.isRemote);
        // 已经在蓄力：右键按住期间不再重复起手，避免动作被打断
        if (BladeCharge.isCharging(player)) {
            return true;
        }
        boolean result = BladeCombo.rightClick(player);
        if (player.worldObj.isRemote && stack != null && this.canUseSpecialAttack(stack, player)) {
            BladeCharge.press(player, this.getSpecialAttackId(stack));
        }
        return result;
    }

    /** 松手走 {@link BladeCharge#tick}（MITE-ITE 劫持了 itemInUse，这里不参与）。 */

    /** 给 {@code MinecraftTickMixin} 用：现在能不能蓄力放 SA。 */
    public boolean canUseSpecialAttackNow(ItemStack stack, EntityPlayer player) {
        return canUseSpecialAttack(stack, player);
    }

    /**
     * 能不能放 SA —— 1.7.10 {@code ItemSlashBlade} 的门槛：**只有印刀（会发光、带附魔）**，
     * 封刀（没有附魔）/封印刀/折断刀一律不行（1.7.10 里 Sealed 也不会被算成 Enchanted）。
     *
     * <p>早先为了让创造模式方便试招，这里放行过 {@code inCreativeMode()}，结果“封刀”在创造栏里
     * 也能放 SA；按用户要求回到原版判定，创造模式同样不放行。
     */
    private boolean canUseSpecialAttack(ItemStack stack, EntityPlayer player) {
        if (stack == null) {
            return false;
        }
        EnumSet<BladeSwordType> types = BladeSwordType.of(stack);
        if (types.contains(BladeSwordType.Broken) || types.contains(BladeSwordType.Sealed)) {
            return false;
        }
        return types.contains(BladeSwordType.Enchanted);
    }

    /** 每 tick 检查招式是否超时，超时接收刀（对应 1.6.2 的自动复位）。 */
    @Override
    public void onUpdate(ItemStack stack, World world, Entity entity, int slot, boolean isHeld) {
        if (!(entity instanceof EntityPlayer)) {
            return;
        }
        EntityPlayer player = (EntityPlayer) entity;
        applyDefaultNbtOnce(stack);
        if (isHeld) {
            BladeCombo.tick(stack, world, player);
            if (world.isRemote) {
                // 居合蓄力由 MinecraftTickMixin 每 tick 推进（客户端不会给手上的物品调 onUpdate）
            } else {
                BladeGuard.tickServer(player);
                SABridge.drainServer(stack, player, this.defaultSpecialAttack);
            }
        }
        // 妖刀自修是“放在快捷栏里就生效”，不要求拿在手上（1.7.10 :1698-1755）
        if (!world.isRemote && 0 <= slot && slot < 9) {
            bewitchedRepair(stack, world, player);
        }
    }

    /** 右键是否按着：GUI 打开（背包 / 聊天 / 暂停）一律当作松开。 */
    private static boolean isUseKeyDown() {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc == null || mc.gameSettings == null || mc.currentScreen != null || mc.thePlayer == null) {
            return false;
        }
        return mc.gameSettings.keyBindUseItem.pressed;
    }

    /** 上次修复剩下的零头耐久（百分比修复的进位），避免进度被整数截断吃掉。 */
    private static final String KEY_REPAIR_CARRY = "RepairCarry";
    /**
     * 修满一把刀（耐久 0 → 满）需要的总经验。
     *
     * <p>取「角色 5 级」的累计经验：MITE 的 {@code EntityPlayer.experience_for_level} 是
     * {@code xp += (increase += 10)}（increase 初值 20），所以
     * 1 级 30 / 2 级 70 / 3 级 120 / 4 级 180 / 5 级 250。250 就是修满一把刀的上限，
     * 与刀的耐久绝对值无关 —— 这就是“百分比修复”。
     */
    private static final int XP_FOR_FULL_REPAIR = 250;
    /** 吸取经验球的半径平方（4 格），不吸太远的球，免得隔着半张地图偷经验。 */
    private static final double ORB_RADIUS_SQ = 16.0D;

    /**
     * 妖刀自修（按 1.7.10 ItemSlashBlade :1698-1755 的机制，数值改成 MITE 尺度）。
     *
     * <p>“百分比修复”：修满一把刀恒定需要 {@link #XP_FOR_FULL_REPAIR} 点经验，每点经验修
     * {@code maxDamage / 250} 点耐久 —— 木偶（600）2.4 点/经验，振金（409600）1638 点/经验，
     * 于是低等级刀修得快、高等级刀也不会“几十万耐久永远修不完”。
     *
     * <p>经验来源优先级：先吸附近散落的经验球，再吸角色自身经验。
     *
     * <p>几条硬约束（用户反馈：经验被吸穿、等级掉到 -40，刀直接损毁）：
     * 1. 创造模式完全不吸经验，也不改变耐久；
     * 2. 经验不够就一点都不吸，绝不把 experience 写成负数（MITE 的经验下限是 -40 级，
     *    直接扣字段会让界面上出现负等级）；
     * 3. 耐久归零不再销毁物品，而是走 {@link #getItemProducedWhenDestroyed} 变成折断态；
     * 4. 折断态同样按百分比慢慢补耐久，补满时整刀修复。
     */
    private void bewitchedRepair(ItemStack stack, World world, EntityPlayer player) {
        // 每 2 tick 吸一口（10 口/秒），250 点经验约 25 秒修满一把刀
        if (world.getTotalWorldTime() % 2L != 0L) {
            return;
        }
        if (player.inCreativeMode()) {
            return;
        }
        EnumSet<BladeSwordType> types = BladeSwordType.of(stack);
        if (!types.contains(BladeSwordType.Bewitched) || types.contains(BladeSwordType.NoScabbard)) {
            return;
        }
        boolean broken = types.contains(BladeSwordType.Broken);
        if (!broken && stack.getItemDamage() <= 0) {
            return;
        }
        int xp = absorbExperience(player, world);
        if (xp <= 0) {
            return;
        }
        healByExperience(stack, xp);
        BladeSwordType.addIntTag(stack, BladeSwordType.KEY_PROUD_SOUL, 1);
        if (broken && stack.getItemDamage() <= 0) {
            fullyRepair(stack);
            BladeSwordType.addIntTag(stack, BladeSwordType.KEY_PROUD_SOUL, 20);
        }
    }

    /**
     * 取一口经验：先找身边最近、归属自己（或无主）的经验球整个吸掉，没有球再扣角色 1 点经验。
     * 角色经验不足 1 点时返回 0（绝不把 experience 扣成负数）。
     */
    private static int absorbExperience(EntityPlayer player, World world) {
        List entities = world.loadedEntityList;
        EntityXPOrb nearest = null;
        double nearestDist = Double.MAX_VALUE;
        for (int i = 0; i < entities.size(); i++) {
            Object entry = entities.get(i);
            if (!(entry instanceof EntityXPOrb)) {
                continue;
            }
            EntityXPOrb orb = (EntityXPOrb) entry;
            if (orb.isDead) {
                continue;
            }
            if (orb.player_this_belongs_to != null && !player.hasUsername(orb.player_this_belongs_to)) {
                continue;
            }
            double dist = orb.getDistanceSqToEntity(player);
            if (dist <= ORB_RADIUS_SQ && dist < nearestDist) {
                nearestDist = dist;
                nearest = orb;
            }
        }
        if (nearest != null) {
            int value = Math.max(1, nearest.getXpValue());
            nearest.setDead();
            return value;
        }
        if (player.experience >= 1) {
            player.experience -= 1;
            return 1;
        }
        return 0;
    }

    /** 按经验点数修耐久（修满恒为 250 点经验，与耐久上限无关）。 */
    private static void healByExperience(ItemStack stack, int xp) {
        int max = Math.max(1, stack.getMaxDamage());
        double perXp = (double) max / (double) XP_FOR_FULL_REPAIR;
        NBTTagCompound tag = stack.getTagCompound();
        if (tag == null) {
            tag = new NBTTagCompound();
            stack.setTagCompound(tag);
        }
        double carry = tag.getDouble(KEY_REPAIR_CARRY) + perXp * (double) xp;
        int heal = (int) Math.floor(carry);
        carry -= (double) heal;
        tag.setDouble(KEY_REPAIR_CARRY, carry);
        int damage = stack.getItemDamage();
        if (heal > damage) {
            heal = damage;
        }
        if (heal > 0) {
            stack.setItemDamage(damage - heal);
        }
    }

    /** 修复完毕：耐久回满、清掉折断标记与进度零头。 */
    private static void fullyRepair(ItemStack stack) {
        stack.setItemDamage(0);
        NBTTagCompound tag = stack.getTagCompound();
        if (tag != null) {
            tag.setBoolean(BladeSwordType.KEY_BROKEN, false);
            tag.setDouble(KEY_REPAIR_CARRY, 0.0D);
        }
    }

    /**
     * MITE 的「物品损毁」回调，对应 1.7.10 ItemSlashBlade.damageItem：
     * <ul>
     *   <li>先按 ProudSoul 数掉耀魂（有附魔再掉 1~3 个带随机低阶附魔的破碎耀魂）；</li>
     *   <li>普通刀（非妖刀）返回 null —— MITE 会把它当损坏销毁，刀直接消失，只剩掉落物，
     *       原版靠这个快速刷耀魂、不占背包；</li>
     *   <li>妖刀返回自身的折断态（耐久打满、NBT isBroken=true），伤害在
     *       {@link BladeStyle#weaponDamage} 里降到 1，靠吸经验补满后整刀修复。</li>
     * </ul>
     */
    @Override
    public ItemStack getItemProducedWhenDestroyed(ItemStack stack, DamageSource source) {
        if (stack == null) {
            return null;
        }
        // 1.7.10 ItemSlashBlade.damageItem：断裂瞬间掉耀魂（不论妖刀与否）
        if (source != null) {
            Entity responsible = source.getResponsibleEntity();
            if (responsible instanceof EntityLivingBase) {
                dropDestructedLoot((EntityLivingBase) responsible, stack);
            }
        }
        // 1.7.10 ItemSlashBladeDetune / ItemSlashBladeBambooLight（KillCount<100）：
        // 非妖刀断裂即损坏消失，只掉耀魂——原版用来快速刷材料、不占背包
        if (!BladeSwordType.of(stack).contains(BladeSwordType.Bewitched)) {
            return null;
        }
        ItemStack broken = stack.copy();
        broken.setItemDamage(Math.max(1, broken.getMaxDamage()));
        NBTTagCompound tag = broken.getTagCompound();
        if (tag == null) {
            tag = new NBTTagCompound();
            broken.setTagCompound(tag);
        }
        tag.setBoolean(BladeSwordType.KEY_BROKEN, true);
        tag.setDouble(KEY_REPAIR_CARRY, 0.0D);
        return broken;
    }

    /**
     * 1.7.10 首次使用赠礼（原版没有，本模组自定义）：第一刀命中实体时掉 1 个耀魂碎片，
     * 让玩家能靠它起步合成破碎的耀魂以外的材料链。
     */
    public static void grantFirstUseSoul(ItemStack stack, EntityPlayer player) {
        NBTTagCompound tag = stack.getTagCompound();
        if (tag != null && tag.getBoolean(KEY_FIRST_USE)) {
            return;
        }
        if (tag == null) {
            tag = new NBTTagCompound();
            stack.setTagCompound(tag);
        }
        tag.setBoolean(KEY_FIRST_USE, true);
        player.dropItemStack(new ItemStack(SlashBladeRegistry.proudSoul, 1), 0.5F);
    }

    /**
     * 1.7.10 ItemSlashBlade.dropItemDestructed（:284-380）：
     * 普通刀断裂时掉 1 个耀魂碎片（ProudSoul 每满 100 点再多 1 个，1000 点以上按 (ProudSoul-800)/100 封顶 8 个），
     * 附了魔的刀额外掉 1~3 个破碎的耀魂，每个带一条低阶随机附魔。
     */
    public static void dropDestructedLoot(EntityLivingBase owner, ItemStack stack) {
        if (owner == null || owner.worldObj == null || owner.worldObj.isRemote || stack == null) {
            return;
        }
        // 已经是折断态的刀（_broken 变体）不再掉落，避免反复碎裂刷材料
        if (BladeSwordType.of(stack).contains(BladeSwordType.Broken)) {
            return;
        }
        Random rand = owner.worldObj.rand;
        int proudSouls = BladeSwordType.intTag(stack, BladeSwordType.KEY_PROUD_SOUL);
        int count;
        if (proudSouls > BladeSwordType.PROUD_SOUL_THRESHOLD) {
            count = Math.min(8, Math.max(0, (proudSouls - 800) / 100));
        } else {
            count = proudSouls / 100;
        }
        count += 1;
        if (SlashBladeRegistry.proudSoul != null && count > 0) {
            owner.dropItemStack(new ItemStack(SlashBladeRegistry.proudSoul, count), 0.5F);
        }
        if (!stack.isItemEnchanted() || SlashBladeRegistry.tinyBladeSoul == null) {
            return;
        }
        int tiny = 1 + rand.nextInt(3);
        for (int i = 0; i < tiny; i++) {
            ItemStack soul = new ItemStack(SlashBladeRegistry.tinyBladeSoul, 1);
            // 1.7.10 EnchantHelper：破碎耀魂的随机池是「全部武器附魔」
            Enchantment enchantment = BladeSoul.randomWeaponEnchantment(rand);
            if (enchantment != null) {
                soul.addEnchantment(enchantment, 1);
            }
            owner.dropItemStack(soul, 0.5F);
        }
    }

    /** 1.7.10 addInformation 系列（:2232-2320）：封 / 印 / 妖 三态 + KillCount / ProudSoul / Refine。 */
    @Override
    @SuppressWarnings({ "rawtypes", "unchecked" })
    public void addInformation(ItemStack stack, EntityPlayer player, List info, boolean extended, Slot slot) {
        super.addInformation(stack, player, info, extended, slot);
        if (stack == null) {
            return;
        }
        EnumSet<BladeSwordType> types = BladeSwordType.of(stack);
        if (types.contains(BladeSwordType.Bewitched)) {
            info.add(EnumChatFormatting.DARK_PURPLE + "妖");
        } else if (types.contains(BladeSwordType.Enchanted)) {
            info.add(EnumChatFormatting.DARK_AQUA + "印");
        } else {
            info.add(EnumChatFormatting.DARK_GRAY + "封");
        }
        int kill = BladeSwordType.intTag(stack, BladeSwordType.KEY_KILL_COUNT);
        info.add((types.contains(BladeSwordType.FiercerEdge) ? EnumChatFormatting.DARK_RED.toString() : "") + "KillCount : " + kill);
        int soul = BladeSwordType.intTag(stack, BladeSwordType.KEY_PROUD_SOUL);
        info.add((types.contains(BladeSwordType.SoulEeater) ? EnumChatFormatting.DARK_PURPLE.toString() : "") + "ProudSoul : " + soul);
        int refine = BladeSwordType.intTag(stack, BladeSwordType.KEY_REPAIR_COUNT);
        if (0 < refine) {
            info.add("Refine : " + refine);
        }
        // 封刀 / 封印刀 / 折断刀不显示 SA 行（1.7.10 的 addInformationSpecialAttack 只对妖刀输出）
        if (this.canUseSpecialAttack(stack, player)) {
            info.add(EnumChatFormatting.GRAY + "SA : " + SpecialAttacks.nameOf(this.getSpecialAttackId(stack)));
        }
    }

    @Override
    public float getBaseDamageVsEntity() {
        return baseDamage;
    }

    @Override
    public float getCombinedDamageVsEntity() {
        return baseDamage;
    }
}