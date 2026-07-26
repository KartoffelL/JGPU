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
        protected Arena scope;
//        private boolean baked = false;
        public GrowingElementBuffer(Arena scope) {
            final var buffer = ElementBuffer.this;
            if(!buffer.isFiniteCapacity())
                throw new IllegalArgumentException("Buffer has to have finite capacity!");
            if(scope == null)
                scope = Arena.ofAuto();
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

        public Arena getScope() {
//            if(baked)
//                throw new IllegalStateException();
            return scope;
        }
    }

//    public static class ElementBufferList<T> implements List<T> {
//        protected Arena scope;
//        private ElementBuffer<T> buffer;
//        private int size = 0;
//        public ElementBufferList(ElementBuffer<T> buffer, Arena scope) {
//            if(scope == null)
//                scope = Arena.ofAuto();
//            if(!buffer.isFiniteCapacity())
//                throw new IllegalArgumentException();
//            this.scope = scope;
//            this.buffer = buffer;
//            this.size = buffer.capacity;
//        }
//
//        public ElementBuffer<T> bake() {
//            buffer.capacity = size;
//            final var res = buffer;
//            this.buffer = null;
//            return res;
//        }
//
//        private void ensureSize(int size) {
//
//        }
//
//        public Arena getScope() {
//            return scope;
//        }
//
//        @Override
//        public int size() {
//            return size;
//        }
//
//        @Override
//        public boolean isEmpty() {
//            return size == 0;
//        }
//
//        @Override
//        public boolean contains(Object o) {
//            return buffer.contains(o);
//        }
//
//        @Override
//        public Iterator<T> iterator() {
//            return new Iterator<T>() {
//                int pos = 0;
//                @Override
//                public boolean hasNext() {
//                    return pos < size;
//                }
//
//                @Override
//                public T next() {
//                    final var res = get(pos);
//                    pos++;
//                    return res;
//                }
//
//                @Override
//                public void remove() {
//                    ElementBufferList.this.remove(pos-1);
//                    pos--;
//                }
//            };
//        }
//
//        @Override
//        public Object[] toArray() {
//            return buffer.toArray(size);
//        }
//
//        @Override
//        public <T1> T1[] toArray(T1[] a) {
//            return buffer.toArray(a);
//        }
//
//        @Override
//        public boolean add(T t) {
//            ensureSize(size+1);
//            set(size-1, t);
//            return true;
//        }
//
//        @Override
//        public boolean remove(Object o) {
//            final int r = indexOf(o);
//            if(r == -1)
//                return false;
//            remove(r);
//            return true;
//        }
//
//        @Override
//        public boolean containsAll(Collection<?> c) {
//            return buffer.containsAll(c);
//        }
//
//        @Override
//        public boolean addAll(Collection<? extends T> c) {
//            ensureSize(size+c.size());
//            for(final var d : c)
//                add(d);
//            return true;
//        }
//
//        @Override
//        public boolean addAll(int index, Collection<? extends T> c) {
//            ensureSize(size+c.size());
//            for(final var d : c) {
//                add(index, d);
//                index++;
//            }
//            return true;
//        }
//
//        @Override
//        public boolean removeAll(Collection<?> c) {
//            boolean r = false;
//            for(final var d : c) {
//                if(remove(d))
//                    r = true;
//            }
//            return r;
//        }
//
//        @Override
//        public boolean retainAll(Collection<?> c) {
//            boolean modified = false;
//
//            Iterator<T> it = iterator();
//            while (it.hasNext()) {
//                if (!c.contains(it.next())) {
//                    it.remove();
//                    modified = true;
//                }
//            }
//
//            return modified;
//        }
//
//        @Override
//        public void clear() {
//            size = 0;
//        }
//
//        @Override
//        public T get(int index) {
//            return buffer.get(index);
//        }
//
//        @Override
//        public T set(int index, T element) {
//            return buffer.set(index, element);
//        }
//
//        @Override
//        public void add(int index, T element) {
//
//        }
//
//        @Override
//        public T remove(int index) {
//            final var res = get(index);
//            if(size == index+1)
//                size--;
//            else {
//                buffer.address
//            }
//            return res;
//        }
//
//        @Override
//        public int indexOf(Object o) {
//            return 0;
//        }
//
//        @Override
//        public int lastIndexOf(Object o) {
//            return 0;
//        }
//
//        @Override
//        public ListIterator<T> listIterator() {
//            return null;
//        }
//
//        @Override
//        public ListIterator<T> listIterator(int index) {
//            return null;
//        }
//
//        @Override
//        public List<T> subList(int fromIndex, int toIndex) {
//            return List.of();
//        }
//    }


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
     */
    public static <T> ElementBuffer<T> wrap(MemorySegment segment, int elementSize, Function<MemorySegment, T> producer) {
        return new ElementBuffer<T>(producer, elementSize, segment.reinterpret(Long.MAX_VALUE));
    }

    /**
     * Allocates a new ElementBuffer using the given Arena with an byte alignment of 8. This ElementBuffer will consist of count-elements of size elementSize (initialized to 0).
     * @param arena the Arena to use
     * @param count the capacity of the ElementBuffer, in Elements
     * @param elementSize the size of each Element, in bytes
     * @param producer a function that produces Element-classes given some MemorySegment
     * @return a new ElementBuffer
     * @param <T> the Element Type
     */
    public static <T> ElementBuffer<T> allocateDirect(Arena arena, int count, int elementSize, Function<MemorySegment, T> producer) {
        return new ElementBuffer<T>(producer, elementSize, arena.allocate((long) count *elementSize, 8));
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
        final var v = address.asSlice((long) indx *elementSize, elementSize);
        if(cache != null) {
            if (cache[indx] == null || getAddress(cache[indx]).address() != v.address())
                cache[indx] = producer.apply(v);
            return (T) cache[indx];
        }
        return producer.apply(v);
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

    protected MemorySegment getAddress(@Nullable Object value) {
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
