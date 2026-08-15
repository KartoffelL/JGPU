package io.github.kartoffell.klvulkan;

import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.SegmentAllocator;
import java.lang.foreign.ValueLayout;
import java.nio.*;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;

/**
 * A specialized SegmentAllocator used to interact with the vulkan API.
 */
public interface StructAllocator extends SegmentAllocator, AutoCloseable{

    /**
     * {@return a new StructAllocator using this arena}
     * @param arena the arena
     * @apiNote this implementation will not close the arena.
     */
    static StructAllocator wrapArena(final Arena arena) {
        return new StructAllocator() {
            @Override
            public void close() {}

            @Override
            public MemorySegment allocate(long byteSize, long byteAlignment) {
                return arena.allocate(byteSize, byteAlignment);
            }
        };
    }

    /**
     * {@return a new StructAllocator using this arena}
     * @param arena the arena
     * @apiNote this implementation will close the arena.
     */
    static StructAllocator ofArena(final Arena arena) {
        return new StructAllocator() {
            @Override
            public void close() {
                arena.close();
            }

            @Override
            public MemorySegment allocate(long byteSize, long byteAlignment) {
                return arena.allocate(byteSize, byteAlignment);
            }
        };
    }

    default <T> PointerBuffer<T> pointer(T... elements) {
        return PointerBuffer.allocateDirect(this, elements);
    }
    default <T> ElementBuffer<T> array(int size, int alignment, T... elements) {
        return ElementBuffer.allocateDirect(this, size, alignment, elements);
    }

    default ByteBuffer bytes(byte value) {
        return this.allocateFrom(ValueLayout.JAVA_BYTE, value)
                .asByteBuffer()
                .order(ByteOrder.nativeOrder());
    }

    default ByteBuffer bytes(byte... values) {
        return this.allocateFrom(ValueLayout.JAVA_BYTE, values)
                .asByteBuffer()
                .order(ByteOrder.nativeOrder());
    }

    default ByteBuffer allocateByte(int count) {
        return this.allocate(ValueLayout.JAVA_BYTE, count)
                .asByteBuffer()
                .order(ByteOrder.nativeOrder());
    }


    default ShortBuffer shorts(short value) {
        return this.allocateFrom(ValueLayout.JAVA_SHORT, value)
                .asByteBuffer()
                .order(ByteOrder.nativeOrder())
                .asShortBuffer();
    }

    default ShortBuffer shorts(short... values) {
        return this.allocateFrom(ValueLayout.JAVA_SHORT, values)
                .asByteBuffer()
                .order(ByteOrder.nativeOrder())
                .asShortBuffer();
    }

    default ShortBuffer allocateShort(int count) {
        return this.allocate(ValueLayout.JAVA_SHORT, count)
                .asByteBuffer()
                .order(ByteOrder.nativeOrder())
                .asShortBuffer();
    }


    default IntBuffer ints(int value) {
        return this.allocateFrom(ValueLayout.JAVA_INT, value)
                .asByteBuffer()
                .order(ByteOrder.nativeOrder())
                .asIntBuffer();
    }

    default IntBuffer ints(int... values) {
        return this.allocateFrom(ValueLayout.JAVA_INT, values)
                .asByteBuffer()
                .order(ByteOrder.nativeOrder())
                .asIntBuffer();
    }

    default IntBuffer allocateInt(int count) {
        return this.allocate(ValueLayout.JAVA_INT, count)
                .asByteBuffer()
                .order(ByteOrder.nativeOrder())
                .asIntBuffer();
    }


    default LongBuffer longs(long value) {
        return this.allocateFrom(ValueLayout.JAVA_LONG, value)
                .asByteBuffer()
                .order(ByteOrder.nativeOrder())
                .asLongBuffer();
    }

    default LongBuffer longs(long... values) {
        return this.allocateFrom(ValueLayout.JAVA_LONG, values)
                .asByteBuffer()
                .order(ByteOrder.nativeOrder())
                .asLongBuffer();
    }

    default LongBuffer allocateLong(int count) {
        return this.allocate(ValueLayout.JAVA_LONG, count)
                .asByteBuffer()
                .order(ByteOrder.nativeOrder())
                .asLongBuffer();
    }


    default FloatBuffer floats(float value) {
        return this.allocateFrom(ValueLayout.JAVA_FLOAT, value)
                .asByteBuffer()
                .order(ByteOrder.nativeOrder())
                .asFloatBuffer();
    }

    default FloatBuffer floats(float... values) {
        return this.allocateFrom(ValueLayout.JAVA_FLOAT, values)
                .asByteBuffer()
                .order(ByteOrder.nativeOrder())
                .asFloatBuffer();
    }

    default FloatBuffer allocateFloat(int count) {
        return this.allocate(ValueLayout.JAVA_FLOAT, count)
                .asByteBuffer()
                .order(ByteOrder.nativeOrder())
                .asFloatBuffer();
    }


    default DoubleBuffer doubles(double value) {
        return this.allocateFrom(ValueLayout.JAVA_DOUBLE, value)
                .asByteBuffer()
                .order(ByteOrder.nativeOrder())
                .asDoubleBuffer();
    }

    default DoubleBuffer doubles(double... values) {
        return this.allocateFrom(ValueLayout.JAVA_DOUBLE, values)
                .asByteBuffer()
                .order(ByteOrder.nativeOrder())
                .asDoubleBuffer();
    }

    default DoubleBuffer allocateDouble(int count) {
        return this.allocate(ValueLayout.JAVA_DOUBLE, count)
                .asByteBuffer()
                .order(ByteOrder.nativeOrder())
                .asDoubleBuffer();
    }


    default CharBuffer chars(char value) {
        return this.allocateFrom(ValueLayout.JAVA_CHAR, value)
                .asByteBuffer()
                .order(ByteOrder.nativeOrder())
                .asCharBuffer();
    }

    default CharBuffer chars(char... values) {
        return this.allocateFrom(ValueLayout.JAVA_CHAR, values)
                .asByteBuffer()
                .order(ByteOrder.nativeOrder())
                .asCharBuffer();
    }

    default CharBuffer allocateChar(int count) {
        return this.allocate(ValueLayout.JAVA_CHAR, count)
                .asByteBuffer()
                .order(ByteOrder.nativeOrder())
                .asCharBuffer();
    }

    default CString string(Charset charset, String string) {
        return CString.allocateDirect(this, string);
    }
    default PointerBuffer<CString> strings(Charset charset, String...string) {
        final var res = PointerBuffer.allocateDirect(this, string.length, CString::wrap);
        for(int i = 0; i < string.length; i++) {
            res.getMemory(i).set(ValueLayout.ADDRESS, 0, wrap(string[0], charset));
        }
        return res;
    }
    private MemorySegment wrap(String string, Charset charset) {
        final var b = string.getBytes(charset);
        final var bb = new byte[b.length+1];
        System.arraycopy(b, 0, bb, 0, b.length);
        return this.allocateFrom(ValueLayout.JAVA_BYTE, bb);
    }

    @Override
    void close();
}
