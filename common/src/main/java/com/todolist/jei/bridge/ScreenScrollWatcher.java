package com.todolist.jei.bridge;

import com.todolist.jei.button.RecipeQuantityState;
import org.lwjgl.glfw.GLFW;

/**
 * 输入事件桥：原版 {@code MouseHandler.onScroll} 与 {@code KeyboardHandler.keyPress} 的 mixin
 * 由此分发。悬停生成按钮（提示框展示中）时消费滚轮 / 上下方向键 / 数字键：
 * 滚轮与方向键 ±1 调整数量（方向键按住时经 GLFW REPEAT 连续调整），数字键 1.5s 内连输按
 * 十进制拼接（"1"、"6" → 16）；事件被消费时调用方取消原版分发（不触发 JEI 翻页 / 搜索框）。
 * 非悬停期一律放行原版行为。
 */
public final class ScreenScrollWatcher {

    /** 与生成按钮共享的数量状态（插件注册阶段挂接）。 */
    private static volatile RecipeQuantityState state;

    /**
     * 工具类不允许实例化。
     */
    private ScreenScrollWatcher() {
    }

    /**
     * 挂接共享数量状态（插件注册阶段调用一次）。
     */
    public static void register(RecipeQuantityState quantityState) {
        state = quantityState;
    }

    /**
     * 尝试消费一次滚轮事件。
     *
     * @return true = 已消费（悬停提示框展示中，数量已调整），调用方应取消原版分发；
     *         false = 不处理（非悬停期），放行原版行为
     */
    public static boolean tryConsumeScroll(long window, double xAmount, double yAmount) {
        RecipeQuantityState s = state;
        if (s == null || !s.isHoverAlive()) {
            return false;
        }
        int delta = yAmount > 0 ? 1 : (yAmount < 0 ? -1 : 0);
        if (delta != 0) {
            s.addHovered(delta);
        }
        return true;
    }

    /**
     * 尝试消费一次键盘事件（仅在悬停提示框展示中生效）。
     *
     * <p>上 / 下方向键：±1 调整（PRESS 与 REPEAT 均生效，按住可连续调整）；
     * 数字键（主键盘 0-9 与小键盘 0-9）：写入数字输入缓冲（1.5s 内连输十进制拼接）。
     * 其余按键一律放行。</p>
     *
     * @param key    GLFW 键码
     * @param action GLFW 动作（0 = 释放，1 = 按下，2 = 长按重复）
     * @return true = 已消费，调用方应取消原版分发；false = 放行
     */
    public static boolean tryConsumeKey(int key, int action) {
        RecipeQuantityState s = state;
        if (s == null || !s.isHoverAlive()) {
            return false;
        }
        if (action == GLFW.GLFW_RELEASE) {
            return false;
        }
        switch (key) {
            case GLFW.GLFW_KEY_UP:
                s.addHovered(1);
                return true;
            case GLFW.GLFW_KEY_DOWN:
                s.addHovered(-1);
                return true;
            default:
                int digit = digitOf(key);
                if (digit >= 0 && action == GLFW.GLFW_PRESS) {
                    s.typeDigitHovered(digit);
                    return true;
                }
                return false;
        }
    }

    /**
     * GLFW 键码 → 数字（0-9）；主键盘数字键 48-57、小键盘数字键 320-329，其余返回 -1。
     */
    private static int digitOf(int key) {
        if (key >= GLFW.GLFW_KEY_0 && key <= GLFW.GLFW_KEY_9) {
            return key - GLFW.GLFW_KEY_0;
        }
        if (key >= GLFW.GLFW_KEY_KP_0 && key <= GLFW.GLFW_KEY_KP_9) {
            return key - GLFW.GLFW_KEY_KP_0;
        }
        return -1;
    }
}
