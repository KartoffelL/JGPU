package io.github.kartoffell;

import antlr.CParser;
import io.github.kartoffell.objs.AnnotationFile;
import io.github.kartoffell.objs.InterfaceFile;

import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;

public class MemberExractor {

    protected Extractor parent;

    HashMap<String, InterfaceFile.MEMBER> typedef_table; //For resolving any types that won't end up in the generated code
    HashMap<String, NameableWritable<?>> type_table;
    HashMap<String, Extractor.TYPE> type_type_table;

    /**
     * Returns the resolved type when it resovles to a primitive, otherwise it just returns the given type.
     *
     * @param aalias
     * @return
     */
    public String resolveTypeAlias(String aalias, boolean force) {
        int asd = 0;
        String alias = aalias;
        while(typedef_table.containsKey(alias)) {
            var typ = typedef_table.get(alias);
            if(typ.isPointer()) //If current alias resolves to some pointer, just return the alias
                return alias;
            alias = typ.getType();
            asd++;
            if(asd > 1000)
                IO.println("WARNING, potential recursion: " + alias);
        }
        return (parent.isPrimitive(alias, false)||force) ? alias : aalias;
    }

    public InterfaceFile.MEMBER resolveIfPointer(String aalias) {
        int asd = 0;
        String alias = aalias;
        while(typedef_table.containsKey(alias)) {
            var typ = typedef_table.get(alias);
            if(typ.isPointer()) //If current alias resolves to some pointer, just return the alias
                return typ;
            alias = typ.getType();
            asd++;
            if(asd > 1000)
                IO.println("WARNING, potential recursion: " + alias);
        }
        return null;
    }

    public void translateType(InterfaceFile.MEMBER member) {
        var typ = type_type_table.get(member.getType());
        if(typ == Extractor.TYPE.CALLBACK) //Callbacks are always a pointer!
            member.setPointer(true);
        String type = member.getType();
        var javaType = switch (type) { //All known primitive types. Results in one of the java primitives or void
            case "__int64", "int64_t", "long long"-> "long";
            case "__int32", "int32_t"-> "int";
            case "__int16", "int16_t"-> "short";
            case "__int8", "int8_t"-> "byte";
            case "uint64_t"-> "long";
            case "uint32_t"-> "int";
            case "uint16_t"-> "short";
            case "uint8_t"-> "byte";
            case "size_t"-> "long";
            case "float"-> "float";
            case "double"-> "double";
            case "bool", "_Bool"-> "boolean";
            case "char"-> "byte";
            case "void"-> "void";
            default -> type;
        };
        if (member.isPointer()) { //Is pointer/Array
            if(typ == null || type.equalsIgnoreCase("void") || type.equalsIgnoreCase("MemorySegment")) { //eg. arrays, custom data
                member.setType("MemorySegment"); //Some unknown type/external stuff, unknown object/data/address
                return ;
            } else if(parent.isPrimitive(javaType, false)) { //Some kind of java primitive array
//                member.setType(Character.toUpperCase(javaType.charAt(0))+javaType.substring(1)+"Buffer"); //Some primitive array/pointer of data
                member.setType("MemorySegment");
                return;
            }
            else if(typ == Extractor.TYPE.STRUCT || typ == Extractor.TYPE.CALLBACK) {
                //Pointer/Inline conversion is handled automatically downstream
                return;
            }
            else if(typ == Extractor.TYPE.ENUM) {
                member.getTypes().add(member.getType());
                member.setType(parent.EnumArray.getName());

                return;
            }else if(typ == Extractor.TYPE.HANDLE) { //Since handles and callbacks are always pointers, in this case they're pointers to pointers!
                member.getTypes().add(member.getType());
                member.setType(parent.PointerArray.getName());
                return;
            }
            throw new IllegalStateException("Unexpected value " + typ + " as Pointer!");
        }
        // primitive mappings
        member.setType(javaType);
    }

    public void resolveType(InterfaceFile.MEMBER member) {
        if (type_table.get(member.getType()) instanceof AnnotationFile ann) {
            member.getAnnotations().put(ann, Map.of());
        }
        member.setType(resolveTypeAlias(member.getType(), false));
        //####################
        translateType(member);
    }

    public InterfaceFile.MEMBER parseMember(CParser.DeclarationContext ctx) {
        String type = extractType(ctx.declarationSpecifiers());
        if (type == null)
            throw new IllegalStateException("Failed to resolve type: " + ctx.getText());
        if (ctx.initDeclaratorList() == null)
            return null;

        for (var decl : ctx.initDeclaratorList().initDeclarator()) {
            var d = decl.declarator();
            if (d == null) continue;

            String name = extractName(d);
            boolean pointer = hasPointer(d);
            boolean array = isArray(d);

            var mem = new InterfaceFile.MEMBER(type, cleanName(name));
            mem.setPointer(pointer);
            mem.setArray(array);
            return mem;
        }

        return null;
    }

    public InterfaceFile.MEMBER parseMember(CParser.MemberDeclarationContext ctx) {
        String type = extractType(ctx.specifierQualifierList());
//        IO.println("############## " + ctx.getText());
//        IO.println(type);
        if (type == null)
            throw new IllegalStateException("Failed to resolve member type: " + ctx.getText());

        if (ctx.memberDeclaratorList() == null)
            return null;

        for (var decl : ctx.memberDeclaratorList().memberDeclarator()) {
            var d = decl.declarator();
            if (d == null) continue;

            String name = extractName(d);
            boolean pointer = hasPointer(d);
            boolean array = isArray(d);

            var mem = new InterfaceFile.MEMBER(type, cleanName(name));
            mem.setPointer(pointer);
            mem.setArray(array);
            mem.setDocumentation(mem.toString());
//            IO.println(mem);
//            IO.println(mem);
            return mem;
        }

        return null;
    }

    public InterfaceFile.MEMBER parseParameter(CParser.ParameterDeclarationContext ctx) {
        String type = extractType(ctx.declarationSpecifiers());
        if (type == null)
            throw new IllegalStateException("Failed to resolve parameter type: " + ctx.getText());

        if (ctx.declarator() == null) {
            if(type.equalsIgnoreCase("void"))
                return null;
            return new InterfaceFile.MEMBER(type, null);
        }

        var d = ctx.declarator();

        String name = extractName(d);
        boolean pointer = hasPointer(d);
        boolean array = isArray(d);

        var mem = new InterfaceFile.MEMBER(type, cleanName(name));
        mem.setPointer(pointer);
        mem.setArray(array);

        return mem;
    }

    private String extractType(CParser.DeclarationSpecifiersContext ctx) {
        if (ctx == null) return null;

        for (var spec : ctx.declarationSpecifier().reversed()) {
            var t = extractType(spec.typeSpecifier());
            if (t != null) return t;
        }
        return null;
    }

    private String extractType(CParser.SpecifierQualifierListContext ctx) {
        if (ctx == null) return null;

        for (var spec : ctx.typeSpecifierQualifier()) {
            var t = extractType(spec.typeSpecifier());
            if (t != null) return t;
        }
        return null;
    }

    private String extractType(CParser.TypeSpecifierContext ctx) {
        if (ctx == null) return null;

        if (ctx.typedefName() != null)
            return ctx.typedefName().getText();

        var su = ctx.structOrUnionSpecifier();
        if (su != null && su.Identifier() != null)
            return su.Identifier().getText();

        return ctx.getText(); // fallback (int, float, etc.)
    }

    private String extractName(CParser.DeclaratorContext ctx) {
        if (ctx == null) return null;

        var direct = ctx.directDeclarator();
        if (direct == null) return null;

        if (direct.Identifier() != null)
            return direct.Identifier().getText();

        // handle nested declarators: (*a), etc.
        if (direct.declarator().directDeclarator() != null)
            return extractNameFromDirect(direct.declarator().directDeclarator());

        return null;
    }

    private String extractNameFromDirect(CParser.DirectDeclaratorContext ctx) {
        if (ctx.Identifier() != null)
            return ctx.Identifier().getText();

        if (ctx.declarator().directDeclarator() != null)
            return extractNameFromDirect(ctx.declarator().directDeclarator());

        return null;
    }

    private boolean hasPointer(CParser.DeclaratorContext ctx) {
        return ctx.pointer() != null && !ctx.pointer().isEmpty();
    }

    private boolean isArray(CParser.DeclaratorContext ctx) {
        if (ctx == null) return false;
        return hasArray(ctx.directDeclarator());
    }

    private boolean hasArray(CParser.DirectDeclaratorContext ctx) {
        if (ctx == null) return false;

        if (ctx.getText().contains("["))
            return true;
        if(ctx.declarator() != null)
        if (ctx.declarator().directDeclarator() != null)
            return hasArray(ctx.declarator().directDeclarator());

        return false;
    }

    private int tc = 0;
    private String cleanName(String name) {
        if (name == null) return "arg"+(tc++);
        return name.replace("*", "").replace("[]", "");
    }

}
