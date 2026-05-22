package io.github.kartoffell;

import antlr.CParser;
import io.github.kartoffell.objs.*;
import org.antlr.v4.runtime.CommonTokenStream;
import org.antlr.v4.runtime.Token;

import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;
import java.lang.invoke.MethodHandle;
import java.nio.IntBuffer;
import java.util.*;
import java.util.function.Function;
import java.util.function.IntSupplier;
import java.util.function.Supplier;
import java.util.stream.Collectors;


/**
 * Restrictions:
 *
 * Only stucts can be inlined
 * inherently 64bit only
 *
 *
 */
//TODO arrays, in c, are declared as pointers (like handles, structs, etc..). Detection of those? char * to java String conversion ?
public class Extractor extends MemberExractor{

    //    public static boolean ignoreInternals = true;
    String prefix = "", libName = "";

    InterfaceFile typeSafeIntWrapper;
//    static InterfaceFile callBackParent;
    ClassFile inMemoryStruct;
    ClassFile PointerArray;
    ClassFile EnumArray;
    ClassFile inMemoryCallback;
    RecordFile handle;
    RecordFile callBack;
    InterfaceFile handleI;

    ClassFile main;
//    static ClassFile test;
    ClassFile.FUNCTION funcGet;

    public Extractor() {
        this.parent = this;
    }

    public enum TYPE {
        STRUCT,
        HANDLE,
        ENUM,
        CALLBACK,
        ANNOTATION,
        PRIMITIVE,
        NAMED_PRIMITIVE;

    }

    void registerType(String name, NameableWritable<?> object, TYPE type) {
        if(object != null)
            type_table.put(name, object);
        type_type_table.put(name, type);
    }

    protected CommonTokenStream tokens;

    public void extract(CParser.TranslationUnitContext tree, List<JavaClass<?>> files, CommonTokenStream tokens, ArrayList<Map.Entry<Integer, String>> sourceOrigins, String prefix, String libName, ArrayList<Map.Entry<String, String>> macros) {
        this.prefix = prefix;
        this.libName = libName;
//        Extractor.ignoreInternals = ignoreInternals;
        typedef_table = new HashMap<>();
        type_table = new HashMap<>();
        type_type_table = new HashMap<>();
        typeSafeIntWrapper = InterfaceFile.of(Main.sharedPacket+"."+libName, "IVal");
        inMemoryStruct = ClassFile.of(Main.sharedPacket+"."+libName+".structs", "Struct");
        inMemoryCallback = ClassFile.of(Main.sharedPacket+"."+libName+".callbacks", "Callback");
        main = ClassFile.of(Main.sharedPacket+"."+libName, libName);
//        main.getImports().add(sharedPacket+"."+libName+".structs.*");
//        main.getImports().add(sharedPacket+"."+libName+".callbacks.*");
//        main.getImports().add(sharedPacket+"."+libName+".enums.*");
//        main.getImports().add(sharedPacket+"."+libName+".handles.*");
//        main.getImports().add(sharedPacket+"."+libName+".annotations.*");
//        main.getImports().add("java.lang.foreign.*");
//        main.getImports().add("java.lang.invoke.MethodHandle");
//        main.getImports().add("java.util.function.Supplier");
//        main.getImports().add("java.nio.file.Files");
//        main.getImports().add("java.io.IOException");
        {
            {
                ClassFile.FIELD f = new ClassFile.FIELD("Arena", "arena");
                f.setStatic(true);
                f.setInternal(false);
                f.setFinal(false);
                main.getFields().add(f);
            }
            {
                ClassFile.FIELD f = new ClassFile.FIELD("SymbolLookup", "symbolLookup");
                f.setStatic(true);
                f.setInternal(false);
                f.setFinal(false);
                main.getFields().add(f);
            }
            {
                ClassFile.FIELD f = new ClassFile.FIELD("Linker", "linker");
                f.setStatic(true);
                f.setInternal(false);
                f.setFinal(true);
                f.setExpression((wr, b)->{wr.write("Linker.nativeLinker()");});
                main.getFields().add(f);
            }
            {
                ClassFile.FIELD f = new ClassFile.FIELD("String", "nativeName");
                f.setStatic(true);
                f.setInternal(false);
                f.setFinal(false);
                f.setExpression((wr, b)->{wr.write('"'+libName+'"');});
                main.getFields().add(f);
            }
            {
                final var map = new HashMap<String, ClassFile.FIELD>();
                final var doc = new ArrayList<String>();
                macros.forEach((a)->{
                    doc.clear();
                    try {
                        var val = ExpressionParser.guessClass(a.getValue(), map, doc);
                        var f = ClassFile.FIELD.of(val, a.getKey());
                        f.setDocumentation(String.join("", doc));
                        f.setInternal(false);
                        f.setFinal(true);
                        f.setStatic(true);
                        f.setExpression((wr, b)->{
                            wr.write(a.getValue());
                        });
                        map.put(a.getKey(), f);
                        main.getFields().add(f);
                    } catch (RuntimeException e) {
                        IO.println("WARNING: failed to parse macro " + a.getKey() + (e.getMessage() != null ? ('('+e.getMessage()+')') : ""));
//                        e.printStackTrace();
                    }
                });
            }
            {
                funcGet = new ClassFile.FUNCTION("_getFunction", InterfaceFile.MEMBER.of("MethodHandle"), (wr, b)->{
                    wr.println("check();");
                    wr.println("return linker.downcallHandle(symbolLookup.findOrThrow(name), ret == null ? FunctionDescriptor.ofVoid(args) : FunctionDescriptor.of(ret, args));");
                });
                funcGet.getMembers().add(InterfaceFile.MEMBER.of("String", "name"));
                funcGet.getMembers().add(InterfaceFile.MEMBER.of("MemoryLayout", "ret"));
                funcGet.getMembers().add(InterfaceFile.MEMBER.of("MemoryLayout...", "args"));
                funcGet.getModifiers().add("static");
                main.getFunctions().add(funcGet);
            }
            {
                var check = new ClassFile.FUNCTION("isInitialized", InterfaceFile.MEMBER.of("boolean"), (wr, b)->{
                    wr.println("return symbolLookup != null;");
                });
                check.getModifiers().add("public");
                check.getModifiers().add("static");
                main.getFunctions().add(check);
            }
            {
                var check = new ClassFile.FUNCTION("check", InterfaceFile.MEMBER.of("void"), (wr, b)->{
                    wr.println("if(symbolLookup == null) throw new IllegalStateException(\"Library "+libName+" not initialized yet!\");");
                });
                check.getModifiers().add("public");
                check.getModifiers().add("static");
                main.getFunctions().add(check);
            }
            {
                ClassFile.FUNCTION init = new ClassFile.FUNCTION("init", InterfaceFile.MEMBER.of("void"), (wr, b)->{
                    wr.println("if(symbolLookup!=null) return;");
                    wr.println("var file = System.mapLibraryName(nativeName+'-'+System.getProperty(\"os.name\").replaceAll(\"\\\\s+\", \"_\")+'-'+System.getProperty(\"os.arch\"));");
                    wr.println("try(var str = "+main.getName()+".class.getResourceAsStream('/'+file)) {");
                    wr.push();
                    wr.println("if(str == null) throw new IllegalStateException(\"Failed to get \"+file+\"!\");");
                    wr.println("var path = Files.createTempFile(\""+Main.sharedPacket+"\", file);");
                    wr.println("Files.copy(str, path, java.nio.file.StandardCopyOption.REPLACE_EXISTING);");
                    wr.println(libName+".arena = Arena.ofShared();");
                    wr.println(libName+".symbolLookup = SymbolLookup.libraryLookup(path, "+libName+".arena);");
                    wr.pop();
                    wr.println("} catch(IOException e) {throw new RuntimeException(e);}");
                });
                init.getModifiers().add("public");
                init.getModifiers().add("static");
                init.setDocumentation("Initializes this library. This will load any native libraries. Throws a runtimeexception on failiture");
                main.getFunctions().add(init);
            }


            typeSafeIntWrapper.getFunctionDeclarations().add(InterfaceFile.FUNCTION_DECL.of("value", InterfaceFile.MEMBER.of("int"), null, null));
            typeSafeIntWrapper.getTypeParameters().add("T");
//            test = new ClassFile(sharedPacket+"."+libName, "test");
//            test.getFunctionDeclarations().add(new ClassFile.FUNCTION("value", InterfaceFile.MEMBER.of("void"), (wr, b)->{
//                wr.println(libName+".init();");
//                wr.println("var descriptor = WGPUInstanceDescriptor.allocateDirect(Arena.global());");
//                wr.println("var instance = "+libName+".wgpuCreateInstance(descriptor);");
//                wr.println(libName+".wgpuInstanceRelease(instance);");
//            }));

            {
                {
                    var f = new ClassFile.FIELD("MemorySegment", "memory");
                    f.setInternal(true);
                    f.setFinal(false);
                    inMemoryStruct.getFields().add(f);
                }
                {
                    var f = new ClassFile.FIELD("Arena", "arena");
                    f.setInternal(true);
                    f.setFinal(false);
                    inMemoryStruct.getFields().add(f);
                }
//            var addressGetter = new ClassFile.FUNCTION("address", InterfaceFile.MEMBER.of("long"), (wr, b)->{
//                wr.println("return memory.address();");
//            });
//            addressGetter.getModifiers().add("public");
                var constructor = new ClassFile.FUNCTION(inMemoryStruct.getName(), null, (wr, b) -> {
                    wr.println("this.memory = memory;");
                    wr.println("this.arena = arena;");
                });
                constructor.getMembers().add(InterfaceFile.MEMBER.of("MemorySegment", "memory"));
                constructor.getMembers().add(InterfaceFile.MEMBER.of("Arena", "arena"));
                constructor.setDocumentation("Internal constructor");
                constructor.getModifiers().add("protected");
                {
                    var staticGet = new ClassFile.FUNCTION("getMemory", InterfaceFile.MEMBER.of("MemorySegment"), (wr, b) -> {
                        wr.println("if(struct == null) return MemorySegment.NULL;");
                        wr.println("return struct.memory;");
                    });
                    staticGet.getModifiers().add("public");
                    staticGet.getModifiers().add("static");
                    staticGet.getMembers().add(InterfaceFile.MEMBER.of("Struct<?>", "struct"));
                    inMemoryStruct.getFunctions().add(staticGet);
                }
                {
                    var check = new ClassFile.FUNCTION("check", InterfaceFile.MEMBER.of("void"), (wr, b) -> {
                        wr.println("if(seg.byteSize() < layout.byteSize())");
                        wr.push();
                        wr.println("throw new IllegalArgumentException(String.format(\"Given Memorysegment (%s bytes) is too small! Required at lest %s bytes\", seg, layout.byteSize()));");
                        wr.pop();
                    });
                    check.getModifiers().add("static");
                    check.getMembers().add(InterfaceFile.MEMBER.of("MemorySegment", "seg"));
                    check.getMembers().add(InterfaceFile.MEMBER.of("MemoryLayout", "layout"));
                    inMemoryStruct.getFunctions().add(check);
                }
                {
                    var alignLayout = new ClassFile.FUNCTION("alignLayout", InterfaceFile.MEMBER.of("StructLayout"), (wr, b) -> {
                       wr.printMultiline("long indx = 0;\n" +
                               "var lays = new java.util.ArrayList<MemoryLayout>();\n" +
                               "for(var d : layouts) {\n" +
                               "\tlong diff = (d.byteAlignment()-indx % d.byteAlignment()) % d.byteAlignment();\n" +
                               "\tif(diff != 0) {\n" +
                               "\t\tlays.add(MemoryLayout.paddingLayout(diff));\n" +
                               "\t}\n" +
                               "\tlays.add(d);\n" +
                               "\tindx += diff+d.byteSize();\n" +
                               "}\n" +
                               "return MemoryLayout.structLayout(lays.toArray(MemoryLayout[]::new));\n"
                               , "");
                    });

                    alignLayout.getModifiers().add("static");
                    alignLayout.getMembers().add(InterfaceFile.MEMBER.of("MemoryLayout...", "layouts"));
                    inMemoryStruct.getFunctions().add(alignLayout);
                }
//                {  //Array class
//                    ClassFile array = new ClassFile(null, "Array");
//                    array.getFields().add(ClassFile.FIELD.of("int", "size"));
//                    array.setPublicAPI(true);
//                    array.setStatic(true);
//                    array.setDocumentation("An array is a structure holding multiple instances of some structure linearely");
//                    array.getTypeParameters().add("R extends Struct<R>");
//                    array.setDirectParent(inMemoryStruct, List.of("R"));
//                    {
//                        var constr = new ClassFile.FUNCTION(array.getName(), null, (wr, b)->{
//                            wr.println("super(memory);");
//                            wr.println("this.size = size;");
//                        });
//                        constr.getMembers().add(InterfaceFile.MEMBER.of("MemorySegment", "memory"));
//                        constr.getMembers().add(InterfaceFile.MEMBER.of("int", "size"));
//                        array.getFunctions().add(constr);
//                    }
//                    {
//                        var constr = new ClassFile.FUNCTION("length", InterfaceFile.MEMBER.of("int"), (wr, b)->{
//                            wr.println("return this.size;");
//                        });
//                        constr.getModifiers().add("public");
//                        constr.setDocumentation("Returns the length of this array");
//                        array.getFunctions().add(constr);
//                    }
//                    inMemoryStruct.getSubClasses().add(array);
//                }
                {
                    var copyFrom = new ClassFile.FUNCTION("get", InterfaceFile.MEMBER.of("T"), (wr, b) -> {
                        wr.println("this.memory.copyFrom(src.memory);");
                        wr.println("return (T)this;");
                    });
                    copyFrom.getModifiers().add("public");
                    copyFrom.getMembers().add(InterfaceFile.MEMBER.of("Struct<?>", "src"));
                    inMemoryStruct.getFunctions().add(copyFrom);
                }
                {
                    var copyFrom = new ClassFile.FUNCTION("imagine", InterfaceFile.MEMBER.of("T"), (wr, b) -> {
                        wr.println("this.memory = MemorySegment.ofAddress(this.memory.address()+byteOffset).reinterpret(this.memory.byteSize(), this.arena, null);");
                        wr.println("return (T)this;");
                    });
                    copyFrom.getModifiers().add("public");
                    copyFrom.getMembers().add(InterfaceFile.MEMBER.of("int", "byteOffset"));
                    inMemoryStruct.getFunctions().add(copyFrom);
                }
                inMemoryStruct.getTypeParameters().add("T extends " + inMemoryStruct.getName()+"<T>");
                inMemoryStruct.getFunctions().add(constructor);
//            inMemoryStruct.getFunctions().add(addressGetter);
//                inMemoryStruct.getImports().add("java.lang.foreign.*");
                inMemoryStruct.setDocumentation("A memory-backed struct, shared between native libraries and java code.");

            }
            {
                var constructor = new ClassFile.FUNCTION(inMemoryCallback.getName(), null, (wr, b) -> {
                    wr.println("super(memory, arena);");
                    wr.println("this.methodHandle = methodHandle;");
                });
                constructor.getMembers().add(InterfaceFile.MEMBER.of("MemorySegment", "memory"));
                constructor.getMembers().add(InterfaceFile.MEMBER.of("Arena", "arena"));
                constructor.getMembers().add(InterfaceFile.MEMBER.of("MethodHandle", "methodHandle"));
                constructor.setDocumentation("Internal constructor");
                inMemoryCallback.getFunctions().add(constructor);
//                {
//                    var staticGet = new ClassFile.FUNCTION("getMemory", InterfaceFile.MEMBER.of("MemorySegment"), (wr, b) -> {
//                        wr.println("return callback.address;");
//                    });
//                    staticGet.getModifiers().add("public");
//                    staticGet.getModifiers().add("static");
//                    staticGet.getMembers().add(InterfaceFile.MEMBER.of("Callback<?>", "callback"));
//                    inMemoryCallback.getFunctions().add(staticGet);
//                }

                var methodHandle = ClassFile.FIELD.of("MethodHandle", "methodHandle");
                methodHandle.setFinal(false);
                methodHandle.setInternal(true);
//                var address = ClassFile.FIELD.of("MemorySegment", "address");
//                address.setFinal(false);
//                address.setInternal(true);
//                var arena = ClassFile.FIELD.of("Arena", "arena");
//                arena.setFinal(false);
//                arena.setInternal(true);
                inMemoryCallback.getFields().add(methodHandle);
//                inMemoryCallback.getFields().add(address);
//                inMemoryCallback.getFields().add(arena);
//                inMemoryCallback.getImports().add("java.lang.foreign.*");
//                inMemoryCallback.getImports().add("java.lang.invoke.MethodHandle");
                inMemoryCallback.getTypeParameters().add("T extends Callback<T>");
                inMemoryCallback.setDirectParent(inMemoryStruct, List.of("T"));
                inMemoryCallback.setDocumentation("A callback, shared between native libraries and java code.");
            }
            handle = new RecordFile(Main.sharedPacket+"."+libName+".handles", "Handle");
            handle.getInterfaces().put(new InterfaceFile("java.util.function", "Supplier"), List.of("MemorySegment"));
            {
                var getAsLong = new ClassFile.FUNCTION("get", InterfaceFile.MEMBER.of("MemorySegment"), (wr, b)->{
                    wr.println("return address;");
                });
                getAsLong.getModifiers().add("public");
                handle.getFunctions().add(getAsLong);
            }
            var addr = ClassFile.FIELD.of("MemorySegment", "address");
            addr.setInternal(true);
            addr.setStatic(false);
            addr.setFinal(false);
            handle.getFields().add(addr);
            handleI = new InterfaceFile(Main.sharedPacket+"."+libName+".handles", "HandleI");


            {
                PointerArray = new ClassFile(Main.sharedPacket + "." + libName + ".structs", "PointerArray");
                type_type_table.put(PointerArray.getName(), TYPE.STRUCT);
                registerType(PointerArray.getName(), PointerArray, TYPE.STRUCT);
                PointerArray.getTypeParameters().add("T extends HandleI");
                PointerArray.setDirectParent(inMemoryStruct, List.of(PointerArray.getName() + "<T>"));
                {
                    var f = new ClassFile.FIELD("Object[]", "refs");
                    f.setFinal(false);
                    PointerArray.getFields().add(f);
                }
//                {
//                    var f = new ClassFile.FIELD("Function<Integer, T>", "generator");
//                    f.setFinal(true);
//                    PointerArray.getFields().add(f);
//                }
                { //Constructor
                    var constructor = new ClassFile.FUNCTION(PointerArray.getName(), null, (wr, b) -> {
                        wr.println("super(memory, arena);");
//                        wr.println("this.generator = generator;");
                        wr.println("this.refs = new Object[length];");
                    });
                    constructor.getMembers().add(InterfaceFile.MEMBER.of("MemorySegment", "memory"));
                    constructor.getMembers().add(InterfaceFile.MEMBER.of("Arena", "arena"));
                    constructor.getMembers().add(InterfaceFile.MEMBER.of("int", "length"));
//                    constructor.getMembers().add(InterfaceFile.MEMBER.of("Function<Integer, T>", "generator"));
                    PointerArray.getFunctions().add(constructor);
                }
                { //Resizer
                    var resize = new ClassFile.FUNCTION("resize", InterfaceFile.MEMBER.of(PointerArray.getName()+"<T>"), (wr, b) -> {
                        wr.println("this.memory = this.memory.reinterpret(newLength*ValueLayout.ADDRESS.byteSize(), this.arena, null);");
                        wr.println("this.refs = new Object[newLength];");
                        wr.println("return this;");
                    });
                    resize.getMembers().add(InterfaceFile.MEMBER.of("int", "newLength"));
                    resize.getModifiers().add("public");
                    PointerArray.getFunctions().add(resize);
                }
                { //getter
                    var put = new ClassFile.FUNCTION("get", InterfaceFile.MEMBER.of("T"), (wr, b) -> {
                        wr.println("java.util.Objects.checkIndex(index, this.refs.length);");
                        wr.println("var n = this.memory.get(ValueLayout.ADDRESS, ValueLayout.ADDRESS.byteSize()*index);");
                        wr.println("if(n.address() == 0) this.refs[index] = null;");
                        wr.println("else if(this.refs[index] == null) this.refs[index] = new "+libName+".Handle(n);");
                        wr.println("else if(n.address() != ((Supplier<MemorySegment>)this.refs[index]).get().address()) this.refs[index] = new "+libName+".Handle(n);");
                        wr.println("return (T)this.refs[index];");
                    });
                    put.getMembers().add(InterfaceFile.MEMBER.of("int", "index"));
                    put.getModifiers().add("public");
                    PointerArray.getFunctions().add(put);
                }
                { //setter
                    var put = new ClassFile.FUNCTION("put", InterfaceFile.MEMBER.of("PointerArray<T>"), (wr, b) -> {
                        wr.println("java.util.Objects.checkIndex(index, this.refs.length);");
                        wr.println("this.refs[index] = element;");
                        wr.println("this.memory.setAtIndex(ValueLayout.ADDRESS, index, ((Supplier<MemorySegment>)element).get());");
                        wr.println("return this;");
                    });
                    put.getMembers().add(InterfaceFile.MEMBER.of("int", "index"));
                    put.getMembers().add(InterfaceFile.MEMBER.of("T", "element"));
                    put.getModifiers().add("public");
                    PointerArray.getFunctions().add(put);
                }
//                {
//                    var of = new ClassFile.FUNCTION("of", InterfaceFile.MEMBER.of("PointerArray<T>"), (wr, b) -> {
//                        wr.println("arena = arena == null ? Arena.ofAuto() : arena;");
//                        wr.println("var mem = arena.allocate(ValueLayout.ADDRESS, structs.length);");
//                        wr.println("var res = new " + PointerArray.getName() + "<>(mem, arena, structs.length);");
//                        wr.println("for(int i = 0; i < structs.length; i++) res.put(i, structs[i]);");
//                        wr.println("return res;");
//                    });
//                    of.getMembers().add(InterfaceFile.MEMBER.of("Arena", "arena"));
//                    of.getMembers().add(InterfaceFile.MEMBER.of("T...", "structs"));
//                    of.getModifiers().add("public");
//                    of.getModifiers().add("static");
//                    of.getTypeArgs().add("T extends HandleI");
//                    PointerArray.getFunctions().add(of);
//                }
                {
                    var allocator = new ClassFile.FUNCTION("allocateDirect", InterfaceFile.MEMBER.of(PointerArray.getName() + "<T>"), (wr, b) -> {
                        wr.println("return new " + PointerArray.getName() + "(arena.allocate(ValueLayout.ADDRESS, length), arena, length);");
                    });
                    allocator.getTypeArgs().add("T extends HandleI");
                    allocator.getModifiers().add("public");
                    allocator.getModifiers().add("static");
                    allocator.getMembers().add(InterfaceFile.MEMBER.of("Arena", "arena"));
                    allocator.getMembers().add(InterfaceFile.MEMBER.of("int", "length"));
//                    allocator.getMembers().add(InterfaceFile.MEMBER.of("Function<Integer, T>", "generator"));
                    allocator.setDocumentation("Allocates a new " + PointerArray.getName() + " from the given Arena");
                    PointerArray.getFunctions().add(allocator);
                }
                {
                    var allocator = new ClassFile.FUNCTION("allocateDirect", InterfaceFile.MEMBER.of(PointerArray.getName() + "<T>"), (wr, b) -> {
                        wr.println("var arena = Arena.ofAuto();");
                        wr.println("return new " + PointerArray.getName() + "(arena.allocate(ValueLayout.ADDRESS, length), arena, length);");
                    });
                    allocator.getTypeArgs().add("T extends HandleI");
                    allocator.getModifiers().add("public");
                    allocator.getModifiers().add("static");
                    allocator.getMembers().add(InterfaceFile.MEMBER.of("int", "length"));
//                    allocator.getMembers().add(InterfaceFile.MEMBER.of("Function<Integer, T>", "generator"));
                    allocator.setDocumentation("Allocates a new " + PointerArray.getName() + " from the given Arena");
                    PointerArray.getFunctions().add(allocator);
                }
                {
                    var wrapper = new ClassFile.FUNCTION("wrap", InterfaceFile.MEMBER.of(PointerArray.getName() + "<T>"), (wr, b) -> {
                        wr.println("return new " + PointerArray.getName() + "(memory.reinterpret(ValueLayout.ADDRESS.byteSize()*length), arena, length);");
                    });
                    wrapper.getTypeArgs().add("T extends HandleI");
                    wrapper.getModifiers().add("public");
                    wrapper.getModifiers().add("static");
                    wrapper.getMembers().add(InterfaceFile.MEMBER.of("MemorySegment", "memory"));
                    wrapper.getMembers().add(InterfaceFile.MEMBER.of("Arena", "arena"));
                    wrapper.getMembers().add(InterfaceFile.MEMBER.of("int", "length"));
//                    wrapper.getMembers().add(InterfaceFile.MEMBER.of("Function<Integer, T>", "generator"));
                    wrapper.setDocumentation("Wrappes a given MemorySegment into a new " + PointerArray.getName() + ". Performs checks");
                    PointerArray.getFunctions().add(wrapper);
                }
                {
                    var wrapper = new ClassFile.FUNCTION("wrap", InterfaceFile.MEMBER.of(PointerArray.getName() + "<T>"), (wr, b) -> {
                        wr.println("return new " + PointerArray.getName() + "(memory.reinterpret(ValueLayout.ADDRESS.byteSize()*length), Arena.global(), length);");
                    });
                    wrapper.getTypeArgs().add("T extends HandleI");
                    wrapper.getModifiers().add("public");
                    wrapper.getModifiers().add("static");
                    wrapper.getMembers().add(InterfaceFile.MEMBER.of("MemorySegment", "memory"));
                    wrapper.getMembers().add(InterfaceFile.MEMBER.of("int", "length"));
//                    wrapper.getMembers().add(InterfaceFile.MEMBER.of("Function<Integer, T>", "generator"));
                    wrapper.setDocumentation("Wrappes a given MemorySegment into a new " + PointerArray.getName() + ". Performs checks");
                    PointerArray.getFunctions().add(wrapper);
                }
            }
            {
                EnumArray = new ClassFile(Main.sharedPacket + "." + libName + ".structs", "EnumArray");
                type_type_table.put(EnumArray.getName(), TYPE.STRUCT);
                registerType(EnumArray.getName(), EnumArray, TYPE.STRUCT);
                EnumArray.getTypeParameters().add("T extends IVal<? extends Enum<?>>");
                EnumArray.setDirectParent(inMemoryStruct, List.of(EnumArray.getName() + "<T>"));
                {
                    var f = new ClassFile.FIELD("Object[]", "refs");
                    f.setFinal(false);
                    EnumArray.getFields().add(f);
                }
                {
                    var f = new ClassFile.FIELD("Function<Integer, T>", "generator");
                    f.setFinal(true);
                    EnumArray.getFields().add(f);
                }
                { //Constructor
                    var constructor = new ClassFile.FUNCTION(EnumArray.getName(), null, (wr, b) -> {
                        wr.println("super(memory, arena);");
                        wr.println("this.generator = generator;");
                        wr.println("this.refs = new Object[length];");
                    });
                    constructor.getMembers().add(InterfaceFile.MEMBER.of("MemorySegment", "memory"));
                    constructor.getMembers().add(InterfaceFile.MEMBER.of("Arena", "arena"));
                    constructor.getMembers().add(InterfaceFile.MEMBER.of("int", "length"));
                    constructor.getMembers().add(InterfaceFile.MEMBER.of("Function<Integer, T>", "generator"));
                    EnumArray.getFunctions().add(constructor);
                }
                { //Resizer
                    var resize = new ClassFile.FUNCTION("resize", InterfaceFile.MEMBER.of(EnumArray.getName()+"<T>"), (wr, b) -> {
                        wr.println("this.memory = this.memory.reinterpret(newLength*ValueLayout.ADDRESS.byteSize(), this.arena, null);");
                        wr.println("this.refs = new Object[newLength];");
                        wr.println("return this;");
                    });
                    resize.getMembers().add(InterfaceFile.MEMBER.of("int", "newLength"));
                    resize.getModifiers().add("public");
                    EnumArray.getFunctions().add(resize);
                }
                { //getter
                    var put = new ClassFile.FUNCTION("get", InterfaceFile.MEMBER.of("T"), (wr, b) -> {
                        wr.println("java.util.Objects.checkIndex(index, this.refs.length);");
                        wr.println("var n = this.memory.get(ValueLayout.JAVA_INT, ValueLayout.JAVA_INT.byteSize()*index);");
                        wr.println("if(n == 0) this.refs[index] = null;");
                        wr.println("else if(this.refs[index] == null) this.refs[index] = generator.apply(n);");
                        wr.println("else if(n != ((T)this.refs[index]).value()) this.refs[index] = generator.apply(n);");
                        wr.println("return (T)this.refs[index];");
                    });
                    put.getMembers().add(InterfaceFile.MEMBER.of("int", "index"));
                    put.getModifiers().add("public");
                    EnumArray.getFunctions().add(put);
                }
                { //setter
                    var put = new ClassFile.FUNCTION("put", InterfaceFile.MEMBER.of("EnumArray<T>"), (wr, b) -> {
                        wr.println("java.util.Objects.checkIndex(index, this.refs.length);");
                        wr.println("this.refs[index] = element;");
                        wr.println("this.memory.setAtIndex(ValueLayout.JAVA_INT, index, element.value());");
                        wr.println("return this;");
                    });
                    put.getMembers().add(InterfaceFile.MEMBER.of("int", "index"));
                    put.getMembers().add(InterfaceFile.MEMBER.of("T", "element"));
                    put.getModifiers().add("public");
                    EnumArray.getFunctions().add(put);
                }
//                {
//                    var of = new ClassFile.FUNCTION("of", InterfaceFile.MEMBER.of("EnumArray<T>"), (wr, b) -> {
//                        wr.println("arena = arena == null ? Arena.ofAuto() : arena;");
//                        wr.println("var mem = arena.allocate(ValueLayout.ADDRESS, structs.length);");
//                        wr.println("var res = new " + EnumArray.getName() + "<>(mem, arena, structs.length);");
//                        wr.println("for(int i = 0; i < structs.length; i++) res.put(i, structs[i]);");
//                        wr.println("return res;");
//                    });
//                    of.getMembers().add(InterfaceFile.MEMBER.of("Arena", "arena"));
//                    of.getMembers().add(InterfaceFile.MEMBER.of("T...", "structs"));
//                    of.getModifiers().add("public");
//                    of.getModifiers().add("static");
//                    of.getTypeArgs().add("T extends IVal<? extends Enum<?>>");
//                    EnumArray.getFunctions().add(of);
//                }
                {
                    var allocator = new ClassFile.FUNCTION("allocateDirect", InterfaceFile.MEMBER.of(EnumArray.getName() + "<T>"), (wr, b) -> {
                        wr.println("return new " + EnumArray.getName() + "(arena.allocate(ValueLayout.ADDRESS, length), arena, length, generator);");
                    });
                    allocator.getTypeArgs().add("T extends IVal<? extends Enum<?>>");
                    allocator.getModifiers().add("public");
                    allocator.getModifiers().add("static");
                    allocator.getMembers().add(InterfaceFile.MEMBER.of("Arena", "arena"));
                    allocator.getMembers().add(InterfaceFile.MEMBER.of("int", "length"));
                    allocator.getMembers().add(InterfaceFile.MEMBER.of("Function<Integer, T>", "generator"));
                    allocator.setDocumentation("Allocates a new " + EnumArray.getName() + " from the given Arena");
                    EnumArray.getFunctions().add(allocator);
                }
                {
                    var allocator = new ClassFile.FUNCTION("allocateDirect", InterfaceFile.MEMBER.of(EnumArray.getName() + "<T>"), (wr, b) -> {
                        wr.println("var arena = Arena.ofAuto();");
                        wr.println("return new " + EnumArray.getName() + "(arena.allocate(ValueLayout.ADDRESS, length), arena, length, generator);");
                    });
                    allocator.getTypeArgs().add("T extends IVal<? extends Enum<?>>");
                    allocator.getModifiers().add("public");
                    allocator.getModifiers().add("static");
                    allocator.getMembers().add(InterfaceFile.MEMBER.of("int", "length"));
                    allocator.getMembers().add(InterfaceFile.MEMBER.of("Function<Integer, T>", "generator"));
                    allocator.setDocumentation("Allocates a new " + EnumArray.getName() + " from the given Arena");
                    EnumArray.getFunctions().add(allocator);
                }
                {
                    var wrapper = new ClassFile.FUNCTION("wrap", InterfaceFile.MEMBER.of(EnumArray.getName() + "<T>"), (wr, b) -> {
                        wr.println("return new " + EnumArray.getName() + "(memory.reinterpret(ValueLayout.ADDRESS.byteSize()*length), arena, length, generator);");
                    });
                    wrapper.getTypeArgs().add("T extends IVal<? extends Enum<?>>");
                    wrapper.getModifiers().add("public");
                    wrapper.getModifiers().add("static");
                    wrapper.getMembers().add(InterfaceFile.MEMBER.of("MemorySegment", "memory"));
                    wrapper.getMembers().add(InterfaceFile.MEMBER.of("Arena", "arena"));
                    wrapper.getMembers().add(InterfaceFile.MEMBER.of("int", "length"));
                    wrapper.getMembers().add(InterfaceFile.MEMBER.of("Function<Integer, T>", "generator"));
                    wrapper.setDocumentation("Wrappes a given MemorySegment into a new " + EnumArray.getName() + ". Performs checks");
                    EnumArray.getFunctions().add(wrapper);
                }
                {
                    var wrapper = new ClassFile.FUNCTION("wrap", InterfaceFile.MEMBER.of(EnumArray.getName() + "<T>"), (wr, b) -> {
                        wr.println("return new " + EnumArray.getName() + "(memory.reinterpret(ValueLayout.ADDRESS.byteSize()*length), Arena.global(), length, generator);");
                    });
                    wrapper.getTypeArgs().add("T extends IVal<? extends Enum<?>>");
                    wrapper.getModifiers().add("public");
                    wrapper.getModifiers().add("static");
                    wrapper.getMembers().add(InterfaceFile.MEMBER.of("MemorySegment", "memory"));
                    wrapper.getMembers().add(InterfaceFile.MEMBER.of("int", "length"));
                    wrapper.getMembers().add(InterfaceFile.MEMBER.of("Function<Integer, T>", "generator"));
                    wrapper.setDocumentation("Wrappes a given MemorySegment into a new " + EnumArray.getName() + ". Performs checks");
                    EnumArray.getFunctions().add(wrapper);
                }
            }
//            {
//                callBackParent = new InterfaceFile(sharedPacket, "CallbackI");
//            }
        }
//        files.add(new JavaClass<>(test));
        files.add(new JavaClass<>(main));
        files.add(new JavaClass<>(PointerArray));
        files.add(new JavaClass<>(EnumArray));
        files.add(new JavaClass<>(typeSafeIntWrapper));
        files.add(new JavaClass<>(inMemoryStruct));
        files.add(new JavaClass<>(inMemoryCallback));
        main.getSubClasses().add(handle);
        files.add(new JavaClass<>(handleI));
//        files.add(new JavaClass<>(callBackParent));
        this.tokens = tokens;

//        String root = new File("stdin.c").getAbsoluteFile().getParent();
//        IO.println(sourceOrigins);




























        for (CParser.ExternalDeclarationContext ext : tree.externalDeclaration()) {
            try {

                if (ext.declaration() == null) {
                    continue;
                }
                String line = null;
                {
//                Map.Entry<Integer, String> fil =
//                sourceOrigins.
                    int searched = ext.start.getTokenIndex();
//                IO.println("searching for " + searched);
                    for(int i = sourceOrigins.size()-1; i >= 0; i--) {
                        if(sourceOrigins.get(i).getKey() < searched){
                            line = sourceOrigins.get(i).getValue();
//                        IO.println(sourceOrigins.get(i).getKey());
                            break;
                        }
                    }
                }
                if(line == null){
                    IO.println("WARNING: something without clang linenumbers: " + ext.getText());
                    continue;
                }
                if(!Main.isFilePartOf(line))
                    continue;

                CParser.DeclarationContext decl = ext.declaration();
                String doc = getDocumentation(ext.start);
                if(doc != null)
                    if(doc.isBlank())
                        doc = null;

//                if(decl.initDeclaratorList() != null) {
//                    IO.println(decl.getText() + " " + decl.initDeclaratorList().getText());
//                    IO.println(decl.initDeclaratorList() + " " + decl.declarationSpecifiers() + " " + decl.attributeDeclaration() + " " + decl.staticAssertDeclaration() + " " + decl.getRuleIndex());
//                }
//
                {
                    var structi = parseStruct(decl);
                    if(structi instanceof ClassFile struct) { //Defined struct
                        struct.setDocumentation(doc);
                        registerType(struct.getName(), struct, TYPE.STRUCT);
//                        struct.getImports().add(sharedPacket+"."+libName+".callbacks.*");
//                        struct.getImports().add(sharedPacket+"."+libName+".enums.*");
//                        struct.getImports().add(sharedPacket+"."+libName+".handles.*");
//                        struct.getImports().add(sharedPacket+"."+libName+".annotations.*");
//                        struct.getImports().add(sharedPacket+"."+libName+".*");
//                        struct.getImports().add("java.util.function.Supplier");
//                        struct.getImports().add("java.lang.foreign.*");
                        struct.setDirectParent(inMemoryStruct, List.of(struct.getName()));
                        var layout = ClassFile.FIELD.of("MemoryLayout", "layout_");
                        StringBuilder str = new StringBuilder();
                        {
                            int rem = struct.getFields().size();
                            for (ClassFile.FIELD field : struct.getFields()) {
                                str.append(javaToValueLayout(field.getType(), field.isPointer()));
                                str.append(".withName(\"").append(field.getName()).append("\")");
                                rem--;
                                if(rem != 0)
                                    str.append(", ");
                            }
                        }
                        layout.setExpression((writ, b)->{
                            writ.write("alignLayout(");
                            writ.write(str.toString());
                            writ.write(")");
                        });
                        layout.setStatic(true);
                        layout.setInternal(false);
                        List<ClassFile.FIELD> otherFields = new ArrayList<>();
                        List<String> constructorLines = new ArrayList<>();
                        struct.getFields().forEach((memb)->{
                            boolean is = !isPrimitive(memb.getType(), true); //is not a primitive
                            var o = type_table.get(memb.getType());
                            var otype = type_type_table.get(memb.getType());
                            if(o == null && is) {//Unknown data
                                memb.setType("MemorySegment");
                                otype = TYPE.STRUCT;
                                is = false;
                            }
                            boolean finalIs = is;
                            TYPE finalOtype = otype;
                            final var valLay = javaToValueLayout(memb.getType(), memb.isPointer());
                            var cach = "$"+memb.getName();
                            final var type = memb.getType();
                            final List<String> types = List.copyOf(memb.getTypes());
                            boolean isInlined = !(memb.isPointer() || (otype!=TYPE.STRUCT)); //Only structs can be inlined
                            { //GETTER
                                var getter = new ClassFile.FUNCTION(memb.getName(), InterfaceFile.MEMBER.of(memb), (writ, b)->{
                                    if(finalIs) {
                                        if(!isInlined) {
                                            writ.printMultiline(getJavaToNativeUpd(finalOtype, valLay, struct.getName(), memb.getName(), cach, type, types), "");
                                        }
                                        writ.println("return this."+cach+";");
                                    } else
                                        writ.println("return this.memory.get("+valLay+", "+struct.getName()+"."+memb.getName()+");");
                                });
                                getter.getModifiers().add("public");
                                getter.getAnnotations().putAll(memb.getAnnotations());
                                getter.setDocumentation(memb.getDocumentation());
                                struct.getFunctions().add(getter);
                            }
                            //Only make setter if memb is pointer or primitive
                            if(!isInlined){ //SETTER
                                var setter = new ClassFile.FUNCTION(memb.getName(), InterfaceFile.MEMBER.of(struct.getName()), (writ, b)->{
                                    if(finalIs) {
                                        writ.println(getNativeToJavaUpd(cach, memb.getName(), finalOtype, struct.getName(), valLay, struct.getName()+"."+memb.getName()));
                                    }
                                    else
                                        writ.println("this.memory.set("+valLay+", "+struct.getName()+"."+memb.getName()+", "+memb.getName()+");");
                                    writ.println("return this;");
                                });
                                var nw = InterfaceFile.MEMBER.of(memb);
                                setter.getMembers().add(nw);
                                setter.getModifiers().add("public");
                                setter.getAnnotations().putAll(memb.getAnnotations());
                                setter.setDocumentation(memb.getDocumentation());
                                struct.getFunctions().add(setter);
                            }
                            if(is) { //Wrapper cache
                                var c = ClassFile.FIELD.of(memb);
                                c.setName(cach);
                                if(isInlined) {
                                    c.setFinal(true);
                                    constructorLines.add("this."+cach+" = "+type+".wrap(memory.asSlice("+memb.getName()+", "+type+".layout_));");
                                }
                                else
                                     c.setFinal(false);
                                c.setInternal(true);
                                otherFields.add(c);
                            }
                            memb.setStatic(true);
                            memb.setInternal(true);
                            memb.setExpression((wr, b)->{
                                wr.write("(int) "+layout.getName()+".byteOffset(MemoryLayout.PathElement.groupElement(\""+memb.getName()+"\"));");
                            });
                            memb.setType("int");
                            memb.getTypes().clear();
                            memb.getAnnotations().clear();
                        });
                        struct.getFields().addFirst(layout);
                        struct.getFields().addAll(otherFields);
                        var constructor = new ClassFile.FUNCTION(struct.getName(), null, (wr, b)->{
                            wr.println("super(memory, arena);");
                            for(var l : constructorLines)
                                wr.println(l);
                        });
                        {
                            var allocator = new ClassFile.FUNCTION("allocateDirect", InterfaceFile.MEMBER.of(struct.getName()), (wr, b)->{
                                wr.println("var arena = Arena.ofAuto();");
                                wr.println("return new " + struct.getName() +"(arena.allocate(" + layout.getName() + "), arena);");
                            });
                            allocator.getModifiers().add("public");
                            allocator.getModifiers().add("static");
                            allocator.setDocumentation("Allocates a new " + struct.getName() + " using an automatic Arena");
                            struct.getFunctions().add(allocator);
                        }
                        {
                            var allocator = new ClassFile.FUNCTION("allocateDirect", InterfaceFile.MEMBER.of(struct.getName()), (wr, b)->{
                                wr.println("return new " + struct.getName() +"(arena.allocate(" + layout.getName() + "), arena);");
                            });
                            allocator.getModifiers().add("public");
                            allocator.getModifiers().add("static");
                            allocator.getMembers().add(InterfaceFile.MEMBER.of("Arena", "arena"));
                            allocator.setDocumentation("Allocates a new " + struct.getName() + " from the given Arena");
                            struct.getFunctions().add(allocator);
                        }
                        {
                            var wrapper = new ClassFile.FUNCTION("wrap", InterfaceFile.MEMBER.of(struct.getName()), (wr, b)->{
                                wr.println("check(memory, "+layout.getName()+");");
                                wr.println("return new " + struct.getName() +"(memory, arena);");
                            });
                            wrapper.getModifiers().add("public");
                            wrapper.getModifiers().add("static");
                            wrapper.getMembers().add(InterfaceFile.MEMBER.of("MemorySegment", "memory"));
                            wrapper.getMembers().add(InterfaceFile.MEMBER.of("Arena", "arena"));
                            wrapper.setDocumentation("Wrappes a given MemorySegment into a new " + struct.getName() + ". Performs checks");
                            struct.getFunctions().add(wrapper);
                        }
                        {
                            var wrapper = new ClassFile.FUNCTION("wrap", InterfaceFile.MEMBER.of(struct.getName()), (wr, b)->{
                                wr.println("check(memory, "+layout.getName()+");");
                                wr.println("return new " + struct.getName() +"(memory, Arena.global());");
                            });
                            wrapper.getModifiers().add("public");
                            wrapper.getModifiers().add("static");
                            wrapper.getMembers().add(InterfaceFile.MEMBER.of("MemorySegment", "memory"));
                            wrapper.setDocumentation("Wrappes a given MemorySegment into a new " + struct.getName() + ". Performs checks");
                            struct.getFunctions().add(wrapper);
                        }

                        constructor.getMembers().add(InterfaceFile.MEMBER.of("MemorySegment", "memory"));
                        constructor.getMembers().add(InterfaceFile.MEMBER.of("Arena", "arena"));
                        constructor.setDocumentation("Internal constructor.");
                        struct.getFunctions().add(constructor);
                        files.add(new JavaClass<>(struct));
                        continue;
                    }
//                    else if(structi != null) {
//                        structi.setDirectParent(handleI, List.of());
//                        handle.getInterfaces().put(structi, List.of());
//                        registerType(structi.getName(), structi, TYPE.HANDLE);
//                        files.add(new JavaClass<>(structi));
//                         continue;
//                    }
                }

                {
                    var en = parseEnum(decl);
                    if(en != null) {
                        registerType(en.getName(), en, TYPE.ENUM);
                        en.setDocumentation(doc);
                        en.getInterfaces().put(typeSafeIntWrapper, List.of(en.getName()));
                        files.add(new JavaClass<>(en));
                        continue;
                    }
                }

                var func = parseFunctions(decl);
                if(func != null) {
                    var m = new ClassFile.FIELD("MethodHandle", func.getName()+"_");
                    m.setFinal(false);
                    m.setInternal(true);
                    m.setStatic(true);
                    var f = new ClassFile.FUNCTION(func.getName(), func.getReturnType(), (a, b)->{
                        a.println("if("+m.getName()+"==null) "+m.getName()+" = " + funcGet.getName()
                                +"(\""+func.getName()+"\","+javaToValueLayout(func.getReturnType().getType(), func.getReturnType().isPointer())
                                +(func.getMembers().isEmpty()?"":(", "+func.getMembers().stream().map((mb)->javaToValueLayout(mb.getType(), mb.isPointer())).collect(Collectors.joining(","))))+");");
                        a.println("try {");
                        a.push();
                        a.printWhite();
                        boolean hasReturn = !func.getReturnType().getType().equals("void");
                        boolean returnsStruct = (type_type_table.get(func.getReturnType().getType()) == TYPE.STRUCT) && !func.getReturnType().isPointer();
                        if(hasReturn) {
                            if(returnsStruct) {
                                a.write("final var arena = Arena.ofAuto();\n");
                                a.printWhite();
                            }
                            a.write("var res = ");
                            a.write('('+javaToPrimitive(func.getReturnType().getType())+')');
                        }
                        a.write(m.getName()+".invokeExact(\n");
                        a.push();
                        int rem = func.getMembers().size();
                        if(returnsStruct) {
                            a.printWhite();
                            a.print("SegmentAllocator.prefixAllocator(arena.allocate("+func.getReturnType().getType()+".layout_))");
                            if(rem != 0)
                                a.write(", ");
                            a.write('\n');
                        }
                        for(var argument : func.getMembers()) {
                            a.printWhite();
                            if(isPrimitive(argument.getType(), true)) {
                                a.print(argument.getName());
                            } else {
                                a.print(getJavaToNative(argument.getName(), argument.getType()));
                            }
                            rem--;
                            if(rem != 0)
                                a.write(", ");
                            a.write('\n');
                        }
                        a.pop();
                        a.println(");");
                        if(hasReturn) {
                            a.printWhite();
                            a.write("return ");
                            a.print(getNativeToJava("res", func.getReturnType().getType(), returnsStruct?"arena":"null"));
                            a.print(";\n");
                        }
                        a.pop();
                        a.println("} catch(Throwable e) {throw new RuntimeException(e);}");
                    });
                    f.setDocumentation(doc+"\n\n"+func.getDocumentation());
                    f.getModifiers().add("public");
                    f.getModifiers().add("static");
                    f.getExcepptions().add("RuntimeException");
                    f.getMembers().addAll(func.getMembers());
                    main.getFunctions().add(f);
                    main.getFields().add(m);
                    continue;
                }
                var funcp = parseFunctionsPointers(decl);
                if(funcp != null) {
                    var intr = new ClassFile(Main.sharedPacket+"."+libName+".callbacks", funcp.getName());
                    intr.setDocumentation("Callback class for " + funcp.getName());
                    funcp.setDocumentation(doc);
//                    funcp.getExcepptions().add("Throwable"); //Callbacks should never throw anything
                    intr.setDirectParent(inMemoryCallback, List.of(intr.getName()));
//                    intr.getImports().add("java.lang.foreign.*");
//                    intr.getImports().add("java.lang.invoke.*");
//                    intr.getImports().add(sharedPacket+"."+libName+".handles.*");
//                    intr.getImports().add(sharedPacket+"."+libName+".annotations.*");
//                    intr.getImports().add(sharedPacket+"."+libName+".structs.*");
//                    intr.getImports().add(sharedPacket+"."+libName+".enums.*");
//                    intr.getImports().add(sharedPacket+"."+libName+".*");
//                    intr.getImports().add("java.util.function.Supplier");
                    var funcInterface = new InterfaceFile(null, "call");
                    funcInterface.getFunctionDeclarations().add(funcp);
                    intr.getSubClasses().add(funcInterface);
                    {
                        var constructor = new ClassFile.FUNCTION(intr.getName(), null, (wr, b)->{
                            wr.println("super(memory, arena, methodHandle);");
                        });
                        constructor.getMembers().add(InterfaceFile.MEMBER.of("MemorySegment", "memory"));
                        constructor.getMembers().add(InterfaceFile.MEMBER.of("Arena", "arena"));
                        constructor.getMembers().add(InterfaceFile.MEMBER.of("MethodHandle", "methodHandle"));
                        intr.getFunctions().add(constructor);
                    }
                    {
                        var allocateDirect = new ClassFile.FUNCTION("allocateDirect", InterfaceFile.MEMBER.of(intr.getName()), (wr, b)->{
                            wr.println(main.getName()+".check();");
                            wr.println("arena = arena == null ? Arena.ofAuto() : arena;");
                            wr.println("try {");
                            wr.push();
                            wr.println("var res = new "+intr.getName()+"(null, arena, null);");
                            wr.println("var methodHandle = MethodHandles.lookup()");
                            wr.push();
                            wr.println(".findVirtual("+intr.getName()+".class, \""+funcp.getName()+"\",");
                            wr.println("MethodType.methodType("+javaToPrimitive(funcp.getReturnType().getType())+".class"+(funcp.getMembers().isEmpty()?"":", "+funcp.getMembers().stream().map((arg)->javaToPrimitive(arg.getType())+".class").collect(Collectors.joining(", ")))+")).bindTo(res);");
                            wr.pop();
                            wr.println("res.memory = "+libName+".linker.upcallStub(methodHandle, callback_descriptor, arena);");
                            wr.println("res.methodHandle = methodHandle;");
                            wr.println("res.javaCallback = call;");
                            wr.println("return res;");
                            wr.pop();
                            wr.println("} catch (NoSuchMethodException | IllegalAccessException e) {throw new RuntimeException(e);}");
                        });
                        intr.getFunctionDeclarations().add(allocateDirect);
                        allocateDirect.getMembers().add(InterfaceFile.MEMBER.of("call", "call"));
                        allocateDirect.getMembers().add(InterfaceFile.MEMBER.of("Arena", "arena"));
                        allocateDirect.getModifiers().add("public");
                        allocateDirect.getModifiers().add("static");
                    }
                    {
                        var allocateDirect = new ClassFile.FUNCTION("allocateDirect", InterfaceFile.MEMBER.of(intr.getName()), (wr, b)->{
                            wr.println("return allocateDirect(call, Arena.ofAuto());");
                        });
                        intr.getFunctionDeclarations().add(allocateDirect);
                        allocateDirect.getMembers().add(InterfaceFile.MEMBER.of("call", "call"));
                        allocateDirect.getModifiers().add("public");
                        allocateDirect.getModifiers().add("static");
                    }
                    {
                        var wrap = new ClassFile.FUNCTION("wrap", InterfaceFile.MEMBER.of(intr.getName()), (wr, b)->{
                            wr.println(main.getName()+".check();");
                            wr.println("final var methodHandle = " + libName + ".linker.downcallHandle(memory, callback_descriptor);");
                            wr.println("call javaCallback = ("+funcp.getMembers().stream().map(InterfaceFile.MEMBER::getName).collect(Collectors.joining(", "))+")->{");
                            wr.push();
                            wr.println("try {");
                            wr.push();
                            wr.printWhite();
                            boolean hasReturn = !funcp.getReturnType().getType().equalsIgnoreCase("void");
                            boolean returnsStruct = (type_type_table.get(funcp.getReturnType().getType()) == TYPE.STRUCT) && !funcp.getReturnType().isPointer();
                            if(hasReturn) {
                                if(returnsStruct) {
                                    wr.write("final var arenaB = Arena.ofAuto();\n");
                                    wr.printWhite();
                                }
                                wr.write("var res2 = ");
                                wr.write('('+javaToPrimitive(funcp.getReturnType().getType())+')');
                            }

                            wr.write("methodHandle.invokeExact("
                                    +(returnsStruct?("SegmentAllocator.prefixAllocator(arenaB.allocate("+funcp.getReturnType().getType()+".layout_))"+(funcp.getMembers().isEmpty()?"":", ")):"")
                                    +funcp.getMembers().stream().map((arg)->getJavaToNative(arg.getName(), arg.getType())).collect(Collectors.joining(", "))+");");
                            wr.write('\n');
                            if(hasReturn) {
                                wr.println("return " + getNativeToJava("res2", funcp.getReturnType().getType(), returnsStruct?"arenaB":"null")+";");
                            }
                            wr.pop();
                            wr.println("} catch(Throwable e) {throw new RuntimeException(e);}");
                            wr.pop();
                            wr.println("};");
                            wr.println("var res = new "+intr.getName()+"(memory, arena, methodHandle);");
                            wr.println("res.javaCallback = javaCallback;");
                            wr.println("return res;");
                        });
                        intr.getFunctionDeclarations().add(wrap);
                        wrap.getMembers().add(InterfaceFile.MEMBER.of("MemorySegment", "memory"));
                        wrap.getMembers().add(InterfaceFile.MEMBER.of("Arena", "arena"));
                        wrap.getModifiers().add("public");
                        wrap.getModifiers().add("static");
                    }
                    {
                        var wrap = new ClassFile.FUNCTION("wrap", InterfaceFile.MEMBER.of(intr.getName()), (wr, b)->{
                            wr.println("return wrap(memory, Arena.global());");
                        });
                        intr.getFunctionDeclarations().add(wrap);
                        wrap.getMembers().add(InterfaceFile.MEMBER.of("MemorySegment", "memory"));
                        wrap.getModifiers().add("public");
                        wrap.getModifiers().add("static");
                    }
                    {
                        var callback_descriptor = new ClassFile.FIELD("FunctionDescriptor", "callback_descriptor");
                        callback_descriptor.setInternal(true);
                        callback_descriptor.setFinal(true);
                        callback_descriptor.setStatic(true);
                        callback_descriptor.setExpression((wr, b)->{
                            String args = funcp.getMembers().stream().map((mb)->javaToValueLayout(mb.getType(), mb.isPointer())).collect(Collectors.joining(","));
                            if(funcp.getReturnType().getType().equalsIgnoreCase("void"))
                                wr.write("FunctionDescriptor.ofVoid("+args+")");
                            else
                                wr.write("FunctionDescriptor.of("+javaToValueLayout(funcp.getReturnType().getType(), funcp.getReturnType().isPointer())+", "+args+")");
                        });
                        intr.getFields().add(callback_descriptor);
                    }
                    {
                        var internalTarget = new ClassFile.FUNCTION(funcp.getName(), funcp.getReturnType(), (wr, b)->{
                            wr.printWhite();
                            if(!funcp.getReturnType().getType().equalsIgnoreCase("void"))
                                wr.write("return ");
                            wr.write("javaCallback."+funcp.getName()+"("+funcp.getMembers().stream().map((arg)->getNativeToJava(arg.getName(), arg.getType(), "null")).collect(Collectors.joining(", "))+");\n");
                        });
                        for(var arg : funcp.getMembers()) {
                            internalTarget.getMembers().add(InterfaceFile.MEMBER.of(javaToPrimitive(arg.getType()), arg.getName()));
                        }
//                        internalTarget.getExcepptions().add("Throwable"); //Callbacks should never throw anything
                        intr.getFunctionDeclarations().add(internalTarget);
                    }
                    {
                        var javaCallback = ClassFile.FIELD.of("call", "javaCallback");
                        javaCallback.setFinal(false);
                        javaCallback.setInternal(true);
                        intr.getFields().add(javaCallback);
                    }
//                a.println("if("+m.getName()+"==null) "+m.getName()+" = " + funcGet.getName()+"(\""+func.getName()+"\","+javaToValueLayout(func.getReturnType().getType())+", "+func.getMembers().stream().map((mb)->javaToValueLayout(mb.getType())).collect(Collectors.joining(","))+");");

                    // Now pass `callbackPtr` to native code

                    files.add(new JavaClass<>(intr));
                    registerType(intr.getName(), intr, TYPE.CALLBACK);
                    continue;
                }
                //Remaining typedefs (eg. Bitmasks)




                var typedef = parseTypedef(decl);
                if(typedef instanceof ClassFile.FIELD tt) {
                    main.getFields().add(tt);
                } else if(typedef instanceof AnnotationFile af) {
                    files.add(new JavaClass<>(af));
                } else if(typedef instanceof InterfaceFile i) {
                    i.setDirectParent(handleI, List.of());
                    handle.getInterfaces().put(i, List.of());
                    registerType(i.getName(), i, TYPE.HANDLE);
                    files.add(new JavaClass<>(i));
                    files.add(new JavaClass<>(i));
                }



            } catch(Throwable e) {
                IO.println("Failed to parse element " + ext.getText());
                e.printStackTrace();
            }
        }
    }

//    protected static boolean isTypedef(CParser.DeclarationContext ctx) {
//
//        if (ctx.declarationSpecifiers() == null)
//            return false;
//
//        return ctx.declarationSpecifiers().getText().contains("typedef");
//    }

//    protected boolean containsStruct(CParser.DeclarationContext ctx) {
//
//        if (ctx.declarationSpecifiers() == null)
//            return false;
//        if(ctx.initDeclaratorList() != null) {
////            IO.println(ctx.initDeclaratorList().initDeclarator().getFirst().getText());
//            return false;
//        }
//
//        for (CParser.DeclarationSpecifierContext spec :
//                ctx.declarationSpecifiers().declarationSpecifier()) {
//            if (spec.typeSpecifier() != null &&
//                    spec.typeSpecifier().structOrUnionSpecifier() != null) {
//
//                return true;
//            }
//        }
//        return false;
//    }
//
//    protected boolean containsEnum(CParser.DeclarationContext ctx) {
//
//        if (ctx.declarationSpecifiers() == null)
//            return false;
//
//        for (CParser.DeclarationSpecifierContext spec :
//                ctx.declarationSpecifiers().declarationSpecifier()) {
//
//            if (spec.typeSpecifier() != null &&
//                    spec.typeSpecifier().enumSpecifier() != null) {
//
//                return true;
//            }
//        }
//
//        return false;
//    }

    protected InterfaceFile.FUNCTION_DECL parseFunctions(CParser.DeclarationContext ctx) {
        InterfaceFile.FUNCTION_DECL res = null;

        if (ctx.initDeclaratorList() == null)
            return null;

        for (CParser.InitDeclaratorContext init : ctx.initDeclaratorList().initDeclarator()) {

            CParser.DeclaratorContext declarator = init.declarator();
            if (declarator == null)
                continue;

            CParser.DirectDeclaratorContext direct = declarator.directDeclarator();

            if (direct == null || direct.parameterTypeList().isEmpty())
                continue;
            if(direct.Identifier() == null)
                continue;

            String name = direct.Identifier().getText();
//            if(ignoreInternals)
//                if(name.startsWith("_"))
//                    continue;
            if(prefix != null)
                if(!name.toLowerCase().startsWith(prefix))
                    continue;
            InterfaceFile.MEMBER returnType = parseMember(ctx);
            assert returnType != null;
            resolveType(returnType);

            res = new InterfaceFile.FUNCTION_DECL(name, returnType);

            res.setDocumentation(ctx.getText());

            for (CParser.ParameterTypeListContext plist : direct.parameterTypeList()) {

                for (CParser.ParameterDeclarationContext p :
                        plist.parameterList().parameterDeclaration()) {
                    var para = parseParameter(p);
                    if(para != null) {
                        resolveType(para);
                        res.getMembers().add(para);
                    }
                }
            }
//            System.out.println();
        }
        return res;
    }

    protected InterfaceFile.FUNCTION_DECL parseFunctionsPointers(CParser.DeclarationContext ctx) {
        InterfaceFile.FUNCTION_DECL res = null;

        if (ctx.initDeclaratorList() == null)
            return null;

        for (CParser.InitDeclaratorContext init : ctx.initDeclaratorList().initDeclarator()) {

            CParser.DeclaratorContext declarator = init.declarator();
            if (declarator == null)
                continue;

            CParser.DirectDeclaratorContext direct = declarator.directDeclarator();
            if (direct == null || direct.parameterTypeList().isEmpty())
                continue;
            if(direct.declarator() == null) {
//                IO.println("ERROR " + direct.getText());
                continue;
            }
            String name = direct.declarator().getText().replaceAll("\\*", "");
//            if(ignoreInternals)
//                if(name.startsWith("_"))
//                    continue;
            if(prefix != null)
                if(!name.toLowerCase().startsWith(prefix))
                    continue;
            InterfaceFile.MEMBER returnType = parseMember(ctx);
            assert returnType != null;
            resolveType(returnType);
            res = new InterfaceFile.FUNCTION_DECL(name, returnType);

            for (CParser.ParameterTypeListContext plist : direct.parameterTypeList()) {

                if (plist.parameterList() == null)
                    continue;

                for (CParser.ParameterDeclarationContext p :
                        plist.parameterList().parameterDeclaration()) {
                    if(p.declarator() == null) //May be (void) on function pointers
                        continue;
                    var para = parseParameter(p);
                    if(para != null) {
                        resolveType(para);
                        res.getMembers().add(para);
                    }
                }
            }
        }

        return res;
    }

    protected ClassFile parseStruct(CParser.DeclarationContext ctx) {

        ClassFile res = null;

        for (CParser.DeclarationSpecifierContext spec :
                ctx.declarationSpecifiers().declarationSpecifier()) {
            if (spec.typeSpecifier() == null)
                continue;
            CParser.StructOrUnionSpecifierContext e =
                    spec.typeSpecifier().structOrUnionSpecifier();
            if (e == null)
                continue;
            if(e.Identifier() == null)
                continue;
            String name = e.Identifier().getText();
//            if(ignoreInternals)
//                if(name.startsWith("_"))
//                    continue;
            if(prefix != null)
                if(!name.toLowerCase().startsWith(prefix))
                    continue;
            //TODO parse members res.getMembers().add(parseMember(p.declarationSpecifiers().declarationSpecifier(), p.declarator()));
//            System.out.println("Enum: " + name);
            res = new ClassFile(Main.sharedPacket+"."+libName+".structs", name);
            if(e.memberDeclarationList() != null) {//Regarding regular structures
                for (var md : e.memberDeclarationList().memberDeclaration()) {
                    var mem = parseMember(md);
                    if (mem != null) {
                        resolveType(mem);
                        var field = ClassFile.FIELD.of(mem);
                        field.setFinal(false);
                        ((ClassFile) res).getFields().add(field);
                    }
                }
            } else res = null;
//            else { //Regarding handles
//                if(ctx.initDeclaratorList() != null)
//                    for (CParser.InitDeclaratorContext initDeclaratorContext : ctx.initDeclaratorList().initDeclarator()) {
//                        var mem = parseMember(ctx);
//                        assert mem != null;
//                        resolveType(mem);
//                        if(!mem.isPointer()) {
//                            IO.println("Warning, non-pointer struct aliases not implemented!");
//                        } else {
//                            res = new InterfaceFile(sharedPacket+"."+libName+".handles", mem.getName());
//                            //TODO interception/object-orientation-gen
//                        }
//                    }
//            }
        }
        return res;
    }

    protected EnumFile parseEnum(CParser.DeclarationContext ctx) {

        for (CParser.DeclarationSpecifierContext spec :
                ctx.declarationSpecifiers().declarationSpecifier()) {

            if (spec.typeSpecifier() == null)
                continue;

            CParser.EnumSpecifierContext e =
                    spec.typeSpecifier().enumSpecifier();

            if (e == null)
                continue;
            if(e.Identifier() == null)
                continue;
            String name = e.Identifier().getText();
//            if(ignoreInternals)
//                if(name.startsWith("_"))
//                    continue;
            if(prefix != null)
                if(!name.toLowerCase().startsWith(prefix))
                    continue;

//            System.out.println("Enum: " + name);
            EnumFile res = new EnumFile(Main.sharedPacket+"."+libName+".enums", name);
            res.getFields().add(new ClassFile.FIELD("int", "value"));
            res.getFunctionDeclarations().add(ClassFile.FUNCTION.of("value", InterfaceFile.MEMBER.of("int"), new String[]{"public"}, null, null,
                    (a, b)->{
                        a.println("return this.value;");
                    }
            ));

            if (e.enumeratorList() == null)
                return null;

            for (CParser.EnumeratorContext en :
                    e.enumeratorList().enumerator()) {

                String documentation = getDocumentation(en.getStart());
                if(documentation != null)
                    if(documentation.isBlank())
                        documentation = null;

                String enumName = en.enumerationConstant().getText();

                String value = en.constantExpression() != null
                        ? en.constantExpression().getText()
                        : "";
                var enm = new EnumFile.ENUM_MEMBER(enumName, value);
                enm.setDocumentation(documentation);
                res.getMembers().add(enm);
//                System.out.println("  " + enumName +
//                        (value.isEmpty() ? "" : " = " + value));
            }
            {
                ClassFile.FUNCTION get = new ClassFile.FUNCTION("valueOf", InterfaceFile.MEMBER.of(res.getName()), (writ, b)->{
                    writ.println("return switch (value) {");
                    writ.push();
                    for(var vls : res.getMembers()) {
                        writ.println("case " + vls.getArgs()[0] + "->" + vls.getName() + ";");
                    }
                    writ.println("default -> throw new IllegalStateException(\"Unexpected value: \" + value);");
                    writ.pop();
                    writ.println("};");
                });
                get.getMembers().add(InterfaceFile.MEMBER.of("int", "value"));
                get.getModifiers().add("public");
                get.getModifiers().add("static");
                res.getFunctionDeclarations().add(get);
            }
            return res;
        }
        return null;
    }

    protected Object parseTypedef(CParser.DeclarationContext ctx) {
        if (ctx.initDeclaratorList() == null) return null;
//        IO.println(ctx.getText());
        var mem = parseMember(ctx);
        assert mem != null;
//            if(ignoreInternals)
//                if(mem.getType().startsWith("_"))
//                    continue;
        for (var init : ctx.initDeclaratorList().initDeclarator()) {
            if(init.initializer() != null) { //Some typedef that maps to an actual value
                var parent = (AnnotationFile) type_table.get(mem.getType());
                resolveType(mem);
                var field = ClassFile.FIELD.of(mem);
                field.setExpression((wr, b)->{
                    wr.write(init.initializer().getText());
                });
                if(parent != null)
                    field.getAnnotations().put(parent, Map.of());
                field.setStatic(true);
                return field;
            } else {
                if(mem.getType().equalsIgnoreCase(mem.getName())) { //Just define it. Since no type is given, we assume it's some kind of pointer
//                    IO.println("WARNING, recursive types?? " + mem + " " + ctx.getText());
                    return new InterfaceFile(Main.sharedPacket+"."+libName+".handles", mem.getName());
                }else {
                    translateType(mem);
                    boolean isPrimitiveTypeDef = isPrimitive(resolveTypeAlias(mem.getType(), false), false);
                    typedef_table.put(mem.getName(), mem);
                    if(isPrimitiveTypeDef) { //If typedef refers to eg. an bitflag (represented as a primitive, eg. integer)
                        var ann = new AnnotationFile(Main.sharedPacket + "." + libName + ".annotations", mem.getName());
                        registerType(mem.getName(), ann, TYPE.ANNOTATION);
                        var parent = (AnnotationFile) type_table.get(mem.getType());
                        if (parent != null)
                            ann.getAnnotations().put(parent, Map.of());
                        ann.setDocumentation("Generated annotation");
                        return ann;
                    } else { //Resolves to some pointer (MemorySegment). Eg. pointer or struct
//                        IO.println(mem.getName() + " " + mem.isPointer());
                        return new InterfaceFile(Main.sharedPacket+"."+libName+".handles", mem.getName());
                    }
                }
            }
        }
        return null;
    }


    protected String cleanComment(String comment) {

        comment = comment
                .replace("/*", "")
                .replace("*/", "")
                .replace("//", "");

        String[] lines = comment.split("\n");

        StringBuilder out = new StringBuilder();

        for (String line : lines) {

            line = line.strip();

            if (line.startsWith("*"))
                line = line.substring(1).strip();

            out.append(line).append("\n");
        }

        return out.toString().trim();
    }

    protected String getDocumentation(Token start) {
        int tokenIndex = start.getTokenIndex();

        List<Token> hidden =
                tokens.getHiddenTokensToLeft(tokenIndex);

        if (hidden == null)
            return null;

        StringBuilder doc = new StringBuilder();

        for (Token t : hidden) {

            String text = t.getText();

            if (text.startsWith("/*")) {
                doc.append(text, 2, text.length()-2).append("\n");
                break; //Only get one comment block
            } else if(text.startsWith("//")) {
                doc.append(text.substring(2)).append("\n");
            }
        }

        return doc.toString();
    }

    protected String getNativeToJavaUpd(String cach, String memName, TYPE finalOtype, String structName, String valLay, String offset) {
        boolean str = false;
        return "this."+cach+" = " + memName + ";\n"
            +switch (finalOtype) {
                case ENUM: { //Enums
                    yield "this.memory.set(ValueLayout.JAVA_INT, "+offset+", "+memName+"==null?0:"+memName+".value());";
                }
                case STRUCT: { //Structs
                    if(!valLay.endsWith("ADDRESS"))
                        throw new IllegalStateException("STRUCT CANNOT HAVE VALUELAYOUT " + valLay);
                    yield "this.memory.set(ValueLayout.ADDRESS, "+offset+", "+memName+"==null?MemorySegment.NULL:"+memName+".memory);";
                }
                case HANDLE: { //Handles
                    if(!valLay.endsWith("ADDRESS"))
                        throw new IllegalStateException("HANDLE CANNOT HAVE VALUELAYOUT " + valLay);
                    yield "this.memory.set(ValueLayout.ADDRESS, "+offset+", "+memName+"==null?MemorySegment.NULL:"+"((java.util.function.Supplier<MemorySegment>)"+memName+").get());";
                }
                case NAMED_PRIMITIVE: { //eg. Bitset
                    yield "this.memory.set("+valLay+", "+offset+", "+memName+");";
                }
                case CALLBACK: { //CALLBACK
                    if(!valLay.endsWith("ADDRESS"))
                        throw new IllegalStateException("CALLBACK CANNOT HAVE VALUELAYOUT " + valLay);
                    yield "this.memory.set(ValueLayout.ADDRESS, "+offset+", "+memName+"==null?MemorySegment.NULL:"+"Struct.getMemory("+memName+"));";
    //                                            writ.println("this.memory.set("+valLay+", "+struct.getName()+"."+memName+", "+memName+");");
                }
                case PRIMITIVE: { //PRIMITIVE (should never actually enter)
                    yield "this.memory.set("+valLay+", "+offset+", "+memName+");";
                }
                default:
                    throw new IllegalStateException("Unexpected value: " + cach);
            };
    }

    protected String getJavaToNativeUpd(TYPE finalOtype, String valLay, String structName, String memName, String cach, String type, List<String> types) {
        String arrayGen = ".wrap(n)";
        if (type.equalsIgnoreCase(PointerArray.getName())) {
            finalOtype = TYPE.STRUCT;
            arrayGen = ".wrap(n, 0)";
        } else if (type.equalsIgnoreCase(EnumArray.getName())) {
            finalOtype = TYPE.STRUCT;
            if(types.isEmpty()) {
                throw new IllegalStateException("Member " + memName + " Is Enumarray, but does not have any types!");
            }
            arrayGen = ".wrap(n, 0, "+types.getFirst()+"::valueOf)"; //First should always be present on any kind of Array
        }
        return switch (finalOtype) {
            case STRUCT -> "var n = this.memory.get("+valLay+", "+structName+"."+memName+");\n"
                +"if(n.address() == 0) this."+cach+" = null;\n"
                +"else if(this."+cach+" == null) this."+cach+" = "+type+arrayGen+";\n"
                +"else if(n.address() != this."+cach+".memory.address()) this."+cach+" = "+type+arrayGen+";\n";
            case HANDLE -> "var n = this.memory.get("+valLay+", "+structName+"."+memName+");\n"
                +"if(n.address() == 0) this."+cach+" = null;\n"
                +"else if(this."+cach+" == null) this."+cach+" = new "+libName+".Handle(n);\n"
                +"else if(n.address() != ((Supplier<MemorySegment>)this."+cach+").get().address()) this."+cach+" = new "+libName+".Handle(n);";

            case ENUM -> "var n = this.memory.get("+valLay+", "+structName+"."+memName+");\n"
                +"if(n == 0) this."+cach+" = null;\n"
                +"else if(this."+cach+" == null) this."+cach+" = "+type+".valueOf(n);\n"
                +"else if(n != this."+cach+".value()) this."+cach+" = "+type+".valueOf(n);";

            case CALLBACK -> "var n = this.memory.get("+valLay+", "+structName+"."+memName+");\n"
                +"if(n.address() == 0) this."+cach+" = null;\n"
                +"else if(this."+cach+" == null) this."+cach+" = "+type+".wrap(n);\n"
                +"else if(n.address() != Struct.getMemory(this."+cach+").address()) this."+cach+" = "+type+".wrap(n);";
            default -> {
                throw new IllegalStateException("Unexpected " + finalOtype + " " + structName + " " + memName);
            }
        };
    }

    protected String getJavaToNative(String varname, String type) {
        var otype = type_type_table.getOrDefault(type, TYPE.PRIMITIVE); //Should automatically be Struct on pointers!
        IntBuffer bb = null;
        return switch (otype) {
            case ENUM: { //Enums
                yield "(int)("+varname+"==null?0:"+varname+".value()"+")";
            }
            case STRUCT: { //Structs
                yield "(MemorySegment)("+varname+"==null?MemorySegment.NULL:Struct.getMemory("+varname+")"+")";
            }
            case HANDLE: { //Handles
                yield "(MemorySegment)("+varname+"==null?MemorySegment.NULL:((Supplier<MemorySegment>)"+varname+").get()"+")";
            }
            case CALLBACK: { //CALLBACK
                yield "(MemorySegment)("+varname+"==null?MemorySegment.NULL:Struct.getMemory("+varname+")"+")";
            }
            case PRIMITIVE, NAMED_PRIMITIVE: { //PRIMITIVE
                yield "("+varname+")";
            }
            default:
                throw new IllegalStateException("Unexpected value: " + otype);
        };
    }

    protected String getNativeToJava(String varname, String destType, String structArena) {
        var otype = type_type_table.getOrDefault(destType, TYPE.PRIMITIVE);
        boolean str = false;
        if (destType.equalsIgnoreCase(PointerArray.getName())) {//If is pointer
            otype = TYPE.STRUCT;
            str = true;
         }
        return switch (otype) {
            case ENUM: { //Enums
                yield "((int)"+varname+")==0?null:"+destType+".valueOf((int)"+varname+")";
            }
            case STRUCT: { //Structs
                yield str ? "((MemorySegment)"+varname+").address() == 0?null:"+destType+".wrap(((MemorySegment)"+varname+").reinterpret(Arena.global(), null), "+structArena+", 0)"
                            : "((MemorySegment)"+varname+").address() == 0?null:"+destType+".wrap(((MemorySegment)"+varname+").reinterpret(Arena.global(), null), "+structArena+")";
            }
            case HANDLE: { //Handles
                yield "((MemorySegment)"+varname+").address() == 0?null:"+"new "+libName+".Handle(((MemorySegment)"+varname+").reinterpret(Arena.global(), null))";
            }
            case CALLBACK: { //CALLBACK
                yield "((MemorySegment)"+varname+").address() == 0?null:"+destType+".wrap(((MemorySegment)"+varname+").reinterpret(Arena.global(), null))";
            }
            case PRIMITIVE, NAMED_PRIMITIVE: { //PRIMITIVE
                yield "("+destType+")"+varname;
            }
            default:
                throw new IllegalStateException("Unexpected value: " + otype);
        };
    }

    protected String javaToPrimitive(String s) {
        return switch (s) {
            case "void" -> "void";
            case "int" -> "int";
            case "long" -> "long";
            case "short" -> "short";
            case "byte" -> "byte";
            case "double" -> "double";
            case "float" -> "float";
            case "boolean" -> "boolean";
            default -> {
                var o = type_type_table.get(s);
                if(o == null)
                    yield "MemorySegment";
                yield switch (o) {
                    case STRUCT -> "MemorySegment";
                    case HANDLE -> "MemorySegment";
                    case ENUM -> "int";
                    case CALLBACK -> "MemorySegment";
                    default -> throw new IllegalArgumentException("Not expected " + o + " of " + s + "!");
                };
            }
        };
    }
    protected String javaToValueLayout(String s, boolean isPointer) {
        var m = resolveIfPointer(s);
        if(!isPointer) { //If not declared as pointer
            if(m != null) {
                s = m.getType();
                isPointer = true;
            }
        } else { //If is pointer of pointer
            if(m != null)
                s = PointerArray.getName()+"<"+s+">";
        }
        return switch (s) {
            case "int" -> "ValueLayout.JAVA_INT";
            case "long" -> "ValueLayout.JAVA_LONG";
            case "short" -> "ValueLayout.JAVA_SHORT";
            case "byte" -> "ValueLayout.JAVA_BYTE";
            case "double" -> "ValueLayout.JAVA_DOUBLE";
            case "float" -> "ValueLayout.JAVA_FLOAT";
            case "boolean" -> "ValueLayout.JAVA_BOOLEAN";
            case "void" -> "null";
            default -> {
                var o = type_type_table.get(s);
                if(o == null)
                    yield "ValueLayout.ADDRESS";
                yield switch (o) {
                    case STRUCT -> isPointer ? "ValueLayout.ADDRESS" : s+".layout_";
                    case HANDLE -> {
                        if(!isPointer)
                            throw new IllegalStateException("Handles have to be pointers!");
                        yield "ValueLayout.ADDRESS";
                    }
                    case ENUM -> {
                        if(isPointer)
                            throw new IllegalStateException("Enums cannot pointers!");
                        yield "ValueLayout.JAVA_INT";
                    }
                    case CALLBACK -> {
                        if(!isPointer)
                            throw new IllegalStateException("Callbacks have to be pointers!");
                        yield "ValueLayout.ADDRESS";
                    }
                    default -> throw new IllegalArgumentException("Not expected " + o + " of " + s + "!");
                };
            }

        };
    }
    public boolean isPrimitive(String type, final boolean memorysegment) {
        return switch (type) {
            case "int", "long", "short", "byte", "double", "float", "boolean" -> true;
            case "MemorySegment" -> memorysegment;
            default -> false;
        };
    }

}
