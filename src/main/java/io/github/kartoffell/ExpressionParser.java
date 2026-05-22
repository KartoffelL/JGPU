package io.github.kartoffell;

import io.github.kartoffell.objs.ClassFile;
import io.github.kartoffell.objs.InterfaceFile;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ExpressionParser {

    enum Type {
        BYTE, SHORT, INT, LONG, FLOAT, DOUBLE, BOOLEAN;

        static Type fromLiteral(String s) {
            int radix = 10;
            if (s.matches("true|false")) return BOOLEAN;
            if(s.startsWith("0x")) {s = s.substring(2);radix=16;}
            else if(s.startsWith("0b")) {s = s.substring(2);radix=2;}
            try {
                Byte.parseByte(s, radix);
                return BYTE;
            } catch (NumberFormatException e) {}
            try {
                Short.parseShort(s, radix);
                return SHORT;
            } catch (NumberFormatException e) {}
            try {
                Integer.parseInt(s, radix);
                return INT;
            } catch (NumberFormatException e) {}
            try {
                Long.parseLong(s, radix);
                return LONG;
            } catch (NumberFormatException e) {}
            try {
                Float.parseFloat(s);
                return FLOAT;
            } catch (NumberFormatException e) {}
            try {
                Double.parseDouble(s);
                return DOUBLE;
            } catch (NumberFormatException e) {}
            return null;
        }

        static Type mergeNumeric(Type a, Type b) {
            if (a == DOUBLE || b == DOUBLE) return DOUBLE;
            if (a == FLOAT || b == FLOAT) return FLOAT;
            if (a == LONG || b == LONG) return LONG;
            return INT;
        }
    }

    static final Map<String, Integer> PRECEDENCE = Map.ofEntries(
            Map.entry("||", 1),
            Map.entry("&&", 2),
            Map.entry("|", 3),
            Map.entry("^", 4),
            Map.entry("&", 5),
            Map.entry("==", 6), Map.entry("!=", 6),
            Map.entry("<", 7), Map.entry("<=", 7), Map.entry(">", 7), Map.entry(">=", 7),
            Map.entry("<<", 8), Map.entry(">>", 8), Map.entry(">>>", 8),
            Map.entry("+", 9), Map.entry("-", 9),
            Map.entry("*", 10), Map.entry("/", 10), Map.entry("%", 10)
    );

    public static String guessClass(String value, HashMap<String, ClassFile.FIELD> members, List<String> documentation) throws RuntimeException{
        List<String> tokens = tokenize(value);
        tokens.removeIf((token)->{
            if(token.isEmpty())
                return true;
            else if (token.startsWith("/*")) {
                if(documentation != null)
                    documentation.add(token.substring(2, token.length()-2));
                return true;
            } else if (token.startsWith("//")) {
                if(documentation != null)
                    documentation.add(token.substring(2));
                return true;
            }
            return false;
        });
        List<String> rpn = toRPN(tokens);
        Type result = evalRPN(rpn, members);
        return result.name().toLowerCase();
    }

    // --- TOKENIZER ---
    static Pattern ptr = Pattern.compile("\\s*(?:" +
            "/\\*.*?\\*/" +                  // block comments (skip)
            "|//.*" +                        // line comments (skip)
            "|#define" +                      // preprocessor define keyword
            "|[A-Za-z_][A-Za-z0-9_]*" +      // identifiers
            "|-?(?:0b[01]+|0x[0-9a-fA-F]+|\\d+)[lL]?" + // integer literals
            "|-?\\d*\\.\\d+[fFdD]?" +        // floating point literals
            "|>>>=|>>=|<<=|==|!=|<=|>=|&&|\\|\\||>>>|>>|<<|[()+\\-*/%&|^<>!~]" + // operators and parentheses
            ")");
    static List<String> tokenize(String input) {
        List<String> tokens = new ArrayList<>();
        Matcher m = ptr.matcher(input);

        while (m.find()) tokens.add(m.group().trim());
        return tokens;
    }

    // --- SHUNTING YARD ---
    static List<String> toRPN(List<String> tokens) {
        List<String> output = new ArrayList<>();
        Stack<String> ops = new Stack<>();

        for (String t : tokens) {
            if (isValue(t)) {
                output.add(t);
            } else if (t.equals("(")) {
                ops.push(t);
            } else if (t.equals(")")) {
                while (!ops.peek().equals("("))
                    output.add(ops.pop());
                ops.pop();
            } else {
                while (!ops.isEmpty() && !ops.peek().equals("(")
                        && PRECEDENCE.getOrDefault(ops.peek(), 0) >= PRECEDENCE.getOrDefault(t, 0)) {
                    output.add(ops.pop());
                }
                ops.push(t);
            }
        }

        while (!ops.isEmpty()) output.add(ops.pop());
        return output;
    }

    static boolean isValue(String t) {
        for(int i = 0; i < t.length(); i++)
            if(Character.isLetterOrDigit(t.charAt(i)))
                return true;
        return false;
    }

    // --- TYPE EVALUATION ---
    static Type evalRPN(List<String> rpn, HashMap<String, ClassFile.FIELD> members) {
        Stack<Type> stack = new Stack<>();

        for (String t : rpn) {
            if (isValue(t)) {
                stack.push(resolveType(t, members));
            } else {
                Type b = stack.pop();
                Type a = stack.pop();
                stack.push(applyOp(t, a, b));
            }
        }

        return stack.pop();
    }

    static Type resolveType(String token, HashMap<String, ClassFile.FIELD> members) {
        if (members.containsKey(token)) {
            String t = members.get(token).getType().toLowerCase();
            return Type.valueOf(t.toUpperCase());
        }
        var t = Type.fromLiteral(token);
        if(t == null)
            throw new IllegalStateException("Unresolvable token " + token);
        return t;
    }

    static Type applyOp(String op, Type a, Type b) {
        switch (op) {
            case "+": case "-": case "*": case "%":
                return Type.mergeNumeric(a, b);

            case "/":
                if (a == Type.FLOAT || a == Type.DOUBLE ||
                        b == Type.FLOAT || b == Type.DOUBLE)
                    return Type.mergeNumeric(a, b);
                return Type.INT;

            case "<<": case ">>": case ">>>":
                return Type.INT;

            case "&": case "|": case "^":
                if (a == Type.BOOLEAN && b == Type.BOOLEAN)
                    return Type.BOOLEAN;
                return Type.INT;

            case "&&": case "||":
                return Type.BOOLEAN;

            case "==": case "!=": case "<": case ">": case "<=": case ">=":
                return Type.BOOLEAN;
        }
        throw new RuntimeException("Unknown operator: " + op);
    }

}
