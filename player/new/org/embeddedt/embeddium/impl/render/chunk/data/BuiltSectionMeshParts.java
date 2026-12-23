package org.embeddedt.embeddium.impl.render.chunk.data;

import it.unimi.dsi.fastutil.objects.Reference2ReferenceMap;
import it.unimi.dsi.fastutil.objects.Reference2ReferenceOpenHashMap;
import org.embeddedt.embeddium.impl.gl.util.VertexRange;
import org.embeddedt.embeddium.impl.common.util.NativeBuffer;
import org.embeddedt.embeddium.impl.model.quad.properties.ModelQuadFacing;
import org.embeddedt.embeddium.impl.render.chunk.compile.ChunkBuildBuffers;
import org.embeddedt.embeddium.impl.render.chunk.sorting.TranslucentQuadAnalyzer;
import org.embeddedt.embeddium.impl.render.chunk.terrain.TerrainRenderPass;

import java.util.Map;

// Obsidian Edition: a record in Celeritas, written as a Java 8 class.
public final class BuiltSectionMeshParts {
    private final NativeBuffer vertexBuffer;
    private final NativeBuffer indexBuffer;
    private final TranslucentQuadAnalyzer.SortState sortState;
    private final Map<ModelQuadFacing, VertexRange> ranges;

    public BuiltSectionMeshParts(NativeBuffer vertexBuffer, NativeBuffer indexBuffer, TranslucentQuadAnalyzer.SortState sortState, Map<ModelQuadFacing, VertexRange> ranges) {
        this.vertexBuffer = vertexBuffer;
        this.indexBuffer = indexBuffer;
        this.sortState = sortState;
        this.ranges = ranges;
    }

    public NativeBuffer vertexBuffer() {
        return this.vertexBuffer;
    }

    public NativeBuffer indexBuffer() {
        return this.indexBuffer;
    }

    public TranslucentQuadAnalyzer.SortState sortState() {
        return this.sortState;
    }

    public Map<ModelQuadFacing, VertexRange> ranges() {
        return this.ranges;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof BuiltSectionMeshParts)) return false;
        BuiltSectionMeshParts other = (BuiltSectionMeshParts) o;
        return java.util.Objects.equals(this.vertexBuffer, other.vertexBuffer) && java.util.Objects.equals(this.indexBuffer, other.indexBuffer) && java.util.Objects.equals(this.sortState, other.sortState) && java.util.Objects.equals(this.ranges, other.ranges);
    }

    @Override
    public int hashCode() {
        return java.util.Objects.hash(this.vertexBuffer, this.indexBuffer, this.sortState, this.ranges);
    }

    @Override
    public String toString() {
        return "BuiltSectionMeshParts[" + "vertexBuffer=" + this.vertexBuffer + ", " + "indexBuffer=" + this.indexBuffer + ", " + "sortState=" + this.sortState + ", " + "ranges=" + this.ranges + "]";
    }

    public void free() {
        vertexBuffer.free();
        if (indexBuffer != null) {
            indexBuffer.free();
        }
    }

    public static Reference2ReferenceMap<TerrainRenderPass, BuiltSectionMeshParts> groupFromBuildBuffers(ChunkBuildBuffers buffers, float relativeCameraX, float relativeCameraY, float relativeCameraZ) {
        Reference2ReferenceMap<TerrainRenderPass, BuiltSectionMeshParts> meshes = new Reference2ReferenceOpenHashMap<>();

        for (TerrainRenderPass pass : buffers.getBuilderPasses()) {
            BuiltSectionMeshParts mesh = buffers.createMesh(pass, relativeCameraX, relativeCameraY, relativeCameraZ);

            if (mesh != null) {
                meshes.put(pass, mesh);
            }
        }

        return meshes;
    }
}
