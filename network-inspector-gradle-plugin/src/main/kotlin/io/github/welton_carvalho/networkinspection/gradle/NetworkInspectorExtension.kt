package io.github.welton_carvalho.networkinspection.gradle

import org.gradle.api.provider.Property
import org.gradle.api.provider.SetProperty

/**
 * ```
 * networkInspector {
 *     enabled.set(false)
 *     instrumentOkHttp.set(true)
 *     instrumentUrlConnection.set(true)
 *     excludePackages.set(setOf("com.example.untouched"))
 *     addRuntimeDependency.set(true)
 * }
 * ```
 */
public abstract class NetworkInspectorExtension {
    /**
     * The only switch, default `false`, applied to every build type, release included.
     * Overridden by the Gradle property `networkInspector.enabled=<true|false>`.
     */
    public abstract val enabled: Property<Boolean>

    /** Hooks the `okhttp3.OkHttpClient` constructor, default `true`. */
    public abstract val instrumentOkHttp: Property<Boolean>

    /** Rewrites `URL.openConnection` / `URL.openStream` calls, default `true`. */
    public abstract val instrumentUrlConnection: Property<Boolean>

    /** Additional package (or fully qualified class) names that must not be instrumented. */
    public abstract val excludePackages: SetProperty<String>

    /**
     * Adds `network-inspector` to the app, default `true`. When `false` the consumer must declare it,
     * otherwise the instrumented code fails at runtime with `NoClassDefFoundError`.
     */
    public abstract val addRuntimeDependency: Property<Boolean>
}
