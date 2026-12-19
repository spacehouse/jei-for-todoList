import org.gradle.api.file.DuplicatesStrategy
import org.gradle.api.plugins.JavaPluginExtension

plugins {
    // architectury-loom：版本统一在 settings.gradle.kts 按 loom_version 注入
    id("dev.architectury.loom")
}

val archives_name: String by project
val minecraft_version: String by project
val forge_version: String by project
val commonProject = project(":common")

base {
    archivesName.set("$archives_name-forge-$minecraft_version")
}

loom {
    forge {
        // Forge 1.20.1 通过 MANIFEST.MF 的 MixinConfigs 加载 mixin，并由此触发 refmap 写入
        mixinConfig("jei_todolist.mixins.json")
    }
    mixin {
        // mixin 在加载器模块内编译，refmap 由本模块按 Forge（SRG）命名空间生成
        useLegacyMixinAp = true
        defaultRefmapName.set("jei_todolist.refmap.json")
    }
}

dependencies {
    minecraft("com.mojang:minecraft:$minecraft_version")
    mappings(loom.officialMojangMappings())
    // 用字符串配置名添加 Forge 依赖：不同 loom 版本的 type-safe accessor 生成方式不一致
    add("forge", "net.minecraftforge:forge:$minecraft_version-$forge_version")

    implementation(project(":common", configuration = "namedElements"))

    compileOnly("net.fabricmc:sponge-mixin:0.13.3+mixin.0.8.5")
    annotationProcessor("net.fabricmc:sponge-mixin:0.13.3+mixin.0.8.5")

    // Forge 的 FML 类在 userdev 依赖里不总是可见，按主模组做法显式补编译期依赖
    compileOnly("net.minecraftforge:fmlloader:$minecraft_version-$forge_version")
    compileOnly("net.minecraftforge:javafmllanguage:$minecraft_version-$forge_version")
    compileOnly("net.minecraftforge:eventbus:6.0.5")
    compileOnly("org.slf4j:slf4j-api:2.0.7")
}

tasks.processResources {
    inputs.property("version", project.version)
    filesMatching("META-INF/mods.toml") {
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
