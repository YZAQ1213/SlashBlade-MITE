package com.slashblade.mite.sa;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

import com.slashblade.mite.BladeStyle;
import com.slashblade.mite.BladeSwordType;
import com.slashblade.mite.entity.EntityDrive;
import com.slashblade.mite.entity.EntityPhantomSword;
import com.slashblade.mite.entity.EntitySlashDimension;

import net.minecraft.AxisAlignedBB;
import net.minecraft.Entity;
import net.minecraft.EntityLivingBase;
import net.minecraft.EntityPlayer;
import net.minecraft.EnumParticle;
import net.minecraft.ItemStack;
import net.minecraft.NBTTagCompound;
import net.minecraft.Potion;
import net.minecraft.PotionEffect;
import net.minecraft.Vec3;
import net.minecraft.World;

/**
 * SA 注册表 + 八个技能实现（对应 1.7.10
 * {@code ItemSlashBlade.specialAttacks} 的 0..8 号表，顺序和默认映射一致）。
 *
 * <table>
 *   <tr><td>0</td><td>slashdimension</td><td>次元斩</td></tr>
 *   <tr><td>1</td><td>drive</td><td>幻影刃</td></tr>
 *   <tr><td>2</td><td>waveedge</td><td>波刀龙胆</td></tr>
 *   <tr><td>3</td><td>drive_iai</td><td>居合斩</td></tr>
 *   <tr><td>4</td><td>spear</td><td>平突</td></tr>
 *   <tr><td>5</td><td>circleslash</td><td>円刃</td></tr>
 *   <tr><td>6</td><td>BlisteringWitherSwords</td><td>急襲幻影剣-衰破</td></tr>
 *   <tr><td>7</td><td>sakuraend</td><td>終焉桜</td></tr>
 *   <tr><td>8</td><td>maximumbet</td><td>最大赌博</td></tr>
 * </table>
 */
public final class SpecialAttacks {
    /** 刀 / 耀魂宝珠上记录 SA 的 NBT 键（与 1.7.10 ItemSlashBlade.SpecialAttackType 同名）。 */
    public static final String KEY_SA = "SpecialAttackType";

    /** 剑气的默认蓝色（1.7.10 RenderDrive 的 (0.2,0.2,1)）。 */
    public static final int COLOR_DRIVE = 0x3333FF;
    /** 次元斩的紫白色。 */
    public static final int COLOR_DIMENSION = 0xC8A0FF;
    /** 終焉桜的樱粉。 */
    public static final int COLOR_SAKURA = 0xFF6699;
    /** 最大赌博的金色。 */
    public static final int COLOR_GAMBLE = 0xFFD24A;
    /** 幻影剑的冷白蓝（1.7.10 默认 0x3333FF，四角星更适合偏白）。 */
    public static final int COLOR_PHANTOM = 0xA8D8FF;

    private static final SpecialAttackBase[] LIST = new SpecialAttackBase[]{
            new SlashDimension(),
            new SimpleDrive("drive", "幻影刃", 0.75F, 20, false),
            new WaveEdge(),
            new SimpleDrive("drive_iai", "居合斩", 1.5F, 10, true),
            new Spear(),
            new CircleSlash(),
            new BlisteringWitherSwords(),
            new SakuraEnd(),
            new MaximumBet()
    };

    private SpecialAttacks() {
    }

    public static int size() {
        return LIST.length;
    }

    public static SpecialAttackBase get(int id) {
        if (id < 0 || LIST.length <= id) {
            return LIST[0];
        }
        return LIST[id];
    }

    public static String nameOf(int id) {
        return get(id).zhName();
    }

    /** 物品上写的 SA id，没有则 -1（此时用刀自带的默认 SA）。 */
    public static int idOf(ItemStack stack) {
        NBTTagCompound tag = stack == null ? null : stack.getTagCompound();
        if (tag == null || !tag.hasKey(KEY_SA)) {
            return -1;
        }
        return tag.getInteger(KEY_SA);
    }

    public static void setId(ItemStack stack, int id) {
        if (stack == null) {
            return;
        }
        NBTTagCompound tag = stack.getTagCompound();
        if (tag == null) {
            tag = new NBTTagCompound();
            stack.setTagCompound(tag);
        }
        tag.setInteger(KEY_SA, Math.max(0, Math.min(LIST.length - 1, id)));
    }

    public static void clearId(ItemStack stack) {
        NBTTagCompound tag = stack == null ? null : stack.getTagCompound();
        if (tag != null) {
            tag.removeTag(KEY_SA);
        }
    }

    /* ------------------------------------------------------------ 各技能 */

    /**
     * 幻影刃 / 居合斩：1.7.10 specialattack.Drive。
     * 一道向前飞的剑气，消耗 10 点耀魂，不够则扣 5 点耐久。
     */
    static class SimpleDrive extends SpecialAttackBase {
        private final float speed;
        private final int life;
        private final boolean multiHit;

        SimpleDrive(String key, String name, float speed, int life, boolean multiHit) {
            super(key, name, 10);
            this.speed = speed;
            this.life = life;
            this.multiHit = multiHit;
        }

        @Override
        public void doSpacialAttack(ItemStack stack, EntityPlayer player) {
            SAUtil.paySoul(stack, player, this.proudSoulCost(), 5);
            float damage = SAUtil.amplified(stack, 1.0F);
            SAUtil.driveFromPlayer(player, damage, this.multiHit, 90.0F, this.speed, this.life, COLOR_DRIVE);
        }
    }

    /**
     * 波刀龙胆：三道慢速剑气 + 一道多段剑气（1.7.10 specialattack.WaveEdge）。
     * 伤害是面板的一半（多段那道靠反复结算）。
     */
    static class WaveEdge extends SpecialAttackBase {
        WaveEdge() {
            super("waveedge", "波刀龙胆", 20);
        }

        @Override
        public void doSpacialAttack(ItemStack stack, EntityPlayer player) {
            SAUtil.paySoul(stack, player, this.proudSoulCost(), 10);
            float damage = SAUtil.amplified(stack, 0.5F);
            float[] speeds = new float[]{0.25F, 0.3F, 0.35F};
            for (int i = 0; i < speeds.length; ++i) {
                SAUtil.driveFromPlayer(player, damage, false, 0.0F, speeds[i], 20, COLOR_DRIVE);
            }
            SAUtil.driveFromPlayer(player, damage, true, 0.0F, 0.225F, 20, COLOR_DRIVE);
            SAUtil.sound(player, "random.bow", 0.5F, 1.2F);
        }
    }

    /**
     * 平突：1.7.10 specialattack.Spear —— 向前突进 3.5 格（空中 0.35 倍），
     * 附带 10 tick 力量药水，并把突进路径上的目标撞一次。
     */
    static class Spear extends SpecialAttackBase {
        Spear() {
            super("spear", "平突", 20);
        }

        @Override
        public void doSpacialAttack(ItemStack stack, EntityPlayer player) {
            SAUtil.paySoul(stack, player, this.proudSoulCost(), 10);
            double dist = player.onGround ? 3.5D : 3.5D * 0.35D;
            double yaw = (double) player.rotationYaw * Math.PI / 180.0D;
            player.motionX = -Math.sin(yaw) * dist;
            player.motionZ = Math.cos(yaw) * dist;
            player.addPotionEffect(new PotionEffect(Potion.damageBoost.id, 10, 0));
            player.playSound("random.explode", 1.0F, 1.0F);
            float damage = SAUtil.amplified(stack, 1.0F);
            Vec3 look = player.getLookVec();
            AxisAlignedBB box = player.boundingBox.copy();
            if (look != null) {
                box = box.offset(look.xCoord * 1.5D, 0.0D, look.zCoord * 1.5D);
            }
            SAUtil.aoe(player, box.expand(1.0D, 1.0D, 1.0D), damage, false);
        }
    }

    /**
     * 円刃：1.7.10 specialattack.CircleSlash —— 身边 5 格 AoE 平砍，
     * 再向四周甩出 6 道剑气。
     */
    static class CircleSlash extends SpecialAttackBase {
        CircleSlash() {
            super("circleslash", "円刃", 20);
        }

        @Override
        public void doSpacialAttack(ItemStack stack, EntityPlayer player) {
            SAUtil.sound(player, "mob.blaze.hit", 0.2F, 0.6F);
            SAUtil.paySoul(stack, player, this.proudSoulCost(), 10);
            float damage = SAUtil.amplified(stack, 1.0F);
            SAUtil.aoe(player, player.boundingBox.copy().expand(5.0D, 0.25D, 5.0D), damage, false);
            World world = player.worldObj;
            double y = player.posY + (double) player.getEyeHeight() / 2.0D;
            for (int i = 0; i < 6; ++i) {
                float yaw = player.rotationYaw + 60.0F * (float) i;
                SAUtil.sound(player, "mob.blaze.hit", 0.2F, 0.7F);
                com.slashblade.mite.entity.EntityDrive.spawnAt(world, player, player.posX, y, player.posZ,
                        yaw, 0.0F, damage * 0.7F, false, 90.0F, 0.5F, 10, COLOR_DRIVE);
            }
        }
    }

    /**
     * 急襲幻影剣-衰破：1.7.10 specialattack.BlisteringWitherSwords ——
     * 锁定视线上的目标，先砍一刀，再从天上落下 6 道剑气。
     */
    static class BlisteringWitherSwords extends SpecialAttackBase {
        BlisteringWitherSwords() {
            super("BlisteringWitherSwords", "急襲幻影剣-衰破", 20);
        }

        @Override
        public void doSpacialAttack(ItemStack stack, EntityPlayer player) {
            SAUtil.paySoul(stack, player, this.proudSoulCost(), 10);
            float damage = SAUtil.amplified(stack, 1.0F);
            EntityLivingBase target = SAUtil.findTarget(player, 20.0D);
            World world = player.worldObj;
            if (target == null) {
                Vec3 look = player.getLookVec();
                double bx = player.posX + (look == null ? 0.0D : look.xCoord * 1.5D);
                double by = player.posY + (double) player.getEyeHeight() - 0.2D;
                double bz = player.posZ + (look == null ? 0.0D : look.zCoord * 1.5D);
                for (int i = 0; i < 5; ++i) {
                    EntityPhantomSword.spawn(world, player, bx, by, bz,
                            (world.rand.nextDouble() - 0.5D) * 0.08D + (look == null ? 0.0D : look.xCoord * 0.9D),
                            (world.rand.nextDouble() - 0.5D) * 0.08D + (look == null ? 0.0D : look.yCoord * 0.9D),
                            (world.rand.nextDouble() - 0.5D) * 0.08D + (look == null ? 0.0D : look.zCoord * 0.9D),
                            damage * 0.6F, COLOR_PHANTOM, 20, world.rand.nextFloat() * 360.0F);
                }
                return;
            }
            SAUtil.hurt(player, target, damage, false);
            SAUtil.particles(world, EnumParticle.crit, target.posX, target.posY + 1.0D, target.posZ, 12, 1.2D);
            // 1.7.10：EntityBlisteringSwords —— 从天上落下细长四角星形状的幻影剑
            for (int i = 0; i < 6; ++i) {
                EntityPhantomSword.dropOn(world, player, target, damage * 0.45F, COLOR_PHANTOM);
            }
        }
    }

    /**
     * 終焉桜：1.7.10 specialattack.SakuraEnd —— 以玩家为中心炸开一圈樱色剑气，
     * 多段结算（这里用一圈 10 道多段剑气近似 EntitySakuraEndManager 的花瓣）。
     */
    static class SakuraEnd extends SpecialAttackBase {
        SakuraEnd() {
            super("sakuraend", "終焉桜", 20);
        }

        @Override
        public void doSpacialAttack(ItemStack stack, EntityPlayer player) {
            SAUtil.paySoul(stack, player, this.proudSoulCost(), 10);
            float damage = SAUtil.amplified(stack, 0.7F);
            SAUtil.sound(player, "mob.wither.spawn", 0.4F, 1.6F);
            World world = player.worldObj;
            double y = player.posY + (double) player.getEyeHeight() - 0.4D;
            for (int i = 0; i < 10; ++i) {
                com.slashblade.mite.entity.EntityDrive.spawnAt(world, player, player.posX, y, player.posZ,
                        36.0F * (float) i, 0.0F, damage, true, 30.0F + 9.0F * (float) i, 0.55F, 20,
                        COLOR_SAKURA);
            }
            SAUtil.particles(world, EnumParticle.spell, player.posX, y, player.posZ, 30, 2.0D);
        }
    }

    /**
     * 最大赌博：1.7.10 {@code specialattack.MaximumBet} + {@code EntityMaximumBetManager}。
     *
     * <p>原版是把玩家定格，用 SlashEdge / ReturnEdge 两套 combo 各做一次大范围判定
     * （64×32 的盒子、清弹幕、rank≥5 才吃放大器）。这里按同样的骨架做成**有锁敌、有三段机制**的赌局：
     * <ol>
     *   <li><b>锁敌</b>：锁定 16 格内最近的至多 6 个目标（按距离排序），剑气直接斩向他们，不是无脑绕圈；</li>
     *   <li><b>三段裁决</b>：斩首（0.6×）→ 横断（0.9×）→ 落雷（1.4×），每段都是真伤害；</li>
     *   <li><b>赌博</b>：每段独立掷骰，命中「大当たり」该段 ×1.8（概率 25% + 5%×rank）；
     *       三段全中 → 满贯，在目标脚下再炸一次 AoE。</li>
     * </ol>
     * 没有目标时退化成朝视线方向的空挥（三道剑气 + 身前 AoE），不会白放。
     */
    static class MaximumBet extends SpecialAttackBase {
        /** 三段倍率：斩首 / 横断 / 落雷。 */
        private static final float[] RATIO = new float[]{0.6F, 0.9F, 1.4F};

        MaximumBet() {
            super("maximumbet", "最大赌博", 20);
        }

        @Override
        public void doSpacialAttack(ItemStack stack, EntityPlayer player) {
            SAUtil.paySoul(stack, player, this.proudSoulCost(), 10);
            World world = player.worldObj;
            Random rand = world.rand;
            int rank = BladeStyle.rank(player);
            float base = SAUtil.amplified(stack, 0.6F);
            if (rank >= 5) {
                // 1.7.10：rank 5 以上才吃 AttackAmplifier，这里给固定的 +50%
                base *= 1.5F;
            }
            SAUtil.sound(player, "random.explode", 0.5F, 1.4F);

            List<EntityLivingBase> targets = lockOn(player, 16.0D, 6);
            if (targets.isEmpty()) {
                this.emptySwing(player, base, rank, rand);
                return;
            }

            for (int ti = 0; ti < targets.size(); ++ti) {
                EntityLivingBase target = targets.get(ti);
                if (target == null || !target.isEntityAlive()) {
                    continue;
                }
                double tx = target.posX;
                double ty = target.posY;
                double tz = target.posZ;
                // 锁敌标记：目标脚下一圈紫黑气
                SAUtil.particles(world, EnumParticle.portal_nether, tx, ty + 0.9D, tz, 10, 1.4D);

                int jackpots = 0;
                for (int w = 0; w < 3; ++w) {
                    boolean jackpot = rand.nextFloat() < (0.25F + 0.05F * (float) rank);
                    if (jackpot) {
                        ++jackpots;
                    }
                    float damage = base * RATIO[w] * (jackpot ? 1.8F : 1.0F);
                    SAUtil.hurt(player, target, damage, true);
                    this.spawnWave(player, target, w, damage, jackpot);
                }
                // 赌运反馈：满贯 = 三段全中，脚下炸开
                if (jackpots == 3) {
                    SAUtil.particles(world, EnumParticle.flame, tx, ty + 1.0D, tz, 24, 2.0D);
                    SAUtil.particles(world, EnumParticle.crit, tx, ty + 1.2D, tz, 18, 1.8D);
                    SAUtil.sound(player, "mob.wither.spawn", 0.35F, 1.8F);
                    SAUtil.aoe(player, AxisAlignedBB.getBoundingBox(tx - 2.0D, ty - 1.0D, tz - 2.0D,
                            tx + 2.0D, ty + 2.5D, tz + 2.0D), base * 1.2F, true);
                }
            }
        }

        /** 单段剑气：越高越晚落下，形成三段节奏（w=0 斩首最高最快，w=2 落雷从玩家上方甩出）。 */
        private void spawnWave(EntityPlayer player, EntityLivingBase target, int w, float damage, boolean jackpot) {
            World world = player.worldObj;
            double tx = target.posX;
            double tz = target.posZ;
            int color = jackpot ? COLOR_GAMBLE : COLOR_DRIVE;
            if (w == 2) {
                // 落雷：从玩家头顶斜砸向目标
                double dx = tx - player.posX;
                double dy = (target.posY + 0.9D) - (player.posY + (double) player.getEyeHeight());
                double dz = tz - player.posZ;
                double horizontal = Math.sqrt(dx * dx + dz * dz);
                float yaw = (float) (Math.atan2(-dx, dz) * 180.0D / Math.PI);
                float pitch = (float) (Math.atan2(dy, Math.max(horizontal, 0.001D)) * 180.0D / Math.PI);
                EntityDrive.spawnAt(world, player, player.posX, player.posY + (double) player.getEyeHeight() + 0.35D,
                        player.posZ, yaw, pitch, damage, false, 0.0F, 1.15F, 16, color);
                return;
            }
            double startY = target.posY + 1.2D + 3.0D * (double) (1 - w) + 1.0D;
            float pitch = w == 0 ? 90.0F : 62.0F;
            EntityDrive.spawnAt(world, player, tx, startY, tz, (float) (w == 0 ? 0.0F : 45.0F), pitch,
                    damage, false, 90.0F - 45.0F * (float) w, 0.55F, 14, color);
        }

        /** 无目标：朝视线方向空挥三道剑气，并结算身前一小片 AoE。 */
        private void emptySwing(EntityPlayer player, float base, int rank, Random rand) {
            World world = player.worldObj;
            Vec3 look = player.getLookVec();
            if (look == null) {
                return;
            }
            for (int w = 0; w < 3; ++w) {
                boolean jackpot = rand.nextFloat() < (0.25F + 0.05F * (float) rank);
                EntityDrive.spawnAt(world, player, player.posX,
                        player.posY + (double) player.getEyeHeight() - 0.2D, player.posZ,
                        player.rotationYaw, player.rotationPitch + (float) (w * 6 - 6),
                        base * RATIO[w] * (jackpot ? 1.8F : 1.0F), false, 90.0F - 45.0F * (float) w,
                        0.9F + 0.25F * (float) w, 12, jackpot ? COLOR_GAMBLE : COLOR_DRIVE);
            }
            double x = player.posX + look.xCoord * 2.5D;
            double y = player.getEyePosY() + look.yCoord * 2.5D;
            double z = player.posZ + look.zCoord * 2.5D;
            SAUtil.aoe(player, AxisAlignedBB.getBoundingBox(x - 2.5D, y - 1.5D, z - 2.5D,
                    x + 2.5D, y + 1.5D, z + 2.5D), base * 1.2F, true);
        }

        /** 锁敌：范围内活着的生物按距离排序，取最近的前 max 个。 */
        private static List<EntityLivingBase> lockOn(EntityPlayer player, double range, int max) {
            World world = player.worldObj;
            List<EntityLivingBase> found = new ArrayList<EntityLivingBase>();
            AxisAlignedBB box = AxisAlignedBB.getBoundingBox(player.posX - range, player.posY - range * 0.5D,
                    player.posZ - range, player.posX + range, player.posY + range * 0.5D, player.posZ + range);
            @SuppressWarnings("unchecked")
            List<Entity> list = world.getEntitiesWithinAABB(EntityLivingBase.class, box);
            for (int i = 0; i < list.size(); ++i) {
                EntityLivingBase living = (EntityLivingBase) list.get(i);
                if (living == player || !living.isEntityAlive()) {
                    continue;
                }
                if (player.getDistanceSqToEntity(living) > range * range) {
                    continue;
                }
                found.add(living);
            }
            Collections.sort(found, new Comparator<EntityLivingBase>() {
                @Override
                public int compare(EntityLivingBase a, EntityLivingBase b) {
                    double da = player.getDistanceSqToEntity(a);
                    double db = player.getDistanceSqToEntity(b);
                    return da < db ? -1 : (da > db ? 1 : 0);
                }
            });
            if (found.size() > max) {
                return new ArrayList<EntityLivingBase>(found.subList(0, max));
            }
            return found;
        }
    }

    /**
     * 次元斩：1.7.10 specialattack.SlashDimension。
     * 有目标 → 直接在目标身上撕开次元（AoE 2 格）；无目标 → 视线 5 格处开一个次元裂隙。
     * just（蓄力 16~18 tick）额外甩出 5 道随机方向的剑气。
     */
    static class SlashDimension extends SpecialAttackBase {
        SlashDimension() {
            super("slashdimension", "次元斩", 20);
        }

        @Override
        public void doSpacialAttack(ItemStack stack, EntityPlayer player) {
            this.cast(stack, player, false);
        }

        @Override
        public boolean isJustSpecialAttack() {
            return true;
        }

        @Override
        public void doJustSpacialAttack(ItemStack stack, EntityPlayer player) {
            this.cast(stack, player, true);
        }

        private void cast(ItemStack stack, EntityPlayer player, boolean just) {
            SAUtil.paySoul(stack, player, this.proudSoulCost(), 10);
            float damage = SAUtil.amplified(stack, just ? 1.2F : 1.0F);
            World world = player.worldObj;
            EntityLivingBase target = SAUtil.findTarget(player, 30.0D);
            if (target != null) {
                SAUtil.particles(world, EnumParticle.largeexplode, target.posX, target.posY + 1.0D, target.posZ,
                        3, 0.5D);
                SAUtil.aoe(player, target.boundingBox.copy().expand(2.0D, 0.25D, 2.0D), damage, true);
                this.spawnRift(player, target.posX, target.posY + 1.0D, target.posZ, damage);
            } else {
                Vec3 look = player.getLookVec();
                if (look == null) {
                    return;
                }
                double x = player.posX + look.xCoord * 5.0D;
                double y = player.getEyePosY() + look.yCoord * 5.0D;
                double z = player.posZ + look.zCoord * 5.0D;
                SAUtil.sound(player, "mob.endermen.portal", 0.5F, 1.0F);
                this.spawnRift(player, x, y, z, damage);
            }
            if (just) {
                Random rand = world.rand;
                for (int i = 0; i < 5; ++i) {
                    float yaw = 60.0F * (float) i + rand.nextFloat() * 60.0F - 30.0F;
                    float pitch = rand.nextFloat() * 60.0F - 30.0F;
                    com.slashblade.mite.entity.EntityDrive.spawnAt(world, player, player.posX,
                            player.posY + (double) player.getEyeHeight() - 0.2D, player.posZ,
                            yaw, pitch, damage * 0.5F, false,
                            90.0F + 120.0F * rand.nextFloat() - 60.0F, 0.5F, 8, COLOR_DIMENSION);
                }
            }
        }

        private void spawnRift(EntityPlayer player, double x, double y, double z, float damage) {
            SAUtil.particles(player.worldObj, EnumParticle.portal_nether, x, y, z, 20, 1.0D);
            SAUtil.sound(player, "mob.endermen.portal", 0.6F, 0.8F);
            // 1.7.10：EntitySlashDimension —— 黑洞球体 + 5 条旋臂 + 把周围生物吸向中心
            EntitySlashDimension.spawn(player.worldObj, player, x, y, z, damage, 20);
            org.apache.logging.log4j.LogManager.getLogger("slashblade").info("[dim] spawn at " + x + "," + y + "," + z);
        }
    }
}