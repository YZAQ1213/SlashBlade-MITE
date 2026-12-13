package com.slashblade.mite.entity;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.AxisAlignedBB;
import net.minecraft.Block;
import net.minecraft.Damage;
import net.minecraft.DamageSource;
import net.minecraft.Entity;
import net.minecraft.EntityLiving;
import net.minecraft.EntityLivingBase;
import net.minecraft.IAnimals;
import net.minecraft.NBTTagCompound;
import net.minecraft.World;

/**
 * 剑气（移植 1.7.10 mods.flammpfeil.slashblade.EntityDrive）。
 *
 * 选择继承 EntityLiving 的原因：MITE 的 EntityTrackerEntry 只为 EntityLiving 走
 * Packet24MobSpawn（type 是 short），普通 Entity 会落到 Packet23VehicleSpawn（byte type）
 * 且在客户端按 type 分派，自定义实体拿不到构造分支。再实现 IAnimals 让 EntityTracker
 * 的 instanceof 链把它按 80 格 / 3 tick 跟踪。
 */
public class EntityDrive extends EntityLiving implements IAnimals {
    private static final int DW_MULTI_HIT = 20;
    private static final int DW_ROLL = 21;
    private static final int DW_LIFE = 22;
    private static final int DW_DIMENSION = 23;
    private static final int DW_COLOR = 24;

    protected Entity thrower;
    protected float attackLevel = 1.0F;
    protected final List<Entity> alreadyHit = new ArrayList<Entity>();

    public EntityDrive(World world) {
        super(world);
        this.setSize(1.0F, 2.0F);
        this.noClip = true;
        this.ignoreFrustumCheck = true;
        this.yOffset = 0.5F;
        this.setEntityInvulnerable(true);
    }

    public static EntityDrive spawn(World world, EntityLivingBase thrower, float damage,
                                   boolean multiHit, float roll, float speed, int life) {
        EntityDrive drive = new EntityDrive(world);
        drive.thrower = thrower;
        drive.attackLevel = damage;
        drive.setMultiHit(multiHit);
        drive.setRoll(roll);
        drive.setLifeTime(life);
        double eyeY = thrower.posY + (double) thrower.getEyeHeight() - 0.2D;
        drive.setLocationAndAngles(thrower.posX, eyeY, thrower.posZ, thrower.rotationYaw, thrower.rotationPitch);
        drive.setDriveVector(speed);
        drive.setPosition(drive.posX + drive.motionX, drive.posY + drive.motionY, drive.posZ + drive.motionZ);
        drive.alreadyHit.add(thrower);
        world.spawnEntityInWorld(drive);
        return drive;
    }

    /**
     * 从任意位置、任意朝向生成一道剑气（SA 用：円刃的环形、衰破的天降、次元裂隙等）。
     */
    public static EntityDrive spawnAt(World world, EntityLivingBase thrower,
                                      double x, double y, double z,
                                      float yaw, float pitch, float damage,
                                      boolean multiHit, float roll, float speed, int life, int color) {
        EntityDrive drive = new EntityDrive(world);
        drive.thrower = thrower;
        drive.attackLevel = damage;
        drive.setMultiHit(multiHit);
        drive.setRoll(roll);
        drive.setLifeTime(life);
        drive.setColor(color);
        drive.setLocationAndAngles(x, y, z, yaw, pitch);
        drive.setDriveVector(speed);
        if (speed != 0.0F) {
            drive.setPosition(drive.posX + drive.motionX, drive.posY + drive.motionY, drive.posZ + drive.motionZ);
        }
        if (thrower != null) {
            drive.alreadyHit.add(thrower);
        }
        world.spawnEntityInWorld(drive);
        return drive;
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        this.dataWatcher.addObject(DW_MULTI_HIT, Byte.valueOf((byte) 1));
        this.dataWatcher.addObject(DW_ROLL, Float.valueOf(90.0F));
        this.dataWatcher.addObject(DW_LIFE, Integer.valueOf(20));
        this.dataWatcher.addObject(DW_DIMENSION, Byte.valueOf((byte) 0));
        this.dataWatcher.addObject(DW_COLOR, Integer.valueOf(0x3333FF));
    }

    public void setDriveVector(float speed) {
        float rad = (float) Math.PI / 180.0F;
        float yawRad = this.rotationYaw * rad;
        float pitchRad = this.rotationPitch * rad;
        this.motionX = -Math.sin(yawRad) * Math.cos(pitchRad) * (double) speed;
        this.motionY = -Math.sin(pitchRad) * (double) speed;
        this.motionZ = Math.cos(yawRad) * Math.cos(pitchRad) * (double) speed;
        this.prevRotationYaw = this.rotationYaw = (float) (Math.atan2(this.motionX, this.motionZ) * 180.0D / Math.PI);
        this.prevRotationPitch = this.rotationPitch = (float) (Math.atan2(this.motionY,
                Math.sqrt(this.motionX * this.motionX + this.motionZ * this.motionZ)) * 180.0D / Math.PI);
    }

    public boolean isMultiHit() {
        return this.dataWatcher.getWatchableObjectByte(DW_MULTI_HIT) != 0;
    }

    public void setMultiHit(boolean value) {
        this.dataWatcher.updateObject(DW_MULTI_HIT, Byte.valueOf((byte) (value ? 1 : 0)));
    }

    public float getRoll() {
        return this.dataWatcher.getWatchableObjectFloat(DW_ROLL);
    }

    public void setRoll(float value) {
        this.dataWatcher.updateObject(DW_ROLL, Float.valueOf(value));
    }

    public int getLifeTime() {
        return this.dataWatcher.getWatchableObjectInt(DW_LIFE);
    }

    public void setLifeTime(int value) {
        this.dataWatcher.updateObject(DW_LIFE, Integer.valueOf(value));
    }

    public boolean isSlashDimension() {
        return this.dataWatcher.getWatchableObjectByte(DW_DIMENSION) != 0;
    }

    public void setSlashDimension(boolean value) {
        this.dataWatcher.updateObject(DW_DIMENSION, Byte.valueOf((byte) (value ? 1 : 0)));
    }

    public int getColor() {
        return this.dataWatcher.getWatchableObjectInt(DW_COLOR);
    }

    public void setColor(int rgb) {
        this.dataWatcher.updateObject(DW_COLOR, Integer.valueOf(rgb));
    }

    @Override
    public void onUpdate() {
        this.lastTickPosX = this.posX;
        this.lastTickPosY = this.posY;
        this.lastTickPosZ = this.posZ;
        if (!this.worldObj.isRemote) {
            this.tryHitEntities();
        }
        if (this.ticksExisted >= this.getLifeTime()) {
            this.alreadyHit.clear();
            this.setDead();
            return;
        }
        int bx = (int) Math.floor(this.posX);
        int by = (int) Math.floor(this.posY);
        int bz = (int) Math.floor(this.posZ);
        Block block = this.worldObj.getBlock(bx, by, bz);
        if (block != null && block.blockID != 0 && block.getCollisionBounds(this.worldObj, bx, by, bz, this) != null) {
            this.setDead();
            return;
        }
        this.motionX *= 1.05D;
        this.motionY *= 1.05D;
        this.motionZ *= 1.05D;
        this.posX += this.motionX;
        this.posY += this.motionY;
        this.posZ += this.motionZ;
        this.setPosition(this.posX, this.posY, this.posZ);
    }

    @SuppressWarnings("unchecked")
    private void tryHitEntities() {
        // 1.7.10：多段剑气每 2 tick 结算一次；单段剑气整道只结算一次（第一 tick 全记入 alreadyHit）。
        if (this.isMultiHit() && this.ticksExisted % 2 != 0) {
            return;
        }
        AxisAlignedBB box = AxisAlignedBB.getBoundingBox(this.posX - 1.5D, this.posY - 0.5D, this.posZ - 1.5D,
                this.posX + 1.5D, this.posY + 2.5D, this.posZ + 1.5D);
        List<Entity> list = this.worldObj.getEntitiesWithinAABBExcludingEntity(this.thrower, box);
        for (int i = 0; i < list.size(); ++i) {
            Entity entity = list.get(i);
            if (entity == this || entity == this.thrower || !(entity instanceof EntityLivingBase)) {
                if (!this.isMultiHit()) {
                    this.alreadyHit.add(entity);
                }
                continue;
            }
            if (!entity.isEntityAlive() || this.alreadyHit.contains(entity)) {
                continue;
            }
            EntityLivingBase living = (EntityLivingBase) entity;
            float damage = Math.max(1.0F, this.attackLevel);
            living.hurtResistantTime = 0;
            if (this.isSlashDimension()) {
                living.setHealth(living.getHealth() - damage);
            }
            living.attackEntityFrom(new Damage(this.damageSource(), damage));
            if (!this.isMultiHit()) {
                this.alreadyHit.add(entity);
            }
        }
    }

    private DamageSource damageSource() {
        Entity responsible = this.thrower == null ? this : this.thrower;
        return DamageSource.causeIndirectMagicDamage(this, responsible);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        this.setMultiHit(tag.getBoolean("multiHit"));
        this.setRoll(tag.getFloat("roll"));
        this.setLifeTime(tag.getInteger("life"));
        this.setSlashDimension(tag.getBoolean("dimension"));
        this.setColor(tag.getInteger("color"));
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        tag.setBoolean("multiHit", this.isMultiHit());
        tag.setFloat("roll", this.getRoll());
        tag.setInteger("life", this.getLifeTime());
        tag.setBoolean("dimension", this.isSlashDimension());
        tag.setInteger("color", this.getColor());
    }

    @Override
    public boolean canBeCollidedWith() {
        return false;
    }

    /**
     * 剑气是纯特效体：玩家挥砍、荆棘反伤、怪物都不该作用在它身上。
     * MITE 的签名是 attackEntityFrom(Damage) → EntityDamageResult；返回空结果即可，
     * 同时挡掉父类"not meant to be called on client"的报错。
     */
    @Override
    public net.minecraft.EntityDamageResult attackEntityFrom(net.minecraft.Damage damage) {
        return new net.minecraft.EntityDamageResult(this);
    }

    @Override
    public boolean canBePushed() {
        return false;
    }

    /* ---- EntityLivingBase 抽象项：剑气不需要装备/护甲 ---- */

    @Override
    public net.minecraft.ItemStack[] getWornItems() {
        return new net.minecraft.ItemStack[0];
    }

    @Override
    public boolean isWearing(net.minecraft.ItemStack stack) {
        return false;
    }

    @Override
    public boolean setWornItem(int index, net.minecraft.ItemStack stack) {
        return false;
    }

    @Override
    public void setHeldItemStack(net.minecraft.ItemStack stack) {
    }

    @Override
    public net.minecraft.ItemStack getHeldItemStack() {
        return null;
    }

    @Override
    public net.minecraft.ItemStack getCurrentItemOrArmor(int index) {
        return null;
    }

    @Override
    public void setCurrentItemOrArmor(int index, net.minecraft.ItemStack stack) {
    }

    @Override
    public net.minecraft.ItemStack[] getLastActiveItems() {
        return new net.minecraft.ItemStack[0];
    }
}