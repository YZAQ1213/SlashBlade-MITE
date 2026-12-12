package com.slashblade.mite.client;

import com.slashblade.mite.ItemBlade;
import com.slashblade.mite.entity.EntityStuckBlade;

import net.minecraft.Entity;
import net.minecraft.Render;
import net.minecraft.ResourceLocation;
import org.lwjgl.opengl.GL11;

/**
 * 插地拔刀剑的渲染（逐行对照 1.7.10 client/renderer/BladeStandRender 的 Naked 分支）。
 *
 * 刀身：Scalef(scale) + Translatef(0, 200/20, 0) + Rotatef(96,0,0,1)；
 * 刀鞘：Translatef(1.5,-0.45,0.5) + Scalef(scale) + Rotatef(90,1,0,0)（1.7.10 的实体原点在脚上 0.5，
 * 我们的实体原点就是地面，所以 -0.45 换成 +0.05）。
 *
 * 缩放与手持同一比例（0.075 * 0.095），所以插在地上的刀和手里的刀一样长。
 */
public class RenderStuckBlade extends Render {
    private static final float SCALE = 0.075F * 0.095F;
    /** blade.obj 刀尖到原点的距离：普通刀 290.96，折断刀（blade_damaged）110.23。 */
    private static final float BLADE_TIP = 290.96F;
    private static final float BROKEN_TIP = 110.23F;
    /** sin(96°)。 */
    private static final float SIN_96 = 0.9945219F;
    /** 刀尖插入地面的深度。 */
    private static final float INSERT_DEPTH = 0.10F;
    private static final float BROKEN_INSERT_DEPTH = 0.15F;
    /** blade.obj 里 sheath 组的包围盒中心（x -296.23..-35.40、y -29.94..9.39、z -4.33..4.33）。 */
    private static final float SHEATH_CENTER_X = 165.815F;
    private static final float SHEATH_CENTER_Y = 10.275F;
    private static final float SHEATH_CENTER_Z = 0.0F;
    /** 刀鞘躺在刀身前方的位置（方块坐标）。 */
    private static final float SHEATH_OFFSET_X = 0.0F;
    private static final float SHEATH_OFFSET_Y = 0.06F;
    private static final float SHEATH_OFFSET_Z = 0.62F;

    @Override
    public void doRender(Entity entity, double x, double y, double z, float yaw, float partialTicks) {
        if (!(entity instanceof EntityStuckBlade)) {
            return;
        }
        ItemBlade item = ((EntityStuckBlade) entity).getBladeItem();
        if (item == null) {
            return;
        }
        boolean broken = BladeHandRenderer.isBrokenBlade(item);
        int packed = entity.getBrightnessForRender(partialTicks);
        float lightX = (float) (packed % 65536);
        float lightY = (float) (packed / 65536);

        GL11.glPushMatrix();
        GL11.glTranslatef((float) x, (float) y, (float) z);
        GL11.glEnable(32826); // GL_RESCALE_NORMAL
        GL11.glRotatef(yaw, 0.0F, 1.0F, 0.0F);

        // 刀身：竖直插进地面
        float tip = (broken ? BROKEN_TIP : BLADE_TIP) * SCALE * SIN_96;
        float lift = tip - (broken ? BROKEN_INSERT_DEPTH : INSERT_DEPTH);
        GL11.glPushMatrix();
        GL11.glTranslatef(0.0F, lift, 0.0F);
        GL11.glScalef(SCALE, SCALE, SCALE);
        GL11.glRotatef(96.0F, 0.0F, 0.0F, 1.0F);
        BladeHandRenderer.renderBladeOnly(item, lightX, lightY);
        GL11.glPopMatrix();

        // 刀鞘：横躺在刀身前面（先偏移到目标点，再缩放，最后把模型中心挪到原点）
        GL11.glPushMatrix();
        GL11.glTranslatef(SHEATH_OFFSET_X, SHEATH_OFFSET_Y, SHEATH_OFFSET_Z);
        GL11.glScalef(SCALE, SCALE, SCALE);
        GL11.glRotatef(90.0F, 1.0F, 0.0F, 0.0F);
        GL11.glTranslatef(SHEATH_CENTER_X, SHEATH_CENTER_Y, SHEATH_CENTER_Z);
        BladeHandRenderer.renderSheathOnly(item, lightX, lightY);
        GL11.glPopMatrix();

        GL11.glPopMatrix();
    }

    @Override
    public ResourceLocation getEntityTexture(Entity entity) {
        return null;
    }
}
