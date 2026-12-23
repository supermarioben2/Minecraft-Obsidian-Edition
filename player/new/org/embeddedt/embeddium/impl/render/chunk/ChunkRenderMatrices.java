package org.embeddedt.embeddium.impl.render.chunk;

import org.joml.Matrix4f;
import org.joml.Matrix4fc;

import java.nio.FloatBuffer;

// Obsidian Edition: a record in Celeritas, written as a Java 8 class.
public final class ChunkRenderMatrices {
    private final Matrix4fc projection;
    private final Matrix4fc modelView;

    public ChunkRenderMatrices(Matrix4fc projection, Matrix4fc modelView) {
        this.projection = projection;
        this.modelView = modelView;
    }

    public Matrix4fc projection() {
        return this.projection;
    }

    public Matrix4fc modelView() {
        return this.modelView;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ChunkRenderMatrices)) return false;
        ChunkRenderMatrices other = (ChunkRenderMatrices) o;
        return java.util.Objects.equals(this.projection, other.projection) && java.util.Objects.equals(this.modelView, other.modelView);
    }

    @Override
    public int hashCode() {
        return java.util.Objects.hash(this.projection, this.modelView);
    }

    @Override
    public String toString() {
        return "ChunkRenderMatrices[" + "projection=" + this.projection + ", " + "modelView=" + this.modelView + "]";
    }

    public ChunkRenderMatrices(FloatBuffer projection, FloatBuffer modelView) {
        this(new Matrix4f(projection), new Matrix4f(modelView));
    }
}
