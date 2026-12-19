package com.todolist.jei.mixin;

import com.todolist.jei.bridge.ScreenScrollWatcher;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.input.KeyEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 原版键盘处理器混入：按键事件到达时分发给我们的事件桥。
 *
 * <p>与 {@link MouseHandlerMixin} 同一模式——悬停生成按钮（提示框展示中）时，
 * 上下方向键 / 数字键被事件桥消费（数量调整），取消原版分发（不触发 JEI 界面按键行为）；
 * 非悬停期一律放行，不影响正常游戏按键。</p>
 *
 * <p>1.21.9+ 键盘入口改签名为 {@code keyPress(long, int action, KeyEvent)}：
 * {@link KeyEvent} record 携带 key / scancode / modifiers，动作（按下 / 释放 / 重复）
 * 仍以第二参 int 传入（GLFW 回调 (window, key, scancode, action, mods) 拆分而来）。</p>
 */
@Mixin(KeyboardHandler.class)
public class KeyboardHandlerMixin {

    /**
     * 键盘事件入口：转交 {@link ScreenScrollWatcher#tryConsumeKey(int, int)}；
     * 返回 true 表示事件已被悬停调整消费，取消原版分发。
     */
    @Inject(method = "keyPress(JILnet/minecraft/client/input/KeyEvent;)V", at = @At("HEAD"), cancellable = true)
    private void jeiTodolist$keyPress(long window, int action, KeyEvent event, CallbackInfo ci) {
        if (ScreenScrollWatcher.tryConsumeKey(event.key(), action)) {
            ci.cancel();
        }
    }
}
