package com.slashblade.mite.client;

import org.lwjgl.opengl.GL11;

import com.slashblade.mite.entity.EntityDrive;

import net.minecraft.Entity;
import net.minecraft.Render;
import net.minecraft.ResourceLocation;
import net.minecraft.Tessellator;

/**
 * 剑气渲染（移植 1.7.10 mods.flammpfeil.slashblade.RenderDrive）。
 *
 * 14 个顶点 / 12 个平面的扁平刀身，关闭贴图 + 加法混合，透明度随剩余寿命平方衰减。
 */
public class RenderDrive extends Render {

    private static final float[][] D_VEC = new float[][]{
            {0.0F, 1.0F, -0.5F},
            {0.0F, 0.75F, 0.0F},
            {0.1F, 0.6F, -0.15F},
            {0.0F, 0.5F, -0.25F},
            {-0.1F, 0.6F, -0.15F},
            {0.0F, 0.0F, 0.25F},
            {0.25F, 0.0F, 0.0F},
            {0.0F, 0.0F, -0.25F},
            {-0.25F, 0.0F, 0.0F},
            {0.0F, -0.75F, 0.0F},
            {0.1F, -0.6F, -0.15F},
            {0.0F, -0.5F, -0.25F},
            {-0.1F, -0.6F, -0.15F},
            {0.0F, -1.0F, -0.5F}
    };

    private static final int[][] N_VEC_POS = new int[][]{
            {0, 1, 2, 3},
            {0, 3, 4, 1},
            {1, 5, 6, 2},
            {3, 2, 6, 7},
            {3, 7, 8, 4},
            {1, 4, 8, 5},
            {6, 5, 9, 10},
            {6, 10, 11, 7},
            {8, 7, 11, 12},
            {8, 12, 9, 5},
            {10, 9, 13, 11},
            {12, 11, 13, 9}
    };

    @Override
    public void doRender(Entity entity, double x, double y, double z, float yaw, float partial) {
        if (!(entity instanceof EntityDrive)) {
            return;
        }
        EntityDrive drive = (EntityDrive) entity;
        int life = drive.getLifeTime();
        if (life <= 0) {
            return;
        }
        float age = Math.min((float) life, (float) drive.ticksExisted + partial);
        float alpha = (float) life - age;
        alpha /= (float) life;
        alpha *= alpha;

        GL11.glPushMatrix();
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
        GL11.glDepthMask(false);

        GL11.glTranslated(x, y, z);
        float fYaw = drive.prevRotationYaw + (drive.rotationYaw - drive.prevRotationYaw) * partial;
        float fPitch = drive.prevRotationPitch + (drive.rotationPitch - drive.prevRotationPitch) * partial;
        GL11.glRotatef(fYaw, 0.0F, 1.0F, 0.0F);
        GL11.glRotatef(-fPitch, 1.0F, 0.0F, 0.0F);
        GL11.glRotatef(drive.getRoll(), 0.0F, 0.0F, 1.0F);
        // 次元裂隙比普通剑气更宽，好让玩家看出"空间被划开"。
        if (drive.isSlashDimension()) {
            GL11.glScalef(0.75F, 1.35F, 1.0F);
        } else {
            GL11.glScalef(0.25F, 1.0F, 1.0F);
        }

        Tessellator tess = Tessellator.instance;
        tess.startDrawingQuads();
        tess.setBrightness(0xF000F0);
        int rgb = drive.getColor();
        float red = (float) ((rgb >> 16) & 0xFF) / 255.0F;
        float green = (float) ((rgb >> 8) & 0xFF) / 255.0F;
        float blue = (float) (rgb & 0xFF) / 255.0F;
        tess.setColorRGBA_F(red, green, blue, alpha);
        for (int face = 0; face < N_VEC_POS.length; ++face) {
            int[] indices = N_VEC_POS[face];
            for (int k = 0; k < indices.length; ++k) {
                float[] v = D_VEC[indices[k]];
                tess.addVertex((double) v[0], (double) v[1], (double) v[2]);
            }
        }
        tess.draw();

        GL11.glDepthMask(true);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glEnable(GL11.GL_LIGHTING);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glPopMatrix();
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return null;
    }
}
