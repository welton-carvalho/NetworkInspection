// Put AGP / KGP / Compose compiler on the root build classpath once (build-logic uses them compileOnly).
// `kotlin-android` is NOT applied anywhere (AGP 9 built-in Kotlin); declaring it here only pins the
// Kotlin Gradle Plugin version used by AGP's built-in Kotlin support.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.compose) apply false
}

private val publishedModules = listOf(":network-inspector")
private val gradlePluginBuild = gradle.includedBuild("network-inspector-gradle-plugin")

tasks.register("publishAllToNexus") {
    group = "publishing"
    description = "Publishes runtime and the Gradle plugin to the 'nexus' Maven repository."
    dependsOn(publishedModules.map { "$it:publishAllPublicationsToNexusRepository" })
    dependsOn(gradlePluginBuild.task(":publishAllPublicationsToNexusRepository"))
}

tasks.register("publishAllToMavenCentral") {
    group = "publishing"
    description = "Uploads runtime and the Gradle plugin to the Maven Central Portal."
    dependsOn(publishedModules.map { "$it:publishToMavenCentral" })
    dependsOn(gradlePluginBuild.task(":publishToMavenCentral"))
}

tasks.register("publishAllToMavenLocal") {
    group = "publishing"
    description = "Publishes runtime and the Gradle plugin to the local Maven repository (~/.m2)."
    dependsOn(publishedModules.map { "$it:publishToMavenLocal" })
    dependsOn(gradlePluginBuild.task(":publishToMavenLocal"))
}
