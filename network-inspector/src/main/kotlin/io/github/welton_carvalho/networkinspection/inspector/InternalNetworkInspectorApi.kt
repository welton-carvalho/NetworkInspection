package io.github.welton_carvalho.networkinspection.inspector

/**
 * Marks declarations that exist only for the Network Inspector Gradle plugin (bytecode contract).
 * They are not meant to be called by application code.
 */
@RequiresOptIn(
    level = RequiresOptIn.Level.ERROR,
    message = "Internal Network Inspector API, reserved for the Gradle plugin instrumentation.",
)
@Retention(AnnotationRetention.BINARY)
@Target(AnnotationTarget.CLASS, AnnotationTarget.FUNCTION, AnnotationTarget.PROPERTY)
public annotation class InternalNetworkInspectorApi
