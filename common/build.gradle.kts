import org.gradle.api.tasks.JavaExec
import org.gradle.api.tasks.SourceSetContainer
import org.gradle.api.tasks.testing.Test
import org.gradle.kotlin.dsl.the

plugins {
    // architectury-loom：与 fabric-loom 1.17 同代，额外支持 Forge 模块；
    // 同时可消费 JEI 15.75.x 的新版 loom 模块元数据
    id("dev.architectury.loom") version "1.17.491"
}

val archives_name: String by project
val minecraft_version: String by project
val jei_version: String by project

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

dependencies {
    minecraft("com.mojang:minecraft:$minecraft_version")
    mappings(loom.officialMojangMappings())

    // JEI：编译期只依赖公开 API（loom 负责 intermediary → named 重映射）
    modCompileOnly("mezz.jei:jei-1.20.1-common-api:$jei_version")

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
