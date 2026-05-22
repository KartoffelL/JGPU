package io.github.kartoffell;

import java.io.PrintWriter;
import java.io.Writer;

public class WhitespacedPrintWriter extends PrintWriter {
    int current = 0;
    String bf = "";
    char charc = '\t';

    public WhitespacedPrintWriter(Writer out) {
        super(out);
    }

    @Override
    public void println(long x) {
        print(bf);
        super.println(x);
    }
    @Override
    public void println(int x) {
        print(bf);
        super.println(x);
    }
    @Override
    public void println(double x) {
        print(bf);
        super.println(x);
    }
    @Override
    public void println(float x) {
        print(bf);
        super.println(x);
    }
    @Override
    public void println(boolean x) {
        print(bf);
        super.println(x);
    }
    @Override
    public void println(char[] x) {
        print(bf);
        super.println(x);
    }
    @Override
    public void println(char x) {
        print(bf);
        super.println(x);
    }
    @Override
    public void println(Object x) {
        print(bf);
        super.println(x);
    }
    @Override
    public void println(String x) {
        print(bf);
        super.println(x);
    }
    @Override
    public void println() {
        //Do nothing
        super.println();
    }

    /**
     * Prints only the whitespace
     */
    public void printWhite() {
        print(bf);
    }

    /**
     * Reformats the string and prints it to match the given spacing
     */
    public void printMultiline(final CharSequence str, final String prex) {
        StringBuilder sb = new StringBuilder();
        boolean isd = true;
        int off = 0;
        for(int i = 0; i < str.length(); i++){
            char c = str.charAt(i);
            if(!Character.isWhitespace(c)) {
                if(isd) {
                    sb.append(bf.repeat(off+1));
                    sb.append(prex);
                }
                isd = false;
                sb.append(c);
                continue;
            }
            if(!isd)
                sb.append(c);
            if(c == '\t' && isd)
                off++;
            if(c == '\n') {
                isd = true;
                off = 0;
            }
        }
        print(sb.toString());
        write('\n');
    }

    public void setWhitespace(int whitespace, char character) {
        this.current = whitespace;
        this.charc = character;
        bf = Character.toString(character).repeat(this.current);
    }
    public void setWhitespace(int whitespace) {
        this.setWhitespace(whitespace, charc);
    }

    public int getWhitespace() {
        return current;
    }

    public void push() {
        setWhitespace(current+1);
    }
    public void pop() {
        if(current==0) //Bounds check
            return;
        setWhitespace(current-1);
    }
}
