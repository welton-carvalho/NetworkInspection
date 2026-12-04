package io.github.welton_carvalho.networkinspection.buildlogic

import com.android.build.api.dsl.LibraryExtension
import org.gradle.api.JavaVersion
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinAndroidProjectExtension

/**
 * `networkinspector.android.library`
 *
 * - `com.android.library` with AGP 9 built-in Kotlin (no `org.jetbrains.kotlin.android` plugin).
 * - compileSdk / minSdk / JVM toolchain from the version catalog.
 * - `explicitApi()` strict mode through the `kotlin {}` extension registered by AGP built-in Kotlin.
 * - `consumer-rules.pro` shipped to consumers, unit tests with Android resources.
 *
 * Modules still set `android { namespace = ...; resourcePrefix = ... }` themselves.
 */
public class AndroidLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project): Unit = with(target) {
        pluginManager.apply("com.android.library")

        val jvmToolchain = libs.versionOf("jvmToolchain").toInt()
        val javaVersion = JavaVersion.toVersion(jvmToolchain)

        extensions.configure<LibraryExtension> {
            compileSdk {
                version = release(libs.versionOf("compileSdk").toInt()) {
                    minorApiLevel = libs.versionOf("compileSdkMinor").toInt()
                }
            }
            defaultConfig {
                minSdk = libs.versionOf("minSdk").toInt()
                testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
                consumerProguardFiles("consumer-rules.pro")
            }
            compileOptions {
                sourceCompatibility = javaVersion
                targetCompatibility = javaVersion
            }
            testOptions {
                unitTests {
                    isIncludeAndroidResources = true
                }
            }
        }

        extensions.configure<KotlinAndroidProjectExtension> {
            explicitApi()
            jvmToolchain(jvmToolchain)
            compilerOptions {
                jvmTarget.set(JvmTarget.fromTarget(jvmToolchain.toString()))
            }
        }
    }
}
