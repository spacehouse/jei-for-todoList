pluginManagement {
    val loomVersion = providers.gradleProperty("loom_version").get()
    repositories {
        gradlePluginPortal()
        maven("https://maven.fabricmc.net/")
        maven("https://maven.architectury.dev/")
        maven("https://maven.minecraftforge.net/")
        maven("https://maven.neoforged.net/releases/")
    }
    resolutionStrategy {
        eachPlugin {
            // 插件标记（*.gradle.plugin）未必在离线缓存里；直接解析已缓存的 architectury-loom 模块。
            // 26.x 线用 loom-no-remap 变体（MC 26.1+ 去混淆，无 intermediary/refmap 链路）
            if (requested.id.id == "dev.architectury.loom" || requested.id.id == "dev.architectury.loom-no-remap") {
                useModule("dev.architectury:architectury-loom:$loomVersion")
            }
        }
    }
    plugins {
        id("dev.architectury.loom-no-remap") version loomVersion
    }
}

rootProject.name = "jei-for-todolist"

// 本分支只支持 MC 1.21.11（JEI 按钮 API 在 1.21.9-1.21.11 分支内仅覆盖 1.21.11），
// 加载器组合对齐主模组同分支：Fabric + NeoForge（无 Forge 线）。
include("common")
include("fabric")
include("neoforge")
