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
 * 幻影剑（移植 1.7.10 EntityPhantomSwordBase 的投掷物部分）。
 *
 * <p>外形是细长的四角星（原版渲染器里硬编码的 10 顶点 / 16 面几何体，见
 * {@link com.slashblade.mite.client.RenderPhantomSword}），飞行时自转，命中一个目标就消失。
 * 急襲幻影剣、終焉桜等 SA 用它作为“从天而降的剑”。
 */
public class EntityPhantomSword extends EntityDrive {
    private boolean hitSomething;
    private double spin;

    public EntityPhantomSword(World world) {
        super(world);
        this.setSize(0.9F, 0.9F);
        this.noClip = true;
        this.ignoreFrustumCheck = true;
        this.yOffset = 0.45F;
        this.setEntityInvulnerable(true);
    }

    public static EntityPhantomSword spawn(World world, EntityLivingBase thrower,
                                           double x, double y, double z,
                                           double mx, double my, double mz,
                                           float damage, int color, int life, float roll) {
        EntityPhantomSword sword = new EntityPhantomSword(world);
        sword.thrower = thrower;
        sword.attackLevel = damage;
        sword.setColor(color);
        sword.setLifeTime(life);
        sword.setRoll(roll);
        sword.setLocationAndAngles(x, y, z, 0.0F, 0.0F);
        sword.motionX = mx;
        sword.motionY = my;
        sword.motionZ = mz;
        sword.aimAtMotion();
        if (thrower != null) {
            sword.alreadyHit.add(thrower);
        }
        world.spawnEntityInWorld(sword);
        return sword;
    }

    /** 从天上朝目标落下的剑（急襲幻影剣用）。 */
    public static EntityPhantomSword dropOn(World world, EntityLivingBase thrower,
                                            EntityLivingBase target, float damage, int color) {
        double dx = (world.rand.nextDouble() - 0.5D) * 1.6D;
        double dz = (world.rand.nextDouble() - 0.5D) * 1.6D;
        double x = target.posX + dx;
        double y = target.posY + 7.0D;
        double z = target.posZ + dz;
        double vx = (target.posX - x) / 14.0D;
        double vy = -0.55D;
        double vz = (target.posZ - z) / 14.0D;
        return spawn(world, thrower, x, y, z, vx, vy, vz, damage, color, 40, world.rand.nextFloat() * 360.0F);
    }

    private void aimAtMotion() {
        this.rotationYaw = (float) (Math.atan2(this.motionX, this.motionZ) * 180.0D / Math.PI);
        this.prevRotationYaw = this.rotationYaw;
        double horiz = Math.sqrt(this.motionX * this.motionX + this.motionZ * this.motionZ);
        this.rotationPitch = (float) (Math.atan2(this.motionY, horiz) * 180.0D / Math.PI);
        this.prevRotationPitch = this.rotationPitch;
    }

    @Override
    public void onUpdate() {
        this.lastTickPosX = this.posX;
        this.lastTickPosY = this.posY;
        this.lastTickPosZ = this.posZ;

        if (!this.worldObj.isRemote) {
            this.tryHit();
        }
        if (this.hitSomething) {
            this.setDead();
            return;
        }
        if (this.ticksExisted >= this.getLifeTime()) {
            this.setDead();
            return;
        }

        this.posX += this.motionX;
        this.posY += this.motionY;
        this.posZ += this.motionZ;
        this.setPosition(this.posX, this.posY, this.posZ);
        this.spin += 24.0D;

        if (this.worldObj.isRemote && this.ticksExisted % 2 == 0) {
            this.worldObj.spawnParticle(EnumParticle.crit, this.posX, this.posY, this.posZ,
                    -this.motionX * 0.4D, -this.motionY * 0.4D, -this.motionZ * 0.4D);
        }
    }

    /** 当前自转角（渲染器用）。 */
    public float getSpin() {
        return (float) (this.spin % 360.0D);
    }

    @SuppressWarnings("unchecked")
    private void tryHit() {
        AxisAlignedBB box = AxisAlignedBB.getBoundingBox(this.posX - 0.7D, this.posY - 0.7D, this.posZ - 0.7D,
                this.posX + 0.7D, this.posY + 0.7D, this.posZ + 0.7D);
        List<Entity> list = this.worldObj.getEntitiesWithinAABBExcludingEntity(this, box);
        for (int i = 0; i < list.size(); ++i) {
            Entity entity = list.get(i);
            if (!(entity instanceof EntityLivingBase) || entity == this.thrower || !entity.isEntityAlive()
                    || this.alreadyHit.contains(entity)) {
                continue;
            }
            EntityLivingBase living = (EntityLivingBase) entity;
            float damage = Math.max(1.0F, this.attackLevel);
            living.hurtResistantTime = 0;
            living.attackEntityFrom(new Damage(DamageSource.causeIndirectMagicDamage(this, this.thrower), damage));
            this.alreadyHit.add(entity);
            this.hitSomething = true;
            for (int k = 0; k < 8; ++k) {
                this.worldObj.spawnParticle(EnumParticle.crit,
                        living.posX + (this.worldObj.rand.nextDouble() - 0.5D) * (double) living.width,
                        living.posY + this.worldObj.rand.nextDouble() * (double) living.height,
                        living.posZ + (this.worldObj.rand.nextDouble() - 0.5D) * (double) living.width,
                        0.0D, 0.0D, 0.0D);
            }
            return;
        }
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        this.spin = tag.getDouble("spin");
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setDouble("spin", this.spin);
    }
}
