package com.slashblade.mite;

import net.minecraft.Block;
import net.minecraft.Entity;
import net.minecraft.EntityDragon;
import net.minecraft.EntityItem;
import net.minecraft.EntityLiving;
import net.minecraft.EntityLivingBase;
import net.minecraft.EntityZombie;
import net.minecraft.ItemStack;
import net.minecraft.MathHelper;
import net.minecraft.World;

import java.util.Random;

/**
 * 战利品表：让刀“从世界里的怪物身上来”，而不是全部靠合成。
 *
 * <ul>
 *   <li>普通僵尸生成时有机会手持「锈刀」(5%) / 「折断的锈刀」(3%)，被击败后 50% 掉落手上那把。</li>
 *   <li>暮色迷宫牛头人（EntityTFMinotaur）10% 掉落「夜叉」。</li>
 *   <li>米诺陶（EntityTFMinoshroom，牛头人 boss）固定掉落「「夜叉」鬼哭」。</li>
 *   <li>九头蛇（EntityTFHydra）死亡时在死亡位置出现「大蛇鄂门」。</li>
 *   <li>末影龙死亡、末地传送门建好后，在龙蛋正上方出现「折断的阎魔刀」。</li>
 * </ul>
 *
 * 暮色森林的类不参与编译（mod 可能不装），所以全部按类名字符串判断。
 */
public final class BladeLoot {
    /** 普通僵尸生成时手持「锈刀」的概率。 */
    public static final float ZOMBIE_SABIGATANA_CHANCE = 0.05F;
    /** 普通僵尸生成时手持「折断的锈刀」的概率。 */
    public static final float ZOMBIE_BROKEN_CHANCE = 0.03F;
    /** 僵尸被击败后，手上那把刀掉落的概率。 */
    public static final float ZOMBIE_DROP_CHANCE = 0.5F;
    /** 迷宫牛头人掉落「夜叉」的概率。 */
    public static final float MINOTAUR_YASHA_CHANCE = 0.10F;

    private static final String TF_MINOTAUR = "twilightforest.entity.EntityTFMinotaur";
    private static final String TF_MINOSHROOM = "twilightforest.entity.boss.EntityTFMinoshroom";
    private static final String TF_HYDRA = "twilightforest.entity.boss.EntityTFHydra";
    private static final String MC_DRAGON = "net.minecraft.EntityDragon";

    private BladeLoot() {
    }

    /** 僵尸生成时调用（EntityZombie#addRandomEquipment 末尾）。 */
    public static void equipZombie(EntityZombie zombie) {
        if (zombie == null || zombie.worldObj == null || zombie.worldObj.isRemote) {
            return;
        }
        ItemBlade[] blades = SlashBladeRegistry.BLADES;
        if (blades == null) {
            return;
        }
        Random rand = zombie.worldObj.rand;
        float roll = rand.nextFloat();
        ItemBlade blade = null;
        if (roll < ZOMBIE_SABIGATANA_CHANCE) {
            blade = blades[8];   // 锈刀
        } else if (roll < ZOMBIE_SABIGATANA_CHANCE + ZOMBIE_BROKEN_CHANCE) {
            blade = blades[10];  // 折断的锈刀
        }
        if (blade == null) {
            return;
        }
        zombie.setCurrentItemOrArmor(0, new ItemStack(blade, 1));
        // 掉落改成我们自己控制的 50%，这里把原版装备掉落关掉，避免掉两把
        zombie.setEquipmentDropChance(0, 0.0F);
        SlashBladeMiteMod.LOGGER.info("[loot] 僵尸生成时手持 {}",
                blade.getUnlocalizedName());
    }

    /**
     * 实体真正被移除时调用（Entity#setDead 头部）。
     * 只有“血量已经归零”的移除才算死亡，切区块/despawn 的移除不参与掉落。
     */
    public static void onEntityRemoved(Entity entity) {
        if (!(entity instanceof EntityLivingBase)) {
            return;
        }
        EntityLivingBase living = (EntityLivingBase) entity;
        World world = living.worldObj;
        if (world == null || world.isRemote || living.isDead) {
            return;
        }
        if (living.getHealth() > 0.0F) {
            return; // 不是被打死的（切区块 / despawn）
        }
        String cls = living.getClass().getName();
        if (MC_DRAGON.equals(cls)) {
            // 末影龙要等传送门/龙蛋建好，由 dropYamatoAboveEgg 处理
            return;
        }
        ItemBlade[] blades = SlashBladeRegistry.BLADES;
        if (blades == null) {
            return;
        }
        if (TF_MINOSHROOM.equals(cls)) {
            drop(living, blades[21], 1.0F);       // 「夜叉」鬼哭（固定）
        } else if (TF_MINOTAUR.equals(cls)) {
            if (world.rand.nextFloat() < MINOTAUR_YASHA_CHANCE) {
                drop(living, blades[20], 1.0F);   // 夜叉
            }
        } else if (TF_HYDRA.equals(cls)) {
            drop(living, blades[23], 1.0F);       // 大蛇鄂门（死亡位置）
        } else if (living instanceof EntityZombie) {
            dropZombieBlade((EntityZombie) living);
        }
    }

    private static void dropZombieBlade(EntityZombie zombie) {
        ItemStack held = zombie.getCurrentItemOrArmor(0);
        if (held == null || !(held.getItem() instanceof ItemBlade)) {
            return;
        }
        ItemBlade blade = (ItemBlade) held.getItem();
        ItemBlade[] blades = SlashBladeRegistry.BLADES;
        if (blades == null || (blade != blades[8] && blade != blades[10])) {
            return;
        }
        if (zombie.worldObj.rand.nextFloat() < ZOMBIE_DROP_CHANCE) {
            drop(zombie, blade, 0.5F);
        }
    }

    private static void drop(EntityLivingBase living, ItemBlade blade, float offsetY) {
        if (blade == null) {
            return;
        }
        living.dropItemStack(new ItemStack(blade, 1), offsetY);
        SlashBladeMiteMod.LOGGER.info("[loot] {} 掉落 {}",
                living.getClass().getSimpleName(), blade.getUnlocalizedName());
    }

    /**
     * 末影龙死后：龙蛋在 createEnderPortal 里放在 (floor(posX), y+4, floor(posZ))，
     * 这里从龙的位置所在列自上而下找龙蛋，把「折断的阎魔刀」丢在它正上方。
     */
    public static void dropYamatoAboveEgg(EntityDragon dragon) {
        World world = dragon.worldObj;
        if (world == null || world.isRemote) {
            return;
        }
        ItemBlade[] blades = SlashBladeRegistry.BLADES;
        if (blades == null || blades[25] == null) {
            return;
        }
        int x = MathHelper.floor_double(dragon.posX);
        int z = MathHelper.floor_double(dragon.posZ);
        for (int y = 255; y >= 0; --y) {
            if (world.getBlock(x, y, z) == Block.dragonEgg) {
                EntityItem item = new EntityItem(world, x + 0.5D, y + 1.5D, z + 0.5D,
                        new ItemStack(blades[25], 1));
                world.spawnEntityInWorld(item);
                SlashBladeMiteMod.LOGGER.info("[loot] 龙蛋上方出现折断的阎魔刀（{},{},{}）", x, y + 1, z);
                return;
            }
        }
        SlashBladeMiteMod.LOGGER.warn("[loot] 没找到龙蛋，折断的阎魔刀掉在龙头位置");
        EntityItem item = new EntityItem(world, dragon.posX, dragon.posY + 2.0D, dragon.posZ,
                new ItemStack(blades[25], 1));
        world.spawnEntityInWorld(item);
    }
}
