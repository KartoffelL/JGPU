package io.github.kartoffell.vulkangen;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import org.w3c.dom.Element;
import org.xml.sax.SAXException;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.*;
import java.util.function.BiConsumer;
import java.util.function.BinaryOperator;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class VkXML extends Tools{

    public static String VULKAN_API_SPEC = "https://raw.githubusercontent.com/KhronosGroup/Vulkan-Docs/refs/heads/main/xml/vk.xml";
//    static void main() throws IOException {
//        new VkXML();
//    }

    private final Registry registry;
    public VkXML() throws IOException {
        File f = new File("./vk.xml");
        if(!f.exists()) {
            f.createNewFile();
            try(var fos = new FileOutputStream(f); var dstr = new URI(VULKAN_API_SPEC).toURL().openStream()) {
                dstr.transferTo(fos);
            } catch (URISyntaxException e) {
                throw new RuntimeException(e);
            }
            IO.println("Downloaded spec from " + VULKAN_API_SPEC);
        }
        { //Extracting and converting to java source files
            var fac = DocumentBuilderFactory.newInstance();
            fac.setIgnoringComments(true);
            fac.setCoalescing(true);
            DocumentBuilder db = null;
            try(var fis = new FileInputStream(f)) {
                db = fac.newDocumentBuilder();
                var document = db.parse(fis);
                document.getDocumentElement().normalize();
                registry = extract(document.getDocumentElement());
            } catch (ParserConfigurationException | SAXException e) {
                throw new RuntimeException(e);
            }
        }

    }

    public record apiName(String name, API api) {}

    public static class Registry {
        public HashMap<String, Feature> features;
        public Map<String, Format> formats;
        public Map<apiName, Command> commands;
        public Map<String, Type> types;
        public Map<String, FeatureSetElement> looseEnums;
        public Map<String, Enum<?>> enums;
        public Map<String, Enums> enumSets;
        public Map<String, SpirVCapability> spirVCapabilies;
        public Map<String, SpirVExtension> spirVExtensions;
        public Map<String, Extension> extensions;

//        public Map<String, Object> vulkanObjects = new HashMap<>();

        @Override
        public String toString() {
            return String.format("[Registry: %s formats %s commands %s types %s enums %s spirVCapabilies %s spirVExtensions]",
                    formats.size(), commands.size(), types.size(), enums.size(), spirVCapabilies.size(), spirVExtensions.size());
        }
        public Stream<Feature> getFeatures(API api, int version) {
            return features.values().stream().filter((a)->{
                int v = parseFeatureNumber(a.number);
                return v == version && a.api.contains(api);
            });
        }
        public Feature getHeadFeature(final API api, int version) {
            final var l =  features.values().stream().filter((a)->{
                int v = parseFeatureNumber(a.number);
                return v == version && a.api.contains(api) && !a.internal;
            }).toList();
            if(l.size() != 1)
                throw new IllegalStateException("Non-1 found heads! " + l + " " + api + " " + version);
            return l.getFirst();
        }

    }

    public interface nameable {
        String name();
        String comment();
    }

    public interface resolvable<T extends nameable> extends nameable{
        T resolve(FeatureSet set);
    }

    public interface Command extends resolvable<CommandImpl>{
        class CommandAlias implements Command {
            private final String dest;
            private final String name;
            private final EnumSet<API> api;
            private String comment;
            public CommandAlias(String dest, String name, EnumSet<API> api, String comment) {
                this.dest = dest;
                this.name = name;
                this.api = api;
                this.comment = comment;
            }

            @Override
            public String name() {
                return name;
            }

            public String getDest() {
                return dest;
            }

            @Override
            public String comment() {
                return comment;
            }

            @Override
            public EnumSet<API> api() {
                return api;
            }

            @Override
            public CommandImpl resolve(FeatureSet set) {
                final var key = new FeatureSet.Key(dest, Type.class);
                if(set.elements.containsKey(key))
                    return ((Command)set.elements.get(key).get(set.registry, set.api)).resolve(set);
                final var nam = new apiName(dest, set.api);
                if(set.registry.commands.containsKey(nam))
                    return set.registry.commands.get(nam).resolve(set);
                throw new IllegalStateException(String.format("Alias %s could not resolve %s!", name, dest));
            }
        }
        CommandImpl resolve(FeatureSet registry);
        String name();
        EnumSet<API> api();
    }

    public static class CommandImpl implements Command{

        public static class Proto {
            public String type, name, text;

            public Proto(String type, String name, String text) {
                this.type = type;
                this.name = name;
                this.text = text;
            }

            @Override
            public String toString() {
                return type + " " + name;
            }
        }
        public static class Param {
            public String type, name, text;
            public boolean optional;
            public final EnumSet<API> api;

            public Param(String type, String name, String text, EnumSet<API> api) {
                this.type = type;
                this.name = name;
                this.text = text;
                this.api = api;
            }

            @Override
            public String toString() {
                return text;
            }
        }
        public String comment;
        public Proto proto;
        public List<Param> params;
        public List<String> successCodes;
        public List<String> errorCodes;
        public boolean conditionalrendering = false;
        public String renderpass;
        public String videocoding; //Similar to renderpass
        public List<String> cmdbufferlevel;
        public List<String> queues;
        public String tasks;
        public final EnumSet<API> api;

        public CommandImpl(Proto proto, List<Param> params, EnumSet<API> api) {
            this.proto = proto;
            this.params = params;
            this.api = api;
        }
        @Override
        public CommandImpl resolve(FeatureSet registry) {
            return this;
        }

        @Override
        public String name() {
            return proto.name;
        }

        @Override
        public String comment() {
            return comment;
        }

        @Override
        public EnumSet<API> api() {
            return api;
        }

        @Override
        public String toString() {
            return proto.toString()+"("+params.toString()+"); "+successCodes+"/"+errorCodes;
        }
    }


    public static class Struct {
        public static class Member extends CommandImpl.Param {
            String comment;
            public Member(String type, String name, String text, EnumSet<API> api) {
                super(type, name, text, api);
            }
        }
        public List<Member> members;
        public String name;
        public boolean returnedOnly = false;
        public boolean requiredlimittype = false;
    }

    public interface Type extends resolvable<Type>{
        String name();
        String category();
        default Type resolve(FeatureSet set) {
            return this;
        };
        default String resolveType(FeatureSet set) {
            return name();
        }
        EnumSet<API> api();
        class TypeAlias implements Type{
            private final String dest;
            private final String name;
            private final String category;
            private final EnumSet<API> api;
            private final String comment;
            public TypeAlias(String dest, String name, String category, EnumSet<API> api, String comment) {
                this.dest = dest;
                this.name = name;
                this.category = category;
                this.api = api;
                this.comment = comment;
            }

            @Override
            public String name() {
                return name;
            }

            @Override
            public String comment() {
                return comment;
            }

            @Override
            public String category() {
                return category;
            }

            @Override
            public Type resolve(FeatureSet set) {
                final var key = new FeatureSet.Key(dest, Type.class);
                if(!set.containsElement(key)) {
                    final var a = set.registry.types.get(dest);
                    if(a != null)
                        return a;
                    throw new IllegalStateException(String.format("Alias %s could not resolve %s!", name, dest));
                }
                return ((Type)set.getElement(key).get(set.registry, set.api)).resolve(set);
            }

            @Override
            public String resolveType(FeatureSet set) {
                return resolve(set).resolveType(set);
            }

            @Override
            public EnumSet<API> api() {
                return api;
            }
        }
    }
    public interface TypedType extends Type {
        String type();
        @Override
        default String resolveType(FeatureSet set) {
            final var tt = type();
            if(set.get(tt) instanceof Type t)
                return t.resolveType(set);
            if(set.registry.types.get(tt) instanceof Type t) //Look also globally
                return t.resolveType(set);
            return tt;
        }
    }

    public record TypeBitmask (String name, String type, String category, String require, EnumSet<API> api, String comment) implements TypedType{}
    public record TypeEnum (String name, String category, EnumSet<API> api, String comment) implements TypedType{
        @Override
        public String type() {
            return "uint32_t";
        }
    }
    public record TypeStruct (String name, String category, Struct struct, EnumSet<API> api, String comment) implements Type{}
    public record TypeUnion (String name, String category, Struct struct, EnumSet<API> api, String comment) implements Type{}
    public record TypeFuncPointer (String name, String category, Command cmd, EnumSet<API> api, String comment) implements Type{}
    public record TypeHandle (String name, String type, String category, String require, EnumSet<API> api, String parent, String comment) implements Type{}
    public record TypeBaseType (String name, String type, String category, EnumSet<API> api, String comment) implements TypedType{}
    public record GenericHandle (String name, String category, EnumSet<API> api, String comment) implements Type{}



    public static class Enums {
        Map<String, Enum<?>> values; //Just initialisation values, should not be used
        public String name, type, comment;
    }

    public interface Enum<T> extends resolvable<Enum<T>>, Comparable<T> {
        String name();
        String type();
        Enum<T> resolve(FeatureSet set);
        Enums parent();
        EnumSet<API> api();
        class EnumAlias<Object> implements Enum<Object>{
            private final String dest, destEnum;
            private final String name;
            private final String type;
            private final Enums parent;
            private final EnumSet<API> api;
            private final String comment;
            public EnumAlias(String dest, String destEnum, String name, String type, Enums parent, EnumSet<API> api, String comment) {
                this.dest = dest;
                this.destEnum = destEnum;
                this.parent = parent;
                this.name = name;
                this.type = type;
                this.api = api;
                this.comment = comment;
                if(dest.equalsIgnoreCase(name))
                    throw new IllegalStateException();
            }

            @Override
            public String name() {
                return name;
            }

            @Override
            public String comment() {
                return comment;
            }

            @Override
            public String type() {
                return type;
            }

            @Override
            public Enums parent() {
                return parent;
            }

            @Override
            public EnumSet<API> api() {
                return api;
            }

            @Override
            @SuppressWarnings("unchecked")
            public Enum<Object> resolve(FeatureSet set) { //May be either located in an enum set or as a lone extend enum
                final var ky = new FeatureSet.Key(dest, Enum.class);
//                final var st = new FeatureSet.Key(destEnum, Type.class);
                var a = set.getElement(ky);
//                var b = set.getElement(st);
                var c = set.registry.looseEnums.get(dest); //Last option; Sometimes, references to non-dependencies are made
                var d = set.registry.enumSets.get("API Constants").values.get(dest); //Vulkan hardcoded constants - not an enumerated type, part of the header boilerplate
//                if(name.equalsIgnoreCase("VK_LUID_SIZE_KHR")) {
//                    IO.println(name);
//                    IO.println("TETETETEA " + dest + " " + a + " " + c + " " + ky);
//                    final var dte = (Enum<Object>) a.get(set.registry, set.api);
//                    IO.println(dte);
//                }
                if(a != null) {
//                    IO.println(name + " " + dest);
                    return ((Enum<Object>) a.get(set.registry, set.api)).resolve(set);
                }
                if(destEnum != null) {
                    var add = set.registry.enumSets.get(destEnum).values;
                    if (add.containsKey(dest)) {
                        return ((Enum<Object>) add.get(dest)).resolve(set);
                    }
                }
                if(c != null)
                    return ((Enum<Object>) c.get(set.registry, set.api)).resolve(set);
                if(d != null)
                    return ((Enum<Object>) d).resolve(set);
                throw new IllegalStateException(String.format("Could not find destination enum for alias %s->(%s)%s", name, destEnum, dest));
//                if(!set.registry.enumSets.containsKey(destEnum))
//                    throw new IllegalStateException(String.format("Could not find destination enum set %s for alias %s->%s", destEnum, name, dest));
////                    throw new IllegalStateException(String.format("Alias %s could not resolve %s!", name, dest));
//                if(!set.registry.enumSets.get(destEnum).values.containsKey(dest))
//                    throw new IllegalStateException(String.format("No Destination type for alias (%s) %s->%s found", destEnum, name, dest));
////                    throw new IllegalStateException(String.format("Alias %s->%s is not instanceof Enum! Got %s", name, dest, set.elements.get(dest)));
//                return set.registry.enumSets.get(destEnum).values.get(dest);
            }

            @Override
            public int compareTo(java.lang.@NonNull Object o) {
                return 0;
            }
        }
    }

    public record enumEnum(String name, String type, int value, Enums parent, EnumSet<API> api, String comment) implements Enum<enumEnum> {public Enum<enumEnum> resolve(FeatureSet set) {return this;}

        @Override
        public int compareTo(enumEnum o) {
            return o.value-this.value;
        }
    }

    public record enumBitmask(String name, String type, int bitpos, boolean longBits, Enums parent, EnumSet<API> api, String comment) implements Enum<enumBitmask>  {public Enum<enumBitmask> resolve(FeatureSet set) {return this;}

        @Override
        public int compareTo(enumBitmask o) {
            return o.bitpos-this.bitpos;
        }
    }

    public record enumConstants(String name, String type, String valueType, String value, Enums parent, EnumSet<API> api, String comment) implements Enum<enumConstants>  {public Enum<enumConstants> resolve(FeatureSet set) {
//        if(name.equalsIgnoreCase("VK_LUID_SIZE"))
//            IO.println("tetatata " + name + " " + this);
        return this;}

        public enumConstants {
            if(value.isBlank())
                throw new IllegalStateException("Failed to init " + name);
        }

        @Override
        public int compareTo(enumConstants o) {
            return value.compareTo(o.value);
        }
    }

    public static class Format {
        public static class Component {
            public static final int BITS_COMPRESSED = -1;
            String name;
            int bits;
            String numericFormat;
            //"BOOL" - boolean integer values where 0 is false, and non-zero is true.
//
//"SFIXED5" - signed fractional integer values that get converted to floating-point in the range [-1024,1023.96875]
//
//"SFLOAT" - signed floating-point numbers
//
//"SINT" - signed integer values in the range [-2n-1,2n-1-1]
//
//"SNORM" - signed normalized values in the range [-1,1]
//
//"SRGB" - R, G, and B components are unsigned normalized values that represent values using sRGB nonlinear encoding, while the A component (if one exists) is a regular unsigned normalized value
//
//"SSCALED" - signed integer values that get converted to floating-point in the range [-2n-1,2n-1-1]
//
//"UFLOAT" - unsigned floating-point numbers (used by packed, shared exponent, and some compressed formats)
//
//"UINT" - unsigned integer values in the range [0,2n-1]
//
//"UNORM" - unsigned normalized values in the range [0,1]
//
//"USCALED" - unsigned integer values that get converted to floating-point in the range [0,2n-1]
            int planeIndex;
        }
        public static class Plane {
            int index, widthDivisor, heightDivisor;
            String compatible;
        }
        public static class Spirvimageformat {
            String name;
        }
        public String name;
        public String clazz;
        public int blockSize;
        public int texelsPerBlock;
        public int blockExtentX = 1, blockExtentY=1, blockExtentZ=1;
        public int packed;
        public String compressed;
        String chroma; //One of "420", "422", or "444"

        public List<Component> components;
        public List<Plane> planes;
        public List<Spirvimageformat> spirvimageformats;

        public Format(String name) {
            this.name = name;
        }
    }

    public static class SpirVExtension {
        public String name;
        public List<requirement> requirements;
    }

    public static class SpirVCapability {
        public String name;
        public List<requirement> requirements;
    }

    public record requirement(String name, RequirementType type){
        enum RequirementType {
            EXTENSION,
            VERSION
        }
    }

    public static abstract class FeatureSetProvider {
        List<FeatureSetModification> modifications;
        public Dependency depends;
        public String name;
        private FeatureSet set;
        private final List<String> originatedDependencies = new ArrayList<>(); //Dependencies included in this
        public FeatureSetProvider(String name) {
            this.name = name;
            originatedDependencies.add(name);
        }
        public FeatureSet generate(Registry registry, Map<String, FeatureSet> dependencyTree, API api) {
            if(set != null)
                return set;
            if(dependencyTree == null)
                dependencyTree = new HashMap<>();
//            IO.println("Generating " + name);
            dependencyTree.put(name, null);
            HashMap<String, FeatureSet> h = new HashMap<>();
            final var parents = new ArrayList<>(Collections.singleton(depends));
            for(final var w : modifications)
                if(w instanceof featureRequire r)
                    parents.add(r.depends);
            for(var w : parents)
                for(var d : w) {
                    if (!dependencyTree.containsKey(d)) {
                        var depn = resolveDepenency(d, registry);
                        if (depn != null) {
                            //                        throw new IllegalStateException("Dependency '" + d + "' not found for generating " + name + "!");
                            final var f = depn.generate(registry, dependencyTree, api);
                            if (f == null)
                                throw new IllegalStateException();
                            h.put(d, f);
                        } else {
                            IO.println(String.format("Warning, dependency %s not resolved! (%s)", d, name));
                        }
                    }
                }
//            if(dependencyTree.containsKey(name)) //Recursive dependencies may happen (eg. two things depend on each other)
//                throw new IllegalStateException("Feature " + name + " depends on itself!");

            dependencyTree.putAll(h);
            for(var d : depends) { //Fill in already generated dependencies
                if(dependencyTree.get(d) != null) {
                    h.put(d, dependencyTree.get(d));
                }
            }
            FeatureSet set = new FeatureSet(h.values());
            dependencyTree.put(name, set);
            set.feature = this;
            set.registry = registry;
            set.api = api;

            modifications.sort((a, b)->{
                int aa = a instanceof featureRequire ? 1 : 0;
                int bb = b instanceof featureRequire ? 1 : 0;
                return bb-aa;
            });
            for(var mod : modifications) {
                mod.apply(set, registry);
            }

            set.elements.forEach((a, b)->{
                if(set.resolvedElements.containsKey(a.name))
                    throw new IllegalStateException("Element " + a.name + " Is present two times!");
                if(b == null) {
                    set.resolvedElements.put(a.name, null);
                    return;
                }
                var d = b.get(registry, api);
                if(d instanceof resolvable<?> r)
                    d = r.resolve(set);
                if(d == null) //It is technically concerning behaviour, but sometimes an element cannot be resolved.
                    return;
                set.resolvedElements.put(a.name, d); //Register under alias name
                set.availableElements.put(a.name, d); //Register under alias name
                set.availableElements.put(d.name(), d); //Register under real name
            });
            this.set = set;
            return set;
        }
        //        public boolean hasSimpleDependencies(Registry registry) {
//            return true;
//        }
        protected abstract FeatureSetProvider resolveDepenency(String name, Registry registry);

        public void add(FeatureSetProvider feature) {
            this.modifications.addAll(feature.modifications);
            set = null;
            originatedDependencies.addAll(feature.originatedDependencies); //Merge
            this.depends.add(feature.depends);
            this.depends.resolve(originatedDependencies);
//            IO.println("ADDING " + feature.originatedDependencies + " to " + name + ", now "  + depends);
        }
        public void trySubstituteDependencies(FeatureSetProvider other) {
            if(other == this)
                return;
//            List<String> nw = new ArrayList<>(depends);
//            boolean a = nw.removeAll(other.originatedDependencies);
//            boolean b = nw.removeAll(other.depends);
//            if(!nw.contains(other.name) && (a||b))
//                nw.add(other.name);
//            depends = Collections.unmodifiableList(nw);
            final var a = new ArrayList<>(other.originatedDependencies);
            a.add(other.name);
            final boolean changed = this.depends.resolve(a);
            if(changed)
                this.depends.add(new Dependency.FeatureNode(other.name));
        }
        public List<Dependency> getRequireDependencies() {
            final var d = new ArrayList<Dependency>();
            for(final var w : modifications)
                if(w instanceof featureRequire r)
                    d.add(r.depends);
            return d;
        }
        //positive when this is parent, negative otherwise, 0 if they are not related
//        public int getParentLevel(FeatureSetProvider other, Registry reg) {
//            var a = searchParnt(other, reg, 1);
//            var b = other.searchParnt(this, reg, 1);
//            IO.println(name  + "  -> " + other.name + " "  + a+ " " + b);
//            if( a != -1 && b != -1)
//                throw new IllegalStateException("Both given and this are parents of each other! " + a + " " + b);
//            if(a == -1 && b == -1)
//                return 0;
//            if( a != -1)
//                return a;
//            return -b;
//        }
//        private int searchParnt(FeatureSetProvider toFind, Registry reg, int levl) {
//            for(var d : depends) {
//                var r = resolveDepenency(d, reg);
//                if(r.name.equals(toFind.name))
//                    return levl;
//            }
//            for(var d : depends) {
//                var r = resolveDepenency(d, reg);
//                var rs = r.searchParnt(toFind, reg, levl+1);
//                if(rs != -1)
//                    return rs;
//            }
//            return -1;
//        }
    }

    //dependencies + modifications = featureSet
    public static class Feature extends FeatureSetProvider{
        public boolean internal;
        public String number;
        public String comment;
        public EnumSet<API> api;

        public Feature(String name) {
            super(name);
        }

        @Override
        protected FeatureSetProvider resolveDepenency(String name, Registry registry) {
            return registry.features.get(name);
        }

        @Override
        public String toString() {
            return "["+name+"]";
        }
    }

    public static class Extension extends FeatureSetProvider{
        public int number;
        public String type;
        public String author, contact;
        boolean noFeatures;
        String deprecatedBy;
        String platform;
        String promotedTo;
        public EnumSet<API> api;

        public Extension(String name) {
            super(name);
        }

        @Override
        protected FeatureSetProvider resolveDepenency(String name, Registry registry) {
            if(registry.features.containsKey(name))
                return registry.features.get(name);
            return registry.extensions.get(name);
        }

//        @Override
//        public boolean hasSimpleDependencies(Registry registry) {
//            for (String depend : depends) {
//                if(depend.contains("(")||depend.contains(","))
//                    return false;
//                if(!resolveDepenency(depend, registry).hasSimpleDependencies(registry))
//                    return false;
//            }
//            return true;
//        }
    }


    //command, type, enum, feature
    public static class FeatureSet {
        API api;
        FeatureSetProvider feature;
        Registry registry;
        Collection<FeatureSet> parents;
        Feature head;
        public FeatureSet(Collection<FeatureSet> parents) {
            if(parents == null)
                throw new IllegalStateException();
            this.parents = parents;
            if(hasParent(this))
                throw new IllegalStateException("FeatureSet parents itself!! ");
        }
        public boolean hasParent(FeatureSet set) {
            if(parents.contains(set))
                return true;
            for (FeatureSet parent : parents) {
                if(parent.hasParent(set))
                    return true;
            }
            return false;
        }
        public record Key(String name, Class<?> clazz) {}
        Map<Key, FeatureSetElement> elements = new HashMap<>();
        Map<String, Object> resolvedElements = new HashMap<>();
        Map<String, Object> availableElements = new HashMap<>();
        HashMap<String, String> deprecations = new HashMap<>();

        FeatureSet getOrigin(String element) {
            var d = getOrigin_(this, element, 0);
            if( d == null)
                return null;
            return d.getValue();
        }

        static Map.Entry<Integer, FeatureSet> getOrigin_(FeatureSet impl, String element, int c) {
            if(impl.resolvedElements.containsKey(element))
                return Map.entry(c, impl);
            int nw = Integer.MAX_VALUE;
            FeatureSet nwd = null;
            for(var d : impl.parents) {
                var r = getOrigin_(d, element, c+1);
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

//        public FeatureSet getOrigin(String name) {
//            if(resolvedElements.containsKey(name))
//                return this;
//            for (FeatureSet parent : parents) {
//                var d = parent.getOrigin(name);
//                if(d != null)
//                    return d;
//            }
//            return null;
//        }

        public Object getPrevious(String name) {
            for (FeatureSet parent : parents) {
                final var d = parent.get(name);
                if(d != null)
                    return d;
            }
            return null;
        }
        public Object get(String name) {
            if(availableElements.containsKey(name))
                return availableElements.get(name);
            return getPrevious(name);
        }
        public void forEach(BiConsumer<String, Object> consumer) {
            resolvedElements.forEach(consumer);
            for (FeatureSet parent : parents) {
                parent.forEach(consumer);
            }
        }
        public boolean contains(String name) {
            return get(name)!=null; //May have been removed
        }

        public FeatureSetElement getPreviousElement(String name, Class<?> clazz) {
            return getPreviousElement(new Key(name, clazz));
        }
        public FeatureSetElement getElement(String name, Class<?> clazz) {
            return getElement(new Key(name, clazz));
        }
        public FeatureSetElement getPreviousElement(Key name) {
            for (FeatureSet parent : parents) {
                final var d = parent.getElement(name);
                if(d != null)
                    return d;
            }
            return null;
        }
        public FeatureSetElement getElement(Key name) {
//            IO.println(elements + " " + name +" " + elements.containsKey(name));
            if(elements.containsKey(name))
                return elements.get(name);
            return getPreviousElement(name);
        }
        public void forEachElement(BiConsumer<Key, FeatureSetElement> consumer) {
            elements.forEach(consumer);
            for (FeatureSet parent : parents) {
                parent.forEachElement(consumer);
            }
        }
        public boolean containsElement(Key name) {
            return getElement(name)!=null; //May have been removed
        }


        public String getDeprecation(String name) {
            if(deprecations.containsKey(name))
                return deprecations.get(name);
            for (FeatureSet parent : parents) {
                var d = parent.getDeprecation(name);
                if(d != null)
                    return d;
            }
            return null;
        }


        @Override
        public String toString() {
            return String.format("[Set %s %s elements + (%s)]", feature.name, elements.size(), parents.toString());
        }
    }

    public interface FeatureSetElement extends nameable{
        default nameable get(Registry registry, API api) {
            return this;
        }
        String name();
    }

    public interface FeatureSetModification {
        void apply(FeatureSet set, Registry registry);
    }

    public static class featureRequire implements FeatureSetModification{

        public abstract static class namedAddition implements FeatureSetElement {
            protected final String name;

            public namedAddition(String name) {
                this.name = name;
            }

            @Override
            public abstract nameable get(Registry registry, API api);

            @Override
            public String name() {
                return name;
            }
        }
        List<FeatureSetElement> enums, commands, types;
        String comment;
        Dependency depends;

        public featureRequire(List<FeatureSetElement> enums, List<FeatureSetElement> commands, List<FeatureSetElement> types, String comment, Dependency depends) {
            this.enums = enums;
            this.commands = commands;
            this.types = types;
            this.comment = comment;
            this.depends = depends;
        }

        @Override
        public void apply(FeatureSet set, Registry registry) {
            for (var a : enums) {
                set.elements.put(new FeatureSet.Key(a.name(), Enum.class), a);
            }
            for (var a : commands) {
                set.elements.put(new FeatureSet.Key(a.name(), Command.class), a);
            }
            for (var a : types) {
                set.elements.put(new FeatureSet.Key(a.name(), Type.class), a);
            }
        }
    }

    public static class featureDeprecate implements FeatureSetModification{
        public record namedDeprecation(String name, String supersededby) {}
        List<namedDeprecation> enums, commands, types;
        String comment, explanationlink;

        public featureDeprecate(List<namedDeprecation> enums, List<namedDeprecation> commands, List<namedDeprecation> types, String comment, String explanationlink) {
            this.enums = enums;
            this.commands = commands;
            this.types = types;
            this.comment = comment;
            this.explanationlink = explanationlink;
        }

        @Override
        public void apply(FeatureSet set, Registry registry) { //Things may be deprecated that are not in the base version (eg. extension structs)
            for (var a : enums) {
                set.deprecations.put(a.name, explanationlink+":"+a.supersededby);
            }
            for (var a : commands) {
                set.deprecations.put(a.name, explanationlink+":"+a.supersededby);
            }
            for (var a : types) {
                set.deprecations.put(a.name, explanationlink+":"+a.supersededby);
            }
        }
    }
    public static class featureRemove implements FeatureSetModification{
        public record namedRemove(String name) {}
        String comment, reasonlink;
        List<namedRemove> enums, commands, types;

        public featureRemove(String comment, String reasonlink, List<namedRemove> enums, List<namedRemove> commands, List<namedRemove> types) {
            this.comment = comment;
            this.reasonlink = reasonlink;
            this.enums = enums;
            this.commands = commands;
            this.types = types;
        }

        @Override
        public void apply(FeatureSet set, Registry registry) {
            for (var a : enums) {
                set.deprecations.put(a.name, reasonlink);
                set.elements.put(new FeatureSet.Key(a.name(), Enums.class), null);
            }
            for (var a : commands) {
                set.deprecations.put(a.name, reasonlink);
                set.elements.put(new FeatureSet.Key(a.name(), Command.class), null);
            }
            for (var a : types) {
                set.deprecations.put(a.name, reasonlink);
                set.elements.put(new FeatureSet.Key(a.name(), Type.class), null);
            }
        }
    }

    public static class Dependency implements Iterable<String> {



        public sealed interface Node permits FeatureNode, AndNode, OrNode {}

        public record FeatureNode(String name) implements Node {
            @Override
            public String toString() {
                return String.format("%s", name);
            }
        }

        public record AndNode(List<Node> children) implements Node {
            @Override
            public String toString() {
                return String.format("(%s)", children.stream().map(Object::toString).collect(Collectors.joining(" and ")));
            }
        }

        public record OrNode(List<Node> children) implements Node {
            @Override
            public String toString() {
                return String.format("(%s)", children.stream().map(Object::toString).collect(Collectors.joining(" or ")));
            }
        }

        static Dependency parse(String s) {
            if(s.isBlank())
                return Dependency.empty();
            return new Dependency(new Dependency(s).parseOr());
        }

        public static Dependency empty() {
            return new Dependency((Node) null);
        }

        private final String s;
        private int pos;

        private @Nullable Node node;

        private Dependency(String input) { //eg (VK_KHR_spirv_1_4,VK_VERSION_1_2)+VK_KHR_acceleration_structure
            this.s = input;
        }

        private Dependency(Node node) { //eg (VK_KHR_spirv_1_4,VK_VERSION_1_2)+VK_KHR_acceleration_structure
            this.node = node;
            this.s = null;
        }

        public boolean isEmpty() {
            return node == null;
        }

        public String collapse() {
            if(node instanceof FeatureNode(String name))
                return name;
            throw new IllegalStateException("Dependency is not a single direct node! Got " + toString());
        }
        public @NonNull APIVERSION getMaximumVersion() {
            if(node == null)
                return APIVERSION.VK_VERSION_1_0;
            return getMaximumVersion_(node);
        }
        private @NonNull APIVERSION getMaximumVersion_(Node node) {
            return switch (node) {
                case AndNode n -> n.children.stream().map(this::getMaximumVersion_)
                        .reduce(APIVERSION.VK_VERSION_1_0, BinaryOperator.maxBy(Comparator.comparingInt(APIVERSION::ordinal)));
                case FeatureNode n ->  n.name.startsWith("VK_VERSION_") ? APIVERSION.valueOf(n.name) : APIVERSION.VK_VERSION_1_0;
                case OrNode n -> {
                    final var a = n.children.stream().map(this::getMaximumVersion_).toList();
//                    if(a.isEmpty())
//                        yield APIVERSION.VK_VERSION_1_0;
                    yield a.stream().reduce(APIVERSION.VK_VERSION_1_0, BinaryOperator.maxBy(Comparator.comparingInt(APIVERSION::ordinal)));
                }
            };
        }
        public @NonNull APIVERSION getMinimumVersion() {
            if(node == null)
                return APIVERSION.VK_VERSION_1_0;
            return getMinimumVersion_(node);
        }
        private @NonNull APIVERSION getMinimumVersion_(Node node) {
            return switch (node) {
                case AndNode n -> n.children.stream().map(this::getMinimumVersion_)
                        .reduce(APIVERSION.VK_VERSION_1_0, BinaryOperator.maxBy(Comparator.comparingInt(APIVERSION::ordinal)));
                case FeatureNode n ->  n.name.startsWith("VK_VERSION_") ? APIVERSION.valueOf(n.name) : APIVERSION.VK_VERSION_1_0;
                case OrNode n -> {
                    final var a = n.children.stream().map(this::getMinimumVersion_).toList();
                    if(a.isEmpty())
                        yield APIVERSION.VK_VERSION_1_0;
                    yield a.stream().reduce(APIVERSION.LATEST, BinaryOperator.minBy(Comparator.comparingInt(APIVERSION::ordinal)));
                }
            };
        }

        public void toList(List<String> consumer) {
            if(node == null)
                return;
            forEach_(consumer, node);
        }
        private void forEach_(List<String> consumer, Node node) {
            switch (node) {
                case AndNode n -> n.children.forEach((nn)->forEach_(consumer, nn));
                case FeatureNode n -> consumer.add(n.name);
                case OrNode n -> n.children.forEach((nn)->forEach_(consumer, nn));
            };
        }

        @Override
        public Iterator<String> iterator() {
            final var nodeList = new ArrayList<String>();
            toList(nodeList);
            return nodeList.iterator();
        }

        public boolean resolve(Collection<String> trueDependencies) {
            if(node == null) //Nothing to resolve
                return false;
            boolean[] b = new boolean[1];
            this.node = resolve_(trueDependencies, node, b);
            return b[0];
        }
        private Node resolve_(Collection<String> trueDependencies, Node node, boolean[] b) {
            return switch (node) {
                case AndNode n -> {
                    final var nw = n.children.stream().map((nn)->resolve_(trueDependencies, nn, b))
                            .filter(Objects::nonNull).toList();
                    if(nw.isEmpty())
                        yield null;
                    if(nw.size() == 1)
                        yield nw.getFirst();
                    yield new AndNode(nw);
                }
                case OrNode n -> {
                    final var nw = n.children.stream().map((nn)->resolve_(trueDependencies, nn, b))
                            .filter(Objects::nonNull).toList();
                    if(nw.isEmpty())
                        yield null;
                    if(nw.size() == 1)
                        yield nw.getFirst();
                    yield new OrNode(nw);
                }
                case FeatureNode n -> {
                    if(trueDependencies.contains(n.name)) {
                        b[0] = true;
                        yield null;
                    }
                    yield n;
                }
            };
        }

        public void add(Dependency depends) {
            add(depends.node);
        }
        public void add(Node depends) {
            final var nd = new ArrayList<Node>(2);
            if(this.node != null)
                nd.add(this.node);
            if(depends != null)
                nd.add(depends);
            if(nd.isEmpty()) {
            }
            else if(nd.size() == 1)
                this.node = nd.getFirst();
            else
                this.node = new AndNode(nd);
        }

        public @Nullable Node getNode() {
            return node;
        }

        private Node parseOr() {
            List<Node> nodes = new ArrayList<>();
            nodes.add(parseAnd());

            while (peek(',')) {
                pos++;
                nodes.add(parseAnd());
            }

            return nodes.size() == 1 ? nodes.get(0) : new OrNode(nodes);
        }

        private Node parseAnd() {
            List<Node> nodes = new ArrayList<>();
            nodes.add(parsePrimary());

            while (peek('+')) {
                pos++;
                nodes.add(parsePrimary());
            }

            return nodes.size() == 1 ? nodes.get(0) : new AndNode(nodes);
        }

        private Node parsePrimary() {
            if (peek('(')) {
                pos++;
                Node node = parseOr();

                if (!peek(')'))
                    throw new IllegalStateException("Expected ')'! "  + s);

                pos++;
                return node;
            }

            int start = pos;

            while (pos < s.length()) {
                char c = s.charAt(pos);

                if (Character.isLetterOrDigit(c) || c == '_')
                    pos++;
                else
                    break;
            }

            if (start == pos)
                throw new IllegalStateException("Expected identifier! " + s);

            return new FeatureNode(s.substring(start, pos));
        }

        private boolean peek(char c) {
            return pos < s.length() && s.charAt(pos) == c;
        }

        @Override
        public String toString() {
            return node == null ? "[empty Dependency]" : String.format("[Dependency %s]", node.toString());
        }
    }

    public enum API {
        DISABLED,
        VULKAN,
        VULKANBASE,
        VULKANSC;
    }
    public static final EnumSet<API> API_ALL = EnumSet.allOf(API.class);
    public enum APIVERSION {
        VK_VERSION_1_0(10),
        VK_VERSION_1_1(11),
        VK_VERSION_1_2(12),
        VK_VERSION_1_3(13),
        VK_VERSION_1_4(14);
        public static APIVERSION LATEST = VK_VERSION_1_4;
        final int number;
        APIVERSION(int n) {
            this.number = n;
        }
    }

    public Registry getRegistry() {
        return registry;
    }


    /**
     *  Extracts all types, enums, formats, commands, spirvextensions, spirvcapabilities and features.
     *  Currently Extensions and videocodecs are not supported.
     *  (platforms, tags, extensions, sync and videocodecs are not parsed)
     * @param registry the registry
     */
    protected Registry extract(Element registry) { //TODO types, enums, formats, commands, (spirvextensions, spirvcapabilities) -> extensions/feature
//        IO.println("Parsing Vk Registry...");
//        IO.println("Extracting enums...");
        final var eEnums = new HashMap<String, Enum<?>>();
        final var eEnumSets = new HashMap<String, Enums>();
        forEveryChildElement(registry, (enums)->{
            final var e = extractEnums(enums);
            for(final var d : e.values.keySet())
                if(eEnums.containsKey(d))
                    throw new IllegalStateException("Already present enum value: " + d);
            if(eEnumSets.containsKey(e.name))
                throw new IllegalStateException("Already present enum set: " + e.name);
            eEnums.putAll(e.values);
            eEnumSets.put(e.name, e);
        }, "enums");
//        IO.println("Extracting formats...");
        final var eFormats = extractFormats(traverse(registry, "formats"));
//        IO.println("Extracting commands...");
        final var eCommands = extractCommands(traverse(registry, "commands"));
//        IO.println("Extracting types...");
        final var eTypes = extractTypes(traverse(registry, "types")); //Some types may have command alias!
//        IO.println("Extracting spirV extensions...");
        final var eSpirVExtensions = extractSpirVExtensions(traverse(registry, "spirvextensions"));
//        IO.println("Extracting spirV capabilities...");
        final var eSpirVCapabilities = extractSpirVCapabilities(traverse(registry, "spirvcapabilities"));

        final var eExtensions = extractExtensions(traverse(registry, "extensions"));

        //...
        //Generating features -> tree graph of dependencies -> each node references/edits (eg deprecation) some function
        //Versions are linear
        final var eFeatures = new HashMap<String, Feature>();
        forEveryChildElement(registry, (feature)->{
            final var feat = extractFeature(feature);
            eFeatures.put(feat.name, feat);
        }, "feature");

        final var eLooseEnums = new HashMap<String, FeatureSetElement>();

        { //There is exactly one type that may be added by an extension/feature: enums.
            for(final var f : eFeatures.values())
                for(final var mod : f.modifications)
                    if(mod instanceof featureRequire require)
                        for(final var en : require.enums)
                            eLooseEnums.put(en.name(), en);
            for(final var f : eExtensions.values())
                for(final var mod : f.modifications)
                    if(mod instanceof featureRequire require)
                        for(final var en : require.enums)
                            eLooseEnums.put(en.name(), en);
        }

        final Registry res = new Registry();
        res.types = eTypes;
        res.looseEnums = eLooseEnums;
        res.enums = eEnums;
        res.enumSets = eEnumSets;
        res.commands = eCommands;
        res.formats = eFormats;
        res.spirVCapabilies = eSpirVCapabilities;
        res.spirVExtensions = eSpirVExtensions;
        res.features = eFeatures;
        res.extensions = eExtensions;
        return res;
    }


    protected Map<String, Extension> extractExtensions(Element extensions) {
        Map<String, Extension> res = new HashMap<>();
        forEveryChildElement(extensions, (wr)->{
            final var name = requireAttr(wr, "name");
            final var number = parseInt(requireAttr(wr, "number"));
            final var type = wr.getAttribute("type");
            //Extensions have special semantics on dependencies
            final var depends = Dependency.parse(wr.getAttribute("depends")); //May be something more complex,like (VK_KHR_spirv_1_4,VK_VERSION_1_2)+VK_KHR_acceleration_structure
            final var author = wr.getAttribute("author");
            final var contact = wr.getAttribute("contact");
            final var noFeatures = wr.hasAttribute("nofeatures") && Boolean.parseBoolean(wr.getAttribute("nofeatures"));
            final var deprecatedby = wr.getAttribute("deprecatedby");
            final var platform = wr.getAttribute("platform");
            final var promotedTo = wr.getAttribute("promotedto");
            List<FeatureSetModification> modifications = new ArrayList<>();
            parseModifications(wr, modifications, number);
            final Extension ext = new Extension(name);
            ext.name = name;
            ext.number = number;
            ext.type = type;
            ext.depends = depends;
            ext.author = author;
            ext.contact = contact;
            ext.noFeatures = noFeatures;
            ext.deprecatedBy = deprecatedby;
            ext.platform = platform;
            ext.modifications = modifications;
            ext.promotedTo = promotedTo;
            ext.api = parseAPI(wr.getAttribute("supported"));
            res.put(name, ext);
        }, "extension");
        return res;
    }


//    public static List<Object> parseExtensionDependencies(String e) {
//        StringBuilder sb = new StringBuilder();
//        List<Object> current = new ArrayList<>();
//        List<List<Object>> stack = new ArrayList<>();
//        stack.add(current);
//        for(int i = 0; i < e.length(); i++) {
//            char c = e.charAt(i);
//            if(c=='(') {
//                var old = current;
//                current =  new ArrayList<>();
//                old.add(current);
//                stack.add(current);
//            } else if(c==')') {
//                current.add(sb.toString());
//                sb.setLength(0);
//                current = stack.removeLast();
//            } else if(c=='+'||c==',') {
//                current.add(sb.toString());
//                sb.setLength(0);
//            }
//            else sb.append(c);
//        }
//        current.add(sb.toString());
//        sb.setLength(0);
//        if(stack.size() != 1)
//            throw new IllegalStateException("Stack mismatch for input '" + e + "'!");
//        IO.println(e);
//        IO.println(stack.getFirst());
//        List<List<String>> posibilities = new ArrayList<>();
//        parseExtensionDependencies_collect(current, posibilities, List.of());
//        return posibilities;
//    }


    protected Feature extractFeature(Element feature) {
        final var res = new Feature(feature.getAttribute("name"));
        res.api = parseAPI(feature);
        res.internal = feature.getAttribute("apitype").equalsIgnoreCase("internal");
//        res.name = feature.getAttribute("name");
        res.number = feature.getAttribute("number");
        res.comment = feature.getAttribute("comment");
        res.depends = Dependency.parse(feature.getAttribute("depends"));
        res.modifications = new ArrayList<>();

        parseModifications(feature, res.modifications, -1);

        //In each require, deprecate and remove there is also a "feature" type, thar requires specific runtime features to be activated
        // (eg. VkPhysicalDeviceProtectedMemoryFeatures::protectedMemory = true), which will not be implemented here.
        return res;
    }

    protected void parseModifications(Element feature, List<FeatureSetModification> modifications, int extNumber) {
        forEveryChildElement(feature, (require)->{
            final var comment = require.getAttribute("comment");
            final var depends = Dependency.parse(require.getAttribute("depends"));
            final var types = new ArrayList<FeatureSetElement>();
            final var enums = new ArrayList<FeatureSetElement>();
            final var commands = new ArrayList<FeatureSetElement>();
            forEveryChildElement(require, (type)->{
                final var type_name = requireAttr(type, "name");
                final var type_comment = type.getAttribute("comment");
                types.add(new featureRequire.namedAddition(type_name) {

                    @Override
                    public String comment() {
                        return type_comment;
                    }

                    @Override
                    public nameable get(Registry registry, API api) {
//                        IO.println(registry.vulkanObjects.get("VkImageBlit"));
                        if(!registry.types.containsKey(type_name))
                            throw new IllegalStateException("Type " + type_name + " not found!");
                        return registry.types.get(type_name);
                    }
                });
            }, "type");
            forEveryChildElement(require, (type)->{
                final var extractedEnum = extractLoneEnum(type, extNumber);
                enums.add(extractedEnum);
            }, "enum");
            forEveryChildElement(require, (type)->{
                final var type_name = requireAttr(type, "name");
                final var type_comment = type.getAttribute("comment");
                commands.add(new featureRequire.namedAddition(type_name) {

                    @Override
                    public String comment() {
                        return type_comment;
                    }

                    @Override
                    public nameable get(Registry registry, API api) {
                        if(!registry.commands.containsKey(new apiName(type_name, api)))
                            throw new IllegalStateException("Element " + type_name + " not found!");
                        return registry.commands.get(new apiName(type_name, api));
                    }
                });
            }, "command");
            modifications.add(new featureRequire(enums, commands, types, comment, depends));
        }, "require");
        forEveryChildElement(feature, (deprecate)->{
            final var comment = deprecate.getAttribute("comment");
            final var explanationlink = deprecate.getAttribute("explanationlink");
            final var types = new ArrayList<featureDeprecate.namedDeprecation>();
            final var enums = new ArrayList<featureDeprecate.namedDeprecation>();
            final var commands = new ArrayList<featureDeprecate.namedDeprecation>();
            forEveryChildElement(deprecate, (type)->{
                final var type_name = requireAttr(type, "name");
                final var type_supersededby = type.getAttribute("supersededby");
                types.add(new featureDeprecate.namedDeprecation(type_name, type_supersededby));
            }, "type");
            forEveryChildElement(deprecate, (type)->{
                final var type_name = requireAttr(type, "name");
                final var type_supersededby = type.getAttribute("supersededby");
                enums.add(new featureDeprecate.namedDeprecation(type_name, type_supersededby));
            }, "enum");
            forEveryChildElement(deprecate, (type)->{
                final var type_name = requireAttr(type, "name");
                final var type_supersededby = type.getAttribute("supersededby");
                commands.add(new featureDeprecate.namedDeprecation(type_name, type_supersededby));
            }, "command");
            modifications.add(new featureDeprecate(enums, commands, types, comment, explanationlink));
        }, "deprecate");
        forEveryChildElement(feature, (remove)->{
            final var comment = remove.getAttribute("comment");
            final var reasonlink = remove.getAttribute("reasonlink");
            final var types = new ArrayList<featureRemove.namedRemove>();
            final var enums = new ArrayList<featureRemove.namedRemove>();
            final var commands = new ArrayList<featureRemove.namedRemove>();
            forEveryChildElement(remove, (type)->{
                final var type_name = requireAttr(type, "name");
                types.add(new featureRemove.namedRemove(type_name));
            }, "type");
            forEveryChildElement(remove, (type)->{
                final var type_name = requireAttr(type, "name");
                enums.add(new featureRemove.namedRemove(type_name));
            }, "enum");
            forEveryChildElement(remove, (type)->{
                final var type_name = requireAttr(type, "name");
                commands.add(new featureRemove.namedRemove(type_name));
            }, "command");
            modifications.add(new featureRemove(comment, reasonlink, enums, commands, types));
        }, "remove");
    }

    protected featureRequire.namedAddition extractLoneEnum(Element type, int extNumber) { //TODO enums extensions may also add new enums?!
        final EnumSet<API> api = parseAPI(type);
        final var type_name = requireAttr(type, "name");
        final var type_comment = type.getAttribute("comment");
        //Explicitly extending other enums
        if(type.hasAttribute("extends")) { //TODO enums extensions may also add new enums?! ///########################################
            final var type_extends = requireAttr(type, "extends");
            if(type.hasAttribute("alias")) { //This is getting wild here
                final var type_alias = type.getAttribute("alias");

                return new featureRequire.namedAddition(type_name) {

                    @Override
                    public String comment() {
                        return type_comment;
                    }

                    @Override
                    public nameable get(Registry registry, API apii) {
                        var parent = registry.enumSets.get(type_extends);
                        if (parent == null)
                            throw new IllegalStateException("Enum " + type_extends + " not found to extend " + type_name);
                        return new Enum.EnumAlias<>(type_alias, type_extends, type_name, null, parent, api, type_comment);
                    }
                };
            } else {
                if (type.hasAttribute("bitpos")) {
                    final var type_bitpos = parseInt(requireAttr(type, "bitpos"));
                    final var type_longBitwidth = type.hasAttribute("bitwidth") && type.getAttribute("bitwidth").contentEquals("64");
                    return new featureRequire.namedAddition(type_name) {

                        @Override
                        public String comment() {
                            return type_comment;
                        }

                        @Override
                        public nameable get(Registry registry, API apii) {
                            var parent = registry.enumSets.get(type_extends);
                            if (parent == null)
                                throw new IllegalStateException("Enum " + type_extends + " not found to extend " + type_name);
                            return new enumBitmask(type_name, "bitmask", type_bitpos, type_longBitwidth, parent, api, type_comment);
                        }
                    };
                } else {
                    final int type_finalNumber;
                    if(type.hasAttribute("value")) {
                        type_finalNumber = parseInt(type.getAttribute("value"));
                    } else {
                        final var type_extnumber = extNumber != -1 ? extNumber : parseInt(requireAttr(type, "extnumber"));
                        final var type_offset = parseInt(requireAttr(type, "offset"));
                        type_finalNumber = 1000000000 + (type_extnumber - 1) * 1000 + type_offset;
                    }
                    final var type_longBitwidth = type.hasAttribute("bitwidth") && type.getAttribute("bitwidth").contentEquals("64");
                    return new featureRequire.namedAddition(type_name) {

                        @Override
                        public String comment() {
                            return type_comment;
                        }

                        @Override
                        public nameable get(Registry registry, API apii) {
                            var parent = registry.enumSets.get(type_extends);
                            if (parent == null)
                                throw new IllegalStateException("Enum " + type_extends + " not found to extend " + type_name);
                            return switch (parent.type) {
                                case "bitmask" ->
                                        new enumBitmask(type_name, "bitmask", type_finalNumber, type_longBitwidth, parent, api, type_comment);
                                case "enum" -> new enumEnum(type_name, "enum", type_finalNumber, parent, api, type_comment);
                                default -> // "constants"
                                        throw new IllegalStateException("Not implemented! '" + parent.type + "' for enum " + type_name); //Case "constants"
                            };
                        }
                    };
                }
            }
        }



//                IO.println(type_name);
        final var type_value = type.getAttribute("value");
        final var type_bitpos = type.getAttribute("bitpos");
        boolean hasNoValue = type_bitpos.isBlank() && type_value.isBlank();
        if(type.hasAttribute("alias") || hasNoValue) { //Lone enum alias
            return new featureRequire.namedAddition(type_name) {

                @Override
                public String comment() {
                    return type_comment;
                }

                @Override
                public nameable get(Registry registry, API api) {
//                            if(type_name.equals("VK_LUID_SIZE_KHR")) {
//                                IO.println("TETETE " + type.getAttribute("alias") + " " + registry.enums.containsKey(type_name));
//                                Thread.dumpStack();
//                            }
                    if (!registry.enums.containsKey(type_name)) //If enum does not extend set and is not predefined within vulkan
//                            return extractEnums()
                        //Sometimes, the alias misses. eg. VK_LUID_SIZE_KHR
                        if(type.hasAttribute("alias"))
                            return new Enum.EnumAlias<>(type.getAttribute("alias"), null, type_name, "Object", null, EnumSet.of(api), type_comment);

//                                                throw new IllegalStateException("Enum " + type_name + " not found!");
                    final var res = registry.enums.get(type_name);
//                    if(res == this)
//                        throw new IllegalStateException("Enum points to itself and cannot be resolved: " + type_name + " " + type);
                    return res;
                }
            };
        } else { //If the given enum has a value and is not an alias (is actual implementation)
//                    if(type_value.isBlank()) {
////                        IO.println(String.format("Warning, lone constants Enum %s has no value!", type_name));
//                    }else
            return new featureRequire.namedAddition(type_name) { //TODO

                @Override
                public String comment() {
                    return type_comment;
                }

                @Override
                public nameable get(Registry registry, API api) {
                    if (!registry.enums.containsKey(type_name)) //If enum does not extend set and is not predefined within vulkan
                        //                            return extractEnums()
                        //Assume it is some kind of constant
                        return new enumConstants(name, "constants", "Object", type_value, null, EnumSet.of(api), type_comment);
                    //                            throw new IllegalStateException("Enum " + type_name + " not found!");
                    return registry.enums.get(type_name);
                }
            };
        }
    }

    protected Map<String, SpirVCapability> extractSpirVCapabilities(Element spirvcapabilities) {
        var res_capabilities = new HashMap<String, SpirVCapability>();
        forEveryChildElement(spirvcapabilities, (spirvcapability)->{
            final var name = requireAttr(spirvcapability, "name");
            final var enables = new ArrayList<requirement>();
            forEveryChildElement(spirvcapability, (enable)->{
                if(enable.hasAttribute("version")) {
                    enables.add(new requirement(enable.getAttribute("version"), requirement.RequirementType.VERSION));
                } else  if(enable.hasAttribute("extension")) {
                    enables.add(new requirement(enable.getAttribute("extension"), requirement.RequirementType.VERSION));
                }
            }, "enable");
            final var ext = new SpirVCapability();
            ext.name = name;
            ext.requirements = enables;
            res_capabilities.put(name, ext);
        }, "spirvcapability");
        return res_capabilities;
    }


    protected Map<String, SpirVExtension> extractSpirVExtensions(Element spirvextensions) {
        var res_extensions = new HashMap<String, SpirVExtension>();
        forEveryChildElement(spirvextensions, (spirvextension)->{
            final var name = requireAttr(spirvextension, "name");
            final var enables = new ArrayList<requirement>();
            forEveryChildElement(spirvextension, (enable)->{
                if(enable.hasAttribute("version")) {
                    enables.add(new requirement(enable.getAttribute("version"), requirement.RequirementType.VERSION));
                } else  if(enable.hasAttribute("extension")) {
                    enables.add(new requirement(enable.getAttribute("extension"), requirement.RequirementType.VERSION));
                }
            }, "enable");
            final var ext = new SpirVExtension();
            ext.name = name;
            ext.requirements = enables;
            res_extensions.put(name, ext);
        }, "spirvextension");
        return res_extensions;
    }


    protected Map<apiName, Command> extractCommands(Element commands) {
        var res_commands = new HashMap<apiName, Command>();
        forEveryChildElement(commands, (command)->{
            final var cmd = parseCommand(command);
            cmd.api().forEach((apii)->res_commands.put(new apiName(cmd.name(), apii), cmd));
        }, "command");
        return res_commands;
    }

    protected Map<String, Format> extractFormats(Element formats) {
        var res_formats = new HashMap<String, Format>();
        forEveryChildElement(formats, (format)->{
            final var name = requireAttr(format, "name");
            final var form = new Format(name);
            form.clazz = format.getAttribute("class");
            form.blockSize = format.hasAttribute("blockSize") ? parseInt(format.getAttribute("blockSize")) : 0;
            form.texelsPerBlock = parseInt(format.getAttribute("texelsPerBlock"));
            if(format.hasAttribute("blockExtent")) {
                final var blockExtent = format.getAttribute("blockExtent").split(",");
                form.blockExtentX = Integer.parseInt(blockExtent[0]);
                form.blockExtentY = Integer.parseInt(blockExtent[1]);
                form.blockExtentZ = Integer.parseInt(blockExtent[2]);
            }
            form.compressed = format.getAttribute("compressed");
            form.packed = format.hasAttribute("packed") ? parseInt(format.getAttribute("packed")) : 0;
            form.chroma = format.getAttribute("chroma");
            final var components = new ArrayList<Format.Component>();
            forEveryChildElement(format, (component)->{
                final var cname = requireAttr(component, "name");
                final var cbits = requireAttr(component, "bits");
                final var cnumericFormat = requireAttr(component, "numericFormat");
                int planeIndex = component.hasAttribute("planeIndex") ? parseInt(component.getAttribute("planeIndex")) : -1;
                final var comp = new Format.Component();
                comp.bits = cbits.equalsIgnoreCase("compressed")? Format.Component.BITS_COMPRESSED:parseInt(cbits);
                comp.name = cname;
                comp.numericFormat = cnumericFormat;
                comp.planeIndex = planeIndex;
                components.add(comp);
            }, "component");
            final var planes = new ArrayList<Format.Plane>();
            forEveryChildElement(format, (component)->{
                final var index = parseInt(requireAttr(component, "index"));
                final var widthDivisor = parseInt(requireAttr(component, "widthDivisor"));
                final var heightDivisor = parseInt(requireAttr(component, "heightDivisor"));
                final var compatible = requireAttr(component, "compatible");
                final var comp = new Format.Plane();
                comp.index = index;
                comp.widthDivisor = widthDivisor;
                comp.heightDivisor = heightDivisor;
                comp.compatible = compatible;
                planes.add(comp);
            }, "plane");
            final var spirvimageformats = new ArrayList<Format.Spirvimageformat>();
            forEveryChildElement(format, (component)->{
                final var cname = requireAttr(component, "name");
                final var comp = new Format.Spirvimageformat();
                comp.name = cname;
                spirvimageformats.add(comp);
            }, "spirvimageformat");
            form.components = components;
            form.spirvimageformats = spirvimageformats;
            form.planes = planes;
            res_formats.put(name, form);
        }, "format");

        return res_formats;
    }


    protected Enums extractEnums(Element enums) {
        String type = requireAttr(enums, "type"); //Type is not strict (there might be bitmask enums inside a normal enum set)
        String name = requireAttr(enums, "name");
        String comment = enums.getAttribute("comment");
        final var values = new HashMap<String, Enum<?>>();
        final var res_enums = new Enums();

        //Populate values with the enum values
        forEveryChildElement(enums, (en)->{
//            final var vname = requireAttr(en, "name");
//            final EnumSet<API> api = parseAPI(en);
//            if(en.hasAttribute("alias")) {
//                values.put(vname, new Enum.EnumAlias<>(en.getAttribute("alias"), name, vname, "enum", res_enums, api));
//                return;
//            }
//            final var vvalue = parseInt(requireAttr(en, "value"));
//            values.put(vname, new enumEnum(vname, "enum", vvalue, res_enums, api));
//            final var res = extractLoneEnum(en, 0);
            //Evaluate enum type
            final String type_comment = en.getAttribute("comment");
            final String enumType;
            if(en.hasAttribute("bitpos"))
                enumType = "bitmask";
            else if(en.hasAttribute("value") && type.equalsIgnoreCase("bitmask"))
                enumType = "enum";
            else
                enumType = type;

            final var res = switch (enumType) {
                case "enum" -> {
                    final var vname = requireAttr(en, "name");
                    final EnumSet<API> api = parseAPI(en);
                    if(en.hasAttribute("alias")) {
                        yield new Enum.EnumAlias<>(en.getAttribute("alias"), name, vname, "enum", res_enums, api, type_comment);
                    }
                    final var vvalue = parseInt(requireAttr(en, "value"));
                    yield new enumEnum(vname, "enum", vvalue, res_enums, api, type_comment);
                }
                case "bitmask" -> {
                    final var vname = requireAttr(en, "name");
                    final EnumSet<API> api = parseAPI(en);
                    if(en.hasAttribute("alias")) {
                        yield new Enum.EnumAlias<>(en.getAttribute("alias"), name, vname, "bitmask", res_enums, api, type_comment);
                    }
                    final var vbitPos = parseInt(requireAttr(en, "bitpos"));
                    final var vlongBitwidth = en.hasAttribute("bitwidth") && en.getAttribute("bitwidth").contentEquals("64");
                    yield new enumBitmask(vname, "bitmask", vbitPos, vlongBitwidth, res_enums, api, type_comment);
                }
                case "constants" -> {
                    final var vname = requireAttr(en, "name");
                    final EnumSet<API> api = parseAPI(en);
                    if(en.hasAttribute("alias")) {
                        yield new Enum.EnumAlias<>(en.getAttribute("alias"), name, vname, "constants", res_enums, api, type_comment);
                    }
                    final var vtype = requireAttr(en, "type");
                    final var vvalue = requireAttr(en, "value");
                    yield new enumConstants(vname, "constants", vtype, vvalue, res_enums, api, type_comment);
                }
                default -> {
                    throw new IllegalStateException("Unknown enums type " + type);
                }
            };

            if(values.containsKey(res.name()))
                throw new IllegalStateException("Already present: " + res.name());
            values.put(res.name(), res);
        }, "enum");

//        switch (type) {
//        }
        res_enums.values = values;
        res_enums.name = name;
        res_enums.type = type;
        res_enums.comment = comment;
        return res_enums;
    }

    protected Map<String, Type> extractTypes(Element types) {
        HashMap<String, Type> res_types = new HashMap<>();
        forEveryChildElement(types, (typeE)->{
            final var type_comment = typeE.getAttribute("comment");
            final var category = typeE.getAttribute("category");
            final var api = parseAPI(typeE);
            if(category.isBlank()) {
                if(typeE.hasAttribute("name")) {
                    final var name = typeE.getAttribute("name");
                    res_types.put(name, new GenericHandle(name, null, api, type_comment));
                    return;
                }
                IO.println("Ignoring Type " + typeE);
                return;
            }
            var alias = typeE.getAttribute("alias");
            if(!alias.isBlank()) {
                var alias_Name = typeE.getAttribute("name");
                res_types.put(alias_Name, new Type.TypeAlias(alias, alias_Name, category, api, type_comment));
            } else {
                switch (category) {
                    case "bitmask" -> {
                        final var type = traverse(typeE, "type").getTextContent();
                        final var name = traverse(typeE, "name").getTextContent();
                        final var require = typeE.getAttribute("require");
                        res_types.put(name, new TypeBitmask(name, type, category, require, api, type_comment));
                    }
                    case "struct" -> {
                        final var struct = parseStruct(typeE);
                        final var name = struct.name;
                        res_types.put(name, new TypeStruct(name, category, struct, api, type_comment));
                    }
                    case "union" -> {
                        final var struct = parseStruct(typeE);
                        final var name = struct.name;
                        res_types.put(name, new TypeUnion(name, category, struct, api, type_comment));
                    }
                    case "funcpointer" -> {
                        final var cmd = parseCommand(typeE);
                        final var name = cmd.name();
                        res_types.put(name, new TypeFuncPointer(name, category, cmd, api, type_comment));
                    }
                    case "enum" -> {
                        final var name = requireAttr(typeE, "name");
                        res_types.put(name, new TypeEnum(name, category, api, type_comment));
                    }
                    case "handle" -> {
                        final var type = traverse(typeE, "type").getTextContent();
                        final var name = traverse(typeE, "name").getTextContent();
                        final var require = typeE.getAttribute("require");
                        final var parent = typeE.getAttribute("parent");
                        res_types.put(name, new TypeHandle(name, type, category, require, api, parent, type_comment));
                    }
                    case "basetype" -> {
                        final var type = traverseOptional(typeE, "type");
                        final var name = traverse(typeE, "name").getTextContent();
                        res_types.put(name, new TypeBaseType(name, type == null ? "" : type.getTextContent(), category, api, type_comment));
                    }
                    case "include", "define" -> {
                        final var name = typeE.hasAttribute("name") ? typeE.getAttribute("name"):traverse(typeE, "name").getTextContent();
                        res_types.put(name, new GenericHandle(name, category, api, type_comment));
                    }
                    default -> {
                        IO.println("Unknown type category " + category);
                    }
                }
            }
        }, "type");
        return res_types;
    }


    protected Command parseCommand(Element node) {
        if(node.hasAttribute("alias")) {
            final var alias = requireAttr(node, "alias");
            final var name = requireAttr(node, "name");
            final var api = parseAPI(node);
            return new Command.CommandAlias(alias, name, api, node.getAttribute("comment"));
        }
        final var proto = traverse(node, "proto");
        final var proto_type = traverse(proto, "type").getTextContent();
        final var proto_name = traverse(proto, "name").getTextContent();
        final var proto_text = proto.getTextContent();
        final var params = new ArrayList<CommandImpl.Param>();
        forEveryChildElement(node, (param)->{
            final var optional = param.hasAttribute("optional") && Boolean.parseBoolean(param.getAttribute("optional"));
            final var type = traverse(param, "type").getTextContent();
            final var name = traverse(param, "name").getTextContent();
            final var text = getTextContentWith(param, "name", "type", "enum");
            final var pr = new CommandImpl.Param(type, name, text, parseAPI(param));
            pr.optional = optional;
            params.add(pr);
        }, "param");
        final var cmd = new CommandImpl(new CommandImpl.Proto(proto_type, proto_name, proto_text), params, parseAPI(node));
        cmd.successCodes = new ArrayList<>(List.of(node.getAttribute("successcodes").split(",")));
        cmd.successCodes.removeIf(String::isBlank);
        cmd.errorCodes = new ArrayList<>(List.of(node.getAttribute("errorcodes").split(",")));
        cmd.errorCodes.removeIf(String::isBlank);
        cmd.conditionalrendering = node.hasAttribute("conditionalrendering") && Boolean.parseBoolean(node.getAttribute("conditionalrendering"));
        cmd.renderpass = node.getAttribute("renderpass");
        cmd.videocoding = node.getAttribute("videocoding");
        cmd.cmdbufferlevel = new ArrayList<>(List.of(node.getAttribute("cmdbufferlevel").split(",")));
        cmd.cmdbufferlevel.removeIf(String::isBlank);
        cmd.queues = new ArrayList<>(List.of(node.getAttribute("queues").split(",")));
        cmd.queues.removeIf(String::isBlank);
        cmd.tasks = node.getAttribute("tasks");
        cmd.comment = node.getAttribute("comment");
        return cmd;
    }


    public Struct parseStruct(Element node) {
        final var name = requireAttr(node, "name");
        final var members = new ArrayList<Struct.Member>();
        final var returnedOnly = node.hasAttribute("returnedonly") && Boolean.parseBoolean(node.getAttribute("returnedonly"));
        final var requiredlimittype = node.hasAttribute("requiredlimittype") && Boolean.parseBoolean(node.getAttribute("requiredlimittype"));
        forEveryChildElement(node, (member)->{
            final var member_optional = member.hasAttribute("optional") && Boolean.parseBoolean(member.getAttribute("optional"));
            final var member_type = traverse(member, "type").getTextContent();
            final var member_name = traverse(member, "name").getTextContent();
            final var member_text = getTextContentWith(member, "type", "name", "enum");
            final var member_comment = traverseOptional(member, "comment");
            final var memb = new Struct.Member(member_type, member_name, member_text, parseAPI(member));
            memb.optional = member_optional;
            memb.comment = member_comment == null ? "" : member_comment.getTextContent();
            members.add(memb);
        }, "member");
        final var struct = new Struct();
        struct.name = name;
        struct.members = members;
        struct.returnedOnly = returnedOnly;
        struct.requiredlimittype = requiredlimittype;
        return struct;
    }



    public static int parseInt(String name) {
        name = name.toLowerCase();
        if(name.startsWith("0b"))
            return Integer.parseInt(name, 2, name.length(), 2);
        if(name.startsWith("0x"))
            return Integer.parseInt(name, 2, name.length(), 16);
        return Integer.parseInt(name);
    }

    public static boolean isInt(String name) {
        try {
            parseInt(name);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    protected EnumSet<API> parseAPI(String a) {
        if(a.isBlank())
            return API_ALL;
        var d = a.split(",");
        List<API> aps = new ArrayList<>();
        for(var aa : d) {
            if(aa.isBlank())
                continue;;
            aps.add(API.valueOf(aa.toUpperCase()));
        }
        if(aps.isEmpty())
            return EnumSet.noneOf(API.class);
        return EnumSet.of(aps.removeLast(), aps.toArray(API[]::new));
    }
    protected EnumSet<API> parseAPI(Element node) {
        return parseAPI(node.getAttribute("api"));
    }

    public static int parseFeatureNumber(String s) {
        return Integer.parseInt(s.replaceAll("\\.", ""));
    }

}
