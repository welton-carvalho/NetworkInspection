import java.util.Properties

pluginManagement {
    includeBuild("../build-logic")
    repositories {
        gradlePluginPortal()
        google()
        mavenCentral()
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
    versionCatalogs {
        create("libs") {
            from(files("../gradle/libs.versions.toml"))
        }
    }
}

rootProject.name = "network-inspector-gradle-plugin"

// Single source of truth: GROUP / VERSION_NAME / POM_* / nexus.* come from the ROOT gradle.properties.
// They are exposed to the projects of this build as extra properties (gradle properties of this
// build, -P and ORG_GRADLE_PROJECT_* still win, see build-logic `buildProperty`).
val rootGradleProperties: Map<String, String> = Properties().apply {
    providers.fileContents(layout.rootDirectory.file("../gradle.properties")).asText.orNull
        ?.let { load(it.reader()) }
}.entries
    .associate { (key, value) -> key.toString() to value.toString() }
    .filterKeys { key ->
        key == "GROUP" || key == "VERSION_NAME" || key.startsWith("POM_") || key.startsWith("nexus.")
    }

gradle.beforeProject {
    rootGradleProperties.forEach { (key, value) ->
        if (!extensions.extraProperties.has(key)) extensions.extraProperties.set(key, value)
    }
}
