package io.github.kartoffell.vulkangen;

import io.github.kartoffell.CTypeParser;
import io.github.kartoffell.objs.AnnotationFile;
import io.github.kartoffell.objs.ClassFile;
import io.github.kartoffell.objs.InterfaceFile;
import io.github.kartoffell.objs.JavaClass;
import org.lwjgl.PointerBuffer;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.vulkan.VK13;
import org.w3c.dom.Node;

import java.lang.reflect.Method;
import java.util.*;
import java.util.stream.Collectors;

import static org.lwjgl.system.MemoryStack.stackGet;
import static org.lwjgl.system.MemoryUtil.*;

//public class Extractor2 extends Tools{
//
//    public enum FEATURE_REQUIRE_TYPE {
//        ADD,
//        REMOVE,
//        DEPRECATE;
//
//    }
//
//
//    public record cmd(String name, String returnType, List<parameter> parameters, List<String> successCodes, List<String> errorCodes) {}
//    public record parameter(String type, String name, boolean optional, String textContent, CTypeParser.CType ctype) {}
//
//    public record error_code(String name, int value, String description) {}
//
//    public void functions(FEATURE_REQUIRE_TYPE featureRequireType, Node require, Map<String, Method> table, Map<String, cmd> commands, Class<?> finalCl, Set<String> dispatchableTypes, Map<String, InterfaceFile> objects, Map<InterfaceFile, ClassFile> batched_objects, String versionPackage, Map<Object, ClassFile> featureLatestParents, Map<String, String> objectParents, String fnumber, String lwjglp, String implV, ClassFile VK, ClassFile base_error, List<JavaClass<?>> files, AnnotationFile vkResult) {
//        {
//
//            forEveryChildElement(require, (command) -> {
//                final var name = requireAttr(command, "name");
////                boolean isCmd = false;
////                if (name.startsWith("Cmd")) {
////                    name = name.substring(3);
////                    isCmd = true;
////                }
//                // prefix Verb Object Property
////                            var words = splitWords(name);
////                            IO.println(words + " " + name);
////                            final var verb = words.removeFirst();
////
//
//                var cmd = commands.get(name);
//                if (cmd == null)
//                    throw new IllegalStateException("Command " + name + " not found!");
//                if (cmd.name.equalsIgnoreCase("vkGetInstanceProcAddr")) {
//                    IO.println("Silently skipping vkGetInstanceProcAddr of " + finalCl);
//                    return;
//                }
//                final boolean isStatic;
//                final ClassFile object;
//                if(!cmd.parameters.isEmpty()) {
//                    var o = objects.get(cmd.parameters.getFirst().type());
//                    if(o != null) {
//                        isStatic = false;
//                        if (!batched_objects.containsKey(o)) {
//                            var ifil = new ClassFile(versionPackage, o.getName());
//                            batched_objects.put(o, ifil);
//                            ifil.getInterfaces().put(o, List.of());
//                            var latestParent = featureLatestParents.get(o);
//                            var vkParent = objects.get(objectParents.get(o.getName()));
////                                                    IO.println("Object " + object.getName() + " latest " + objectParents.get(object.getName()) + " " + vkParent);
//                            var parent = vkParent == null ? null : InterfaceFile.MEMBER.of(vkParent.getAbsoluteName(), "parent");
//                            var handle = InterfaceFile.MEMBER.of(lwjglp + '.' + o.getName(), "handle");
//                            if (latestParent != null) { //If not first of a kind
//                                ifil.setDirectParent(latestParent, List.of());
//                                { //Constructor (of children)
//                                    var constr = new ClassFile.FUNCTION(ifil.getName(), null, (wr, _) -> {
//                                        if (parent != null) wr.println("super(handle, parent);");
//                                        else wr.println("super(handle);");
//                                    });
//                                    constr.getMembers().add(handle);
//                                    if (parent != null)
//                                        constr.getMembers().add(parent);
//                                    constr.getModifiers().add("protected");
//                                    ifil.getFunctions().add(constr);
//                                }
//                                { //Static producer
//                                    var constr = new ClassFile.FUNCTION(ifil.getName(), InterfaceFile.MEMBER.of(ifil.getName()), (wr, _) -> {
//                                        if (parent != null)
//                                            wr.println("return new " + ifil.getName() + "(handle, parent);");
//                                        else wr.println("return new " + ifil.getName() + "(handle);");
//
//                                    });
//                                    constr.getMembers().add(handle);
//                                    if (parent != null)
//                                        constr.getMembers().add(parent);
//                                    constr.getModifiers().add("public");
//                                    constr.getModifiers().add("static");
//                                    ifil.getFunctions().add(constr);
//                                }
//                            } else { //If first of a kind
//                                { //Constructor
//                                    var constr = new ClassFile.FUNCTION(ifil.getName(), null, (wr, _) -> {
//                                        wr.println("this.handle = handle;");
//                                        if (parent != null)
//                                            wr.println("this.parent = parent;");
//                                    });
//                                    constr.getMembers().add(handle);
//                                    if (parent != null)
//                                        constr.getMembers().add(parent);
//                                    constr.getModifiers().add("protected");
//                                    ifil.getFunctions().add(constr);
//                                }
//                                {
//                                    var getter = new ClassFile.FUNCTION("getHandle", handle, (wr, _) -> {
//                                        wr.println("return this.handle;");
//                                    });
//                                    getter.getModifiers().add("public");
//                                    ifil.getFunctions().add(getter);
//                                }
//                                ifil.getFields().add(ClassFile.FIELD.of(handle));
//                                if (parent != null) {
//                                    var getter = new ClassFile.FUNCTION("getParent", parent, (wr, _) -> {
//                                        wr.println("return this.parent;");
//                                    });
//                                    getter.getModifiers().add("public");
//                                    ifil.getFunctions().add(getter);
//                                    ifil.getFields().add(ClassFile.FIELD.of(parent));
//                                }
//                            }
//                        }
//                        object = batched_objects.get(o);
//                    } else {isStatic = true; object=VK;}
//                } else {isStatic = true; object=VK;}
//
//
////                IO.println(isStatic);
//
//
//                if(featureRequireType == FEATURE_REQUIRE_TYPE.ADD || featureRequireType == FEATURE_REQUIRE_TYPE.DEPRECATE) { //Adding a new function (functions may be added and being directly deprecated)
//                    boolean isDeprecated = featureRequireType == FEATURE_REQUIRE_TYPE.DEPRECATE;
//                    if(object.getFunctionByName(name) != null)
//                        return; //Ignore
//                    var lwjglCmd = table.get('n' + name); //Get unsafe variant!
//                    if (lwjglCmd == null)
//                        lwjglCmd = table.get(name); //Get safe variant -> there is no unsafe variant!
//                    if (lwjglCmd == null)
//                        throw new IllegalStateException("Command " + name + " not found in lwjgl! " + finalCl + " (" + "VK" + fnumber + ")");
//                    Method finalLwjglCmd = lwjglCmd;
//                    var natParams = lwjglCmd.getParameters();
//                    if (natParams.length != cmd.parameters.size())
//                        throw new IllegalStateException("Parameter mismatch of '" + name + "'! LWJGL: " + Arrays.stream(natParams).map((pp) -> pp.getType().getSimpleName() + " " + pp.getName()).collect(Collectors.joining(", ")) + " vs " + cmd.parameters.stream().map((pp) -> pp.type + " " + pp.name).collect(Collectors.joining(", ")));
//                    final boolean isDirectReturn = cmd.successCodes.size() <=1;
//                    List<String> types = new ArrayList<>();
//                    List<String> names = new ArrayList<>();
//                    List<String> namesAccess = new ArrayList<>();
//                    List<parameter> params = new ArrayList<>(cmd.parameters);
////                    if(params.get(i).ctype().pointerDepth > 1)
////                        throw new IllegalStateException("Pointer depth beyond 1 not supported! " + cmd.name + " " + params.get(i).textContent);
//                    boolean requireStack = false;
//                    List<String> preCalc = new ArrayList<>();
//                    for (int i = 0; i < params.size(); i++) { //May not not add any parametes
//                        final var param = params.get(i);
//                        final var nnn = param.name;
//                        final var type = param.type;
//                        final var ctype = param.ctype();
//
//                        final var memAddress = param.optional ? "memAddressSafe" : "memAddress";
////                        final var memUTF8 = param.optional ? "memUTF8Safe" : "memUTF8";
//                        int ptrDepth = ctype.pointerDepth;
//                        String base = ctype.baseType;
//
//                        var obj = objects.get(base);
//
//                        final String res, nameAcc;
//                        String preAnnotation = param.optional ? "@Nullable" : "@NonNull";
//
////                        {
////                            res = natParams[i].getType().getSimpleName();
////                            nameAcc = nnn;
////                        }
//
//                        if (ptrDepth == 0) {
//                            // ===== ORIGINAL LOGIC (no pointer) =====
//                            if (obj != null) {
//                                res = obj.getPacket() + "." + preAnnotation + " " + obj.getName();
//                                nameAcc = param.optional ? (nnn+"==null?0L:"+nnn + ".getHandle()") : (nnn + ".getHandle()");
//                            }
//                            else if (hasLWJGLClass(lwjglp + '.' + type)) {
//                                res = lwjglp + '.' + preAnnotation + " " + type;
//                                nameAcc = "org.lwjgl.system.MemoryUtil."+memAddress+"(" + nnn + ")";
//                            }
//                            else {
//                                res = natParams[i].getType().getSimpleName();
//                                nameAcc = nnn;
//                            }
//                        }
//                        else if (ptrDepth == 1) {
//                            // ===== SINGLE POINTER =====
//                            if (base.equals("char")) {
//                                // char* → String or ByteBuffer
//                                res = preAnnotation + " CharSequence"; // or String
////                                nameAcc = "org.lwjgl.system.MemoryUtil."+memUTF8+"(" + nnn + ")";
//                                nameAcc = nnn+"_";
//                                preCalc.add("stack.nUTF8Safe("+nnn+", true);long "+nnn+"_ = stack.getPointerAddress();");
//                                requireStack = true;
//                            }
//                            else if (base.equals("void")) {
//                                // void* → raw pointer
//                                res = preAnnotation + " long";
//                                nameAcc = nnn;
//                            }
//                            else if (obj != null) {
//                                // VkHandle*
//                                res = "org.lwjgl." + preAnnotation + " PointerBuffer";
//                                nameAcc = "org.lwjgl.system.MemoryUtil."+memAddress+"(" + nnn + ")";
////                                nameAcc = param.optional ? (nnn + " != null ? " + nnn + ".getHandle() : 0L") : (nnn + ".getHandle()");
//                            }
//                            else if (hasLWJGLClass(lwjglp + '.' + base)) {
//                                // struct*
//                                res = lwjglp + '.' + " " + base + '.' + preAnnotation+ " Buffer";
//                                nameAcc = "org.lwjgl.system.MemoryUtil."+memAddress+"(" + nnn + ")";
//                            }
//                            else {
//                                // primitive pointer (e.g. uint32_t*)
//                                res = "java.nio."+preAnnotation+" " + mapPrimitiveBuffer(base);
//                                nameAcc = "org.lwjgl.system.MemoryUtil."+memAddress+"(" + nnn + ")";
//                            }
//                        }
//                        else {
//                            // ===== POINTER TO POINTER (e.g. void**, char**, struct**) =====
//
//                            if (base.equals("char")) {
//                                // char** → PointerBuffer (array of strings)
//                                res = " org.lwjgl."+preAnnotation+" PointerBuffer";
//                                nameAcc = "org.lwjgl.system.MemoryUtil."+memAddress+"(" + nnn + ")";
//                            }
//                            else if (base.equals("void")) {
//                                // void** → PointerBuffer
//                                res = " org.lwjgl."+preAnnotation+" PointerBuffer";
//                                nameAcc = "org.lwjgl.system.MemoryUtil."+memAddress+"(" + nnn + ")";
//                            }
//                            else if (obj != null) {
//                                // VkHandle**
//                                res = " org.lwjgl."+preAnnotation+" PointerBuffer";
//                                nameAcc = "org.lwjgl.system.MemoryUtil."+memAddress+"(" + nnn + ")";
//                            }
//                            else {
//                                // fallback
//                                res = " org.lwjgl."+preAnnotation+" PointerBuffer";
//                                nameAcc = "org.lwjgl.system.MemoryUtil."+memAddress+"(" + nnn + ")";
//                            }
//                        }
//
//                        types.add(res);
//                        names.add(nnn);
//                        namesAccess.add(nameAcc);
//                    }
//                    HashMap<String, Integer> paramsMap = new HashMap<>();
//                    for(int i = 0; i < namesAccess.size(); i++)
//                        paramsMap.put(names.get(i), i);
//                    int arrayCount = 0;
//                    int latestArrayIndex = -1;
//                    int typesI = 0;
//                    for (int i = 0; i < namesAccess.size(); i++) { //Parameter post-processing (may remove parameters)
//                        //Types, names and params are linked, nameAccess should not be resized
//                        final var type = types.get(typesI);
//                        final var nam = names.get(typesI);
//                        final var param = params.get(typesI);
//                        final var nameAcc = namesAccess.get(i);
//                        boolean isCountrParameter = nam.endsWith("Count") && param.ctype.pointerDepth == 0 && param.type.equals("uint32_t");
//                        boolean isBufferParameter = nam.endsWith(" Buffer");
////                        IO.println("BUFFER PARAM " + type + " " + name);
//                        outr:
//                        if(isCountrParameter) {
//                            String arrayName = 'p'+(Character.toUpperCase(nam.charAt(0))+nam.substring(1, nam.length()-5));
//                            Integer v1 = paramsMap.get(arrayName);
//                            Integer v2 = paramsMap.get(arrayName+'s');
//                            if(v1 != null && v2 != null)
//                                throw new IllegalStateException("Found two possible parameter countr reference: " + arrayName + " " + arrayName+'s' + " " + cmd);
//                            String narrayName = null;
//                            if(v1 != null)
//                                narrayName = arrayName;
//                            else if(v2 != null)
//                                narrayName = arrayName+'s';
//                            if(narrayName != null) {
//                                names.remove(typesI);
//                                types.remove(typesI);
//                                params.remove(typesI);
//                                typesI--;
//                                namesAccess.set(i, narrayName + ".remaining()");
//                                arrayCount++;
//                                latestArrayIndex = i;
//                            }
//                        }
//                        typesI++;
//                    }
//                    if(arrayCount == 1) { //Swap array to be last parameter!
//                        int other = params.size()-1;
//                        var a = names.get(latestArrayIndex);
//                        var c = params.get(latestArrayIndex);
//                        var d = types.get(latestArrayIndex);
//                        names.set(latestArrayIndex, names.get(other));
//                        params.set(latestArrayIndex, params.get(other));
//                        types.set(latestArrayIndex, types.get(other));
//                        names.set(other, a);
//                        params.set(other, c);
//                        types.set(other, d);
//                    }
//                    String directReturnType = null;
//                    String returnType = cmd.returnType.equalsIgnoreCase("VkResult") ? (isDirectReturn ? (directReturnType != null) ? directReturnType : "void"  : "int") : ("void");
//                    final boolean hasReturnType = !(cmd.returnType.equalsIgnoreCase("void")||(isDirectReturn&&directReturnType==null));
//                    final boolean checkErrorCodes = cmd.returnType.equalsIgnoreCase("VkResult") && !cmd.errorCodes.isEmpty();
//                    var func = new ClassFile.FUNCTION(name, InterfaceFile.MEMBER.of(returnType), null);
//                    func.getModifiers().add("public");
//                    if(!isDirectReturn) {
//                        func.getAnnotations().put(vkResult, Map.of("types", '{'+cmd.successCodes.stream().map((a)->'"'+a+'"').collect(Collectors.joining(","))+'}'));
//                    }
//                    for(var error : cmd.errorCodes) {
//                        func.getExcepptions().add(error);
//                        if(!featureLatestParents.containsKey(error)) {
//                            var err = new ClassFile(versionPackage, error);
//                            err.setDirectParent(base_error, List.of());
//                            {
//                                var construct = new ClassFile.FUNCTION(err.getName(), null, (wr, _) -> {
//                                    wr.println("super(code);");
//                                });
//                                construct.getMembers().add(InterfaceFile.MEMBER.of("int", "code"));
//                                err.getFunctions().add(construct);
//                            }
//                            files.add(new JavaClass<>(err));
//                            featureLatestParents.put(error, err);
//                        }
//
//                    }
//                    for (int i = 0; i < types.size(); i++) {
//                        var memb = InterfaceFile.MEMBER.of(types.get(i), names.get(i));
//                        func.getMembers().add(memb);
////                        memb.getAnnotations().put(new AnnotationFile(null, "NativeType"), Map.of("value", '"'+params.get(i).textContent()+'"'));
//                        if(params.get(i).ctype.isConst)
//                            memb.setFinal(true);
//                    }
//                    if (!isStatic) {
//                        //Slightly modify the function to adjust it
//                        func.getMembers().removeFirst();
//                        namesAccess.set(0, "this.handle"); //Replace by handle reference
//                    } else {
//                        func.getModifiers().add("static");
//                        //Slightly modify the function to adjust it
//                    }
//                    boolean finalRequireStack = requireStack;
//                    func.setWritable((wr, _) -> {
////                        for(var p : func.getMembers())
////                            if(p.) //TODO null checks
////                            wr.println("java.util.Objects.requireNonNull("+p.getName()+");");
//                        if(finalRequireStack) {
//                            wr.println("var stack = MemoryStack.stackGet(); int stackPointer = stack.getPointer();");
//                            wr.println("try {");
//                            wr.push();
//                        }
//                        for(var d : preCalc)
//                            wr.println(d);
//                        wr.println((hasReturnType?"return ":"")+(checkErrorCodes?VK.getName()+".checkError(":"")+lwjglp + "." + implV + "." + finalLwjglCmd.getName() + "(" + String.join(", ", namesAccess) +(checkErrorCodes?")":"")+ ");");
//                        if(finalRequireStack) {
//                            wr.pop();
//                            wr.println("} finally {stack.setPointer(stackPointer);}");
//                        }
//                    });
////                    IO.println(cmd.returnType);
//                    if(isDeprecated)
//                        func.getAnnotations().put(new AnnotationFile("java.lang", "Deprecated"), Map.of("since", '"'+VK.getName()+'"'));
//                    object.getFunctions().add(func);
//                } else if(featureRequireType == FEATURE_REQUIRE_TYPE.REMOVE) {
//                    //Not yet implemented
//                }
//
//            }, "command");
//
//
//        }
//    }
//
//    private static String mapPrimitiveBuffer(String base) {
//        return switch (base) {
//            case "uint32_t", "int32_t" -> "IntBuffer";
//            case "uint64_t", "int64_t" -> "LongBuffer";
//            case "float" -> "FloatBuffer";
//            case "double" -> "DoubleBuffer";
//            case "char" -> "ByteBuffer";
//            default -> "ByteBuffer"; // safe fallback
//        };
//    }
//
//    public boolean hasLWJGLClass(String name) {
//        try {
//            org.lwjgl.vulkan.VK.class.getClassLoader().loadClass(name);
//            return true;
//        } catch (Exception e) {
//            return false;
//        }
//    }
//
//}
