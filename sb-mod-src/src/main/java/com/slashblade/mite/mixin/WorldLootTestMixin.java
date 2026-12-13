package com.slashblade.mite.mixin;

import net.minecraft.Damage;
import net.minecraft.DamageSource;
import net.minecraft.EntityLivingData;
import net.minecraft.EntityPlayer;
import net.minecraft.EntityZombie;
import net.minecraft.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** 临时测试脚手架：-Dslashblade.loot.test=1 时在服务端刷僵尸并成批打死，用来验证战利品表。测试完成后整个类删除。 */
@Mixin(World.class)
public class WorldLootTestMixin {
    private static final Random R = new Random();
    private static final List<EntityZombie> SPAWNED = new ArrayList<EntityZombie>();
    private static int ticks;

    @Inject(method = "tick", at = @At("TAIL"))
    private void slashblade$lootTest(CallbackInfo ci) {
        World world = (World) (Object) this;
        if (System.getProperty("slashblade.loot.test") == null || world.isRemote || world.playerEntities.isEmpty()) {
            return;
        }
        EntityPlayer player = (EntityPlayer) world.playerEntities.get(0);
        ticks++;
        if (ticks % 30 != 0) {
            return;
        }
        int phase = (ticks / 30) % 10;
        if (phase < 6) {
            for (int i = 0; i < 15; i++) {
                EntityZombie zombie = new EntityZombie(world);
                zombie.onSpawnWithEgg((EntityLivingData) null);
                zombie.setPosition(player.posX + R.nextDouble() * 6.0D - 3.0D, player.posY + 1.0D,
                        player.posZ + R.nextDouble() * 6.0D - 3.0D);
                world.spawnEntityInWorld(zombie);
                SPAWNED.add(zombie);
                System.out.println("[loottest] spawned zombie " + SPAWNED.size());
            }
        } else if (phase == 8) {
            for (EntityZombie zombie : SPAWNED) {
                if (!zombie.isDead) {
                    zombie.attackEntityFrom(new Damage(DamageSource.causePlayerDamage(player), 1000.0F));
                }
            }
            SPAWNED.clear();
        }
    }
}