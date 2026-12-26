import org.gradle.api.file.DuplicatesStrategy
import org.gradle.api.plugins.JavaPluginExtension

plugins {
    // architectury-loom（no-remap 变体）：MC 26.1+ 去混淆，无 mappings / intermediary / refmap 链路
    id("dev.architectury.loom-no-remap")
}

val archives_name: String by project
val minecraft_version: String by project
val loader_version: String by project
val fabric_api_version: String by project
val jei_version: String by project
// JEI 构件名随线而非档（26.1.x 三档共用 jei-26.1.2-*）；单档分支不设 jei_mc 时回退 minecraft_version
val jei_mc: String = (project.findProperty("jei_mc") as String?) ?: minecraft_version
val commonProject = project(":common")

base {
    archivesName.set("$archives_name-fabric-$minecraft_version")
}

// MC 26.1+ 去混淆：mixin 直接使用官方名，不启用 legacy mixin AP、不生成 refmap

dependencies {
    minecraft("com.mojang:minecraft:$minecraft_version")
    implementation("net.fabricmc:fabric-loader:$loader_version")
    implementation("net.fabricmc.fabric-api:fabric-api:$fabric_api_version")

    implementation(project(":common"))

    // dev 运行期引入完整 JEI，便于 runClient 调试；发布 jar 不打包。
    // JEI 26.4 线不再发布到 blamejared maven，与 common 同源取本地 jar
    val jeiDevlibs = (project.findProperty("jei_devlibs") as String?)?.trim()
        ?: "../smoke-reports/20261226-addon-264-verify/jars"
    val jeiRuntimeJar = rootProject.file(jeiDevlibs).listFiles { f ->
        f.isFile && f.name.startsWith("jei-$jei_mc-fabric-") && f.name.endsWith(".jar")
    }?.maxByOrNull { it.lastModified() }
    if (jeiRuntimeJar != null) {
        runtimeOnly(files(jeiRuntimeJar))
    }
}

tasks.processResources {
    inputs.property("version", project.version)
    inputs.property("fabric_loader_dependency", providers.gradleProperty("fabric_loader_dependency").get())
    inputs.property("fabric_minecraft_dependency", providers.gradleProperty("fabric_minecraft_dependency").get())
    inputs.property("jei_dependency", providers.gradleProperty("jei_dependency").get())
    filesMatching("fabric.mod.json") {
        // 注意：expand 会把 JSON 字符串里的 \n 转成真实换行，资源文件里不要用反斜杠转义
        expand(mapOf(
            "version" to project.version,
            "fabric_loader_dependency" to providers.gradleProperty("fabric_loader_dependency").get(),
            "fabric_minecraft_dependency" to providers.gradleProperty("fabric_minecraft_dependency").get(),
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
