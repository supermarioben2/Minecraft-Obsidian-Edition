package com.mitchej123.lwjgl.lwjgl2;

import com.mitchej123.lwjgl.MemoryStack;

import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.nio.LongBuffer;
import java.nio.ShortBuffer;

/**
 * Celeritas's MemoryStack for LWJGL 2.
 *
 * Obsidian Edition: Angelica wraps GTNHLib's stack here, which 1.6.4 doesn't have, so this is a stack of its own,
 * built the way LWJGL 3's MemoryStack works: each thread has one 64 KiB block of native memory, allocations are taken
 * from its top end downwards, and closing a frame gives back everything taken since it was pushed.
 */
public class LWJGL2MemoryStack extends MemoryStack {
    private static final int SIZE = 64 * 1024;
    private static final ThreadLocal<Block> BLOCKS = new ThreadLocal<Block>() {
        @Override
        protected Block initialValue() {
            return new Block();
        }
    };

    /** One thread's memory. Never freed: it lives as long as its thread, as in LWJGL. */
    private static final class Block {
        final long address = MemoryUtilities.nmemAlloc(SIZE);
        int pointer = SIZE;
    }

    private final Block block;
    private final int frame;

    private LWJGL2MemoryStack(Block block) {
        this.block = block;
        this.frame = block.pointer;
    }

    static LWJGL2MemoryStack push() {
        return new LWJGL2MemoryStack(BLOCKS.get());
    }

    @Override
    public void close() {
        this.block.pointer = this.frame;
    }

    @Override
    public long getPointer() {
        return this.block.pointer;
    }

    @Override
    public void setPointer(long pointer) {
        this.block.pointer = (int) pointer;
    }

    @Override
    public long getAddress() {
        return this.block.address;
    }

    @Override
    public int getSize() {
        return SIZE;
    }

    @Override
    public long nmalloc(int size) {
        return this.nmalloc(8, size);
    }

    @Override
    public long nmalloc(int alignment, int size) {
        int pointer = (this.block.pointer - size) & -alignment;
        if (size < 0 || pointer < 0) {
            throw new OutOfMemoryError("Out of stack space.");
        }
        this.block.pointer = pointer;
        return this.block.address + pointer;
    }

    @Override
    public long ncalloc(int alignment, int count, int size) {
        int bytes = count * size;
        long address = this.nmalloc(alignment, bytes);
        MemoryUtilities.memSet(address, 0, bytes);
        return address;
    }

    // ===================== MALLOC OPERATIONS =====================

    @Override
    public ByteBuffer malloc(int size) {
        return MemoryUtilities.memByteBuffer(this.nmalloc(8, size), size);
    }

    @Override
    public ShortBuffer mallocShort(int count) {
        return this.malloc(count * 2).asShortBuffer();
    }

    @Override
    public IntBuffer mallocInt(int count) {
        return this.malloc(count * 4).asIntBuffer();
    }

    @Override
    public LongBuffer mallocLong(int count) {
        return this.malloc(count * 8).asLongBuffer();
    }

    @Override
    public FloatBuffer mallocFloat(int count) {
        return this.malloc(count * 4).asFloatBuffer();
    }

    // ===================== CALLOC OPERATIONS =====================

    @Override
    public ByteBuffer calloc(int size) {
        return MemoryUtilities.memByteBuffer(this.ncalloc(8, 1, size), size);
    }

    @Override
    public ShortBuffer callocShort(int count) {
        return this.calloc(count * 2).asShortBuffer();
    }

    @Override
    public IntBuffer callocInt(int count) {
        return this.calloc(count * 4).asIntBuffer();
    }

    @Override
    public LongBuffer callocLong(int count) {
        return this.calloc(count * 8).asLongBuffer();
    }

    @Override
    public FloatBuffer callocFloat(int count) {
        return this.calloc(count * 4).asFloatBuffer();
    }
}
