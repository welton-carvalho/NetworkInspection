package io.github.welton_carvalho.networkinspection.buildlogic

import com.android.build.api.dsl.CommonExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.getByType

/**
 * `networkinspector.android.compose`
 *
 * Applies the Kotlin Compose compiler plugin and enables `buildFeatures.compose`.
 * Works for both `com.android.library` and `com.android.application`; apply it after the
 * Android plugin (or after `networkinspector.android.library`).
 * Compose dependencies (BOM etc.) are declared by each module.
 */
public class AndroidComposeConventionPlugin : Plugin<Project> {
    override fun apply(target: Project): Unit = with(target) {
        pluginManager.apply("org.jetbrains.kotlin.plugin.compose")
        pluginManager.withPlugin("com.android.base") {
            extensions.getByType<CommonExtension>().buildFeatures.compose = true
        }
    }
}
