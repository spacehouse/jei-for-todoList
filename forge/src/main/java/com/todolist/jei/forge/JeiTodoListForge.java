package com.todolist.jei.forge;

import com.todolist.jei.platform.PlatformSupport;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLPaths;

import java.nio.file.Path;

/**
 * Forge 平台入口：向 common 层注册 mod 存在性查询与配置目录。
 */
@Mod("jei_todolist")
public final class JeiTodoListForge {

    /**
     * 构造时注册 Forge 平台实现。
     */
    public JeiTodoListForge() {
        PlatformSupport.register(new PlatformSupport.Platform() {
            /**
             * 经 ModList 判断 modid 是否加载。
             */
            @Override
            public boolean isModLoaded(String modId) {
                return ModList.get().isLoaded(modId);
            }

            /**
             * Forge 的配置目录（.minecraft/config）。
             */
            @Override
            public Path getConfigDir() {
                return FMLPaths.CONFIGDIR.get();
            }
        });
    }
}
