// Not published. A host app WITHOUT OkHttp, minified by R8, to check that the library and its consumer
// rules never require it. `check` builds the release APK.
plugins {
    alias(libs.plugins.android.application)
    id("io.github.welton-carvalho.networkinspection")
}

android {
    namespace = "io.github.welton_carvalho.networkinspection.r8smoke"
    compileSdk {
        version = release(libs.versions.compileSdk.get().toInt()) {
            minorApiLevel = libs.versions.compileSdkMinor.get().toInt()
        }
    }

    defaultConfig {
        applicationId = "io.github.welton_carvalho.networkinspection.r8smoke"
        minSdk = libs.versions.minSdk.get().toInt()
        targetSdk = libs.versions.targetSdk.get().toInt()
        versionCode = 1
        versionName = "1.0"
    }

    buildTypes {
        release {
            optimization {
                enable = true
            }
        }
    }

    val javaVersion = JavaVersion.toVersion(libs.versions.jvmToolchain.get().toInt())
    compileOptions {
        sourceCompatibility = javaVersion
        targetCompatibility = javaVersion
    }
}

kotlin {
    jvmToolchain(libs.versions.jvmToolchain.get().toInt())
}

// Only needed inside this repository: use the local module instead of the published artifact.
configurations.configureEach {
    resolutionStrategy.dependencySubstitution {
        substitute(module("io.github.welton-carvalho:network-inspector"))
            .using(project(":network-inspector"))
    }
}

tasks.named("check") { dependsOn("assembleRelease") }
