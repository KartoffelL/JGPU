package io.github.kartoffell.klvulkan;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;
import java.nio.Buffer;
import java.util.*;
import java.util.function.Consumer;
import java.util.function.Function;

// Copyright 2026 Kareem Athamneh
// Permission is hereby granted, free of charge, to any person obtaining a copy of this software and associated documentation files (the “Software”), to deal in the Software without restriction, including without limitation the rights to use, copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the Software, and to permit persons to whom the Software is furnished to do so, subject to the following conditions:
// The above copyright notice and this permission notice shall be included in all copies or substantial portions of the Software.
// THE SOFTWARE IS PROVIDED “AS IS”, WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.
/**
 * ElementBuffers are a variation of any Element that occurs multiple times continuously in memory. They may be regarded as arrays of some specific Element.
 * @param <T>
 */
public class ElementBuffer<T> implements List<T>, Element<T> {


    public class GrowingElementBuffer extends ElementBuffer<T> {
        protected StructAllocator scope;
//        private boolean baked = false;
        public GrowingElementBuffer(StructAllocator scope) {
            final var buffer = ElementBuffer.this;
            if(!buffer.isFiniteCapacity())
                throw new IllegalArgumentException("Buffer has to have finite capacity!");
            if(scope == null)
                scope = StructAllocator.ofArena(Arena.ofAuto());
            final var nw = scope.allocate(buffer.address.byteSize(), 8);
            nw.copyFrom(buffer.address);
            super(buffer.producer, buffer.elementSize, nw);
            this.scope = scope;
        }
        public ElementBuffer<T> bake() {
//            if(baked)
//                throw new IllegalStateException();
//            baked = true;
            return this;
        }

        public void increaseSize(int count) {
            ensureSize(capacity+count);
        }

        public void ensureSize(int size) {
//            if(baked)
//                throw new IllegalStateException();
            long oldSize = address.byteSize()/elementSize;
            if(oldSize < size) {
                final var a = address;
                long nwSize = size+(oldSize>>1);
                address = scope.allocate(nwSize * elementSize, 8);
                cache = new Object[Math.toIntExact(nwSize)];
                address.copyFrom(a);
            }
            capacity = size;
        }

        public StructAllocator getAllocator() {
//            if(baked)
//                throw new IllegalStateException();
            return scope;
        }
    }


    protected MemorySegment address; //may be modified by subclasses
    protected final Function<MemorySegment, T> producer;
    protected final int elementSize;
    protected int capacity = -1;
    protected Object[] cache;
//    protected int limit, position, mark;

    //Standard ElementBuffer creation functions

    /**
     * Wraps the given MemorySegment into an ElementBuffer with undefined size.
     * @param segment the MemorySegment to wrap
     * @param elementSize the size of each Element, in bytes
     * @param producer a function that produces Element-classes given some MemorySegment
     * @return a new ElementBuffer
     * @param <T> the Element Type
     * @apiNote Note that the resulting ElementBuffer will be considered tightly-packed.
     */
    public static <T> ElementBuffer<T> wrap(MemorySegment segment, int elementSize, Function<MemorySegment, T> producer) {
        return new ElementBuffer<T>(producer, elementSize, segment.reinterpret(Long.MAX_VALUE));
    }

    /**
     * Allocates a new ElementBuffer using the given StructAllocator with an byte alignment of 8. This ElementBuffer will consist of count-elements of size elementSize (initialized to 0).
     * @param arena the StructAllocator to use
     * @param count the capacity of the ElementBuffer, in Elements
     * @param elementSize the size of each Element, in bytes
     * @param producer a function that produces Element-classes given some MemorySegment
     * @return a new ElementBuffer
     * @param <T> the Element Type
     * @apiNote Note that the resulting ElementBuffer will be tightly-packed.
     */
    public static <T> ElementBuffer<T> allocateDirect(StructAllocator arena, int count, int elementSize, Function<MemorySegment, T> producer) {
        return new ElementBuffer<T>(producer, elementSize, arena.allocate((long) count *elementSize, 8));
    }

    /**
     * Allocates a new ElementBuffer using the given StructAllocator with an byte alignment of 8. This ElementBuffer will consist of count-elements of size elementSize (initialized to 0).
     * @param arena the StructAllocator to use
     * @param byteSize the bytesize of each element
     * @param byteAlignment the alignment of each element
     * @param values the values to be copied into the ElementBuffer
     * @return a new ElementBuffer
     * @param <T> the Element Type
     * @apiNote Note that the resulting ElementBuffer will be tightly-packed.
     */
    @SafeVarargs
    public static <T> ElementBuffer<T> allocateDirect(StructAllocator arena, int byteSize, int byteAlignment, T...values) {
        final var res =  new ElementBuffer<T>(null, byteAlignment, arena.allocate((long) values.length *byteAlignment, byteAlignment));
        for(int i = 0; i < values.length; i++)
            res.getMemory(i).copyFrom(getAddress(values[i]));
        return res;
    }

    protected ElementBuffer(Function<MemorySegment, T> producer, int elementSize, MemorySegment address) {
        this.producer = producer;
        this.elementSize = elementSize;
        this.address = address;
        if(address.byteSize() != Long.MAX_VALUE) {
            this.capacity = Math.toIntExact(address.byteSize() / elementSize);
            this.cache = new Object[capacity];
        }
    }

    /**
     * Returns the Element at the given index.
     * @param indx the index of the Element
     * @return the Element
     */
    @Override
    public T get(int indx) {
        if((indx >= capacity || indx < 0) && isFixedCapacity())
            throw new IndexOutOfBoundsException(indx);
        final var v = getMemory(indx);
        if(cache != null) {
            if (cache[indx] == null || getAddress(cache[indx]).address() != v.address())
                cache[indx] = producer.apply(v);
            return (T) cache[indx];
        }
        return producer.apply(v);
    }

    public MemorySegment getMemory(int indx) {
        return address.asSlice((long) indx *elementSize, elementSize);
    }


    @Override
    public int indexOf(Object o) {
        if(!isFiniteCapacity())
            throw new IllegalStateException("Capacity is not finite!");
        final var addr = getAddress(o).address();
        if(addr < address.address() || addr > (address.address()+address.byteSize()))
            return -1;
        return Math.toIntExact((addr - address.address()) / elementSize);
    }

    @Override
    public int lastIndexOf(Object o) {
        return indexOf(o);
    }

    @Override
    public ListIterator<T> listIterator() {
        if(!isFiniteCapacity())
            throw new IllegalStateException("Capacity is not finite!");
        return listIterator(0);
    }

    @Override
    public ListIterator<T> listIterator(int index) {
        if (index < 0 || index > size())
            throw new IndexOutOfBoundsException(
                    "Index: " + index + ", Size: " + size());

        return new ListIterator<>() {

            int cursor = index;
            int lastReturned = -1;

            @Override
            public boolean hasNext() {
                return cursor < size();
            }

            @Override
            public T next() {
                if (!hasNext())
                    throw new NoSuchElementException();

                lastReturned = cursor;
                return get(cursor++);
            }

            @Override
            public boolean hasPrevious() {
                return cursor > 0;
            }

            @Override
            public T previous() {
                if (!hasPrevious())
                    throw new NoSuchElementException();

                lastReturned = --cursor;
                return get(cursor);
            }

            @Override
            public int nextIndex() {
                return cursor;
            }

            @Override
            public int previousIndex() {
                return cursor - 1;
            }

            @Override
            public void remove() {
                throw new UnsupportedOperationException();
            }

            @Override
            public void set(T t) {
                throw new UnsupportedOperationException();
            }

            @Override
            public void add(T t) {
                throw new UnsupportedOperationException();
            }
        };
    }

    @Override
    public List<T> subList(int fromIndex, int toIndex) {
        return new ElementBuffer<>(producer, elementSize, address.asSlice((long) fromIndex *elementSize, (long) toIndex *elementSize));
    }

    @Override
    public Object[] toArray() {
        if(!isFiniteCapacity())
            throw new IllegalStateException("Capacity is not finite!");
        return toArray(capacity);
    }

    private Object[] toArray(final int size) {
        final var res = new Object[size];
        for(int i = 0; i < size; i++) {
            res[i] = get(i);
        }
        return res;
    }

    @Override
    public <T1> T1[] toArray(T1[] a) {
        if(!isFiniteCapacity())
            throw new IllegalStateException("Capacity is not finite!");
        final var dat = toArray();
        if (a.length < capacity)
            // Make a new array of a's runtime type, but my contents:
            return (T1[]) Arrays.copyOf(dat, capacity, a.getClass());
        System.arraycopy(dat, 0, a, 0, capacity);
        if (a.length > capacity)
            a[capacity] = null;
        return a;
    }


    @Override
    public boolean containsAll(Collection<?> c) {
        if(!isFiniteCapacity())
            throw new IllegalStateException("Capacity is not finite!");
        for(final var d : c)
            if(!contains(d))
                return false;
        return true;
    }


    /**
     * {@return the size of each Element, in bytes}
     */
    public int getElementSize() {
        return elementSize;
    }

    /**
     * {@return the capacity of this ElementBuffer}
     * @apiNote if the capacity of this ElementBuffer is unknown, then -1 will be returned</code>
     */
    public int getCapacity() {
        return capacity;
    }

    /**
     * Sets the capacity of this buffer. A value of -1 indicates an unknown capacity
     * @param capacity the new capacity
     */
    public void setCapacity(int capacity) {
        if(isFixedCapacity())
            throw new IllegalStateException("Capacity is fixed at " + capacity + "!");
        this.capacity = capacity;
        if(capacity == -1)
            this.cache = null;
    }

    public boolean isFixedCapacity() {
        return address.byteSize() != Long.MAX_VALUE;
    }

    public boolean isFiniteCapacity() {
        return this.capacity != -1;
    }

    @Override
    public MemorySegment address() {
        return address;
    }

//    /**
//     *
//     * @param limit
//     * @return
//     */
//    public ElementBuffer<T> limit(int limit) {
//        this.limit = limit;
//        return this;
//    }
//    public ElementBuffer<T> mark(int mark) {
//        this.mark = mark;
//        return this;
//    }
//    public ElementBuffer<T> position(int position) {
//        this.position = position;
//        return this;
//    }
//
//    public int limit() {
//        return limit;
//    }
//    public int mark() {
//        return mark;
//    }
//    public int position() {
//        return position;
//    }


    @Override
    public int size() {
        return capacity;
    }

    @Override
    public boolean isEmpty() {
        return capacity==0;
    }

    protected static MemorySegment getAddress(@Nullable Object value) {
        MemorySegment ad = MemorySegment.NULL;
        if(value != null)
            switch (value) {
                case Buffer buff -> {
                    ad = MemorySegment.ofBuffer(buff);
                }
                case MemorySegment seg -> {
                    ad = seg;
                }
                case Element<?> el -> {
                    ad = el.address();
                }
                default -> throw new IllegalStateException("Unexpected value: " + value);
            }
        return ad;
    }

    /**
     * {@inheritDoc}
     * @throws IllegalStateException when the capacity of this ElementBuffer is undefined
     */
    @Override
    public @NonNull Iterator<T> iterator() throws IllegalStateException{
        if(!isFiniteCapacity())
            throw new IllegalStateException("Capacity is not finite!");
        return iterator(getCapacity());
    }

    private @NonNull Iterator<T> iterator(final int size) {
        return new Iterator<T>() {
            int pos = 0;
            @Override
            public boolean hasNext() {
                return pos < size;
            }

            @Override
            public T next() {
                final var res = get(pos);
                pos++;
                return res;
            }
        };
    }

    @Override
    public String asString() {
        StringBuilder sb = new StringBuilder();
        sb.append('[');
        for(int i = 0; i < capacity; i++) {
            final var o = get(i);
            if(o instanceof Element<?> e)
                sb.append(e.asString());
            else
                sb.append(Objects.toString(o));
            if(i+1 != capacity)
                sb.append(", ");
        }
        sb.append(']');
        return sb.toString();
    }

    @Override
    public String toString() {
        return asString();
    }

    @Override
    public T set(int index, T element) {
        throw new UnsupportedOperationException();
    }

    public void copyInto(int index, T element) {
        getMemory(index).copyFrom(getAddress(element));
    }

    @Override
    public void add(int index, T element) {
        throw new UnsupportedOperationException();
    }

    @Override
    public T remove(int index) {
        throw new UnsupportedOperationException();
    }

    @Override
    public boolean add(T t) {
        throw new UnsupportedOperationException();
    }

    @Override
    public boolean remove(Object o) {
        throw new UnsupportedOperationException();
    }

    @Override
    public boolean addAll(Collection<? extends T> c) {
        throw new UnsupportedOperationException();
    }

    @Override
    public boolean addAll(int index, Collection<? extends T> c) {
        throw new UnsupportedOperationException();
    }

    @Override
    public boolean removeAll(Collection<?> c) {
        throw new UnsupportedOperationException();
    }

    @Override
    public boolean retainAll(Collection<?> c) {
        throw new UnsupportedOperationException();
    }

    @Override
    public void clear() {
        throw new UnsupportedOperationException();
    }

    @Override
    public List<T> reversed() {
        throw new UnsupportedOperationException();
    }

    @Override
    public boolean contains(Object o) {
        throw new UnsupportedOperationException();
    }


}
