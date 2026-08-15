package io.github.kartoffell.objs;

import io.github.kartoffell.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.stream.Collectors;

public class InterfaceFile extends Documented implements NameableWritable<Object>, ImportProducer {

    public static InterfaceFile of(String packet, String name) {
        return new InterfaceFile(packet, name);
    }


    protected String getIntrfc(boolean impl) {
        return (!getInterfaces().isEmpty() ? ((impl?" implements ":" extends ") + getInterfaces().entrySet()
                .stream().map(
                        (a)->a.getValue().isEmpty()
                                ?(a.getKey().getAbsoluteName())
                                :a.getKey().getAbsoluteName()+"<"+String.join(", ", a.getValue())+">"
                )
                .collect(Collectors.joining(", "))) : "");
    }
    protected String getModifiers() {
        return (isPublicAPI() ? "public " : "") + (isStatic() ? "static " : "") + (isAbstract() ? "abstract " : "");
    }

    @Override
    public void write(WhitespacedPrintWriter writer, Object data) {
        if(getDirectParent()!=null && !getInterfaces().isEmpty())
            throw new IllegalStateException("Interface classes cannot use direct parent and interfaces at the same time!");
        printMeta(writer);
        writer.println(getModifiers() + "interface " + getName() + (!typeParams.isEmpty()?("<"+String.join(", ", typeParams)+">"):"")
        + getIntrfc(false)
        + (getDirectParent() != null ? (" extends " + getDirectParent().getAbsoluteName()
        +(!directParentTypes.isEmpty()?("<"+String.join(", ", directParentTypes)+">"):"")
        ) : "")
            + "{");
        writer.push();
        for(var f : getSubClasses()) {
            f.write(writer, null);
            writer.println();
        }
        for(var f : getFields()) {
            f.write(writer, null);
            writer.println();
        }
        for(var f : getFunctionDeclarations()) {
            f.write(writer, this);
            writer.println();
        }
        writer.pop();
        writer.println("}");
    }

    public static class MEMBER extends Documented implements Writable<Object>{


        public static ClassFile.MEMBER of(MEMBER member) {
            var res = new ClassFile.MEMBER(member.type, member.name);
            res.setArray(member.isArray);
            res.setPointer(member.isPointer);
            res.getTypes().addAll(member.getTypes());
            res.setDocumentation(member.getDocumentation());
            res.getAnnotations().putAll(member.getAnnotations());
            return res;
        }
        public static MEMBER of(String type) {
            return new MEMBER(type, null);
        }
        public static MEMBER of(String type, String name) {
            return new MEMBER(type, name);
        }

        protected String type, name;
        protected List<String> types = new ArrayList<>();
        protected boolean isPointer, isArray, isFinal;
        protected JavaTypeGenerator.JavaType javaType;

        public MEMBER(String type, String name) {
            this.type = type;
            this.name = name;
        }

//        public boolean isPrimitive() {
//            return Extractor.isPrimitive(type);
//        }

        public static void writeFields(WhitespacedPrintWriter writer, List<MEMBER> fields, String...identifiers) {
            StringBuilder s = new StringBuilder();
            for(var d : identifiers)
                s.append(d).append(" ");
            for(var member : fields) {
                member.printMeta(writer);
                writer.println(s+member.getFullType()+" "+member.name+";");
            }
        }
        public static void writeParameters(WhitespacedPrintWriter writer, List<? extends MEMBER> fields, String...identifiers) {
            String s = String.join(" ", identifiers);
            int rem = fields.size();
            for(var member : fields) {
                member.writeAnnotations(writer);
                if(member.isFinal)
                    writer.write("final ");
                writer.write(member.getFullType()+" "+member.name);
                rem--;
                if(rem>0)
                    writer.print(", ");
            }
        }

        @Override
        public void write(WhitespacedPrintWriter writer, Object data) {
            writer.print((data==null?"":data)+getFullType()+" "+name);
        }

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public String getType() {
            return type;
        }
        public String getFullType() {
            return type+(types.isEmpty() ? "" : ('<'+String.join(", ", types)+'>'));
        }

        public boolean isPointer() {
            return isPointer;
        }

        public boolean isArray() {
            return isArray;
        }

        public MEMBER setArray(boolean array) {
            isArray = array;
            return this;
        }

        public MEMBER setPointer(boolean pointer) {
            isPointer = pointer;
            return this;
        }

        public boolean isFinal() {
            return isFinal;
        }

        public MEMBER setFinal(boolean aFinal) {
            isFinal = aFinal;
            return this;
        }

        public void setType(String type) {
            this.type = type;
        }

        public List<String> getTypes() {
            return types;
        }

        public JavaTypeGenerator.JavaType getJavaType() {
            return javaType;
        }

        public void setJavaType(JavaTypeGenerator.JavaType javaType) {
            this.javaType = javaType;
        }

        @Override
        public String toString() {
            StringBuilder res = new StringBuilder();
            if(isFinal)
                res.append("final ");
            res.append(getFullType());
            if(isArray)
                res.append("[]");
            if(name != null)
                res.append(" ").append(name);
            if(isPointer)
                res.append('*');
            return res.toString();
        }
    }

    public static class FUNCTION_DECL extends Documented implements Writable<Object>, ImportProducer{

        public static FUNCTION_DECL of(String name, MEMBER ret, String[] modifiers, String[] typeArgs, MEMBER...members) {
            var r = new FUNCTION_DECL(name, ret);
            if(modifiers != null)
                for(var m : modifiers)
                    r.modifiers.add(m);
            if(typeArgs != null)
                for(var m : typeArgs)
                    r.typeArgs.add(m);
            for(var m : members)
                r.members.add(m);
            return r;
        }

        private final List<MEMBER> members = new ArrayList<>();
        private final List<String> typeArgs = new ArrayList<>();
        private final List<String> modifiers = new ArrayList<>();
        private final List<String> excepptions = new ArrayList<>();
//        private final List<Object> imports = new ArrayList<>();
        private final String name;
        private final MEMBER ret;

        public FUNCTION_DECL(String name, MEMBER ret) {
            this.name = name;
            this.ret = ret;
        }

        public List<MEMBER> getMembers() {
            return members;
        }

        public List<String> getTypeArgs() {
            return typeArgs;
        }

        public List<String> getModifiers() {
            return modifiers;
        }

        public List<String> getExcepptions() {
            return excepptions;
        }


        //        public List<Object> getImports() {
//            return imports;
//        }

        public String getName() {
            return name;
        }

        public MEMBER getReturnType() {
            return ret;
        }

        @Override
        public void write(WhitespacedPrintWriter writer, Object data) {
            printMeta(writer);
            writer.printWhite();
            for(var mod : modifiers)
                writer.print(mod+" ");
            if(!typeArgs.isEmpty()) {
                writer.print("<"+String.join(", ", typeArgs)+"> ");
            }
            if(ret != null) writer.print(ret.getFullType()+" ");
            if(name != null) {
                writer.print(name + "(");
                InterfaceFile.MEMBER.writeParameters(writer, members);
                writer.print(")");
            }
            if(!excepptions.isEmpty()) {
                writer.print(" throws " + String.join(", ", excepptions));
            }
            writeBody(writer);
        }
        protected void writeBody(WhitespacedPrintWriter writer) {
            writer.write(";\n");
        }

//        @Override
//        public void collectImports(List<String> imports) {
//            for(var dd : this.imports)
//                if(dd instanceof NameableWritable<?> d)
//                    imports.add(d.getPacket()+"."+d.getName());
//                else
//                    imports.add(dd.toString());
//        }
    }

    protected List<FUNCTION_DECL> declr = new ArrayList<>();
    protected String packet = null, name = null;
    protected InterfaceFile directParent = null;
    protected List<String> directParentTypes = List.of();
    protected HashMap<InterfaceFile, List<CharSequence>> interfaceFiles = new HashMap<>(); //Interface -> to implement types
    protected List<String> typeParams = new ArrayList<>();
//    protected List<Object> imports = new ArrayList<>();
    protected boolean publicAPI = true, abstrac = false, stati = false;

    protected List<ClassFile.FIELD> fields = new ArrayList<>();
    protected List<NameableWritable<?>> subClasses = new ArrayList<>();

    public InterfaceFile(String packet, String name) {
        if(packet != null)
            if(packet.startsWith(".")||packet.endsWith("."))
                throw new IllegalStateException("Illegal package name! " + packet + " of " + name);
        this.packet = packet;
        this.name = name;
    }


//    @Override
//    public void collectImports(List<String> imports) {
//        for(var dd : this.imports)
//            if(dd instanceof NameableWritable<?> d)
//                imports.add(d.getPacket()+"."+d.getName());
//            else
//                imports.add(dd.toString());
//        for(var f : getFunctionDeclarations())
//            f.collectImports(imports);
//    }

    public List<FUNCTION_DECL> getFunctionDeclarations() {
        return declr;
    }

    public FUNCTION_DECL getFunctionDeclarationByName(String name) {
        for (FUNCTION_DECL function : getFunctionDeclarations()) {
            if(function.getName().equals(name))
                return function;
        }
        return null;
    }

    public InterfaceFile getDirectParent() {
        return directParent;
    }

    public List<String> getDirectParentTypes() {
        return directParentTypes;
    }

    public void setDirectParent(InterfaceFile directParent, List<String> typeResolve) {
        this.directParent = directParent;
        this.directParentTypes = typeResolve == null ? List.of() : List.copyOf(typeResolve);
    }

    public HashMap<InterfaceFile, List<CharSequence>> getInterfaces() {
        return interfaceFiles;
    }

    public List<ClassFile.FIELD> getFields() {
        return fields;
    }
    public ClassFile.FIELD getFieldRec(final String name) {
        for(var d : fields)
            if(d.getName().equals(name))
                return d;
        if(directParent != null)
            return directParent.getFieldRec(name);
        for(var d : interfaceFiles.keySet()) {
            final var r = d.getFieldRec(name);
            if(r != null)
                return r;
        }
        return null;
    }
    public ClassFile.FIELD getField(final String name) {
        for(var d : fields)
            if(d.getName().equals(name))
                return d;
        return null;
    }
    public List<NameableWritable<?>> getSubClasses() {
        return subClasses;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public void setPacket(String packet) {
        this.packet = packet;
    }

    public String getPacket() {
        return packet;
    }

    public String getAbsoluteName() {
        return packet == null ? name : packet+"."+name;
    }

    public List<String> getTypeParameters() {
        return typeParams;
    }

    public boolean isPublicAPI() {
        return publicAPI;
    }

    public void setPublicAPI(boolean publicAPI) {
        this.publicAPI = publicAPI;
    }

//    public List<Object> getImports() {
//        return imports;
//    }

    public void setAbstract(boolean abstrac) {
        this.abstrac = abstrac;
    }

    public boolean isAbstract() {
        return abstrac;
    }

    public void setStatic(boolean stati) {
        this.stati = stati;
    }

    public boolean isStatic() {
        return stati;
    }

    @Override
    public String toString() {
        return String.format("[%s/%s]", packet, name);
    }
}
