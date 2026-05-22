package io.github.kartoffell.objs;

import io.github.kartoffell.ImportProducer;
import io.github.kartoffell.WhitespacedPrintWriter;

import java.util.List;
import java.util.stream.Collectors;

public class RecordFile extends ClassFile {


    public RecordFile(String packet, String name) {
        super(packet, name);
    }

    @Override
    public void write(WhitespacedPrintWriter writer, Object data) {
        printMeta(writer);
        writer.println(getModifiers() + "record " + getName() + (!typeParams.isEmpty()?("<"+String.join(", ", typeParams)+">"):"")
                +"("+getFields().stream().filter((a)->!a.isStatic()).map((a)->a.type+" "+a.name).collect(Collectors.joining(", "))+")"
                + (getDirectParent() != null ? (" extends " + (getDirectParent().getAbsoluteName())+(!directParentTypes.isEmpty()?("<"+String.join(", ", directParentTypes)+">"):"")) : "")
                + (!getInterfaces().isEmpty() ? (" implements " + getInterfaces().entrySet().stream().map((a)->a.getValue().isEmpty()?(a.getKey().getAbsoluteName()):a.getKey().getAbsoluteName()+"<"+String.join(", ", a.getValue())+">")
                .collect(Collectors.joining(", "))) : "") + "{");
        writer.push();
        for(var f : getSubClasses()) {
            f.write(writer, null);
            writer.println();
        }
        for(var f : getFields()) {
            if(f.isStatic) {
                f.write(writer, null);
                writer.println();
            }
        }
        for(var f : getFunctionDeclarations()) {
            f.write(writer, this);
            writer.println();
        }
        writer.pop();
        writer.println("}");
    }

//    @Override
//    public void collectImports(List<String> imports) {
//        super.collectImports(imports);
//        for(var f : subClasses)
//            if(f instanceof ImportProducer pr)
//                pr.collectImports(imports);
//    }
}
