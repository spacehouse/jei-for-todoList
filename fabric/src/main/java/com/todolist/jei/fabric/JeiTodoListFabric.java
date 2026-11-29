package com.todolist.jei.fabric;

import com.todolist.jei.platform.PlatformSupport;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Path;

/**
 * Fabric 平台初始化：向 common 层注册 mod 存在性查询与配置目录。
 */
public final class JeiTodoListFabric implements ModInitializer {

    /**
     * 注册 Fabric 平台实现。
     */
    @Override
    public void onInitialize() {
        PlatformSupport.register(new PlatformSupport.Platform() {
            /**
             * 经 FabricLoader 判断 modid 是否加载。
             */
            @Override
            public boolean isModLoaded(String modId) {
                return FabricLoader.getInstance().isModLoaded(modId);
            }

            /**
             * Fabric 的配置目录（.minecraft/config）。
             */
            @Override
            public Path getConfigDir() {
                return FabricLoader.getInstance().getConfigDir();
            }
        });
    }
}
