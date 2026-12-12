package com.slashblade.mite.client;

import com.slashblade.mite.ItemBlade;
import com.slashblade.mite.block.TileEntityBladeStand;

import net.minecraft.ItemStack;
import net.minecraft.Minecraft;
import net.minecraft.OpenGlHelper;
import net.minecraft.ResourceLocation;
import net.minecraft.TileEntity;
import net.minecraft.TileEntitySpecialRenderer;

import org.lwjgl.opengl.GL11;

/**
 * 刀挂台渲染：木架用 1.7.10 的 stand.obj（横置 B 组 / 竖置 C 组），
 * 刀直接复用第一人称/第三人称那套 blade 模型，只是换成挂台的坐标系。
 */
public class BladeStandRenderer extends TileEntitySpecialRenderer {
    private static final ResourceLocation STAND_TEXTURE =
            new ResourceLocation("slashblade", "textures/model/stand.png");

    private static boolean DEBUG_REPORTED;
    private static ObjModel standModel;
    private static boolean standModelTried;

    private static ObjModel model() {
        if (!standModelTried) {
            standModelTried = true;
            standModel = ObjModel.load("/assets/slashblade/model/stand.obj");
        }
        return standModel;
    }

    @Override
    public void renderTileEntityAt(TileEntity tileEntity, double x, double y, double z, float partialTicks) {
        if (!(tileEntity instanceof TileEntityBladeStand)) {
            return;
        }
        TileEntityBladeStand stand = (TileEntityBladeStand) tileEntity;
        ObjModel m = model();
        if (m == null) {
            return;
        }
        boolean upright = stand.isUpright();

        GL11.glPushMatrix();
        GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
        GL11.glTranslated(x, y, z);
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glEnable(GL11.GL_ALPHA_TEST);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240.0F, 240.0F);
        Minecraft.getMinecraft().getTextureManager().bindTexture(STAND_TEXTURE);

        // 木架：把模型原点（y=-75）抬到方块底部（单独一个矩阵，别污染后面画刀的坐标）
        GL11.glPushMatrix();
        if (upright) {
            float s = 1.5F / 184.5F;
            GL11.glTranslatef(0.5F, 75.0F * s, 0.5F);
            GL11.glScalef(s, s, s);
            m.renderPart("C");
        } else {
            float s = 0.5F / 80.5F;
            GL11.glTranslatef(0.5F, 75.0F * s, 0.5F);
            GL11.glScalef(s, s, s);
            m.renderPart("B");
        }
        GL11.glPopMatrix();

        ItemStack blade = stand.getBladeStack();
        if (blade != null && blade.getItem() instanceof ItemBlade) {
            GL11.glPushMatrix();
            if (upright) {
                float s = 2.3F / 332.7F;
                GL11.glTranslatef(0.5F, 1.25F, 0.5F);
                GL11.glRotatef(90.0F, 0.0F, 0.0F, 1.0F);
                GL11.glScalef(s, s, s);
                GL11.glTranslatef(124.65F, 4.75F, 0.0F);
            } else {
                float s = 1.84F / 332.7F;
                GL11.glTranslatef(0.5F, 0.52F, 0.5F);
                GL11.glRotatef(-3.5F, 0.0F, 0.0F, 1.0F);
                GL11.glScalef(s, s, s);
                GL11.glTranslatef(124.65F, 4.75F, 0.0F);
            }
            BladeHandRenderer.renderStaticBlade((ItemBlade) blade.getItem());
            GL11.glPopMatrix();
        }

        GL11.glPopAttrib();
        GL11.glPopMatrix();
    }
}
