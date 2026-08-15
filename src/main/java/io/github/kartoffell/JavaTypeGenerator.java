package io.github.kartoffell;

//TODO controll if bindings are correct
//TODO add custom buffers (Null-terminated String buffer, size_t buffer, ...)

//TODO add support for classes as handles (sometimes, objects need to store additional info)

//TODO fix alignment of type vs pointer (eg. CString), since classes may be both (depending if size is there) And fix allocation functions generated to include alignment!



import io.github.kartoffell.objs.InterfaceFile;

import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;
import java.nio.ByteOrder;
import java.util.Objects;

public class JavaTypeGenerator {


    public static final LeafType VOID = new LeafType() {
        @Override
        public boolean isVoid() {
            return true;
        }

        @Override
        public String toString() {
            return "[VOID]";
        }
    };

//    static void main() {
//        //char** test ->
////        test("size_t test");
////        test("char* test");
////        test("char** test");
////        test("char*** test");
////        test("char**** test");
//        test("void test");
//        test("void* test");
//        test("void** ppData");
////        test("void*** test");
////        IO.println("####");
////        test("test test");
////        test("test* test");
////        test("test** test");
////        test("test*** test");
////        IO.println("####");
////        test("opaqueTest test");
////        test("opaqueTest* test");
////        test("opaqueTest** test");
////        test("opaqueTest*** test");
//    }

//    static void test(String in) {
//        final var resolver = new ContextInfoProvider() {
//            @Override
//            public String getSize(String name) {
//                if(name.equalsIgnoreCase("test"))
//                    return "SIZE";
//                else if(name.equalsIgnoreCase("opaqueTest"))
//                    return "";
//                return null;
//            }
//
//            @Override
//            public String getAlignment(String name) {
//                return "";
//            }
//
////            @Override
////            public String getMemberOffset(String struct, String offset) {
////                return "0";
////            }
//
//            @Override
//            public String resolveName(String n) {
//                return n;
//            }
//
//            @Override
//            public String resolveConstant(String n) {
//                return n;
//            }
//        };
//        {
//            IO.println(in + " " + CTypeParser.parse(in).type);
//            final var javaType = parse(CTypeParser.parse(in).type, resolver, false);
//            IO.println(javaType + " " + javaType.getClass());
//            if(javaType.isVoid()) {
//                IO.println("->VOID");
//            } else {
//                IO.println("-> " + javaType.getJavaType());
//                IO.println(javaType.store("memory", "OFFSET", javaType.fromJava("javaThingy")));
//                IO.println(javaType.toJava(javaType.get("memory", "OFFSET")));
//            }
//            IO.println("-----");
//        }
//    }


    //Some kind of memorysegment (address to location)
    public static String ELEMENT_NAME = "Element";
    //address to location where elements are stored directly
//    public static String ELEMENT_BUFFER_NAME = ELEMENT_NAME/*"ElementBuffer"*/; //It is always allowed to switch ELEMENTs and ELEMENT_BUFFERs
    //Address to location where pointers to elements are stored
    public static String POINTER_BUFFER_NAME = "PointerBuffer";

    public static String CSTRING_NAME = "CString";

    //TODO Node structure with propper writingg

    //A 1D Graph representing a c type and it's correspondance to java types
    public interface JavaType {
        default String getJavaType() {
            throw new UnsupportedOperationException(String.valueOf(this.getClass()) + ": " + this.toString());
        }
        default String getRawType() {
            if(isVoid())
                return "void";
            throw new UnsupportedOperationException(String.valueOf(this.getClass()) + ": " + this.toString());
        }
        //Converts from raw (memorysegment, int, double) to java
        default String toJava(String raw) {
            throw new UnsupportedOperationException(String.valueOf(this.getClass()) + ": " + this.toString());
        }
        //Converts from java to Memory
        default String fromJava(String java, boolean nullable) {
            throw new UnsupportedOperationException(String.valueOf(this.getClass()) + ": " + this.toString());
        }
        //        //Prework (eg. storing variable) when converting to java
//        default String toJavaPreWork() {
//            return "";
//        }
//        //Prework (eg. storing variable) when converting from java
//        default String fromJavaPreWork() {
//            return "";
//        }
        //Stores memory to a MemorySegment
        default String store(String memoryName, String memoryOffset, String rawName) {
            throw new UnsupportedOperationException(String.valueOf(this.getClass()) + ": " + this.toString());
        }
        //Returns memory from a memorySegment
        default String get(String memoryName, String memoryOffset) {
            throw new UnsupportedOperationException(String.valueOf(this.getClass()) + ": " + this.toString());
        }
        default boolean isSettable() {
            return true;
        }

        default boolean isVoid() {
            return false;
        }
        default boolean isPrimitive() {
            return false;
        }

        default String getDefaultValue() {
            return isVoid() ? null : isPrimitive() ? getJavaType().equalsIgnoreCase("boolean") ? "false" : "0" : "null";
        }
        default InterfaceFile.MEMBER toMember(String name) {
            final var res = new InterfaceFile.MEMBER(isVoid() ? "void" : getJavaType(), name);
            res.setJavaType(this);
            return res;
        }
        default InterfaceFile.MEMBER toRawMember(String name) {
            final var res = new InterfaceFile.MEMBER(isVoid() ? "void" : getRawType(), name);
            res.setJavaType(this);
            return res;
        }
        default String toValueLayout() {
            if(getRawType().equalsIgnoreCase("MemorySegment"))
                return "ADDRESS";
            return "JAVA_"+getRawType().toUpperCase();
        }
        default String toDescriptiveString(String input) {
            return input;
        }
        default char toJniSignature() {
            return isVoid() ? 'V' : 'P';
        }

        default boolean isSimple() {
            return false;
        }

        /**
         * Returns the byte size of this type as an java expression. Generally, this should be platform-independant.
         */
        default String getByteSize() {
            return "(int)ValueLayout.ADDRESS.byteSize()";
        }

        /**
         * Returns the byte alignment of this type as an java expression. Generally, this should be platform-independant.
         * Note that, by default, this is equal to the byte size ("natural alignment").
         */
        default String getByteAlignment() {
            return "(int)ValueLayout.ADDRESS.byteAlignment()";
        }
    }
    public interface ContextInfoProvider {

        record allocationRequirements(String size, String alignment, boolean opaque) {

        }

        /**
         * Returns the runtime-size of the struct as some valid java integer, an blank string if it's an opaque handle, or null if the type is unknown
         */
        allocationRequirements getSize(String name);

//        String getMemberOffset(String struct, String offset);

        /**
         * Returns the resolved name (eg. mapping types to other types), an blank string if it's an opaque handle (UnknownPointerType), or null if the type is unknown (then mapped to VOID)
         */
        String resolveName(String n);

        String resolveConstant(String n);

        default JavaType proxyType(JavaType type) {
            return type;
        }

        default JavaType proxyTypePLeaf(JavaType type, CTypeParser.CTypeNode ctype) {
            return type;
        }
        default JavaType proxyTypePNonLeaf(JavaType type, CTypeParser.CTypeNode ctype, JavaType inner) {
            return type;
        }

        default String elementConstructor(String type, String memoryName) {
            return String.format("(%s)()->%s", type, memoryName);
        }

        //Simple structs are structs, that, on the java side, are the same as an functional interface returning a MemorySegment (like Element)
        default boolean isSimpleStruct(String type) {
            return false;
        }

        default String getFullQualifier(String classname) {
            return classname;
        }

    }

    //Represents ANY type directly (eg. single element, arrays, a pointer)
    public static class ArrayType implements JavaType {

        final String size;
        final JavaType inner;

        public ArrayType(String size, JavaType inner) {
            this.size = size;
            this.inner = inner;
        }

        @Override
        public String toString() {
            return String.format("[A %s %s]", size, inner);
        }

        @Override
        public String getByteSize() {
            return inner.getByteSize()+"*"+size;
        }
        public String getByteAlignment() {
            return inner.getByteAlignment();
        }
    }

    //Represents a direct poitner to any type.
    public static class PointerType implements JavaType {
        final JavaType inner;

        public PointerType(JavaType inner) {
            this.inner = inner;
        }

        @Override
        public String toString() {
            return String.format("[P %s]", inner);
        }
    }

    public static class UnknownPointerType extends LeafType {
//         final JavaType inner; //Inner is not used, since it does not have any usefull info

        public UnknownPointerType() {

        }

        @Override
        public String getJavaType() {
            return "long";
        }

        @Override
        public String getRawType() {
            return "MemorySegment";
        }

        @Override
        public String fromJava(String java, boolean nullable) {
            //Nullability ignored here.
            return String.format("MemorySegment.ofAddress(%s)", java);
        }

        @Override
        public String toJava(String raw) {
            return String.format("%s.address()", raw);
        }

        @Override
        public String store(String memoryName, String memoryOffset, String rawName) {
            return String.format("%s.set(ValueLayout.ADDRESS, %s, %s)", memoryName, memoryOffset, rawName);
        }

        @Override
        public String get(String memoryName, String memoryOffset) {
            return String.format("%s.get(ValueLayout.ADDRESS, %s)", memoryName, memoryOffset);
        }

        @Override
        public String toString() {
            return "[Unknown Pointer]";
        }

        @Override
        public String toDescriptiveString(String input) {
            return String.format("(Long.toHexString(%s))", input);
        }
    }

    //Represents some leaf-type (like int, boolean, Structs, unknown memory, etc..)
    public static class LeafType implements JavaType {

        @Override
        public String toString() {
            return "[Unknown Leaf]";
        }

    }

    public static class PrimitiveLeafType extends LeafType {
        final String type;

        public PrimitiveLeafType(String type) {
            this.type = type;
        }
        @Override
        public String toString() {
            return String.format("[Primitive %s]", type);
        }
        @Override
        public String getJavaType() {
            return type;
        }
        @Override
        public String getRawType() {
            return type;
        }
        @Override
        public String fromJava(String java, boolean nullable) {
            return java;
        }

        @Override
        public String toJava(String raw) {
            return raw;
        }
        @Override
        public String store(String memoryName, String memoryOffset, String rawName) {
            return String.format("%s.set(ValueLayout.JAVA_%s, %s, %s)", memoryName, type.toUpperCase(), memoryOffset, rawName);
        }

        @Override
        public String get(String memoryName, String memoryOffset) {
            return String.format("%s.get(ValueLayout.JAVA_%s, %s)", memoryName, type.toUpperCase(), memoryOffset);
        }

        @Override
        public boolean isPrimitive() {
            return true;
        }
        public char toJniSignature() {
            return switch (type) {
                case "boolean" -> 'Z';
                case "byte" -> 'B';
                case "char" -> 'C';
                case "short" -> 'S';
                case "int" -> 'I';
                case "long" -> 'L';
                case "float" -> 'F';
                case "double" -> 'D';
                default -> throw new IllegalStateException("Unexpected value: " + type);
            };
        }
        @Override
        public String getByteSize() {
            return switch (type) {
                case "boolean", "byte" -> "1";
                case "char", "short" -> "2";
                case "int", "float" -> "4";
                case "long", "double" -> "8";
                default -> throw new IllegalStateException("Unexpected value: " + type);
            };
        }
        @Override
        public String toDescriptiveString(String input) {
            return String.format("(%s+\"%s\")", input, toJniSignature());
        }
        public String getByteAlignment() {
            return getByteSize();
        }
    }

    public static class CStringLeafType extends LeafType {

        final String size;

        CStringLeafType(String size) {
            this.size = size;
        }

        @Override
        public String toString() {
            return "[CString]";
        }
        @Override
        public String getJavaType() {
            return CSTRING_NAME;
        }
        @Override
        public String getRawType() {
            return "MemorySegment";
        }
        @Override
        public String fromJava(String java, boolean nullable) {
            if(nullable)
                return String.format("%s==null?MemorySegment.NULL:%s.address()", java, java);
            return String.format("%s.address()", java);
        }


        @Override
        public String toJava(String raw) {
            return String.format("%s.address()==0L?null:CString.wrap(%s)", raw, raw);
        }
        @Override
        public String store(String memoryName, String memoryOffset, String rawName) {
            if(size != null)
                throw new IllegalStateException("Cannot store");
            return String.format("%s.set(ValueLayout.ADDRESS, %s, %s)", memoryName, memoryOffset, rawName);
        }

        @Override
        public String get(String memoryName, String memoryOffset) {
            if(size != null)
                return String.format("%s.asSlice(%s, %s)", memoryName, memoryOffset, getByteSize());
            return String.format("%s.get(ValueLayout.ADDRESS, %s)", memoryName, memoryOffset);
        }

        @Override
        public String getByteSize() {
            if(size == null)
                return "(int)ValueLayout.ADDRESS.byteSize()";
//                throw new IllegalStateException("Size is unknown of " + this);
            return size;
        }
        public String getByteAlignment() {
            return size == null ? "(int)ValueLayout.ADDRESS.byteAlignment()" : "1";
        }

        @Override
        public boolean isSettable() {
            return size == null;
        }

        @Override
        public String toDescriptiveString(String input) {
            return String.format("Element.asString(%s)", input);
        }
    }

    public static class VariableSizePrimitiveLeafType extends LeafType {

        @Override
        public String toString() {
            return "[size_t]";
        }
        @Override
        public String getJavaType() {
            return "long";
        }
        @Override
        public String getRawType() {
            return "MemorySegment";
        }
        @Override
        public String fromJava(String java, boolean nullable) {
            return String.format("MemorySegment.ofAddress(%s)", java);
        }

        @Override
        public String toJava(String raw) {
            return String.format("%s.address()", raw);
        }
        @Override
        public String store(String memoryName, String memoryOffset, String rawName) {
            return String.format("%s.set(ValueLayout.ADDRESS, %s, %s);", memoryName, memoryOffset, rawName);
//            return String.format("if(ValueLayout.ADDRESS.byteSize() == 4){%s.set(ValueLayout.JAVA_INT, %s, (int)%s);}else {%s.set(ValueLayout.JAVA_LONG, %s, %s);}", memoryName, memoryOffset, rawName, memoryName, memoryOffset, rawName);
        }

        @Override
        public String get(String memoryName, String memoryOffset) {
            return String.format("%s.get(ValueLayout.ADDRESS, %s)", memoryName, memoryOffset);
//            return String.format("(ValueLayout.ADDRESS.byteSize() == 4 ? (long)%s.get(ValueLayout.JAVA_INT, %s):%s.get(ValueLayout.JAVA_LONG, %s))", memoryName, memoryOffset, memoryName, memoryOffset);
        }
        @Override
        public String toDescriptiveString(String input) {
            return String.format("(Long.toString(%s)+\"L\")", input);
        }
    }

    public static class StructLeafType extends LeafType {
        final String type, sizeof, alignmentof;
        final ContextInfoProvider provider;
        final boolean simple;

        public StructLeafType(String type, String sizeof, String alignmentof, ContextInfoProvider provider) {
            this.type = provider.getFullQualifier(type);
            this.sizeof = sizeof;
            this.provider = provider;
            this.simple = provider.isSimpleStruct(type);
            this.alignmentof = alignmentof;
        }

        @Override
        public String toString() {
            return String.format("[Struct %s (%s)]", type, sizeof);
        }

        @Override
        public boolean isSettable() {
            return false;
        }

        @Override
        public String getJavaType() {
            return simple ? type : (ELEMENT_NAME+"<? extends "+type+">");
        }
        @Override
        public String getRawType() {
            return "MemorySegment";
        }
        @Override
        public String fromJava(String java, boolean nullable) {
            if(nullable)
                return "("+java+"==null?MemorySegment.NULL:"+java+".address()"+")";
            return java+".address()";
        }

        @Override
        public String toJava(String raw) {
            return String.format("(%s.address()==0L?null:%s)", raw, provider.elementConstructor(getJavaType(), raw));
        }
//        @Override
//        public String store(String memoryName, String memoryOffset, String rawName) {
//            //Store not implemented -
//        }

        @Override
        public String get(String memoryName, String memoryOffset) {
            return String.format("%s.asSlice(%s, %s)", memoryName, memoryOffset, getByteSize());
        }

        @Override
        public boolean isSimple() {
            return simple;
        }

        @Override
        public String getByteSize() {
            if(sizeof == null)
                return "(int)ValueLayout.ADDRESS.byteSize()";
//                throw new IllegalStateException("Size is unknown of " + this);
            return sizeof;
        }
        public String getByteAlignment() {
            if(alignmentof == null)
                return "(int)ValueLayout.ADDRESS.byteAlignment()";
//                throw new IllegalStateException("Size is unknown of " + this);
            return alignmentof;
        }
        @Override
        public String toDescriptiveString(String input) {
            return String.format("Element.asString(%s)", input);
        }
    }

    public static class OpaquePointerLeafType extends LeafType {
        final String type;
        final ContextInfoProvider provider;

        public OpaquePointerLeafType(String type, ContextInfoProvider provider) {
            if(provider != null)
                this.type = provider.getFullQualifier(type);
            else
                this.type = type;
            this.provider = provider;
        }

        @Override
        public String toString() {
            return String.format("[Opaque Pointer %s]", type);
        }
        @Override
        public String getJavaType() {
            return ELEMENT_NAME+"<? extends "+type+">";
        }
        @Override
        public String getRawType() {
            return "MemorySegment";
        }
        @Override
        public String fromJava(String java, boolean nullable) {
            if(nullable)
                return "("+java+"==null?MemorySegment.NULL:"+java+".address()"+")";
            return java+".address()";
        }

        @Override
        public String toJava(String raw) {
            return String.format("(%s.address()==0L?null:%s)", raw, provider.elementConstructor(getJavaType(), raw));
        }
        @Override
        public String store(String memoryName, String memoryOffset, String rawName) {
            return String.format("%s.set(ValueLayout.ADDRESS, %s, %s)", memoryName, memoryOffset, rawName);
        }

        @Override
        public String get(String memoryName, String memoryOffset) {
            return String.format("%s.get(ValueLayout.ADDRESS, %s)", memoryName, memoryOffset);
        }
        @Override
        public String toDescriptiveString(String input) {
            return String.format("Element.asString(%s)", input);
        }
    }

    //Terniary types

    //Pointer to a buffer of elements
    public static class PrimitiveBufferType extends LeafType {
        final String type;
        final String size;

        PrimitiveBufferType(String type, String size) {
            this.type = type;
            this.size = size;
        }

        @Override
        public String toString() {
            return String.format("[%sBuffer]", type);
        }
        @Override
        public String getJavaType() {
            return Character.toUpperCase(type.charAt(0))+type.substring(1)+"Buffer";
        }
        @Override
        public String getRawType() {
            return "MemorySegment";
        }
        @Override
        public String fromJava(String java, boolean nullable) {
            if(nullable)
                return String.format("(%s==null?MemorySegment.NULL:MemorySegment.ofBuffer(%s))", java, java);
            return String.format("MemorySegment.ofBuffer(%s)", java);
        }

        @Override
        public String toJava(String raw) {
            if(type.equalsIgnoreCase("byte"))
                return String.format("(%s.address()==0L?null:%s.asByteBuffer().order(ByteOrder.nativeOrder()))", raw, raw);
            return String.format("(%s.address()==0L?null:%s.asByteBuffer().order(ByteOrder.nativeOrder()).as%s())", raw, raw, getJavaType());
        }
        @Override
        public String store(String memoryName, String memoryOffset, String rawName) {
            if(size != null)
                throw new IllegalStateException("Cannot store");
            return String.format("%s.set(ValueLayout.ADDRESS, %s, %s)", memoryName, memoryOffset, rawName);
        }

        @Override
        public String get(String memoryName, String memoryOffset) {
            if(size != null)
                return String.format("%s.asSlice(%s, %s)", memoryName, memoryOffset, getByteSize());
            return String.format("%s.get(ValueLayout.ADDRESS, %s)", memoryName, memoryOffset);
        }

        @Override
        public boolean isSettable() {
            return size == null;
        }

        @Override
        public String getByteSize() {
            if(size == null)
                return "(int)ValueLayout.ADDRESS.byteSize()";
//                throw new IllegalStateException("Size is unknown of " + this);
            return switch (type) {
                case "boolean", "byte" -> "1";
                case "char", "short" -> "2";
                case "int", "float" -> "4";
                case "long", "double" -> "8";
                default -> throw new IllegalStateException("Unexpected value: " + type);
            }+"*"+size;
        }
        public String getByteAlignment() {
            if(size == null)
                return "(int)ValueLayout.ADDRESS.byteAlignment()";
//                throw new IllegalStateException("Size is unknown of " + this);
            return switch (type) {
                case "boolean", "byte" -> "1";
                case "char", "short" -> "2";
                case "int", "float" -> "4";
                case "long", "double" -> "8";
                default -> throw new IllegalStateException("Unexpected value: " + type);
            };
        }
        @Override
        public String toDescriptiveString(String input) {
            return String.format("Objects.toString(%s)", input);
        }
    }

    public static class ElementBufferType extends LeafType {
        public StructLeafType type;
        final String size;

        ElementBufferType(StructLeafType type, String size) {
            this.type = type;
            this.size = size;
        }

        @Override
        public String toString() {
            return String.format("[%sEBuffer]", type);
        }
        @Override
        public String getJavaType() {
            return "Element<"+type.getJavaType()+">";
        }
        @Override
        public String getRawType() {
            return "MemorySegment";
        }
        @Override
        public String fromJava(String java, boolean nullable) {
            if(nullable)
                return String.format("(%s==null?MemorySegment.NULL:%s.address())", java, java);
            return String.format("%s.address()", java);
        }

        @Override
        public String toJava(String raw) {
            final var nm = "v"+this.hashCode();
            return String.format("(%s.address()==0L?null:ElementBuffer.wrap(%s, %s, (%s)->%s))", raw, raw, type.sizeof, nm, type.toJava(nm));
        }
        @Override
        public String store(String memoryName, String memoryOffset, String rawName) {
            if(size != null)
                throw new IllegalStateException("Cannot store");
            return String.format("%s.set(ValueLayout.ADDRESS, %s, %s)", memoryName, memoryOffset, rawName);
        }

        @Override
        public String get(String memoryName, String memoryOffset) {
            if(size != null)
                return String.format("%s.asSlice(%s, %s)", memoryName, memoryOffset, getByteSize());
            return String.format("%s.get(ValueLayout.ADDRESS, %s)", memoryName, memoryOffset);
        }
        @Override
        public boolean isSettable() {
            return size == null;
        }
        @Override
        public String getByteSize() {
            if (size == null)
                return "(int)ValueLayout.ADDRESS.byteSize()";
//                throw new IllegalStateException("Size is unknown of " + this);
            return type.getByteSize()+"*"+size;
        }
        @Override
        public String getByteAlignment() {
            if (size == null)
                return "(int)ValueLayout.ADDRESS.byteAlignment()";
//                throw new IllegalStateException("Size is unknown of " + this);
            return type.getByteSize();
        }
        @Override
        public String toDescriptiveString(String input) {
            return String.format("Element.asString(%s)", input);
        }
    }

    public static class PointerBufferType extends LeafType {
        public JavaType type;
        final String size;

        PointerBufferType(JavaType type, String size) {
            this.type = type;
            this.size = size;
        }

        @Override
        public String toString() {
            return String.format("[%sPBuffer]", type);
        }
        @Override
        public String getJavaType() {
            return POINTER_BUFFER_NAME+'<'+(type.isSimple()?type.getJavaType():("? extends " + type.getJavaType()))+'>';
        }
        @Override
        public String getRawType() {
            return "MemorySegment";
        }
        @Override
        public String fromJava(String java, boolean nullable) {
            if(nullable)
                return String.format("(%s==null?MemorySegment.NULL:%s.address())", java, java);
            return String.format("%s.address()", java);
        }
        @Override
        public String toJava(String raw) {
            final var nm = "v"+this.hashCode();
            return String.format("(%s.address()==0L?null:PointerBuffer.wrap(%s, (%s)->%s))", raw, raw, nm, type.toJava(nm));
        }
        @Override
        public String store(String memoryName, String memoryOffset, String rawName) {
            if(size != null)
                throw new IllegalStateException("Cannot store");
            return String.format("%s.set(ValueLayout.ADDRESS, %s, %s)", memoryName, memoryOffset, rawName);
        }

        @Override
        public String get(String memoryName, String memoryOffset) {
            if(size != null)
                return String.format("%s.asSlice(%s, %s)", memoryName, memoryOffset, getByteSize());
            return String.format("%s.get(ValueLayout.ADDRESS, %s)", memoryName, memoryOffset);
        }
        @Override
        public boolean isSettable() {
            return size == null;
        }
        @Override
        public String getByteSize() {
            if (size == null)
                return "(int)ValueLayout.ADDRESS.byteSize()";
//                throw new IllegalStateException("Size is unknown of " + this);
            return type.getByteSize()+"*"+size;
        }
        @Override
        public String getByteAlignment() {
            if (size == null)
                return "(int)ValueLayout.ADDRESS.byteAlignment()";
//                throw new IllegalStateException("Size is unknown of " + this);
            return type.getByteSize();
        }
        @Override
        public String toDescriptiveString(String input) {
            return String.format("Element.asString(%s)", input);
        }
    }


    public static JavaType parse(CTypeParser.CTypeNode type, ContextInfoProvider provider, boolean requireNonVoid) {
        //Primary step is in the CTypeParser -> //BufferType, ElementType and ArrayType
        var d =  parse_secondary(type, provider);
        d = parse_ternary(d, provider);
        d = apply_proxy(d, provider);
        if(d == VOID && requireNonVoid) {
            IO.println(type);
            IO.println(provider.resolveName(type.toString()));
            throw new IllegalStateException(String.format("Couldn't parse %s! Returned void where non-void is required!", type));
        }
        return d;
    }

    static JavaType apply_proxy(JavaType type, ContextInfoProvider provider) {
        return switch (type) {
            case ElementBufferType a -> {
                a.type = (StructLeafType) provider.proxyType(a.type);
                yield a;
            }
            case PointerBufferType a -> {
                a.type = provider.proxyType(a.type);
                yield a;
            }
            default -> provider.proxyType(type);
        };
    }

    static JavaType parse_ternary(JavaType type, ContextInfoProvider provider) {
        return switch (type) {
            case LeafType leaf -> leaf;
            case ArrayType array -> { //Like pointers, but without pointing to any data
                final var inner = parse_ternary(array.inner, provider);
                switch (inner) {
                    case PrimitiveLeafType prim -> {
                        if(prim.type.equals("tbyte"))
                            yield new CStringLeafType(array.size);
                        yield new PrimitiveBufferType(prim.type, array.size);
                    }
                    case VariableSizePrimitiveLeafType prim -> {
                        yield new PrimitiveBufferType("int", array.size);
                    }
                    case OpaquePointerLeafType prim -> {
                        yield new PointerBufferType(prim, array.size);
                    }
                    case StructLeafType prim -> {
                        yield new ElementBufferType(prim, array.size);
                    }
                    case PrimitiveBufferType ptr -> {
                        yield new PointerBufferType(ptr, array.size);
                    }
                    case CStringLeafType ptr -> {
                        yield new PointerBufferType(ptr, array.size);
                    }
                    case UnknownPointerType ptr -> {
                        yield new PrimitiveBufferType("int", array.size);
                    }
                    case PointerBufferType ptr -> {
                        yield new PointerBufferType(ptr, array.size);
                    }
                    case ElementBufferType ptr -> {
                        yield new PointerBufferType(ptr, array.size);
                    }
                    default -> {}
                }
                throw new IllegalStateException("Unexpected array inner type " + inner);
            }
            case PointerType pointer -> {
                final var inner = parse_ternary(pointer.inner, provider);
                switch (inner) {
                    case PrimitiveLeafType prim -> {
                        if(prim.type.equals("tbyte"))
                            yield new CStringLeafType(null);
                        yield new PrimitiveBufferType(prim.type, null);
                    }
                    case VariableSizePrimitiveLeafType prim -> {
                        yield new PrimitiveBufferType("byte", null);
                    }
                    case OpaquePointerLeafType prim -> {
                        yield new PointerBufferType(prim, null);
                    }
                    case StructLeafType prim -> {
                        yield new ElementBufferType(prim, null);
                    }
                    case PrimitiveBufferType ptr -> {
                        yield new PointerBufferType(ptr, null);
                    }
                    case CStringLeafType ptr -> {
                        yield new PointerBufferType(ptr, null);
                    }
                    case UnknownPointerType ptr -> {
                        yield new PrimitiveBufferType("int", null);
                    }
                    case PointerBufferType ptr -> {
                        yield new PointerBufferType(ptr, null);
                    }
                    case ElementBufferType ptr -> {
                        yield new PointerBufferType(ptr, null);
                    }
                    case LeafType ptr -> {
                        yield new UnknownPointerType();
                    }
                    default -> {}
                }
                yield new UnknownPointerType();
            }
            default -> type;
        };
    }

    //Bottom-to-top parse
    static JavaType parse_secondary(CTypeParser.CTypeNode type, ContextInfoProvider provider) {
        return switch (type) {
            case CTypeParser.Base base -> {
                yield provider.proxyTypePLeaf(parseLeaf(base.name, provider), type);
            }
            case CTypeParser.Array array -> {
                final var inner = parse_secondary(array.inner, provider);
                yield provider.proxyTypePNonLeaf(new ArrayType(provider.resolveConstant(array.size), inner), type, inner);
            }
            case CTypeParser.Pointer pointer -> {
                final var inner = parse_secondary(pointer.inner, provider);
                yield provider.proxyTypePNonLeaf(new PointerType(inner), type, inner);
            }
        };
    }

    //Returns either an element, a BufferType
    static LeafType parseLeaf(String name, ContextInfoProvider provider) {
        final var rname = provider.resolveName(name);
        if(rname != null) {
            final var prim = parseToJavaPrimitive(rname);
            if (prim != null)
                return new PrimitiveLeafType(prim);
            if(rname.isBlank())
                return new UnknownPointerType();
            if (rname.equalsIgnoreCase("size_t"))
                return new VariableSizePrimitiveLeafType();
            if (rname.equalsIgnoreCase("void"))
                return VOID;
            final var siz = provider.getSize(rname);
            if (siz != null) {
                if (siz.opaque) {
                    return new OpaquePointerLeafType(rname, provider);
                }
                return new StructLeafType(rname, siz.size, siz.alignment, provider);
            }
        }
        return VOID; //Returns unspecific leaf type (eg void)
    }

    public static String bestMatchJavaPrimitive(String value) {
        if(value.startsWith("\""))
            return "String";
        if(value.startsWith("0x")) {
            value = value.substring(2);
            try {
                Integer.parseInt(value, 16);
                return "int";
            } catch (NumberFormatException _) {}
            try {
                Long.parseLong(value, 16);
                return "long";
            } catch (NumberFormatException _) {}
        }
        if(value.startsWith("0b")) {
            value = value.substring(2);
            try {
                Integer.parseInt(value, 2);
                return "int";
            } catch (NumberFormatException _) {}
            try {
                Long.parseLong(value, 2);
                return "long";
            } catch (NumberFormatException _) {}
        }
        try {
            Integer.parseInt(value);
            return "int";
        } catch (NumberFormatException _) {}
        try {
            Long.parseLong(value);
            return "long";
        } catch (NumberFormatException _) {}
        if(value.endsWith("f") || value.endsWith("F")) {
            return "float";
        }
        return "Object"; //Autoboxing
    }

    //This function also currently includes some primitives that are impossible to reach here at this point in time if the CType parser does not support multi-word types.
    public static String parseToJavaPrimitive(String name) {
        return switch (name) {

            // --- boolean ---
            case "bool", "_Bool" -> "boolean";

            // --- character types ---
            case "char", "signed char", "unsigned char" -> "tbyte";
//            case "wchar_t" -> "char"; // best-effort (platform dependent in C)

            // --- short ---
            case "short", "short int", "signed short", "signed short int" -> "short";
            case "unsigned short", "unsigned short int" -> "int";

            // --- int ---
            case "int", "signed", "signed int" -> "int";
            case "unsigned", "unsigned int" -> "long";

            // --- long (platform dependent in C, assume 64-bit) ---
//            case "long", "long int", "signed long", "signed long int" -> "long";
//            case "unsigned long", "unsigned long int" -> "long"; // no unsigned long in Java

            // --- long long (at least 64-bit) ---
            case "long long", "long long int", "signed long long", "signed long long int" -> "long";
            case "unsigned long long", "unsigned long long int" -> "long";

            // --- fixed-width integers (stdint.h) ---
            case "int8_t" -> "byte";
            case "uint8_t" -> "byte";   // avoid sign issues

            case "int16_t" -> "short";
            case "uint16_t" -> "short";

            case "int32_t" -> "int";
            case "uint32_t" -> "int";

            case "int64_t" -> "long";
            case "uint64_t" -> "long"; // no larger primitive available

            // --- size-related ---
//            case "size_t", "uintptr_t", "intptr_t" -> "long";
//            case "ptrdiff_t" -> "long";

            // --- floating point ---
            case "float" -> "float";
            case "double" -> "double";
//            case "long double" -> "double"; // Java has no extended precision

            default -> null;
        };
    }

}
