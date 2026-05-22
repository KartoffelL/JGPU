package io.github.kartoffell.vulkangen;

import io.github.kartoffell.CTypeParser;
import io.github.kartoffell.Main;
import io.github.kartoffell.NameableWritable;
import io.github.kartoffell.objs.*;
import org.lwjgl.vulkan.*;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

import java.lang.annotation.Retention;
import java.lang.reflect.Method;
import java.util.*;
import java.util.function.LongSupplier;
import java.util.function.Supplier;
import java.util.stream.Collectors;

//public class Extractor extends Extractor2 {
//
//
//    public void extract(Document document, List<JavaClass<?>> files) {
//        try {
//            {
//                final var registry = document.getDocumentElement();
//                final String packetBase = Main.sharedPacket + "." + io.github.kartoffell.vulkangen.Main.LIBRARY_NAME;
//
//
////                files.add(new JavaClass<>(new RecordFile(packetBase, "test")));
//
//                final var api_file = new AnnotationFile(packetBase, "api");
//                api_file.getMembers().put(InterfaceFile.MEMBER.of("String", "version"), null);
//                api_file.getMembers().put(InterfaceFile.MEMBER.of("boolean", "internal"), "false");
//                api_file.getAnnotations().put(new AnnotationFile("java.lang.annotation", "Retention"), Map.of("value", "java.lang.annotation.RetentionPolicy.RUNTIME"));
//                api_file.getAnnotations().put(new AnnotationFile("java.lang.annotation", "Target"), Map.of("value", "{java.lang.annotation.ElementType.TYPE}"));
//                files.add(new JavaClass<>(api_file));
//
//                final var base_error = new ClassFile(packetBase, "VulkanError");
//                {
//                    base_error.setDirectParent(new InterfaceFile("java.lang", "Error"), List.of());
//                    var code = ClassFile.FIELD.of("int", "code");
//                    base_error.getFields().add(ClassFile.FIELD.of("int", "code"));
//                    {
//                        var construct = new ClassFile.FUNCTION(base_error.getName(), null, (wr, _) -> {
//                            wr.println("this.code = code;");
//                        });
//                        construct.getMembers().add(code);
//                        construct.getModifiers().add("public");
//                        base_error.getFunctions().add(construct);
//                    }
//                }
//                files.add(new JavaClass<>(base_error));
//
//                final var vkResult = new AnnotationFile(packetBase, "VkResult");
//                vkResult.getMembers().put(InterfaceFile.MEMBER.of("String[]", "types"), null);
//                vkResult.getAnnotations().put(new AnnotationFile("java.lang.annotation", "Retention"), Map.of("value", "java.lang.annotation.RetentionPolicy.RUNTIME"));
//                vkResult.getAnnotations().put(new AnnotationFile("java.lang.annotation", "Target"), Map.of("value", "{java.lang.annotation.ElementType.METHOD}"));
//                files.add(new JavaClass<>(vkResult));
//
////        final var api_require = new AnnotationFile(packetBase, "apiRequire");
////        api_require.getMembers().put(InterfaceFile.MEMBER.of("String", "name"), null);
////        api_require.getMembers().put(InterfaceFile.MEMBER.of("boolean", "internal"), "false");
////        files.add(new JavaClass<>(api_file));
//
//                final Map<String, InterfaceFile> versions = new HashMap<>();
//                final Map<String, Element> versionsF = new HashMap<>();
//                final Set<String> dispatchableTypes = new HashSet<>();
//                final var objects = new HashMap<String, InterfaceFile>();
//                final var objectParents = new HashMap<String, String>();
//                final var handleTypes = new HashMap<String, InterfaceFile>();
//
////                final Map<String, Integer> errorCodes = new HashMap<>();
//
////                forEveryChildElement(registry, (enu)->{
////                    final var name = requireAttr(enu, "name");
////                    if(name.equals("VkResult")) {
////                        forEveryChildElement(enu, (val)->{
////                            var value = Integer.parseInt(requireAttr(val, "value"));
////                            var nam = requireAttr(val, "name");
////                            var description = val.getAttribute("comment");
////                        }, "enum");
////                    }
////                }, "enums");
//
//                final List<Element> types_sorted = new ArrayList<>();
//
//                { //Gets all Handles (dispatchable and non-dispatchable)
//                    forEveryChildElement(traverse(registry, "types"), (type) -> {
//                        if (type.getAttribute("category").equalsIgnoreCase("Handle")) {
//                            final String parent, name;
//                            if (type.hasAttribute("alias")) {
//                                parent = requireAttr(type, "alias"); //For sorting, set parent as alias destination
//                                name = requireAttr(type, "name");
//                            } else {
//                                parent = type.getAttribute("parent");
//                                name = traverse(type, "name").getTextContent(); //Name of the type
//                            }
//                            int indx = 0;
//                            for (var d : types_sorted) {
//                                final String name2, parent2;
//                                if (d.hasAttribute("alias")) {
//                                    parent2 = requireAttr(d, "alias"); //For sorting, set parent as alias destination
//                                    name2 = requireAttr(d, "name");
//                                } else {
//                                    parent2 = d.getAttribute("parent");
//                                    name2 = traverse(d, "name").getTextContent(); //Name of the type
//                                }
//                                if (parent2.equals(name)) { //Parent is already
//                                    break;
//                                }
//                                indx++;
//                            }
//                            types_sorted.add(indx, type);
////                        IO.println("added " + name + "("+parent+") " + indx);
//                        }
//                    }, "type");
//
//
//                    for (var type : types_sorted) {
//                        if (type.hasAttribute("alias")) {
//                            final var name = requireAttr(type, "name");
//                            final var alias = requireAttr(type, "alias");
//                            objectParents.put(name, objectParents.get(alias));
//                            final var parentPath = resolveParents(objectParents, name).toLowerCase();
//                            final var rootParent = objects.get(resolveParentsL(objectParents, name).getFirst());
////                            final boolean dispatchable = rootParent.getDirectParent().getName().equalsIgnoreCase("VK_DEFINE_HANDLE");
//                            var inf = new InterfaceFile(packetBase + (parentPath.isEmpty() ? "" : ("." + parentPath)), name);
//                            inf.setDirectParent(objects.get(alias), List.of());
//                            objects.put(name, inf);
////                            if(dispatchable)
//                            files.add(new JavaClass<>(inf));
//                        } else {
//                            final var name = traverse(type, "name").getTextContent(); //Name of the type
//                            final var ttype = traverse(type, "type").getTextContent(); //Handle type of the type
//                            final boolean dispatchable = ttype.equalsIgnoreCase("VK_DEFINE_HANDLE");
//                            final var parent = type.getAttribute("parent");
//                            objectParents.put(name, parent);
//                            final var parentPath = resolveParents(objectParents, name).toLowerCase();
//                            var inf = new InterfaceFile(packetBase + (parentPath.isEmpty() ? "" : ("." + parentPath)), name);
//                            objects.put(name, inf);
////                            if(dispatchable)
//                            files.add(new JavaClass<>(inf));
//                            if (!handleTypes.containsKey(ttype)) {
//                                var hand = new InterfaceFile(packetBase, ttype);
//                                handleTypes.put(ttype, hand);
//                                files.add(new JavaClass<>(hand));
//                                if (dispatchable) {
//                                    hand.getTypeParameters().add("T");
//                                    hand.getFunctionDeclarations().add(new InterfaceFile.FUNCTION_DECL("getHandle", InterfaceFile.MEMBER.of("T")));
//                                } else {
//                                    hand.getFunctionDeclarations().add(new InterfaceFile.FUNCTION_DECL("getHandle", InterfaceFile.MEMBER.of("long")));
//                                }
//                            }
//                            inf.setDirectParent(handleTypes.get(ttype), dispatchable ? List.of("org.lwjgl.vulkan." + name) : List.of());
////                            if(dispatchable)
//                            dispatchableTypes.add(name);
//                        }
//                    }
//                }
//
//                final Map<String, cmd> commands = new HashMap<>();
//
//                forEveryChildElement(traverse(registry, "commands"), (command) -> { //Contains ALL commands
//                    if(command.hasAttribute("alias")) {
//                        final String name = requireAttr(command, "name");
//                        final String alias = requireAttr(command, "alias");
//                        commands.put(name, commands.get(alias));
//                    } else {
//                        final String name = traverse(command, "proto/name").getTextContent();
//                        final String type = traverse(command, "proto/type").getTextContent();
//                        final List<String> succC = new ArrayList<>(List.of(command.getAttribute("successcodes").split(",")));
//                        final List<String> errC = new ArrayList<>(List.of(command.getAttribute("errorcodes").split(",")));
//                        succC.removeIf(String::isBlank);
//                        errC.removeIf(String::isBlank);
//                        final List<parameter> params = new ArrayList<>();
//                        forEveryChildElement(command, (param) -> {
//                            final String pname = traverse(param, "name").getTextContent();
//                            final String ptype = traverse(param, "type").getTextContent();
//                            final boolean optional = param.getAttribute("optional").equalsIgnoreCase("true");
//                            final String text = param.getTextContent();
//                            params.add(new parameter(ptype, pname, optional, text, CTypeParser.parse(text)));
//                        }, "param");
//
//                        final var c = new cmd(name, type, params, succC, errC);
//                        commands.put(name, c);
//                    }
//                }, "command");
//
//                final HashMap<String, Map<String, Method>> LWJGL_METHOD_CACHE = new HashMap<>();
//                final Map<InterfaceFile, ClassFile> imp = new HashMap<>();
//
//                final Map<InterfaceFile, InterfaceFile> featureDirectParents = new HashMap<>();
//                final Map<InterfaceFile, HashMap<InterfaceFile, ClassFile>> featureBatched = new HashMap<>();
//                final HashMap<Object, ClassFile> featureLatestParents = new HashMap<>();
//
//
//                forEveryChildElement(registry, (feature) -> { //For every Feature
//                    var interf = new InterfaceFile(packetBase, requireAttr(feature, "name"));
//                    if (feature.hasAttribute("comment"))
//                        interf.setDocumentation(feature.getAttribute("comment"));
//                    if (feature.hasAttribute("depends")) {
//                        var f = Arrays.stream(feature.getAttribute("depends").split(",")).map(String::trim);
//                        f.forEach((a) -> {
//                            interf.getInterfaces().put(versions.get(a), List.of());
//                        });
//                    }
//                    var internal = feature.getAttribute("apitype").equalsIgnoreCase("internal");
//                    interf.getAnnotations().put(api_file, Map.of("version", '"' + requireAttr(feature, "number") + '"', "internal", "" + internal));
//                    interf.setPublicAPI(!internal);
//                    files.add(new JavaClass<>(interf));
//                    versions.put(interf.getName(), interf);
//                    versionsF.put(interf.getName(), feature);
//
//
//                    if (interf.isPublicAPI()) { //For every VERSION
//                        IO.println("#######################PUBLIC API FEATURE: " + interf.getName());
//                        final String versionPackage = packetBase + "." + interf.getName().toLowerCase();
//                        final String number = requireAttr(feature, "number");
//                        var d = deduce(interf.getInterfaces().keySet());
//                        IO.println("Implementing features: " + new HashSet<>(d));
//                        final String fnumber = number.replace(".", "");
//                        final String lwjglp = "org.lwjgl.vulkan";
//                        final var vobjects = new HashMap<String, InterfaceFile>();
//                        final var VK = new ClassFile(versionPackage, "VK" + fnumber);
//                        VK.getInterfaces().putAll(interf.getInterfaces());
//                        VK.getInterfaces().entrySet().removeIf((a)->!a.getKey().isPublicAPI());
//                        final var directParents = interf.getInterfaces().keySet().stream().filter(InterfaceFile::isPublicAPI).toArray(InterfaceFile[]::new);
//                        if(directParents.length > 1)
//                            throw new IllegalStateException("Feature has multiple direct public dependencies! " + Arrays.toString(directParents));
//                        if(directParents.length > 0)
//                            VK.setDirectParent(imp.get(directParents[0]), List.of());
//
//                        imp.put(interf, VK);
//                        if(directParents.length == 1)
//                            featureDirectParents.put(interf, directParents[0]);
//                        files.add(new JavaClass<>(VK));
//
//                        HashMap<InterfaceFile, ClassFile> batched_objects = new HashMap<>();
//                        featureBatched.put(interf, batched_objects);
//
//
//                        for (var a : d) {
//                            IO.println("Implementing..." + a.getName());
//                            final String implV = "VK"+requireAttr(versionsF.get(a.getName()), "number").replaceAll("\\.", "");
//                            Class<?> cl = null;
//                            try {
//                                cl = VK10.class.getClassLoader().loadClass(lwjglp+'.'+implV);
//                            } catch (ClassNotFoundException e) {
//                                throw new RuntimeException(e);
//                            }
//                            if(!LWJGL_METHOD_CACHE.containsKey(implV)) {
//                                final Method[] methods = cl.getMethods();
//                                final Map<String, Method> table = new HashMap<>();
//                                for(var mm : methods) {
//                                    table.put(mm.getName(), mm);
//                                }
//                                LWJGL_METHOD_CACHE.put(implV, table);
//
//                            }
//                            final Map<String, Method> table = LWJGL_METHOD_CACHE.get(implV);
//                            if(table == null)
//                                throw new IllegalStateException("ImplV '" + implV + "' of "+a.getName()+" not found! ("+implV+") Available: " + LWJGL_METHOD_CACHE.keySet());
//                            var v = versionsF.get(a.getName());
//                            Class<?> finalCl = cl;
//                            forEveryChildElement(v, (require) -> { //Deprecate should run before to properly override functions
//                                functions(FEATURE_REQUIRE_TYPE.DEPRECATE, require, table, commands,
//                                        finalCl, dispatchableTypes, objects, batched_objects, versionPackage,
//                                        featureLatestParents, objectParents, fnumber, lwjglp, implV, VK, base_error,
//                                        files, vkResult);
//                            }, "deprecate");
//                            forEveryChildElement(v, (require) -> {
//                                functions(FEATURE_REQUIRE_TYPE.ADD, require, table, commands,
//                                        finalCl, dispatchableTypes, objects, batched_objects, versionPackage,
//                                        featureLatestParents, objectParents, fnumber, lwjglp, implV, VK, base_error,
//                                        files, vkResult);
//                            }, "require");
//                            forEveryChildElement(v, (require) -> {
//                                functions(FEATURE_REQUIRE_TYPE.REMOVE, require, table, commands,
//                                        finalCl, dispatchableTypes, objects, batched_objects, versionPackage,
//                                        featureLatestParents, objectParents, fnumber, lwjglp, implV, VK, base_error,
//                                        files, vkResult);
//                            }, "remove");
//                        }
//
//                        batched_objects.forEach((a, b)->{
//                            files.add(new JavaClass<>(b));
//                        });
//
//                        featureLatestParents.putAll(batched_objects);
//
//                    }
//
//                }, "feature");
//
//                objects.forEach((_, a) -> {
//                    files.add(new JavaClass<>(a));
//                });
//            }
//
//
//
//
//
//        } catch (RuntimeException e) {
//            throw e;
//        } catch (Exception e) {
//            throw new IllegalStateException(e);
//        }
//    }
//
//    private static List<String> resolveParentsL(Map<String, String> m, String start) {
//        List<String> l = new ArrayList<>();
//        while(m.containsKey(start)) {
//            if(m.get(start) == null)
//                throw new IllegalStateException("Element " + start + " not found!");
//            l.add(start = m.get(start));
//        }
//        l.removeIf(String::isBlank);
//        l = l.reversed();
//        return l;
//    }
//
//    private static String resolveParents(Map<String, String> m, String start) {
//        return String.join(".", resolveParentsL(m, start));
//    }
//
//    private static List<String> splitWords(String word) {
//        StringBuilder sb = new StringBuilder();
//        var res = new ArrayList<String>();
//        for (var c : word.chars().toArray()) {
//            if (Character.isUpperCase(c)) {
//                if (!sb.isEmpty())
//                    res.add(sb.toString());
//                sb.setLength(0);
//            }
//            sb.appendCodePoint(c);
//        }
//        if (!sb.isEmpty())
//            res.add(sb.toString());
//        return res;
//    }
//
//    private static Collection<InterfaceFile> deduce(Collection<InterfaceFile> direct) {
//        var global = new ArrayList<InterfaceFile>();
//        var publicAncestors = new ArrayList<InterfaceFile>();
//        for (var b : direct) {
//            collectRec(b, global);
//            if (!b.isPublicAPI())
//                continue;
//            collectRec(b, publicAncestors);
//        }
//        var p = new HashSet<>(publicAncestors);
//        var res = new ArrayList<InterfaceFile>(global.size() - p.size());
//        for (var g : global)
//            if (!p.contains(g))
//                res.add(g);
//        return res;
//    }
//
//    private static void collectRec(InterfaceFile start, Collection<InterfaceFile> res) {
//        res.add(start);
//        for (var v : start.getInterfaces().keySet())
//            collectRec(v, res);
//    }
//
//
//    static String formatErrorName(String nam) {
//        nam = nam.substring(9);
//        StringBuilder sb = new StringBuilder();
//        boolean wrd = true;
//        for (int i = 0; i < nam.length(); i++) {
//            var c = nam.charAt(i);
//            if (c == '_') {
//                wrd = true;
//                continue;
//            }
//            if (wrd) {
//                sb.append(Character.toUpperCase(c));
//                wrd = false;
//            } else sb.append(Character.toLowerCase(c));
//        }
//        sb.append("Exception");
//        return sb.toString();
//    }
//
//
//}
