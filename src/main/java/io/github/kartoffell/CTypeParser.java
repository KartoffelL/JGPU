package io.github.kartoffell;

import java.util.ArrayList;
import java.util.List;

public class CTypeParser {

    /* =======================
     *  TYPE TREE STRUCTURE
     * ======================= */

    public sealed interface CTypeNode permits Base, Pointer, Array {
    }

    public static final class Base implements CTypeNode {
        public final String name;
        public final boolean isConst;

        public Base(String name, boolean isConst) {
            this.name = name;
            this.isConst = isConst;
        }

        @Override
        public String toString() {
            return "("+(isConst ? "const " : "") + name+")";
        }
    }

    public static final class Pointer implements CTypeNode {
        public final CTypeNode inner;
        public final boolean isConst;

        public Pointer(CTypeNode inner, boolean isConst) {
            this.inner = inner;
            this.isConst = isConst;
        }

        @Override
        public String toString() {
            return "("+(isConst ? "const " : "") + "*" + inner+")";
        }
    }

    public static final class Array implements CTypeNode {
        public final CTypeNode inner;
        public final String size; // keep string for Vulkan macros

        public Array(CTypeNode inner, String size) {
            this.inner = inner;
            this.size = size;
        }

        @Override
        public String toString() {
            return "("+inner + "[" + size + "]"+")";
        }
    }

    /* =======================
     *  RESULT OBJECT
     * ======================= */

    public static class CType {
        public CTypeNode type;
        public String name;

        @Override
        public String toString() {
            return "CType{" +
                    "type=" + type +
                    ", name='" + name + '\'' +
                    '}';
        }
    }

    /* =======================
     *  PARSER ENTRY
     * ======================= */

    public static CType parse(String input) {
        List<String> tokens = tokenize(input);
        int i = 0;

        boolean baseConst = false;

        // leading const
        if (i < tokens.size() && tokens.get(i).equals("const")) {
            baseConst = true;
            i++;
        }
        if(tokens.get(i).equals("struct")) //Ignore struct
            i++;

        // base type
        if (i >= tokens.size())
            throw new IllegalArgumentException("Missing base type");

        String baseName = tokens.get(i++);
        CTypeNode current = new Base(baseName, baseConst);

        // pointers (right-associative)
        while (i < tokens.size() && tokens.get(i).equals("*")) {
            i++;

            boolean ptrConst = false;
            if (i < tokens.size() && tokens.get(i).equals("const")) {
                ptrConst = true;
                i++;
            }
            if(tokens.get(i).equals("struct")) //Ignore struct
                i++;

            current = new Pointer(current, ptrConst);
        }

        // name
        if (i >= tokens.size())
            throw new IllegalArgumentException("Missing variable name");

        String name = tokens.get(i++);

        // arrays (wrap OUTSIDE)
        while (i < tokens.size() && tokens.get(i).equals("[")) {
            i++; // skip '['

            if (i >= tokens.size())
                throw new IllegalArgumentException("Unclosed array");

            String size = tokens.get(i++);

            if (i >= tokens.size() || !tokens.get(i).equals("]"))
                throw new IllegalArgumentException("Missing closing ]");

            i++; // skip ']'

            current = new Array(current, size);
        }

        CType result = new CType();
        result.name = name;
        result.type = current;
        return result;
    }

    /* =======================
     *  TOKENIZER
     * ======================= */

    private static List<String> tokenize(String input) {
        List<String> tokens = new ArrayList<>();
        StringBuilder current = new StringBuilder();

        for (char c : input.toCharArray()) {
            if (Character.isWhitespace(c)) {
                flush(current, tokens);
            } else if (c == '*' || c == '[' || c == ']') {
                flush(current, tokens);
                tokens.add(String.valueOf(c));
            } else {
                current.append(c);
            }
        }

        flush(current, tokens);
        return tokens;
    }

    private static void flush(StringBuilder sb, List<String> tokens) {
        if (sb.length() > 0) {
            tokens.add(sb.toString());
            sb.setLength(0);
        }
    }
}
