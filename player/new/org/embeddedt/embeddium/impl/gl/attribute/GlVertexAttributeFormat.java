package org.embeddedt.embeddium.impl.gl.attribute;

import org.embeddedt.embeddium.impl.gl.lwjgl2.GL20C;

/**
 * An enumeration over the supported data types that can be used for vertex attributes.
 */
// Obsidian Edition: a record in Celeritas, written as a Java 8 class.
public final class GlVertexAttributeFormat {
    private final int typeId;
    private final int size;

    public GlVertexAttributeFormat(int typeId, int size) {
        this.typeId = typeId;
        this.size = size;
    }

    public int typeId() {
        return this.typeId;
    }

    public int size() {
        return this.size;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof GlVertexAttributeFormat)) return false;
        GlVertexAttributeFormat other = (GlVertexAttributeFormat) o;
        return this.typeId == other.typeId && this.size == other.size;
    }

    @Override
    public int hashCode() {
        return java.util.Objects.hash(this.typeId, this.size);
    }

    @Override
    public String toString() {
        return "GlVertexAttributeFormat[" + "typeId=" + this.typeId + ", " + "size=" + this.size + "]";
    }

    public static final GlVertexAttributeFormat FLOAT = new GlVertexAttributeFormat(GL20C.GL_FLOAT, 4);
    public static final GlVertexAttributeFormat SHORT = new GlVertexAttributeFormat(GL20C.GL_SHORT, 2);
    public static final GlVertexAttributeFormat UNSIGNED_SHORT = new GlVertexAttributeFormat(GL20C.GL_UNSIGNED_SHORT, 2);
    public static final GlVertexAttributeFormat BYTE = new GlVertexAttributeFormat(GL20C.GL_BYTE, 1);
    public static final GlVertexAttributeFormat UNSIGNED_BYTE = new GlVertexAttributeFormat(GL20C.GL_UNSIGNED_BYTE, 1);
    public static final GlVertexAttributeFormat UNSIGNED_INT = new GlVertexAttributeFormat(GL20C.GL_UNSIGNED_INT, 4);
}
