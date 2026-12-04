package io.github.welton_carvalho.networkinspection.gradle

import org.objectweb.asm.MethodVisitor
import org.objectweb.asm.Opcodes

/**
 * Replaces `INVOKEVIRTUAL java/net/URL.openConnection|openStream` by an `INVOKESTATIC` on
 * `UrlConnectionHook` that takes the URL as first argument (same operand stack effect).
 */
internal class UrlConnectionMethodVisitor(api: Int, next: MethodVisitor) : MethodVisitor(api, next) {

    override fun visitMethodInsn(opcode: Int, owner: String, name: String, descriptor: String, isInterface: Boolean) {
        val hookDescriptor = if (opcode == Opcodes.INVOKEVIRTUAL && owner == BytecodeContract.URL) {
            HOOK_DESCRIPTORS[name + descriptor]
        } else {
            null
        }
        if (hookDescriptor == null) {
            super.visitMethodInsn(opcode, owner, name, descriptor, isInterface)
        } else {
            super.visitMethodInsn(Opcodes.INVOKESTATIC, BytecodeContract.URL_HOOK, name, hookDescriptor, false)
        }
    }

    private companion object {
        /** `name + original descriptor` to hook descriptor. */
        val HOOK_DESCRIPTORS = mapOf(
            "openConnection()Ljava/net/URLConnection;" to
                "(Ljava/net/URL;)Ljava/net/URLConnection;",
            "openConnection(Ljava/net/Proxy;)Ljava/net/URLConnection;" to
                "(Ljava/net/URL;Ljava/net/Proxy;)Ljava/net/URLConnection;",
            "openStream()Ljava/io/InputStream;" to
                "(Ljava/net/URL;)Ljava/io/InputStream;",
        )
    }
}
