package com.todolist.jei.neoforge;

import com.todolist.jei.platform.PlatformSupport;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLPaths;

import java.nio.file.Path;

/**
 * NeoForge 平台入口：向 common 层注册 mod 存在性查询与配置目录。
 */
@Mod("jei_todolist")
public final class JeiTodoListNeoForge {

    /**
     * 构造时注册 NeoForge 平台实现。
     */
    public JeiTodoListNeoForge() {
        PlatformSupport.register(new PlatformSupport.Platform() {
            /**
             * 经 ModList 判断 modid 是否加载。
             */
            @Override
            public boolean isModLoaded(String modId) {
                return ModList.get().isLoaded(modId);
            }

            /**
             * NeoForge 的配置目录（.minecraft/config）。
             */
            @Override
            public Path getConfigDir() {
                return FMLPaths.CONFIGDIR.get();
            }
        });
    }
}
