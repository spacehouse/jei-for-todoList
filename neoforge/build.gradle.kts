import org.gradle.api.file.DuplicatesStrategy
import org.gradle.api.plugins.JavaPluginExtension

plugins {
    // architectury-loom（no-remap 变体）：MC 26.1+ 去混淆，无 mappings / intermediary / refmap 链路
    id("dev.architectury.loom-no-remap")
}

val archives_name: String by project
val minecraft_version: String by project
val neoforge_version: String by project
val commonProject = project(":common")

base {
    archivesName.set("$archives_name-neoforge-$minecraft_version")
}

// MC 26.1+ 去混淆：mixin 直接使用官方名，不启用 legacy mixin AP、不生成 refmap

dependencies {
    minecraft("com.mojang:minecraft:$minecraft_version")
    // NeoForge 平台由 neoForge 配置触发；不同 loom 版本的 type-safe accessor 生成方式不一致，
    // 按主模组做法做一层配置名兜底
    val neoForgeConfig = configurations.findByName("neoForge")
        ?: configurations.findByName("forge")
        ?: configurations.maybeCreate("forge")
    add(neoForgeConfig.name, "net.neoforged:neoforge:$neoforge_version")

    implementation(project(":common"))
}

tasks.processResources {
    inputs.property("version", project.version)
    inputs.property("neoforge_loader_range", providers.gradleProperty("neoforge_loader_range").get())
    inputs.property("minecraft_version_range", providers.gradleProperty("minecraft_version_range").get())
    inputs.property("jei_dependency", providers.gradleProperty("jei_dependency").get())
    filesMatching("META-INF/neoforge.mods.toml") {
        expand(mapOf(
            "version" to project.version,
            "neoforge_loader_range" to providers.gradleProperty("neoforge_loader_range").get(),
            "minecraft_version_range" to providers.gradleProperty("minecraft_version_range").get(),
            "jei_dependency" to providers.gradleProperty("jei_dependency").get()
        ))
    }
}

val commonMainOutput = commonProject.extensions
    .getByType(JavaPluginExtension::class.java)
    .sourceSets
    .getByName("main")
    .output

tasks.jar {
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
    from(commonMainOutput)
}
