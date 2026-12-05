package com.todolist.jei.button;

import mezz.jei.api.gui.IRecipeLayoutDrawable;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * 配方布局 → 目标数量 的共享状态：生成按钮的悬浮提示实时读取，滚轮 / 上下方向键 / 数字键调整，
 * 点击按当前数量生成。
 *
 * <p>按布局对象弱引用持有，布局关闭后自动可回收；数量默认 1，范围 [1, 99,999,999]。
 * 同时承载悬停会话（悬浮提示每帧续期，会话中断后重悬停时数量重置 1）与数字输入缓冲
 * （1.5s 内连输的数字按十进制拼接，如 "1"、"6" → 16）。
 * 正常读写发生在客户端渲染线程，容器与热点字段保留基础线程安全防御。</p>
 */
public final class RecipeQuantityState {

    /** 数量下限。 */
    private static final int MIN = 1;

    /** 数量上限（8 位十进制全覆盖；乘法侧另用 long 运算 + int 上限钳制防溢出）。 */
    private static final int MAX = 99_999_999;

    /** 悬停存活窗口（毫秒）：悬浮提示每帧续期，窗口过期即视为离开（重悬停时重置数量）。 */
    public static final long HOVER_ALIVE_MS = 300;

    /** 数字输入缓冲的空闲超时（毫秒）：超时后下一个数字重新开始拼接。 */
    public static final long DIGIT_IDLE_MS = 1500;

    /** 按布局弱引用的数量表。 */
    private final Map<IRecipeLayoutDrawable<?>, Integer> quantities =
        Collections.synchronizedMap(new WeakHashMap<>());

    /** 悬停组最后一次续期的时间戳（毫秒）。 */
    private volatile long lastHoverMs;

    /** 当前悬停的布局（滚轮 / 按键增减的作用对象）。 */
    private volatile IRecipeLayoutDrawable<?> hoveredLayout;

    /** 数字输入缓冲（-1 = 无输入中）。 */
    private int digitBuffer = -1;

    /** 最后一个数字输入的时间戳（毫秒）。 */
    private long lastDigitMs;

    /**
     * 私有构造：通过 {@link #create()} 创建实例。
     */
    private RecipeQuantityState() {
    }

    /**
     * 创建共享状态实例（每个 JEI 插件一份）。
     */
    public static RecipeQuantityState create() {
        return new RecipeQuantityState();
    }

    /**
     * 悬停续期：悬浮提示每帧调用。检测到新悬停会话（离开超窗口后重悬停）时，
     * 该布局的数量重置为 1 并清空数字缓冲（数量只在悬停存活期有效）。
     */
    public void touchHover(IRecipeLayoutDrawable<?> layout) {
        long now = System.currentTimeMillis();
        boolean newSession = now - this.lastHoverMs > HOVER_ALIVE_MS;
        this.lastHoverMs = now;
        this.hoveredLayout = layout;
        if (newSession) {
            this.quantities.put(layout, MIN);
            this.digitBuffer = -1;
        }
    }

    /**
     * 悬停是否存活（提示框正在展示）。
     */
    public boolean isHoverAlive() {
        return System.currentTimeMillis() - this.lastHoverMs < HOVER_ALIVE_MS;
    }

    /**
     * 以滚轮 / 方向键步长调整当前悬停布局的数量（delta 为 ±1），结果钳制在 [1, 99,999,999]；
     * 调整会清空数字输入缓冲（切换调整方式）。无悬停布局时不做任何事。
     */
    public void addHovered(int delta) {
        IRecipeLayoutDrawable<?> layout = this.hoveredLayout;
        if (layout == null) {
            return;
        }
        long next = (long) get(layout) + delta;
        int clamped = (int) Math.max(MIN, Math.min(MAX, next));
        quantities.put(layout, clamped);
        this.digitBuffer = -1;
    }

    /**
     * 数字键输入：1.5s 内连输按十进制拼接（"1"、"6" → 16），超时重新开始；
     * 结果写入当前悬停布局的数量（钳制在 [1, 99,999,999]）。无悬停布局时不做任何事。
     *
     * @param digit 0 ~ 9
     */
    public void typeDigitHovered(int digit) {
        IRecipeLayoutDrawable<?> layout = this.hoveredLayout;
        if (layout == null) {
            return;
        }
        long now = System.currentTimeMillis();
        long base = (this.digitBuffer < 0 || now - this.lastDigitMs > DIGIT_IDLE_MS) ? 0L : this.digitBuffer;
        this.digitBuffer = (int) Math.min(MAX, base * 10L + digit);
        quantities.put(layout, Math.max(MIN, this.digitBuffer));
        this.lastDigitMs = now;
    }

    /**
     * 读取布局当前数量（无记录时为 1）。
     */
    public int get(IRecipeLayoutDrawable<?> layout) {
        return quantities.getOrDefault(layout, MIN);
    }
}
