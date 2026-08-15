package io.github.kartoffell.klvulkan;

import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.util.ArrayList;
import java.util.List;

/**
 * A StackAllocator is a StructAllocator, which can be rewound and, in effect, be more efficient in cases where a lot of rapit, short-lived small allocations are made.
 */
public class StackAllocator implements StructAllocator, AutoCloseable {


    /**
     * {@return a new StackAllocator backed by a confined Arena.}
     */
    public static StackAllocator ofConfined() {
        return new StackAllocator(Arena.ofConfined());
    }


//    //TODO implement threadlocal stack allocator
//    //TODO -> every push() should match a StackAllocator.close();
//    private static class ThreadLocalStackAllocator {
//        List<StackAllocator> frames = new ArrayList<>();
//        int nextFrameIndex = 0;
//
//        public StackAllocator push() {
//            final int thatFrameIndex = nextFrameIndex;
//            if(frames.size() <= nextFrameIndex) {
//                frames.add(new StackAllocator(Arena.ofConfined()) {
//                    @Override
//                    public void close() {
//                        if(frames.get(thatFrameIndex) != this)
//                            throw new IllegalStateException("Wrong frame pop order!");
//                        pop();
//                    }
//                });
//            }
//            nextFrameIndex++;
//            final var res = frames.get(thatFrameIndex);
//            res.rewind();
//            return res;
//        }
//        public void pop() {
//            nextFrameIndex--;
//        }
//    }
    private static final ThreadLocal<StackAllocator> local = ThreadLocal.withInitial(()->new StackAllocator(Arena.ofConfined()) {
    @Override
    public void close() {
        super.popFrame();
    }

    @Override
    public void reset() {
        throw new UnsupportedOperationException();
    }

    @Override
    public void rewind() {
        throw new UnsupportedOperationException();
    }
});
    /**
     * Returns a StackAllocator that can be used to allocate short-lived objects.
     * @return the StackAllocator
     * @apiNote closing the returned StackAllocator, eg. using it inside a try-with-ressource statement, will pop the frame. This is also the preferred way of usage.
     * @apiNote Note that calling reset or rewind will throw an UnsupportedOperationException
     */
    public static StackAllocator push() {
        return local.get().pushFrame();
    }

//    public static long[] getCurrentStackMetrics() {
//        final var l = local.get();
//        long usage = 0, capacity = 0;
//        for(final var d : l.frames)
//            for(final var u : d.currentFrame) {
//                usage += u.offset;
//                capacity += u.segment.byteSize();
//            }
//        return new long[]{l.nextFrameIndex, l.frames.size(), usage, capacity};
//    }

    public static int INIT_SIZE = 64;

    protected Arena arena;

    private static final class entry {
        MemorySegment segment;
        long offset = 0L;
    }

    private ArrayList<entry> currentFrame = new ArrayList<>();
    private final ArrayList<ArrayList<entry>> frames = new ArrayList<>();
    protected int currentFrameIndex = 0;

    StackAllocator(Arena arena) {
        this.arena = arena;
        this.frames.add(currentFrame);
        addBlock(0);
    }

    boolean canAllocate(entry segment, long byteSize, long byteAlignment) {
        long min = segment.segment.address();
        long start = alignUp(min + segment.offset, byteAlignment) - min;
        return start + byteSize <= segment.segment.byteSize();
    }

    MemorySegment trySlice(entry segment, long byteSize, long byteAlignment) {
        long min = segment.segment.address();
        long start = alignUp(min + segment.offset, byteAlignment) - min;
        MemorySegment slice = segment.segment.asSlice(start, byteSize, byteAlignment);
        segment.offset = start + byteSize;
        slice.fill((byte) 0); //0-initialize everything
        return slice;
    }

    /**
     * {@return a new memory segment with the given {@code byteSize} and
     *          {@code byteAlignment} and zero-initializes it}
     *
     * @param byteSize the size (in bytes) of the block of memory
     *                 to be allocated
     * @param byteAlignment the alignment (in bytes) of the block of memory
     *                      to be allocated
     * @throws IllegalArgumentException if {@code byteSize < 0},
     *         {@code byteAlignment <= 0},
     *         or if {@code byteAlignment} is not a power of 2
     */
    @Override
    public MemorySegment allocate(long byteSize, long byteAlignment) {
        if (byteSize < 0)
            throw new IllegalArgumentException("Negative byte size: " + byteSize);
        if (byteAlignment <= 0 || (byteAlignment & (byteAlignment - 1)) != 0)
            throw new IllegalArgumentException("Alignment must be a positive power of two: " + byteAlignment);
        for(int i = 0; i < currentFrame.size(); i++) {
            final var mem = currentFrame.get(i);
            if(canAllocate(mem, byteSize, byteAlignment))
                return trySlice(mem, byteSize, byteAlignment);
        }
        addBlock(byteSize+byteAlignment);
        return trySlice(currentFrame.getLast(), byteSize, byteAlignment);
    }

    void addBlock(long minSize) {
        final var segment = arena.allocate(Math.max((long) INIT_SIZE << currentFrame.size(), minSize), 8);
        for(final var f : frames) {
            final var e = new entry();
            e.segment = segment;
            f.add(e);
        }
    }

    void addFrame() {
        final var nw = new ArrayList<entry>();
        for(final var e : currentFrame) {
            final var n = new entry();
            n.segment = e.segment;
            nw.add(n);
        }
        frames.add(nw);
    }

    static long alignUp(long n, long alignment) {
        return (n + alignment - 1) & -alignment;
    }


    /**
     * Pushes a new frame, which can be later popped of using {@link StackAllocator#popFrame()}.
     */
    public StackAllocator pushFrame() {
        int thatFrameIndex = currentFrameIndex+1;
        final var previousFrame = currentFrame;
        if(frames.size() <= thatFrameIndex)
            addFrame();
        selectFrame(thatFrameIndex);
        for(int i = 0; i < previousFrame.size(); i++)
            currentFrame.get(i).offset = previousFrame.get(i).offset;
        return this;
    }

    /**
     * Pops the current frame, marking all allocations made between this and the previous push as free.
     * @throws IllegalStateException when no frame was pushed to be popped of.
     */
    public void popFrame() {
        if(currentFrameIndex == 0)
            throw new IllegalStateException("Cannot pop Frame! Already at bottom.");
        currentFrame.forEach((fr)->{
            fr.offset = 0;
        });
        selectFrame(currentFrameIndex-1);
    }

    void selectFrame(int index) {
        this.currentFrame = frames.get(index);
        currentFrameIndex = index;
    }

    /**
     * Rewinds the StackAllocator.
     *
     * @apiNote This function does not necessarily invalidate all allocations. But the backing memory might be used by subsequent ones by this instance, so care should be taken.
     */
    public void rewind() {
        frames.forEach((f)->f.forEach((e)->e.offset = 0));
        selectFrame(0);
    }
    /**
     * Rewinds the current Frame.
     *
     * @apiNote This function does not necessarily invalidate all allocations. But the backing memory might be used by subsequent ones by this instance, so care should be taken.
     */
    public void rewindFrame() {
        currentFrame.forEach((e)->e.offset = 0);
        selectFrame(0);
    }
    /**
     * Resets the StackAllocator.
     * @apiNote All allocations are made invalid and backing memory is freed.
     */
    public void reset() {
        arena.close();
        arena = Arena.ofConfined();
        currentFrame.clear();
        frames.clear();
        currentFrameIndex = 0;
        addBlock(0);
    }

    /**
     *
     * {@return the currently used amount of bytes}
     */
    public long getUsage() {
        long usage = 0;
        for(final var u : currentFrame) {
            usage += u.offset;
        }
        return usage;
    }

    /**
     *
     * {@return the sum of capacities of all backing buffers.}
     */
    public long getCapacity() {
        long capacity = 0;
        for(final var u : currentFrame) {
            capacity += u.segment.byteSize();
        }
        return capacity;
    }

    @Override
    public void close() {
        arena.close();
        currentFrameIndex = -5;
    }

    @Override
    public String toString() {
        long occupied = 0, total = 0, frameOccupied = 0, frameTotal = 0;
        for (final var mem : currentFrame) {
            occupied += mem.offset;
            total += mem.segment.byteSize();
        }
        if(currentFrameIndex != 0) {
            for (final var mem : frames.get(currentFrameIndex-1)) {
                frameOccupied += mem.offset;
                frameTotal += mem.segment.byteSize();
            }
        }
        return String.format("[StackAllocator %s/%s bytes, %s blocks, frame %s/%s (%s/%s bytes)]", occupied, total, currentFrame.size(), currentFrameIndex, frames.size(), occupied-frameOccupied, total-frameTotal);
    }
}
