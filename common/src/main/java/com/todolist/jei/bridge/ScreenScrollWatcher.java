package com.todolist.jei.bridge;

import com.mojang.blaze3d.platform.InputConstants;
import com.todolist.jei.button.RecipeQuantityState;

/**
 * 输入事件桥：原版 {@code MouseHandler.onScroll} 与 {@code KeyboardHandler.keyPress} 的 mixin
 * 由此分发。悬停生成按钮（提示框展示中）时消费滚轮 / 上下方向键 / 数字键：
 * 滚轮与方向键 ±1 调整数量（方向键按住时经 REPEAT 连续调整），数字键 1.5s 内连输按
 * 十进制拼接（"1"、"6" → 16）；事件被消费时调用方取消原版分发（不触发 JEI 翻页 / 搜索框）。
 * 非悬停期一律放行原版行为。
 *
 * <p>26.3 起 MC 输入层切换为 SDL，org.lwjgl.glfw 不再可用：键码与动作常量改用
 * {@link InputConstants}（SDL 扫描码域，与 vanilla {@code KeyMapping} 同域——mixin 侧传
 * {@code KeyEvent.shortcutKey()}）。</p>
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
     * 数字键：写入数字输入缓冲（1.5s 内连输十进制拼接）。其余按键一律放行。</p>
     *
     * @param key    键码（SDL 扫描码域，即 {@code KeyEvent.shortcutKey()} / InputConstants 域）
     * @param action 动作（{@link InputConstants#RELEASE} = 释放，{@link InputConstants#PRESS} = 按下，
     *               {@link InputConstants#REPEAT} = 长按重复）
     * @return true = 已消费，调用方应取消原版分发；false = 放行
     */
    public static boolean tryConsumeKey(int key, int action) {
        RecipeQuantityState s = state;
        if (s == null || !s.isHoverAlive()) {
            return false;
        }
        if (action == InputConstants.RELEASE) {
            return false;
        }
        switch (key) {
            case KEY_UP_VALUE:
                s.addHovered(1);
                return true;
            case KEY_DOWN_VALUE:
                s.addHovered(-1);
                return true;
            default:
                int digit = digitOf(key);
                if (digit >= 0 && action == InputConstants.PRESS) {
                    s.typeDigitHovered(digit);
                    return true;
                }
                return false;
        }
    }

    /** 方向键常量：switch 的 case 要求编译期常量，转发 InputConstants 的 SDL 扫描码值。 */
    private static final int KEY_UP_VALUE = InputConstants.KEY_UP;
    private static final int KEY_DOWN_VALUE = InputConstants.KEY_DOWN;

    /**
     * 键码 → 数字（0-9）；其余返回 -1。
     *
     * <p>SDL 扫描码域里数字键非 ASCII 顺序（KEY_1=30…KEY_9=38、KEY_0=39），
     * 逐键判等而非区间减法；小键盘数字在 SDL 键盘域经 NumLock 归一为同一批键码，
     * 无独立 KP 常量可判。</p>
     */
    private static int digitOf(int key) {
        if (key == InputConstants.KEY_0) {
            return 0;
        }
        if (key >= InputConstants.KEY_1 && key <= InputConstants.KEY_9) {
            return key - InputConstants.KEY_1 + 1;
        }
        return -1;
    }
}
