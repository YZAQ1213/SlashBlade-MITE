package com.slashblade.mite.mixin;

import net.minecraft.GuiRepair;
import net.minecraft.GuiTextField;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// 铁砧改名框：焦点进入时全选当前文本，第一次输入整体替换。
// MITE 的显示格式是 基础名 + ' "自定义名"'，改名只写自定义名部分，
// 所以这里不能挡住 GuiRepair 给无名物品清空输入框的 setText("")，
// 否则框里留着全名，打字后就变成 旧名+新名 拼接。
@Mixin(GuiRepair.class)
public abstract class GuiRepairMixin {

    @Shadow
    private GuiTextField itemNameField;

    @Unique
    private boolean slashblade$nameFieldWasFocused;

    @Inject(method = "mouseClicked", at = @At("TAIL"))
    private void slashblade$selectAllOnFocus(int mouseX, int mouseY, int button, CallbackInfo ci) {
        boolean focused = this.itemNameField != null && this.itemNameField.isFocused();
        if (focused && !this.slashblade$nameFieldWasFocused && this.itemNameField.getText().length() > 0) {
            this.itemNameField.setCursorPositionEnd();
            this.itemNameField.setSelectionPos(0);
        }
        this.slashblade$nameFieldWasFocused = focused;
    }
}
