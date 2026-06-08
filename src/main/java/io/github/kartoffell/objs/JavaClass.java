package io.github.kartoffell.objs;

import io.github.kartoffell.*;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class JavaClass<T extends NameableWritable<?>> implements Writable<List<String>> {


    public static JavaClass<ClassFile>  ofObject(String packet, String name){
        return new JavaClass<>(new ClassFile(packet, name));
    }

    public static JavaClass<InterfaceFile>  ofInterface(String packet, String name){
        return new JavaClass<>(new InterfaceFile(packet, name));
    }

    public static JavaClass<EnumFile> ofEnum(String packet, String name){
        return new JavaClass<>(new EnumFile(packet, name));
    }

    private final T body;
    List<String> imports = new ArrayList<>();
    String copyright = null;

    public JavaClass(T body) {
        this.body = body;
        if(body.getPacket() == null)
            throw new IllegalStateException("Top-level class has to have a packet defined! " + body);
    }

    /**
     *
     * @param writer
     * @param data a list of all packages! First entry should be the root
     */
    @Override
    public void write(WhitespacedPrintWriter writer, List<String> data) {
//        if(body instanceof ImportProducer prod)
//            prod.collectImports(imports);
//        List<String> nimports = new ArrayList<>();
//        for(var d : imports)
//            if(!nimports.contains(d))
//                nimports.add(d);
        writer.println("package " + body.getPacket() + ";");
//        var first = data.getFirst();
        for(var i : data) {
            writer.println("import " + i + ";");
        }
        for(var i : imports) {
            writer.println("import " + i + ";");
        }
        if(copyright != null)
            writer.printMultiline(copyright, "// ");
        body.write(writer, null);
    }

    public List<String> getImports() {
        return imports;
    }

    public T getBody() {
        return body;
    }

    @Override
    public String toString() {
        return body.toString();
    }

    public JavaClass<T> setCopyright(String copyright) {
        this.copyright = copyright;
        return this;
    }

    public String getCopyright() {
        return copyright;
    }
}
