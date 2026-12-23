package org.embeddedt.embeddium.impl.gl.buffer;

import org.embeddedt.embeddium.impl.gl.attribute.GlVertexFormat;
import org.embeddedt.embeddium.impl.common.util.NativeBuffer;

/**
 * Helper type for tagging the vertex format alongside the raw buffer data.
 */
// Obsidian Edition: a record in Celeritas, written as a Java 8 class.
public final class IndexedVertexData {
    private final GlVertexFormat vertexFormat;
    private final NativeBuffer vertexBuffer;
    private final NativeBuffer indexBuffer;

    public IndexedVertexData(GlVertexFormat vertexFormat, NativeBuffer vertexBuffer, NativeBuffer indexBuffer) {
        this.vertexFormat = vertexFormat;
        this.vertexBuffer = vertexBuffer;
        this.indexBuffer = indexBuffer;
    }

    public GlVertexFormat vertexFormat() {
        return this.vertexFormat;
    }

    public NativeBuffer vertexBuffer() {
        return this.vertexBuffer;
    }

    public NativeBuffer indexBuffer() {
        return this.indexBuffer;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof IndexedVertexData)) return false;
        IndexedVertexData other = (IndexedVertexData) o;
        return java.util.Objects.equals(this.vertexFormat, other.vertexFormat) && java.util.Objects.equals(this.vertexBuffer, other.vertexBuffer) && java.util.Objects.equals(this.indexBuffer, other.indexBuffer);
    }

    @Override
    public int hashCode() {
        return java.util.Objects.hash(this.vertexFormat, this.vertexBuffer, this.indexBuffer);
    }

    @Override
    public String toString() {
        return "IndexedVertexData[" + "vertexFormat=" + this.vertexFormat + ", " + "vertexBuffer=" + this.vertexBuffer + ", " + "indexBuffer=" + this.indexBuffer + "]";
    }

    public void delete() {
        this.vertexBuffer.free();
        this.indexBuffer.free();
    }
}
