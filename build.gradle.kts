plugins {
    id("java")
    id("org.jetbrains.intellij.platform") version "2.5.0"
}

group = "cn.xiuxius.embedded"
version = "1.0.2"

repositories {
    mavenCentral()
    intellijPlatform {
        defaultRepositories()
    }
}

dependencies {
    intellijPlatform {
        clion("2025.1")
//        testFramework(org.jetbrains.intellij.platform.gradle.TestFrameworkType.Platform)
        bundledPlugin("com.intellij.clion")
    }
    implementation("com.fazecast:jSerialComm:2.11.0")
    annotationProcessor("org.projectlombok:lombok:1.18.32")
    compileOnly("org.projectlombok:lombok:1.18.26")
}

intellijPlatform {
    pluginConfiguration {
        ideaVersion {
            sinceBuild = "251"
        }
        changeNotes = """
          Initial version
        """.trimIndent()
    }
}

tasks.withType<JavaCompile> {
    sourceCompatibility = "21"
    targetCompatibility = "21"
    options.encoding = "UTF-8"
}

tasks.register<Copy>("copyDependenciesToPluginLib") {
    from(configurations.runtimeClasspath)
    into(layout.buildDirectory.dir("plugin/lib"))
}

// 让 instrumentedJar 依赖复制任务，并声明输入输出
tasks.named("instrumentedJar") {
    dependsOn("copyDependenciesToPluginLib")
    inputs.files(tasks.named("copyDependenciesToPluginLib").get().outputs.files)
}

// buildPlugin 依赖复制任务，保证依赖已准备好
tasks.named("buildPlugin") {
    dependsOn("copyDependenciesToPluginLib")
}
