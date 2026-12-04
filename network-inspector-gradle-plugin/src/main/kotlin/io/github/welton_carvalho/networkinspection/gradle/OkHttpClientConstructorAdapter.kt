package io.github.welton_carvalho.networkinspection.gradle

import org.objectweb.asm.MethodVisitor
import org.objectweb.asm.Opcodes
import org.objectweb.asm.commons.AdviceAdapter

/**
 * Calls `OkHttpHook.onClientBuilding(builder)` at the beginning of
 * `OkHttpClient.<init>(OkHttpClient.Builder)`, right after `super()` and therefore before the
 * builder's interceptors are copied into the client.
 *
 * Requires expanded frames (`ClassReader.EXPAND_FRAMES`), which AGP uses.
 */
internal class OkHttpClientConstructorAdapter(
    api: Int,
    next: MethodVisitor,
    access: Int,
    name: String,
    descriptor: String,
) : AdviceAdapter(api, next, access, name, descriptor) {

    override fun onMethodEnter() {
        loadArg(0)
        visitMethodInsn(
            Opcodes.INVOKESTATIC,
            BytecodeContract.OKHTTP_HOOK,
            BytecodeContract.OKHTTP_HOOK_METHOD,
            BytecodeContract.OKHTTP_BUILDER_ARG_DESC,
            false,
        )
    }

    override fun visitMaxs(maxStack: Int, maxLocals: Int) {
        // With COPY_FRAMES nothing recomputes max stack: reserve the slot used by the injected argument.
        super.visitMaxs(maxStack + 1, maxLocals)
    }
}
