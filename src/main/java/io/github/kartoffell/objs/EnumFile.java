package io.github.kartoffell.objs;

import io.github.kartoffell.Documented;
import io.github.kartoffell.WhitespacedPrintWriter;
import io.github.kartoffell.Writable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.stream.Collectors;

public class EnumFile extends ClassFile {

    public static EnumFile of(String packet, String name) {
        return new EnumFile(packet, name);
    }

    public static class ENUM_MEMBER extends Documented implements Writable<EnumFile> {

        protected String name;
        protected String[] args;

        public ENUM_MEMBER(String name, String... args) {
            this.name = name;
            this.args = args;
        }


        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public String[] getArgs() {
            return args;
        }

        public void setArgs(String[] args) {
            this.args = args;
        }

        @Override
        public void write(WhitespacedPrintWriter writer, EnumFile data) {
            printMeta(writer);
            writer.printWhite();
            writer.write(name + "(" + String.join(",", args) + ")");
        }
    }

    public EnumFile(String packet, String name) {
        super(packet, name);
        this.name = name;
    }

    protected List<ENUM_MEMBER> members = new ArrayList<>();
    protected HashMap<InterfaceFile, List<CharSequence>> interfaceFiles = new HashMap<>(); //Interface -> to implement types

    public List<ENUM_MEMBER> getMembers() {
        return members;
    }


    public HashMap<InterfaceFile, List<CharSequence>> getInterfaces() {
        return interfaceFiles;
    }

    @Override
    public void write(WhitespacedPrintWriter writer, Object data) {
        if (members.isEmpty())
            throw new IllegalStateException("Can't have enum with no members!");
        printMeta(writer);
        writer.println(getModifiers() + "enum " + getName() + (!typeParams.isEmpty()?("<"+String.join(", ", typeParams)+">"):"") + (getDirectParent() != null ? (" extends " + (getDirectParent().getAbsoluteName()+(!directParentTypes.isEmpty()?("<"+String.join(", ", directParentTypes)+">"):""))) : "")
                + (!getInterfaces().isEmpty() ? (" implements " + getInterfaces().entrySet().stream().map((a)->a.getKey().getTypeParameters().isEmpty()?(a.getKey().getAbsoluteName()):a.getKey().getAbsoluteName()+"<"+String.join(", ", a.getValue())+">")
                .collect(Collectors.joining(", "))) : "") + "{");
        writer.push();
        int rem = members.size();
        for (var en : members) {
            en.write(writer, this);
            rem--;
            writer.write(rem == 0 ? ';' : ',');
            writer.write('\n');
        }
//        InterfaceFile.MEMBER.writeFields(writer, getFields(), "final");
        for(var f : getFields()) {
            f.write(writer, null);
            writer.println();
        }
        writer.printWhite();
        writer.print(name + "(");
        InterfaceFile.MEMBER.writeParameters(writer, getFields());
        writer.print(") {\n");
        writer.push();
        for (var f : fields) {
            writer.println("this." + f.getName() + " = " + f.getName() + ";");
        }
        writer.pop();
        writer.println('}');
        for(var f : getFunctionDeclarations()) {
            f.write(writer, this);
            writer.println();
        }
        for(var f : getSubClasses()) {
            f.write(writer, null);
            writer.println();
        }
        writer.pop();
        writer.println('}');
    }
}
