package io.github.welton_carvalho.networkinspection.gradle

import org.gradle.testkit.runner.BuildResult
import org.gradle.testkit.runner.GradleRunner
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.util.Properties
import java.util.zip.ZipFile
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val HOOK_PACKAGE = "io/github/welton_carvalho/networkinspection/inspector/hook/"

/** Builds a minimal real application with AGP. Skipped when no Android SDK is available. */
class NetworkInspectorPluginFunctionalTest {

    @get:Rule
    val folder = TemporaryFolder()

    @Test
    fun `the flag alone decides for every build type and supports the configuration cache`() {
        val project = createProject()
        val tasks = arrayOf(":app:assembleDebug", ":app:assembleRelease")

        val on = run(project, *tasks, "-PnetworkInspector.enabled=true")
        assertContains(on.output, "Configuration cache entry stored")
        // Hook references only exist if bytecode was rewritten (the stub runtime module is empty).
        // The final dex covers both project classes and external dependencies (OkHttp).
        listOf("debug/app-debug.apk", "release/app-release-unsigned.apk").forEach { apk ->
            val dex = dexContent(project, apk)
            assertContains(dex, "L${HOOK_PACKAGE}UrlConnectionHook;", message = "URL calls must be rewritten in $apk")
            assertContains(dex, "L${HOOK_PACKAGE}OkHttpHook;", message = "OkHttpClient must be hooked in $apk")
        }
        assertFlagResource(project, "true")

        val again = run(project, *tasks, "-PnetworkInspector.enabled=true")
        assertContains(again.output, "Configuration cache entry reused")

        // Absent property: off.
        run(project, *tasks)
        listOf("debug/app-debug.apk", "release/app-release-unsigned.apk").forEach { apk ->
            assertTrue(HOOK_PACKAGE !in dexContent(project, apk), "$apk must not be instrumented")
        }
        assertFlagResource(project, "false")

        assertDependency(project, "debugRuntimeClasspath")
        assertDependency(project, "releaseRuntimeClasspath")
    }

    private fun assertFlagResource(project: File, value: String) {
        val generated = project.resolve("app/build/generated").walkTopDown()
            .filter { it.isFile && it.extension == "xml" && "debug" in it.path }
            .map { it.readText() }
            .single { "netinspect_enabled" in it }
        assertContains(generated, ">$value<")
    }

    private fun assertDependency(project: File, configuration: String) {
        val output = run(project, ":app:dependencies", "--configuration", configuration).output
        val lines = output.lines().filter { "io.github.welton-carvalho:" in it }
        assertEquals(1, lines.size, output)
        assertContains(lines.single(), "io.github.welton-carvalho:network-inspector:${BuildConfig.VERSION} -> project")
    }

    /** Raw content (latin-1, to search the string pool) of all the dex files of an APK. */
    private fun dexContent(project: File, apk: String): String =
        ZipFile(project.resolve("app/build/outputs/apk/$apk")).use { zip ->
            zip.entries().asSequence()
                .filter { it.name.endsWith(".dex") }
                .joinToString("") { entry -> String(zip.getInputStream(entry).readBytes(), Charsets.ISO_8859_1) }
        }

    private fun run(project: File, vararg args: String): BuildResult =
        GradleRunner.create()
            .withProjectDir(project)
            .withPluginClasspath()
            .withArguments(*args, "--configuration-cache", "--stacktrace")
            .build()

    private fun androidSdk(): File? {
        val local = File(System.getProperty("test.localProperties"))
        val fromFile = local.takeIf { it.isFile }
            ?.let { file -> Properties().apply { file.reader().use(::load) }.getProperty("sdk.dir") }
        return listOfNotNull(fromFile, System.getenv("ANDROID_HOME")).map(::File).firstOrNull { it.isDirectory }
    }

    private fun createProject(): File {
        val sdk = androidSdk()
        assumeTrue("Android SDK not found", sdk != null)
        val root = folder.root

        fun write(path: String, content: String) {
            root.resolve(path).apply { parentFile.mkdirs() }.writeText(content.trimIndent())
        }

        write("local.properties", "sdk.dir=${sdk!!.absolutePath}")
        write(
            "gradle.properties",
            """
            org.gradle.jvmargs=-Xmx2g
            android.useAndroidX=true
            """,
        )
        write(
            "settings.gradle.kts",
            """
            dependencyResolutionManagement {
                repositories {
                    google()
                    mavenCentral()
                }
            }
            rootProject.name = "fixture"
            include(":app", ":network-inspector")
            """,
        )
        write("network-inspector/build.gradle.kts", "plugins { `java-library` }")
        write(
            "app/build.gradle.kts",
            """
            plugins {
                id("com.android.application")
                id("io.github.welton-carvalho.networkinspection")
            }

            android {
                namespace = "com.example"
                compileSdk {
                    version = release(${System.getProperty("test.compileSdk")}) {
                        minorApiLevel = ${System.getProperty("test.compileSdkMinor")}
                    }
                }
                defaultConfig { minSdk = 24 }
            }

            // How a module of this repository consumes the local projects.
            configurations.configureEach {
                resolutionStrategy.dependencySubstitution {
                    substitute(module("io.github.welton-carvalho:network-inspector"))
                        .using(project(":network-inspector"))
                }
            }

            dependencies {
                implementation("com.squareup.okhttp3:okhttp:${System.getProperty("test.okhttpVersion")}")
            }
            """,
        )
        write("app/src/main/AndroidManifest.xml", """<manifest />""")
        write(
            "app/src/main/java/com/example/Caller.java",
            """
            package com.example;

            public class Caller {
                public Object open(java.net.URL url) throws java.io.IOException {
                    return url.openConnection();
                }
            }
            """,
        )
        return root
    }
}
