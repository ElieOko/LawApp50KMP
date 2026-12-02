buildscript {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
    dependencies {
        // Must match [versions].kotlin in gradle/libs.versions.toml.
        val kotlinVersion = "2.3.21"
        classpath("org.jetbrains.kotlin:kotlin-build-tools-api:$kotlinVersion")
        classpath("org.jetbrains.kotlin:kotlin-build-tools-impl:$kotlinVersion")
        classpath("org.jetbrains.kotlin:kotlin-build-tools-compat:$kotlinVersion")
    }
}

plugins {
    // this is necessary to avoid the plugins to be loaded multiple times
    // in each subproject's classloader
    alias(libs.plugins.androidApplication) apply false
    alias(libs.plugins.androidMultiplatformLibrary) apply false
    alias(libs.plugins.composeMultiplatform) apply false
    alias(libs.plugins.composeCompiler) apply false
    alias(libs.plugins.kotlinMultiplatform) apply false
    alias(libs.plugins.kotlinSerialization) apply false
}

subprojects {
    listOf(
        "com.android.application",
        "com.android.library",
        "com.android.kotlin.multiplatform.library",
        "org.jetbrains.kotlin.multiplatform",
        "org.jetbrains.kotlin.plugin.compose"
    ).forEach { pluginId ->
        pluginManager.withPlugin(pluginId) {
            ensureKotlinBuildToolsClasspath()
        }
    }
}

fun Project.ensureKotlinBuildToolsClasspath() {
    val buildToolsArtifacts = listOf(
        libs.kotlin.build.tools.api,
        libs.kotlin.build.tools.impl,
        libs.kotlin.build.tools.compat,
    )
    configurations.configureEach {
        if (name.contains("kotlinBuildToolsApi", ignoreCase = true) || 
            name.contains("kotlinCompiler", ignoreCase = true) ||
            name.startsWith("detachedConfiguration")
        ) {
            val existing = dependencies.map { "${it.group}:${it.name}" }.toSet()
            buildToolsArtifacts.forEach { artifact ->
                val coordinates = "${artifact.get().module.group}:${artifact.get().module.name}"
                if (coordinates !in existing) {
                    project.dependencies.add(name, artifact)
                }
            }
        }
    }
}
