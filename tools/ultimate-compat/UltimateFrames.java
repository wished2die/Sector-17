import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Map;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;

final class UltimateFrames extends ClassWriter {
    private static final String OBJECT = "java/lang/Object";
    private final Map<String, ClassNode> classes;

    UltimateFrames(Map<String, ClassNode> classes) {
        super(COMPUTE_FRAMES);
        this.classes = classes;
    }

    private ClassNode resolve(String name) {
        if (classes.containsKey(name)) return classes.get(name);
        try (var input = ClassLoader.getSystemResourceAsStream(name + ".class")) {
            if (input == null) throw new IllegalStateException("Frame type is absent from the transformer classpath: " + name);
            var node = new ClassNode();
            new ClassReader(input).accept(node, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
            classes.put(name, node);
            return node;
        } catch (IOException error) {
            throw new UncheckedIOException(error);
        }
    }

    private boolean assignable(String expected, String current) {
        if (expected.equals(current) || expected.equals(OBJECT)) return true;
        if (current.equals(OBJECT)) return false;
        var node = resolve(current);
        if (node.superName != null && assignable(expected, node.superName)) return true;
        return node.interfaces.stream().anyMatch(parent -> assignable(expected, parent));
    }

    @Override
    protected String getCommonSuperClass(String first, String second) {
        if (assignable(first, second)) return first;
        if (assignable(second, first)) return second;
        if ((resolve(first).access & Opcodes.ACC_INTERFACE) != 0 ||
            (resolve(second).access & Opcodes.ACC_INTERFACE) != 0) return OBJECT;
        String candidate = resolve(first).superName;
        while (!assignable(candidate, second)) candidate = resolve(candidate).superName;
        return candidate;
    }
}
