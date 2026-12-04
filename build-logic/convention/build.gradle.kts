plugins {
    `kotlin-dsl`
}

group = "io.github.welton_carvalho.networkinspection.buildlogic"

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(libs.versions.jvmToolchain.get().toInt()))
}

dependencies {
    // AGP / KGP / Compose compiler plugin are put on the build classpath by the root project
    // (`apply false` in the root build.gradle.kts), so they are compileOnly here to avoid
    // loading them twice in different classloaders.
    compileOnly(libs.android.gradle.api)
    compileOnly(libs.kotlin.gradle.plugin)
    compileOnly(libs.compose.compiler.gradle.plugin)

    // Applied by the convention plugins themselves (also from the Gradle plugin included build).
    implementation(libs.maven.publish.gradle.plugin)
    implementation(libs.dokka.gradle.plugin)
    implementation(libs.binary.compatibility.validator.gradle.plugin)
    implementation(libs.kover.gradle.plugin)
}

tasks.validatePlugins {
    enableStricterValidation.set(true)
    failOnWarning.set(true)
}

gradlePlugin {
    plugins {
        register("androidLibrary") {
            id = libs.plugins.networkinspector.android.library.get().pluginId
            implementationClass = "io.github.welton_carvalho.networkinspection.buildlogic.AndroidLibraryConventionPlugin"
        }
        register("androidCompose") {
            id = libs.plugins.networkinspector.android.compose.get().pluginId
            implementationClass = "io.github.welton_carvalho.networkinspection.buildlogic.AndroidComposeConventionPlugin"
        }
        register("publish") {
            id = libs.plugins.networkinspector.publish.get().pluginId
            implementationClass = "io.github.welton_carvalho.networkinspection.buildlogic.PublishConventionPlugin"
        }
        register("quality") {
            id = libs.plugins.networkinspector.quality.get().pluginId
            implementationClass = "io.github.welton_carvalho.networkinspection.buildlogic.QualityConventionPlugin"
        }
    }
}
