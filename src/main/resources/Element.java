package io.github.kartoffell.klvulkan;

import java.lang.foreign.MemorySegment;

// Copyright 2026 Kareem Athamneh
// Permission is hereby granted, free of charge, to any person obtaining a copy of this software and associated documentation files (the “Software”), to deal in the Software without restriction, including without limitation the rights to use, copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the Software, and to permit persons to whom the Software is furnished to do so, subject to the following conditions:
// The above copyright notice and this permission notice shall be included in all copies or substantial portions of the Software.
// THE SOFTWARE IS PROVIDED “AS IS”, WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.

/**
 * Represents some kind of native pointer. Classes implementing this interface shall be considered wrappers around MemorySegments,
 * as if they store some kind of address to some native data.
 * @param <SELF>
 */
public interface Element<SELF> {

    /**
     * {@return the MemorySegment backing this Element}
     */
    MemorySegment address();

    /**
     * {@return this Element as a json-ish string representation.}
     *
     * @apiNote This method is rather slow and only intended for debugging purpouses.
     */
    default String asString() {
        return toString();
    }

    static int alignUp(int value, int alignment) {
        return (value + alignment - 1) & -alignment;
    }

    static String asString(Element<?> element) {
        return element == null ? "null" : element.asString();
    }

}
