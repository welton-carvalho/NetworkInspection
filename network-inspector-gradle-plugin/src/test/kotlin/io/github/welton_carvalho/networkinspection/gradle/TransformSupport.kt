package io.github.welton_carvalho.networkinspection.gradle

import org.objectweb.asm.ClassReader
import org.objectweb.asm.ClassWriter
import org.objectweb.asm.Opcodes
import org.objectweb.asm.tree.ClassNode
import org.objectweb.asm.tree.MethodInsnNode
import org.objectweb.asm.util.CheckClassAdapter
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.net.URL
import java.net.URLClassLoader
import kotlin.test.assertEquals

/** Same reader/writer flags AGP uses with `FramesComputationMode.COPY_FRAMES`. */
fun transform(
    original: ByteArray,
    instrumentOkHttp: Boolean = true,
    instrumentUrlConnection: Boolean = true,
): ByteArray {
    val reader = ClassReader(original)
    val className = reader.className.replace('/', '.')
    if (!isInstrumentableClass(className, instrumentOkHttp, instrumentUrlConnection, emptySet())) return original
    val writer = ClassWriter(reader, 0)
    reader.accept(
        NetworkInspectorClassVisitor(Opcodes.ASM9, writer, className, instrumentOkHttp, instrumentUrlConnection),
        ClassReader.EXPAND_FRAMES,
    )
    return writer.toByteArray()
}

fun assertVerifies(bytes: ByteArray, loader: ClassLoader) {
    val report = StringWriter()
    CheckClassAdapter.verify(ClassReader(bytes), loader, false, PrintWriter(report))
    assertEquals("", report.toString())
}

/** `owner.name descriptor` of every method call made by the method [name] [descriptor]. */
fun calls(bytes: ByteArray, name: String? = null, descriptor: String? = null): List<String> {
    val node = ClassNode()
    ClassReader(bytes).accept(node, 0)
    return node.methods
        .filter { (name == null || it.name == name) && (descriptor == null || it.desc == descriptor) }
        .flatMap { it.instructions.toArray().filterIsInstance<MethodInsnNode>() }
        .map { "${it.opcode} ${it.owner}.${it.name}${it.desc}" }
}

val testClasspath: List<File> =
    System.getProperty("java.class.path").split(File.pathSeparator).map(::File)

/**
 * Isolated loader (parent = JDK only) that transforms every class on load, like AGP does at build time.
 * The JVM bytecode verifier checks the result when the class is linked.
 */
class TransformingClassLoader(classpath: List<File>) :
    URLClassLoader(classpath.map { it.toURI().toURL() }.toTypedArray<URL>(), getPlatformClassLoader()) {

    val transformed = mutableMapOf<String, ByteArray>()

    override fun findClass(name: String): Class<*> {
        val resource = findResource(name.replace('.', '/') + ".class") ?: throw ClassNotFoundException(name)
        val original = resource.openStream().use { it.readBytes() }
        // The hooks themselves play the role of the (excluded) runtime library.
        val bytes = transform(original)
        if (!bytes.contentEquals(original)) transformed[name] = bytes
        return defineClass(name, bytes, 0, bytes.size)
    }

    fun staticList(className: String): List<*> =
        loadClass(className).getField("calls").get(null) as List<*>
}
