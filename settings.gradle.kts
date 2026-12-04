pluginManagement {
    // Convention plugins (networkinspector.*)
    includeBuild("build-logic")
    // The ASM Gradle plugin (id "io.github.welton-carvalho.networkinspection"), resolvable by `plugins {}` blocks.
    includeBuild("network-inspector-gradle-plugin")
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "NetworkInspection"

include(":sample")
include(":network-inspector")
include(":r8-smoke")
