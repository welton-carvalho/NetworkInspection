plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.networkinspector.android.compose)
    // Adds the runtime; instruments it only when networkInspector.enabled=true (see gradle.properties).
    id("io.github.welton-carvalho.networkinspection")
}

android {
    namespace = "io.github.welton_carvalho.networkinspection.sample"
    compileSdk {
        version = release(libs.versions.compileSdk.get().toInt()) {
            minorApiLevel = libs.versions.compileSdkMinor.get().toInt()
        }
    }

    defaultConfig {
        applicationId = "io.github.welton_carvalho.networkinspection.sample"
        minSdk = libs.versions.minSdk.get().toInt()
        targetSdk = libs.versions.targetSdk.get().toInt()
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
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

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.okhttp)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui.tooling.preview)
    debugImplementation(libs.androidx.compose.ui.tooling)

    testImplementation(libs.junit)
}
