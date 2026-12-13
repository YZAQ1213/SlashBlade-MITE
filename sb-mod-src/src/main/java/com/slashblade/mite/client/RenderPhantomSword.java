package com.slashblade.mite.client;

import org.lwjgl.opengl.GL11;

import com.slashblade.mite.entity.EntityPhantomSword;

import net.minecraft.Entity;
import net.minecraft.Render;
import net.minecraft.ResourceLocation;
import net.minecraft.Tessellator;

/**
 * 幻影剑投掷物渲染（移植 1.7.10 RenderPhantomSwordBase）。
 *
 * <p>原版没有用 obj：10 个顶点、16 个三角面硬编码在这里，外形就是细长的四角星。
 * 颜色取自实体 dataWatcher，加法混合、不贴图，所以每个 SA 可以给不同颜色。
 */
public class RenderPhantomSword extends Render {
    /** 10 个顶点（单位与原版一致，最后整体缩放 0.0045）。 */
    private static final double[][] D_VEC = new double[][]{
            {0.0000D, 0.0000D, 417.7431D},
            {0.0000D, -44.6113D, -30.0000D},
            {38.9907D, 0.0000D, -20.0000D},
            {0.0000D, 44.6113D, -30.0000D},
            {-38.9907D, 0.0000D, -20.0000D},
            {30.9907D, 0.0000D, -50.0000D},
            {-30.9907D, 0.0000D, -50.0000D},
            {0.0000D, 0.0000D, -214.0305D},
            {159.1439D, 0.0000D, -30.0000D},
            {-159.1439D, 0.0000D, -30.0000D}
    };

    /** 16 个三角面。 */
    private static final int[][] N_VEC_POS = new int[][]{
            {0, 2, 1}, {0, 3, 2}, {0, 4, 3}, {0, 1, 4},
            {1, 5, 7}, {5, 3, 7}, {3, 6, 7}, {6, 1, 7},
            {2, 8, 1}, {5, 8, 3}, {4, 9, 3}, {6, 9, 1},
            {1, 8, 5}, {1, 9, 4}, {3, 8, 2}, {3, 9, 6}
    };

    @Override
    public void doRender(Entity entity, double x, double y, double z, float yaw, float partial) {
        if (!(entity instanceof EntityPhantomSword)) {
            return;
        }
        EntityPhantomSword sword = (EntityPhantomSword) entity;

        int color = sword.getColor();
        boolean inverse = color < 0;
        color = Math.abs(color);

        GL11.glPushMatrix();
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glDepthMask(false);
        if (!inverse) {
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
        } else {
            GL11.glBlendFunc(GL11.GL_ONE_MINUS_DST_COLOR, GL11.GL_ZERO);
        }

        GL11.glTranslated(x, y, z);
        float fYaw = sword.prevRotationYaw + (sword.rotationYaw - sword.prevRotationYaw) * partial;
        float fPitch = sword.prevRotationPitch + (sword.rotationPitch - sword.prevRotationPitch) * partial;
        GL11.glRotatef(fYaw, 0.0F, 1.0F, 0.0F);
        GL11.glRotatef(-fPitch, 1.0F, 0.0F, 0.0F);
        GL11.glRotatef(sword.getRoll() + sword.getSpin(), 0.0F, 0.0F, 1.0F);
        GL11.glScalef(0.0045F, 0.0045F, 0.0045F);
        GL11.glScalef(0.5F, 0.5F, 1.0F);

        Tessellator tess = Tessellator.instance;
        tess.startDrawing(GL11.GL_TRIANGLES);
        tess.setBrightness(0xF000F0);
        tess.setColorRGBA_I(color, 255);
        for (int idx = 0; idx < N_VEC_POS.length; ++idx) {
            int[] face = N_VEC_POS[idx];
            for (int k = 0; k < 3; ++k) {
                double[] v = D_VEC[face[k]];
                tess.addVertex(v[0], v[1], v[2]);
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
