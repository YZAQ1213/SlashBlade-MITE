package com.slashblade.mite.client;

import java.awt.Color;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL14;

import com.slashblade.mite.entity.EntitySlashDimension;

import net.minecraft.Entity;
import net.minecraft.Minecraft;
import net.minecraft.OpenGlHelper;
import net.minecraft.Render;
import net.minecraft.ResourceLocation;

/**
 * 次元斩黑洞渲染（移植 1.7.10 RenderSlashDimension）。
 *
 * <p>slashdim.obj 有两组：base（球心，叠 5 层逐层缩小）+ wind（5 条旋臂，按 ticks 绕着中心甩开）。
 * 原版用 GL_FUNC_REVERSE_SUBTRACT + 加色混合做出“把周围的光吸掉”的黑洞观感。
 */
public class RenderSlashDimension extends Render {
    private static final org.apache.logging.log4j.Logger LOGGER =
            org.apache.logging.log4j.LogManager.getLogger("slashblade");
    private static boolean DEBUGGED;
    private static final boolean TINT_DEBUG = Boolean.getBoolean("slashblade.dim.tint");
    private static ObjModel model;
    private static ResourceLocation texture;

    public RenderSlashDimension() {
        texture = new ResourceLocation("slashblade", "model/util/slashdim.png");
    }

    private static ObjModel model() {
        if (model == null) {
            model = ObjModel.load("/assets/slashblade/model/util/slashdim.obj");
        }
        return model;
    }

    @Override
    public void doRender(Entity entity, double x, double y, double z, float yaw, float partial) {
        if (!(entity instanceof EntitySlashDimension)) {
            return;
        }
        ObjModel m = model();
        if (m == null) {
            return;
        }
        EntitySlashDimension dim = (EntitySlashDimension) entity;
        if (!DEBUGGED) {
            DEBUGGED = true;
            LOGGER.info("[dim] doRender id=" + dim.entityId + " ticks=" + dim.ticksExisted
                    + " rel=" + x + "," + y + "," + z + " base=" + m.has("base") + " wind=" + m.has("wind")
                    + " tint=" + TINT_DEBUG + " posY=" + dim.posY + " camY="
                    + (Minecraft.getMinecraft().thePlayer == null ? -1.0D : Minecraft.getMinecraft().thePlayer.posY)
                    + " err=" + GL11.glGetError());
        }
        Minecraft.getMinecraft().getTextureManager().bindTexture(texture);

        GL11.glPushMatrix();
        GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
        GL11.glShadeModel(GL11.GL_SMOOTH);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glEnable(GL11.GL_DEPTH_TEST);

        int color = dim.getColor();
        int lifetime = Math.max(1, dim.getLifeTime());
        double deathTime = lifetime;
        double baseAlpha = Math.sin(Math.PI * 0.5D
                * (Math.min(deathTime, lifetime - dim.ticksExisted - partial) / deathTime));
        if (baseAlpha < 0.0D) {
            baseAlpha = 0.0D;
        }
        int seed = dim.entityId;

        Color col = new Color(color);
        float[] hsb = Color.RGBtoHSB(col.getRed(), col.getGreen(), col.getBlue(), null);
        // 反向减法要“减掉”光才显黑，所以光源色必须够亮：亮度 0.9、饱和 0.35 的高光色
        Color tint = Color.getHSBColor(0.5F + hsb[0], 0.35F, 0.9F);
        int baseColor = (tint.getRed() << 16) | (tint.getGreen() << 8) | tint.getBlue();
        baseColor |= (int) (0xCC * baseAlpha) << 24;

        GL11.glTranslated(x, y, z);
        GL11.glScalef(0.01F, 0.01F, 0.01F);

        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240.0F, 240.0F);

        setColor(baseColor);
        if (TINT_DEBUG) {
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            GL11.glDisable(GL11.GL_BLEND);
            GL11.glColor4f(1.0F, 0.0F, 1.0F, 1.0F);
            GL11.glPushMatrix();
            for (int i = 0; i < 5; ++i) {
                GL11.glScaled(0.95D, 0.95D, 0.95D);
                m.renderPart("base");
            }
            GL11.glPopMatrix();
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
            GL11.glPopAttrib();
            GL11.glPopMatrix();
            return;
        }
        // 球心：用普通 alpha 混合把场景压暗成一颗“洞”，白天黑夜都读得出来
        // （原版用反向减法，过于依赖屏幕亮度，这里改成不依赖 GL14 的稳定做法）
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        setColor(0x0A0A1E | ((int) (0xF2 * baseAlpha) << 24));
        GL11.glPushMatrix();
        for (int i = 0; i < 5; ++i) {
            GL11.glScaled(0.95D, 0.95D, 0.95D);
            m.renderPart("base");
        }
        GL11.glPopMatrix();

        // 外圈：3 层随时间扩散再收缩的蓝色“波”，加法混合套在黑洞边缘
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
        for (int i = 0; i < 3; ++i) {
            GL11.glPushMatrix();
            float ticks = 15.0F;
            float wave = (dim.ticksExisted + (ticks / 3.0F * i) + partial) % ticks;
            double waveScale = 1.0D + 0.03D * wave;
            GL11.glScaled(waveScale, waveScale, waveScale);
            setColor(0x5577FF | ((int) (0x70 * ((ticks - wave) / ticks) * baseAlpha) << 24));
            m.renderPart("base");
            GL11.glPopMatrix();
        }

        // 旋臂：5 条 wind，绕 X 轴分布、各自绕中心转
        int windCount = 5;
        for (int i = 0; i < windCount; ++i) {
            GL11.glPushMatrix();
            GL11.glRotated((360.0D / windCount) * i, 1.0D, 0.0D, 0.0D);
            GL11.glRotated(30.0D, 0.0D, 1.0D, 0.0D);

            double rotWind = 360.0D / 20.0D;
            double offsetBase = 7.0D;
            double offset = i * offsetBase;
            double motionLen = offsetBase * (windCount - 1);
            double ticks = dim.ticksExisted + partial + seed;
            double offsetTicks = ticks + offset;
            double progress = (offsetTicks % motionLen) / motionLen;
            double rad = Math.PI * 2.0D * progress;
            setColor((color & 0xFFFFFF)
                    | ((int) (255.0D * Math.max(0.0D, Math.sin(rad))) << 24));

            double windScale = 0.4D + progress;
            GL11.glScaled(windScale, windScale, windScale);

            GL11.glRotated(rotWind * offsetTicks, 0.0D, 0.0D, 1.0D);
            m.renderPart("wind");
            GL11.glPopMatrix();
        }

        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glEnable(GL11.GL_LIGHTING);
        GL11.glShadeModel(GL11.GL_FLAT);
        GL11.glPopAttrib();
        GL11.glPopMatrix();
    }

    private static void setColor(int argb) {
        Color c = new Color(argb, true);
        GL11.glColor4f(c.getRed() / 255.0F, c.getGreen() / 255.0F, c.getBlue() / 255.0F, c.getAlpha() / 255.0F);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return texture;
    }
}