package io.github.kartoffell;

import io.github.kartoffell.objs.AnnotationFile;

import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;

public class Documented {

    protected String documentation = null;
    protected Map<AnnotationFile, Map<String, String>> annotations = new HashMap<>();

    public void setDocumentation(String documentation) {
        this.documentation = documentation;
    }
    public void addDocumentation(String documentation) {
        if(this.documentation == null)
            this.documentation = "";
        this.documentation += "\n"+documentation;
    }

    public String getDocumentation() {
        return documentation;
    }

    public Map<AnnotationFile, Map<String, String>> getAnnotations() {
        return annotations;
    }
    public void printMeta(WhitespacedPrintWriter writer) {
        printDocumentation(writer);
        printAnnotations(writer);
    }
    public void printDocumentation(WhitespacedPrintWriter writer) {
        if(documentation != null) {
            if (!documentation.isBlank()) {
                writer.println("/**");
                writer.printMultiline(documentation.trim(), "");
                writer.println("*/");
            }
        }
    }
    public void printAnnotations(WhitespacedPrintWriter writer) {
        annotations.forEach((a, b)->{
            writer.printWhite();
            writer.write("@"+a.getName()+(b.isEmpty()?"":("("+(b.entrySet().stream().map((c)-> c.getKey()+" = "+c.getValue()).collect(Collectors.joining(", ")))+")")));
            writer.write('\n');
        });
    }

    public void writeMeta(WhitespacedPrintWriter writer) {
        writeDocumentation(writer);
        writeAnnotations(writer);
    }
    public void writeDocumentation(WhitespacedPrintWriter writer) {
        if(documentation != null) {
            if (!documentation.isBlank()) {
                writer.write("/**");
                writer.write(documentation.trim());
                writer.write("*/");
            }
        }
    }
    public void writeAnnotations(WhitespacedPrintWriter writer) {
        annotations.forEach((a, b)->{
            writer.write("@"+a.getName()+(b.isEmpty()?"":("("+(b.entrySet().stream().map((c)-> c.getKey()+" = "+c.getValue()).collect(Collectors.joining(", ")))+")"))+" ");
        });
    }
}
