import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    kotlin("jvm") version "2.5.0"
    kotlin("plugin.compose") version "2.5.0"
}

repositories {
    google()
    mavenCentral()
}

dependencies {
    // The game jar bundles Compose runtime/foundation/material3 and the mod API at runtime.
    compileOnly(
        files(
            "../../rwx/mod-api/build/libs/mod-api-1.2.1.jar",
            "../../rwx/desktop/build/compose/jars/RWX-windows-x64-1.2.1.jar"
        )
    )
}

kotlin {
    jvmToolchain(25)
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_25)
    }
}

tasks.withType<JavaCompile>().configureEach {
    options.release = 25
}
