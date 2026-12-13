package com.slashblade.mite.client;

import com.slashblade.mite.ItemBlade;

import net.minecraft.EntityItem;
import net.minecraft.MathHelper;
import org.lwjgl.opengl.GL11;

/**
 * 掉在地上的拔刀剑：用 blade.obj 画 3D 模型，缩放与手持完全一致
 * （手持 = hipTransform 0.075 × partTransform 0.095，模型 332.7 单位 → 约 2.37 格长）。
 * 摆放照原版掉落物：上下浮动 + 绕 Y 轴慢转，刀身放平躺在地上。
 */
public final class DroppedBladeRenderer {
    /** 手持模型的整体缩放：hipTransform 0.075 × partTransform 0.095。 */
    public static final float SCALE = 0.075F * 0.095F;
    /** blade.obj 沿 X 轴从 -290.96 到 41.74，中心在 -124.65；平移它让模型绕自己中心旋转。 */
    private static final float CENTER_X = 124.65F;

    private DroppedBladeRenderer() {
    }

    public static void doRender(ItemBlade item, EntityItem entity, double x, double y, double z, float partialTicks) {
        if (item == null || entity == null) {
            return;
        }
        float age = (float) entity.age + partialTicks;
        float bob = MathHelper.sin(age / 10.0F + entity.hoverStart) * 0.1F + 0.1F;
        float spin = (age / 20.0F + entity.hoverStart) * 57.295776F;
        int packed = entity.getBrightnessForRender(partialTicks);

        GL11.glPushMatrix();
        GL11.glTranslatef((float) x, (float) (y + bob - 0.06F), (float) z);
        GL11.glEnable(32826 /* GL_RESCALE_NORMAL */);
        GL11.glRotatef(spin, 0.0F, 1.0F, 0.0F);
        GL11.glRotatef(90.0F, 1.0F, 0.0F, 0.0F);
        GL11.glScalef(SCALE, SCALE, SCALE);
        GL11.glTranslatef(CENTER_X, 0.0F, 0.0F);
        BladeHandRenderer.renderStaticBlade(item, (float) (packed % 65536), (float) (packed / 65536));
        GL11.glPopMatrix();
    }
}
