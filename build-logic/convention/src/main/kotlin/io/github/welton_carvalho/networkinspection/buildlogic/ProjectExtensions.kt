package io.github.welton_carvalho.networkinspection.buildlogic

import org.gradle.api.Project
import org.gradle.api.artifacts.VersionCatalog
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.kotlin.dsl.getByType

internal val Project.libs: VersionCatalog
    get() = extensions.getByType<VersionCatalogsExtension>().named("libs")

internal fun VersionCatalog.versionOf(alias: String): String =
    findVersion(alias).orElseThrow { IllegalStateException("Version '$alias' not found in libs.versions.toml") }
        .requiredVersion

/**
 * Reads a build property. Looks at Gradle properties first (gradle.properties, -P, ORG_GRADLE_PROJECT_*)
 * and falls back to extra properties (the Gradle plugin included build injects the root
 * `gradle.properties` as extras, so GROUP/VERSION_NAME/POM_* have a single source of truth).
 */
internal fun Project.buildProperty(name: String): String? =
    providers.gradleProperty(name).orNull
        ?: extensions.extraProperties.takeIf { it.has(name) }?.get(name)?.toString()

internal fun Project.requiredBuildProperty(name: String): String =
    buildProperty(name) ?: error("Missing required property '$name' (define it in the root gradle.properties)")
