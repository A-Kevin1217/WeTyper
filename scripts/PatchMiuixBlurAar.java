import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.jar.JarEntry;
import java.util.jar.JarInputStream;
import java.util.jar.JarOutputStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Label;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;

/** Adds fail-closed guards to miuix-blur 0.9.3 without changing its rendering code. */
public final class PatchMiuixBlurAar {
    private static final String DRAW_NODE =
            "top/yukonga/miuix/kmp/blur/DrawBackdropNode.class";
    private static final String LAYER_NODE =
            "top/yukonga/miuix/kmp/blur/LayerBackdropNode.class";
    private static final Map<String, Map<String, String>> GUARDED_METHODS = Map.of(
            DRAW_NODE, Map.ofEntries(
                    Map.entry("draw(Landroidx/compose/ui/graphics/drawscope/ContentDrawScope;)V",
                            "draw_backdrop_draw"),
                    Map.entry("onGloballyPositioned(Landroidx/compose/ui/layout/LayoutCoordinates;)V",
                            "draw_backdrop_coordinates"),
                    Map.entry("onObservedReadsChanged()V", "draw_backdrop_observed_reads"),
                    Map.entry("onAttach()V", "draw_backdrop_attach"),
                    Map.entry("observeEffects()V", "draw_backdrop_observe_effects"),
                    Map.entry("updateEffects()V", "draw_backdrop_update_effects"),
                    Map.entry("releaseGraphicsLayers()V", "draw_backdrop_release_layers"),
                    Map.entry("onDetach()V", "draw_backdrop_detach")
            ),
            LAYER_NODE, Map.of(
                    "draw(Landroidx/compose/ui/graphics/drawscope/ContentDrawScope;)V",
                            "layer_backdrop_draw",
                    "onGloballyPositioned(Landroidx/compose/ui/layout/LayoutCoordinates;)V",
                            "layer_backdrop_coordinates",
                    "onDetach()V", "layer_backdrop_detach"
            )
    );
    private static final String RUNTIME_OWNER =
            "dev/ujhhgtg/wekit/ui/content/liquid/LiquidShaderRuntime";

    private PatchMiuixBlurAar() {}

    public static void main(String[] args) throws Exception {
        if (args.length != 2) {
            throw new IllegalArgumentException("Usage: PatchMiuixBlurAar INPUT_AAR OUTPUT_AAR");
        }
        Path input = Path.of(args[0]);
        Path output = Path.of(args[1]);
        Map<String, byte[]> aar = readZip(Files.newInputStream(input));
        byte[] classes = aar.get("classes.jar");
        if (classes == null) throw new IllegalStateException("classes.jar is missing from " + input);
        PatchResult result = patchClassesJar(classes);
        if (!result.patchedMethods.equals(expectedPatchedMethods())) {
            throw new IllegalStateException("Unexpected patch coverage: " + result.patchedMethods);
        }
        aar.put("classes.jar", result.bytes);
        aar.put(
                "META-INF/wetyper-miuix-blur-patch.properties",
                ("upstream=miuix-blur-android:0.9.3\nmethods="
                        + String.join(",", result.patchedMethods.stream().sorted().toList()) + "\n").getBytes()
        );
        Files.createDirectories(output.toAbsolutePath().getParent());
        try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(output))) {
            for (Map.Entry<String, byte[]> entry : aar.entrySet()) {
                ZipEntry next = new ZipEntry(entry.getKey());
                next.setTime(0L);
                zip.putNextEntry(next);
                zip.write(entry.getValue());
                zip.closeEntry();
            }
        }
    }

    private static PatchResult patchClassesJar(byte[] input) throws IOException {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        Set<String> patched = new java.util.HashSet<>();
        try (JarInputStream jar = new JarInputStream(new ByteArrayInputStream(input));
             JarOutputStream result = new JarOutputStream(output)) {
            JarEntry entry;
            while ((entry = jar.getNextJarEntry()) != null) {
                byte[] bytes = readAll(jar);
                Map<String, String> guardedMethods = GUARDED_METHODS.get(entry.getName());
                if (guardedMethods != null) {
                    bytes = patchNodeClass(entry.getName(), bytes, guardedMethods, patched);
                }
                JarEntry next = new JarEntry(entry.getName());
                next.setTime(0L);
                result.putNextEntry(next);
                result.write(bytes);
                result.closeEntry();
            }
        }
        return new PatchResult(output.toByteArray(), patched);
    }

    private static byte[] patchNodeClass(
            String classEntry,
            byte[] input,
            Map<String, String> guardedMethods,
            Set<String> patched
    ) {
        String classOwner = classEntry.substring(0, classEntry.length() - ".class".length());
        ClassReader reader = new ClassReader(input);
        // Preserve upstream stack-map frames. Recomputing every frame makes this small patcher
        // depend on the complete Android, Compose, and Kotlin runtime classpath.
        ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
        ClassVisitor visitor = new ClassVisitor(Opcodes.ASM9, writer) {
            @Override
            public MethodVisitor visitMethod(
                    int access, String name, String descriptor, String signature, String[] exceptions
            ) {
                MethodVisitor original = super.visitMethod(access, name, descriptor, signature, exceptions);
                String key = name + descriptor;
                String stage = guardedMethods.get(key);
                if (stage == null) return original;
                patched.add(classEntry + "#" + key);
                return guardVoidMethod(
                        original, access, descriptor, classOwner, stage, DRAW_NODE.equals(classEntry)
                );
            }
        };
        reader.accept(visitor, ClassReader.EXPAND_FRAMES);
        return writer.toByteArray();
    }

    private static MethodVisitor guardVoidMethod(
            MethodVisitor target,
            int access,
            String descriptor,
            String classOwner,
            String stage,
            boolean disableNode
    ) {
        Object[] handlerLocals = handlerLocals(access, descriptor, classOwner);
        return new MethodVisitor(Opcodes.ASM9, target) {
            private final Label start = new Label();
            private final Label end = new Label();
            private final Label handler = new Label();

            @Override
            public void visitCode() {
                super.visitCode();
                super.visitLabel(start);
            }

            @Override
            public void visitMaxs(int maxStack, int maxLocals) {
                super.visitLabel(end);
                // Append the catch-all after upstream handlers so their recovery paths run first.
                super.visitTryCatchBlock(start, end, handler, "java/lang/Throwable");
                super.visitLabel(handler);
                super.visitFrame(
                        Opcodes.F_NEW,
                        handlerLocals.length,
                        handlerLocals,
                        1,
                        new Object[] {"java/lang/Throwable"}
                );
                int failureLocal = maxLocals;
                super.visitVarInsn(Opcodes.ASTORE, failureLocal);
                if (disableNode) {
                    super.visitVarInsn(Opcodes.ALOAD, 0);
                    super.visitInsn(Opcodes.ICONST_0);
                    super.visitFieldInsn(Opcodes.PUTFIELD, classOwner, "enabled", "Z");
                }
                super.visitLdcInsn(stage);
                super.visitVarInsn(Opcodes.ALOAD, failureLocal);
                super.visitMethodInsn(
                        Opcodes.INVOKESTATIC,
                        RUNTIME_OWNER,
                        "disableBackdropFromDependency",
                        "(Ljava/lang/String;Ljava/lang/Throwable;)V",
                        false
                );
                super.visitInsn(Opcodes.RETURN);
                super.visitMaxs(maxStack, maxLocals + 1);
            }
        };
    }

    private static Object[] handlerLocals(int access, String descriptor, String classOwner) {
        java.util.ArrayList<Object> locals = new java.util.ArrayList<>();
        if ((access & Opcodes.ACC_STATIC) == 0) locals.add(classOwner);
        for (Type argument : Type.getArgumentTypes(descriptor)) {
            locals.add(switch (argument.getSort()) {
                case Type.BOOLEAN, Type.BYTE, Type.CHAR, Type.SHORT, Type.INT -> Opcodes.INTEGER;
                case Type.FLOAT -> Opcodes.FLOAT;
                case Type.LONG -> Opcodes.LONG;
                case Type.DOUBLE -> Opcodes.DOUBLE;
                case Type.ARRAY -> argument.getDescriptor();
                case Type.OBJECT -> argument.getInternalName();
                default -> throw new IllegalArgumentException(
                        "Unsupported argument type in " + descriptor + ": " + argument
                );
            });
        }
        return locals.toArray();
    }

    private static Set<String> expectedPatchedMethods() {
        Set<String> expected = new java.util.HashSet<>();
        GUARDED_METHODS.forEach((classEntry, methods) ->
                methods.keySet().forEach(method -> expected.add(classEntry + "#" + method))
        );
        return expected;
    }

    private static Map<String, byte[]> readZip(InputStream input) throws IOException {
        Map<String, byte[]> entries = new LinkedHashMap<>();
        try (ZipInputStream zip = new ZipInputStream(input)) {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                if (!entry.isDirectory()) entries.put(entry.getName(), readAll(zip));
            }
        }
        return entries;
    }

    private static byte[] readAll(InputStream input) throws IOException {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        input.transferTo(output);
        return output.toByteArray();
    }

    private record PatchResult(byte[] bytes, Set<String> patchedMethods) {}
}
