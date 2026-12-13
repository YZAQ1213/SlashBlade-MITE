package com.slashblade.mite.entity;

import java.util.List;

import net.minecraft.AxisAlignedBB;
import net.minecraft.Damage;
import net.minecraft.DamageSource;
import net.minecraft.Entity;
import net.minecraft.EntityLivingBase;
import net.minecraft.EnumParticle;
import net.minecraft.NBTTagCompound;
import net.minecraft.World;

/**
 * 次元斩的“黑洞”（移植 1.7.10 mods.flammpfeil.slashblade.entity.EntitySlashDimension）。
 *
 * <p>原版行为：在原地撕开一个 4x4 的次元裂隙，4 格内所有生物每 2 tick 被结算一次
 * 无视护甲的魔法伤害，同时朝裂隙中心被吸过去（命中后上抬 0.5），10 tick 后消失。
 * 渲染由 {@link com.slashblade.mite.client.RenderSlashDimension} 负责（slashdim.obj 的
 * base + wind 两层，反向减法混合）。
 */
public class EntitySlashDimension extends EntityDrive {
    /** 吸引半径：原版的伤害盒是 4x4，这里吸引范围稍大一点才看得出来。 */
    private static final double PULL_RANGE = 6.0D;

    public EntitySlashDimension(World world) {
        super(world);
        this.setSize(4.0F, 4.0F);
        this.noClip = true;
        this.ignoreFrustumCheck = true;
        this.yOffset = 0.0F;
        this.setEntityInvulnerable(true);
    }

    public static EntitySlashDimension spawn(World world, EntityLivingBase thrower,
                                             double x, double y, double z, float damage, int life) {
        EntitySlashDimension dim = new EntitySlashDimension(world);
        dim.thrower = thrower;
        dim.attackLevel = damage;
        dim.setLifeTime(life);
        dim.setColor(0x5555FF);
        dim.setLocationAndAngles(x, y, z, 0.0F, 0.0F);
        if (thrower != null) {
            dim.alreadyHit.add(thrower);
        }
        world.spawnEntityInWorld(dim);
        return dim;
    }

    @Override
    public void onUpdate() {
        this.lastTickPosX = this.posX;
        this.lastTickPosY = this.posY;
        this.lastTickPosZ = this.posZ;

        if (this.worldObj.isRemote) {
            // 客户端只负责氛围粒子：黑洞外缘不断有东西被“吸”进去
            if (this.ticksExisted % 2 == 0) {
                for (int i = 0; i < 4; ++i) {
                    double a = this.worldObj.rand.nextDouble() * Math.PI * 2.0D;
                    double r = 2.0D + this.worldObj.rand.nextDouble() * 2.0D;
                    this.worldObj.spawnParticle(EnumParticle.portal_nether,
                            this.posX + Math.cos(a) * r, this.posY + (this.worldObj.rand.nextDouble() - 0.5D) * 3.0D,
                            this.posZ + Math.sin(a) * r,
                            -Math.cos(a) * 0.15D, 0.02D, -Math.sin(a) * 0.15D);
                }
            }
        } else {
            this.pullNearby();
            if (this.ticksExisted % 2 == 0) {
                this.tryHitEntities();
            }
        }

        if (this.ticksExisted >= this.getLifeTime()) {
            this.alreadyHit.clear();
            this.setDead();
        }
    }

    /** 吸引效果：半径内的生物被拉向裂隙中心（越近越强），原版只做零点速度+上抬，这里补上吸力。 */
    @SuppressWarnings("unchecked")
    private void pullNearby() {
        AxisAlignedBB box = AxisAlignedBB.getBoundingBox(this.posX - PULL_RANGE, this.posY - 2.0D, this.posZ - PULL_RANGE,
                this.posX + PULL_RANGE, this.posY + 4.0D, this.posZ + PULL_RANGE);
        List<Entity> list = this.worldObj.getEntitiesWithinAABBExcludingEntity(this, box);
        for (int i = 0; i < list.size(); ++i) {
            Entity entity = list.get(i);
            if (!(entity instanceof EntityLivingBase) || entity == this.thrower || !entity.isEntityAlive()) {
                continue;
            }
            if (entity == this.thrower) {
                continue;
            }
            double dx = this.posX - entity.posX;
            double dy = this.posY + 1.5D - (entity.posY + (double) entity.height * 0.5D);
            double dz = this.posZ - entity.posZ;
            double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (dist < 0.35D) {
                continue;
            }
            double strength = 0.16D * (1.0D - Math.min(1.0D, dist / PULL_RANGE));
            entity.motionX += dx / dist * strength;
            entity.motionY += dy / dist * strength * 0.6D;
            entity.motionZ += dz / dist * strength;
        }
    }

    /** 4x4x4 内每 2 tick 结算一次：直接改血（无视护甲/无敌帧），命中后上抬 0.5。 */
    @SuppressWarnings("unchecked")
    private void tryHitEntities() {
        AxisAlignedBB box = AxisAlignedBB.getBoundingBox(this.posX - 2.0D, this.posY - 0.5D, this.posZ - 2.0D,
                this.posX + 2.0D, this.posY + 3.5D, this.posZ + 2.0D);
        List<Entity> list = this.worldObj.getEntitiesWithinAABBExcludingEntity(this.thrower, box);
        float damage = Math.max(1.0F, this.attackLevel);
        for (int i = 0; i < list.size(); ++i) {
            Entity entity = list.get(i);
            if (entity == this || entity == this.thrower || !(entity instanceof EntityLivingBase)) {
                continue;
            }
            EntityLivingBase living = (EntityLivingBase) entity;
            if (!living.isEntityAlive()) {
                continue;
            }
            living.hurtResistantTime = 0;
            living.setHealth(Math.max(1.0F, living.getHealth() - damage));
            living.attackEntityFrom(new Damage(DamageSource.causeIndirectMagicDamage(this, this.thrower), damage));
            if (this.ticksExisted > 3) {
                living.addVelocity(0.0D, 0.35D, 0.0D);
            }
        }
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
    }
}
