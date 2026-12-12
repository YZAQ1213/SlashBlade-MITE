package com.slashblade.mite;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.EntityLivingBase;
import net.minecraft.EntityPlayer;

/**
 * 拔刀剑的招式动作状态。
 *
 * 与 1.7.10 原版一致：每个招式只是 (useScabbard, swingAmplitude, swingDirection, 持续) 四个参数，
 * 具体的矩阵变换由客户端 BladeHandRenderer 按原版 ItemRendererBaseWeapon 的写法施加。
 *
 * 本类不依赖渲染，也不依赖客户端类，服务端调用也安全。
 */
public final class BladeAnim {
    /** 1.7.10 ComboSequence 的等价子集。 */
    public enum Seq {
        None(true, 0.0F, 0.0F, 0),
        /** 拔刀：从腰间抽出，向前挥出。 */
        Battou(false, 240.0F, 0.0F, 6),
        /** 上挑。 */
        Kiriage(false, 260.0F, 70.0F, 8),
        /** 斩下。 */
        Kiriorosi(false, -260.0F, 90.0F, 8),
        /** 横扫。 */
        SlashEdge(false, 240.0F, 20.0F, 6),
        /** 空中上升斩。 */
        RisingStar(false, 250.0F, -160.0F, 8),
        /** 收刀。 */
        Noutou(false, -210.0F, 10.0F, 6),
        /** 突刺。 */
        HiraTuki(false, 180.0F, 180.0F, 6),
        /** 居合。 */
        Iai(false, 240.0F, 0.0F, 10);

        public final boolean useScabbard;
        public final float swingAmplitude;
        public final float swingDirection;
        /** 整个动作持续的 tick 数。 */
        public final int duration;

        Seq(boolean useScabbard, float swingAmplitude, float swingDirection, int duration) {
            this.useScabbard = useScabbard;
            this.swingAmplitude = swingAmplitude;
            this.swingDirection = swingDirection;
            this.duration = duration;
        }
    }

    /** 某一帧的动作快照：招式 + 已经过缓动的进度（0 = 起始，1 = 结束）。 */
    public static final class State {
        public final Seq seq;
        public final float progress;

        State(Seq seq, float progress) {
            this.seq = seq;
            this.progress = progress;
        }
    }

    /** 一条连招：按顺序播放若干招式（例如 拔刀 -> 上挑）。 */
    private static final class Chain {
        final Seq[] seqs;
        final int startTick;

        Chain(Seq[] seqs, int startTick) {
            this.seqs = seqs;
            this.startTick = startTick;
        }

        int totalTicks() {
            int t = 0;
            for (Seq s : seqs) {
                t += s.duration;
            }
            return t;
        }
    }

    /** entityId -> 当前连招。 */
    private static final Map<Integer, Chain> ACTIVE = new HashMap<Integer, Chain>();

    /** 调试用：-Dslashblade.animslow=8 把动作放慢 8 倍，方便截图核对。 */
    private static final float SLOW = readSlow();

    private static float readSlow() {
        try {
            String v = System.getProperty("slashblade.animslow");
            if (v != null) {
                float f = Float.parseFloat(v);
                if (f > 0.0F) {
                    return f;
                }
            }
        } catch (Throwable ignored) {
        }
        return 1.0F;
    }

    private BladeAnim() {
    }

    /** 触发一个招式；同一招式的前半段不会被重复触发（右键按住时会每 tick 调一次）。 */
    public static void trigger(EntityPlayer player, Seq seq) {
        triggerEntity(player, seq);
    }

    /** 同上，按任意实体触发（左键挥手时渲染器用它起招式）。 */
    public static void triggerEntity(EntityLivingBase entity, Seq seq) {
        triggerChain(entity, seq);
    }

    /**
     * 起一条连招：例如左键（Battou, Kiriage）、右键（SlashEdge, Noutou）。
     * 正在播放时不打断，避免按住鼠标时动作被反复重置。
     */
    public static void triggerChain(EntityLivingBase entity, Seq... seqs) {
        if (entity == null || seqs == null || seqs.length == 0) {
            return;
        }
        java.util.ArrayList<Seq> list = new java.util.ArrayList<Seq>();
        for (Seq s : seqs) {
            if (s != null && s != Seq.None && s.duration > 0) {
                list.add(s);
            }
        }
        if (list.isEmpty()) {
            return;
        }
        Chain old = ACTIVE.get(entity.entityId);
        if (old != null) {
            float elapsed = entity.ticksExisted - old.startTick;
            if (elapsed >= 0.0F && elapsed < old.totalTicks()) {
                return;
            }
        }
        ACTIVE.put(entity.entityId, new Chain(list.toArray(new Seq[list.size()]), entity.ticksExisted));
    }

    /** 当前正在播放的招式；播完自动清理并返回 null。 */
    public static State active(EntityLivingBase entity, float partialTicks) {
        if (entity == null) {
            return null;
        }
        Chain c = ACTIVE.get(entity.entityId);
        if (c == null) {
            return null;
        }
        float elapsed = (entity.ticksExisted + partialTicks - c.startTick) / SLOW;
        if (elapsed < 0.0F) {
            elapsed = 0.0F;
        }
        float cursor = 0.0F;
        for (Seq seq : c.seqs) {
            if (elapsed < cursor + seq.duration) {
                float t = (elapsed - cursor) / seq.duration;
                return new State(seq, shape(seq, t));
            }
            cursor += seq.duration;
        }
        ACTIVE.remove(entity.entityId);
        return null;
    }

    /**
     * 原版进度缓动：先乘 1.2 提前到头，再按招式做不同曲线
     * （Iai/SIai 来回一趟，HiraTuki 直接拉满，其余是 1-(1-p)^2 的加速曲线）。
     */
    public static float shape(Seq seq, float t) {
        float p = t;
        if (p > 1.0F) {
            p = 1.0F;
        }
        p *= 1.2F;
        if (p > 1.0F) {
            p = 1.0F;
        }
        if (seq == Seq.Iai) {
            return 1.0F - Math.abs(p - 0.5F) * 2.0F;
        }
        if (seq == Seq.HiraTuki) {
            return 1.0F;
        }
        p = 1.0F - p;
        return 1.0F - p * p;
    }

    /** 左键普通挥砍没有显式招式时，用 vanilla 的挥手进度套同样的曲线。 */
    public static float swingShape(float swingProgress) {
        float p = swingProgress * 1.2F;
        if (p > 1.0F) {
            p = 1.0F;
        }
        p = 1.0F - p;
        return 1.0F - p * p;
    }
}
