package com.slashblade.mite.client;

import com.slashblade.mite.BladeCharge;
import com.slashblade.mite.BladeCombo;
import com.slashblade.mite.BladeVisuals;
import com.slashblade.mite.ItemBlade;

import net.minecraft.EntityLivingBase;
import net.minecraft.EntityPlayer;
import net.minecraft.ItemStack;
import net.minecraft.Minecraft;
import net.minecraft.OpenGlHelper;
import net.minecraft.ResourceLocation;
import net.minecraft.Tessellator;
import org.lwjgl.opengl.GL11;

/**
 * 用拔刀剑原版（Flammpfeil SlashBlade 1.6.2 / 1.7.10）的 blade.obj 模型渲染手持刀。
 *
 * 渲染结构逐行照抄 1.7.10 ItemRendererBaseWeapon.render（:894-1200）：
 *   progress 取自 player.getSwingProgress()，再按招式做映射；
 *   hipTransform 摆到左腰；
 *   刀身用 comboTransform 挥出（残影 3 次，progress 递减、alpha = 0.5^n）；
 *   刀鞘在刀身之后、同一 hip 矩阵里单独画一次 —— 所以鞘永远留在腰上。
 * 招式本身来自 NBT（BladeCombo），不是计时器，和原版一致。
 */
public final class BladeHandRenderer {
    /** 每把刀各自的模型（按 obj 文件名缓存）与贴图（按贴图相对路径缓存）。 */
    private static final java.util.Map<String, ObjModel> MODELS = new java.util.HashMap<String, ObjModel>();
    private static final ResourceLocation PARTICLES = new ResourceLocation("textures/particle/particles.png");

    /** 满蓄力提示火花只闪这么多 tick（用户要求：闪一下即可）。 */
    private static final int SPARK_FLASH_TICKS = 60;


    /** 火花簇在模型空间的中心：刀镡交界处（刀身沿 -X 延伸，所以往 -X 偏）。 */
    private static final double SPARK_X = -8.0D;

    /** 火花簇的抖动半径（模型单位）。 */
    private static final double SPARK_JITTER = 6.0D;
    private static final java.util.Map<String, ResourceLocation> TEXTURES =
            new java.util.HashMap<String, ResourceLocation>();
    /** 只在新刀第一次渲染时打一行诊断日志。 */
    private static String LAST_REPORTED;
    /** 调试：-Dslashblade.demo=1 时循环播放招式（正常启动不会开启）。 */
    private static final boolean DEMO = System.getProperty("slashblade.demo") != null;

    private BladeHandRenderer() {
    }

    private static ObjModel model(String objName) {
        ObjModel m = MODELS.get(objName);
        if (m == null) {
            m = ObjModel.load("/assets/slashblade/model/" + objName + ".obj");
            if (m == null && !"blade".equals(objName)) {
                m = ObjModel.load("/assets/slashblade/model/blade.obj");
            }
            MODELS.put(objName, m);
        }
        return m;
    }

    private static ResourceLocation texture(String texName) {
        ResourceLocation rl = TEXTURES.get(texName);
        if (rl == null) {
            rl = new ResourceLocation("slashblade", "textures/model/" + texName + ".png");
            TEXTURES.put(texName, rl);
        }
        return rl;
    }

    /**
     * 光照必须自己接管：MC 用第二张纹理（lightmap）决定明暗，坐标是上一次绘制留下来的，
     * 如果不清零就会随视角变化时亮时暗。
     */
    private static void setup(float lightX, float lightY) {
        GL11.glPushMatrix();
        GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        GL11.glDisable(GL11.GL_LIGHTING);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, lightX, lightY);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glEnable(GL11.GL_DEPTH_TEST);
        GL11.glEnable(GL11.GL_ALPHA_TEST);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
    }

    private static void restore() {
        GL11.glPopAttrib();
        GL11.glPopMatrix();
    }

    /** 原版腰部变换（1.7.10 :946-965），不含每部件的 0.095 缩放；原版没有额外滚转。 */
    private static void hipTransform() {
        GL11.glTranslatef(0.25F, 0.40F, -0.50F);
        GL11.glScalef(0.075F, 0.075F, 0.075F);
        GL11.glRotatef(60.0F, 1.0F, 0.0F, 0.0F);
        GL11.glRotatef(-20.0F, 0.0F, 0.0F, 1.0F);
        GL11.glRotatef(90.0F, 0.0F, 1.0F, 0.0F);
        // 原版没有额外滚转
    }

    /** 原版每部件变换（1.7.10 :693-695 / :759-761）。 */
    private static void partTransform() {
        GL11.glScalef(0.095F, 0.095F, 0.095F);
        GL11.glRotatef(-90.0F, 0.0F, 0.0F, 1.0F);
    }

    private static boolean isBroken(ItemBlade item) {
        String name = item == null ? null : item.getBladeVisualName();
        return name != null && name.endsWith("_broken");
    }

    private static boolean isNoScabbard(ItemBlade item) {
        String name = item == null ? null : item.getBladeVisualName();
        return name != null && name.endsWith("_naked");
    }

    private static void bindTexture(ItemBlade item) {
        String name = item == null ? null : item.getBladeVisualName();
        Minecraft.getMinecraft().getTextureManager().bindTexture(texture(BladeVisuals.texture(name)));
    }

    /** 只画刀身（折断的刀画 blade_damaged）。 */
    private static void drawBlade(ItemBlade item) {
        String name = item == null ? null : item.getBladeVisualName();
        ObjModel m = model(BladeVisuals.obj(name));
        if (m == null) {
            return;
        }
        bindTexture(item);
        m.renderPart(isBroken(item) ? "blade_damaged" : "blade");
    }

    /** 只画刀鞘（无鞘的刀不画）。 */
    private static void drawSheath(ItemBlade item) {
        String name = item == null ? null : item.getBladeVisualName();
        ObjModel m = model(BladeVisuals.obj(name));
        if (m == null || isNoScabbard(item)) {
            return;
        }
        bindTexture(item);
        m.renderPart("sheath");
    }

    /** 刀挂台 TESR 用：按模型自身坐标系、满亮度画一遍刀身 + 刀鞘。 */
    public static void renderStaticBlade(ItemBlade item) {
        renderStaticBlade(item, 240.0F, 240.0F);
    }

    /** 掉落物渲染用：按给定世界亮度画一遍刀身 + 刀鞘（坐标仍是模型自身坐标系）。 */
    public static void renderStaticBlade(ItemBlade item, float lightX, float lightY) {
        if (item == null) {
            return;
        }
        setup(lightX, lightY);
        drawBlade(item);
        drawSheath(item);
        restore();
    }

    /** 插地掉落物用：只画刀身（坐标仍是模型自身坐标系）。 */
    public static void renderBladeOnly(ItemBlade item, float lightX, float lightY) {
        if (item == null) {
            return;
        }
        setup(lightX, lightY);
        drawBlade(item);
        restore();
    }

    /** 插地掉落物用：只画刀鞘（无鞘的刀自动跳过）。 */
    public static void renderSheathOnly(ItemBlade item, float lightX, float lightY) {
        if (item == null) {
            return;
        }
        setup(lightX, lightY);
        drawSheath(item);
        restore();
    }

    /** 断刃（折断的刀）用 blade_damaged 模型。 */
    public static boolean isBrokenBlade(ItemBlade item) {
        return isBroken(item);
    }

    /**
     * 原版 progress 映射（1.7.10 :894-922）。
     */
    private static float progress(EntityLivingBase holder, BladeCombo.Seq combo, float partialTicks) {
        float progress = holder == null ? 0.0F : holder.getSwingProgress(partialTicks);
        if (combo != BladeCombo.Seq.None && holder != null && holder.swingProgress == 0.0F) {
            progress = 1.0F;
        }
        progress *= 1.2F;
        if (progress > 1.0F) {
            progress = 1.0F;
        }
        if (combo == BladeCombo.Seq.Iai || combo == BladeCombo.Seq.SIai) {
            progress = 1.0F - Math.abs(progress - 0.5F) * 2.0F;
        } else if (combo == BladeCombo.Seq.HiraTuki) {
            progress = 1.0F;
        } else {
            progress = 1.0F - (1.0F - progress) * (1.0F - progress);
        }
        return progress;
    }

    /**
     * 原版招式增量（1.7.10 :987-1084）。必须在 hipTransform 之后调用。
     */
    private static void comboTransform(BladeCombo.Seq combo, float progress) {
        if (combo == BladeCombo.Seq.None) {
            return;
        }
        float xoffset = 10.0F;
        float yoffset = 8.0F;
        float tmp = progress;
        if (combo.swingAmplitude < 0.0F) {
            progress = 1.0F - progress;
        }
        if (combo == BladeCombo.Seq.HiraTuki) {
            GL11.glTranslatef(0.0F, 0.0F, -26.0F);
        }
        if (combo == BladeCombo.Seq.Kiriorosi) {
            GL11.glRotatef(20.0F, -1.0F, 0.0F, 0.0F);
            GL11.glRotatef(-30.0F, 0.0F, 0.0F, -1.0F);
            GL11.glTranslatef(0.0F, 0.0F, -8.0F);
            GL11.glRotatef(90.0F - combo.swingDirection, 0.0F, -1.0F, 0.0F);
            GL11.glRotatef((1.0F - progress) * -90.0F, 0.0F, 0.0F, -1.0F);
            GL11.glTranslatef(0.0F, (1.0F - progress) * -5.0F, 0.0F);
            GL11.glTranslatef((1.0F - progress) * 10.0F, 0.0F, 0.0F);
            GL11.glTranslatef(-xoffset, 0.0F, 0.0F);
            GL11.glTranslatef(0.0F, -yoffset, 0.0F);
            progress = 1.0F;
            GL11.glRotatef(progress * Math.abs(combo.swingAmplitude), 0.0F, 0.0F, -1.0F);
            GL11.glTranslatef(0.0F, yoffset, 0.0F);
            GL11.glTranslatef(xoffset, 0.0F, 0.0F);
            GL11.glRotatef(180.0F, 0.0F, 1.0F, 0.0F);
        } else if (combo.swingDirection < 0.0F) {
            GL11.glRotatef(20.0F, -1.0F, 0.0F, 0.0F);
            GL11.glRotatef(-30.0F, 0.0F, 0.0F, -1.0F);
            GL11.glTranslatef(0.0F, 0.0F, -12.0F);
            GL11.glRotatef(90.0F + combo.swingDirection, 0.0F, -1.0F, 0.0F);
            GL11.glRotatef((1.0F - progress) * -(180.0F + 60.0F), 0.0F, 0.0F, -1.0F);
            GL11.glTranslatef(-xoffset, 0.0F, 0.0F);
            GL11.glTranslatef(0.0F, -yoffset, 0.0F);
            GL11.glRotatef(progress * Math.abs(combo.swingAmplitude), 0.0F, 0.0F, -1.0F);
            GL11.glTranslatef(0.0F, yoffset, 0.0F);
            GL11.glTranslatef(xoffset, 0.0F, 0.0F);
        } else {
            GL11.glRotatef(progress * 20.0F, -1.0F, 0.0F, 0.0F);
            GL11.glRotatef(progress * -30.0F, 0.0F, 0.0F, -1.0F);
            GL11.glRotatef(progress * (90.0F - combo.swingDirection), 0.0F, -1.0F, 0.0F);
            GL11.glTranslatef(-xoffset, 0.0F, 0.0F);
            GL11.glTranslatef(0.0F, -yoffset, 0.0F);
            GL11.glRotatef(progress * Math.abs(combo.swingAmplitude), 0.0F, 0.0F, -1.0F);
            GL11.glTranslatef(0.0F, yoffset, 0.0F);
            GL11.glTranslatef(xoffset, 0.0F, 0.0F);
        }
        progress = tmp;
    }

    /**
     * 在 hip 矩阵里画刀：有招式就“刀身挥出（带残影）+ 刀鞘留腰”，没有就整把收在鞘里。
     */
    private static void drawWithCombo(ItemBlade item, ItemStack stack, EntityLivingBase holder, float partialTicks) {
        drawWithCombo(item, stack, holder, partialTicks, false);
    }

    /**
     * @param firstPerson 第一人称时忽略招式变换：那个变换是为实体身体空间写的，
     *                    放进摄像机空间会把刀甩到几十格外（画面上只剩远处一颗小刀）。
     *                    蓄力火花画在刀鞘的刀镡上，所以只有走 hip 姿态才看得见。
     */
    private static void drawWithCombo(ItemBlade item, ItemStack stack, EntityLivingBase holder, float partialTicks,
                                      boolean firstPerson) {
        if (DEMO) {
            BladeCombo.demo(stack, holder);
        }
        BladeCombo.Seq combo = firstPerson ? BladeCombo.Seq.None : BladeCombo.getCombo(stack);
        if (combo == BladeCombo.Seq.None) {
            GL11.glPushMatrix();
            partTransform();
            drawBlade(item);
            GL11.glPopMatrix();
            GL11.glPushMatrix();
            partTransform();
            drawSheath(item);
            GL11.glPopMatrix();
            GL11.glPushMatrix();
            partTransform();
            drawTsubaSparks(holder, partialTicks);
            GL11.glPopMatrix();
            drawChargeGlow(item, holder, partialTicks);
            return;
        }
        float progress = progress(holder, combo, partialTicks);
        float progressTmp = progress;
        for (int blur = 0; blur < 3; blur++) {
            if ((progressTmp == 1.0F || combo.useScabbard) && blur != 0) {
                break;
            }
            if (blur > 0) {
                progress *= 0.8F;
            }
            GL11.glPushMatrix();
            comboTransform(combo, progress);
            partTransform();
            if (blur > 0) {
                GL11.glColor4f(1.0F, 1.0F, 1.0F, (float) Math.pow(0.5, blur));
            }
            drawBlade(item);
            if (blur > 0) {
                GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
            }
            GL11.glPopMatrix();
        }
        // 刀鞘始终留在腰上（原版在刀身循环之后单独画一次）
        GL11.glPushMatrix();
        partTransform();
        drawSheath(item);
        GL11.glPopMatrix();
    }

    /**
     * 蓄力火花：满蓄力那一刻在**刀镡交界处**（模型 x≈{@link #SPARK_X}，刀身沿 -X 延伸）闪一小簇星芒，
     * 只持续 {@link #SPARK_FLASH_TICKS} tick，当“已经可以放 SA”的提示。
     * 它跟着渲染矩阵走，所以永远贴在刀上，不会像粒子那样被初速度带跑。
     * 三向各画一遍平面，从任何角度看都有正对镜头的面。
     */
    private static void drawTsubaSparks(EntityLivingBase holder, float partialTicks) {
        if (!(holder instanceof EntityPlayer)) {
            return;
        }
        EntityPlayer player = (EntityPlayer) holder;
        int ticks = BladeCharge.ticks(player);
        int sinceReady = ticks - BladeCharge.READY_TICK;
        if (sinceReady < 0 || sinceReady >= SPARK_FLASH_TICKS) {
            return;
        }
        Minecraft.getMinecraft().getTextureManager().bindTexture(PARTICLES);
        GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
        GL11.glDepthMask(false);
        // 关掉深度测试：火花在腰侧，从背后看会被自己身体挡掉；加法混合的柔光穿过去更好读
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        float t = (float) player.ticksExisted + partialTicks;
        int count = 8;
        // particles.png 是 128x128 / 每格 8px；“星芒”在纹理索引 160
        double u0 = (160 % 16) / 16.0D;
        double v0 = (160 / 16) / 16.0D;
        double du = 1.0D / 16.0D;
        Tessellator tess = Tessellator.instance;
        tess.startDrawingQuads();
        for (int i = 0; i < count; ++i) {
            double phase = (double) t * 0.42D + (double) i * 2.399D;
            double px = SPARK_X + Math.sin(phase * 1.7D) * SPARK_JITTER;
            double py = Math.cos(phase * 1.33D + (double) i) * SPARK_JITTER;
            double pz = Math.sin(phase * 1.13D + (double) i * 0.7D) * SPARK_JITTER;
            double size = 34.0D * (0.75D + 0.45D * Math.sin(phase * 2.7D + 1.1D));
            if (size < 1.5D) {
                size = 1.5D;
            }
            float alpha = (float) (0.45D + 0.45D * Math.sin(phase * 2.1D));
            if (alpha < 0.0F) {
                alpha = 0.0F;
            }
            float cr = 1.0F;
            float cg = 0.9F;
            float cb = 0.6F;
            tess.setColorRGBA_F(cr, cg, cb, alpha);
            for (int plane = 0; plane < 3; ++plane) {
                double[] c = plane == 0
                        ? new double[]{px - size, py - size, pz, px + size, py - size, pz, px + size, py + size, pz, px - size, py + size, pz}
                        : plane == 1
                        ? new double[]{px - size, py, pz - size, px + size, py, pz - size, px + size, py, pz + size, px - size, py, pz + size}
                        : new double[]{px, py - size, pz - size, px, py + size, pz - size, px, py + size, pz + size, px, py - size, pz + size};
                tess.addVertexWithUV(c[0], c[1], c[2], u0, v0 + du);
                tess.addVertexWithUV(c[3], c[4], c[5], u0 + du, v0 + du);
                tess.addVertexWithUV(c[6], c[7], c[8], u0 + du, v0);
                tess.addVertexWithUV(c[9], c[10], c[11], u0, v0);
            }
        }
        tess.draw();
        GL11.glPopAttrib();
    }

    /**
     * 蓄满能量后的“附魔流光壳”：整把刀（刀身 + 刀鞘 + 刀柄）外面再画一层加法混合的模型，
     * 颜色随时间在色相环上流动，做出原版附魔光效包裹剑身的效果。
     */
    private static void drawChargeGlow(ItemBlade item, EntityLivingBase holder, float partialTicks) {
        if (!(holder instanceof EntityPlayer)) {
            return;
        }
        EntityPlayer player = (EntityPlayer) holder;
        if (BladeCharge.ticks(player) < BladeCharge.READY_TICK) {
            return;
        }
        String name = item == null ? null : item.getBladeVisualName();
        ObjModel m = model(BladeVisuals.obj(name));
        if (m == null) {
            return;
        }
        bindTexture(item);
        GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
        GL11.glDisable(GL11.GL_LIGHTING);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240.0F, 240.0F);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
        GL11.glDepthMask(false);
        float t = (float) player.ticksExisted + partialTicks;
        float hue = (t * 0.012F) % 1.0F;
        java.awt.Color color = java.awt.Color.getHSBColor(hue, 0.75F, 1.0F);
        float alpha = 0.55F + 0.18F * (float) Math.sin((double) t * 0.45D);
        for (int layer = 0; layer < 2; layer++) {
            GL11.glColor4f(color.getRed() / 255.0F, color.getGreen() / 255.0F, color.getBlue() / 255.0F,
                    layer == 0 ? alpha : 0.18F);
            GL11.glPushMatrix();
            partTransform();
            float scale = layer == 0 ? 1.04F : 1.16F;
            GL11.glScalef(scale, scale, scale);
            m.renderPart(isBroken(item) ? "blade_damaged" : "blade");
            if (!isNoScabbard(item)) {
                m.renderPart("sheath");
            }
            GL11.glPopMatrix();
        }
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        GL11.glPopAttrib();
    }

    /** 第三人称：在玩家实体模型空间里画腰间的刀。 */
    public static void renderOnBody(ItemStack stack, EntityLivingBase entity, float partialTicks) {
        if (stack == null || !(stack.getItem() instanceof ItemBlade)) {
            return;
        }
        ItemBlade item = (ItemBlade) stack.getItem();
        report(item, false);
        int packed = entity.getBrightnessForRender(partialTicks);
        if (entity.isBurning()) {
            packed = 15728880;
        }
        setup((float) (packed % 65536), (float) (packed / 65536));
        hipTransform();
        drawWithCombo(item, stack, entity, partialTicks);
        restore();
    }

    /** 第一人称：原版把同一套模型放到摄像机空间，看到的就是腰间的刀鞘。 */
    public static void renderFirstPerson(float partialTicks) {
        Minecraft mc = Minecraft.getMinecraft();
        EntityPlayer player = mc.thePlayer;
        if (player == null) {
            return;
        }
        ItemStack held = player.getHeldItemStack();
        if (held == null || !(held.getItem() instanceof ItemBlade)) {
            return;
        }
        ItemBlade item = (ItemBlade) held.getItem();
        report(item, true);
        // 第一人称与 vanilla 手部一致：满亮度（240,240 是 lightmap 的最大坐标）
        setup(240.0F, 240.0F);
        // 照抄 MITE 移植版 slashblade-r88-mite 的 EQUIPPED_FIRST_PERSON 布局
        // （_ref88/src/mods/flammpfeil/slashblade/ItemRendererBaseWeapon.java:238-247）
        GL11.glLoadIdentity();
        GL11.glTranslatef(-0.35F, -0.10F, -0.80F);
        GL11.glRotatef(-3.0F, 1.0F, 0.0F, 0.0F);
        GL11.glRotatef(180.0F, 0.0F, 0.0F, 1.0F);
        GL11.glTranslatef(0.0F, 0.25F, 0.0F);
        GL11.glRotatef(-25.0F, 0.9F, 0.1F, 0.0F);
        GL11.glScalef(1.2F, 1.0F, 1.0F);
        hipTransform();
        drawWithCombo(item, held, player, partialTicks, true);
        restore();
    }

    /** 每换一把刀打一行诊断：解析出的 obj / 贴图 / 是否真加载成功。 */
    private static void report(ItemBlade item, boolean firstPerson) {
        String name = item.getBladeVisualName();
        if (name.equals(LAST_REPORTED)) {
            return;
        }
        LAST_REPORTED = name;
        String objName = BladeVisuals.obj(name);
        String texName = BladeVisuals.texture(name);
        System.out.println("[slashblade] blade=" + name + " obj=" + objName + " tex=" + texName
                + " loaded=" + (model(objName) != null) + " firstPerson=" + firstPerson);
    }
}