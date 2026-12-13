package com.slashblade.mite.client;

import com.slashblade.mite.BladeStyle;

import net.minecraft.EntityPlayer;
import net.minecraft.Minecraft;
import net.minecraft.ScaledResolution;
import org.lwjgl.opengl.GL11;

/**
 * 1.6.2 StylishRankRenderer（:30-139）的移植：屏幕右上三分之一处画风格等级字母 + 进度条。
 * 原版贴 rank.png 并 glScalef(3)；这里直接用字模 + 纯色 quad，少一份资源依赖。
 */
public final class BladeRankHud {
    private static final int BAR_WIDTH = 48;
    private static final int BAR_HEIGHT = 3;
    private static final float TEXT_SCALE = 1.5F;

    private BladeRankHud() {
    }

    public static void render() {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc == null || mc.thePlayer == null || mc.currentScreen != null) {
            return;
        }
        EntityPlayer player = mc.thePlayer;
        int rank = BladeStyle.rank(player);
        if (rank <= 0 || !BladeStyle.showRankBar(player)) {
            // 1.7.10 原版是「最后一次加点后 120 tick」才画，之后自动隐藏；
            // 早先写成了「等级还在就一直画」，于是不打怪也会悬空挂着一个 B 和半格条。
            return;
        }
        try {
            ScaledResolution sr = new ScaledResolution(mc.gameSettings, mc.displayWidth, mc.displayHeight);
            int x = sr.getScaledWidth() * 2 / 3;
            int y = sr.getScaledHeight() / 5;
            GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT);
            GL11.glPushMatrix();
            GL11.glTranslatef(x, y, 0.0F);
            GL11.glDisable(GL11.GL_DEPTH_TEST);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            // 底槽（细一些、颜色压暗，避免糊在画面上）
            GL11.glColor4f(0.0F, 0.0F, 0.0F, 0.55F);
            quad(0.0F, 0.0F, BAR_WIDTH, BAR_HEIGHT);
            // 本级进度：深蓝，纤细
            float progress = BladeStyle.progress(player);
            if (progress > 0.0F) {
                GL11.glColor4f(0.26F, 0.43F, 0.68F, 0.9F);
                quad(0.0F, 0.0F, Math.max(1.0F, BAR_WIDTH * progress), BAR_HEIGHT);
            }
            // 等级字母：只要 rank 还在就一直显示（蓝条还在衰减时要能看出当前等级）
            if (BladeStyle.showRankText(player)) {
                GL11.glEnable(GL11.GL_TEXTURE_2D);
                GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
                GL11.glPushMatrix();
                GL11.glTranslatef(0.0F, -11.0F, 0.0F);
                GL11.glScalef(TEXT_SCALE, TEXT_SCALE, TEXT_SCALE);
                mc.fontRenderer.drawStringWithShadow(BladeStyle.rankText(rank), 0, 0, 0xE8F0FF);
                GL11.glPopMatrix();
            }
            GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            GL11.glPopMatrix();
            GL11.glPopAttrib();
        } catch (Throwable ignored) {
            // HUD 画挂了不能影响游戏
        }
    }

    private static void quad(float x, float y, float width, float height) {
        GL11.glBegin(GL11.GL_QUADS);
        GL11.glVertex2f(x, y + height);
        GL11.glVertex2f(x + width, y + height);
        GL11.glVertex2f(x + width, y);
        GL11.glVertex2f(x, y);
        GL11.glEnd();
    }
}