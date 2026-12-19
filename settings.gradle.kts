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
            // 插件标记（*.gradle.plugin）未必在离线缓存里；直接解析已缓存的 architectury-loom 模块
            if (requested.id.id == "dev.architectury.loom") {
                useModule("dev.architectury:architectury-loom:$loomVersion")
            }
        }
    }
    plugins {
        id("dev.architectury.loom") version loomVersion
    }
}

rootProject.name = "jei-for-todolist"

include("common")
include("fabric")
include("forge")
include("neoforge")
