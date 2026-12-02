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
        "com.android.kotlin.multiplatform.library",
        "org.jetbrains.kotlin.multiplatform",
        "org.jetbrains.kotlin.plugin.compose",
    ).forEach { pluginId ->
        pluginManager.withPlugin(pluginId) {
            ensureKotlinBuildToolsCompat()
        }
    }
}

/**
 * Kotlin 2.3's Build Tools API loads [org.jetbrains.kotlin.buildtools.internal.compat.KotlinToolchainsV1Adapter]
 * from kotlin-build-tools-compat. AGP 9's built-in Kotlin does not always put that JAR on
 * kotlinBuildToolsApiClasspath.
 *
 * Do not put kotlin-build-tools-impl (or cri-impl) on the Gradle script / plugin classpath:
 * impl pulls kotlin-compiler-embeddable and kotlin-build-tools-cri-impl, and Gradle 9's
 * InstrumentationAnalysisTransform then fails with "Hash for artifact ... is null".
 * KGP loads impl itself in an isolated ClassLoader.
 */
fun Project.ensureKotlinBuildToolsCompat() {
    configurations.matching { it.name == "kotlinBuildToolsApiClasspath" }.configureEach {
        val alreadyPresent = dependencies.any { dependency ->
            dependency.group == "org.jetbrains.kotlin" &&
                dependency.name == "kotlin-build-tools-compat"
        }
//        if (!alreadyPresent) {
//            dependencies.add(name, libs.kotlin.build.tools.compat)
//        }
    }
}
