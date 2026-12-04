package io.github.welton_carvalho.networkinspection.gradle

import com.android.build.api.instrumentation.AsmClassVisitorFactory
import com.android.build.api.instrumentation.ClassContext
import com.android.build.api.instrumentation.ClassData
import com.android.build.api.instrumentation.InstrumentationParameters
import org.gradle.api.provider.Property
import org.gradle.api.provider.SetProperty
import org.gradle.api.tasks.Input
import org.objectweb.asm.ClassVisitor

internal interface NetworkInspectorParameters : InstrumentationParameters {
    @get:Input
    val instrumentOkHttp: Property<Boolean>

    @get:Input
    val instrumentUrlConnection: Property<Boolean>

    @get:Input
    val excludePackages: SetProperty<String>

    /** Invalidates the transformed classes when the plugin is upgraded. */
    @get:Input
    val pluginVersion: Property<String>
}

internal abstract class NetworkInspectorClassVisitorFactory : AsmClassVisitorFactory<NetworkInspectorParameters> {

    override fun createClassVisitor(classContext: ClassContext, nextClassVisitor: ClassVisitor): ClassVisitor =
        NetworkInspectorClassVisitor(
            api = instrumentationContext.apiVersion.get(),
            next = nextClassVisitor,
            className = classContext.currentClassData.className,
            instrumentOkHttp = parameters.get().instrumentOkHttp.get(),
            instrumentUrlConnection = parameters.get().instrumentUrlConnection.get(),
        )

    override fun isInstrumentable(classData: ClassData): Boolean {
        val params = parameters.get()
        return isInstrumentableClass(
            className = classData.className,
            instrumentOkHttp = params.instrumentOkHttp.get(),
            instrumentUrlConnection = params.instrumentUrlConnection.get(),
            excludePackages = params.excludePackages.get(),
        )
    }
}
