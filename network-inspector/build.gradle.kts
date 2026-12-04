plugins {
    alias(libs.plugins.networkinspector.android.library)
    alias(libs.plugins.networkinspector.android.compose)
    alias(libs.plugins.networkinspector.publish)
    alias(libs.plugins.networkinspector.quality)
}

android {
    namespace = "io.github.welton_carvalho.networkinspection.inspector"
    resourcePrefix = "netinspect_"
}

// Compose emits public `ComposableSingletons` classes for internal files: they are not API.
tasks.withType<kotlinx.validation.KotlinApiBuildTask>().configureEach {
    ignoredPackages.add("io.github.welton_carvalho.networkinspection.inspector.internal")
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.startup.runtime)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.collections.immutable)

    // Compose UI types are part of the public API (theme tokens, overlay).
    api(platform(libs.androidx.compose.bom))
    api(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.core)
    implementation(libs.androidx.compose.ui.tooling.preview)
    debugImplementation(libs.androidx.compose.ui.tooling)

    // OkHttp is provided by the host app (API compatible with 4.12+).
    compileOnly(libs.okhttp)

    testImplementation(libs.junit)
    testImplementation(libs.kotlin.test)
    testImplementation(libs.mockk)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.okhttp)
    testImplementation(libs.okhttp.mockwebserver3)
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
