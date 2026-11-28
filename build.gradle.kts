plugins {
    // 与 JEI 1.20.1 分支同源的原版 fabric-loom（JEI 15.75.x 的模块元数据由 1.17.20 构建，
    // 旧版 loom 消费会报 "Mod was built with a newer version of Loom"）
    id("fabric-loom") version("1.17.20")
}

val mod_version: String by project
val minecraft_version: String by project
val loader_version: String by project
val fabric_api_version: String by project
val jei_version: String by project
val archives_name: String by project

group = property("maven_group") as String
version = mod_version

base {
    archivesName.set("$archives_name-fabric-$minecraft_version")
}

loom {
    mixin {
        // mixin 注解处理器（构建期生成 refmap，onScroll 目标重映射到 intermediary）
        useLegacyMixinAp = true
        defaultRefmapName.set("jei_todolist.refmap.json")
    }
}

java {
    // 1.20.1 世代统一 Java 17（与主模组 build-local-17.bat 约定一致）
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(17))
    }
}

repositories {
    // JEI 发布仓库（blamejared）
    maven("https://maven.blamejared.com/") {
        name = "BlameJared"
    }
}

dependencies {
    minecraft("com.mojang:minecraft:$minecraft_version")
    mappings(loom.officialMojangMappings())
    modImplementation("net.fabricmc:fabric-loader:$loader_version")
    modImplementation("net.fabricmc.fabric-api:fabric-api:$fabric_api_version")

    // JEI：编译期只依赖公开 API；dev 运行期引入完整实现便于实机调试。
    // 附属只在客户端借 JEI 的配方索引与配方界面按钮通道，主模组保持零第三方依赖。
    modCompileOnly("mezz.jei:jei-1.20.1-common-api:$jei_version")
    modRuntimeOnly("mezz.jei:jei-1.20.1-fabric:$jei_version")
}

tasks.processResources {
    inputs.property("version", mod_version)
    filesMatching("fabric.mod.json") {
        expand(mapOf("version" to mod_version))
    }
}
