import org.gradle.api.plugins.JavaPluginExtension
import org.gradle.api.tasks.compile.JavaCompile

plugins {
    java
}

val mavenGroup = property("maven_group") as String
val modVersion = property("mod_version") as String

allprojects {
    group = mavenGroup
    version = modVersion
}

subprojects {
    apply(plugin = "java")

    repositories {
        mavenCentral()
        // JEI 所在仓库置于平台仓库之前：本机网络对 maven.neoforged.net 存在 DNS 污染（连接超时会中断整条解析），
        // 而 JEI 只发布在 blamejared 上，先探 blamejared 可避免在不可达仓库上空耗
        maven("https://maven.blamejared.com/") {
            name = "BlameJared"
            content {
                // JEI 本体与 JEI 的传递依赖 mezz_config 都发布在此仓库
                includeGroup("mezz.jei")
                includeGroup("net.mezzdev.config")
            }
        }
        // loom 的本地中间产物（net.minecraft 合并 jar、remapped.* 重映射产物）由 loom 注入的
        // 本地 minecraftMaven 仓库解析，远端没有这些构件；内容过滤避免解析链在不可达仓库上超时
        maven("https://maven.fabricmc.net/") {
            name = "Fabric"
            content {
                excludeGroup("net.minecraft")
                excludeGroupByRegex("remapped\\..*")
            }
        }
        maven("https://maven.architectury.dev/") {
            name = "Architectury"
            content {
                excludeGroup("net.minecraft")
                excludeGroupByRegex("remapped\\..*")
            }
        }
        maven("https://maven.minecraftforge.net/") {
            name = "MinecraftForge"
            content {
                excludeGroup("net.minecraft")
                excludeGroupByRegex("remapped\\..*")
            }
        }
        maven("https://maven.neoforged.net/releases/") {
            name = "NeoForged"
            content {
                excludeGroup("net.minecraft")
                excludeGroupByRegex("remapped\\..*")
            }
        }
    }

    tasks.withType<JavaCompile>().configureEach {
        options.encoding = "UTF-8"
        options.release.set(21)
    }

    configure<JavaPluginExtension> {
        toolchain {
            languageVersion.set(JavaLanguageVersion.of(21))
        }
        withSourcesJar()
    }
}
