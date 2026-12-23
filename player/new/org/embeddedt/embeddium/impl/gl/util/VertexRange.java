package org.embeddedt.embeddium.impl.gl.util;

// Obsidian Edition: a record in Celeritas, written as a Java 8 class.
public final class VertexRange {
    private final int vertexStart;
    private final int vertexCount;

    public VertexRange(int vertexStart, int vertexCount) {
        this.vertexStart = vertexStart;
        this.vertexCount = vertexCount;
    }

    public int vertexStart() {
        return this.vertexStart;
    }

    public int vertexCount() {
        return this.vertexCount;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof VertexRange)) return false;
        VertexRange other = (VertexRange) o;
        return this.vertexStart == other.vertexStart && this.vertexCount == other.vertexCount;
    }

    @Override
    public int hashCode() {
        return java.util.Objects.hash(this.vertexStart, this.vertexCount);
    }

    @Override
    public String toString() {
        return "VertexRange[" + "vertexStart=" + this.vertexStart + ", " + "vertexCount=" + this.vertexCount + "]";
    }
}
