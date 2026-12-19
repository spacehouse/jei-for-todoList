import org.gradle.api.file.DuplicatesStrategy
import org.gradle.api.plugins.JavaPluginExtension

plugins {
    // architectury-loom：版本统一在 settings.gradle.kts 按 loom_version 注入
    id("dev.architectury.loom")
}

val archives_name: String by project
val minecraft_version: String by project
val loader_version: String by project
val fabric_api_version: String by project
val jei_version: String by project
val commonProject = project(":common")

base {
    archivesName.set("$archives_name-fabric-$minecraft_version")
}

loom {
    mixin {
        // mixin 在加载器模块内编译，refmap 由本模块按 Fabric 命名空间生成
        useLegacyMixinAp = true
        defaultRefmapName.set("jei_todolist.refmap.json")
    }
}

dependencies {
    minecraft("com.mojang:minecraft:$minecraft_version")
    mappings(loom.officialMojangMappings())
    modImplementation("net.fabricmc:fabric-loader:$loader_version")
    modImplementation("net.fabricmc.fabric-api:fabric-api:$fabric_api_version")
    compileOnly("net.fabricmc:sponge-mixin:0.13.3+mixin.0.8.5")
    annotationProcessor("net.fabricmc:sponge-mixin:0.13.3+mixin.0.8.5")

    implementation(project(":common", configuration = "namedElements"))

    // dev 运行期引入完整 JEI，便于 runClient 调试；发布 jar 不打包
    modRuntimeOnly("mezz.jei:jei-$minecraft_version-fabric:$jei_version")
}

tasks.processResources {
    inputs.property("version", project.version)
    filesMatching("fabric.mod.json") {
        // 注意：expand 会把 JSON 字符串里的 \n 转成真实换行，资源文件里不要用反斜杠转义
        expand(mapOf("version" to project.version))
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
