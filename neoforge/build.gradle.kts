import org.gradle.api.file.DuplicatesStrategy
import org.gradle.api.plugins.JavaPluginExtension

plugins {
    // architectury-loom：版本统一在 settings.gradle.kts 按 loom_version 注入
    id("dev.architectury.loom")
}

val archives_name: String by project
val minecraft_version: String by project
val neoforge_version: String by project
val commonProject = project(":common")

base {
    archivesName.set("$archives_name-neoforge-$minecraft_version")
}

loom {
    mixin {
        // mixin 在加载器模块内编译；NeoForge 运行时使用 official(mojmap) 命名空间，与编译命名空间一致
        useLegacyMixinAp = true
        defaultRefmapName.set("jei_todolist.refmap.json")
    }
}

dependencies {
    minecraft("com.mojang:minecraft:$minecraft_version")
    mappings(loom.officialMojangMappings())
    // NeoForge 平台由 neoForge 配置触发；不同 loom 版本的 type-safe accessor 生成方式不一致，
    // 按主模组做法做一层配置名兜底
    val neoForgeConfig = configurations.findByName("neoForge")
        ?: configurations.findByName("forge")
        ?: configurations.maybeCreate("forge")
    add(neoForgeConfig.name, "net.neoforged:neoforge:$neoforge_version")

    implementation(project(":common", configuration = "namedElements"))

    compileOnly("net.fabricmc:sponge-mixin:0.16.5+mixin.0.8.7")
    annotationProcessor("net.fabricmc:sponge-mixin:0.16.5+mixin.0.8.7")
}

tasks.processResources {
    inputs.property("version", project.version)
    filesMatching("META-INF/neoforge.mods.toml") {
        expand(mapOf("version" to project.version))
    }
}

tasks.named("build") {
    dependsOn("remapJar")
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
