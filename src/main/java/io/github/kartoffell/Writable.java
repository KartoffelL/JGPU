package io.github.kartoffell;

import java.io.PrintWriter;
import java.io.StringWriter;

public interface Writable<T> {

    static Writable<?> of() {
        return (a, b)->{};
    }
    static Writable<?> of(final Object o) {
        return (a, b)->a.println(o);
    }

    void write(WhitespacedPrintWriter writer, T data);

    default String get(T data) {
        StringWriter swriter = new StringWriter();
        WhitespacedPrintWriter writer = new WhitespacedPrintWriter(swriter);
        write(writer, data);
        return swriter.toString();
    }

}
