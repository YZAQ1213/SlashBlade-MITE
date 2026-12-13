package com.slashblade.mite.sa;

import java.util.List;

import com.slashblade.mite.BladeSwordType;
import com.slashblade.mite.ItemBlade;
import com.slashblade.mite.entity.EntityDrive;

import net.minecraft.AxisAlignedBB;
import net.minecraft.Damage;
import net.minecraft.DamageSource;
import net.minecraft.Enchantment;
import net.minecraft.EnchantmentHelper;
import net.minecraft.Entity;
import net.minecraft.EntityLivingBase;
import net.minecraft.EntityPlayer;
import net.minecraft.EnumParticle;
import net.minecraft.ItemStack;
import net.minecraft.Vec3;
import net.minecraft.World;

/**
 * SA 通用助手：伤害/消耗/找目标/AoE/生成剑气。
 *
 * <p>1.7.10 对应 {@code ItemSlashBlade} 里的静态工具（getBaseAttackModifiers、
 * getEntityToWatch、attackTargetEntity…），这里只保留 SA 真正用到的部分。
 */
public final class SAUtil {
    private SAUtil() {
    }

    /** 技能伤害基数：刀的面板攻击力（1.7.10 的 getBaseAttackModifiers 简化版）。 */
    public static float baseDamage(ItemStack stack) {
        if (stack == null || !(stack.getItem() instanceof ItemBlade)) {
            return 1.0F;
        }
        return Math.max(1.0F, ((ItemBlade) stack.getItem()).getBladeBaseDamage());
    }

    /** 力量（power）附魔等级：1.7.10 用它放大 SA 伤害。 */
    public static int powerLevel(ItemStack stack) {
        return stack == null ? 0 : EnchantmentHelper.getEnchantmentLevel(Enchantment.power, stack);
    }

    /** 1.7.10 的伤害放大：rank >= 5 时叠加放大器，本模组用 power 等级代替。 */
    public static float amplified(ItemStack stack, float factor) {
        float damage = baseDamage(stack) * factor;
        int level = powerLevel(stack);
        if (level > 0) {
            damage += baseDamage(stack) * 0.1F * (float) level;
        }
        return Math.max(1.0F, damage);
    }

    /**
     * 1.7.10 ProudSoul.tryAdd(tag, -cost, false)：够就扣耀魂，不够就扣刀耐久（5 / 10 点）。
     *
     * @return true 表示用耀魂付掉了
     */
    public static boolean paySoul(ItemStack stack, EntityPlayer player, int cost, int fallbackDurability) {
        if (BladeSwordType.intTag(stack, BladeSwordType.KEY_PROUD_SOUL) >= cost) {
            BladeSwordType.addIntTag(stack, BladeSwordType.KEY_PROUD_SOUL, -cost);
            return true;
        }
        if (fallbackDurability > 0) {
            // MITE 没有 ItemStack.damageItem，走带伤害来源的版本（不传玩家，避免意外扣命）
            stack.tryDamageItem(DamageSource.generic, fallbackDurability, player);
        }
        return false;
    }

    /** 直接扣刀耐久（不消耗耀魂），用于没有 ProudSoul 概念的技能。 */
    public static void damageBlade(ItemStack stack, EntityPlayer player, int amount) {
        if (amount > 0) {
            stack.tryDamageItem(DamageSource.generic, amount, player);
        }
    }

    /** 1.7.10 getEntityToWatch 的简化：沿视线每 2 格探一次，返回第一个活着的生物。 */
    public static EntityLivingBase findTarget(EntityPlayer player, double range) {
        World world = player.worldObj;
        Vec3 look = player.getLookVec();
        if (look == null) {
            return null;
        }
        for (double dist = 2.0D; dist <= range; dist += 2.0D) {
            double x = player.posX + look.xCoord * dist;
            double y = player.getEyePosY() + look.yCoord * dist;
            double z = player.posZ + look.zCoord * dist;
            AxisAlignedBB box = AxisAlignedBB.getBoundingBox(x - 2.0D, y - 0.25D, z - 2.0D,
                    x + 2.0D, y + 0.25D, z + 2.0D);
            @SuppressWarnings("unchecked")
            List<Entity> list = world.getEntitiesWithinAABB(Entity.class, box);
            EntityLivingBase best = null;
            double bestDist = Double.MAX_VALUE;
            for (int i = 0; i < list.size(); ++i) {
                Entity entity = list.get(i);
                if (!(entity instanceof EntityLivingBase) || entity == player || !entity.isEntityAlive()) {
                    continue;
                }
                double d = player.getDistanceSqToEntity(entity);
                if (d < bestDist) {
                    bestDist = d;
                    best = (EntityLivingBase) entity;
                }
            }
            if (best != null) {
                return best;
            }
        }
        return null;
    }

    /** 对单个目标结算 SA 伤害（1.7.10 directMagic：直接改血，无视无敌帧）。 */
    public static void hurt(EntityPlayer player, EntityLivingBase target, float damage, boolean ignoreArmor) {
        if (target == null || !target.isEntityAlive() || damage <= 0.0F) {
            return;
        }
        target.hurtResistantTime = 0;
        if (ignoreArmor) {
            target.setHealth(target.getHealth() - damage);
        }
        target.attackEntityFrom(new Damage(DamageSource.causeIndirectMagicDamage(target, player), damage));
    }

    /** 1.7.10 的 AoE 平砍：对盒内所有生物结算一次伤害。 */
    public static int aoe(EntityPlayer player, AxisAlignedBB box, float damage, boolean ignoreArmor) {
        if (box == null) {
            return 0;
        }
        World world = player.worldObj;
        @SuppressWarnings("unchecked")
        List<Entity> list = world.getEntitiesWithinAABB(Entity.class, box);
        int hit = 0;
        for (int i = 0; i < list.size(); ++i) {
            Entity entity = list.get(i);
            if (!(entity instanceof EntityLivingBase) || entity == player || !entity.isEntityAlive()) {
                continue;
            }
            hurt(player, (EntityLivingBase) entity, damage, ignoreArmor);
            ++hit;
        }
        return hit;
    }

    public static void sound(EntityPlayer player, String name, float volume, float pitch) {
        player.worldObj.playSoundAtEntity(player, name, volume, pitch);
    }

    public static void particles(World world, EnumParticle particle, double x, double y, double z,
                                 int count, double spread) {
        for (int i = 0; i < count; ++i) {
            world.spawnParticle(particle,
                    x + (world.rand.nextDouble() - 0.5D) * spread,
                    y + (world.rand.nextDouble() - 0.5D) * spread,
                    z + (world.rand.nextDouble() - 0.5D) * spread,
                    (world.rand.nextDouble() - 0.5D) * 0.2D,
                    world.rand.nextDouble() * 0.2D,
                    (world.rand.nextDouble() - 0.5D) * 0.2D);
        }
    }

    /**
     * 定点粒子：位置和 `particles()` 一样随机撒开，但**几乎不带垂直速度**。
     *
     * <p>`particles()` 的 y 速度恒为正（0..0.2），烟花尾迹这类会持续上升的粒子
     * 放出去一两秒就飘到头顶上方了；刀镡位置的特效要用这个版本才不会跑位。
     */
    public static void particlesStill(World world, EnumParticle particle, double x, double y, double z,
                                      int count, double spread) {
        for (int i = 0; i < count; ++i) {
            world.spawnParticle(particle,
                    x + (world.rand.nextDouble() - 0.5D) * spread,
                    y + (world.rand.nextDouble() - 0.5D) * spread,
                    z + (world.rand.nextDouble() - 0.5D) * spread,
                    (world.rand.nextDouble() - 0.5D) * 0.04D,
                    (world.rand.nextDouble() - 0.5D) * 0.02D,
                    (world.rand.nextDouble() - 0.5D) * 0.04D);
        }
    }

    /** 从玩家眼睛位置朝视线方向发射一道剑气。 */
    public static EntityDrive driveFromPlayer(EntityPlayer player, float damage, boolean multiHit,
                                              float roll, float speed, int life, int color) {
        return EntityDrive.spawnAt(player.worldObj, player, player.posX,
                player.posY + (double) player.getEyeHeight() - 0.2D, player.posZ,
                player.rotationYaw, player.rotationPitch, damage, multiHit, roll, speed, life, color);
    }
}