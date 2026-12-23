package org.embeddedt.embeddium.impl.gl.tessellation;

import org.embeddedt.embeddium.impl.gl.attribute.GlVertexAttributeBinding;
import org.embeddedt.embeddium.impl.gl.buffer.GlBuffer;
import org.embeddedt.embeddium.impl.gl.buffer.GlBufferTarget;

import java.util.Objects;

// Obsidian Edition: a record in Celeritas, written as a Java 8 class.
public final class TessellationBinding {
    private final GlBufferTarget target;
    private final GlBuffer buffer;
    private final GlVertexAttributeBinding[] attributeBindings;

    public TessellationBinding(GlBufferTarget target, GlBuffer buffer, GlVertexAttributeBinding[] attributeBindings) {
        this.target = target;
        this.buffer = buffer;
        this.attributeBindings = attributeBindings;
    }

    public GlBufferTarget target() {
        return this.target;
    }

    public GlBuffer buffer() {
        return this.buffer;
    }

    public GlVertexAttributeBinding[] attributeBindings() {
        return this.attributeBindings;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof TessellationBinding)) return false;
        TessellationBinding other = (TessellationBinding) o;
        return java.util.Objects.equals(this.target, other.target) && java.util.Objects.equals(this.buffer, other.buffer) && java.util.Objects.equals(this.attributeBindings, other.attributeBindings);
    }

    @Override
    public int hashCode() {
        return java.util.Objects.hash(this.target, this.buffer, this.attributeBindings);
    }

    @Override
    public String toString() {
        return "TessellationBinding[" + "target=" + this.target + ", " + "buffer=" + this.buffer + ", " + "attributeBindings=" + this.attributeBindings + "]";
    }

    public static TessellationBinding forVertexBuffer(GlBuffer buffer, GlVertexAttributeBinding[] attributes) {
        Objects.requireNonNull(attributes);
        return new TessellationBinding(GlBufferTarget.ARRAY_BUFFER, buffer, attributes);
    }

    public static TessellationBinding forElementBuffer(GlBuffer buffer) {
        return new TessellationBinding(GlBufferTarget.ELEMENT_BUFFER, buffer, new GlVertexAttributeBinding[0]);
    }
}
