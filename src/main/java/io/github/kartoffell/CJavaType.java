package io.github.kartoffell;

import io.github.kartoffell.CTypeParser;

import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.function.Function;

public final class CJavaType {

    private final String javaType;
    private final String toJava;
    private final String fromJava;
    private final String preWork;
    private final String preWork2;
    private final String store;
    private final String get;
    private final boolean settable;
    private final String[] arraySize;

    public CJavaType(
            String javaType,
            String toJava,
            String fromJava,
            String preWork,
            String preWork2,
            String store,
            String get,
            boolean settable,
            String[] arraySize
    ) {
        this.javaType = javaType;
        this.toJava = toJava;
        this.fromJava = fromJava;
        this.preWork = preWork;
        this.preWork2 = preWork2;
        this.store = store;
        this.get = get;
        this.settable = settable;
        this.arraySize = arraySize;
    }

    public String javaType() { return javaType; }
    public boolean settable() { return settable; }
    public String[] arraySize() { return arraySize; }

    public String toJava(String v) { return String.format(toJava, v); }
    public String fromJava(String v) { return String.format(fromJava, v); }
    public String get(String m, String o) { return String.format(get, m, o); }
    public String store(String m, String v, String o) { return String.format(store, m, o, v); }
    public String fromJavaPreWork(String m, String o, String v) { return String.format(preWork, m, o, v); }
    public String toJavaPreWork(String m, String o) { return String.format(preWork2, m, o); }

    public static CJavaType analyze(
            CTypeParser.CType type,
            java.util.function.Function<String, String> resolver,
            java.util.function.BiFunction<String, String, String> structSizeResolver,
            java.util.function.Function<String, String> arraySizeResolver,
            boolean collapseSinglePointer
    ) {
        Result r = analyzeNode(type.type, resolver, structSizeResolver, arraySizeResolver, 0, collapseSinglePointer);

        return new CJavaType(
                r.javaType,
                r.toJava,
                r.fromJava,
                r.preWork,
                r.preWork2,
                r.store,
                r.get,
                r.settable,
                r.arraySizes.toArray(new String[0])
        );
    }

    private static final class Result {
        String javaType;
        String toJava;
        String fromJava;
        String preWork = "";
        String preWork2 = "";
        String store;
        String get;
        boolean settable = true;
        java.util.List<String> arraySizes = new java.util.ArrayList<>();
    }

    private static Result analyzeNode(
            CTypeParser.CTypeNode node,
            java.util.function.Function<String, String> resolver,
            java.util.function.BiFunction<String, String, String> structSizeResolver,
            java.util.function.Function<String, String> arraySizeResolver,
            int pointerDepth,
            boolean collapseSinglePointer
    ) {
        if (node instanceof CTypeParser.Pointer p) {
            return analyzeNode(p.inner, resolver, structSizeResolver, arraySizeResolver, pointerDepth + 1, collapseSinglePointer);
        }

        if (node instanceof CTypeParser.Array a) {
            Result r = analyzeNode(a.inner, resolver, structSizeResolver, arraySizeResolver, pointerDepth, collapseSinglePointer);
            String size = arraySizeResolver.apply(a.size);

            r.arraySizes.add(size);
            r.settable = false;

            if (r.javaType.equals("byte")) {
                r.javaType = "java.nio.ByteBuffer";
                r.get = "%s.asSlice(%s, " + size + ").asByteBuffer()";
                r.toJava = "%s";
            }

            return r;
        }

        if (node instanceof CTypeParser.Base b) {
            return finalizeType(b, resolver, structSizeResolver, pointerDepth, collapseSinglePointer);
        }

        throw new IllegalStateException("Unknown node");
    }

    private static Result finalizeType(
            CTypeParser.Base base,
            java.util.function.Function<String, String> resolver,
            java.util.function.BiFunction<String, String, String> structSizeResolver,
            int pointerDepth,
            boolean collapseSinglePointer
    ) {
        Result r = new Result();
        String resolved = resolver.apply(base.name);

        boolean isVoid = resolved.equals("void");

        if (pointerDepth > 0) {

            if (isVoid) {
                r.javaType = "MemorySegment";
                r.get = "%s.get(java.lang.foreign.ValueLayout.ADDRESS, %s)";
                r.store = "%s.set(java.lang.foreign.ValueLayout.ADDRESS, %s, %s)";
                r.toJava = "%s";
                r.fromJava = "%s";
                return r;
            }

            boolean isPrimitive = isPrimitive(resolved);

            if (pointerDepth == 1 && isPrimitive) {

                switch (resolved) {
                    case "int", "int32_t", "uint32_t" -> {
                        r.javaType = "java.nio.IntBuffer";
                        r.toJava = "%s.asByteBuffer().asIntBuffer()";
                    }
                    case "float" -> {
                        r.javaType = "java.nio.FloatBuffer";
                        r.toJava = "%s.asByteBuffer().asFloatBuffer()";
                    }
                    case "double" -> {
                        r.javaType = "java.nio.DoubleBuffer";
                        r.toJava = "%s.asByteBuffer().asDoubleBuffer()";
                    }
                    case "int16_t", "uint16_t" -> {
                        r.javaType = "java.nio.ShortBuffer";
                        r.toJava = "%s.asByteBuffer().asShortBuffer()";
                    }
                    case "int64_t", "uint64_t", "size_t" -> {
                        r.javaType = "java.nio.LongBuffer";
                        r.toJava = "%s.asByteBuffer().asLongBuffer()";
                    }
                    default -> {
                        r.javaType = "java.nio.ByteBuffer";
                        r.toJava = "%s.asByteBuffer()";
                    }
                }

                r.get = "%s.get(java.lang.foreign.ValueLayout.ADDRESS, %s)";
                r.store = "%s.set(java.lang.foreign.ValueLayout.ADDRESS, %s, java.lang.foreign.MemorySegment.ofBuffer(%s))";
                r.fromJava = "%s";
                return r;
            }

            if (pointerDepth == 1 && resolved.equals("char")) {
                r.javaType = "java.nio.ByteBuffer";
                r.get = "%s.get(java.lang.foreign.ValueLayout.ADDRESS, %s)";
                r.toJava = "%s.asByteBuffer()";
                r.store = "%s.set(java.lang.foreign.ValueLayout.ADDRESS, %s, java.lang.foreign.MemorySegment.ofBuffer(%s))";
                r.fromJava = "%s";
                return r;
            }

            if (pointerDepth >= 2) {
                r.javaType = "PointerBuffer<" + resolved + ">";
                r.get = "%s.get(java.lang.foreign.ValueLayout.ADDRESS, %s)";
                r.toJava = "PointerBuffer.wrap(%s, seg -> seg)";
                r.store = "%s.set(java.lang.foreign.ValueLayout.ADDRESS, %s, %s.address())";
                r.fromJava = "%s";
                return r;
            }

            String size = structSizeResolver.apply(resolved, base.name);
            boolean opaque = size == null;

            if (!collapseSinglePointer && !opaque) {
                r.javaType = "ElementBuffer<" + resolved + ">";
                r.get = "%s.get(java.lang.foreign.ValueLayout.ADDRESS, %s)";
                r.toJava = "ElementBuffer.wrap(%s, " + size + ", seg -> (" + resolved + ") (() -> seg))";
                r.store = "%s.set(java.lang.foreign.ValueLayout.ADDRESS, %s, %s.address())";
                r.fromJava = "%s";
                return r;
            }

            r.javaType = resolved;
            r.get = "%s.get(java.lang.foreign.ValueLayout.ADDRESS, %s)";
            r.toJava = "(" + resolved + ") (() -> %s)";
            r.store = "%s.set(java.lang.foreign.ValueLayout.ADDRESS, %s, %s.address())";
            r.fromJava = "%s";
            return r;
        }

        if (isPrimitive(resolved)) {
            primitive(r, resolved);
            return r;
        }

        String size = structSizeResolver.apply(resolved, base.name);

        if (size == null) {
            r.javaType = "MemorySegment";
            r.get = "%s.get(java.lang.foreign.ValueLayout.ADDRESS, %s)";
            r.toJava = "%s";
            r.store = "%s.set(java.lang.foreign.ValueLayout.ADDRESS, %s, %s)";
            r.fromJava = "%s";
            return r;
        }

        r.javaType = resolved;
        r.get = "%s.asSlice(%s, " + size + ")";
        r.toJava = "(" + resolved + ") (() -> %s)";
        r.store = "%s.asSlice(%s, " + size + ").copyFrom(%s.address())";
        r.fromJava = "%s";
        return r;
    }

    private static boolean isPrimitive(String t) {
        return switch (t) {
            case "int", "int32_t", "uint32_t",
                 "float", "double",
                 "int8_t", "uint8_t",
                 "int16_t", "uint16_t",
                 "int64_t", "uint64_t", "size_t",
                 "char" -> true;
            default -> false;
        };
    }

    private static void primitive(Result r, String t) {
        r.javaType = switch (t) {
            case "char", "int8_t", "uint8_t" -> "byte";
            case "float" -> "float";
            case "double" -> "double";
            case "int64_t", "uint64_t", "size_t" -> "long";
            case "int16_t", "uint16_t" -> "short";
            default -> "int";
        };

        String layout = switch (r.javaType) {
            case "float" -> "JAVA_FLOAT";
            case "double" -> "JAVA_DOUBLE";
            case "long" -> "JAVA_LONG";
            case "short" -> "JAVA_SHORT";
            case "byte" -> "JAVA_BYTE";
            default -> "JAVA_INT";
        };

        r.get = "%s.get(java.lang.foreign.ValueLayout." + layout + ", %s)";
        r.store = "%s.set(java.lang.foreign.ValueLayout." + layout + ", %s, %s)";
        r.toJava = "%s";
        r.fromJava = "%s";
    }
}




