package com.mitefix.mixin;

import com.mitefix.MiteFixMod;

import net.minecraft.ChatMessageComponent;
import net.minecraft.CommandHandler;
import net.minecraft.ICommandSender;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * MITE 的内置指令（/xp、/day、/level、/health ...）在 {@code CommandHandler.executeCommand} 里
 * 直接对参数串做 {@code Integer.valueOf(par2Str.substring(n))}，完全没有 try/catch。
 * 只要参数里混进一个空格（例如补全把玩家名接到数字后面，变成 "9999 ChuangSheng"），
 * 就是一个 NumberFormatException 打穿整条工作线程 —— 集成服务器直接崩，客户端跟着退出。
 *
 * <p>这里在入口处只做一件最低限度的防护：对这些"只接受一个整数"的指令预先解析参数，
 * 解析失败就回一句红色提示并取消执行，把崩溃降级成一条聊天消息。</p>
 */
@Mixin(CommandHandler.class)
public abstract class CommandHandlerMixin {
    /** 反编译确认的、直接 Integer.valueOf(par2Str.substring(n)) 的指令前缀（含尾部空格）。 */
    private static final String[] INT_COMMANDS = {
        "xp ",
        "day ",
        "level ",
        "health ",
        "satiation ",
        "nutrition ",
        "protein ",
        "essential fats ",
        "phytonutrients ",
        "insulin ",
        "metadata ",
        "damage item ",
        "fill "
    };

    @Inject(method = "executeCommand(Lnet/minecraft/ICommandSender;Ljava/lang/String;Z)I",
            at = @At("HEAD"), cancellable = true)
    private void mitefix$guardIntegerCommands(ICommandSender sender, String rawCommand, boolean permissionOverride,
            CallbackInfoReturnable<Integer> cir) {
        if (rawCommand == null) {
            return;
        }
        String command = rawCommand.startsWith("/") ? rawCommand.substring(1) : rawCommand;
        for (String prefix : INT_COMMANDS) {
            if (!command.startsWith(prefix)) {
                continue;
            }
            String argument = command.substring(prefix.length()).trim();
            try {
                Integer.parseInt(argument);
            } catch (NumberFormatException e) {
                MiteFixMod.LOGGER.warn("[mitefix] 拦截非法指令参数：/{} -> \"{}\"（MITE 原生实现会直接崩服）",
                        prefix.trim(), argument);
                sender.sendChatToPlayer(ChatMessageComponent.createFromText(
                        "参数错误：/" + prefix.trim() + " 只接受一个整数，收到 \"" + argument
                                + "\"。\n（MITE 原生写法会因此崩溃，本提示由崩溃修复 mod 拦截）"));
                cir.setReturnValue(0);
            }
            return;
        }
    }
}
