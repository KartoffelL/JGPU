package io.github.kartoffell.objs;

import io.github.kartoffell.Documented;
import io.github.kartoffell.NameableWritable;
import io.github.kartoffell.WhitespacedPrintWriter;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

public class AnnotationFile extends Documented implements NameableWritable<Object> {

    public static AnnotationFile of(String packet, String name) {
        return new AnnotationFile(packet, name);
    }

    public AnnotationFile(String packet, String name) {
        this.name = name;
        this.packet = packet;
    }

    protected HashMap<InterfaceFile.MEMBER, String> members = new HashMap<>();
    protected String packet = null, name = null;
    protected boolean publicAPI = true;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getPacket() {
        return packet;
    }

    public void setPublicAPI(boolean publicAPI) {
        this.publicAPI = publicAPI;
    }

    public void setPacket(String packet) {
        this.packet = packet;
    }

    public boolean isPublicAPI() {
        return publicAPI;
    }

    public HashMap<InterfaceFile.MEMBER, String> getMembers() {
        return members;
    }

    public String getAbsoluteName() {
        return packet == null ? name : packet+"."+name;
    }

    @Override
    public void write(WhitespacedPrintWriter writer, Object data) {
        printMeta(writer);
        writer.println((isPublicAPI() ? "public " : "") + "@interface " + getName() + "{");
        writer.push();
        members.forEach((a, b)->{
            writer.println(a.getFullType()+" " + a.getName()+"()"+(b==null?"":(" default " + b+" "))+";");
        });
        writer.pop();
        writer.println('}');
    }
}
