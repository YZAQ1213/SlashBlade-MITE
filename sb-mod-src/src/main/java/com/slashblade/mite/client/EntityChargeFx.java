package com.slashblade.mite.client;

import net.minecraft.EntityFX;
import net.minecraft.EntityPlayer;
import net.minecraft.World;

/**
 * 居合蓄力时贴在角色左手（刀鞘口）的细碎火花。
 *
 * <p>普通粒子是“世界坐标 + 自己的速度”，一放出去就会被重力/初速度带跑，
 * 在第三人称里很快就飘到头顶上方（用户反馈的问题）。这个粒子每 tick 把自己的坐标
 * 重新钉到主人的左手位置，所以视觉上**相对角色完全静止**；寿命很短、随机抖动一点，
 * 看起来就是刀鞘口持续迸的火星。
 *
 * <p>只在客户端生成（{@code EffectRenderer.addEffect}），不参与服务端同步。
 */
public class EntityChargeFx extends EntityFX {
    private final EntityPlayer owner;
    /** 相对角色的偏移：左手侧、身前、离脚高度。 */
    private final double offsetLeft;
    private final double offsetForward;
    private final double offsetUp;
    private final double jitter;

    public EntityChargeFx(World world, EntityPlayer owner,
                          double offsetLeft, double offsetForward, double offsetUp,
                          double jitter, int life) {
        super(world, owner.posX, owner.posY + offsetUp, owner.posZ);
        this.owner = owner;
        this.offsetLeft = offsetLeft;
        this.offsetForward = offsetForward;
        this.offsetUp = offsetUp;
        this.jitter = jitter;
        this.particleMaxAge = Math.max(1, life);
        this.particleScale = 0.55F;
        this.noClip = true;
        this.setParticleTextureIndex(160); // particles.png 里的四角星（与 fireworkSpark 同款）
        this.setRBGColorF(0.80F, 0.95F, 1.00F);
        this.follow();
    }

    private void follow() {
        if (this.owner == null || this.owner.isDead) {
            this.setDead();
            return;
        }
        double yaw = Math.toRadians(this.owner.rotationYaw);
        double fx = -Math.sin(yaw);
        double fz = Math.cos(yaw);
        // MC 里 yaw=0 面向 +Z（南），此时角色左手朝 +X（东）
        double lx = Math.cos(yaw);
        double lz = Math.sin(yaw);
        this.posX = this.owner.posX + lx * this.offsetLeft + fx * this.offsetForward
                + (this.rand.nextDouble() - 0.5D) * this.jitter;
        this.posY = this.owner.posY + this.offsetUp
                + (this.rand.nextDouble() - 0.5D) * this.jitter;
        this.posZ = this.owner.posZ + lz * this.offsetLeft + fz * this.offsetForward
                + (this.rand.nextDouble() - 0.5D) * this.jitter;
        this.motionX = 0.0D;
        this.motionY = 0.0D;
        this.motionZ = 0.0D;
    }

    @Override
    public void onUpdate() {
        this.prevPosX = this.posX;
        this.prevPosY = this.posY;
        this.prevPosZ = this.posZ;
        ++this.particleAge;
        if (this.particleAge >= this.particleMaxAge) {
            this.setDead();
            return;
        }
        this.follow();
        this.setAlphaF(1.0F - (float) this.particleAge / (float) this.particleMaxAge);
    }

    @Override
    public int getBrightnessForRender(float partialTicks) {
        return 0xF000F0; // 自发光，夜里也看得见
    }
}
