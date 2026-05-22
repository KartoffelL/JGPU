package io.github.kartoffell.vulkangen;

import io.github.kartoffell.*;
import io.github.kartoffell.objs.*;

import java.util.*;
import java.util.stream.Collectors;

//Idea: java bindings for core-vulkan (no video, no extensions) for graphics and compute -> modern GPU capabilities for java.


//FINISHEDTODO add string (getter) support
//FINISHEDTODO make api output more robust
//TODO fix excessive checks (eg. non-null values)
//FINISHEDTODO fix simple struct returns being downgraded to Element<> when not necessary
//FINISHEDTODO -> easier way of generating PointerBuffers and ElementBuffers?
//FINISHEDTODO -> easier way of handling different versions? VK11, VK12, ... ?
//FINISHEDTODO ------> dispatchable vulkan handles are the only instantiated objects affected by changing versions, but still not a problem, since no API is generated to instantiate them...?
//FINISHEDTODO more documentation generation
//DISCARDEDTODO add advanced command processing
//DISCARDEDTODO -> cacheing for enumerations, etc...
//DISCARDEDTODO -> automatic stack
//DISCARDEDTODO -> make eg. createDevice return the device instead of taking a pointer where the result should be stored
//DISCARDEDTODO -> make eg. various enumerations etc... return a set view instead of taking in a pointerBuffer and having to be called two times....
//FINISHEDTODO add formats api

//Then, api is finished:

//TODO publish to github with build script

public class Extractor3 {

    private static class featureImpl {
        VkXML.Feature feature;
        HashMap<String, InterfaceFile> generatedTypes = new HashMap<>();
        List<featureImpl> parents = new ArrayList<>();
//        List<String> imports = new ArrayList<>();
    }

    //Global State
    private static String packetBase;
    private static AnnotationFile annotation_removed, annotation_deprecated, annotation_nullable;
    private static final HashMap<VkXML.API, AnnotationFile> annotations_api = new HashMap<>();
    private static InterfaceFile interface_addressable;
    private static ClassFile capabilities_global;
    private static ClassFile capabilities_instance;
    private static ClassFile capabilities_device;
    private static String latest_feature_name;
    private static String latest_feature_class_name;
    private static HashMap<String, featureImpl> featureImpls = new HashMap<>();
    private static List<JavaClass<?>> files;
    public synchronized static void extract(final VkXML.Registry registry, final List<JavaClass<?>> files) {

        final var selAPI = VkXML.API.VULKAN; //Hardcoded api variant set to standard vulkan
        final var maxAPI = 14;
        latest_feature_name = String.format("VK_VERSION_%s_%s", maxAPI/10, maxAPI%10);
        latest_feature_class_name = "VK"+maxAPI;

        packetBase = io.github.kartoffell.Main.sharedPacket + "." + Main.LIBRARY_NAME;
        IO.println("Extracting vulkan files into library... ("+packetBase+")");

        {
            annotation_removed = new AnnotationFile(packetBase, "Removed");
            files.add(new JavaClass<>(annotation_removed));

            annotation_deprecated = new AnnotationFile("java.lang", "Deprecated");
            annotation_nullable = new AnnotationFile("org.jspecify.annotations", "Nullable");

            interface_addressable = new InterfaceFile(packetBase, "Element");
//            class_NativeBuffer = new ClassFile(packetBase, CJavaType.);

            capabilities_instance = new ClassFile(packetBase, "VkCapabilitiesInstance");
            {
                capabilities_instance.addRecordField("MemorySegment", "address", true);
                capabilities_instance.addConstructor((wr, _)->{
                    wr.println("this.vkGetInstanceProcAddr_ = vkGetInstanceProcAddr;");
                    wr.println("this.address = address;");
                }, InterfaceFile.MEMBER.of("MethodHandle", "vkGetInstanceProcAddr"), InterfaceFile.MEMBER.of("MemorySegment", "address"));
                capabilities_instance.addPublicStaticField("Linker", "linker", false).setExpression((wr, _)->{
                    wr.write("Linker.nativeLinker()");
                });
                capabilities_instance.addPublicStaticField("SymbolLookup", "lookup", false).setExpression((wr, _)->{
                    wr.write("linker.defaultLookup()");
                });
                final var lookup = new ClassFile.FUNCTION("lookup", InterfaceFile.MEMBER.of("MethodHandle"), (wr, _)-> {
                    wr.println("try(var arena = Arena.ofConfined()) {");
                    wr.push();
                    wr.println("final var segment = (MemorySegment) vkGetInstanceProcAddr_.invokeExact(address, arena.allocateFrom(name));");
                    wr.println("if(segment.address()==0) throw new IllegalStateException(String.format(\"Method %s not found! %s\", name, descriptor));");
                    wr.println("return linker.downcallHandle(segment, descriptor);");
                    wr.pop();
                    wr.println("} catch (Throwable e) {");
                    wr.push();
                    wr.println("throw new RuntimeException(e);");
                    wr.pop();
                    wr.println("}");
                });
                lookup.getModifiers().add("public");
                lookup.getMembers().add(InterfaceFile.MEMBER.of("String", "name"));
                lookup.getMembers().add(InterfaceFile.MEMBER.of("FunctionDescriptor", "descriptor"));
                capabilities_instance.getFunctions().add(lookup);
            }
            capabilities_device = new ClassFile(packetBase, "VkCapabilitiesDevice");
            {
                capabilities_device.addRecordField("MemorySegment", "address", true);
                capabilities_device.addConstructor((wr, _) -> {
                    wr.println("this.vkGetDeviceProcAddr_ = vkGetDeviceProcAddr;");
                    wr.println("this.address = address;");
                }, InterfaceFile.MEMBER.of("MethodHandle", "vkGetDeviceProcAddr"), InterfaceFile.MEMBER.of("MemorySegment", "address"));
                capabilities_device.addPublicStaticField("Linker", "linker", false).setExpression((wr, _)->{
                    wr.write("Linker.nativeLinker()");
                });
                capabilities_device.addPublicStaticField("SymbolLookup", "lookup", false).setExpression((wr, _)->{
                    wr.write("linker.defaultLookup()");
                });
                final var lookup = new ClassFile.FUNCTION("lookup", InterfaceFile.MEMBER.of("MethodHandle"), (wr, _)-> {
                    wr.println("try(var arena = Arena.ofConfined()) {");
                    wr.push();
                    wr.println("final var segment = (MemorySegment) vkGetDeviceProcAddr_.invokeExact(address, arena.allocateFrom(name));");
                    wr.println("if(segment.address()==0) throw new IllegalStateException(String.format(\"Method %s not found! %s\", name, descriptor));");
                    wr.println("return linker.downcallHandle(segment, descriptor);");
                    wr.pop();
                    wr.println("} catch (Throwable e) {");
                    wr.push();
                    wr.println("throw new RuntimeException(e);");
                    wr.pop();
                    wr.println("}");
                });
                lookup.getModifiers().add("public");
                lookup.getMembers().add(InterfaceFile.MEMBER.of("String", "name"));
                lookup.getMembers().add(InterfaceFile.MEMBER.of("FunctionDescriptor", "descriptor"));
                capabilities_device.getFunctions().add(lookup);
            }
            capabilities_global = new ClassFile(packetBase, "VkCapabilitiesGlobal");
            {
                final var f = new ClassFile.FIELD("MethodHandle", "vkGetInstanceProcAddr_");
                f.setFinal(true);
                capabilities_global.addConstructor((wr, _) -> {
                    wr.println("this.vkGetInstanceProcAddr_ = linker.downcallHandle(lookup.findOrThrow(\"vkGetInstanceProcAddr\"), FunctionDescriptor.of(ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS));");
                });
                capabilities_global.getFields().add(f);
                capabilities_global.addPublicStaticField("Linker", "linker", false).setExpression((wr, _)->{
                    wr.write("Linker.nativeLinker()");
                });
                capabilities_global.addPublicStaticField("SymbolLookup", "lookup", false).setExpression((wr, _)->{
                    wr.write("linker.defaultLookup()");
                });
                final var lookup = new ClassFile.FUNCTION("lookup", InterfaceFile.MEMBER.of("MethodHandle"), (wr, _)-> {
                    wr.println("try(var arena = Arena.ofConfined()) {");
                    wr.push();
                    wr.println("final var segment = (MemorySegment) vkGetInstanceProcAddr_.invokeExact(MemorySegment.NULL, arena.allocateFrom(name));");
                    wr.println("if(segment.address()==0) throw new IllegalStateException(String.format(\"Method %s not found! %s\", name, descriptor));");
                    wr.println("return linker.downcallHandle(segment, descriptor);");
                    wr.pop();
                    wr.println("} catch (Throwable e) {");
                    wr.push();
                    wr.println("throw new RuntimeException(e);");
                    wr.pop();
                    wr.println("}");
                });
                lookup.getModifiers().add("public");
                lookup.getMembers().add(InterfaceFile.MEMBER.of("String", "name"));
                lookup.getMembers().add(InterfaceFile.MEMBER.of("FunctionDescriptor", "descriptor"));
                capabilities_global.getFunctions().add(lookup);
            }
            files.add(new JavaClass<>(capabilities_instance));
            files.add(new JavaClass<>(capabilities_device));
            files.add(new JavaClass<>(capabilities_global));
        }
        {
            for(var d : VkXML.API.values()) {
                if(d != selAPI)
                    continue;
                var af = new AnnotationFile(packetBase, d.name().toLowerCase());
                annotations_api.put(d, af);
                files.add(new JavaClass<>(af));
            }
        }



//        for(var extension : registry.extensions.values()) {
//            if(!extension.hasSimpleDependencies(registry)) {
//                IO.println("Skipping extension " + extension.name);
//                continue;
//            }
//            final var featureSet = extension.generate(registry, null);
//            IO.println(featureSet);
//        }
//        var sortedFeatures = registry.getFeaturesSorted().toList();
//        for (VkXML.Feature sortedFeature : sortedFeatures) {
//            IO.println(sortedFeature.name);
//        }
        Extractor3.files = files;
        HashMap<VkXML.Feature, VkXML.Feature> mergedSets = new HashMap<>();
        for(var feature : registry.features.values()) {
//            if(feature.internal)
//                continue;
            if(!feature.api.contains(selAPI))
                continue;
            var head = registry.getHeadFeature(selAPI, VkXML.parseFeatureNumber(feature.number));
            if(!mergedSets.containsKey(head)) {
                final var f = new VkXML.Feature();
                f.number = head.number;
                f.comment = head.comment+" (merged)";
                f.internal = false;
                f.depends = List.of();
                f.api = EnumSet.of(selAPI);
                f.name = head.name;
                f.modifications = new ArrayList<>();
                mergedSets.put(head, f);
            }
//            IO.println("f " + feature + " h " + head);
            mergedSets.get(head).add(feature);
        }
        registry.features.clear();
        mergedSets.forEach((_, b)->{
            mergedSets.forEach((_, c)->{
                b.trySubstituteDependencies(c);
            });
            registry.features.put(b.name, b);
        });
        mergedSets.forEach((_, b)->{
            extractFeature(b, registry, selAPI, maxAPI, b);
        });

        files.add(new JavaClass<>(extractFormats(registry, getLatestImplementation(featureImpls.get(latest_feature_name), "VkFormat"))));

    }



    record State(Set<Runnable> postExtraction, VkXML.FeatureSet featureSet, List<JavaClass<?>> files, ClassFile featureFile, featureImpl featureImpl, String featureName, String featurePacket, JavaTypeGenerator.ContextInfoProvider contextInfoProvider) {}

//    private static Set<Runnable> postExtraction;
//    private static VkXML.FeatureSet featureSet;
//    private static List<JavaClass<?>> files;
//    private static ClassFile featureFile;
//    private static featureImpl featureImpl;
//    private static String featureName, featurePacket;

//    private static VkXML.API api;

    static InterfaceFile getLatestImplementation(featureImpl impl, String element) {
        var d = getLatestImplementation_(impl, element, 0);
        if( d == null)
            return null;
        return d.getValue();
    }

    static Map.Entry<Integer, InterfaceFile> getLatestImplementation_(featureImpl impl, String element, int c) {
        if(impl.generatedTypes.containsKey(element))
            return Map.entry(c, impl.generatedTypes.get(element));
        int nw = Integer.MAX_VALUE;
        InterfaceFile nwd = null;
        for(var d : impl.parents) {
            var r = getLatestImplementation_(d, element, c+1);
            if(r == null)
                continue;
            if(r.getKey() <= nw) {
                nw = r.getKey();
                nwd = r.getValue();
            }
        }
        if(nwd == null)
            return null;
        return Map.entry(nw+c, nwd);
    }

    static void extractFeature(VkXML.Feature feature, VkXML.Registry registry, VkXML.API api, int maxAPI, VkXML.Feature head) {
        if(!feature.api.contains(api))
            return;
        if(Integer.parseInt(feature.number.replaceAll("\\.", "")) > maxAPI)
            return;
        final var featureSet = feature.generate(registry, null, api);
        featureSet.head = head;
        try {
            extractVersion(featureSet, api, maxAPI);
        } catch (RuntimeException e) {
            throw new RuntimeException("Failed to extract " + feature + " ! ", e);
        }
    }
    static void extractFeature(String feature, VkXML.Registry registry, VkXML.API api, int maxAPI, VkXML.Feature head) {
        if(!registry.features.containsKey(feature))
            throw new IllegalStateException("Feature " + feature + " not found!");
        final var f = registry.features.get(feature);
        if(!f.api.contains(api))
            return;
        if(Integer.parseInt(f.number.replaceAll("\\.", "")) > maxAPI)
            return;
        final var featureSet = f.generate(registry, null, api);
        featureSet.head = head;
        try {
            extractVersion(featureSet, api, maxAPI);
        } catch (RuntimeException e) {
            throw new RuntimeException("Failed to extract " + feature + " ! ", e);
        }
    }

    //Should be called in order
    static void extractVersion(VkXML.FeatureSet featureSet, VkXML.API api, int maxAPI) {
        final var feature = (VkXML.Feature) featureSet.feature;
        final var registry = featureSet.registry;
        if(featureImpls.containsKey(feature.name))
            return; //Already extracted
        for(var d : feature.depends) {
            if(!featureImpls.containsKey(d))
                extractFeature(d, registry, api, maxAPI, featureSet.head);
        }
//        Extractor3.api = api;
        var featureImpl = new featureImpl();
        featureImpl.feature = feature;
        IO.println("Generating FEATURE " + feature.name + " " + feature.depends + " , Head " + featureSet.head);
        featureImpls.put(feature.name, featureImpl);
        final var featureName = getFeatureName(feature);
        final var featurePacket = packetBase+".P"+featureName;
        final var featureFile = new ClassFile(packetBase, featureName);
        featureFile.setPublicAPI(!feature.internal);
        featureFile.setDocumentation(feature.comment);
        final var postExtraction = new HashSet<Runnable>();
        final var featureCFile = new JavaClass<>(featureFile);
        files.add(featureCFile);

        for(var d : feature.depends) {
            featureFile.setDirectParent(new InterfaceFile(packetBase, getFeatureName(featureSet.registry.features.get(d))), List.of());
            if(!featureImpls.containsKey(d))
                throw new IllegalStateException("No feature implementation "  + d);
            featureImpl.parents.add(featureImpls.get(d));
//            featureImpl.imports.add(i);
            featureCFile.getImports().add(packetBase+".*");
//            featureImpl.imports.addAll(f.imports);
        }
        featureFile.addRecordField("VkCapabilitiesGlobal", "capabilities", true).setExpression((wr, _)-> {
            wr.write("new VkCapabilitiesGlobal()");
        });

//        for(var d : brothers) {
//            featureCFile.getImports().add("static "+packetBase+"."+getFeatureName(d)+".*");
//        }
        //Features (Extensions and Versions) contain commands and types (including enums!), types cannot be removed!

        //Static context provider
        final var provider = new JavaTypeGenerator.ContextInfoProvider() {
            @Override
            public String getSize(String name) {
                var e = featureSet.get(name);
                if(e == null)
                    return null;
                //                throw new IllegalStateException("Object not found: " + a);
                if(e instanceof VkXML.Type t) {
                    if(t instanceof VkXML.TypeHandle || t instanceof VkXML.TypeFuncPointer)
                        return "";
                    return "org.lwjgl.vulkan."+name+".SIZEOF";
                }
                throw new IllegalStateException("Not expected: " + name);
            }
            @Override
            public String getMemberOffset(String struct, String offset) {
                return "org.lwjgl.vulkan."+struct+"."+offset.toUpperCase();
            }

            @Override
            public String resolveName(String a) {
                var e = featureSet.get(a);
                if(e == null)
                    return a;
                if(e instanceof VkXML.Type t) {
                    var ad = t.resolveType(featureSet);
                    var s = featureSet.registry.types.get(ad);
                    if (s == null)
                        throw new IllegalStateException("Unknown type " + ad);
                    return ad;
                }
                return null;
            }

            @Override
            public String resolveConstant(String a) {
                if(VkXML.isInt(a))
                    return a;
                return "API_Constants."+a;
            }

            @Override
            public JavaTypeGenerator.JavaType proxyTypePLeaf(JavaTypeGenerator.JavaType type, CTypeParser.CTypeNode ctype) {
                final var tt = ((CTypeParser.Base)ctype);
                final var nam = tt.name;
                if(nam.equals("VkBool32")) {
                    return new JavaTypeGenerator.PrimitiveLeafType("int") {
                        @Override
                        public String getJavaType() {
                            return "boolean";
                        }

                        @Override
                        public String fromJava(String java) {
                            return super.fromJava(java)+"?1:0";
                        }

                        @Override
                        public String toJava(String raw) {
                            return super.toJava(raw+"!=0");
                        }
                    };
                }
                return JavaTypeGenerator.ContextInfoProvider.super.proxyTypePLeaf(type, ctype);
            }

            @Override
            public boolean isSimpleStruct(String type) {
                final var d = registry.types.get(type);
                if(d instanceof VkXML.TypeStruct || d instanceof VkXML.TypeUnion)
                    return true;
                return JavaTypeGenerator.ContextInfoProvider.super.isSimpleStruct(type);
            }
        };

        final var featureState = new State(postExtraction, featureSet, files, featureFile, featureImpl, featureName, featurePacket, provider);
        //##########################################################################################################################################
        //Here begins the actual library parsing part

        //Auto generated things
        if(!featureImpl.feature.number.equals("1.0")) { //Not when it is not first version
            generateNewDispatchableHandleVersion(featureState, (VkXML.TypeHandle) registry.types.get("VkInstance"), "VkInstance");
            generateNewDispatchableHandleVersion(featureState, (VkXML.TypeHandle) registry.types.get("VkDevice"), "VkDevice");
        }

        featureSet.resolvedElements.entrySet()
                .stream().sorted((a, b)->{
                    int aa = a.getValue() instanceof VkXML.Enum ? 1 : 0;
                    int bb = b.getValue() instanceof VkXML.Enum ? 1 : 0;
                    int aa2 = a.getValue() instanceof VkXML.Command ? 1 : 0;
                    int bb2 = b.getValue() instanceof VkXML.Command ? 1 : 0;
                    return aa-bb+aa2-bb2;
                })
                .forEachOrdered((entry)->{
                    final var name = entry.getKey();
                    final var formatted_name = formatTypeName(name);
                    final var element = entry.getValue();
                    final var deprecation = featureSet.getDeprecation(name);
                    final var previous = featureSet.getPrevious(name);
                    final var origin = featureSet.getOrigin(name);
                    final boolean isDeprecated = deprecation != null;
                    final boolean isRemoved = element == null;
                    //'element' may be a commandImpl, any Type or any enum
//                    IO.println(element);
                    if(!isRemoved) {
                        final var parnt = featureImpl.parents.stream().map((a)->getLatestImplementation(a, formatted_name)).toList();
                        switch (element) {
                            case VkXML.CommandImpl cmd -> { //Commands
                                boolean isStatic = true;
                                InterfaceFile destination = featureFile;
                                ClassFile capabilities = capabilities_global;
                                if(!cmd.params.isEmpty()) {
                                    final var first = cmd.params.getFirst();
                                    if(featureSet.get(first.type) instanceof VkXML.TypeHandle handle) {
                                        final var formatted_handle_name = formatTypeName(handle.name());
                                        if(!featureImpl.generatedTypes.containsKey(formatted_handle_name)) { //Assuming there are additional commands of a newer version
                                            generateNewDispatchableHandleVersion(featureState, handle, formatted_handle_name);
                                        }
                                        destination = featureImpl.generatedTypes.get(formatted_handle_name);
                                        isStatic = false;
                                        final var cap = traceLatestSignificantParent(handle.name(), registry, false).parent;
//                                        IO.println(cap);
                                        if(cap.equals("Device"))
                                            capabilities = capabilities_device;
                                        else if(cap.equals("Instance"))
                                            capabilities = capabilities_instance;
                                    }
                                }
                                var f = extractCommand(featureState, cmd, deprecation, false, isStatic, capabilities);
                                if(f == null)
                                    break;
                                destination.getFunctionDeclarations().add(f);
                            }
                            case VkXML.Type en -> { //Any type
                                if(name.equals(en.name())) { //Original type
                                    var d = extractType(featureState, en, deprecation, false);
                                    if (d == null)
                                        break;
                                    for (var prnt : parnt)
                                        if (prnt != null)
                                            d.getInterfaces().put(prnt, List.of());
                                    d.setPacket(featureFile.getAbsoluteName());
                                    d.setName(formatted_name);
                                    if (featureImpl.generatedTypes.containsKey(formatted_name))
                                        throw new IllegalStateException("Element " + en.name() + " (Type) is already contained in this feature? " + featureFile.getName());
                                    featureImpl.generatedTypes.put(formatted_name, d);
                                } else { //Some kind of alias
                                    final var d = new InterfaceFile("", "");
                                    d.setPacket(featureFile.getAbsoluteName());
                                    d.setName(formatted_name);
                                    d.setDirectParent(new InterfaceFile(featureFile.getAbsoluteName(), formatTypeName(en.name())), List.of());
                                    featureImpl.generatedTypes.put(formatted_name, d);
                                }
                            }
                            case VkXML.Enum<?> en -> { //Lone added enum value
                                final var formatted_parent_name = formatTypeName(en.parent().name);
                                final var parent_parnt = featureImpl.parents.stream().map((a)->getLatestImplementation(a, formatted_parent_name)).toList();
                                var fld = extractEnumField(featureState, en);
                                if(fld == null)
                                    break;
                                if(!featureImpl.generatedTypes.containsKey(formatted_parent_name)) {
                                    var nw = new InterfaceFile(featureFile.getAbsoluteName(), formatted_parent_name);
                                    for(var prnt : parent_parnt)
                                        if(prnt != null)
                                            nw.getInterfaces().put(prnt, List.of());
                                    featureImpl.generatedTypes.put(formatted_parent_name, nw);
                                }
                                var nw = featureImpl.generatedTypes.get(formatted_parent_name);
                                fld.setName(formatted_name);
                                nw.getFields().add(fld);
                            }
                            default -> throw new IllegalStateException("Unexpected value: " + element);
                        }

                    }
                });
        if(featureImpl.generatedTypes.containsKey("VkResult")) {
            final var vkResult = featureImpl.generatedTypes.get("VkResult");
            final StringBuilder switches = new StringBuilder();
            for(var field : vkResult.getFields()) {
                final var error = new ClassFile(packetBase, field.getName());
                error.setDirectParent(new InterfaceFile(packetBase, "VulkanError"), List.of());
                files.add(new JavaClass<>(error));
                switches.append(String.format("case %s -> throw new %s();\n", field.expression.get(null), field.getName()));
            }
            final var checkError = new ClassFile.FUNCTION("checkError", InterfaceFile.MEMBER.of("void"), (wr, _)->{
                for(var parent : featureImpl.parents) {
                    wr.println(getFeatureName(parent.feature)+".checkError(code);");
                }
                wr.println("switch (code) {");
                wr.push();
                wr.printMultiline(switches, "");
                wr.pop();
                wr.println('}');
            });
            checkError.getModifiers().add("public");
            checkError.getModifiers().add("static");
            checkError.getMembers().add(InterfaceFile.MEMBER.of("int", "code"));
            featureFile.getFunctionDeclarations().add(checkError);
        }
        postExtraction.forEach(Runnable::run);
        featureFile.getSubClasses().addAll(featureImpl.generatedTypes.values());
    }

    private static void generateNewDispatchableHandleVersion(State featureState, VkXML.TypeHandle handle, String formatted_handle_name) {
        final var handle_parnt = featureState.featureImpl.parents.stream().map((a)->getLatestImplementation(a, formatted_handle_name)).toList().getFirst();
        final var d = new ClassFile("", ""); //Create simple class extending old handle
        {
            d.setDirectParent(handle_parnt, List.of());
            d.setPacket(featureState.featureFile.getAbsoluteName());
            d.setName(formatted_handle_name);
            d.setStatic(true);
            if(featureState.featureImpl.generatedTypes.containsKey(formatted_handle_name))
                throw new IllegalStateException("Element " + handle.name()+ " (Type) is already contained in this feature? " + featureState.featureFile.getName());
            featureState.featureImpl.generatedTypes.put(formatted_handle_name, d);
        }
        final var parent = InterfaceFile.MEMBER.of(((!handle.parent().isBlank())?formatTypeName(handle.parent()):featureState.featureFile.getName()), "parent");
        {
            final var constr = new ClassFile.FUNCTION(formatted_handle_name, null, (wr, _)->{
//                                                    if(!handle.parent().isBlank())
                    wr.println("super(address, parent);");
//                                                    else
//                                                        wr.println("super(address);");
            });
            constr.getMembers().add(InterfaceFile.MEMBER.of("MemorySegment", "address"));
//                                                if(!handle.parent().isBlank())
            constr.getMembers().add(parent);
            constr.getModifiers().add("public");
            d.getFunctions().add(constr);
        }
//                                            final var objectParent = getLatestImplementation(featureImpl, parent.getType()); //Do not override
//                                            if(objectParent == null)
//                                                throw new IllegalStateException();
//                                            addStaticPointerSystem(d, parent, objectParent);
        featureState.postExtraction.add(() ->{ //Constructor function
            final var constr = new ClassFile.FUNCTION(formatted_handle_name, InterfaceFile.MEMBER.of(formatted_handle_name), (wr, _)->{
                wr.println(String.format("return new %s(mem, (%s) parent); //Omega", formatted_handle_name, parent.getType()));
            });
            constr.getMembers().add(InterfaceFile.MEMBER.of("MemorySegment", "mem"));
            constr.getMembers().add(InterfaceFile.MEMBER.of("Object", "parent"));
            constr.getModifiers().add("protected");
            final var res = traceLatestSignificantParent(formatted_handle_name, featureState.featureSet.registry, false);
            final var tuha = res.getFileName(null);
            if(tuha == null)
                featureState.featureFile.getFunctionDeclarations().add(constr);
            else {
//                        if(!impl.generatedTypes.containsKey(tuha)) { //Blablabla -> possible values (VkInstance, VkDevice) are always generated in each version!
//
//                        }
                featureState.featureImpl.generatedTypes.get(tuha).getFunctionDeclarations().add(constr);
            }
        });
//        { //Constructor function
//            final var constr = new ClassFile.FUNCTION(formatted_handle_name, InterfaceFile.MEMBER.of(formatted_handle_name), (wr, _)->{
//                wr.println(String.format("return new %s(mem, (%s) parent);", formatted_handle_name, parent.getType()));
//            });
//            constr.getMembers().add(InterfaceFile.MEMBER.of("MemorySegment", "mem"));
//            constr.getMembers().add(InterfaceFile.MEMBER.of("Object", "parent"));
//            constr.getModifiers().add("protected");
//            constr.getAnnotations().put(new AnnotationFile("java.lang", "Override"), Map.of());
//            featureFile.getFunctions().add(constr);
//        }
    }

    static InterfaceFile extractType(State featureState, VkXML.Type type, String deprecation, boolean removed) {
        InterfaceFile file = new InterfaceFile("", formatTypeName(type.name()));
        if(deprecation != null || removed)
            file.getAnnotations().put(removed ? annotation_removed : annotation_deprecated, Map.of("since", deprecation == null ? "-" : '"'+deprecation+'"'));
        if(!type.api().contains(featureState.featureSet.api))
            return null;
//        decorateAPITag(file, type.api());
        InterfaceFile finalFile = file;
        InterfaceFile finalFile1 = file;
        switch (type) {
            case VkXML.GenericHandle en -> {
                file = null; //Do nothing, does not interest us
            }
            case VkXML.TypeEnum en -> {
                var e = featureState.featureSet.registry.enumSets.get(en.name());
                for(VkXML.Enum<?> d : e.values.values()) {
                    var a = extractEnumField(featureState, d);
                    if(!d.api().contains(featureState.featureSet.api))
                        continue;
//                    decorateAPITag(a, d.api());
                    file.getFields().add(a);
                }
            }
            case VkXML.TypeBitmask en -> {
                //Do nothing, bitmask types should autoconvert to int
                file = null;
            }
            case VkXML.TypeBaseType en -> {
                //Do nothing
                file = null;
            }
            case VkXML.TypeStruct en -> {
                var str = en.struct();
                extractMembers(featureState, str.members, !str.returnedOnly, true, file);
                {
                    InterfaceFile.FUNCTION_DECL addressG = new InterfaceFile.FUNCTION_DECL("address", InterfaceFile.MEMBER.of("MemorySegment"));
                    file.getFunctionDeclarations().add(addressG);
                }
                {
                    final var all = new ClassFile.FUNCTION("allocateDirect", InterfaceFile.MEMBER.of(en.name()), (wr, _)->{
                        wr.println(String.format("final var mem = arena.allocate(%s);", "org.lwjgl.vulkan."+str.name+".SIZEOF"));
//                        wr.println(String.format("final %s res = ()->mem;", str.name));
//                        public interface VkStructureType{
//                            public static final int VK_STRUCTURE_TYPE_PIPELINE_VERTEX_INPUT_STATE_CREATE_INFO = 19;
//                        wr.println(String.format("res.sType(VkStructureType.%s);",
//                                "VK_STRUCTURE_TYPE_"+str.name.replaceFirst("^Vk", "")
//                                         .replaceAll("([a-z0-9])([A-Z])", "$1_$2")
//                                .toUpperCase()));
                        wr.println("return ()->mem;");
                    });
                    all.getMembers().add(InterfaceFile.MEMBER.of("Arena", "arena"));
                    all.getModifiers().add("public");
                    all.getModifiers().add("static");
                    file.getFunctionDeclarations().add(all);
                }
                {
                    final var all = new ClassFile.FUNCTION("allocateDirect", InterfaceFile.MEMBER.of("ElementBuffer<"+en.name()+">"), (wr, _)->{
                        wr.println(String.format("return ElementBuffer.allocateDirect(arena, count, %s, (mem)->(%s)()->mem);", "org.lwjgl.vulkan."+str.name+".SIZEOF", en.name()));
                    });
                    all.getMembers().add(InterfaceFile.MEMBER.of("Arena", "arena"));
                    all.getMembers().add(InterfaceFile.MEMBER.of("int", "count"));
                    all.getModifiers().add("public");
                    all.getModifiers().add("static");
                    file.getFunctionDeclarations().add(all);
                }
                file.getInterfaces().put(interface_addressable, List.of(file.getName()));
            }
            case VkXML.TypeUnion en -> {
                var str = en.struct();
                extractMembers(featureState, str.members, !str.returnedOnly, true, file);
                {
                    InterfaceFile.FUNCTION_DECL addressG = new InterfaceFile.FUNCTION_DECL("address", InterfaceFile.MEMBER.of("MemorySegment"));
                    file.getFunctionDeclarations().add(addressG);
                }
                {
                    final var all = new ClassFile.FUNCTION("allocateDirect", InterfaceFile.MEMBER.of(en.name()), (wr, _)->{
                        wr.println(String.format("final var mem = arena.allocate(%s);", "org.lwjgl.vulkan."+str.name+".SIZEOF"));
                        wr.println("return ()->mem;");
                    });
                    all.getMembers().add(InterfaceFile.MEMBER.of("Arena", "arena"));
                    all.getModifiers().add("public");
                    all.getModifiers().add("static");
                    file.getFunctionDeclarations().add(all);
                }
                {
                    final var all = new ClassFile.FUNCTION("allocateDirect", InterfaceFile.MEMBER.of("ElementBuffer<"+en.name()+">"), (wr, _)->{
                        wr.println(String.format("return ElementBuffer.allocateDirect(arena, count, %s, (mem)->(%s)()->mem);", "org.lwjgl.vulkan."+str.name+".SIZEOF", en.name()));
                    });
                    all.getMembers().add(InterfaceFile.MEMBER.of("Arena", "arena"));
                    all.getMembers().add(InterfaceFile.MEMBER.of("int", "count"));
                    all.getModifiers().add("public");
                    all.getModifiers().add("static");
                    file.getFunctionDeclarations().add(all);
                }
                file.getInterfaces().put(interface_addressable, List.of(file.getName()));
            }
            case VkXML.TypeFuncPointer en -> {
                ClassFile file_ = new ClassFile(file.getPacket(), file.getName());
                file_.setAbstract(true);
                file_.getTypeParameters().addAll(file.getTypeParameters());
                file_.setDirectParent(file.getDirectParent(), file.getDirectParentTypes());
                file_.getInterfaces().putAll(file.getInterfaces());
                file = file_;
                file_.addRecordField("MemorySegment", "address", true);
                var cmm = extractCommand(featureState, en.cmd().resolve(featureState.featureSet), deprecation, removed, true, null);
                assert cmm != null;
                cmm.getModifiers().add("abstract");
                cmm.setWritable(null);
                file.getFunctionDeclarations().add(cmm);
                List<InterfaceFile.MEMBER> rawMembers = cmm.getMembers().stream().map((d)->d.getJavaType().toRawMember(d.getName())).toList();
                InterfaceFile.MEMBER rawReturn = cmm.getReturnType().getJavaType().toRawMember(cmm.getReturnType().getName());
                var acceptor = new ClassFile.FUNCTION(cmm.getName()+"_", rawReturn, (wr, _)->{
                    wr.printWhite();
                    final var methodInvokation = cmm.getName()+"("+cmm.getMembers().stream()
                            .map((member)-> member.getJavaType().toJava(member.getName()))
                            .collect(Collectors.joining(", "))+")";
                    if(!cmm.getReturnType().getJavaType().isVoid())
                        wr.write("return " + cmm.getReturnType().getJavaType().fromJava(methodInvokation));
                    else
                        wr.write(methodInvokation);
                    wr.write(";\n");
                });
                acceptor.getModifiers().add("protected");
                acceptor.getMembers().addAll(rawMembers);

                StringBuilder tt = new StringBuilder();
                for(final var d : rawMembers) {
                    tt.append(", ").append(d.getType()).append(".class");
                }
                final var methodType = String.format("MethodType.methodType(%s.class%s)", rawReturn.getType(), tt.toString());
//                final var l = new ArrayList<>(cmm.getMembers());
//                if(!cmm.getReturnType().getJavaType().isVoid())
//                    l.addFirst(cmm.getReturnType());
//                final var argsss = l.stream().map((a)->"ValueLayout."+a.getJavaType().toValueLayout()).collect(Collectors.joining(", "));

                var handle_ = new ClassFile.FIELD("MethodHandle", "handle_");
                handle_.setFinal(true);
                var descriptor_ = new ClassFile.FIELD("FunctionDescriptor", "descriptor_");
//                descriptor_.setExpression((wr, _)->wr.write(String.format(cmm.getReturnType().getJavaType().isVoid() ? "FunctionDescriptor.ofVoid(%s)" : "FunctionDescriptor.of(%s)", argsss)));
                descriptor_.setExpression((wr, _)->wr.write(getFunctionDescriptor(rawMembers, rawReturn)));
                descriptor_.setFinal(true);


                var staticInit = new ClassFile.FUNCTION(null, null, (wr, _)->{
                    wr.println("try {");
                    wr.push();
                    wr.println(String.format("handle_ =  MethodHandles.lookup().findVirtual(%s.class, \"%s\", %s);", finalFile.getName(), acceptor.getName(), methodType));
                    wr.pop();
                    wr.println("} catch(Exception e) {throw new IllegalStateException(e);}");
                });

                file.getFields().add(handle_);
                file.getFields().add(descriptor_);
                file.getFunctionDeclarations().add(staticInit);

                var constructor = new ClassFile.FUNCTION(file.getName(), null, (wr, _)->{
                    wr.println("this.address = Linker.nativeLinker().upcallStub(handle_, descriptor_, arena);");
                });
                constructor.getMembers().add(new InterfaceFile.MEMBER("Arena", "arena"));
                constructor.getModifiers().add("public");
                file.getFunctionDeclarations().add(constructor);
                file.getFunctionDeclarations().add(acceptor);
                file.getInterfaces().put(interface_addressable, List.of(file.getName()));
            }
            case VkXML.TypeHandle en -> {
                final ClassFile.FIELD parent;
                if(en.type().equals("VK_DEFINE_HANDLE")) {
                    ClassFile file_ = new ClassFile(file.getPacket(), file.getName());
                    file_.getTypeParameters().addAll(file.getTypeParameters());
                    file_.setDirectParent(file.getDirectParent(), file.getDirectParentTypes());
                    file_.getInterfaces().putAll(file.getInterfaces());
                    file = file_;
                    final var address = file_.addRecordField("MemorySegment", "address", true);
                    parent = file_.addRecordField(en.parent().isBlank() ? featureState.featureFile.getName() : formatTypeName(en.parent()), "parent", true);
                    var latest = traceLatestSignificantParent(en.name(), featureState.featureSet.registry, false);
                    final var capabilities = file_.addRecordField("VkCapabilities"+latest.parent, "capabilities", true);
//                    var field = new ClassFile.FIELD("VKCapabilitiesDevice", "capabilities");
                    {//Constructor
                        var addressG = new ClassFile.FUNCTION(file.getName(), null, (wr, _) -> {
                            wr.println("this.address = address;");
//                            if(parent != null)
                                wr.println("this.parent = parent;");
                            if(en.name().equals("VkDevice")) {
                                wr.println("this.capabilities = new "+capabilities.getType()+"(parent.capabilities.lookup(\"vkGetDeviceProcAddr\", FunctionDescriptor.of(ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS)), this.address);");
                            } else if(en.name().equals("VkInstance")) {
                                wr.println("this.capabilities = new "+capabilities.getType()+"(parent.capabilities.vkGetInstanceProcAddr_, this.address);"); //Just copy it.
                            }else {
                                if(parent == null)
                                    throw new IllegalStateException("Type " + en.name() + " does not have a parent!");//Generally, only VkInstance does not have a parent!
                                wr.println("this.capabilities = parent."+"parent.".repeat(latest.depth)+"capabilities;");
                            }
                        });
                        addressG.getMembers().add(address);
//                        if(parent != null)
                        addressG.getMembers().add(parent);
                        addressG.getModifiers().add("public");
                        file.getFunctionDeclarations().add(addressG);
                    }
                } else {
                    RecordFile file_ = new RecordFile(file.getPacket(), file.getName());
                    file_.getTypeParameters().addAll(file.getTypeParameters());
                    file_.setDirectParent(file.getDirectParent(), file.getDirectParentTypes());
                    file_.getInterfaces().putAll(file.getInterfaces());
                    file = file_;
                    file_.getFields().add(ClassFile.FIELD.of("MemorySegment", "address"));
                    if(!en.parent().isBlank()) {
                        parent = ClassFile.FIELD.of(formatTypeName(en.parent()), "parent");
                        file_.getFields().add(parent);
                    } else parent = null;
                }
                file.getInterfaces().put(interface_addressable, List.of(file.getName()));
                featureState.postExtraction.add(() ->{ //Constructor function
                    String nam = finalFile1.getName();
                    final var constr = new ClassFile.FUNCTION(finalFile1.getName(), InterfaceFile.MEMBER.of(finalFile1.getName()), (wr, _)->{
                        assert parent != null;
                        wr.println(String.format("return new %s(mem, (%s) parent);", nam, parent.getType()));
                    });
                    constr.getMembers().add(InterfaceFile.MEMBER.of("MemorySegment", "mem"));
                    constr.getMembers().add(InterfaceFile.MEMBER.of("Object", "parent"));
                    constr.getModifiers().add("protected");
                    final var res = traceLatestSignificantParent(nam, featureState.featureSet.registry, false);
                    final var tuha = res.getFileName(null);
                    if(tuha == null)
                        featureState.featureFile.getFunctionDeclarations().add(constr);
                    else {
//                        if(!impl.generatedTypes.containsKey(tuha)) { //Blablabla -> possible values (VkInstance, VkDevice) are always generated in each version!
//
//                        }
                        featureState.featureImpl.generatedTypes.get(tuha).getFunctionDeclarations().add(constr);
                    }
                });
                if(parent == null)
                    throw new IllegalStateException();
                addStaticPointerSystem(featureState, file, parent);
            }
            default -> throw new IllegalStateException("Unexpected value: " + type);
        }
        if(file instanceof ClassFile)
            file.setStatic(true);
        if(file != null) {
            file.setDocumentation((file.getDocumentation()==null?"":file.getDocumentation())
                    +"\n"+String.format("@see <a href=\"https://docs.vulkan.org/refpages/latest/refpages/source/%s.html\">%s</a>\n", file.getName(), file.getName()));
        }
        return file;
    }
    static void addStaticPointerSystem(State featureState,InterfaceFile d, InterfaceFile.MEMBER parent) {
        if(d.getName().equals("VkDevice") || d.getName().equals("VkInstance"))
            return; //Do not add
        { //PointerBuffer creator
            String nam = d.getName();
            var func = new ClassFile.FUNCTION("pointer", InterfaceFile.MEMBER.of(String.format("PointerBuffer<? extends %s>", d.getName())), (wr, _)->{
                final var res = traceLatestSignificantParent(nam, featureState.featureSet.registry, true);
                wr.println(String.format("return PointerBuffer.allocateDirect(arena, count, (mem) -> %s); //"+nam,
                        String.format("((%s)parent%s).%s(mem, %s)", res.getFileName(featureState.featureFile.getName()),
                                ".parent".repeat(Math.max(res.depth, 0)), nam, parent.getName())));
            });
            func.getModifiers().add("public");
            func.getModifiers().add("static");
            func.getMembers().add(InterfaceFile.MEMBER.of("Arena", "arena"));
            func.getMembers().add(InterfaceFile.MEMBER.of("int", "count"));
            func.getMembers().add(parent);
            d.getFunctionDeclarations().add(func);
        }
        { //PointerBuffer creator
            var func = new ClassFile.FUNCTION("pointer", InterfaceFile.MEMBER.of(String.format("PointerBuffer<? extends %s>", d.getName())), (wr, _)->{
                wr.println("return pointer(arena, 1, " + parent.getName() + ");");
            });
            func.getModifiers().add("public");
            func.getModifiers().add("static");
            func.getMembers().add(InterfaceFile.MEMBER.of("Arena", "arena"));
            func.getMembers().add(parent);
            d.getFunctionDeclarations().add(func);
        }
    }


    record traceLatestSignificantParentResult(String parent, int depth) {
        public String getFileName(String globalName) {
            return switch (parent) {
                case "Device" -> "VkDevice";
                case "Instance" -> "VkInstance";
                case "Global" -> globalName;
                default -> throw new IllegalStateException("Unexpected value: " + parent);
            };
        }
    };
    static traceLatestSignificantParentResult traceLatestSignificantParent(String str, VkXML.Registry registry, boolean ignoreFirst) {
        int depth = 0;
        while(!str.isBlank()) {
            if(!ignoreFirst) {
                if (str.equals("VkDevice"))
                    return new traceLatestSignificantParentResult("Device", depth - 1);
                else if (str.equals("VkInstance"))
                    return new traceLatestSignificantParentResult("Instance", depth - 1);
            }
            ignoreFirst = false;
            str = ((VkXML.TypeHandle)registry.types.get(str)).parent();
            depth++;
        }
        return new traceLatestSignificantParentResult("Global", -1);
    }
    static String traceFeatureFile(String str, VkXML.Registry registry) {
        int depth = 0;
        StringBuilder res = new StringBuilder();
        while(!str.isBlank()) {
            res.append("parent.");
            str = ((VkXML.TypeHandle)registry.types.get(str)).parent();
            depth++;
        }
        res.setLength(Math.max(res.length()-1, 0));
        return res.toString();
    }

//    public final static String[] DIMENSION_NAMES = new String[] {"x", "y", "z", "w", "y", "u", "v"};

    static void extractMembers(State featureState, List<VkXML.Struct.Member> members, boolean includeSetters, boolean intoInterface, InterfaceFile file) {
        for(var d : members) {
            if(!d.api.contains(featureState.featureSet.api))
                continue;
            var t = analyzeType(d.text, featureState.contextInfoProvider);
            //Generate getter (and setter)
            if(includeSetters && t.isSettable()) {
                var func = new InterfaceFile.FUNCTION_DECL(d.name, InterfaceFile.MEMBER.of(file.getName())) {
                    @Override
                    protected void writeBody(WhitespacedPrintWriter writer) {
                        writer.write("{\n");
                        writer.push();
                        {
                            writer.println(t.store("address()", featureState.contextInfoProvider.getMemberOffset(file.getName(), d.name), t.fromJava(d.name))+";");
                            writer.println("return this;");
                        }
                        writer.pop();
                        writer.println('}');
                    }
                };
                if(intoInterface)
                    func.getModifiers().add("default");
                else
                    func.getModifiers().add("public");
                var m = InterfaceFile.MEMBER.of(t.getJavaType(), d.name);
                func.getMembers().add(m);
                func.setDocumentation(d.comment);
//                decorateAPITag(func, d.api);
                file.getFunctionDeclarations().add(func);
            }
            var func = new InterfaceFile.FUNCTION_DECL(d.name, InterfaceFile.MEMBER.of(t.getJavaType())) {
                @Override
                protected void writeBody(WhitespacedPrintWriter writer) {
                    writer.write("{\n");
                    writer.push();
                    {
                        final var nm = d.name+"_";
                        if(t.toJava(nm).equals(nm))
                            writer.println("return " + t.toJava(t.get("address()", featureState.contextInfoProvider.getMemberOffset(file.getName(), d.name)))+";");
                        else {
                            writer.println(String.format("final var %s = %s;", nm, t.get("address()", featureState.contextInfoProvider.getMemberOffset(file.getName(), d.name))));
                            writer.println("return " + t.toJava(nm) + ";");
                        }
                    }
                    writer.pop();
                    writer.println('}');
                }
            };
            if(intoInterface)
                func.getModifiers().add("default");
            else
                func.getModifiers().add("public");
            func.setDocumentation(d.comment);
//            decorateAPITag(func, d.api);
            if(d.optional) func.getAnnotations().put(annotation_nullable, Map.of());
            file.getFunctionDeclarations().add(func);
        }
    }

    static ClassFile.FIELD extractEnumField(State featureState, VkXML.Enum<?> en) { //Can accept aliases, so feature set is passed
        var f = new ClassFile.FIELD("int", en.name());
        en = en.resolve(featureState.featureSet);
        f.setStatic(true);
        f.setFinal(true);
        if(!en.api().contains(featureState.featureSet.api))
            return null;
//        decorateAPITag(f, en.api());
        switch (en) {
            case VkXML.enumEnum e -> {
                f.setExpression((wr, _)->{
                    wr.write(Integer.toString(e.value()));
                });
            }
            case VkXML.enumBitmask e -> {
                f.setExpression((wr, _)->{
                    wr.write(Integer.toString(1<<e.bitpos()));
                });
            }
            case VkXML.enumConstants e -> {
                f.setType(JavaTypeGenerator.parseToJavaPrimitive(e.valueType()));
                f.setExpression((wr, _)->{
                    wr.write(toJavaValue(e.value(), featureState.featureSet().registry));
                });
            }
            default -> throw new IllegalStateException("Unexpected value: " + en);
        }
        return f;
    }

    static ClassFile.FUNCTION extractCommand(State featureState, final VkXML.CommandImpl impl, String deprecation, boolean removed, boolean isStatic, ClassFile VkCapabilities) {
        ClassFile.FUNCTION fnc;
        final var cReturnType = CTypeParser.parse(impl.proto.text).type;
        final JavaTypeGenerator.JavaType returnType = JavaTypeGenerator.parse(cReturnType, featureState.contextInfoProvider);
        JavaTypeGenerator.JavaType javaReturnType = returnType;
//        IO.println("FUNCTION " + impl.name()+" " + impl.errorCodes.isEmpty() + " " );
        final boolean hasErrorCodes = !impl.errorCodes.isEmpty();
        final boolean hasOnlyOneReturn = impl.successCodes.size() == 1;
        if(hasOnlyOneReturn) {
            javaReturnType = JavaTypeGenerator.VOID;
        }
        JavaTypeGenerator.JavaType finaljavaReturnType = javaReturnType;
        if(!removed) {
            final var rmem = finaljavaReturnType.toMember(null);
            final var handl = new InterfaceFile.MEMBER("MethodHandle", impl.name()+"_");
            final var rawMembers = impl.params.stream()
                    .map(((d)->JavaTypeGenerator.parse(CTypeParser.parse(d.text).type, featureState.contextInfoProvider).toRawMember(d.name)))
                        .toList();
            fnc = new ClassFile.FUNCTION(impl.name(), rmem, (wr, _)->{
                final String nam = (VkCapabilities != null ? "capabilities." : "") + handl.getName();
                wr.println(String.format("if(%s==null) {", nam));
                wr.push();
                wr.println(String.format("%s = capabilities.lookup(\"%s\", %s);", nam, impl.name(), getFunctionDescriptor(rawMembers, returnType.toRawMember(""))));
                wr.pop();
                wr.println("}");
                final var listt = new ArrayList<>(rawMembers.stream().map((d) -> d.getJavaType().fromJava(d.getName())).toList());
                if(!isStatic)
                    listt.set(0, "address()");
                String invoke = String.format("%s.invoke(%s)", nam, String.join(", ", listt));
                wr.println("try {");
                wr.push();
                if(!finaljavaReturnType.isVoid()) {
                    if(finaljavaReturnType.toJava("a").equalsIgnoreCase("a") && !hasErrorCodes)
                        wr.println(String.format("return (%s) %s;", finaljavaReturnType.getRawType(), invoke));
                    else {
                        wr.println(String.format("final var return_ = (%s) %s;", finaljavaReturnType.getRawType(), invoke));
                        if(hasErrorCodes) {
                            wr.println("if(return_<0) {checkError(return_); throw new VulkanError(return_);}");
                        }
                        wr.println(String.format("return %s;", finaljavaReturnType.toJava("return_")));
                    }
                } else {
                    if(hasErrorCodes) {
                        wr.println(String.format("final var return_ = (int) %s;", invoke));
                        wr.println("if(return_<0) {checkError(return_); throw new VulkanError(return_);}");
                    } else
                        wr.println(invoke+";");
                }
                wr.pop();
                wr.println("} catch (RuntimeException e) {throw e;} catch (Throwable e) {throw new Error(e);}");
            });
            if(VkCapabilities != null) {
                final var f = ClassFile.FIELD.of(handl);
                f.setFinal(false);
                VkCapabilities.getFields().add(f);
            }else
                fnc.getStaticMembers().add(handl);
            fnc.getModifiers().add("public");
        } else {
            fnc = new ClassFile.FUNCTION(impl.name(), returnType.toMember(null), (wr, _)->{
                wr.println("throw new IllegalStateException(\"This method was removed"+(deprecation.isBlank()?"!":": "+deprecation + "!")+"\");");
            });
            fnc.getModifiers().add("public");
            fnc.getAnnotations().put(annotation_removed, Map.of());
        }
        int indx = -1;
        for(var parameter : impl.params) {
            indx++;
            if(!isStatic && indx == 0) //Skip first argument
                continue;
            JavaTypeGenerator.JavaType parameterType = JavaTypeGenerator.parse(CTypeParser.parse(parameter.text).type, featureState.contextInfoProvider);
//            IO.println(parameterType + " " + CTypeParser.parse(parameter.text) + " " + parameter.text);
            var mem = parameterType.toMember(parameter.name);
            if(parameter.optional) mem.getAnnotations().put(annotation_nullable, Map.of());
            fnc.getMembers().add(mem);
        }
        if(!impl.api.contains(featureState.featureSet.api))
            return null;
//        decorateAPITag(fnc, impl.api);
        if(deprecation != null) {
            fnc.getAnnotations().put(annotation_deprecated, Map.of("since", '"'+deprecation+'"'));
        }
        featureState.postExtraction.add(() ->{
            final var vkResult = getLatestImplementation(featureState.featureImpl, "VkResult");
            assert vkResult != null;
            StringBuilder docbuilder = new StringBuilder();
            if(impl.conditionalrendering)
                docbuilder.append("Conditional rendering").append('\n');
            if(!impl.cmdbufferlevel.isEmpty())
                docbuilder.append("Cmdbuffer levels: ").append(impl.cmdbufferlevel).append('\n');
            if(!finaljavaReturnType.isVoid()) {
                if (!impl.successCodes.isEmpty()) {
                    List<String> otherSuccess = new ArrayList<>();
                    docbuilder.append("@return ");
                    for(var c : impl.successCodes) {
                        if(vkResult.getFieldRec(c) != null)
                            docbuilder.append(String.format("{@link VkResult#%s} ", c));
                        else otherSuccess.add(c);
                    }
                    if(!otherSuccess.isEmpty())
                        docbuilder.append(" or any of ").append(otherSuccess).append(", <a href=\"https://docs.vulkan.org/refpages/latest/refpages/source/VkResult.html\">see</a>\n");
                }else
                    docbuilder.append("@return ").append(cReturnType.toString()).append("\n");
            }
            List<String> otherErrors = new ArrayList<>();
            impl.errorCodes.forEach((e)->{
                if(vkResult.getFieldRec(e) != null)
                    docbuilder.append("@throws ").append(e).append(String.format(" ->{@value VkResult#%s}", e)).append('\n');
                else otherErrors.add(e);
            });
            if(!otherErrors.isEmpty())
                docbuilder.append("@throws ").append("VulkanError ").append(String.join(", ", otherErrors))
                        .append(", <a href=\"https://docs.vulkan.org/refpages/latest/refpages/source/VkResult.html\">see</a>\n");
            docbuilder.append(String.format("@see <a href=\"https://docs.vulkan.org/refpages/latest/refpages/source/%s.html\">%s</a>\n", fnc.getName(), fnc.getName()));
            fnc.setDocumentation(docbuilder.toString());
        });
        return fnc;
    }

    static EnumFile extractFormats(VkXML.Registry registry, InterfaceFile latestFormatEnum) {
        EnumFile formats = new EnumFile(packetBase, "Formats");
        {
            EnumFile numericFormat = new EnumFile("", "NumericFormat");
            numericFormat.getMembers().add(new EnumFile.ENUM_MEMBER("BOOL"));
            numericFormat.getMembers().add(new EnumFile.ENUM_MEMBER("SFIXED5"));
            numericFormat.getMembers().add(new EnumFile.ENUM_MEMBER("SFLOAT"));
            numericFormat.getMembers().add(new EnumFile.ENUM_MEMBER("SINT"));
            numericFormat.getMembers().add(new EnumFile.ENUM_MEMBER("SNORM"));
            numericFormat.getMembers().add(new EnumFile.ENUM_MEMBER("SRGB"));
            numericFormat.getMembers().add(new EnumFile.ENUM_MEMBER("SSCALED"));
            numericFormat.getMembers().add(new EnumFile.ENUM_MEMBER("UFLOAT"));
            numericFormat.getMembers().add(new EnumFile.ENUM_MEMBER("UINT"));
            numericFormat.getMembers().add(new EnumFile.ENUM_MEMBER("UNORM"));
            numericFormat.getMembers().add(new EnumFile.ENUM_MEMBER("USCALED"));

            formats.getSubClasses().add(numericFormat);
        }

        RecordFile component = new RecordFile("", "Component");
        component.getFields().add(ClassFile.FIELD.of("char", "name"));
        component.getFields().add(ClassFile.FIELD.of("int", "bits"));
        component.getFields().add(ClassFile.FIELD.of("NumericFormat", "numericFormat"));
        component.getFields().add(ClassFile.FIELD.of("int", "planeIndex"));
        RecordFile plane = new RecordFile("", "Plane");
        plane.getFields().add(ClassFile.FIELD.of("int", "index"));
        plane.getFields().add(ClassFile.FIELD.of("int", "widthDivisor"));
        plane.getFields().add(ClassFile.FIELD.of("int", "heightDivisor"));
        plane.getFields().add(ClassFile.FIELD.of("String", "compatible"));


        registry.formats.forEach((name, format)->{
            if(latestFormatEnum.getFieldRec(name) == null)
                return;

            String spirVImageFormats = format.spirvimageformats.isEmpty() ? "null" : String.format("new String[] {%s}", format.spirvimageformats.stream()
                    .map((sp)->String.format("\"%s\"", sp.name)).collect(Collectors.joining(", ")));
            String components = format.components.isEmpty() ? "null" : String.format("new Component[] {%s}", format.components.stream()
                    .map((sp)->String.format("new Component('%s', %s, NumericFormat.%s, %s)", sp.name, sp.bits, sp.numericFormat, sp.planeIndex)).collect(Collectors.joining(", ")));
            String planes = format.planes.isEmpty() ? "null" : String.format("new Plane[] {%s}", format.planes.stream()
                    .map((sp)->String.format("new Plane(%s, %s, %s, \"%s\")", sp.index, sp.widthDivisor, sp.heightDivisor, sp.compatible)).collect(Collectors.joining(", ")));

            EnumFile.ENUM_MEMBER member = new EnumFile.ENUM_MEMBER(name, "VK14.VkFormat."+name, "\""+format.clazz+"\"", ""+format.blockSize, ""+format.blockExtentX, ""+format.blockExtentY,
                    ""+format.blockExtentZ, ""+format.packed, "\""+format.compressed+"\"", "\""+format.chroma+"\"", components, planes, spirVImageFormats);
            formats.getMembers().add(member);
        });
        formats.getFields().add(ClassFile.FIELD.of("int", "value"));
        formats.getFields().add(ClassFile.FIELD.of("String", "clazz"));
        formats.getFields().add(ClassFile.FIELD.of("int", "blockSize"));
        formats.getFields().add(ClassFile.FIELD.of("int", "blockExtentX"));
        formats.getFields().add(ClassFile.FIELD.of("int", "blockExtentY"));
        formats.getFields().add(ClassFile.FIELD.of("int", "blockExtentZ"));
        formats.getFields().add(ClassFile.FIELD.of("int", "packed"));
        formats.getFields().add(ClassFile.FIELD.of("String", "compressed"));
        formats.getFields().add(ClassFile.FIELD.of("String", "chroma"));
        formats.getFields().add(ClassFile.FIELD.of("Component[]", "components"));
        formats.getFields().add(ClassFile.FIELD.of("Plane[]", "planes"));
        formats.getFields().add(ClassFile.FIELD.of("String[]", "spirVImageFormats"));
        formats.getSubClasses().add(component);
        formats.getSubClasses().add(plane);
        return formats;
    }

//    public static final CJavaType VK_BOOL = new CJavaType("boolean", "%1$s!=0", "%1$s?1:0", "%1$s.set(ValueLayout.JAVA_INT, %2$s, %3$s)", "%1$s.get(ValueLayout.JAVA_INT, %2$s)");

    static JavaTypeGenerator.JavaType analyzeType(String type, JavaTypeGenerator.ContextInfoProvider provider) {
        type = type.replaceAll("struct ", "");
        var r = CTypeParser.parse(type);
        return JavaTypeGenerator.parse(r.type, provider);
    }

//    static void decorateAPITag(Documented d, EnumSet<VkXML.API> api) {
//        if(api == VkXML.API_ALL)
//            return;
//        api.forEach((a)->{
//            if(a != Extractor3.api)
//                return;
//            d.getAnnotations().put(annotations_api.get(a), Map.of());
//        });
//    }

    static String formatTypeName(String name) {
        name = name.replaceAll("\\s+", "_");
        return name;
    }

    static String toJavaValue(String value, VkXML.Registry registry) {
        value = value.toUpperCase().replaceAll("U", "").replaceAll("LL", "L");
        return value;
    }


    static String getFeatureName(VkXML.Feature feature) {
        return feature.name.replaceAll("_|VERSION", "");
    }


    static String getFunctionDescriptor(List<InterfaceFile.MEMBER> members, InterfaceFile.MEMBER returnType) {
        final var l = new ArrayList<>(members);
        if(!returnType.getJavaType().isVoid())
            l.addFirst(returnType);
        final var argsss = l.stream().map((a)->"ValueLayout."+a.getJavaType().toValueLayout()).collect(Collectors.joining(", "));
        return String.format(returnType.getJavaType().isVoid() ? "FunctionDescriptor.ofVoid(%s)" : "FunctionDescriptor.of(%s)", argsss);
    }



//        Map<VkXML.Enums, VkXML.Enums> enums = new HashMap<>();
//        Map<VkXML.Enums, String> enumsDeprecations = new HashMap<>();
//        Map<VkXML.Enums, Boolean> enumsRemoves = new HashMap<>();


//        featureSet.resolvedElements.forEach((a, obj)->{ //Elements added by this version
//            var deprecation = featureSet.getDeprecation(a);
//            var previous = featureSet.getPrevious(a);
//            var origin = featureSet.getOrigin(a);
//            if(obj == null) {//Object removed
//                if(origin == null)
//                    throw new IllegalStateException("Removing object that does not have an origin! " + a + " " + previous);
//                if(previous instanceof VkXML.CommandImpl impl) {
//                    extractCommand(impl, deprecation, true);
//                } else if(obj instanceof VkXML.Type type) {
//                    if(type instanceof VkXML.TypeEnum typeEnum) {
//                        var en = registry.enumSets.get(typeEnum.name());
//                        if(!enums.containsKey(en)) {
//                            var r =  new VkXML.Enums();
//                            r.values = new HashMap<>();
//                            r.name = en.name;
//                            r.type = en.type;
//                            enums.put(en, r);
//                            enumsDeprecations.put(en, deprecation);
//                            enumsRemoves.put(en, true);
//                        }
//                        enums.get(en).values.putAll(en.values);
//                    } else {
//                        extractType(type, deprecation, false);
//                    }
//                }else if(obj instanceof VkXML.Enum en) {
//                    var field = new ClassFile.MULTIFIELD((en instanceof VkXML.enumConstants eDD)?eDD.valueType():"int", en.name()); //Always int or constant
//                    field.setStatic(false);
//                    field.setFinal(false);
//                    field.setInternal(false);
//                    field.getAnnotations().put(annotation_removed, Map.of());
//                    field.getAnnotations().put(annotation_deprecated, Map.of());
//                    final var originClass = getFeatureName((VkXML.Feature) origin.feature);
//                    field.setExpression((wr, _)->{
//                        wr.write(originClass+"."+en.name());
//                    });
//                }
//            }
//            if(obj instanceof VkXML.CommandImpl impl) {
//                extractCommand(impl, deprecation, false);
//            } else if(obj instanceof VkXML.Type type) {
//                if(type instanceof VkXML.TypeEnum typeEnum) {
//                    var en = registry.enumSets.get(typeEnum.name());
//                    if(!enums.containsKey(en)) {
//                        var r =  new VkXML.Enums();
//                        r.values = new HashMap<>();
//                        r.name = en.name;
//                        r.type = en.type;
//                        enums.put(en, r);
//                        enumsDeprecations.put(en, deprecation);
//                    }
//                    enums.get(en).values.putAll(en.values);
//                } else {
//                    extractType(type, deprecation, false);
//                }
//            }else if(obj instanceof VkXML.Enum en) {
//                if(en.parent() == null)
//                    throw new IllegalStateException("argh");
//                if(deprecation == null) { //If not deprecated add to list
//                    if (!enums.containsKey(en.parent())) {
//                        var r = new VkXML.Enums();
//                        r.values = new HashMap<>();
//                        r.name = en.parent().name;
//                        r.type = en.parent().type;
//                        enums.put(en.parent(), r);
//                    }
//                    enums.get(en.parent()).values.put(en.name(), en);
//                } else { //Deprecate value
//                    var field = new ClassFile.MULTIFIELD((en instanceof VkXML.enumConstants eDD)?eDD.valueType():"int", en.name()); //Always int or constant
//                    field.setStatic(false);
//                    field.setFinal(false);
//                    field.setInternal(false);
//                    field.getAnnotations().put(annotation_removed, Map.of());
//                    field.getAnnotations().put(annotation_deprecated, Map.of("since", '"'+deprecation+'"'));
//                    final var originClass = getFeatureName((VkXML.Feature) origin.feature);
//                    field.setExpression((wr, _)->{
//                        wr.write(originClass+"."+en.name());
//                    });
//                }
//            }
//        });
//
//
//
//        //Writing sorted enums
//        enums.forEach((a, b)->{
//            final boolean removed = enumsRemoves.containsKey(a);
//            final String deprecation = enumsDeprecations.get(a);
//            var values = new ArrayList<>(b.values.entrySet().stream().peek((da)->{
//                da.setValue(da.getValue().resolve(featureSet));
//            }).sorted((ef, fe)->ef.getValue().compareTo(fe.getValue())).toList());
//            if(values.isEmpty())
//                return;
//            if(b.type.equalsIgnoreCase("enum")) {
//                var first = values.removeFirst();
//                var field = new ClassFile.MULTIFIELD("int", first.getKey());
//                field.setStatic(false);
//                field.setFinal(false);
//                field.setInternal(false);
//                field.setExpression((wr, _)->{
//                    wr.write(Integer.toString(((VkXML.enumEnum)first.getValue()).value()));
//                });
//                for(var d : values) {
//                    var f = new ClassFile.MULTIFIELD("", d.getKey());
//                    field.setStatic(false);
//                    field.setFinal(false);
//                    field.setInternal(false);
//                    f.setExpression((wr, _)->{
//                        wr.write(Integer.toString(((VkXML.enumEnum)d.getValue()).value()));
//                    });
//                    field.getAdditionals().add(f);
//                }
//                featureFile.getFields().add(field);
//            } else if(b.type.equalsIgnoreCase("bitmask")){
//                var first = values.removeFirst();
//                var field = new ClassFile.MULTIFIELD("int", first.getKey());
//                field.setStatic(false);
//                field.setFinal(false);
//                field.setInternal(false);
//                field.setExpression((wr, _)->{
//                    wr.write(Integer.toString(1<<((VkXML.enumBitmask)first.getValue()).bitpos()));
//                });
//                for(var d : values) {
//                    var f = new ClassFile.MULTIFIELD("", d.getKey());
//                    field.setStatic(false);
//                    field.setFinal(false);
//                    field.setInternal(false);
//                    f.setExpression((wr, _)->{
//                        wr.write(Integer.toString(1<<((VkXML.enumBitmask)d.getValue()).bitpos()));
//                    });
//                    field.getAdditionals().add(f);
//                }
//                featureFile.getFields().add(field);
//            } else if(b.type.equalsIgnoreCase("constants")) {
//                b.values.forEach((c, d)->{
//                    d = d.resolve(featureSet);
//                    var env = (VkXML.enumConstants)d;
//                    var field = new ClassFile.FIELD(toJavaType(env.valueType(), registry), d.name());
//                    field.setStatic(false);
//                    field.setFinal(false);
//                    field.setInternal(false);
//                    field.setExpression((wr, _)->{
//                        wr.write(toJavaValue(env.value(), registry));
//                    });
//                    featureFile.getFields().add(field);
//                });
//            }
//        });


}
