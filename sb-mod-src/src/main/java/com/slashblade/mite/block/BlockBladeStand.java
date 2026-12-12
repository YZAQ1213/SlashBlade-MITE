package com.slashblade.mite.block;

import com.slashblade.mite.BladeSoul;
import com.slashblade.mite.BladeSwordType;
import com.slashblade.mite.ItemBlade;
import com.slashblade.mite.SlashBladeMiteMod;
import com.slashblade.mite.SlashBladeRegistry;
import com.slashblade.mite.sa.SpecialAttacks;

import net.minecraft.Block;
import net.minecraft.BlockConstants;
import net.minecraft.EntityItem;
import net.minecraft.EntityPlayer;
import net.minecraft.EnumFace;
import net.minecraft.ITileEntityProvider;
import net.minecraft.ItemStack;
import net.minecraft.Material;
import net.minecraft.TileEntity;
import net.minecraft.World;

/**
 * 刀挂台方块（横置 / 竖置两种）。方块本身不画任何面（getRenderType() == -1），
 * 全部交给 {@link com.slashblade.mite.client.BladeStandRenderer}。
 */
public class BlockBladeStand extends Block implements ITileEntityProvider {
    /** true = 竖置（1.5 格高），false = 横置（半格高）。 */
    public final boolean upright;
    private final String itemIconName;

    public BlockBladeStand(int blockID, boolean upright, String itemIconName) {
        super(blockID, Material.wood, new BlockConstants().setNotAlwaysLegal().setNeverConnectsWithFence());
        this.upright = upright;
        this.itemIconName = itemIconName;
        this.setStepSound(Block.soundWoodFootstep);
        this.setHardness(1.0F);
        this.setResistance(3.0F);
        this.setMaxStackSize(1);
        this.setBlockBoundsForAllThreads(0.0, 0.0, 0.0, 1.0, upright ? 1.0 : 0.5, 1.0);
    }

    @Override
    public int getRenderType() {
        return -1;
    }

    @Override
    public boolean isStandardFormCube(boolean[] is_standard_form_cube, int metadata) {
        return false;
    }

    @Override
    public void registerIcons(net.minecraft.IconRegister iconRegister) {
        // 方块面不渲染，不需要方块图集图标。
    }

    @Override
    public String getItemIconName() {
        return itemIconName;
    }

    @Override
    public TileEntity createNewTileEntity(World world) {
        return new TileEntityBladeStand();
    }

    private TileEntityBladeStand getStandTE(World world, int x, int y, int z) {
        TileEntity te = world.getBlockTileEntity(x, y, z);
        return te instanceof TileEntityBladeStand ? (TileEntityBladeStand) te : null;
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player, EnumFace face,
                                    float offset_x, float offset_y, float offset_z) {
        TileEntityBladeStand stand = this.getStandTE(world, x, y, z);
        if (stand == null || player == null) {
            return false;
        }
        if (world.isRemote) {
            return true;
        }
        ItemStack held = player.getHeldItemStack();
        ItemStack stored = stand.getBladeStack();

        // 手持「技能宝珠」（带 SA 标记的耀魂宝珠）：把台上的刀的 SA 改成这颗珠子记录的技能
        // （1.7.10 是拿宝珠左键刀挂台，这里统一成右键）。
        if (held != null && held.getItem() == SlashBladeRegistry.sphereBladeSoul
                && SpecialAttacks.idOf(held) >= 0) {
            if (stored == null) {
                return true;
            }
            int saId = SpecialAttacks.idOf(held);
            ItemStack blade = stored.copy();
            SpecialAttacks.setId(blade, saId);
            stand.setBladeStack(blade);
            stand.markBlockForUpdate();
            if (held.stackSize > 1) {
                held.stackSize -= 1;
            } else {
                player.setHeldItemStack(null);
            }
            world.playSoundAtEntity(player, "random.orb", 0.6F, 1.4F);
            SlashBladeMiteMod.LOGGER.info("[slashblade] 技能宝珠写入 SA={} ({})", saId, SpecialAttacks.nameOf(saId));
            return true;
        }

        // 手持耀魂：喂给台上的刀。无附魔耀魂补 ProudSoul，带附魔耀魂把附魔转进刀里
        // （1.7.10 ItemSWaeponMaterial.onLeftClickEntity :346-409 的等价物）。
        if (held != null && BladeSoul.isSoul(held)) {
            if (stored == null) {
                return true;
            }
            ItemStack blade = stored.copy();
            int enchanted = held.isItemEnchanted() ? BladeSoul.transferEnchantments(blade, held) : 0;
            int gained = 0;
            if (enchanted == 0) {
                gained = BladeSoul.valueOf(held);
                BladeSwordType.addIntTag(blade, BladeSwordType.KEY_PROUD_SOUL, gained);
            }
            stand.setBladeStack(blade);
            stand.markBlockForUpdate();
            if (held.stackSize > 1) {
                held.stackSize -= 1;
            } else {
                player.setHeldItemStack(null);
            }
            world.playSoundAtEntity(player, "random.orb", 0.6F, 1.0F);
            if (System.getProperty("slashblade.debug.soul") != null) {
                SlashBladeMiteMod.LOGGER.info("[slashblade] DEBUG 耀魂喂刀：附魔提升={} ProudSoul+{} 合计={}", enchanted,
                        gained, BladeSwordType.intTag(blade, BladeSwordType.KEY_PROUD_SOUL));
            }
            return true;
        }

        // 空手 / 副手状态：把刀取下来
        if (held == null || !(held.getItem() instanceof ItemBlade)) {
            if (stored == null) {
                return true;
            }
            ItemStack out = stored.copy();
            stand.setBladeStack(null);
            stand.markBlockForUpdate();
            if (!player.inventory.addItemStackToInventory(out)) {
                player.dropPlayerItem(out);
            }
            return true;
        }

        ItemBlade heldBlade = (ItemBlade) held.getItem();
        ItemStack inserted = held.copy();
        inserted.stackSize = 1;

        // 手上拿刀：放入；如果原来有刀则换下来
        // 注意：创造模式也照样消耗手里那把，否则"放入不扣、取下又给一把"会无限复制。
        stand.setBladeStack(inserted);
        stand.markBlockForUpdate();
        if (held.stackSize > 1) {
            held.stackSize -= 1;
        } else {
            player.setHeldItemStack(null);
        }
        if (stored != null) {
            ItemStack out = stored.copy();
            if (!player.inventory.addItemStackToInventory(out)) {
                player.dropPlayerItem(out);
            }
        }
        SlashBladeMiteMod.LOGGER.debug("[slashblade] 刀挂台放入 {}", heldBlade.getBladeVisualName());
        return true;
    }

    @Override
    public void breakBlock(World world, int x, int y, int z, int blockID, int metadata) {
        TileEntityBladeStand stand = this.getStandTE(world, x, y, z);
        if (stand != null && stand.getBladeStack() != null) {
            ItemStack out = stand.getBladeStack().copy();
            EntityItem item = new EntityItem(world, x + 0.5D, y + 0.5D, z + 0.5D, out);
            world.spawnEntityInWorld(item);
            stand.setBladeStack(null);
        }
        super.breakBlock(world, x, y, z, blockID, metadata);
    }
}
