package com.slashblade.mite.block;

import net.minecraft.Block;
import net.minecraft.ItemStack;
import net.minecraft.NBTTagCompound;
import net.minecraft.TileEntitySkull;

/**
 * 刀挂台方块实体。继承 TileEntitySkull 是有意的：MITE 的 NetClientHandler 只对
 * MobSpawner / CommandBlock / Beacon / Skull 的 Packet132TileEntityData 做 readFromNBT，
 * 继承 Skull 复用 actionType 4 的同步通道，不必自己加包。
 */
public class TileEntityBladeStand extends TileEntitySkull {
    private static final String TAG_BLADE = "Blade";

    private ItemStack bladeStack;

    public ItemStack getBladeStack() {
        return this.bladeStack;
    }

    public void setBladeStack(ItemStack stack) {
        this.bladeStack = stack == null ? null : stack.copy();
    }

    public boolean isUpright() {
        Block block = Block.blocksList[this.worldObj.getBlockId(this.xCoord, this.yCoord, this.zCoord)];
        return block instanceof BlockBladeStand && ((BlockBladeStand) block).upright;
    }

    /** 改完内容后调用：触发方块更新，服务端会把 getDescriptionPacket 发给客户端。 */
    public void markBlockForUpdate() {
        this.worldObj.markBlockForUpdate(this.xCoord, this.yCoord, this.zCoord);
    }

    @Override
    public void readFromNBT(NBTTagCompound nbt) {
        super.readFromNBT(nbt);
        this.bladeStack = null;
        if (nbt.hasKey(TAG_BLADE)) {
            this.bladeStack = ItemStack.loadItemStackFromNBT(nbt.getCompoundTag(TAG_BLADE));
        }
    }

    @Override
    public void writeToNBT(NBTTagCompound nbt) {
        super.writeToNBT(nbt);
        if (this.bladeStack != null) {
            NBTTagCompound tag = new NBTTagCompound();
            this.bladeStack.writeToNBT(tag);
            nbt.setTag(TAG_BLADE, tag);
        }
    }
}
