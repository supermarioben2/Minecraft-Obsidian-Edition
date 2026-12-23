package org.embeddedt.embeddium.impl.gl.functions;

// Obsidian Edition: a record in Celeritas, written as a Java 8 class.
public final class DeviceFunctions {
    private final BufferStorageFunctions bufferStorageFunctions;
    private final MultidrawFunctions multidrawFunctions;
    private final BufferCopyFunctions bufferCopyFunctions;
    private final BufferMapRangeFunctions bufferMapRangeFunctions;

    public DeviceFunctions(BufferStorageFunctions bufferStorageFunctions, MultidrawFunctions multidrawFunctions, BufferCopyFunctions bufferCopyFunctions, BufferMapRangeFunctions bufferMapRangeFunctions) {
        this.bufferStorageFunctions = bufferStorageFunctions;
        this.multidrawFunctions = multidrawFunctions;
        this.bufferCopyFunctions = bufferCopyFunctions;
        this.bufferMapRangeFunctions = bufferMapRangeFunctions;
    }

    public BufferStorageFunctions bufferStorageFunctions() {
        return this.bufferStorageFunctions;
    }

    public MultidrawFunctions multidrawFunctions() {
        return this.multidrawFunctions;
    }

    public BufferCopyFunctions bufferCopyFunctions() {
        return this.bufferCopyFunctions;
    }

    public BufferMapRangeFunctions bufferMapRangeFunctions() {
        return this.bufferMapRangeFunctions;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof DeviceFunctions)) return false;
        DeviceFunctions other = (DeviceFunctions) o;
        return java.util.Objects.equals(this.bufferStorageFunctions, other.bufferStorageFunctions) && java.util.Objects.equals(this.multidrawFunctions, other.multidrawFunctions) && java.util.Objects.equals(this.bufferCopyFunctions, other.bufferCopyFunctions) && java.util.Objects.equals(this.bufferMapRangeFunctions, other.bufferMapRangeFunctions);
    }

    @Override
    public int hashCode() {
        return java.util.Objects.hash(this.bufferStorageFunctions, this.multidrawFunctions, this.bufferCopyFunctions, this.bufferMapRangeFunctions);
    }

    @Override
    public String toString() {
        return "DeviceFunctions[" + "bufferStorageFunctions=" + this.bufferStorageFunctions + ", " + "multidrawFunctions=" + this.multidrawFunctions + ", " + "bufferCopyFunctions=" + this.bufferCopyFunctions + ", " + "bufferMapRangeFunctions=" + this.bufferMapRangeFunctions + "]";
    }

    public DeviceFunctions() {
        this(
                BufferStorageFunctions.pickBest(),
                MultidrawFunctions.pickBest(),
                BufferCopyFunctions.pickBest(),
                BufferMapRangeFunctions.pickBest()
        );
    }
}
