package io.github.kartoffell;

public interface NameableWritable<T> extends Writable<T>{

    String getName();

    String getPacket();

}
