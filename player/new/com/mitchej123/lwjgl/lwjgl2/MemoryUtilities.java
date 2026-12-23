package com.mitchej123.lwjgl.lwjgl2;

import java.lang.reflect.Field;
import java.nio.Buffer;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.IntBuffer;
import java.nio.charset.StandardCharsets;
import sun.misc.Unsafe;

/**
 * Obsidian Edition: native memory for Celeritas on LWJGL 2. Angelica gets these from GTNHLib, which 1.6.4 doesn't
 * have; this is written from scratch with the same method names, on Java's Unsafe, the way LWJGL 3 does it.
 * Memory from memAlloc/nmemAlloc must be given back with memFree/nmemFree.
 */
final class MemoryUtilities {
    static final Unsafe UNSAFE;
    private static final long ADDRESS;
    private static final long CAPACITY;
    private static final long LIMIT;
    private static final long MARK;
    private static final long POSITION;
    private static final Class<?> DIRECT_BYTE_BUFFER = ByteBuffer.allocateDirect(0).getClass();

    static {
        try {
            Field f = Unsafe.class.getDeclaredField("theUnsafe");
            f.setAccessible(true);
            UNSAFE = (Unsafe) f.get(null);
            ADDRESS = UNSAFE.objectFieldOffset(Buffer.class.getDeclaredField("address"));
            CAPACITY = UNSAFE.objectFieldOffset(Buffer.class.getDeclaredField("capacity"));
            LIMIT = UNSAFE.objectFieldOffset(Buffer.class.getDeclaredField("limit"));
            MARK = UNSAFE.objectFieldOffset(Buffer.class.getDeclaredField("mark"));
            POSITION = UNSAFE.objectFieldOffset(Buffer.class.getDeclaredField("position"));
        } catch (ReflectiveOperationException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    static final int POINTER_SIZE = UNSAFE.addressSize();

    private MemoryUtilities() {
    }

    static long nmemAlloc(long size) {
        return UNSAFE.allocateMemory(Math.max(size, 1));
    }

    static long nmemCalloc(long count, long size) {
        long bytes = Math.max(count * size, 1);
        long address = UNSAFE.allocateMemory(bytes);
        UNSAFE.setMemory(address, bytes, (byte) 0);
        return address;
    }

    static long nmemRealloc(long ptr, long size) {
        return ptr == 0 ? nmemAlloc(size) : UNSAFE.reallocateMemory(ptr, Math.max(size, 1));
    }

    static void nmemFree(long ptr) {
        if (ptr != 0) {
            UNSAFE.freeMemory(ptr);
        }
    }

    static ByteBuffer memAlloc(int size) {
        return memByteBuffer(nmemAlloc(size), size);
    }

    static ByteBuffer memCalloc(int size) {
        return memByteBuffer(nmemCalloc(1, size), size);
    }

    static ByteBuffer memRealloc(ByteBuffer buffer, int size) {
        if (buffer == null) {
            return memAlloc(size);
        }
        ByteBuffer moved = memByteBuffer(nmemRealloc(memAddress0(buffer), size), size);
        moved.position(Math.min(buffer.position(), size));
        return moved;
    }

    static void memFree(Buffer buffer) {
        if (buffer != null) {
            nmemFree(memAddress0(buffer));
        }
    }

    /** A buffer over memory that already exists; it doesn't own it. Native byte order, like LWJGL's. */
    static ByteBuffer memByteBuffer(long address, int capacity) {
        if (address == 0) {
            return null;
        }
        try {
            ByteBuffer buffer = (ByteBuffer) UNSAFE.allocateInstance(DIRECT_BYTE_BUFFER);
            UNSAFE.putLong(buffer, ADDRESS, address);
            UNSAFE.putInt(buffer, MARK, -1);
            UNSAFE.putInt(buffer, POSITION, 0);
            UNSAFE.putInt(buffer, LIMIT, capacity);
            UNSAFE.putInt(buffer, CAPACITY, capacity);
            return buffer.order(ByteOrder.nativeOrder());
        } catch (InstantiationException e) {
            throw new IllegalStateException(e);
        }
    }

    static IntBuffer memAllocInt(int count) {
        return memAlloc(count * 4).asIntBuffer();
    }

    /** The address of the buffer's first element. */
    static long memAddress0(Buffer buffer) {
        return UNSAFE.getLong(buffer, ADDRESS);
    }

    /** The address of the buffer's current position. */
    static long memAddress(Buffer buffer) {
        return memAddress(buffer, buffer.position());
    }

    static long memAddress(Buffer buffer, int position) {
        return memAddress0(buffer) + ((long) position << shift(buffer));
    }

    private static int shift(Buffer buffer) {
        if (buffer instanceof ByteBuffer) return 0;
        if (buffer instanceof java.nio.ShortBuffer || buffer instanceof java.nio.CharBuffer) return 1;
        if (buffer instanceof java.nio.IntBuffer || buffer instanceof java.nio.FloatBuffer) return 2;
        return 3;
    }

    static ByteBuffer memUTF8(CharSequence text, boolean nullTerminated) {
        byte[] bytes = text.toString().getBytes(StandardCharsets.UTF_8);
        ByteBuffer buffer = ByteBuffer.allocateDirect(bytes.length + (nullTerminated ? 1 : 0)).order(ByteOrder.nativeOrder());
        buffer.put(bytes);
        if (nullTerminated) {
            buffer.put((byte) 0);
        }
        buffer.flip();
        return buffer;
    }

    static void memSet(long address, int value, long bytes) {
        UNSAFE.setMemory(address, bytes, (byte) value);
    }

    static void memCopy(long src, long dst, long bytes) {
        UNSAFE.copyMemory(src, dst, bytes);
    }

    static void memPutByte(long address, byte value) { UNSAFE.putByte(address, value); }
    static void memPutShort(long address, short value) { UNSAFE.putShort(address, value); }
    static void memPutInt(long address, int value) { UNSAFE.putInt(address, value); }
    static void memPutFloat(long address, float value) { UNSAFE.putFloat(address, value); }
    static void memPutLong(long address, long value) { UNSAFE.putLong(address, value); }
    static void memPutAddress(long address, long value) { UNSAFE.putAddress(address, value); }
    static byte memGetByte(long address) { return UNSAFE.getByte(address); }
    static short memGetShort(long address) { return UNSAFE.getShort(address); }
    static int memGetInt(long address) { return UNSAFE.getInt(address); }
    static float memGetFloat(long address) { return UNSAFE.getFloat(address); }
    static long memGetLong(long address) { return UNSAFE.getLong(address); }
    static long memGetAddress(long address) { return UNSAFE.getAddress(address); }
}
