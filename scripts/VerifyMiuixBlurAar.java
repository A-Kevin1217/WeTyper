import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.jar.JarEntry;
import java.util.jar.JarInputStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TryCatchBlockNode;
import org.objectweb.asm.tree.VarInsnNode;


/** Verifies the fail-closed guards embedded in the checked-in miuix-blur AAR. */
public final class VerifyMiuixBlurAar {
    private static final String DRAW_NODE =
            "top/yukonga/miuix/kmp/blur/DrawBackdropNode.class";
    private static final String LAYER_NODE =
            "top/yukonga/miuix/kmp/blur/LayerBackdropNode.class";
    private static final String RUNTIME_OWNER =
            "dev/ujhhgtg/wekit/ui/content/liquid/LiquidShaderRuntime";
    private static final String RUNTIME_METHOD = "disableBackdropFromDependency";
    private static final String RUNTIME_DESCRIPTOR =
            "(Ljava/lang/String;Ljava/lang/Throwable;)V";
    private static final Map<String, Guard> EXPECTED = expectedGuards();

    private VerifyMiuixBlurAar() {}

    public static void main(String[] args) throws Exception {
        if (args.length != 1) {
            throw new IllegalArgumentException("Usage: VerifyMiuixBlurAar PATCHED_AAR");
        }

        Map<String, byte[]> aar = readZip(Files.newInputStream(Path.of(args[0])));
        verifyMetadata(aar.get("META-INF/wetyper-miuix-blur-patch.properties"));
        byte[] classesJar = requireEntry(aar, "classes.jar");
        Map<String, byte[]> classes = readJar(classesJar);

        List<String> verified = new ArrayList<>();
        for (Map.Entry<String, Guard> entry : EXPECTED.entrySet()) {
            String qualifiedMethod = entry.getKey();
            int separator = qualifiedMethod.indexOf('#');
            String classEntry = qualifiedMethod.substring(0, separator);
            String methodKey = qualifiedMethod.substring(separator + 1);
            verifyGuard(classEntry, requireEntry(classes, classEntry), methodKey, entry.getValue());
            verified.add(qualifiedMethod);
        }

        verified.sort(String::compareTo);
        System.out.println("Verified " + verified.size() + " miuix-blur guards:");
        verified.forEach(method -> System.out.println("  " + method));
    }

    private static void verifyMetadata(byte[] bytes) throws Exception {
        if (bytes == null) {
            throw new IllegalStateException("Patch metadata is missing");
        }
        Properties properties = new Properties();
        try (InputStream input = new ByteArrayInputStream(bytes)) {
            properties.load(input);
        }
        if (!"miuix-blur-android:0.9.3".equals(properties.getProperty("upstream"))) {
            throw new IllegalStateException("Unexpected upstream metadata: " + properties.getProperty("upstream"));
        }
        String methodsValue = properties.getProperty("methods");
        Set<String> methods = methodsValue == null || methodsValue.isBlank()
                ? Set.of()
                : new HashSet<>(Arrays.asList(methodsValue.split(",")));
        if (!methods.equals(EXPECTED.keySet())) {
            throw new IllegalStateException("Patch metadata does not match guarded methods: " + methods);
        }
    }

    private static void verifyGuard(
            String classEntry, byte[] classBytes, String methodKey, Guard expected
    ) {
        ClassNode classNode = new ClassNode(Opcodes.ASM9);
        new ClassReader(classBytes).accept(classNode, ClassReader.EXPAND_FRAMES);
        MethodNode method = null;
        for (MethodNode candidate : classNode.methods) {
            if ((candidate.name + candidate.desc).equals(methodKey)) {
                if (method != null) {
                    throw new IllegalStateException("Duplicate method " + classEntry + "#" + methodKey);
                }
                method = candidate;
            }
        }
        if (method == null) {
            throw new IllegalStateException("Missing guarded method " + classEntry + "#" + methodKey);
        }
        MethodNode guardedMethod = method;
        if (Type.getReturnType(method.desc).getSort() != Type.VOID) {
            throw new IllegalStateException("Guarded method is not void: " + classEntry + "#" + methodKey);
        }

        List<TryCatchBlockNode> handlers = method.tryCatchBlocks.stream()
                .filter(block -> "java/lang/Throwable".equals(block.type))
                .filter(block -> handlerMatches(guardedMethod, block, classNode.name, expected))
                .toList();
        if (handlers.size() != 1) {
            throw new IllegalStateException(
                    "Expected exactly one matching Throwable guard in "
                            + classEntry + "#" + methodKey + ", found " + handlers.size()
            );
        }
        TryCatchBlockNode handler = handlers.get(0);
        int startIndex = method.instructions.indexOf(handler.start);
        int endIndex = method.instructions.indexOf(handler.end);
        int handlerIndex = method.instructions.indexOf(handler.handler);
        if (startIndex < 0 || endIndex < 0 || handlerIndex < 0 || startIndex >= endIndex) {
            throw new IllegalStateException(
                    "Invalid guard range in " + classEntry + "#" + methodKey
                            + ": start=" + startIndex + ", end=" + endIndex
                            + ", handler=" + handlerIndex
            );
        }
    }

    private static boolean handlerMatches(
            MethodNode method, TryCatchBlockNode block, String owner, Guard expected
    ) {
        List<AbstractInsnNode> instructions = realInstructionsFrom(block.handler);
        int requiredSize = expected.disableNode ? 8 : 5;
        if (instructions.size() < requiredSize) return false;
        int cursor = 0;

        AbstractInsnNode store = instructions.get(cursor++);
        if (!(store instanceof VarInsnNode failureStore) || store.getOpcode() != Opcodes.ASTORE) return false;
        int failureLocal = failureStore.var;

        if (expected.disableNode) {
            AbstractInsnNode loadThis = instructions.get(cursor++);
            if (!(loadThis instanceof VarInsnNode variable)
                    || loadThis.getOpcode() != Opcodes.ALOAD || variable.var != 0) return false;
            if (instructions.get(cursor++).getOpcode() != Opcodes.ICONST_0) return false;
            AbstractInsnNode field = instructions.get(cursor++);
            if (!(field instanceof FieldInsnNode fieldInsn)
                    || field.getOpcode() != Opcodes.PUTFIELD
                    || !owner.equals(fieldInsn.owner)
                    || !"enabled".equals(fieldInsn.name)
                    || !"Z".equals(fieldInsn.desc)) return false;
        }

        AbstractInsnNode stage = instructions.get(cursor++);
        if (!(stage instanceof LdcInsnNode ldc) || !expected.stage.equals(ldc.cst)) return false;
        AbstractInsnNode failureLoad = instructions.get(cursor++);
        if (!(failureLoad instanceof VarInsnNode variable)
                || failureLoad.getOpcode() != Opcodes.ALOAD || variable.var != failureLocal) return false;
        AbstractInsnNode call = instructions.get(cursor++);
        if (!(call instanceof MethodInsnNode invocation)
                || call.getOpcode() != Opcodes.INVOKESTATIC
                || !RUNTIME_OWNER.equals(invocation.owner)
                || !RUNTIME_METHOD.equals(invocation.name)
                || !RUNTIME_DESCRIPTOR.equals(invocation.desc)) return false;
        return instructions.get(cursor).getOpcode() == Opcodes.RETURN;
    }

    private static List<AbstractInsnNode> realInstructionsFrom(AbstractInsnNode start) {
        List<AbstractInsnNode> result = new ArrayList<>();
        for (AbstractInsnNode current = start; current != null; current = current.getNext()) {
            if (current.getOpcode() >= 0) result.add(current);
        }
        return result;
    }

    private static Map<String, Guard> expectedGuards() {
        Map<String, Guard> guards = new HashMap<>();
        add(guards, DRAW_NODE, "draw(Landroidx/compose/ui/graphics/drawscope/ContentDrawScope;)V",
                "draw_backdrop_draw", true);
        add(guards, DRAW_NODE, "onGloballyPositioned(Landroidx/compose/ui/layout/LayoutCoordinates;)V",
                "draw_backdrop_coordinates", true);
        add(guards, DRAW_NODE, "onObservedReadsChanged()V", "draw_backdrop_observed_reads", true);
        add(guards, DRAW_NODE, "onAttach()V", "draw_backdrop_attach", true);
        add(guards, DRAW_NODE, "observeEffects()V", "draw_backdrop_observe_effects", true);
        add(guards, DRAW_NODE, "updateEffects()V", "draw_backdrop_update_effects", true);
        add(guards, DRAW_NODE, "releaseGraphicsLayers()V", "draw_backdrop_release_layers", true);
        add(guards, DRAW_NODE, "onDetach()V", "draw_backdrop_detach", true);
        add(guards, LAYER_NODE, "draw(Landroidx/compose/ui/graphics/drawscope/ContentDrawScope;)V",
                "layer_backdrop_draw", false);
        add(guards, LAYER_NODE, "onGloballyPositioned(Landroidx/compose/ui/layout/LayoutCoordinates;)V",
                "layer_backdrop_coordinates", false);
        add(guards, LAYER_NODE, "onDetach()V", "layer_backdrop_detach", false);
        return Map.copyOf(guards);
    }

    private static void add(
            Map<String, Guard> guards, String classEntry, String method, String stage, boolean disableNode
    ) {
        String key = classEntry + "#" + method;
        if (guards.put(key, new Guard(stage, disableNode)) != null) {
            throw new IllegalStateException("Duplicate expected guard " + key);
        }
    }

    private static Map<String, byte[]> readZip(InputStream input) throws Exception {
        Map<String, byte[]> entries = new HashMap<>();
        try (ZipInputStream zip = new ZipInputStream(input)) {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                if (!entry.isDirectory()) entries.put(entry.getName(), zip.readAllBytes());
            }
        }
        return entries;
    }

    private static Map<String, byte[]> readJar(byte[] bytes) throws Exception {
        Map<String, byte[]> entries = new HashMap<>();
        try (JarInputStream jar = new JarInputStream(new ByteArrayInputStream(bytes))) {
            JarEntry entry;
            while ((entry = jar.getNextJarEntry()) != null) {
                if (!entry.isDirectory()) entries.put(entry.getName(), jar.readAllBytes());
            }
        }
        return entries;
    }

    private static byte[] requireEntry(Map<String, byte[]> entries, String name) {
        byte[] bytes = entries.get(name);
        if (bytes == null) throw new IllegalStateException("Missing archive entry " + name);
        return bytes;
    }

    private record Guard(String stage, boolean disableNode) {}
}
