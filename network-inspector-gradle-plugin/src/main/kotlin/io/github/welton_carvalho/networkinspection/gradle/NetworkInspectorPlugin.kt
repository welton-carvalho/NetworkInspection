package io.github.welton_carvalho.networkinspection.gradle

import com.android.build.api.dsl.CommonExtension
import com.android.build.api.instrumentation.FramesComputationMode
import com.android.build.api.instrumentation.InstrumentationScope
import com.android.build.api.variant.AndroidComponentsExtension
import com.android.build.api.variant.ApplicationAndroidComponentsExtension
import com.android.build.api.variant.ApplicationVariant
import com.android.build.api.variant.DynamicFeatureAndroidComponentsExtension
import com.android.build.api.variant.ResValue
import com.android.build.api.variant.Variant
import com.android.build.api.variant.VariantBuilder
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.provider.Provider

/**
 * Gradle plugin `io.github.welton-carvalho.networkinspection`.
 *
 * On `com.android.application` and `com.android.dynamic-feature` modules the `networkInspector.enabled`
 * flag is the only switch, for every build type:
 * - `true`: the classes (project and dependencies) are instrumented with ASM, so that OkHttp clients and
 *   `java.net.URL` connections report to the runtime, and the app is told the inspector is on;
 * - `false` (default): nothing is instrumented and the runtime stays off.
 *
 * The runtime is added to every build type. Configured through [NetworkInspectorExtension].
 */
public class NetworkInspectorPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        val extension = target.extensions.create(EXTENSION_NAME, NetworkInspectorExtension::class.java)
        extension.enabled.convention(false)
        extension.instrumentOkHttp.convention(true)
        extension.instrumentUrlConnection.convention(true)
        extension.excludePackages.convention(emptySet())
        extension.addRuntimeDependency.convention(true)

        // The Gradle property, when present, wins over the DSL value.
        val enabled: Provider<Boolean> = target.providers.gradleProperty(ENABLED_PROPERTY)
            .map { it.trim().toBoolean() }
            .orElse(extension.enabled)

        target.pluginManager.withPlugin("com.android.application") {
            configure(
                target,
                target.extensions.getByType(ApplicationAndroidComponentsExtension::class.java),
                extension,
                enabled,
            )
        }
        target.pluginManager.withPlugin("com.android.dynamic-feature") {
            configure(
                target,
                target.extensions.getByType(DynamicFeatureAndroidComponentsExtension::class.java),
                extension,
                enabled,
            )
        }
    }

    private fun <D : CommonExtension, B : VariantBuilder, V : Variant> configure(
        project: Project,
        components: AndroidComponentsExtension<D, B, V>,
        extension: NetworkInspectorExtension,
        enabled: Provider<Boolean>,
    ) {
        // finalizeDsl: the build script has been evaluated, so the extension is final.
        components.finalizeDsl { dsl ->
            if (extension.addRuntimeDependency.get()) {
                project.dependencies.add(
                    "implementation",
                    "${BuildConfig.GROUP}:${BuildConfig.RUNTIME_ARTIFACT}:${BuildConfig.VERSION}",
                )
            }
            dsl.buildFeatures.resValues = true
        }
        components.onVariants(components.selector().all()) { variant ->
            if (variant is ApplicationVariant) publishFlag(variant, enabled)
            instrument(variant, extension, enabled)
        }
    }

    /** The runtime reads this resource at startup; it overrides the `false` packaged in the library. */
    private fun publishFlag(variant: ApplicationVariant, enabled: Provider<Boolean>) {
        variant.resValues.put(
            variant.makeResValueKey("bool", ENABLED_RESOURCE),
            enabled.map { ResValue(it.toString(), "Value of $ENABLED_PROPERTY") },
        )
    }

    private fun instrument(variant: Variant, extension: NetworkInspectorExtension, enabled: Provider<Boolean>) {
        if (!enabled.get()) return
        if (!extension.instrumentOkHttp.get() && !extension.instrumentUrlConnection.get()) return

        variant.instrumentation.transformClassesWith(
            NetworkInspectorClassVisitorFactory::class.java,
            InstrumentationScope.ALL,
        ) { parameters ->
            parameters.instrumentOkHttp.set(extension.instrumentOkHttp)
            parameters.instrumentUrlConnection.set(extension.instrumentUrlConnection)
            parameters.excludePackages.set(extension.excludePackages)
            parameters.pluginVersion.set(BuildConfig.VERSION)
        }
        // The injected code adds no branches nor locals, so the original frames remain valid.
        variant.instrumentation.setAsmFramesComputationMode(FramesComputationMode.COPY_FRAMES)
    }

    private companion object {
        const val EXTENSION_NAME = "networkInspector"
        const val ENABLED_PROPERTY = "networkInspector.enabled"
        const val ENABLED_RESOURCE = "netinspect_enabled"
    }
}
