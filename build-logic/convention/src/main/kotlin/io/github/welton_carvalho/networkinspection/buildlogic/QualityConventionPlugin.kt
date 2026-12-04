package io.github.welton_carvalho.networkinspection.buildlogic

import kotlinx.validation.KotlinApiBuildTask
import kotlinx.validation.KotlinApiCompareTask
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.attributes.Usage
import org.gradle.api.tasks.Copy
import org.gradle.kotlin.dsl.named
import org.gradle.kotlin.dsl.register
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile

/**
 * `networkinspector.quality`
 *
 * - binary-compatibility-validator: `apiDump` writes `<module>/api/<module>.api`, `apiCheck`
 *   (wired into `check`) compares it with the current release classes. Configure it with the
 *   regular `apiValidation { nonPublicMarkers += ... }` extension.
 * - Kover: `koverHtmlReport`, `koverXmlReport`, `koverVerify` (+ per-variant `...Debug/Release`).
 *
 * BCV only reacts to `org.jetbrains.kotlin.{jvm,android,multiplatform}`. With AGP 9 built-in Kotlin
 * the `org.jetbrains.kotlin.android` plugin is never applied (and KGP's own `abiValidation {}` is
 * not wired for built-in Kotlin either), so for Android libraries the BCV tasks are registered here
 * on top of `compileReleaseKotlin`, mirroring what BCV does for `kotlin-android`.
 */
public class QualityConventionPlugin : Plugin<Project> {
    override fun apply(target: Project): Unit = with(target) {
        pluginManager.apply("org.jetbrains.kotlinx.binary-compatibility-validator")
        pluginManager.apply("org.jetbrains.kotlinx.kover")

        pluginManager.withPlugin("com.android.library") {
            if (!pluginManager.hasPlugin("org.jetbrains.kotlin.android")) {
                registerAndroidApiTasks()
            }
        }
    }

    private fun Project.registerAndroidApiTasks() {
        val bcvRuntime = configurations.dependencyScope("bcvRuntime") {
            description = "Runtime classpath of the binary-compatibility-validator workers."
        }
        dependencies.add(bcvRuntime.name, libs.findLibrary("asm").get())
        dependencies.add(bcvRuntime.name, libs.findLibrary("asm-tree").get())
        dependencies.add(bcvRuntime.name, libs.findLibrary("kotlin-metadata-jvm").get())
        val bcvRuntimeClasspath = configurations.resolvable("bcvRuntimeClasspath") {
            extendsFrom(bcvRuntime.get())
            attributes.attribute(Usage.USAGE_ATTRIBUTE, objects.named(Usage.JAVA_RUNTIME))
        }

        val apiFileName = "$name.api"
        val projectApiFile = layout.projectDirectory.dir("api").file(apiFileName)

        val apiBuild = tasks.register<KotlinApiBuildTask>("apiBuild") {
            group = "other"
            description = "Builds the Kotlin API dump of the release variant into build/api."
            inputClassesDirs.from(
                tasks.named<KotlinCompile>("compileReleaseKotlin").flatMap { it.destinationDirectory },
            )
            outputApiFile.set(layout.buildDirectory.dir("api").map { it.file(apiFileName) })
            runtimeClasspath.from(bcvRuntimeClasspath)
        }

        val apiCheck = tasks.register<KotlinApiCompareTask>("apiCheck") {
            group = "verification"
            description = "Checks that the public API matches api/$apiFileName (run apiDump to update it)."
            this.projectApiFile.set(projectApiFile)
            generatedApiFile.set(apiBuild.flatMap { it.outputApiFile })
        }

        tasks.register<Copy>("apiDump") {
            group = "other"
            description = "Writes the current public API to api/$apiFileName."
            from(apiBuild.flatMap { it.outputApiFile })
            into(layout.projectDirectory.dir("api"))
        }

        tasks.named("check") { dependsOn(apiCheck) }
    }
}
