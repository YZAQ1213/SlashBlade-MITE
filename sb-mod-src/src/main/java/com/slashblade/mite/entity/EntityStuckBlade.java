package com.slashblade.mite.entity;

import com.slashblade.mite.ItemBlade;
import com.slashblade.mite.SlashBladeMiteMod;

import net.minecraft.EntityLiving;
import net.minecraft.EntityPlayer;
import net.minecraft.IAnimals;
import net.minecraft.Item;
import net.minecraft.ItemStack;
import net.minecraft.NBTTagCompound;
import net.minecraft.World;

/**
 * 掉在地上的拔刀剑（移植 1.7.10 mods.flammpfeil.slashblade.entity.EntityBladeStand 的 Naked 形态）。
 *
 * 1.7.10 里拔刀剑丢出后不会留在原版物品形态，而是由 ItemSlashBlade.onEntityItemUpdate 换成
 * EntityBladeStand（刀插在地上、鞘横在刀前），右键取走。这里用同样的做法：EntityItem 第一 tick
 * 就换成这个实体。
 *
 * 选择继承 EntityLiving 的原因与剑气一致：MITE 的 EntityTrackerEntry 只为 EntityLiving 走
 * Packet24MobSpawn（type 是 short），普通 Entity 落到 Packet23VehicleSpawn（byte type）后
 * 客户端拿不到构造分支。实现 IAnimals 让跟踪半径按动物算。
 */
public class EntityStuckBlade extends EntityLiving implements IAnimals {
    private static final int DW_ITEM_ID = 20;
    private static final String NBT_BLADE = "Blade";

    /** 服务端真实物品（带完整 NBT）；客户端只靠 dataWatcher 里的 itemID 画模型。 */
    private ItemStack bladeStack;
    /** 插地后的固定朝向，避免被击退/水流带着转。 */
    private float stuckYaw;

    public EntityStuckBlade(World world) {
        super(world);
        this.setSize(0.7F, 1.8F);
        this.ignoreFrustumCheck = true;
        this.preventEntitySpawning = true;
        this.setEntityInvulnerable(true);
        this.yOffset = 0.0F;
    }

    public static EntityStuckBlade spawn(World world, double x, double y, double z, ItemStack stack) {
        return spawn(world, x, y, z, stack, (float) (world.rand.nextDouble() * 360.0D - 180.0D));
    }

    public static EntityStuckBlade spawn(World world, double x, double y, double z, ItemStack stack, float yaw) {
        EntityStuckBlade blade = new EntityStuckBlade(world);
        blade.setBladeStack(stack);
        blade.stuckYaw = yaw;
        blade.setLocationAndAngles(x, y, z, yaw, 0.0F);
        world.spawnEntityInWorld(blade);
        return blade;
    }

    /** 让 Waila / 原版实体提示显示刀的名字，而不是 entity.slashblade:stuck_blade.name。 */
    @Override
    public String getEntityName() {
        if (this.bladeStack != null) {
            return this.bladeStack.getDisplayName();
        }
        ItemBlade item = this.getBladeItem();
        if (item != null) {
            return item.getItemDisplayName(new ItemStack(item, 1, 0));
        }
        return "\u62d4\u5200\u5251";
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        this.dataWatcher.addObject(DW_ITEM_ID, Integer.valueOf(0));
    }

    public ItemStack getBladeStack() {
        return this.bladeStack;
    }

    public void setBladeStack(ItemStack stack) {
        this.bladeStack = stack == null ? null : stack.copy();
        this.dataWatcher.updateObject(DW_ITEM_ID,
                Integer.valueOf(this.bladeStack == null ? 0 : this.bladeStack.itemID));
    }

    /** 客户端渲染用：按同步过来的 itemID 找回 ItemBlade。 */
    public ItemBlade getBladeItem() {
        int id = this.dataWatcher.getWatchableObjectInt(DW_ITEM_ID);
        if (id <= 0 || id >= Item.itemsList.length) {
            return null;
        }
        Item item = Item.itemsList[id];
        return item instanceof ItemBlade ? (ItemBlade) item : null;
    }

    @Override
    public void onUpdate() {
        this.lastTickPosX = this.posX;
        this.lastTickPosY = this.posY;
        this.lastTickPosZ = this.posZ;
        super.onUpdate();
        // 朝向固定：插在地上的刀不会跟着水流/击退转
        this.prevRotationYaw = this.rotationYaw = this.stuckYaw;
        this.prevRotationPitch = this.rotationPitch = 0.0F;
        if (this.onGround) {
            this.motionX = 0.0D;
            this.motionZ = 0.0D;
        }
    }

    /**
     * 右键取走（1.7.10 的 interactFirst）。背包放不下时保持原状，避免“丢出来又变成插地刀”的循环。
     */
    @Override
    public boolean onEntityRightClicked(EntityPlayer player, ItemStack item_stack) {
        if (this.worldObj.isRemote) {
            // 客户端实体只有 dataWatcher 里的 itemID，bladeStack 是 null；这里必须按 itemID 判定，
            // 否则返回 false 会让 EntityPlayer 认为“不能交互”，从而根本不发 Packet81RightClick。
            return this.dataWatcher.getWatchableObjectInt(DW_ITEM_ID) > 0;
        }
        if (this.bladeStack == null) {
            return false;
        }
        if (player.isSneaking()) {
            return false;
        }
        if (!player.inventory.addItemStackToInventory(this.bladeStack.copy())) {
            return false;
        }
        SlashBladeMiteMod.LOGGER.info("[slashblade] 拾取插地刀 {} （x={} y={} z={}）",
                this.bladeStack.getDisplayName(),
                Double.valueOf(this.posX), Double.valueOf(this.posY), Double.valueOf(this.posZ));
        this.bladeStack = null;
        this.worldObj.playSoundAtEntity(player, "random.pop", 0.2F,
                ((this.rand.nextFloat() - this.rand.nextFloat()) * 0.7F + 1.0F) * 2.0F);
        this.setDead();
        return true;
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        if (tag.hasKey(NBT_BLADE)) {
            this.setBladeStack(ItemStack.loadItemStackFromNBT(tag.getCompoundTag(NBT_BLADE)));
        }
        this.stuckYaw = this.rotationYaw;
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        if (this.bladeStack != null) {
            NBTTagCompound bladeTag = new NBTTagCompound();
            this.bladeStack.writeToNBT(bladeTag);
            tag.setCompoundTag(NBT_BLADE, bladeTag);
        }
    }

    @Override
    public boolean canBeCollidedWith() {
        return true;
    }

    @Override
    public boolean canBePushed() {
        return false;
    }

    /** 插地的刀不受任何伤害（玩家挥砍、爆炸、荆棘都不该把它打掉）。 */
    @Override
    public net.minecraft.EntityDamageResult attackEntityFrom(net.minecraft.Damage damage) {
        return new net.minecraft.EntityDamageResult(this);
    }

    /* ---- EntityLivingBase 抽象项 ---- */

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
