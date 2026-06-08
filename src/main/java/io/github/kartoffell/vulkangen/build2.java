//package io.github.kartoffell.vulkangen;
//
//import org.w3c.dom.*;
//import org.xml.sax.SAXException;
//
//import javax.xml.parsers.DocumentBuilderFactory;
//import javax.xml.parsers.ParserConfigurationException;
//import java.io.*;
//import java.lang.foreign.Linker;
//import java.lang.foreign.SymbolLookup;
//import java.lang.foreign.ValueLayout;
//import java.net.URI;
//import java.net.URISyntaxException;
//import java.nio.file.Files;
//import java.nio.file.Path;
//import java.sql.Array;
//import java.util.*;
//import java.util.function.Consumer;
//import java.util.stream.Collectors;
//import java.util.stream.Stream;
//
//public class build2 {
//
//
//
//    public static final boolean WRITE_EXTENSIONS = false;
//
//    record ALIAS(String name, String alias) {}
//
//    static class API_SET {
//        HashMap<String, FORMAT> formats = new HashMap<>();
//        HashMap<String, COMMAND> commands = new HashMap<>();
//        HashMap<String, ENUM> enums = new HashMap<>();
//        HashMap<String, TYPE> types = new HashMap<>();
//        HashMap<String, EXTENSION> extensions = new HashMap<>();
//    }
//
//
//    interface TYPE {
//        String name();
//    }
//
//    record MEMBER(String type, String name) {
//        @Override
//        public int hashCode() {
//            return name.hashCode();
//        }
//    }
//
//    record STRUCT_TYPE(String name, boolean requiredlimittype, boolean returnedonly, String structextends, List<MEMBER> members) implements TYPE {
//        @Override
//        public int hashCode() {
//            return name.hashCode();
//        }
//    }
//
//    record HANDLE(String name, String parent) implements TYPE {
//        @Override
//        public int hashCode() {
//            return name.hashCode();
//        }
//    }
//
//    record UNION(String name, List<MEMBER> members) implements TYPE {
//        @Override
//        public int hashCode() {
//            return name.hashCode();
//        }
//    }
//
//    record ENUM_(String name) implements TYPE {
//        @Override
//        public int hashCode() {
//            return name.hashCode();
//        }
//    }
//
//    record BITMASK(String name, String type) implements TYPE {
//        @Override
//        public int hashCode() {
//            return name.hashCode();
//        }
//    }
//
//    record FUNC_POINTER(String name, COMMAND descrp) implements TYPE {
//        @Override
//        public int hashCode() {
//            return name.hashCode();
//        }
//    }
//
//    record NAMEABLE_TYPE(String name, String definition) implements TYPE {
//        @Override
//        public int hashCode() {
//            return name.hashCode();
//        }
//    }
//
//
//    record ENUM(String name, String type, List<ENUM_VALUE> values) {
//
//    }
//
//    record ENUM_VALUE(String name, String type, String value, ENUM parent) {
//        @Override
//        public int hashCode() {
//            return name.hashCode();
//        }
//    }
//
//    record EXTENSION(String name, int number, String type, String[] depends, String platform, String author, String contact, String supported, String ratified, boolean noFeatures, List<API_SET_REF> refs) {
//        @Override
//        public int hashCode() {
//            return name.hashCode();
//        }
//    }
//
//    static class API_SET_REF {
//        List<String> commands = new ArrayList<>();
//        List<String> enums = new ArrayList<>();
//        List<String> types = new ArrayList<>();
//        List<String> formats = new ArrayList<>();
//        List<String> feature = new ArrayList<>();
//        String[] depends;
//    }
//
//    static class FEATURE_REF {
//        List<String> commands = new ArrayList<>();
//        List<String> enums = new ArrayList<>();
//        List<String> types = new ArrayList<>();
//        List<String> formats = new ArrayList<>();
//        String comment = "";
//        String[] depends;
//    }
//
//    record FEATURE(String name, String number, String[] depends, String api, String apitype, String comment, List<FEATURE_REF> refs, List<FEATURE_REF> depr, List<FEATURE> childs, FEATURE[] directChild) {
//        @Override
//        public int hashCode() {
//            return name.hashCode();
//        }
//
//        public String getFeaturePacketName() {
//            return name.toLowerCase().replace("_", "");
//        }
//
//        public String getFeatureInterfaceName() {
//            return name.toUpperCase();
//        }
//    }
//
//    record COMMAND(String name, String ret, List<MEMBER> params, String error_codes, String success_codes) {
//        @Override
//        public int hashCode() {
//            return name.hashCode();
//        }
//    }
//
//
//    record FORMAT(String name, String clazz, int blockSize, int texelsPerBlock, List<COMPONENT> components) {
//        record COMPONENT(String name, int bits, String numericFormat) {}
//        @Override
//        public int hashCode() {
//            return name.hashCode();
//        }
//    }
//
////    static HashMap<String, Object> formats = new HashMap<>(); //Object, since aliases might be allowed
////    static HashMap<String, Object> commands = new HashMap<>();
////    static HashMap<String, Object> enums = new HashMap<>();
////    static HashMap<String, Object> enum_values = new HashMap<>();
////    static HashMap<String, Object> types = new HashMap<>();
////    static HashMap<String, EXTENSION> extensions = new HashMap<>();
////    static HashMap<String, FEATURE> features = new HashMap<>();
//
//
//
////    interface OBJECT {
////        String path();
////
////        default void write(PrintWriter pw, String packetpath, String className) {
////            pw.println(String.format("package "+PACKAGE+"%s;", packetpath.replaceAll("/", ".")));
////            pw.println();
////            var imports = getClassImports();
////            for(var d : imports)
////                pw.println(String.format("import %s;", d));
////            pw.println(); //Imports
////            writeClassMod(pw);
////            pw.print(String.format("%s ", className));
////            writeClassHi(pw);
////            pw.println('{');
////            { //Class body
////                writeBody(pw);
////            }
////            pw.println('}');
////        }
////
////        default void writeBody(PrintWriter pw) {};
////
////        default void writeClassHi(PrintWriter pw) {
////            //Do nothing
////        }
////        default void writeClassMod(PrintWriter pw) {
////            pw.print("public class ");
////        }
////        default List<String> getClassImports() {
////            //Do nothing
////            return List.of();
////        }
////    }
//
////    record OBJECT_PACKAGE_INFO(String path) implements OBJECT{
////        @Override
////        public void write(PrintWriter pw, String packetpath, String className) {
////            pw.println(String.format("package "+PACKAGE+"%s;", packetpath.replaceAll("/", ".")));
////        }
////    }
////
////    //Dependencies have to be interfaces!
////    record OBJECT_FEATURE(String path, List<String> dependencies) implements OBJECT{
////
////        @Override
////        public void writeBody(PrintWriter pw) {
////
////        }
////
//////        @Override //Since all in same package
//////        public List<String> getClassImports() {
//////            return dependencies;
//////        }
////
////        @Override
////        public void writeClassHi(PrintWriter pw) {
////            if(!dependencies.isEmpty()) {
////                var d = dependencies.toString();
////                pw.print("extends " + d.substring(1, d.length()-1)+" "); //Extending other interfaces
////            }
////        }
////
////        public void writeClassMod(PrintWriter pw) {
////            pw.print("public interface ");
////        }
////    }
////    public static SymbolLookup look;
////    record OBJECT_HANDLE(String path, List<COMMAND> commands, String parent, List<String> impls, String name, HashMap<String, OBJECT_HANDLE> lookup, FEATURE feature) implements OBJECT {
////
////        @Override
////        public void writeBody(PrintWriter pw) {
////
////            if(parent == null) { //Base logic of the handle
////                pw.println("protected long handle;\n");
////                pw.println(String.format("protected %s(long handle) {\nthis.handle = handle;\n}", this.name));
////            } else {
////                pw.println(String.format("protected %s(long handle) {\nsuper(handle);\n}", this.name));
////            }
////            for(var c : commands) {
////                printCommand(pw, c, false, lookup);
////            }
////        }
////
////        @Override
////        public List<String> getClassImports() {
////            return List.of("java.lang.invoke.MethodHandle", "java.lang.foreign.ValueLayout");
////        }
////
////        @Override
////        public void writeClassHi(PrintWriter pw) {
////            if(parent != null)
////                pw.print("extends " + parent+" ");
////            if(!impls.isEmpty()) {
////                var d = impls.toString();
////                pw.print("implements " + d.substring(1, d.length()-1)+" "); //Extending other interfaces
////            }
////            else OBJECT.super.writeClassHi(pw);
////        }
////    }
////
////    record OBJECT_STATIC(String path, List<COMMAND> commands, List<FORMAT> formats, List<ENUM> enums, String parent, List<String> impls, String name, HashMap<String, OBJECT_HANDLE> lookup, FEATURE feature) implements OBJECT {
////
////        @Override
////        public void writeBody(PrintWriter pw) {
////            pw.println(String.format("%s() {}", this.name));
////            for(var c : commands) {
////                printCommand(pw, c, true, lookup);
////            }
////        }
////
////        @Override
////        public List<String> getClassImports() {
////            return List.of("java.lang.invoke.MethodHandle", "java.lang.foreign.ValueLayout");
////        }
////
////        @Override
////        public void writeClassHi(PrintWriter pw) {
////            if(parent != null)
////                pw.print("extends " + parent+" ");
////            if(!impls.isEmpty()) {
////                var d = impls.toString();
////                pw.print("implements " + d.substring(1, d.length()-1)+" "); //Extending other interfaces
////            }
////            else OBJECT.super.writeClassHi(pw);
////        }
////    }
////
////    record OBJECT_FUNCPOINTER(String path, COMMAND ref, String parent, List<String> impls, String name, FEATURE feature) implements OBJECT {
////
////        @Override
////        public void writeBody(PrintWriter pw) {
////            pw.println(String.format("%s() {}", this.name));
//////            for(var c : commands) {
//////                printCommand(pw, c, true);
//////            }
////        }
////
////        @Override
////        public List<String> getClassImports() {
////            return List.of("java.lang.invoke.MethodHandle", "java.lang.foreign.ValueLayout");
////        }
////
////        @Override
////        public void writeClassHi(PrintWriter pw) {
////            if(parent != null)
////                pw.print("extends " + parent+" ");
////            if(!impls.isEmpty()) {
////                var d = impls.toString();
////                pw.print("implements " + d.substring(1, d.length()-1)+" "); //Extending other interfaces
////            }
////            else OBJECT.super.writeClassHi(pw);
////        }
////    }
////
////    record OBJECT_STRUCTURE(String path, List<MEMBER> members, String parent, List<String> impls, String name, FEATURE feature) implements OBJECT {
////
////        @Override
////        public void writeBody(PrintWriter pw) {
////            pw.println(String.format("%s() {}", this.name));
//////            for(var c : commands) {
//////                printCommand(pw, c, true);
//////            }
////        }
////
////        @Override
////        public List<String> getClassImports() {
////            return List.of("java.lang.invoke.MethodHandle", "java.lang.foreign.ValueLayout");
////        }
////
////        @Override
////        public void writeClassHi(PrintWriter pw) {
////            if(parent != null)
////                pw.print("extends " + parent+" ");
////            if(!impls.isEmpty()) {
////                var d = impls.toString();
////                pw.print("implements " + d.substring(1, d.length()-1)+" "); //Extending other interfaces
////            }
////            else OBJECT.super.writeClassHi(pw);
////        }
////    }
////
////    record OBJECT_ENUM(String path, List<ENUM_VALUE> members, String parent, List<String> impls, String name, FEATURE feature) implements OBJECT {
////
////        @Override
////        public void writeBody(PrintWriter pw) {
////            pw.println(String.format("%s() {}", this.name));
////            for(var c : members) {
////                pw.println(String.format("public static final %s %s = %s;", c.type, c.name, c.value));
////            }
////        }
////
////        @Override
////        public List<String> getClassImports() {
////            return List.of("java.lang.invoke.MethodHandle", "java.lang.foreign.ValueLayout");
////        }
////
////        @Override
////        public void writeClassHi(PrintWriter pw) {
////            if(parent != null)
////                pw.print("extends " + parent+" ");
////            if(!impls.isEmpty()) {
////                var d = impls.toString();
////                pw.print("implements " + d.substring(1, d.length()-1)+" "); //Extending other interfaces
////            }
////            else OBJECT.super.writeClassHi(pw);
////        }
////    }
////
////    record OBJECT_FORMATS(String path, List<FORMAT> members, String parent, List<String> impls, String name, FEATURE feature) implements OBJECT {
////
////        @Override
////        public void writeBody(PrintWriter pw) {
////            pw.println(String.format("%s() {}", this.name));
//////            for(var c : commands) {
//////                printCommand(pw, c, true);
//////            }
////        }
////
////        @Override
////        public List<String> getClassImports() {
////            return List.of("java.lang.invoke.MethodHandle", "java.lang.foreign.ValueLayout");
////        }
////
////        @Override
////        public void writeClassHi(PrintWriter pw) {
////            if(parent != null)
////                pw.print("extends " + parent+" ");
////            if(!impls.isEmpty()) {
////                var d = impls.toString();
////                pw.print("implements " + d.substring(1, d.length()-1)+" "); //Extending other interfaces
////            }
////            else OBJECT.super.writeClassHi(pw);
////        }
////    }
//
////    static void printCommand(PrintWriter pw, COMMAND c, boolean isStatic, HashMap<String, OBJECT_HANDLE> lookup){
////        String ret = c.ret;
////        boolean isVoid = ret.equals("void");
////        String name = c.name;
////        var params = c.params;
////        var slst = isStatic ? params : params.subList(1, params.size());
////        var pparams = slst.stream().map((p)->{ //In the method arguments
////            return String.format("final %s %s", switch (p.type) {
////                case "char" -> "byte";
////                case "float" -> "float";
////                case "double" -> "double";
////                case "int8_t" -> "byte";
////                case "uint8_t" -> "byte";
////                case "int16_t" -> "short";
////                case "uint16_t" -> "short";
////                case "uint32_t" -> "int";
////                case "uint64_t" -> "long";
////                case "int32_t" -> "int";
////                case "int64_t" -> "long";
////                case "size_t" -> "int";
////                case "int" -> "int";
////                default -> {
////                    var ob = lookup.get(p.type);
////                    if(ob != null)
////                        yield pathToPacket(ob.path);
////                    TYPE type = (TYPE)build2.types.get(p.type);
////                    if(type != null) {
////                        if(type instanceof STRUCT_TYPE) {
////                            yield ((STRUCT_TYPE) type).name;
////                        }
////                    }
////                    IO.println("Warning, got unknown type " + p.type + "!");
////                    yield "Object";
////                }
////            }, p.name);
////        }).collect(Collectors.joining(", "));
////        var cparams = slst.stream().map((p)->{ //In the .invoke
////            return String.format("%s", p.name);
////        }).collect(Collectors.joining(", "));
////        var mparams = params.stream().map((p)-> switch (p.type) { //in the methodhandle gen
////                    case "void" -> "null";
////                    case "char" -> "ValueLayout.JAVA_BYTE";
////                    case "float" -> "ValueLayout.JAVA_FLOAT";
////                    case "double" -> "ValueLayout.JAVA_DOUBLE";
////                    case "int8_t" -> "ValueLayout.JAVA_BYTE";
////                    case "uint8_t" -> "ValueLayout.JAVA_BYTE";
////                    case "int16_t" -> "ValueLayout.JAVA_SHORT";
////                    case "uint16_t" -> "ValueLayout.JAVA_SHORT";
////                    case "uint32_t" -> "ValueLayout.JAVA_INT";
////                    case "uint64_t" -> "ValueLayout.JAVA_LONG";
////                    case "int32_t" -> "ValueLayout.JAVA_INT";
////                    case "int64_t" -> "ValueLayout.JAVA_LONG";
////                    case "size_t" -> "ValueLayout.JAVA_INT";
////                    case "int" -> "ValueLayout.JAVA_INT";
////                    default -> {
////                        var ob = build2.types.get(p.type);
////                        if(ob instanceof BITMASK)
////                            yield "ValueLayout.JAVA_INT";
////                        else if(ob instanceof ENUM)
////                            yield "ValueLayout.JAVA_INT";
////                        yield "ValueLayout.JAVA_LONG";
////                    }
////                } //pointer of some sorts
////        ).collect(Collectors.joining(", "));
////        pw.println(String.format("static final MethodHandle %s_ = %s.KLVulkan.getMethodHandle(\"%s\", %s, %s);", name, PACKAGE_PARENT, name, isVoid?null:ret, mparams));
////        String bdy = null;
////        if(isStatic) {
////            if(isVoid) {
////                bdy = String.format("%s_.invoke(%s);", name, cparams);
////            } else {
////                bdy = String.format("return (%s) %s_.invoke(%s);", ret, name, cparams);
////            }
////        } else {
////            if(isVoid) {
////                bdy = String.format("%s_.invoke(this.handle, %s);\nreturn (T) this;", name, cparams);
////                ret = "<T> T";
////            } else {
////                bdy = String.format("return (%s) %s_.invoke(this.handle, %s);", ret, name, cparams);
////            }
////        }
////        String thro = "Throwable";
////        pw.println();
////        pw.println("@SuppressWarnings(value = \"unchecked\")");
////        pw.println(String.format("public %s %s %s(%s) throws %s {\n%s\n}",isStatic?"static":"", ret, name, pparams, thro,  bdy));
////        pw.println("\n");
////    }
//
////    record OBJECT_ERROR(String path) implements OBJECT {
////
////        @Override
////        public void writeBody(PrintWriter pw) {
////
////        }
////
////        @Override
////        public void writeClassHi(PrintWriter pw) {
////            pw.print("extends RuntimeException ");
////        }
////    }
//
//
//
//    static class PACKET extends API_SET {
//        String name = null;
//        String author = null;
//        String contact = null;
//
//    }
//
//    static HashMap<String, PACKET> packets = new HashMap<>(); //eg. most common extensions, ...
//
//
//    static API_SET temp = new API_SET();
//
////    static void main() throws IOException {
////        File f = new File("./vk.xml");
////        if(!f.exists()) {
////            f.createNewFile();
////            try(var fos = new FileOutputStream(f); var dstr = new URI(Main.VULKAN_API_SPEC).toURL().openStream()) {
////                dstr.transferTo(fos);
////            } catch (URISyntaxException e) {
////                throw new RuntimeException(e);
////            }
////            IO.println("Downloaded spec from " + Main.VULKAN_API_SPEC);
////        }
////        try(var fis = new FileInputStream(f)) {
////            var fac = DocumentBuilderFactory.newInstance();
////            fac.setIgnoringComments(true);
////            fac.setCoalescing(true);
////            var db = fac.newDocumentBuilder();
////            var document = db.parse(fis);
////            document.getDocumentElement().normalize();
////            var tags = traverse(document.getDocumentElement(), "tags");
////            var types = traverse(document.getDocumentElement(), "types");
//////            var enums = traverse(document.getDocumentElement(), "enums"); //note that enums are all put directly into the doc
////            var commands = traverse(document.getDocumentElement(), "commands");
////            var feature = traverse(document.getDocumentElement(), "feature"); //note that features are all put directly into the doc
////            var extensions = traverse(document.getDocumentElement(), "extensions");
////            var formats = traverse(document.getDocumentElement(), "formats");
//////            var sync = traverse(document.getDocumentElement(), "sync");
//////          var videocodecs = traverse(document.getDocumentElement(), "videocodecs");
//////            var spirvcapabilities = traverse(document.getDocumentElement(), "spirvcapabilities");
//////            var spirvextensions = traverse(document.getDocumentElement(), "spirvextensions");
//////            var platforms = traverse(document.getDocumentElement(), "platforms");
////
////            {
////                forEveryChildElement(tags, (a)->{
////                    var res = new PACKET();
////                    res.name = a.getAttribute("name");
////                    res.author = a.getAttribute("author");
////                    res.contact = a.getAttribute("contact");
////                    packets.put(res.name, res);
////                });
////            }
////            {
////                forEveryChildElement(types, (a)->{
////                    { //Alias block
////                        var alias = a.getAttribute("alias");
////                        if(!alias.isEmpty()) {
////                            var name = a.getAttribute("name");
////                            build2.types.put(name, new ALIAS(name, alias));
////                            return;
////                        }
////                    }
////                    var category = a.getAttribute("category");
////                    if(category.isEmpty())
//////                        throw new IllegalStateException("Category is empty!");
////                        return; //not interesting
////                    switch (category) {
////                        case "struct": {
////                            var requiredlimittype = a.getAttribute("requiredlimittype");
////                            var returnedonly = a.getAttribute("returnedonly");
////                            var structextends = a.getAttribute("structextends");
////                            var name = a.getAttribute("name");
////                            var members = new ArrayList<MEMBER>();
////                            forEveryChildElement(a, (b)->{
////                                var type =  traverse(b, "type").getTextContent();
////                                var vname =  traverse(b, "name").getTextContent();
////                                members.add(new MEMBER(type, vname));
////                            }, "member");
////                            build2.types.put(name, new STRUCT_TYPE(name, Boolean.parseBoolean(requiredlimittype), Boolean.parseBoolean(returnedonly), structextends, members));
////                            return;
////                        }
////                        case "union": {
////                            var name = a.getAttribute("name");
////                            var members = new ArrayList<MEMBER>();
////                            forEveryChildElement(a, (b)->{
////                                var type =  traverse(b, "type").getTextContent();
////                                var vname =  traverse(b, "name").getTextContent();
////                                members.add(new MEMBER(type, vname));
////                            }, "member");
////                            build2.types.put(name, new UNION(name, members));
////                            return;
////                        }
////                        case "basetype", "include", "define": {
////                            String name = a.getAttribute("name");
////                            if(name.isEmpty()) name = traverse(a, "name").getTextContent();
////                            var define = a.getTextContent();
////                            build2.types.put(name, new NAMEABLE_TYPE(name, define));
////                            return;
////                        }
////                        case "enum": { //Enum also affected
////                            var name = a.getAttribute("name");
////                            build2.types.put(name, new ENUM_(name));
////                            build2.enums.put(name, new ENUM(name, "enum", new ArrayList<>()));
////                            return;
////                        }
////                        case "bitmask": { //Enum also affected
////                            var name = traverse(a, "name");
////                            var type = traverse(a, "type");
////                            build2.types.put(name.getTextContent(), new BITMASK(name.getTextContent(), type.getTextContent()));
////                            build2.enums.put(name.getTextContent(), new ENUM(name.getTextContent(), "bitmask", new ArrayList<>()));
////                            return;
////                        }
////                        case "handle": {
////                            var parent = a.getAttribute("parent");
////                            var name = traverse(a, "name").getTextContent();
////                            build2.types.put(name, new HANDLE(name, parent));
////                            return;
////                        }
////                        case "funcpointer": {
////                            var proto = traverse(a, "proto");
////                            var type = traverse(proto, "type");
////                            var name = traverse(proto, "name");
////                            var params = new ArrayList<MEMBER>();
////                            var success_codes = a.getAttribute("successcodes");
////                            var error_codes = a.getAttribute("errorcodes");
////                            forEveryChildElement(a, (b)->{
////                                var ptype =  traverse(b, "type").getTextContent();
////                                var pname =  traverse(b, "name").getTextContent();
////                                params.add(new MEMBER(ptype, pname));
////                            }, "param");
////                            build2.types.put(name.getTextContent(), new FUNC_POINTER(name.getTextContent(), new COMMAND(name.getTextContent(), type.getTextContent(), params, error_codes, success_codes)));
////                            return;
////                        }
////
////                    }
////                    IO.println("Unknown type category: " + category + " of " + a + " " + childrenStrig(a));
////                }, "type");
////            }
////            {
////                forEveryChildElement(commands, (a)->{
////                    { //Alias block
////                        var alias = a.getAttribute("alias");
////                        if(!alias.isEmpty()) {
////                            var name = a.getAttribute("name");
////                            build2.commands.put(name, new ALIAS(name, alias));
////                            return;
////                        }
////                    }
////                    var proto = traverse(a, "proto");
////                    var type = traverse(proto, "type");
////                    var name = traverse(proto, "name");
////                    var params = new ArrayList<MEMBER>();
////                    forEveryChildElement(a, (b)->{
////                        var ptype =  traverse(b, "type").getTextContent();
////                        var pname =  traverse(b, "name").getTextContent();
////                        params.add(new MEMBER(ptype, pname));
////                    }, "param");
////                    build2.commands.put(name.getTextContent(), new COMMAND(name.getTextContent(), type.getTextContent(), params, "", ""));
////                });
////            }
////            {
////                forEveryChildElement(document.getDocumentElement(), (a)->{
////                    var name = a.getAttribute("name");
////                    var number = a.getAttribute("number");
////                    var depends = a.getAttribute("depends").split(",");
////                    var api = a.getAttribute("api");
////                    var apitype = a.getAttribute("apitype");
////                    var comment = a.getAttribute("comment");
////                    List<FEATURE_REF> refs = new ArrayList<>();
////                    List<FEATURE_REF> depr = new ArrayList<>();
////                    forEveryChildElement(a, (b)->{
////                        var d = new FEATURE_REF();
////                        d.comment = b.getAttribute("comment");
////                        d.depends = b.getAttribute("depends").split(",");
////                        forEveryChildElement(b, (c)->{
////                            var ename = c.getAttribute("name");
////                            d.enums.add(ename);
////                        }, "enum");
////                        forEveryChildElement(b, (c)->{
////                            var cname = c.getAttribute("name");
////                            d.commands.add(cname);
////                        }, "command");
////                        forEveryChildElement(b, (c)->{
////                            var tname = c.getAttribute("name");
////                            d.formats.add(tname);
////                        }, "format");
////                        forEveryChildElement(b, (c)->{
////                            var tname = c.getAttribute("name");
////                            d.types.add(tname);
////                        }, "type");
////                        refs.add(d);
////                    }, "require");
////                    forEveryChildElement(a, (b)->{
////                        var d = new FEATURE_REF();
////                        d.comment = b.getAttribute("explanationlink");
////                        forEveryChildElement(b, (c)->{
////                            var ename = c.getAttribute("name");
////                            d.enums.add(ename);
////                        }, "enum");
////                        forEveryChildElement(b, (c)->{
////                            var cname = c.getAttribute("name");
////                            d.commands.add(cname);
////                        }, "command");
////                        forEveryChildElement(b, (c)->{
////                            var tname = c.getAttribute("name");
////                            d.formats.add(tname);
////                        }, "format");
////                        forEveryChildElement(b, (c)->{
////                            var tname = c.getAttribute("name");
////                            d.types.add(tname);
////                        }, "type");
////                        depr.add(d);
////                    }, "deprecate");
////                    build2.features.put(name, new FEATURE(name, number, depends, api, apitype, comment, refs, depr, new ArrayList<>(), new FEATURE[1]));
////                }, "feature");
////            }
////            {
////                forEveryChildElement(extensions, (a)->{
////                    var name = a.getAttribute("name");
////                    var number = a.getAttribute("number");
////                    var type = a.getAttribute("type");
////                    var depends = a.getAttribute("depends").split(",");
////                    var platform = a.getAttribute("platform");
////                    var author = a.getAttribute("author");
////                    var contact = a.getAttribute("contact");
////                    var supported= a.getAttribute("supported");
////                    var ratified = a.getAttribute("ratified");
////                    var nofeatures = a.getAttribute("nofeatures");
////                    List<API_SET_REF> refs = new ArrayList<>();
////                    forEveryChildElement(a, (b)->{
////                        var d = new API_SET_REF();
////                        d.depends = b.getAttribute("depends").split(",");
////                        forEveryChildElement(b, (c)->{
////                            var ename = c.getAttribute("name");
////                            var ext = c.getAttribute("extends");
////                            { //Alias block
////                                var alias = c.getAttribute("alias");
////                                if(!alias.isEmpty()) {
////                                    build2.enum_values.put(ename, new ALIAS(ename, alias));
////                                }
////                            }
////                            var value = c.getAttribute("value");
////                            var offset = c.getAttribute("value");
////                            d.enums.add(ext+"::"+ename+"->"+value);
////                        }, "enum");
////                        forEveryChildElement(b, (c)->{
////                            var cname = c.getAttribute("name");
////                            d.commands.add(cname);
////                        }, "command");
////                        forEveryChildElement(b, (c)->{
////                            var tname = c.getAttribute("name");
////                            d.types.add(tname);
////                        }, "type");
////                        forEveryChildElement(b, (c)->{
////                            var tname = c.getAttribute("name");
////                            d.formats.add(tname);
////                        }, "format");
////                        forEveryChildElement(b, (c)->{
////                            var fname = c.getAttribute("name");
////                            d.feature.add(fname);
////                        }, "feature");
////                        refs.add(d);
////                    }, "require");
////                    build2.extensions.put(name, new EXTENSION(name, Integer.parseInt(number), type, depends, platform, author, contact, supported, ratified, Boolean.parseBoolean(nofeatures), refs));
////                });
////            }
////            {
////                forEveryChildElement(document.getDocumentElement(), (a)->{
////                    { //Alias block
////                        var alias = a.getAttribute("alias");
////                        if(!alias.isEmpty()) {
////                            var name = a.getAttribute("name");
////                            build2.enums.put(name, new ALIAS(name, alias));
////                            return;
////                        }
////                    }
////                    var type = a.getAttribute("type");
////                    var name = a.getAttribute("name");
////                    var values = new ArrayList<ENUM_VALUE>();
////                    var en = new ENUM(name, type, values);
////                    forEveryChildElement(a, (b)->{
////                        var etype = b.getAttribute("type");
////                        var evalue = b.getAttribute("value");
////                        var ename = b.getAttribute("name");
////                        values.add(new ENUM_VALUE(ename, etype, evalue, en));
////                    }, "enum");
////                    build2.enums.put(name, en);
////                }, "enums");
////            }
////            {
////                forEveryChildElement(formats, (a)->{
////                    { //Alias block
////                        var alias = a.getAttribute("alias");
////                        if(!alias.isEmpty()) {
////                            var name = a.getAttribute("name");
////                            build2.formats.put(name, new ALIAS(name, alias));
////                            return;
////                        }
////                    }
////                    var blockSize = a.getAttribute("blockSize");
////                    var clazz = a.getAttribute("class");
////                    var name = a.getAttribute("name");
////                    var texelsPerBlock = a.getAttribute("texelsPerBlock");
//////                    var packed = a.getAttribute("packed");
////                    var components = new ArrayList<FORMAT.COMPONENT>();
////                    forEveryChildElement(a, (b)->{
////                        var cname =  b.getAttribute("name");
////                        var cbits =  b.getAttribute("bits");
////                        var cnumbericformat =  b.getAttribute("numericFormat");
////                        components.add(new FORMAT.COMPONENT(cname, cbits.equalsIgnoreCase("compressed")?-1:Integer.parseInt(cbits), cnumbericformat));
////                    }, "component");
////                    build2.formats.put(name, new FORMAT(name, clazz, Integer.parseInt(blockSize), Integer.parseInt(texelsPerBlock), components));
////                });
////            }
////        } catch (ParserConfigurationException | SAXException e) {
////            throw new RuntimeException(e);
////        }
////
////
////
////
////
////        //After parsing ################################
////
////        //TODO refactor code. first FEATURE resolving, then handle creation,...
////
////
////        var res = Path.of(".");
////        res = res.resolve("src/main/java/io/github/kartoffell/KLVulkan2/generated");
////        if(!Files.exists(res))
////            Files.createDirectories(res);
////        final var objects = new ArrayList<OBJECT>();
////        packets.put("", new PACKET()); //Default vulkan packet
////        //De-aliasing
////        build2.types.replaceAll((a, b)->resolveAlias(build2.types, a));
////        build2.commands.replaceAll((a, b)->resolveAlias(build2.commands, a));
////        build2.enums.replaceAll((a, b)->resolveAlias(build2.enums, a));
////        build2.formats.replaceAll((a, b)->resolveAlias(build2.formats, a));
////        //Building versions
//////        IO.println("Features: ");
//////        HashMap<FEATURE, HashMap<String, OBJECT_HANDLE>> FEATURE_HANDLES = new HashMap<>(); //All handles, despite being internal/public!
//////        for(var fe : build2.features.values()) {
////////            var feature_name = fe.getFeatureInterfaceName();
////////            objects.add(new OBJECT_FEATURE(feature_name, Stream.of(fe.depends).filter((a)->!a.isEmpty()).toList()));
////////            HashMap<String, OBJECT_HANDLE> handles = new HashMap<>(); //Temporary handle objects
////////            handles.put("", new OBJECT_HANDLE(null, new ArrayList<>(), null, List.of(feature_name), "", fe)); //Static methods
////////            FEATURE_HANDLES.put(fe, handles); //handles of all features
////////            for(var ref : fe.refs) {
////////                for(var str : ref.types) {
////////                    var type = (TYPE)build2.types.get(str);
////////                    if(type == null)
////////                        throw new IllegalStateException(String.format("Type %s not found, required by feature %s", str, fe.name));
////////                    if(type instanceof HANDLE handle) { //When a new handle was added
////////                        handles.put(handle.name, new OBJECT_HANDLE(null, new ArrayList<>(), null, List.of(feature_name), handle.name, fe)); //Create new handle object class
////////                    }
////////                }
////////                outr:
////////                for(var str : ref.commands) {
////////                    var comm = (COMMAND)build2.commands.get(str);
////////                    if(comm == null)
////////                        throw new IllegalStateException(String.format("Command %s not found, required by feature %s", str, fe.name));
////////                    if(!comm.params().isEmpty()) {
////////                        var arg = comm.params().getFirst();
////////                        var tt = build2.types.get(arg.type());
////////                        if(tt != null) {
////////                            if(tt instanceof HANDLE handle) {
////////                                if(!handles.containsKey(handle.name))
////////                                    handles.put(handle.name, new OBJECT_HANDLE(null, new ArrayList<>(), null, List.of(feature_name), handle.name, fe)); //Create new handle object class
////////                                handles.get(handle.name).commands.add(comm);
////////                                continue outr;
////////                            }
////////                        }
////////                    }
////////                    //Static method
////////                    handles.get("").commands.add(comm);
////////                }
////////            }
//////        }
////        { //FEATURES######################################################################
////            { //populating feature children
////                features.forEach((a, b) -> {
////                    for (var r : b.depends) {
////                        if (!r.isEmpty())
////                            features.get(r).childs.add(b);
////                    }
////                });
////            }
////            features.forEach((a, b) -> { //Feature dependency resolving and implementation
////                if (b.apitype.equalsIgnoreCase("internal")) //Ignore internal features
////                    return;
////                var ress = new ArrayList<FEATURE>();
////                var direct = collectParents(features, b, ress);
////                IO.println("FEATURE " + b.name + " has direct dependency: " + (direct == null ? "null" : direct.name) + " and to-implement interfaces: " + ress.stream().map(FEATURE::name).toList());
////                for (var fe : ress) {
////                    b.refs.addAll(fe.refs);
////                }
////                b.directChild[0] = direct;
////            });
////            features.entrySet().removeIf((a) -> a.getValue().apitype.equalsIgnoreCase("internal")); //Remove all internal features
////
////            final HashMap<String, OBJECT_HANDLE>[] FEATURE_PAST_HANDLES = new HashMap[]{new HashMap<>()};
////            final String[] FEATURE_PAST_STATIC_CONTAINER = new String[1];
////            features.values().stream()//Sort features by version
////                    .sorted((a, b)-> (int) Math.signum(Double.parseDouble(a.number)-Double.parseDouble(b.number)))
////                    .forEach((feature) -> { //Transform temp handle-objects to extended ones
////                        IO.println("Feature " + feature.number + " " + feature.api + " " + feature.name);
////                        final String featurePackName = feature.getFeaturePacketName();
////                        final String static_name = "VK"+feature.number.replace(".", "");
////                        objects.add(new OBJECT_PACKAGE_INFO(featurePackName+"/package-info"));
//////                b.forEach((c, d) -> { //For every handle
//////                    if (c.isEmpty()) {//Static methods
//////                        var nm = "VK" + a.number.replaceAll("[^0-9]", "");
//////                        List<FORMAT> formats = new ArrayList<>();
//////                        HashMap<String, String> enumValues = new HashMap<>();
//////                        //TODO
//////                        for (var ref : a.refs) {
//////                            for (var frm : ref.formats)
//////                                formats.add((FORMAT) build2.formats.get(frm));
//////                        }
//////                        objects.add(new OBJECT_STATIC(nm, d.commands, formats, enumValues, direct == null ? null : "VK" + directChild.number.replaceAll("[^0-9]", ""), d.impls, nm, null));
//////                    } else //handle methods
//////                        objects.add(new OBJECT_HANDLE(a.getFeaturePacketName() + "/" + c, d.commands, direct == null ? null : PACKAGE + '.' + directChild.getFeaturePacketName() + '.' + c, d.impls.stream().map((str) -> PACKAGE + '.' + str).toList(), d.name, null));
//////                });
////                        List<COMMAND> static_commands = new ArrayList<>();
////                        List<ENUM> static_enums = new ArrayList<>();
////                        List<FORMAT> static_formats = new ArrayList<>();
////                        HashMap<String, OBJECT_HANDLE> handles = new HashMap<>();
////                        for (var ref : feature.refs) {
////                            for(var com : ref.commands) {
////                                var command = (COMMAND)build2.commands.get(com);
////                                if(!command.params.isEmpty()) {
////                                    var typ = command.params.getFirst().type;
////                                    if(build2.types.containsKey(typ)) {
////                                        if(!handles.containsKey(typ)) {
////                                            var parent = FEATURE_PAST_HANDLES[0].get(typ);
////                                            var obh = new OBJECT_HANDLE(String.format("%s/%s", featurePackName, typ), new ArrayList<>(), parent == null ? null : pathToPacket(parent.path()), List.of(), typ, FEATURE_PAST_HANDLES[0], feature);
////                                            objects.add(obh);
////                                            handles.put(typ, obh);
////                                            FEATURE_PAST_HANDLES[0].put(typ, obh);
////                                        }
////                                        handles.get(typ).commands.add(command);
////                                        continue;
////                                    }
////                                }
////                                //Static commands
////                            }
////                            for (var typestr : ref.types) {
////                                var type = build2.types.get(typestr);
////                                if(type instanceof HANDLE handle) {
////                                    if(handles.containsKey(handle.name)) //Only add new handle if it wouldd'nt be present otherwise
////                                        continue;
////                                    var parent = FEATURE_PAST_HANDLES[0].get(handle.name);
////                                    var obh = new OBJECT_HANDLE(String.format("%s/%s", featurePackName, handle.name), new ArrayList<>(), parent == null ? null : pathToPacket(parent.path()), List.of(), handle.name, FEATURE_PAST_HANDLES[0], feature);
////                                    objects.add(obh);
////                                    FEATURE_PAST_HANDLES[0].put(handle.name, obh);
////                                } else if (type instanceof STRUCT_TYPE structure)
////                                    objects.add(new OBJECT_STRUCTURE(featurePackName + "/struct/" + structure.name, structure.members, null, List.of(), structure.name, feature));
////                                else if (type instanceof FUNC_POINTER(String name, COMMAND descrp)) {
////                                    objects.add(new OBJECT_FUNCPOINTER(String.format("%s/call/%s", featurePackName, name), descrp, null, List.of(), name, feature));
////                                }
////                            }
////                            ref.enums.forEach((enumName) -> {
//////                        if (addition == null) {
//////                            IO.println("Unknown ENUM " + enumName);
//////                            return;
//////                        }
//////                        objects.add(new OBJECT_ENUM(String.format("%s/%s", featurePackName, addition.name), addition., null, List.of(), addition.name, null));
////                            });
//////                for(var str : ref.enums) {
//////                    var en = (ENUM)build2.enums.get(str);
//////                    objects.add(new OBJECT_ENUM(String.format("%s/%s/%s", base, ext.name, en.name), en.values, null, List.of(), en.name, null));
//////                }
////                            objects.add(new OBJECT_STATIC("VK"+feature.number.replace(".", ""), static_commands, static_formats, static_enums, FEATURE_PAST_STATIC_CONTAINER[0], List.of(), static_name, FEATURE_PAST_HANDLES[0], feature));
////                            FEATURE_PAST_STATIC_CONTAINER[0] = static_name;
////                            FEATURE_PAST_HANDLES[0] = (HashMap<String, OBJECT_HANDLE>) FEATURE_PAST_HANDLES[0].clone();
////                        }
////            });
////        }
//////        {   //EXTENSIONS ####################################################
//////            //Sorting by extension
//////            build2.types.forEach((a, b) -> { //resolving packets/aliases
//////                getAuthor(a).types.put(a, (TYPE) b);
//////            });
//////            build2.commands.forEach((a, b) -> { //resolving packets/aliases
//////                getAuthor(a).commands.put(a, (COMMAND) b);
//////            });
//////            build2.formats.forEach((a, b) -> { //resolving packets
//////                getAuthor(a).formats.put(a, (FORMAT) b);
//////            });
//////            build2.enums.forEach((a, b) -> { //resolving packets
//////                getAuthor(a).enums.put(a, (ENUM) b);
//////            });
////////        build2.enum_values.forEach((a, b)->{ //Skipping enum values
////////            getAuthor(a).enum_values.put(a, (ENUM_VALUE) b);
////////        });
//////            build2.extensions.forEach((a, b) -> { //resolving packets
//////                getAuthorEXT(a).extensions.put(a, (EXTENSION) b);
//////            });
//////            {//Generate error classes
//////                ((ENUM) build2.enums.get("VkResult")).values.forEach((a) -> {
//////                    var c = a.name;
//////                    if (!c.startsWith("VK_ERROR_"))
//////                        return;
////////                    IO.println(a.name);
//////                    objects.add(new OBJECT_ERROR(formatErrorName(c)));
//////                });
//////            }
//////            packets.forEach((base, b) -> {
////////            IO.println("Found packet " + base + " ##############################");
////////            IO.println(String.format("%s Types, %s Commands, %s enums, %s formats, %s extensions", b.types.size(), b.commands.size(), b.enums.size(), b.formats.size(), b.extensions.size()));
////////            IO.println(String.format("Author: %s, contact: %s", b.author, b.contact));
//////                if (base.isEmpty()) {
//////                    if (!b.extensions.isEmpty()) {
//////                        IO.print("Unknown extensions: ");
//////                        for (var d : b.extensions.values())
//////                            IO.print(d.name + " ");
//////                        IO.println();
//////                    }
//////                    return;
//////                }
//////
//////                if (WRITE_EXTENSIONS)
//////                    b.extensions.forEach((n, ext) -> {
//////                        var cmds = new ArrayList<COMMAND>();
//////                        var formats = new ArrayList<FORMAT>();
//////                        HashMap<String, String> enumValues = new HashMap<>();
//////                        for (var ref : ext.refs) {
//////                            for (var c : ref.commands)
//////                                cmds.add((COMMAND) build2.commands.get(c));
//////                            for (var str : ref.types) {
//////                                var typ = build2.types.get(str);
//////                                if (typ instanceof HANDLE handle)
//////                                    objects.add(new OBJECT_HANDLE(String.format("%s/%s/%s", base, ext.name, handle.name), cmds, null, List.of(), handle.name, null));
//////                                else if (typ instanceof STRUCT_TYPE structure)
//////                                    objects.add(new OBJECT_STRUCTURE(String.format("%s/%s/struct/%s", base, ext.name, structure.name), structure.members, null, List.of(), structure.name, null));
//////                                else if (typ instanceof FUNC_POINTER(String name, COMMAND descrp)) {
//////                                    objects.add(new OBJECT_FUNCPOINTER(String.format("%s/%s/call/%s", base, ext.name, name), descrp, null, List.of(), name, null));
//////                                }
//////                            }
//////                            for (var str : ref.enums) {
//////                                var asdta = str.split("::");
//////                                var tete = asdta[1].split("->");
//////                                var enumsName = asdta[0];
//////                                var valueName = tete[0];
//////                                var val = tete.length == 2 ? tete[1] : null;
//////                                var en = (ENUM) build2.enums.get(enumsName);
//////                                if (en == null)
//////                                    enumValues.put(valueName, val);
//////                                else
//////                                    objects.add(new OBJECT_ENUM(String.format("%s/%s/%s", base, ext.name, enumsName), en.values, enumsName, List.of(), en.name, null));
//////                            }
//////                            for (var form : ref.formats)
//////                                formats.add((FORMAT) build2.formats.get(form));
//////                        }
//////                        objects.add(new OBJECT_STATIC(String.format("%s/%s", base, ext.name), cmds, formats, null, null, List.of(), n, null));
//////                    });
////////            b.types.forEach((c, d)->{
////////                var type = (TYPE)d;
////////                if(type instanceof HANDLE) {
////////                    objects.add(new OBJECT_HANDLE(base+"/"+c, List.of(), null, List.of(), c, null));
////////                }
////////            });
//////            });
//////        }
////
////        IO.println(String.format("Compiled %s files!", objects.size()));
//////        System.exit(0);
////
////
////        Path finalRes = res.toAbsolutePath();
////        IO.println("Writing generated classes into " + finalRes);
////        objects.forEach((b)->{
////            String subpath = b.path();
////            if(subpath.startsWith("/"))
////                subpath = subpath.substring(1);
////            var file = finalRes.resolve(String.format("%s.java", subpath));
////            var fold = file.getParent();
////            if(!Files.exists(fold)) {
////                try {
////                    Files.createDirectories(fold);
////                } catch (IOException e) {
////                    throw new RuntimeException(e);
////                }
////            }
////            if(!Files.exists(file)) {
////                try {
////                    Files.createFile(file);
////                } catch (IOException e) {
////                    throw new RuntimeException(e);
////                }
////            }
////
////            try (PrintWriter pw = new PrintWriter(new BufferedWriter(new FileWriter(file.toFile())))){
////                final var className = subpath.substring(subpath.lastIndexOf('/')+1);
////                int i = subpath.lastIndexOf('/');
////                final var packetpath = i == -1 ? "" : "/"+subpath.substring(0, i);
////                b.write(pw, packetpath, className);
////
////                pw.flush();
////            } catch (IOException e) {
////                throw new RuntimeException(e);
////            }
////
////        });
////
////    }
//
////    static String pathToPacket(String str) {
////        if(str.startsWith("/"))
////            str = str.substring(1);
////        return PACKAGE+"."+str.replace('/', '.');
////    }
//
//    static String formatErrorName(String nam){
//        nam = nam.substring(9);
//        StringBuilder sb = new StringBuilder();
//        boolean wrd = true;
//        for(int i = 0; i < nam.length(); i++) {
//            var c = nam.charAt(i);
//            if(c == '_'){
//                wrd = true;
//                continue;
//            }
//            if(wrd) {
//                sb.append(Character.toUpperCase(c));
//                wrd = false;
//            } else sb.append(Character.toLowerCase(c));
//        }
//        sb.append("Exception");
//        return sb.toString();
//    }
//
//
//    static void collectAll(HashMap<String, FEATURE> featuremap,FEATURE current, List<FEATURE> collector) {
//        collector.add(current);
//        for(var a : current.depends) {
//            if(a.isEmpty())
//                continue;
//            collectAll(featuremap, featuremap.get(a), collector);
//        }
//    }
//
//    static FEATURE collectParents(HashMap<String, FEATURE> featuremap, FEATURE current, List<FEATURE> res) {
//        var all = new ArrayList<FEATURE>();
//        collectAll(featuremap, current, all);
//        all.remove(current);
//
//        FEATURE resu = null;
//        for(var a : current.depends) {
//            if(a.isEmpty())
//                continue;
//            var f = featuremap.get(a); //Should not be null!
//            if(!f.apitype.equalsIgnoreCase("internal")) {
//                resu = f;
//                break;
//            }
//        }
//        //resu is null when it has no public dependencies!
//        if(resu == null) {
//            res.addAll(all); //Add all private interfaces. they belong to it now.
//            return null;
//        }
//        var subtract = new ArrayList<FEATURE>();
//        collectAll(featuremap, resu, subtract);
//        all.removeAll(subtract); //Some list-math
//        res.addAll(all);
//        return resu;
//    }
//
//    static Object resolveAlias(Map<String, Object> map, String key) {
//        var d = map.get(key);
//        if(d == null) {
//            throw new IllegalStateException("Unknown ALIAS " + key + "!");
//        }
//        if(d instanceof ALIAS alias) {
//            return resolveAlias(map, alias.alias);
//        }
//        return d;
//    }
//
//    static PACKET getAuthor(String name) {
//        for(var d : packets.values())
//            if(d.name != null)
//                if(name.endsWith(d.name))
//                    return d;
//        return packets.get("");
//    }
//
//    static PACKET getAuthorEXT(String name) {
//        int a = name.indexOf('_', 4);
//        var d = packets.get(name.substring(3, a));
//        if(d == null)
//            d = packets.get("");
//        return d;
//    }
//
//    static Element traverse(Element e, String s) {
//        return traverse(e, s.split("/"), 0);
//    }
//
//    static Element traverse(Element e, String[] path, int indx) {
//        var ee = e.getChildNodes();
//        int i;
//        for(i = 0; i < ee.getLength(); i++) {
//            var itm = ee.item(i);
//            if(itm instanceof Element el)
//                if(el.getTagName().contentEquals(path[indx])) {
//                    if(indx == path.length-1)
//                        return el;
//                    else
//                        return traverse(e, path, indx++);
//                }
//        }
//        throw new IllegalStateException(String.format("Tag %s not found in %s! Available: %s", path[indx], e.getTagName(), childrenStrig(e)));
//    }
//
//    static void forEveryChildElement(Node node, Consumer<Element> children) {
//        var lst = node.getChildNodes();
//        for(int i = 0; i < lst.getLength(); i++) {
//            var itm = lst.item(i);
//            if(itm instanceof Element element) {
//                try{
//                    children.accept(element);
//                } catch(RuntimeException e){
//                    throw new RuntimeException(String.format("Exception @ iteration %s (%s)", i, childrenStrig(element)), e);
//                }
//            }
//        }
//    }
//
//    static void forEveryChildElement(Node node, Consumer<Element> children, String tag) {
//        var lst = node.getChildNodes();
//        for(int i = 0; i < lst.getLength(); i++) {
//            var itm = lst.item(i);
//            if(itm instanceof Element element) {
//                if(element.getTagName().contentEquals(tag))
//                    try{
//                        children.accept(element);
//                    } catch(RuntimeException e){
//                        throw new RuntimeException(String.format("Exception @ iteration %s (%s)", i, childrenStrig(element)), e);
//                    }
//            }
//        }
//    }
//
//    static String childrenStrig(Element e){
//        var c = e.getChildNodes();
//        Node[] nodes = new Node[c.getLength()];
//        for(int i = 0; i < c.getLength(); i++)
//            nodes[i] = c.item(i);
//        var d = e.getAttributes();
//        Node[] dnodes = new Node[d.getLength()];
//        for(int i = 0; i < d.getLength(); i++)
//            dnodes[i] = d.item(i);
//        return Arrays.toString(Stream.of(nodes).map(Node::getNodeName).toArray())+"/"+Arrays.toString(Stream.of(dnodes).map(Node::toString).toArray());
//    }
//
//}
