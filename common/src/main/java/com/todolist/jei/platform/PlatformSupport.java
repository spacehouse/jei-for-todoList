package com.todolist.jei.platform;

import java.nio.file.Path;

/**
 * 加载器平台能力：把 Fabric / Forge 的差异收在这一处，common 层不直接依赖任一加载器。
 *
 * <p>各加载器入口在初始化时注册 {@link Platform} 实现；common 代码只通过静态方法访问。</p>
 */
public final class PlatformSupport {

    /**
     * 平台实现：由加载器模块提供。
     */
    public interface Platform {
        /**
         * 指定 modid 是否已加载。
         */
        boolean isModLoaded(String modId);

        /**
         * 游戏配置目录（如 .minecraft/config）。
         */
        Path getConfigDir();
    }

    /** 当前平台实现。 */
    private static volatile Platform platform;

    /**
     * 工具类不允许实例化。
     */
    private PlatformSupport() {
    }

    /**
     * 注册平台实现（加载器入口调用一次）。
     */
    public static void register(Platform implementation) {
        platform = implementation;
    }

    /**
     * 指定 modid 是否已加载；平台未初始化时返回 false。
     */
    public static boolean isModLoaded(String modId) {
        Platform current = platform;
        return current != null && current.isModLoaded(modId);
    }

    /**
     * 返回配置目录；平台未初始化时抛出异常（说明加载器入口未执行）。
     */
    public static Path getConfigDir() {
        Platform current = platform;
        if (current == null) {
            throw new IllegalStateException("PlatformSupport 尚未初始化");
        }
        return current.getConfigDir();
    }
}
