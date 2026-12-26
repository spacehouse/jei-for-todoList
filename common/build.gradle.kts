import org.gradle.api.tasks.JavaExec
import org.gradle.api.tasks.SourceSetContainer
import org.gradle.api.tasks.testing.Test
import org.gradle.kotlin.dsl.the

plugins {
    // architectury-loom（no-remap 变体）：版本统一在 settings.gradle.kts 按 loom_version 注入。
    // MC 26.1+ 已去混淆，游戏直接以官方名加载，无 mappings / intermediary / refmap 链路
    id("dev.architectury.loom-no-remap")
}

val archives_name: String by project
val minecraft_version: String by project
val jei_version: String by project
// JEI 构件名随线而非档（26.1.x 三档共用 jei-26.1.2-*）；单档分支不设 jei_mc 时回退 minecraft_version
val jei_mc: String = (project.findProperty("jei_mc") as String?) ?: minecraft_version

base {
    archivesName.set("$archives_name-common")
}

/**
 * 解析主模组公共 API jar：优先 -Ptodolist_api_jar，否则取 todolist_devlibs 下最新的 common dev jar。
 */
fun resolveMainModApiJar(): File? {
    val explicit = (project.findProperty("todolist_api_jar") as String?)?.trim()
    if (!explicit.isNullOrEmpty()) {
        return rootProject.file(explicit).takeIf { it.isFile }
    }
    val dir = rootProject.file(
        (project.findProperty("todolist_devlibs") as String?)?.trim()
            ?: "../todoList/common/build/devlibs"
    )
    if (!dir.isDirectory) {
        return null
    }
    return dir.listFiles { file ->
        file.isFile && file.name.startsWith("todolist-common-") && file.name.endsWith("-dev.jar")
    }?.maxByOrNull { it.lastModified() }
}

/**
 * 解析 JEI 编译期 jar：JEI 26.4 线起不再发布到 blamejared maven（pom/jar 均 404），
 * 改为本地 jar 供给（与 todolist_devlibs 同款范式）。默认取 jei_devlibs 目录下
 * `jei-<jei_mc>-fabric-<version>.jar`（完整 JEI jar 内含全部公开 API 类），可用
 * -Pjei_api_jar=<file> 直接指定。
 */
fun resolveJeiApiJar(): File? {
    val explicit = (project.findProperty("jei_api_jar") as String?)?.trim()
    if (!explicit.isNullOrEmpty()) {
        return rootProject.file(explicit).takeIf { it.isFile }
    }
    val dir = rootProject.file(
        (project.findProperty("jei_devlibs") as String?)?.trim()
            ?: "../smoke-reports/20261226-addon-264-verify/jars"
    )
    if (!dir.isDirectory) {
        return null
    }
    return dir.listFiles { file ->
        file.isFile && file.name.startsWith("jei-$jei_mc-fabric-") && file.name.endsWith(".jar")
    }?.maxByOrNull { it.lastModified() }
}

dependencies {
    minecraft("com.mojang:minecraft:$minecraft_version")

    // JEI：编译期只依赖公开 API（26.x 去混淆，JEI 产物即官方名，无需重映射）
    val jeiApiJar = resolveJeiApiJar()
    if (jeiApiJar == null) {
        logger.warn(
            "未找到 JEI 编译期 jar，JEI 桥接无法编译；请先按 README 下载 JEI 26.4 构件，" +
                "或用 -Pjei_api_jar=<file> / -Pjei_devlibs=<dir> 指定"
        )
    } else {
        logger.lifecycle("JEI 编译期 API: {}", jeiApiJar)
        compileOnly(files(jeiApiJar))
    }

    // 主模组公共 API（导入网络包客户端入口）；运行期可选
    val mainModApiJar = resolveMainModApiJar()
    if (mainModApiJar == null) {
        logger.warn(
            "未找到主模组 common dev jar，导入桥接无法编译；" +
                "请先构建 todoList，或用 -Ptodolist_api_jar=<file> / -Ptodolist_devlibs=<dir> 指定"
        )
    } else {
        logger.lifecycle("主模组编译期 API: {}", mainModApiJar)
        compileOnly(files(mainModApiJar))
    }

    compileOnly("org.slf4j:slf4j-api:2.0.7")
}

val sourceSets = the<SourceSetContainer>()
val mainSourceSet = sourceSets["main"]
val testSourceSet = sourceSets["test"]

tasks.register<JavaExec>("recipeTaskJsonTest") {
    group = "verification"
    description = "Run offline self-tests for RecipeImportDocumentBuilder without external test frameworks."
    classpath = files(
        mainSourceSet.output,
        testSourceSet.output,
        mainSourceSet.compileClasspath,
        testSourceSet.compileClasspath
    )
    mainClass.set("com.todolist.jei.generate.RecipeImportDocumentBuilderTestMain")
    dependsOn(tasks.named(testSourceSet.classesTaskName))
}

tasks.named("check").configure {
    dependsOn("recipeTaskJsonTest")
}

tasks.withType<Test>().configureEach {
    enabled = false
}
