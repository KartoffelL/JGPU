package io.github.kartoffell.vulkangen;

import io.github.kartoffell.*;
import io.github.kartoffell.objs.*;
import org.lwjgl.vulkan.VkExportFenceWin32HandleInfoKHR;
import org.lwjgl.vulkan.VkInstanceCreateInfo;

import java.lang.foreign.Arena;
import java.lang.foreign.MemoryLayout;
import java.lang.foreign.ValueLayout;
import java.util.*;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

//Idea: java bindings for core-vulkan (no video, no extensions) for graphics and compute -> modern GPU capabilities for java.

//Then, api is finished:

//TODO publish to github with build script

public class Extractor3 {

    private static class featureImpl {
        VkXML.FeatureSetProvider feature;
        VkXML.FeatureSet set;
        HashMap<String, InterfaceFile> generatedTypes = new HashMap<>();
        List<featureImpl> parents = new ArrayList<>();
//        List<String> imports = new ArrayList<>();

        public featureImpl(VkXML.FeatureSetProvider feature, VkXML.FeatureSet set) {
            this.feature = feature;
            this.set = set;
        }
    }

//    public static final Set<String> UNSUPPORTED_EXTENSIONS = Set.of("VK_KHR_external_semaphore_win32", "VK_KHR_video_encode_av1", "VK_FUCHSIA_external_memory",
//            "VK_OHOS_surface", "VK_GGP_stream_descriptor_surface", "VK_GGP_frame_token", "VK_KHR_wayland_surface", "VK_KHR_android_surface",
//            "VK_KHR_external_memory_win32", "VK_EXT_acquire_xlib_display", "VK_EXT_metal_surface", "VK_KHR_external_fence_win32",
//            "VK_SEC_ubm_surface", "VK_ANDROID_external_memory_android_hardware_buffer", "StdVideoVP9Level", "VK_FUCHSIA_imagepipe_surface", "VK_QNX_screen_surface",
//            "VK_KHR_video_decode_vp9", "VK_KHR_xcb_surface", "VK_KHR_xlib_surface", "VK_FUCHSIA_external_semaphore", "VK_KHR_video_encode_h264", "VK_KHR_video_encode_h265",
//            "VK_KHR_video_decode_h265", "VK_KHR_video_decode_h264", "VK_NV_external_memory_win32", "VK_KHR_win32_surface", "VK_KHR_video_decode_av1", "VK_EXT_full_screen_exclusive",
//            "VK_FUCHSIA_buffer_collection", "");


    public static final Map<String, String> EXTERNAL_DEFINITIONS = Map.ofEntries(Map.entry("StdVideoAV1Profile", "int"),
            Map.entry("HANDLE", /*"size_t"*/ ""),
            Map.entry("LPCWSTR", "short"),
            Map.entry("zx_handle_t", "int"),
            Map.entry("GgpStreamDescriptor", "int"),
            Map.entry("GgpFrameToken", "int"),
//            Map.entry("StdVideoVP9Level", "int"),
            Map.entry("xcb_window_t", "int"),
            Map.entry("Window", /*"size_t"*/ ""),
//            Map.entry("StdVideoH265LevelIdc", "int"),
//            Map.entry("StdVideoH264LevelIdc", "int"),
//            Map.entry("StdVideoH265ProfileIdc", "int"),
//            Map.entry("StdVideoH264ProfileIdc", "int"),
            Map.entry("DWORD", "int"),
            Map.entry("HMONITOR", "int"),
            Map.entry("RROutput", "int"),
            Map.entry("HINSTANCE", /*"size_t"*/ ""),
            Map.entry("OHNativeWindow", /*"size_t"*/ "void"),
//            Map.entry("StdVideoVP9Profile", "int"),
            Map.entry("xcb_visualid_t", "int"),
            Map.entry("VisualID", "int"),
            Map.entry("IOSurfaceRef", /*"size_t"*/ ""),
            Map.entry("HWND", /*"size_t"*/ ""),
            Map.entry("MTLBuffer_id", /*"size_t"*/ ""),
            Map.entry("MTLSharedEvent_id", /*"size_t"*/ ""),
            Map.entry("MTLTexture_id", /*"size_t"*/ ""),
            Map.entry("MTLDevice_id", /*"size_t"*/ ""),
            Map.entry("MTLCommandQueue_id", /*"size_t"*/ ""),
//            Map.entry("StdVideoAV1Level", "int32_t"),
            Map.entry("Display", /*"size_t"*/ "void"),
            Map.entry("wl_display", /*"size_t"*/ "void"),
            Map.entry("IDirectFB", "void"),
            Map.entry("IDirectFBSurface", "void"),
            Map.entry("SECURITY_ATTRIBUTES", "void"),
            Map.entry("_screen_buffer", "void"),
            Map.entry("_screen_context", "void"),
            Map.entry("_screen_window", "void"),
            Map.entry("ubm_device", "void"),
            Map.entry("ubm_surface", "void"),
//            Map.entry("StdVideoDecodeH264PictureInfo", "void"),
//            Map.entry("StdVideoH264PictureParameterSet", "void"),
//            Map.entry("StdVideoH264SequenceParameterSet", "void"),
//            Map.entry("StdVideoDecodeH264ReferenceInfo", "void"),
//            Map.entry("StdVideoAV1SequenceHeader", "void"),
//            Map.entry("StdVideoDecodeAV1PictureInfo", "void"),
//            Map.entry("StdVideoDecodeAV1ReferenceInfo", "void"),
            Map.entry("xcb_connection_t", "void"),
            Map.entry("wl_surface", "void")

    );

    public static VkXML.API selAPI = VkXML.API.VULKAN; //Hardcoded api variant set to standard vulkan
    public static VkXML.APIVERSION maxAPI = VkXML.APIVERSION.LATEST;

    //Global State
    private static String packetBase;
    private static String packetBaseExtensions;
    private static AnnotationFile annotation_removed, annotation_deprecated, annotation_nullable;
    private static final HashMap<VkXML.API, AnnotationFile> annotations_api = new HashMap<>();
    private static InterfaceFile interface_addressable;
    private static String latest_feature_name;
    private static String latest_feature_class_name;
    private static HashMap<String, featureImpl> featureImpls = new HashMap<>();
    private static List<JavaClass<?>> files;
    public synchronized static void extract(final VkXML.Registry registry, final List<JavaClass<?>> files) {

        latest_feature_name = maxAPI.name();
        latest_feature_class_name = "VK"+maxAPI.number;

        packetBase = io.github.kartoffell.Main.sharedPacket + "." + Main.LIBRARY_NAME.toLowerCase();
        packetBaseExtensions = io.github.kartoffell.Main.sharedPacket + "." + Main.LIBRARY_NAME.toLowerCase()+".extensions";
        IO.println("Extracting vulkan files into library... ("+packetBase+")");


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
                final var f = new VkXML.Feature(head.name);
                f.number = head.number;
                f.comment = head.comment+" (merged)";
                f.internal = false;
                f.depends = VkXML.Dependency.empty();
                f.api = EnumSet.of(selAPI);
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
//            IO.println(b.name + "  : " + b.depends);
        });

//        IO.println(getFirstImplementation(featureImpls.get(VkXML.APIVERSION.VK_VERSION_1_2.name()), "VkInstance", VkXML.APIVERSION.VK_VERSION_1_2));
//
//        try {
//            Thread.sleep(100000);
//        } catch (InterruptedException e) {
//            throw new RuntimeException(e);
//        }

        //Formats
        files.add(new JavaClass<>(extractFormats(registry, getLatestImplementation(featureImpls.get(latest_feature_name), "VkFormat"))));
        //Extensions
        final var base = featureImpls.get(VkXML.APIVERSION.VK_VERSION_1_0.name()).set;
        final int[] countr = new int[2];
        registry.extensions.forEach((name, extension)->{
            if(!extension.api.contains(selAPI))
                return;
            if(extension.name.startsWith("VK_KHR_video") || extension.name.equals("VK_VALVE_video_encode_rgb_conversion"))
                return; //Skip video extensions
//            if(UNSUPPORTED_EXTENSIONS.contains(name))
//                return;
            countr[0]++;
            final VkXML.FeatureSet set;
            try {
                set = extension.generate(registry, new HashMap<>(), selAPI);
                set.parents = new ArrayList<>(set.parents);
                set.parents.add(base);
            } catch (Exception e) {
                IO.println(String.format("Failed to extract Extension %s! ", name));
                IO.println("Extension max version: " + extension.depends.getMaximumVersion());
                e.printStackTrace();
                countr[1]++;
                return;
            }
//            IO.println(set.parents);
            try {
                extractExtension(set, selAPI);
            } catch (Exception e) {
                IO.println(String.format("Failed to extract Extension %s! Available Types (Only direct): ", name));
                set.availableElements.forEach((key, element)-> {
                    if(element instanceof VkXML.Type t)
                        IO.println("---"+key);
                });
                IO.println("Extension max version: " + extension.depends.getMaximumVersion());
                e.printStackTrace();
                countr[1]++;
            }

        });
        IO.println(String.format("%s/%s extensions failed to extract!", countr[1], countr[0]));
//        extensionFeatureSetProvider.depends = List.of();
//        final var set = extensionFeatureSetProvider.generate(registry, new HashMap<>(), selAPI);
//        extractVersion(set, selAPI, maxAPI, true);


    }



    record State(Set<Runnable> postExtraction, VkXML.FeatureSet featureSet, List<JavaClass<?>> files, ClassFile featureFile, featureImpl featureImpl, String featureName, String featurePacket,
                 JavaTypeGenerator.ContextInfoProvider contextInfoProvider, String directDependency, String directDependencyName, String capabilitiesName, boolean isStaticCapabilitiesName) {}
//    private static Set<Runnable> postExtraction;
//    private static VkXML.FeatureSet featureSet;
//    private static List<JavaClass<?>> files;
//    private static ClassFile featureFile;
//    private static featureImpl featureImpl;
//    private static String featureName, featurePacket;

//    private static VkXML.API api;

    static InterfaceFile getFirstImplementation(featureImpl impl, String element, VkXML.APIVERSION soonest) {
        var d = getFirstImplementation_(impl, element, 0, soonest);
        if( d == null)
            return null;
        return d.getValue();
    }

    static Map.Entry<Integer, InterfaceFile> getFirstImplementation_(featureImpl impl, String element, int c, VkXML.APIVERSION soonest) {
        final VkXML.APIVERSION version;
        if(impl.feature instanceof VkXML.Feature feature) //If feature, then only core features
            version = VkXML.APIVERSION.valueOf(feature.name);
        else version = null;

        if(version != null)
            if(version.ordinal() < soonest.ordinal()) //When this is earlier than soonest
                return null;

        int nw = 0;
        InterfaceFile nwd = null;
        for(var d : impl.parents) {
            var r = getFirstImplementation_(d, element, c+1, soonest);
            if(r == null)
                continue;
            if(r.getKey() >= nw) {
                nw = r.getKey();
                nwd = r.getValue();
            }
        }
        if(nwd == null) {
            if(impl.generatedTypes.containsKey(element))
                return Map.entry(c, impl.generatedTypes.get(element));
            else
                return null;
        }
        return Map.entry(nw+c, nwd);
    }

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

    static void extractFeature(VkXML.Feature feature, VkXML.Registry registry, VkXML.API api, VkXML.APIVERSION maxAPI, VkXML.Feature head) {
        if(!feature.api.contains(api))
            return;
        if(Integer.parseInt(feature.number.replaceAll("\\.", "")) > maxAPI.number)
            return;
        final var featureSet = feature.generate(registry, null, api);
        featureSet.head = head;
        try {
            extractVersion(featureSet, api, maxAPI);
        } catch (RuntimeException e) {
            throw new RuntimeException("Failed to extract " + feature + " ! ", e);
        }
    }
    static void extractFeature(String feature, VkXML.Registry registry, VkXML.API api, VkXML.APIVERSION maxAPI, VkXML.Feature head) {
        if(!registry.features.containsKey(feature)) {
            throw new IllegalStateException("Feature " + feature + " not found!");
        }
        final var f = registry.features.get(feature);
        if(!f.api.contains(api))
            return;
        if(Integer.parseInt(f.number.replaceAll("\\.", "")) > maxAPI.number)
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
    static void extractExtension(VkXML.FeatureSet featureSet, VkXML.API api) {
        final var extension = (VkXML.Extension) featureSet.feature;
        final var registry = featureSet.registry;
//        if(featureImpls.containsKey(extension.name))
//            return; //Already extracted
//        for(var d : extension.depends) { //No dependency resolving
//            if(!featureImpls.containsKey(d))
//                extractFeature(d, registry, api, maxAPI, featureSet.head);
//        }
//        Extractor3.api = api;
        var featureImpl = new featureImpl(extension, featureSet);
//        featureImpls.put(extension.name, featureImpl);
        final var featureName = getExtensionName(extension);
        final var featurePacket = packetBaseExtensions+".P"+featureName;
        final var featureFile = new ClassFile(packetBaseExtensions, featureName);
        final var featureMaximumVersion = featureSet.feature.depends.getMaximumVersion();
        final var featureMinimumVersion = featureSet.feature.depends.getMinimumVersion();
        featureFile.setPublicAPI(true);
        featureFile.setDocumentation(String.format("%s is an %s-Extension from %s (%s).\n%s%s%s%s (Number %s)\n", extension.name, extension.type, extension.author, extension.contact,
                extension.noFeatures?"NoFeatures\n":"",
                extension.depends.isEmpty()?"":"Depends on " + extension.depends+"\n",
                extension.deprecatedBy.isBlank()?"":"Deprecated by " + extension.deprecatedBy + "\n",
                extension.promotedTo.isBlank()?"":"Promoted to " + extension.promotedTo + "\n",
                extension.number
        ));
        final var postExtraction = new HashSet<Runnable>();
        final var featureCFile = new JavaClass<>(featureFile);
        for(final var v : VkXML.APIVERSION.values()) {
            featureCFile.getImports().add("static " + packetBase+"."+getFeatureName(v.name())+".*");
        }
        for(final var dependency : featureSet.feature.depends) {
            if(!dependency.startsWith("VK_VERSION_"))
                featureCFile.getImports().add(packetBaseExtensions+"."+getExtensionName(dependency)+".*");
        }

        IO.println("Generating EXTENSION " + extension.name + " " + extension.depends + " @ " + featureMaximumVersion);

//        final var directDependency = extension.depends.isEmpty() ? null :  extension.depends.getFirst();
//        final var directDependencyName = directDependency == null ? "" : getFeatureName(featureSet.registry.features.get(directDependency));
//        if(directDependency!=null){
//            featureFile.setDirectParent(new InterfaceFile(packetBase, directDependencyName), List.of());
//            if(!featureImpls.containsKey(directDependency))
//                throw new IllegalStateException("No feature implementation "  + directDependency);
//            featureImpl.parents.add(featureImpls.get(directDependency));
////            featureImpl.imports.add(i);
//            featureCFile.getImports().add(packetBase+".*");
////            featureImpl.imports.addAll(f.imports);
//        }
//        featureFile.addRecordField("VkCapabilitiesGlobal"+featureName, "capabilities", true).setExpression((wr, _)-> {
//            wr.write(String.format("new %s()", "VkCapabilitiesGlobal"+featureName));
//        });

//        for(var d : brothers) {
//            featureCFile.getImports().add("static "+packetBase+"."+getFeatureName(d)+".*");
//        }
        //Features (Extensions and Versions) contain commands and types (including enums!), types cannot be removed!

        //Static context provider
        final var provider = new JavaTypeGenerator.ContextInfoProvider() {
            @Override
            public allocationRequirements getSize(String name) {
                var e = featureSet.get(name);
                if(e == null) {
                    final var b = featureSet.registry.types.get(name); //Sometimes there is no link between types and extensions, so try globally
                    if(b instanceof VkXML.TypeHandle || b instanceof VkXML.TypeFuncPointer)
                        return new allocationRequirements(null, null, true);
                    if(b != null) {
                        var ad = b.resolveType(featureSet);
                        var s = featureSet.registry.types.get(ad);
                        if (s == null)
                            throw new IllegalStateException("Unknown type " + ad);
                        final var qual = getFullQualifier(ad);
                        return new allocationRequirements(qual+".SIZEOF_", qual+".ALIGNMENT__", false);
                    }
                    if(!name.equalsIgnoreCase("void"))
                        IO.println(String.format("Warning, unknown type %s in extension %s", name, extension.name));
                    return null;
                }
                //                throw new IllegalStateException("Object not found: " + a);
                if(e instanceof VkXML.Type t) {
                    if(t instanceof VkXML.TypeHandle || t instanceof VkXML.TypeFuncPointer)
                        return new allocationRequirements(null, null, true);
//                        return "ValueLayout.ADDRESS.byteSize()";
//                    return "org.lwjgl.vulkan."+name+".SIZEOF"; asdasd
//                    return name+".SIZEOF_";
                    final var qual = getFullQualifier(name);
                    return new allocationRequirements(qual+".SIZEOF_", qual+".ALIGNMENT__", false);
//                    asdasd TODO calculate sizeof
                }
                throw new IllegalStateException("Not expected: " + name);
            }
//            @Override
//            public String getMemberOffset(String struct, String offset) {
//                return struct+"."+offset.toUpperCase()+"_";
            ////                return "org.lwjgl.vulkan."+struct+"."+offset.toUpperCase();
//            }


            @Override
            public String resolveName(String a) {
                if(EXTERNAL_DEFINITIONS.containsKey(a))
                    return EXTERNAL_DEFINITIONS.get(a);
//                if(a.equalsIgnoreCase("VkPipelineCreateFlags2")) {
//                    IO.println("TYPE " + a); //VK_ARM_data_graph debugging VkPipelineCreateFlags2
//                    final var d = featureSet.get(a);
//                    IO.println(d);
//                    final var tet = featureSet.parents.stream().filter((ad)->ad.feature.name.equalsIgnoreCase("VK_KHR_maintenance5")).toList();
//                    if(!tet.isEmpty()) {
//                        for(final var da : tet.getFirst().elements.keySet())
//                            IO.println(da);
//                    }
//                }
                var e = featureSet.get(a);
                if(e != null) {
                    if (e instanceof VkXML.Type t) {
                        if(t instanceof VkXML.GenericHandle h) //Generic Handles (eg. VisualID) should be mapped to pointers
                            return "";
                        var ad = t.resolveType(featureSet);
                        if(ad.isBlank()) {
//                            IO.println(ad + " " + t);
                            return null;
                        }
                        var s = featureSet.registry.types.get(ad);
                        if (s == null)
                            throw new IllegalStateException("Unknown type '" + t + "'" + ad);
                        return ad;
                    }
                    return a;
                }
                final var b = featureSet.registry.types.get(a);  //Sometimes there is no link between types and extensions, so try globally
//                if(a.equals("char"))
//                    IO.println("hehe " + featureSet.get(a) + " " + featureSet.registry.types.get(a));
                if(b != null) {
                    if(b instanceof VkXML.GenericHandle) //Generic Handles (eg. VisualID) should be mapped to pointers. So only primitives should land here
                        return a;
                    var ad = b.resolveType(featureSet);
                    var s = featureSet.registry.types.get(ad);
                    if (s == null)
                        throw new IllegalStateException("Unknown type " + ad);
                    return ad;
                }
                return a;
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
                        public String fromJava(String java, boolean nullable) {
                            return super.fromJava(java, nullable)+"?1:0";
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

            @Override
            public String getFullQualifier(String classname) {
//                if(featureName.equals("VK_EXT_debug_utils")) {
//                    IO.println(classname + " " + featureMinimumVersion);
//                }
                var d = getFirstImplementation(featureImpls.get(maxAPI.name()), classname, VkXML.APIVERSION.VK_VERSION_1_0); //Set to VkXML.APIVERSION.VK_VERSION_1_0, which could allow invalid extension usage, but is currently not important to implement
                if(d == null)
                    d = getFirstImplementation(featureImpls.get(VkXML.APIVERSION.LATEST.name()), classname, VkXML.APIVERSION.VK_VERSION_1_0);
                if(d == null) //If is null, then maybe the classname refers to an extension-type!
//                    throw new IllegalStateException(String.format("Could not find latest implementation of %s starting from %s and beyond!", classname, featureMinimumVersion));
                    return packetBaseExtensions+"."+classname;
                return d.getAbsoluteName();
            }
            @Override
            public String resolveConstant(String a) {
                if(VkXML.isInt(a))
                    return a;
                //Depending on if there is an api constant defined in this featureSet
                if(featureSet.resolvedElements.get(a) instanceof VkXML.Enum<?> en)
                    if(en.parent() != null)
                        return featureName+"."+formatTypeName(en.parent().name)+"."+en.name();
                    else
                        return featureName+"."+en.name();
                final var d = getLatestImplementation(featureImpls.get(VkXML.APIVERSION.LATEST.name()), "API_Constants");
                return d.getAbsoluteName()+"."+a;
            }
        };

        final var featureState = new State(postExtraction, featureSet, files, featureFile, featureImpl, featureName, featurePacket, provider,
                null, null, featureName, true);
        //##########################################################################################################################################
        //Here begins the actual library parsing part
        //Depending on if it's a device or instance extension
        if(!(extension.type.contentEquals("instance") || extension.type.contentEquals("device")))
            throw new IllegalStateException(String.format("Extension %s has unknown type %s!", extension.name, extension.type));
        final boolean isInstanceExtension = extension.type.contentEquals("instance");

        final String type;
        if(isInstanceExtension) {
            type = "VkCapabilitiesInstance"+getFeatureName(featureMinimumVersion.name()); //TODO
            featureFile.getInterfaces().put(new InterfaceFile(packetBase, "InstanceExtension"), List.of(getFeatureName(featureMinimumVersion.name())));
        } else {
            type = "VkCapabilitiesDevice"+getFeatureName(featureMinimumVersion.name());
            featureFile.getInterfaces().put(new InterfaceFile(packetBase, "DeviceExtension"), List.of(getFeatureName(featureMinimumVersion.name())));
        }
        final var capabilities = featureFile.addRecordField(type, "capabilities", true);

        { //Constructor
            final var constr = featureFile.addConstructor((writer, data) -> {
                writer.write("this.capabilities = capabilities;");
            }, InterfaceFile.MEMBER.of(type, "capabilities"));
            constr.getModifiers().add("public");
        }

//        //Auto generated things
//        if(!featureImpl.feature.number.equals("1.0")) { //Not when it is not first version
//            generateNewDispatchableHandleVersion(featureState, (VkXML.TypeHandle) registry.types.get("VkInstance"), "VkInstance");
//            generateNewDispatchableHandleVersion(featureState, (VkXML.TypeHandle) registry.types.get("VkDevice"), "VkDevice");
//        }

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
                                boolean promotedToCore = extension.promotedTo.startsWith("VK_VERSION_");
                                String promotedToName = cmd.name();
//                                if(!promotedToCore) {
//                                    registry.extensions.get(extension.promotedTo).get
//                                    promotedToName = alias.getDest();
//                                }
                                //We assume that once commands get promoted to core, they will stay and not be promoted again.
                                boolean promotionSupport = !(name.equalsIgnoreCase(promotedToName) || extension.promotedTo.isBlank()); //If true, then this function may be aliased to continue support
                                final var capType = (isInstanceExtension ? "VkCapabilitiesInstance" : "VkCapabilitiesDevice" );
                                var f = extractCommand(name, featureState, cmd, deprecation, false, isStatic,
                                        featureFile, promotionSupport && promotedToCore ? promotedToName : null,
                                        "%s instanceof " + (capType+getFeatureName(extension.promotedTo)));
                                if(f == null)
                                    break;
                                featureFile.getFunctionDeclarations().add(f);
//                                if(promotionSupport) { //We assume commands cannot be promoted to a different capability type (eg from deviceExtension to instanceExtension)
//                                    var pf = new ClassFile.FUNCTION(name+"_pr", InterfaceFile.MEMBER.of("String"), (wr, _)->{
//                                        wr.println("return " + (promotedToCore?("%s instanceof " + (capType+getFeatureName(extension.promotedTo))):String.format("%s.extensions().contains(\"%s\")", "%s", extension.promotedTo)));
//                                    });
//                                    pf.getModifiers().add("static");
//                                    pf.getMembers().add(InterfaceFile.MEMBER.of(capType+"VK10", "capabilities"));
//                                    featureFile.getFunctionDeclarations().add(pf);
//                                }
                            }
                            case VkXML.Type en -> { //Any type
                                final var str = en.resolveType(featureSet);
                                if(name.equals(en.name())) { //Original type
                                    var d = extractType(featureState, en, deprecation, isRemoved, true);
                                    if (d == null)
                                        break;
                                    for (var prnt : parnt)
                                        if (prnt != null)
                                            d.getInterfaces().put(prnt, List.of());
                                    d.setPacket(packetBaseExtensions);
                                    d.setName(formatted_name);
                                    d.setStatic(false);
                                    if (featureImpl.generatedTypes.containsKey(formatted_name))
                                        throw new IllegalStateException("Element " + en.name() + " (Type) is already contained in this feature? " + featureFile.getName());
//                                    featureImpl.generatedTypes.put(formatted_name, d);
                                    final var ffl = new JavaClass<>(d);
                                    if(en instanceof VkXML.TypeHandle handle)
                                        ffl.getImports().add(featureState.contextInfoProvider.getFullQualifier(handle.parent()));
                                    ffl.getImports().add(packetBase+".*");
                                    files.add(ffl);
                                }
//                                else { //Some kind of alias
////                                    IO.println("ALIAS " + en + " " + str);
//                                    final var d = new InterfaceFile("", "");
//                                    d.setPacket(packetBaseExtensions);
//                                    d.setName(formatted_name);
//                                    d.setStatic(false);
//                                    d.setDirectParent(new InterfaceFile(null, formatTypeName(en.name())), List.of());
//                                    final var ffl = new JavaClass<>(d);
//                                    ffl.getImports().add("static " + packetBase+"."+getFeatureName(featureMaximumVersion.name())+".*");
//                                    ffl.getImports().add(packetBase+".*");
//                                    files.add(ffl);
//                                }
                            }
                            case VkXML.Enum<?> en -> { //Lone added enum value
                                if(en.parent() == null) { //Some enums that aren't part of any set
                                    var fld = extractEnumField(featureState, en);
//                                    if(en.name().equalsIgnoreCase("VK_LUID_SIZE_KHR"))
//                                    IO.println("Enum. " + en.name() + " ");
                                    if(fld == null)
                                        break;
                                    fld.setName(formatted_name);
                                    featureFile.getFields().add(fld);
                                    break;
                                }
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


        final StringBuilder switches = new StringBuilder();
        final var checkError = new ClassFile.FUNCTION("checkError", InterfaceFile.MEMBER.of("void"), (wr, _)->{
//            for(var parent : featureImpl.parents) {
//                wr.println(getFeatureName(parent.feature)+".checkError(code);");
//            }
            if(!switches.isEmpty()) {
                wr.println("switch (code) {");
                wr.push();
                wr.printMultiline(switches, "");
                wr.pop();
                wr.println('}');
            }
            wr.println(getFeatureName(featureMaximumVersion.name())+".checkError(code);");
        });
        checkError.getModifiers().add("public");
        checkError.getModifiers().add("static");
        checkError.getMembers().add(InterfaceFile.MEMBER.of("int", "code"));
        featureFile.getFunctionDeclarations().add(checkError);
        if(featureImpl.generatedTypes.containsKey("VkResult")) {
            final var vkResult = featureImpl.generatedTypes.get("VkResult");
            for(var field : vkResult.getFields()) {
                if(!field.getName().startsWith("VK_ERROR"))
                    continue;
                final var error = new ClassFile(packetBaseExtensions, field.getName());
                error.setDirectParent(new InterfaceFile(packetBase, "VulkanError"), List.of());
                error.addDocumentation(field.getDocumentation());
                files.add(new JavaClass<>(error));
                switches.append(String.format("case %s -> throw new %s();\n", field.expression.get(null), field.getName()));
            }
        }
        postExtraction.forEach(Runnable::run);
        featureFile.getSubClasses().addAll(featureImpl.generatedTypes.values());
//        { //Final verification
//            final var fieldname = formatExtensionName(extension.name);
//            if(featureFile.getField(fieldname) == null)
//               System.err.println("Warn, Extension " + extension.name + " does not have field name! " + fieldname);
//        }
        { //Name annotation for better runtime support
            String name = null;
            for(final var f : featureFile.getFields())
                if(f.getType().equals("String"))
                    if(f.getName().startsWith("VK_"))
                        name = f.getExpression().get(null);
            if(name == null)
                throw new IllegalStateException("No name found for extension " + extension.name+"!" + featureFile.getFields());
            featureFile.getAnnotations().put(new AnnotationFile(packetBase, "VulkanExtension"), Map.of("extensionName", name));

        }
        files.add(featureCFile);
    }





    //Should be called in order
    static void extractVersion(VkXML.FeatureSet featureSet, VkXML.API api, VkXML.APIVERSION maxAPI) {
        final var feature = (VkXML.Feature) featureSet.feature;
        final var registry = featureSet.registry;
        if(featureImpls.containsKey(feature.name))
            return; //Already extracted
        for(var d : feature.depends) {
            if(!featureImpls.containsKey(d))
                extractFeature(d, registry, api, maxAPI, featureSet.head);
        }
//        Extractor3.api = api;
        var featureImpl = new featureImpl(feature, featureSet);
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

        final var directDependency = feature.depends.isEmpty() ? null : feature.depends.collapse();
        final var directDependencyName = directDependency == null ? "" : getFeatureName(featureSet.registry.features.get(directDependency));
        if(directDependency!=null){
            featureFile.setDirectParent(new InterfaceFile(packetBase, directDependencyName), List.of());
            if(!featureImpls.containsKey(directDependency))
                throw new IllegalStateException("No feature implementation "  + directDependency + ". Dependencies: " + feature.depends);
            featureImpl.parents.add(featureImpls.get(directDependency));
//            featureImpl.imports.add(i);
            featureCFile.getImports().add(packetBase+".*");
//            featureImpl.imports.addAll(f.imports);
        }

//        for(var d : brothers) {
//            featureCFile.getImports().add("static "+packetBase+"."+getFeatureName(d)+".*");
//        }
        //Features (Extensions and Versions) contain commands and types (including enums!), types cannot be removed!

        //Static context provider
        final var provider = new JavaTypeGenerator.ContextInfoProvider() {
            @Override
            public allocationRequirements getSize(String name) {
                var e = featureSet.get(name);
                if(e == null)
                    return null;
                //                throw new IllegalStateException("Object not found: " + a);
                if(e instanceof VkXML.Type t) {
                    if(t instanceof VkXML.TypeHandle || t instanceof VkXML.TypeFuncPointer)
                        return new allocationRequirements(null, null, true);
//                        return "ValueLayout.ADDRESS.byteSize()";
//                    return "org.lwjgl.vulkan."+name+".SIZEOF";
                    return new allocationRequirements(name+".SIZEOF_", name+".ALIGNMENT__", false);
//                    return name+".SIZEOF_";
//                    asdasd TODO calculate sizeof
                }
                throw new IllegalStateException("Not expected: " + name);
            }
            //            @Override
//            public String getMemberOffset(String struct, String offset) {
//                return struct+"."+offset.toUpperCase()+"_";
            ////                return "org.lwjgl.vulkan."+struct+"."+offset.toUpperCase();
//            }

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
                        public String fromJava(String java, boolean nullable) {
                            return super.fromJava(java, nullable)+"?1:0";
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

        final var featureState = new State(postExtraction, featureSet, files, featureFile, featureImpl, featureName,
                featurePacket, provider, directDependency, directDependencyName, featureName, false);
        //##########################################################################################################################################
        //Here begins the actual library parsing part

        final ClassFile capabilities_global;
        final ClassFile capabilities_instance;
        final ClassFile capabilities_device;
        {
            annotation_removed = new AnnotationFile(packetBase, "Removed");
            files.add(new JavaClass<>(annotation_removed));

            annotation_deprecated = new AnnotationFile("java.lang", "Deprecated");
            annotation_nullable = new AnnotationFile("org.jspecify.annotations", "Nullable");

            interface_addressable = new InterfaceFile(packetBase, "Element");
//            class_NativeBuffer = new ClassFile(packetBase, CJavaType.);

            capabilities_instance = new ClassFile(packetBase, "VkCapabilitiesInstance"+featureName);
            if(directDependency != null)
                capabilities_instance.setDirectParent(new InterfaceFile(packetBase, "VkCapabilitiesInstance"+directDependencyName), List.of());
            {
                if(directDependency == null) {
                    capabilities_instance.addRecordField("MemorySegment", "address", true);
                    capabilities_instance.addRecordField("Set<String>", "extensions", true);
                }
                capabilities_instance.addConstructor((wr, _)->{
                    if(directDependency == null) {
                        wr.println("this.vkGetInstanceProcAddr_ = vkGetInstanceProcAddr;");
                        wr.println("this.address = address;");
                        wr.println("this.extensions = extensions;");
                    } else {
                        wr.println("super(vkGetInstanceProcAddr, address, extensions);");
                    }
                }, InterfaceFile.MEMBER.of("MethodHandle", "vkGetInstanceProcAddr"),
                        InterfaceFile.MEMBER.of("MemorySegment", "address"), InterfaceFile.MEMBER.of("Set<String>", "extensions"));
//                capabilities_instance.addPublicStaticField("Linker", "linker", false).setExpression((wr, _)->{
//                    wr.write("Linker.nativeLinker()");
//                });
//                capabilities_instance.addPublicStaticField("SymbolLookup", "lookup", false).setExpression((wr, _)->{
//                    wr.write("linker.defaultLookup()");
//                });

                final var lookup = new ClassFile.FUNCTION("lookup", InterfaceFile.MEMBER.of("MethodHandle"), (wr, _)-> {
                    wr.println("try(var arena = Arena.ofConfined()) {");
                    wr.push();
                    wr.println("final var segment = (MemorySegment) vkGetInstanceProcAddr_.invokeExact(address, arena.allocateFrom(name));");
                    wr.println("if(segment.address()==0) throw new IllegalStateException(String.format(\"Method %s not found! %s\", name, descriptor));");
                    wr.println("return Linker.nativeLinker().downcallHandle(segment, descriptor);");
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
            capabilities_device = new ClassFile(packetBase, "VkCapabilitiesDevice"+featureName);
            if(directDependency != null)
                capabilities_device.setDirectParent(new InterfaceFile(packetBase, "VkCapabilitiesDevice"+directDependencyName), List.of());
            {
                if(directDependency == null) {
                    capabilities_device.addRecordField("MemorySegment", "address", true);
                    capabilities_device.addRecordField("Set<String>", "extensions", true);
                }
                capabilities_device.addConstructor((wr, _) -> {
                    if(directDependency == null) {
                        wr.println("this.vkGetDeviceProcAddr_ = vkGetDeviceProcAddr;");
                        wr.println("this.address = address;");
                        wr.println("this.extensions = extensions;");
                    } else {
                        wr.println("super(vkGetDeviceProcAddr, address, extensions);");
                    }
                }, InterfaceFile.MEMBER.of("MethodHandle", "vkGetDeviceProcAddr"),
                        InterfaceFile.MEMBER.of("MemorySegment", "address"), InterfaceFile.MEMBER.of("Set<String>", "extensions"));
//                capabilities_device.addPublicStaticField("Linker", "linker", false).setExpression((wr, _)->{
//                    wr.write("Linker.nativeLinker()");
//                });
//                capabilities_device.addPublicStaticField("SymbolLookup", "lookup", false).setExpression((wr, _)->{
//                    wr.write("linker.defaultLookup()");
//                });
                final var lookup = new ClassFile.FUNCTION("lookup", InterfaceFile.MEMBER.of("MethodHandle"), (wr, _)-> {
                    wr.println("try(var arena = Arena.ofConfined()) {");
                    wr.push();
                    wr.println("final var segment = (MemorySegment) vkGetDeviceProcAddr_.invokeExact(address, arena.allocateFrom(name));");
                    wr.println("if(segment.address()==0) throw new IllegalStateException(String.format(\"Method %s not found! %s\", name, descriptor));");
                    wr.println("return Linker.nativeLinker().downcallHandle(segment, descriptor);");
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
            capabilities_global = new ClassFile(packetBase, "VkCapabilitiesGlobal"+featureName);
            if(directDependency != null)
                capabilities_global.setDirectParent(new InterfaceFile(packetBase, "VkCapabilitiesGlobal"+directDependencyName), List.of());
            {
                final var f = new ClassFile.FIELD("MethodHandle", "vkGetInstanceProcAddr_");
                f.setFinal(true);
                capabilities_global.addConstructor((wr, _) -> {
                    if(directDependency == null) {
                        wr.println("this.vkGetInstanceProcAddr_ = vkGetInstanceProcAddr;");
                    } else {
                        wr.println("super(vkGetInstanceProcAddr);");
                    }
                }).getMembers().add(InterfaceFile.MEMBER.of("MethodHandle", "vkGetInstanceProcAddr"));
                if(directDependency == null)
                    capabilities_global.getFields().add(f);
//                capabilities_global.addPublicStaticField("Linker", "linker", false).setExpression((wr, _)->{
//                    wr.write("Linker.nativeLinker()");
//                });
//                capabilities_global.addPublicStaticField("SymbolLookup", "lookup", false).setExpression((wr, _)->{
//                    wr.write("linker.defaultLookup()");
//                });
                final var lookup = new ClassFile.FUNCTION("lookup", InterfaceFile.MEMBER.of("MethodHandle"), (wr, _)-> {
                    wr.println("try(var arena = Arena.ofConfined()) {");
                    wr.push();
                    wr.println("final var segment = (MemorySegment) vkGetInstanceProcAddr_.invokeExact(MemorySegment.NULL, arena.allocateFrom(name));");
                    wr.println("if(segment.address()==0) throw new IllegalStateException(String.format(\"Method %s not found! %s\", name, descriptor));");
                    wr.println("return Linker.nativeLinker().downcallHandle(segment, descriptor);");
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

        final var capabilitiesField = featureFile.addRecordField(capabilities_global.getName(), "capabilities", true);

        //Auto generated things
        if(!((VkXML.Feature)featureImpl.feature).number.equals("1.0")) { //Not when it is first version
            generateNewDispatchableHandleVersion(featureState, (VkXML.TypeHandle) registry.types.get("VkInstance"), "VkInstance");
            generateNewDispatchableHandleVersion(featureState, (VkXML.TypeHandle) registry.types.get("VkDevice"), "VkDevice");
            featureFile.addConstructor((wr, _)->{
                wr.println("super(capabilities);");
                wr.println("this.capabilities = capabilities;");
            }, capabilitiesField);
        } else {
            featureFile.addConstructor((wr, _)->{
                wr.println("this.capabilities = capabilities;");
            }, capabilitiesField);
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
                                var f = extractCommand(formatted_name, featureState, cmd, deprecation, false, isStatic, capabilities, null, null);
                                if(f == null)
                                    break;
                                destination.getFunctionDeclarations().add(f);
                            }

                            case VkXML.Type en -> { //Any type
                                if(name.equals(en.name())) { //Original type
                                    var d = extractType(featureState, en, deprecation, isRemoved, false);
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
                                }
//                                else { //Some kind of alias
//                                    final var d = new InterfaceFile("", "");
//                                    d.setPacket(featureFile.getAbsoluteName());
//                                    d.setName(formatted_name);
//                                    d.setDirectParent(new InterfaceFile(featureFile.getAbsoluteName(), formatTypeName(en.name())), List.of());
//                                    featureImpl.generatedTypes.put(formatted_name, d);
//                                }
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
                if(!field.getName().startsWith("VK_ERROR"))
                    continue;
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
        final var parent_name = ((!handle.parent().isBlank())?formatTypeName(handle.parent()):featureState.featureFile.getName());
        final var parent = InterfaceFile.MEMBER.of(parent_name, "parent");
//        { //Old constructor
//            final var constr = new ClassFile.FUNCTION(formatted_handle_name, null, (wr, _)->{
////                                                    if(!handle.parent().isBlank())
//                    wr.println("super(address, parent);");
////                                                    else
////                                                        wr.println("super(address);");
//            });
//            constr.getMembers().add(InterfaceFile.MEMBER.of("MemorySegment", "address"));
////                                                if(!handle.parent().isBlank())
//            constr.getMembers().add(parent);
//            constr.getModifiers().add("public");
//            d.getFunctions().add(constr);
//        }
        //New constructor
        var latest = traceLatestSignificantParent(handle.name(), featureState.featureSet.registry, false);
        final var capabilities = ClassFile.FIELD.of("VkCapabilities"+latest.parent+featureState.featureName, "capabilities");
//                    var field = new ClassFile.FIELD("VKCapabilitiesDevice", "capabilities");
        if(!featureState.isStaticCapabilitiesName){//Constructor. Only for non-static capabilities, where capabilities are stored inside the parent!
            var addressG = new ClassFile.FUNCTION(d.getName(), null, (wr, _) -> {
//                wr.println("this.address = address;");
//                            if(parent != null)
//                wr.println("this.parent = parent;");
                if(handle.name().equals("VkDevice")) {
                    wr.println("super(address, parent, new "+capabilities.getType()+"(parent.capabilities().lookup(\"vkGetDeviceProcAddr\", FunctionDescriptor.of(ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS)), address, extensions));");
                } else if(handle.name().equals("VkInstance")) {
                    wr.println("super(address, parent, new "+capabilities.getType()+"(parent.capabilities().vkGetInstanceProcAddr_, address, extensions));"); //Just copy it.
                }else {
                    if(parent == null)
                        throw new IllegalStateException("Type " + handle.name() + " does not have a parent!");//Generally, only VkInstance does not have a parent!
                    wr.println(String.format("super(address, parent, (%s)parent."+"parent().".repeat(latest.depth)+"capabilities);", capabilities.getType()));
                }
            });
            addressG.getMembers().add(InterfaceFile.MEMBER.of("MemorySegment", "address"));
//                        if(parent != null)
            addressG.getMembers().add(parent);
            if(handle.name().equals("VkDevice")||handle.name().equals("VkInstance"))
                addressG.getMembers().add(new InterfaceFile.MEMBER("Set<String>", "extensions"));
            addressG.getModifiers().add("public");
            d.getFunctionDeclarations().add(addressG);
        }
        { //Pas-through Constructor
            var addressG = new ClassFile.FUNCTION(d.getName(), null, (wr, _) -> {
                wr.println("super(address, parent, capabilities);");
            });
            addressG.getMembers().add(InterfaceFile.MEMBER.of("MemorySegment", "address"));
            addressG.getMembers().add(parent);
            addressG.getMembers().add(capabilities);
            d.getFunctionDeclarations().add(addressG);
        }
        //----------------
//                                            final var objectParent = getLatestImplementation(featureImpl, parent.getType()); //Do not override
//                                            if(objectParent == null)
//                                                throw new IllegalStateException();
//                                            addStaticPointerSystem(d, parent, objectParent);
        featureState.postExtraction.add(() ->{ //Constructor function
            if(!(formatted_handle_name.equalsIgnoreCase("VkDevice")||formatted_handle_name.equalsIgnoreCase("VkInstance"))) {
                final var constr = new ClassFile.FUNCTION(formatted_handle_name, InterfaceFile.MEMBER.of(formatted_handle_name), (wr, _) -> {
                    wr.println(String.format("return new %s(mem, (%s) parent);", formatted_handle_name, parent.getType()));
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
            }
        });
        { //Descriptive String generator
            final var asString = new ClassFile.FUNCTION("asString", InterfaceFile.MEMBER.of("String"), (wr, _)->{
                wr.println("return Long.toHexString(address.address())"+(handle.name().equals("VkInstance") ? "" : "+\"(\"+parent.asString()+\")\"")+";");
            });
            asString.getModifiers().add("public");
            d.getFunctionDeclarations().add(asString);
        }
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

    static InterfaceFile extractType(State featureState, VkXML.Type type, String deprecation, boolean removed, boolean isStatic) {
        try {
            InterfaceFile file = new InterfaceFile("", formatTypeName(type.name()));
            if(deprecation != null || removed)
                file.getAnnotations().put(removed ? annotation_removed : annotation_deprecated, Map.of("since", deprecation == null ? "-" : '"'+deprecation+'"'));
            if(!type.api().contains(featureState.featureSet.api))
                return null;
//        decorateAPITag(file, type.api());
            InterfaceFile finalFile = file;
            InterfaceFile finalFile1 = file;
            switch (type) {
                case VkXML.TypeEnum en -> {
                    var e = featureState.featureSet.registry.enumSets.get(en.name());
                    for(final var d : e.values.values()) {
//                        final var d = de.get(featureState.featureSet().registry, featureState.featureSet.api);
//                        IO.println(d.getClass() + " " + d.getClass().getSuperclass() + " " + (d==de) + " " + d.name());
//                        IO.println(d.getClass().getMethod("get", VkXML.Registry.class, VkXML.API.class).getDeclaringClass().so);
                        var a = extractEnumField(featureState, (VkXML.Enum<?>) d);
                        if(!d.api().contains(featureState.featureSet.api))
                            continue;
//                    decorateAPITag(a, d.api());
                        file.getFields().add(a);
                    }
                }
                case VkXML.GenericHandle en -> {
                    file = null; //Do nothing, does not interest us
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
                            wr.println(String.format("final var mem = arena.allocate(%s, %s);", str.name+".SIZEOF_", str.name+".ALIGNMENT__"));
//                        wr.println(String.format("final %s res = ()->mem;", str.name));
//                        public interface VkStructureType{
//                            public static final int VK_STRUCTURE_TYPE_PIPELINE_VERTEX_INPUT_STATE_CREATE_INFO = 19;
//                        wr.println(String.format("res.sType(VkStructureType.%s);",
//                                "VK_STRUCTURE_TYPE_"+str.name.replaceFirst("^Vk", "")
//                                         .replaceAll("([a-z0-9])([A-Z])", "$1_$2")
//                                .toUpperCase()));
                            wr.println("return ()->mem;");
                        });
                        all.setDocumentation("Allocates a new " + en.name() + " from the given StructAllocator.");
                        all.getMembers().add(InterfaceFile.MEMBER.of("StructAllocator", "arena"));
                        all.getModifiers().add("public");
                        all.getModifiers().add("static");
                        file.getFunctionDeclarations().add(all);
                    }
                    {
                        final var all = new ClassFile.FUNCTION("allocateDirect", InterfaceFile.MEMBER.of("ElementBuffer<"+en.name()+">"), (wr, _)->{
                            wr.println(String.format("return ElementBuffer.allocateDirect(arena, count, %s, (mem)->(%s)()->mem);/*Alignment of 8*/", str.name+".SIZEOF_", en.name()));
                        });
                        all.setDocumentation("Allocates a new ElementBuffer of Element type " + en.name() + " from the given StructAllocator with a capacity of count.");
                        all.getMembers().add(InterfaceFile.MEMBER.of("StructAllocator", "arena"));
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
                            wr.println(String.format("final var mem = arena.allocate(%s, %s);", str.name+".SIZEOF_", str.name+".ALIGNMENT__"));
                            wr.println("return ()->mem;");
                        });
                        all.getMembers().add(InterfaceFile.MEMBER.of("StructAllocator", "arena"));
                        all.getModifiers().add("public");
                        all.getModifiers().add("static");
                        file.getFunctionDeclarations().add(all);
                    }
                    {
                        final var all = new ClassFile.FUNCTION("allocateDirect", InterfaceFile.MEMBER.of("ElementBuffer<"+en.name()+">"), (wr, _)->{
                            wr.println(String.format("return ElementBuffer.allocateDirect(arena, count, %s, (mem)->(%s)()->mem);/*Alignment of 8*/", str.name+".SIZEOF_", en.name()));
                        });
                        all.getMembers().add(InterfaceFile.MEMBER.of("StructAllocator", "arena"));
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
                    var cmm = extractCommand(en.name(), featureState, en.cmd().resolve(featureState.featureSet), deprecation, removed, true, null, null, null);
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
                            wr.write("return " + cmm.getReturnType().getJavaType().fromJava(methodInvokation, true));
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
                        wr.println(String.format("handle_ = MethodHandles.lookup().findVirtual(%s.class, \"%s\", %s).bindTo(this);", finalFile.getName(), acceptor.getName(), methodType));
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
                    if(en.type().equals("VK_DEFINE_HANDLE") && !featureState.isStaticCapabilitiesName) {
                        ClassFile file_ = new ClassFile(file.getPacket(), file.getName());
                        file_.getTypeParameters().addAll(file.getTypeParameters());
                        file_.setDirectParent(file.getDirectParent(), file.getDirectParentTypes());
                        file_.getInterfaces().putAll(file.getInterfaces());
                        file = file_;
                        final var address = file_.addRecordField("MemorySegment", "address", true);
                        parent = file_.addRecordField(en.parent().isBlank() ? featureState.featureFile.getName() : formatTypeName(en.parent()), "parent", true);
                        var latest = traceLatestSignificantParent(en.name(), featureState.featureSet.registry, false);
                        /*if(!featureState.isStaticCapabilitiesName) */{ //unnecessary, since in static mode all dispatchable handles can be considered non-dispatchable //Constructor - only for non-static handles, since their capabilities is stored inside the parent
                            final var capabilities = file_.addRecordField("VkCapabilities" + latest.parent + featureState.capabilitiesName, "capabilities", true);
//                    var field = new ClassFile.FIELD("VKCapabilitiesDevice", "capabilities");
                            {
                                var addressG = new ClassFile.FUNCTION(file.getName(), null, (wr, _) -> {
                                    wr.println("this.address = address;");
//                            if(parent != null)
                                    wr.println("this.parent = parent;");
                                    if (en.name().equals("VkDevice")) {
                                        wr.println("this.capabilities = new " + capabilities.getType() + "(parent.capabilities().lookup(\"vkGetDeviceProcAddr\", FunctionDescriptor.of(ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS)), this.address, extensions);");
                                    } else if (en.name().equals("VkInstance")) {
                                        wr.println("this.capabilities = new " + capabilities.getType() + "(parent.capabilities().vkGetInstanceProcAddr_, this.address, extensions);"); //Just copy it.
                                    } else {
                                        if (parent == null)
                                            throw new IllegalStateException("Type " + en.name() + " does not have a parent!");//Generally, only VkInstance does not have a parent!
                                        wr.println("this.capabilities = parent." + "parent.".repeat(latest.depth) + "capabilities();");
                                    }
                                });
                                addressG.getMembers().add(address);
//                        if(parent != null)
                                addressG.getMembers().add(parent);
                                if(en.name().equals("VkDevice")||en.name().equals("VkInstance"))
                                    addressG.getMembers().add(new InterfaceFile.MEMBER("Set<String>", "extensions"));
                                addressG.getModifiers().add("public");
                                file.getFunctionDeclarations().add(addressG);
                            }
                            { //Pas-through Constructor
                                var addressG = new ClassFile.FUNCTION(file_.getName(), null, (wr, _) -> {
                                    wr.println("this.address = address;");
                                    wr.println("this.parent = parent;");
                                    wr.println("this.capabilities = capabilities;");
                                });
                                addressG.getMembers().add(InterfaceFile.MEMBER.of("MemorySegment", "address"));
                                addressG.getMembers().add(parent);
                                addressG.getMembers().add(capabilities);
                                file.getFunctionDeclarations().add(addressG);
                            }
                        }
//                        else {
//                            { //Pas-through Constructor (without capabilities)
//                                var addressG = new ClassFile.FUNCTION(file_.getName(), null, (wr, _) -> {
//                                    wr.println("this.address = address;");
//                                    wr.println("this.parent = parent;");
//                                });
//                                addressG.getMembers().add(InterfaceFile.MEMBER.of("MemorySegment", "address"));
//                                addressG.getMembers().add(parent);
//                                file.getFunctionDeclarations().add(addressG);
//                            }
//                        }
                    } else { //Non-dispatchable handle
                        RecordFile file_ = new RecordFile(file.getPacket(), file.getName());
                        file_.getTypeParameters().addAll(file.getTypeParameters());
                        file_.setDirectParent(file.getDirectParent(), file.getDirectParentTypes());
                        file_.getInterfaces().putAll(file.getInterfaces());
                        file = file_;
                        file_.getFields().add(ClassFile.FIELD.of("MemorySegment", "address"));
                        if(!en.parent().isBlank()) {
                            parent = ClassFile.FIELD.of(featureState.contextInfoProvider.getFullQualifier(formatTypeName(en.parent())), "parent");
                            file_.getFields().add(parent);
                        } else parent = null;
                        { //Descriptive String generator
                            final var asString = new ClassFile.FUNCTION("asString", InterfaceFile.MEMBER.of("String"), (wr, _)->{
                                wr.println("return Long.toHexString(address.address())"+(parent == null ? "" : "+\"(\"+parent.asString()+\")\"")+";");
                            });
                            asString.getModifiers().add("public");
                            file_.getFunctionDeclarations().add(asString);
                        }
                    }
                    file.getInterfaces().put(interface_addressable, List.of(file.getName()));
                    if(!isStatic) {//Do not add dynamic constructor eg. for Extensions, since they have a  static-nature
                        featureState.postExtraction.add(() -> { //Constructor function
                            String nam = finalFile1.getName();
                            if(!(nam.equalsIgnoreCase("VkDevice")||nam.equalsIgnoreCase("VkInstance"))) {
                                final var constr = new ClassFile.FUNCTION(finalFile1.getName(), InterfaceFile.MEMBER.of(finalFile1.getName()), (wr, _) -> {
                                    assert parent != null;
                                    wr.println(String.format("return new %s(mem, (%s) parent);", nam, parent.getType()));
                                });
                                constr.getMembers().add(InterfaceFile.MEMBER.of("MemorySegment", "mem"));
                                constr.getMembers().add(InterfaceFile.MEMBER.of("Object", "parent"));
                                constr.getModifiers().add("protected");
                                final var res = traceLatestSignificantParent(nam, featureState.featureSet.registry, false);
                                final var tuha = res.getFileName(null);
                                if (tuha == null)
                                    featureState.featureFile.getFunctionDeclarations().add(constr);
                                else {
//                        if(!impl.generatedTypes.containsKey(tuha)) { //Blablabla -> possible values (VkInstance, VkDevice) are always generated in each version!
//
//                        }
                                    featureState.featureImpl.generatedTypes.get(tuha).getFunctionDeclarations().add(constr);
                                }
                            }
                        });
                    } else { //Is static
                        file.addDocumentation(String.format("Used by extensions. (%s)", en.type()));
                    }
                    file.addDocumentation(en.parent().isBlank() ? "Root object." : String.format("Child of %s", en.parent()));
                    if(parent == null)
                        throw new IllegalStateException();
                    addStaticPointerSystem(featureState, file, parent/*, featureState.isStaticCapabilitiesName ? featureState.featureName : null*/, featureState.isStaticCapabilitiesName);
                }
                default -> throw new IllegalStateException("Unexpected value: " + type);
            }
            if(file instanceof ClassFile)
                file.setStatic(true);
            if(file != null) {
                file.addDocumentation(String.format("@see <a href=\"https://docs.vulkan.org/refpages/latest/refpages/source/%s.html\">%s</a>\n", file.getName(), file.getName()));
                if(type.comment() != null)
                    if(!type.comment().isBlank())
                        file.addDocumentation(type.comment());
            }
            return file;
        } catch (Exception e) {
            throw new RuntimeException(String.format("Failed to extract Type %s", type), e);
        }
    }
    static void addStaticPointerSystem(State featureState,InterfaceFile d, InterfaceFile.MEMBER parent/*, String staticCapabilitiesContainer*/, boolean isStatic) {
        if(d.getName().equals("VkDevice") || d.getName().equals("VkInstance"))
            return; //Do not add
        { //PointerBuffer creator
            String nam = d.getName();
            var func = new ClassFile.FUNCTION("pointer", InterfaceFile.MEMBER.of(String.format("PointerBuffer<%s>", d.getName())), (wr, _)->{
                final var res = traceLatestSignificantParent(nam, featureState.featureSet.registry, true);
                if(!isStatic) {
                    wr.println(String.format("final var c_ = %s;", String.format("((%s)parent%s)", res.getFileName(featureState.featureFile.getName()),
                            ".parent".repeat(Math.max(res.depth, 0)))));
                    wr.println(String.format("return PointerBuffer.allocateDirect(arena, count, (mem) -> c_.%s(mem, %s)); //"+nam,
                            nam, parent.getName()));
                } else {
                    wr.println(String.format("return PointerBuffer.allocateDirect(arena, count, (mem) -> new %s(mem, %s)); //"+nam,
                            nam, parent.getName()));
                }
            });
            func.getModifiers().add("public");
            func.getModifiers().add("static");
            func.getMembers().add(InterfaceFile.MEMBER.of("StructAllocator", "arena"));
            func.getMembers().add(InterfaceFile.MEMBER.of("int", "count"));
            func.getMembers().add(parent);
//            if(staticCapabilitiesContainer != null)
//                func.getMembers().add(InterfaceFile.MEMBER.of(staticCapabilitiesContainer, "capabilities"));
            d.getFunctionDeclarations().add(func);
        }
        { //PointerBuffer creator
            var func = new ClassFile.FUNCTION("pointer", InterfaceFile.MEMBER.of(String.format("PointerBuffer<%s>", d.getName())), (wr, _)->{
//                if(staticCapabilitiesContainer == null)
                wr.println("return pointer(arena, 1, " + parent.getName() + ");");
//                else
//                    wr.println("return pointer(arena, 1, " + parent.getName() + ", capabilities);");
            });
            func.getModifiers().add("public");
            func.getModifiers().add("static");
            func.getMembers().add(InterfaceFile.MEMBER.of("StructAllocator", "arena"));
            func.getMembers().add(parent);
//            if(staticCapabilitiesContainer != null)
//                func.getMembers().add(InterfaceFile.MEMBER.of(staticCapabilitiesContainer, "capabilities"));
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
        final var structSizeExpression = new ArrayList<String>();
        final var structAlignmentExpression = new ArrayList<String>();
        String prev = null;
        String prevSize = null;
        HashMap<String, String> descriptiveStringElements = new HashMap<>();
        for(var d : members) {
            if(!d.api.contains(featureState.featureSet.api))
                continue;
            var name = d.name;
            if(name.equalsIgnoreCase("address")||name.equalsIgnoreCase("hashcode")||name.equalsIgnoreCase("asString")) //TODO add more as necessary
                name += "_";
            var r = CTypeParser.parse(d.text);
            final var t = JavaTypeGenerator.parse(r.type, featureState.contextInfoProvider, true);
            descriptiveStringElements.put(r.name, t.toDescriptiveString(name+"()"));
//            var t = analyzeType(d.text, featureState.contextInfoProvider);
            {
                final var memberSizef = new ClassFile.FIELD("int", d.name.toUpperCase()+"_");
                memberSizef.setFinal(true);
                memberSizef.setStatic(true);
                memberSizef.setInternal(false);
                var align = t.getByteAlignment();
                var size  = t.getByteSize();
                final var coll = Stream.of(prev, prevSize).filter(Objects::nonNull).collect(Collectors.joining("+"));
                memberSizef.setExpression((wr, _)->wr.print(String.format("Element.alignUp(%s, %s)", coll.isBlank()?"0":coll, align)
                        +String.format("/*sizeof: %s alignment: %s*/", size, align)));
                structAlignmentExpression.add(align);
                file.getFields().add(memberSizef);
                prev = memberSizef.getName();
                prevSize = size;
            }
            try {
                //Generate getter (and setter)
//                if(name.equals("pName"))
//                    IO.println("PNAME " + file.getName() + " " + t + " " + includeSetters + " " + t.isSettable());
                if (includeSetters && t.isSettable()) {
                    final var storeS = t.store("address()", /*featureState.contextInfoProvider.getMemberOffset(file.getName(), d.name)*/file.getName()+"."+d.name.toUpperCase()+"_", t.fromJava(d.name, d.optional));
                    var func = new InterfaceFile.FUNCTION_DECL(name, InterfaceFile.MEMBER.of(file.getName())) {
                        @Override
                        protected void writeBody(WhitespacedPrintWriter writer) {
                            writer.write("{"+"//"+t.toString() + " | " + r+"\n");
                            writer.push();
                            {
                                writer.println(storeS + ";");
                                writer.println("return this;");
                            }
                            writer.pop();
                            writer.println('}');
                        }
                    };
                    if (intoInterface)
                        func.getModifiers().add("default");
                    else
                        func.getModifiers().add("public");
//                IO.println(t + " " + d.text); //TODO when extracting Extensions, VkStructureType cannot be resolved. Dependency issue? Context-object thingy? Dependencies sadly have to be a bit scuffed
                    var m = InterfaceFile.MEMBER.of(t.getJavaType(), d.name);
                    func.getMembers().add(m);
                    func.setDocumentation(d.comment);
//                decorateAPITag(func, d.api);
                    file.getFunctionDeclarations().add(func);
                }
                var func = new InterfaceFile.FUNCTION_DECL(name, InterfaceFile.MEMBER.of(t.getJavaType())) {
                    @Override
                    protected void writeBody(WhitespacedPrintWriter writer) {
                        writer.write("{"+"//"+t.toString() + " | " + r+"\n");
                        writer.push();
                        {
                            final var nm = d.name + "_";
                            if (!t.isSettable()) writer.println("//Inlined Member");
                            if (t.toJava(nm).equals(nm))
                                writer.println("return " + t.toJava(t.get("address()", /*featureState.contextInfoProvider.getMemberOffset(file.getName(), d.name)*/file.getName()+"."+d.name.toUpperCase()+"_")) + ";");
                            else {
                                writer.println(String.format("final var %s = %s;", nm, t.get("address()", /*featureState.contextInfoProvider.getMemberOffset(file.getName(), d.name)*/file.getName()+"."+d.name.toUpperCase()+"_")));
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
                if(d.optional) func.getReturnType().getAnnotations().put(annotation_nullable, Map.of());
                file.getFunctionDeclarations().add(func);
            } catch (Exception e) {
                throw new RuntimeException(String.format("Failed to parse member %s!", d.text), e);
            }
        }
        { //Descriptive String generator
            final var asString = new ClassFile.FUNCTION("asString", InterfaceFile.MEMBER.of("String"), (wr, _)->{
                wr.println(String.format("return \"{\"+%s+\"}\";", descriptiveStringElements.entrySet().stream()
                        .map((entry)-> String.format("\"%s: \"+%s", entry.getKey(), entry.getValue()))
                        .collect(Collectors.joining("+\", \"+"))));
            });
            asString.getModifiers().add("default");
            file.getFunctionDeclarations().add(asString);
        }
        //Creating member offsets, alignments, ...
        {
            final var alignment = new ClassFile.FIELD("int", "ALIGNMENT__");
            alignment.setFinal(true);
            alignment.setStatic(true);
            alignment.setInternal(false);
            String expr = null;
            {//Remove duplicates
                Set<String> set = new HashSet<>(structAlignmentExpression);
                structAlignmentExpression.clear();
                structAlignmentExpression.addAll(set);
            }
            structAlignmentExpression.sort(Comparator.comparingInt((t)->{
                try {
                    Integer.parseInt(t);
                    return 0;
                } catch (NumberFormatException e) {
                    return t.hashCode();
                }
            }));
            for(final var al : structAlignmentExpression)
                if(expr == null)
                    expr = al;
                else {
                    try {
                        final var mx = Math.max(Integer.parseInt(expr), Integer.parseInt(al));
                        expr = Integer.toString(mx);
                    } catch (NumberFormatException e) {
                        expr = String.format("Math.max(%s, %s)", expr, al);
                    }
                }
            String finalExpr = expr;
            alignment.setExpression((wr, _)->wr.print(finalExpr));
            file.getFields().addFirst(alignment);
            final var sizeof = new ClassFile.FIELD("int", "SIZEOF_");
            sizeof.setFinal(true);
            sizeof.setStatic(true);
            sizeof.setInternal(false);
            if(prev == null)
                throw new IllegalStateException(); //THere has to always be at least one member
            String finalPrev1 = prev;
            String finalPrevSize = prevSize;
            sizeof.setExpression((wr, _)->wr.print(String.format("Element.alignUp(%s, ALIGNMENT__);", finalPrevSize +'+'+ finalPrev1)));
            file.getFields().add(sizeof);
        }

    }

    static ClassFile.FIELD extractEnumField(State featureState, VkXML.Enum<?> en) { //Can accept aliases, so feature set is passed
        var f = new ClassFile.FIELD("int", en.name());
//        IO.println(en);
        en = en.resolve(featureState.featureSet); //En should never be an alias from there on
//        IO.println("----");
        f.setStatic(true);
        f.setFinal(true);
        if(!en.api().contains(featureState.featureSet.api))
            return null;
//        decorateAPITag(f, en.api());
        if(en.name().equalsIgnoreCase("VK_CULL_MODE_NONE"))
            System.err.println(en);
        switch (en) {
            case VkXML.enumEnum e -> {
                f.setExpression((wr, _)->{
                    wr.write(Integer.toString(e.value()));
                });
            }
            case VkXML.enumBitmask e -> {
                f.setExpression((wr, _)->{
                    wr.write((e.longBits()?(1L << e.bitpos())+"L":Integer.toString((1 << e.bitpos()))));
                });
                if(e.longBits())
                    f.setType("long");
            }
            case VkXML.enumConstants e -> {
                f.setType(JavaTypeGenerator.parseToJavaPrimitive(e.valueType()));
                if(f.getType() == null)
                    f.setType(JavaTypeGenerator.bestMatchJavaPrimitive(e.value()));
                f.setExpression((wr, _)->{
                    wr.write(toJavaValue(e.value(), featureState.featureSet().registry, f.getType()));
                });
            }
            default -> throw new IllegalStateException("Unexpected value: " + en);
        }
        if(en.comment() != null)
            if(!en.comment().isBlank())
                f.addDocumentation(en.comment());
        return f;
    }

    static ClassFile.FUNCTION extractCommand(String name, State featureState, final VkXML.CommandImpl impl, String deprecation, boolean removed, boolean isStatic, ClassFile VkCapabilities, String aliasName, String aliasCondition) {
        try {
            ClassFile.FUNCTION fnc;
            final var cReturnType = CTypeParser.parse(impl.proto.text).type;
            final JavaTypeGenerator.JavaType returnType = JavaTypeGenerator.parse(cReturnType, featureState.contextInfoProvider, false);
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
                        .filter((param)->param.api.contains(selAPI))
                        .map(((d)->JavaTypeGenerator.parse(CTypeParser.parse(d.text).type, featureState.contextInfoProvider, true).toRawMember(d.name).setFinal(d.optional)))
                        .toList();
                final var cast_capabilities = VkCapabilities != null ? String.format("((%s)capabilities)", VkCapabilities.getName()) : "capabilities";
                final var listt = new ArrayList<>(rawMembers.stream().map((d) -> String.format("(%s) (%s)", d.getJavaType().getRawType(), d.getJavaType().fromJava(d.getName(), d.isFinal()))).toList());
                fnc = new ClassFile.FUNCTION(name, rmem, (wr, _)->{
                    final String nam = ((VkCapabilities != null ? (!VkCapabilities.getName().startsWith("VkCapabilities") ? "this." : cast_capabilities+".") : "")) + handl.getName();
                    wr.println(String.format("if(%s==null) {", nam));
                    wr.push();
                    wr.println(String.format("%s = capabilities.lookup(%s, %s);", nam,
                            aliasName == null ? ('"'+name+'"') : (String.format("%s ? \"%s\" : \"%s\"", aliasCondition.formatted("capabilities"), aliasName, name)),
                            getFunctionDescriptor(rawMembers, returnType.toRawMember(""))));
                    wr.pop();
                    wr.println("}");
                    if(!isStatic)
                        listt.set(0, "(MemorySegment) address()");
                    String invoke = String.format("%s.invokeExact(%s)", nam, String.join(", ", listt));
                    wr.println("try {");
                    wr.push();
                    if(!returnType.isVoid()) {
                        if(hasOnlyOneReturn) { //Special case, where only one valid (non-error) return is possible.
                            wr.println(String.format("final var return_ = (int) %s;", invoke));
                            wr.println("if(return_<0) {checkError(return_); throw new VulkanError(return_);}");
                        } else {
                            if (finaljavaReturnType.toJava("a").equalsIgnoreCase("a") && !hasErrorCodes)
                                wr.println(String.format("return (%s) %s;", finaljavaReturnType.getRawType(), invoke));
                            else {
                                wr.println(String.format("final var return_ = (%s) %s;", finaljavaReturnType.getRawType(), invoke));
                                if (hasErrorCodes) {
                                    wr.println("if(return_<0) {checkError(return_); throw new VulkanError(return_);}");
                                }
                                wr.println(String.format("return %s;", finaljavaReturnType.toJava("return_")));
                            }
                        }
                    } else {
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
                if(!parameter.api.contains(selAPI))
                    continue;
                JavaTypeGenerator.JavaType parameterType = JavaTypeGenerator.parse(CTypeParser.parse(parameter.text).type, featureState.contextInfoProvider, true);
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
//            final var vkResult = getLatestImplementation(featureState.featureImpl, "VkResult");
//            assert vkResult != null;
                StringBuilder docbuilder = new StringBuilder();
                if(impl.conditionalrendering)
                    docbuilder.append("Conditional rendering").append('\n');
                if(!impl.cmdbufferlevel.isEmpty())
                    docbuilder.append("Cmdbuffer levels: ").append(impl.cmdbufferlevel).append('\n');
                if(!finaljavaReturnType.isVoid()) {
                    if (!impl.successCodes.isEmpty()) {
//                    List<String> otherSuccess = new ArrayList<>();
                        docbuilder.append("@return ");
                        for(var c : impl.successCodes) {
                            docbuilder.append(c).append(" \n");
//                        if(vkResult.getFieldRec(c) != null)
//                            docbuilder.append(String.format("{@link VkResult#%s} ", c));
//                        else
//                            otherSuccess.add(c);
                        }
//                    if(!otherSuccess.isEmpty())
//                        docbuilder.append(" or any of ").append(otherSuccess).append(", <a href=\"https://docs.vulkan.org/refpages/latest/refpages/source/VkResult.html\">see</a>\n");
                    }else
                        docbuilder.append("@return ").append(cReturnType.toString()).append("\n");
                }
//            List<String> otherErrors = new ArrayList<>();
                impl.errorCodes.forEach((e)->{
                    docbuilder.append("@throws VulkanError ").append(e).append('\n');
//                if(vkResult.getFieldRec(e) != null)
//                    docbuilder.append("@throws ").append(e).append(String.format(" ->{@value VkResult#%s}", e)).append('\n');
//                else otherErrors.add(e);
                });
//            if(!otherErrors.isEmpty())
//                docbuilder.append("@throws ").append("VulkanError ").append(String.join(", ", otherErrors))
//                        .append(", <a href=\"https://docs.vulkan.org/refpages/latest/refpages/source/VkResult.html\">see</a>\n");
                docbuilder.append("@see <a href=\"https://docs.vulkan.org/refpages/latest/refpages/source/VkResult.html\">VkResult</a>\n");
                docbuilder.append(String.format("@see <a href=\"https://docs.vulkan.org/refpages/latest/refpages/source/%s.html\">%s</a>\n", fnc.getName(), fnc.getName()));
                fnc.setDocumentation(docbuilder.toString());
            });
            return fnc;
        } catch (Exception e) {
            throw new RuntimeException(String.format("Failed to extract Command %s!", impl), e);
        }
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
        {
            final var f = new ClassFile.FUNCTION("get", InterfaceFile.MEMBER.of("Formats"), (wr, _)->{
                wr.println("return switch (value) {");
                wr.push();
                registry.formats.forEach((name, _)->{
                    if(latestFormatEnum.getFieldRec(name) == null)
                        return;
                    wr.println(String.format("case %s->%s;", "VK14.VkFormat."+name, name));
                });
                wr.println("default->null;");
                wr.pop();
                wr.println("};");
            });
            f.getMembers().add(InterfaceFile.MEMBER.of("int", "value"));
            formats.getFunctions().add(f);
            f.addDocumentation("Returns the format enum for the given value, or null if not present.");
        }
        formats.addDocumentation("The Formats enum contains information for most formats known to vulkan.");
        return formats;
    }

//    public static final CJavaType VK_BOOL = new CJavaType("boolean", "%1$s!=0", "%1$s?1:0", "%1$s.set(ValueLayout.JAVA_INT, %2$s, %3$s)", "%1$s.get(ValueLayout.JAVA_INT, %2$s)");

//    static JavaTypeGenerator.JavaType analyzeType(String type, JavaTypeGenerator.ContextInfoProvider provider) {
//        type = type.replaceAll("struct ", "");
//        var r = CTypeParser.parse(type);
//        return JavaTypeGenerator.parse(r.type, provider, true);
//    }

//    static void decorateAPITag(Documented d, EnumSet<VkXML.API> api) {
//        if(api == VkXML.API_ALL)
//            return;
//        api.forEach((a)->{
//            if(a != Extractor3.api)
//                return;
//            d.getAnnotations().put(annotations_api.get(a), Map.of());
//        });
//    }

    static String formatExtensionName(String name) {
        StringBuilder sb = new StringBuilder();
        boolean n = Character.isAlphabetic(name.charAt(0));
        for(int i = 0; i < name.length(); i++) {
            char c = name.charAt(i);
            if(Character.isAlphabetic(c) != n && c != '_') {
                n = !n;
                sb.append("_");
            }
            sb.append(Character.toUpperCase(c));
        }
        sb.append("_EXTENSION_NAME");
        return sb.toString();
    }

    static String formatTypeName(String name) {
        name = name.replaceAll("\\s+", "_");
        return name;
    }

    static String toJavaValue(String value, VkXML.Registry registry, String type) {
        if(type.equalsIgnoreCase("String"))
            return value;
        value = value.toUpperCase().replaceAll("U", "").replaceAll("LL", "L");
//        if(type.equalsIgnoreCase("long"))
//            value+="L";
        return value;
    }


    static String getFeatureName(VkXML.FeatureSetProvider feature) {
        return getFeatureName(feature.name);
    }
    static String getFeatureName(String feature) {
        return feature.replaceAll("_|VERSION", "");
    }
    static String getExtensionName(VkXML.FeatureSetProvider feature) {
        return getExtensionName(feature.name);
    }
    static String getExtensionName(String feature) {
        return feature;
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
