package io.github.welton_carvalho.networkinspection.gradle

import org.objectweb.asm.ClassVisitor
import org.objectweb.asm.MethodVisitor

/**
 * `okhttp3.OkHttpClient` only receives the constructor hook; any other class only receives the
 * `java.net.URL` call rewrites.
 */
internal class NetworkInspectorClassVisitor(
    api: Int,
    next: ClassVisitor,
    private val className: String,
    private val instrumentOkHttp: Boolean,
    private val instrumentUrlConnection: Boolean,
) : ClassVisitor(api, next) {

    override fun visitMethod(
        access: Int,
        name: String,
        descriptor: String,
        signature: String?,
        exceptions: Array<out String>?,
    ): MethodVisitor? {
        val next = super.visitMethod(access, name, descriptor, signature, exceptions) ?: return null
        return when {
            className == OKHTTP_CLIENT_CLASS_NAME ->
                if (instrumentOkHttp && name == "<init>" && descriptor == BytecodeContract.OKHTTP_BUILDER_ARG_DESC) {
                    OkHttpClientConstructorAdapter(api, next, access, name, descriptor)
                } else {
                    next
                }

            instrumentUrlConnection -> UrlConnectionMethodVisitor(api, next)
            else -> next
        }
    }
}
