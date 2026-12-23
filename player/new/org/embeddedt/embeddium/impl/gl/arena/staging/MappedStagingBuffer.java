package org.embeddedt.embeddium.impl.gl.arena.staging;

import org.embeddedt.embeddium.impl.util.Java8;
import it.unimi.dsi.fastutil.PriorityQueue;
import it.unimi.dsi.fastutil.objects.ObjectArrayFIFOQueue;
import org.embeddedt.embeddium.impl.gl.buffer.*;
import org.embeddedt.embeddium.impl.gl.device.CommandList;
import org.embeddedt.embeddium.impl.gl.device.RenderDevice;
import org.embeddedt.embeddium.impl.gl.functions.BufferCopyFunctions;
import org.embeddedt.embeddium.impl.gl.functions.BufferMapRangeFunctions;
import org.embeddedt.embeddium.impl.gl.functions.BufferStorageFunctions;
import org.embeddedt.embeddium.impl.gl.sync.GlFence;
import org.embeddedt.embeddium.impl.gl.util.EnumBitField;
import org.embeddedt.embeddium.impl.common.util.MathUtil;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;

public class MappedStagingBuffer implements StagingBuffer {
    private static final EnumBitField<GlBufferStorageFlags> STORAGE_FLAGS =
            EnumBitField.of(GlBufferStorageFlags.PERSISTENT, GlBufferStorageFlags.CLIENT_STORAGE, GlBufferStorageFlags.MAP_WRITE);

    private static final EnumBitField<GlBufferMapFlags> MAP_FLAGS =
            EnumBitField.of(GlBufferMapFlags.PERSISTENT, GlBufferMapFlags.INVALIDATE_BUFFER, GlBufferMapFlags.WRITE, GlBufferMapFlags.EXPLICIT_FLUSH);

    private final FallbackStagingBuffer fallbackStagingBuffer;

    private final MappedBuffer mappedBuffer;
    private final List<CopyCommand> pendingCopies = new ArrayList<>();
    private final PriorityQueue<FencedMemoryRegion> fencedRegions = new ObjectArrayFIFOQueue<>();

    private int start = 0;
    private int pos = 0;

    private final int capacity;
    private int remaining;

    public MappedStagingBuffer(CommandList commandList) {
        this(commandList, 1024 * 1024 * 16 /* 16 MB */);
    }

    public MappedStagingBuffer(CommandList commandList, int capacity) {
        GlImmutableBuffer buffer = commandList.createImmutableBuffer(capacity, STORAGE_FLAGS);
        GlBufferMapping map = commandList.mapBuffer(buffer, 0, capacity, MAP_FLAGS);

        this.mappedBuffer = new MappedBuffer(buffer, map);
        this.fallbackStagingBuffer = new FallbackStagingBuffer(commandList);
        this.capacity = capacity;
        this.remaining = this.capacity;
    }

    public static boolean isSupported(RenderDevice instance) {
        org.embeddedt.embeddium.impl.gl.functions.DeviceFunctions functions = instance.getDeviceFunctions();
        return functions.bufferStorageFunctions() != BufferStorageFunctions.NONE
                && functions.bufferCopyFunctions() != BufferCopyFunctions.PIXEL_PACK
                && functions.bufferMapRangeFunctions() == BufferMapRangeFunctions.CORE;
    }

    @Override
    public void enqueueCopy(CommandList commandList, ByteBuffer data, GlBuffer dst, long writeOffset) {
        int length = data.remaining();

        if (length > this.remaining) {
            this.fallbackStagingBuffer.enqueueCopy(commandList, data, dst, writeOffset);

            return;
        }

        int remaining = this.capacity - this.pos;

        // Split the transfer in two if we have enough available memory at the end and start of the buffer
        if (length > remaining) {
            int split = length - remaining;

            this.addTransfer(Java8.slice(data, 0, remaining), dst, this.pos, writeOffset);
            this.addTransfer(Java8.slice(data, remaining, split), dst, 0, writeOffset + remaining);

            this.pos = split;
        } else {
            this.addTransfer(data, dst, this.pos, writeOffset);
            this.pos += length;
        }

        this.remaining -= length;
    }

    private void addTransfer(ByteBuffer data, GlBuffer dst, long readOffset, long writeOffset) {
        this.mappedBuffer.map.write(data, (int) readOffset);
        this.pendingCopies.add(new CopyCommand(dst, readOffset, writeOffset, data.remaining()));
    }

    @Override
    public void flush(CommandList commandList) {
        if (this.pendingCopies.isEmpty()) {
            return;
        }

        if (this.pos < this.start) {
            commandList.flushMappedRange(this.mappedBuffer.map, this.start, this.capacity - this.start);
            commandList.flushMappedRange(this.mappedBuffer.map, 0, this.pos);
        } else {
            commandList.flushMappedRange(this.mappedBuffer.map, this.start, this.pos - this.start);
        }

        int bytes = 0;

        for (CopyCommand command : consolidateCopies(this.pendingCopies)) {
            bytes += command.bytes;

            commandList.copyBufferSubData(this.mappedBuffer.buffer, command.buffer, command.readOffset, command.writeOffset, command.bytes);
        }

        this.fencedRegions.enqueue(new FencedMemoryRegion(commandList.createFence(), bytes));

        this.start = this.pos;
    }

    private static List<CopyCommand> consolidateCopies(List<CopyCommand> queue) {
        List<CopyCommand> merged = new ArrayList<>();
        CopyCommand last = null;

        int numCommands = queue.size();
        //noinspection ForLoopReplaceableByForEach
        for (int i = 0; i < numCommands; i++) {
            CopyCommand command = queue.get(i);

            if (last != null) {
                if (last.buffer == command.buffer &&
                        last.writeOffset + last.bytes == command.writeOffset &&
                        last.readOffset + last.bytes == command.readOffset) {
                    last.bytes += command.bytes;
                    continue;
                }
            }

            merged.add(last = new CopyCommand(command));
        }

        queue.clear();

        return merged;
    }

    @Override
    public void delete(CommandList commandList) {
        this.mappedBuffer.delete(commandList);
        this.fallbackStagingBuffer.delete(commandList);
        this.pendingCopies.clear();
    }

    @Override
    public void flip() {
        while (!this.fencedRegions.isEmpty()) {
            MappedStagingBuffer.FencedMemoryRegion region = this.fencedRegions.first();
            GlFence fence = region.fence();

            if (!fence.isCompleted()) {
                break;
            }

            fence.delete();

            this.fencedRegions.dequeue();
            this.remaining += region.length();
        }
    }

    private static final class CopyCommand {
        private final GlBuffer buffer;
        private final long readOffset;
        private final long writeOffset;

        private long bytes;

        private CopyCommand(GlBuffer buffer, long readOffset, long writeOffset, long bytes) {
            this.buffer = buffer;
            this.readOffset = readOffset;
            this.writeOffset = writeOffset;
            this.bytes = bytes;
        }

        public CopyCommand(CopyCommand command) {
            this.buffer = command.buffer;
            this.writeOffset = command.writeOffset;
            this.readOffset = command.readOffset;
            this.bytes = command.bytes;
        }
    }

    // Obsidian Edition: a record in Celeritas, written as a Java 8 class.
    private static final class MappedBuffer {
        private final GlImmutableBuffer buffer;
        private final GlBufferMapping map;

        public MappedBuffer(GlImmutableBuffer buffer, GlBufferMapping map) {
            this.buffer = buffer;
            this.map = map;
        }

        public GlImmutableBuffer buffer() {
            return this.buffer;
        }

        public GlBufferMapping map() {
            return this.map;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof MappedBuffer)) return false;
            MappedBuffer other = (MappedBuffer) o;
            return java.util.Objects.equals(this.buffer, other.buffer) && java.util.Objects.equals(this.map, other.map);
        }

        @Override
        public int hashCode() {
            return java.util.Objects.hash(this.buffer, this.map);
        }

        @Override
        public String toString() {
            return "MappedBuffer[" + "buffer=" + this.buffer + ", " + "map=" + this.map + "]";
        }

        public void delete(CommandList commandList) {
            commandList.unmap(this.map);
            commandList.deleteBuffer(this.buffer);
        }
    }

    // Obsidian Edition: a record in Celeritas, written as a Java 8 class.
    private static final class FencedMemoryRegion {
        private final GlFence fence;
        private final int length;

        public FencedMemoryRegion(GlFence fence, int length) {
            this.fence = fence;
            this.length = length;
        }

        public GlFence fence() {
            return this.fence;
        }

        public int length() {
            return this.length;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof FencedMemoryRegion)) return false;
            FencedMemoryRegion other = (FencedMemoryRegion) o;
            return java.util.Objects.equals(this.fence, other.fence) && this.length == other.length;
        }

        @Override
        public int hashCode() {
            return java.util.Objects.hash(this.fence, this.length);
        }

        @Override
        public String toString() {
            return "FencedMemoryRegion[" + "fence=" + this.fence + ", " + "length=" + this.length + "]";
        }
    }

    @Override
    public String toString() {
        return String.format("Mapped (%s/%s MiB)", MathUtil.toMib(this.remaining), MathUtil.toMib(this.capacity));
    }
}
