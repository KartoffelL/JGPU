package io.github.kartoffell.klvulkan;

import org.jspecify.annotations.Nullable;

import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.SegmentAllocator;
import java.lang.foreign.ValueLayout;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

// Copyright 2026 Kareem Athamneh
// Permission is hereby granted, free of charge, to any person obtaining a copy of this software and associated documentation files (the “Software”), to deal in the Software without restriction, including without limitation the rights to use, copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the Software, and to permit persons to whom the Software is furnished to do so, subject to the following conditions:
// The above copyright notice and this permission notice shall be included in all copies or substantial portions of the Software.
// THE SOFTWARE IS PROVIDED “AS IS”, WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.

/**
 * PointerBuffers are a variation of ElementBuffers, that instead of storing Elements consecutively in linear memory, store pointers to structs.
 * @param <T>
 */
public class PointerBuffer<T> extends ElementBuffer<T> {

    //Standard PointerBuffer creation functions

    public class PointerList extends PointerBuffer<T> {
        protected StructAllocator scope;
        public PointerList(StructAllocator scope) {
            final var buffer = PointerBuffer.this;
            if(!buffer.isFiniteCapacity())
                throw new IllegalStateException("Buffer has to have finite capacity!");
            if(scope == null)
                scope = StructAllocator.ofArena(Arena.ofAuto());
            final var nw = scope.allocate(buffer.address.byteSize(), 8);
            nw.copyFrom(buffer.address);
            super(buffer.producer, buffer.elementSize, nw);
            this.scope = scope;
        }

        public void ensureSize(int size) {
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
        protected void makeSpace(int index, int size) { //moves every element, including index and upwards, by size
            final var str = index*ValueLayout.ADDRESS.byteSize();
            final var moved = this.address.asSlice(str, capacity*ValueLayout.ADDRESS.byteSize()-str); //Might reference old mem, but should contain correct data
            ensureSize(capacity+size);
            if(index != capacity) { //If appended as last element, then no copy is needed. then also the size of 'moved' is zero!
                final var dest = this.address.asSlice((index + size) * ValueLayout.ADDRESS.byteSize());
                dest.copyFrom(moved);
            }
        }
        protected void delete(int index, int size) { //Deletes the given region
            final var str = (index+size)*ValueLayout.ADDRESS.byteSize();
            final var moved = this.address.asSlice(str, capacity*ValueLayout.ADDRESS.byteSize()-str); //Might reference old mem, but should contain correct data
            final var dest = this.address.asSlice((index) * ValueLayout.ADDRESS.byteSize());
            dest.copyFrom(moved);
            capacity -= size;
        }

        public StructAllocator getAllocator() {
            return scope;
        }

        @Override
        public void add(int index, T element) {
            if(index < 0 || index > capacity)
                throw new IndexOutOfBoundsException(index);
            makeSpace(index, 1);
            set(index, element);
        }

        @Override
        public T remove(int index) {
            if(index < 0 || index >= capacity)
                throw new IndexOutOfBoundsException(index);
            final var res = get(index);
            delete(index, 1);
            return res;
        }

        @Override
        public boolean add(T t) {
            add(capacity, t);
            return true;
        }

        @Override
        public boolean remove(Object o) {
            final var indx = indexOf(o);
            if(indx == -1)
                return false;
            remove(indx);
            return true;
        }

        @Override
        public boolean addAll(Collection<? extends T> c) {
            int i = capacity;
            makeSpace(capacity, c.size());
            for(final var d : c) {
                set(i, d);
                i++;
            }
            return true;
        }

        @Override
        public boolean addAll(int index, Collection<? extends T> c) {
            if(index < 0 || index > capacity)
                throw new IndexOutOfBoundsException(index);
            int i = index;
            makeSpace(index, c.size());
            for(final var d : c) {
                set(i, d);
                i++;
            }
            return true;
        }

        @Override
        public boolean removeAll(Collection<?> c) {
            boolean r = false;
            for(final var d : c)
                if(remove(d))
                    r = true;
            return r;
        }

        @Override
        public boolean retainAll(Collection<?> c) {
            boolean modified = false;

            Iterator<T> it = iterator();
            while (it.hasNext()) {
                if (!c.contains(it.next())) {
                    it.remove();
                    modified = true;
                }
            }

            return modified;
        }

        @Override
        public void clear() {
            this.capacity = 0; //Technically make everything undefined
        }

        @Override
        public List<T> reversed() {
            final var res = new PointerList(scope);
            res.address = scope.allocate(this.address.byteSize(), 8);
            for(int i = 0; i < capacity; i++)
                res.address.setAtIndex(ValueLayout.ADDRESS, i, this.address.getAtIndex(ValueLayout.ADDRESS, capacity-1-i));
            return res;
        }

        @Override
        public Iterator<T> iterator() {
            return new Iterator<T>() {
                int pos = 0;
                @Override
                public boolean hasNext() {
                    return pos < capacity;
                }

                @Override
                public T next() {
                    final var res = get(pos);
                    pos++;
                    return res;
                }

                @Override
                public void remove() {
                    PointerList.this.remove(pos-1);
                    pos--;
                }
            };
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
                    if (lastReturned == -1)
                        throw new IllegalStateException();

                    PointerList.this.remove(lastReturned);

                    if (lastReturned < cursor)
                        cursor--;

                    lastReturned = -1;
                }

                @Override
                public void set(T t) {
                    if (lastReturned == -1)
                        throw new IllegalStateException();

                    PointerList.this.set(lastReturned, t);
                }

                @Override
                public void add(T t) {
                    PointerList.this.add(cursor, t);

                    cursor++;
                    lastReturned = -1;
                }
            };
        }

        @Override
        public String toString() {
            return '['+this.stream().map((a)->getAddress(a).toString()).collect(Collectors.joining(", "))+']';
        }
    }


    /**
     * Wraps the given MemorySegment into an PointerBuffer with undefined size.
     * @param segment the MemorySegment to wrap
     * @param producer a function that produces Element-classes given some MemorySegment
     * @return a new PointerBuffer
     * @param <T> the Element Type
     */
    public static <T> PointerBuffer<T> wrap(MemorySegment segment, Function<MemorySegment, T> producer) {
        return new PointerBuffer<T>(producer, (int) ValueLayout.ADDRESS.byteSize(), segment.reinterpret(Long.MAX_VALUE));
    }
    /**
     * Allocates a new PointerBuffer using the given StructAllocator with an ADDRESS-byte alignment. This PointerBuffer will consist of count-pointers (pointing to null).
     * @param arena the StructAllocator to use
     * @param count the capacity of the PointerBuffer
     * @param producer a function that produces Element-classes given some MemorySegment
     * @return a new PointerBuffer
     * @param <T> the Element Type
     */
    public static <T> PointerBuffer<T> allocateDirect(StructAllocator arena, int count, Function<MemorySegment, T> producer) {
        return new PointerBuffer<T>(producer, (int) ValueLayout.ADDRESS.byteSize(), arena.allocate(ValueLayout.ADDRESS, count));
    }
    /**
     * Allocates a new PointerBuffer using the given StructAllocator with an ADDRESS-byte alignment. This PointerBuffer will be of size values.length and consist of pointers to values, in order.
     * @param arena the StructAllocator to use
     * @param values the values to initialize this PointerBuffer to
     * @return a new PointerBuffer
     * @param <T> the Element Type
     */
    @SafeVarargs
    public static <T> PointerBuffer<T> allocateDirect(StructAllocator arena, T...values) {
        final var d =  new PointerBuffer<T>(null, (int) ValueLayout.ADDRESS.byteSize(), arena.allocate(ValueLayout.ADDRESS, values.length));
        for(int i = 0; i < values.length; i++)
            d.set(i, values[i]);
        return d;
    }

    protected PointerBuffer(Function<MemorySegment, T> producer, int elementSize, MemorySegment address) {
        super(producer, elementSize, address);
    }

    public @Nullable T get(int indx) {
        final var v = address.get(ValueLayout.ADDRESS, (long) indx * elementSize).reinterpret(Long.MAX_VALUE);
        if(v.address()==0)
            return null;
        if(cache != null) {
            if (cache[indx] == null || getAddress(cache[indx]).address() != v.address())
                cache[indx] = producer.apply(v);
            return (T) cache[indx];
        }
        return producer.apply(v);
    }

    /**
     * Sets the pointer at the given index to point to some value.
     * @param indx the index
     * @param value the value. May be null, of Type T, a native Buffer, a MemorySegment or an Element.
     * @apiNote Note that the value should match the correct type in memory, or else the behaviour is undefined and may lead to crashes.
     */
    @Override
    public T set(int indx, @Nullable T value) {
        if((indx >= capacity || indx < 0) && isFixedCapacity())
            throw new IndexOutOfBoundsException(indx);
        final var a = get(indx);
        address.setAtIndex(ValueLayout.ADDRESS, indx, getAddress(value));
        if(cache != null)
            cache[indx] = value;
        return a;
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
        if(!isFiniteCapacity())
            throw new IllegalStateException("Buffer has no finite capacity!");
        final var add = getAddress(o);
        for(int i = 0; i < capacity; i++)
            if(add.equals(address.getAtIndex(ValueLayout.ADDRESS, i)))
                return true;
        return false;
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
                if (lastReturned == -1)
                    throw new IllegalStateException();

                PointerBuffer.this.set(lastReturned, t);
            }

            @Override
            public void add(T t) {
                throw new UnsupportedOperationException();
            }
        };
    }

//    /**
//     * {@inheritDoc}
//     * @throws IllegalStateException when the capacity of this ElementBuffer is undefined
//     */
//    @Override
//    public @NonNull Iterator<T> iterator() throws IllegalStateException {
//        if(address.byteSize() == Long.MAX_VALUE)
//            throw new IllegalStateException("Cannot iterate over an ElementBuffer of unknown capacity!");
//        return new Iterator<T>() {
//            int pos = 0;
//            @Override
//            public boolean hasNext() {
//                return pos < capacity();
//            }
//
//            @Override
//            public T next() {
//                final var res = get(pos);
//                pos++;
//                return res;
//            }
//        };
//    }
}
