package com.slashblade.mite.sa;

import net.minecraft.EntityPlayer;
import net.minecraft.ItemStack;

/**
 * 拔刀剑 SA（Special Attack）基类，对应 1.7.10
 * {@code mods.flammpfeil.slashblade.specialattack.SpecialAttackBase}。
 *
 * <p>触发链：[客户端] 右键按住超过 15 tick 松手 → {@code ItemBlade.onPlayerStoppedUsing}
 * → 把 (SA id, 是否 just) 记进 {@link SABridge} 的待执行表 → 同 tick 之后服务端的
 * {@code ItemBlade.onUpdate} 取走请求、用服务端玩家与服务端 ItemStack 真正执行。
 *
 * <p>这样绕开了 MITE 的一个硬限制：MITE 的 itemInUse 没有「客户端停止使用」网络包，
 * BLOCK 类 use action 在服务端永远等不到 onPlayerStoppedUsing（详见 {@code SABridge}）。
 */
public abstract class SpecialAttackBase {
    private final String key;
    private final String zhName;
    private final int proudSoulCost;

    protected SpecialAttackBase(String key, String zhName, int proudSoulCost) {
        this.key = key;
        this.zhName = zhName;
        this.proudSoulCost = proudSoulCost;
    }

    /** 1.7.10 的 toString()，也是 lang key 的后半段。 */
    public String key() {
        return this.key;
    }

    public String zhName() {
        return this.zhName;
    }

    /** 发动消耗的 ProudSoul；不够时按 1.7.10 改成扣刀耐久。 */
    public int proudSoulCost() {
        return this.proudSoulCost;
    }

    /** 1.7.10 doSpacialAttack：真正打出技能。 */
    public abstract void doSpacialAttack(ItemStack stack, EntityPlayer player);

    /** 1.7.10 IJustSpecialAttack：蓄力刚过线（16~18 tick）时的强化版。 */
    public boolean isJustSpecialAttack() {
        return false;
    }

    public void doJustSpacialAttack(ItemStack stack, EntityPlayer player) {
        this.doSpacialAttack(stack, player);
    }
}
