package io.github.kartoffell.objs;

import io.github.kartoffell.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

public class ClassFile extends InterfaceFile {

    public static ClassFile of(String packet, String name) {
        return new ClassFile(packet, name);
    }

    public static class FUNCTION extends FUNCTION_DECL{

        public static FUNCTION_DECL of(String name, MEMBER ret, String[] modifiers, String[] typeArgs, MEMBER...members) {
            return of(name, ret, modifiers, typeArgs, members, null);
        }

        public static FUNCTION of(String name, MEMBER ret, String[] modifiers, String[] typeArgs, MEMBER[] members, Writable<?> writ) {
            var r = new FUNCTION(name, ret, writ);
            if(modifiers != null)
                for(var m : modifiers)
                    r.getModifiers().add(m);
            if(typeArgs != null)
                for(var m : typeArgs)
                    r.getTypeArgs().add(m);
            if(members != null)
                for(var m : members)
                    r.getMembers().add(m);
            return r;
        }

        private Writable<?> writable;
        private List<MEMBER> staticMembers = new ArrayList<>();

        public FUNCTION(String name, MEMBER ret, Writable<?> writ) {
            super(name, ret);
            this.writable = writ;
            if(this.writable == null)
                this.writable = Writable.of("//Empty function");
        }

        @Override
        public void write(WhitespacedPrintWriter writer, Object data) {
            FIELD.writeFields(writer, staticMembers);
            super.write(writer, data);
        }

        @Override
        public void writeBody(WhitespacedPrintWriter writer) {
            if(writable == null) {
                super.writeBody(writer);
                return;
            }
            writer.write(" {\n");
            writer.push();
            writable.write(writer, null);
            writer.pop();
            writer.println('}');
        }

        public void setWritable(Writable<?> writable) {
            this.writable = writable;
        }

        public Writable<?> getWritable() {
            return writable;
        }

        public List<MEMBER> getStaticMembers() {
            return staticMembers;
        }
    }

    public static class MULTIFIELD extends FIELD {

        List<FIELD> additionals = new ArrayList<>();

        public List<FIELD> getAdditionals() {
            return additionals;
        }

        public MULTIFIELD(String type, String name) {
            super(type, name);
        }
        @Override
        public void write(WhitespacedPrintWriter writer, Object data) {
            printMeta(writer);
            writer.printWhite();
            if(!isInternal)
                writer.write("public ");
            else
                writer.write("protected ");
            if(isStatic)
                writer.write("static ");
            if(isFinal)
                writer.write("final ");
            super.wr(writer, data);
            if(expression != null) {
                writer.write(" = ");
                expression.write(writer, null);
            }
            writer.push();
            writer.push();
            for(var a : additionals) {
                writer.write(",\n");
                writer.printWhite();
                writer.write(a.name);
                if(a.expression != null) {
                    writer.write(" = ");
                    a.expression.write(writer, null);
                }
            }
            writer.pop();
            writer.pop();
            writer.write(";\n");
        }
    }

    public static class FIELD extends MEMBER{

        public static FIELD of(MEMBER member) {
            var res = new FIELD(member.type, member.name);
            res.setArray(member.isArray);
            res.setPointer(member.isPointer);
            res.getTypes().addAll(member.getTypes());
            res.setDocumentation(member.getDocumentation());
            res.getAnnotations().putAll(member.getAnnotations());
            return res;
        }
        public static FIELD of(String type, String name) {
            return FIELD.of(MEMBER.of(type, name));
        }
        public static FIELD of(String type) {
            return FIELD.of(MEMBER.of(type));
        }

        public boolean isStatic = false, isInternal = false, isFinal = true;
        public Writable<?> expression = null;


        public boolean isInternal() {
            return isInternal;
        }


        public boolean isStatic() {
            return isStatic;
        }

        public void setInternal(boolean internal) {
            isInternal = internal;
        }

        public void setStatic(boolean aStatic) {
            isStatic = aStatic;
        }

        public FIELD setFinal(boolean aFinal) {
            isFinal = aFinal;
            return this;
        }

        public Writable<?> getExpression() {
            return expression;
        }

        public void setExpression(Writable<?> expression) {
            this.expression = expression;
        }
        public FIELD withExpression(Writable<?> expression) {
            setExpression(expression);
            return this;
        }

        public FIELD(String type, String name) {
            super(type, name);
        }

        @Override
        public void write(WhitespacedPrintWriter writer, Object data) {
            printMeta(writer);
            writer.printWhite();
            if(!isInternal)
                writer.write("public ");
            else
                writer.write("protected ");
            if(isStatic)
                writer.write("static ");
            if(isFinal)
                writer.write("final ");
            super.write(writer, data);
            if(expression != null) {
                writer.write(" = ");
                expression.write(writer, null);
            }
            writer.write(";\n");
        }
        protected void wr(WhitespacedPrintWriter wr, Object data) {
            super.write(wr, data);
        }
    }

    public ClassFile(String packet, String name) {
        super(packet, name);
    }


    public List<FUNCTION> getFunctions() { //Should only contain Functions/never be abstract!
        return (List<FUNCTION>)((List<?>)declr);
    }

    public FUNCTION getFunctionByName(String name) {
        for (FUNCTION function : getFunctions()) {
            if(function.getName().equals(name))
                return function;
        }
        return null;
    }




    @Override
    public void write(WhitespacedPrintWriter writer, Object data) {
        printMeta(writer);
        writer.println(getModifiers() + "class " + getName() + (!typeParams.isEmpty()?("<"+String.join(", ", typeParams)+">"):"") + (getDirectParent() != null ? (" extends " + (getDirectParent().getAbsoluteName())+(!directParentTypes.isEmpty()?("<"+String.join(", ", directParentTypes)+">"):"")) : "")
                + getIntrfc(true)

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
    public FIELD addRecordField(String type, String name, boolean isFinal) {
        var field = new ClassFile.FIELD(type, name);
        field.setFinal(isFinal);
        field.setInternal(true);
        this.getFields().add(field);
        var parent = new ClassFile.FUNCTION(field.getName(), field, (wr, _)->{
            wr.println("return "+field.getName()+";");
        });
        parent.getModifiers().add("public");
        this.getFunctionDeclarations().add(parent);
        return field;
    }
    public FIELD addRecordField(String type, boolean isFinal) {
        return addRecordField(type, type, isFinal);
    }

    public FIELD addPublicStaticField(String type, String name, boolean isFinal) {
        var field = new ClassFile.FIELD(type, name);
        field.setFinal(isFinal);
        field.setInternal(false);
        field.setStatic(true);
        this.getFields().add(field);
        return field;
    }

    public FUNCTION addConstructor(Writable<?> writer, MEMBER...members) {
        var f = new FUNCTION(name, null, writer);
        for(var m : members)
            f.getMembers().add(m);
        this.getFunctions().add(f);
        return f;
    }

//    @Override
//    public void collectImports(List<String> imports) {
//        super.collectImports(imports);
//        for(var f : subClasses)
//            if(f instanceof ImportProducer pr)
//                pr.collectImports(imports);
//    }
}
