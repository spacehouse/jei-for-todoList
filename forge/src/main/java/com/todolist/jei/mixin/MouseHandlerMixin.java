package com.todolist.jei.mixin;

import com.todolist.jei.bridge.ScreenScrollWatcher;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 原版鼠标处理器混入：滚轮事件到达时分发给我们的事件桥。
 *
 * <p>背景：fabric-screen-api 的 ScreenMouseEvents 滚动事件在本环境不可靠
 * （1.20.1 事件链路实测不触发），故改为直接混入原版 {@code MouseHandler.onScroll}
 * ——悬停生成按钮（提示框展示中）时消费滚轮事件并调整数量倍率，
 * 同时取消原版分发（JEI 配方列表不会翻页）。</p>
 */
@Mixin(MouseHandler.class)
public class MouseHandlerMixin {

    /**
     * 滚轮事件入口：转交 {@link ScreenScrollWatcher#tryConsumeScroll(long, double, double)}；
     * 返回 true 表示事件已被悬停调整消费，取消原版分发。
     */
    @Inject(method = "onScroll(JDD)V", at = @At("HEAD"), cancellable = true)
    private void jeiTodolist$onScroll(long window, double xAmount, double yAmount, CallbackInfo ci) {
        org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger("jei_todolist.mixin");
        boolean consumed = ScreenScrollWatcher.tryConsumeScroll(window, xAmount, yAmount);
        log.info("[jei_todolist] onScroll fired w={} y={} consumed={}", window, yAmount, consumed);
        if (consumed) {
            ci.cancel();
        }
    }
}
