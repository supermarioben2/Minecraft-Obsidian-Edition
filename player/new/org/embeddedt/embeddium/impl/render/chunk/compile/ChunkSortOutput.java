package org.embeddedt.embeddium.impl.render.chunk.compile;

import it.unimi.dsi.fastutil.objects.Reference2ReferenceMap;
import org.embeddedt.embeddium.impl.common.util.NativeBuffer;
import org.embeddedt.embeddium.impl.render.chunk.RenderSection;
import org.embeddedt.embeddium.impl.render.chunk.terrain.TerrainRenderPass;

public class ChunkSortOutput extends ChunkTaskOutput {
    // Obsidian Edition: a record in Celeritas, written as a Java 8 class.
    public static final class SortedMesh {
        private final NativeBuffer indexData;

        public SortedMesh(NativeBuffer indexData) {
            this.indexData = indexData;
        }

        public NativeBuffer indexData() {
            return this.indexData;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof SortedMesh)) return false;
            SortedMesh other = (SortedMesh) o;
            return java.util.Objects.equals(this.indexData, other.indexData);
        }

        @Override
        public int hashCode() {
            return java.util.Objects.hash(this.indexData);
        }

        @Override
        public String toString() {
            return "SortedMesh[" + "indexData=" + this.indexData + "]";
        }
    }

    public final Reference2ReferenceMap<TerrainRenderPass, SortedMesh> meshes;

    public ChunkSortOutput(RenderSection render, int buildTime, Reference2ReferenceMap<TerrainRenderPass, SortedMesh> meshes) {
        super(render, buildTime);
        this.meshes = meshes;
    }

    @Override
    public void delete() {
        for (SortedMesh data : this.meshes.values()) {
            data.indexData().free();
        }
    }
}
