package org.embeddedt.embeddium.impl.render.chunk.shader;

import org.embeddedt.embeddium.impl.gl.shader.ShaderConstants;
import org.embeddedt.embeddium.impl.render.chunk.terrain.TerrainRenderPass;

import java.util.List;

// Obsidian Edition: a record in Celeritas, written as a Java 8 class.
public final class ChunkShaderOptions {
    private final List<ChunkShaderComponent.Factory<?>> components;
    private final TerrainRenderPass pass;

    public ChunkShaderOptions(List<ChunkShaderComponent.Factory<?>> components, TerrainRenderPass pass) {
        this.components = components;
        this.pass = pass;
    }

    public List<ChunkShaderComponent.Factory<?>> components() {
        return this.components;
    }

    public TerrainRenderPass pass() {
        return this.pass;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ChunkShaderOptions)) return false;
        ChunkShaderOptions other = (ChunkShaderOptions) o;
        return java.util.Objects.equals(this.components, other.components) && java.util.Objects.equals(this.pass, other.pass);
    }

    @Override
    public int hashCode() {
        return java.util.Objects.hash(this.components, this.pass);
    }

    @Override
    public String toString() {
        return "ChunkShaderOptions[" + "components=" + this.components + ", " + "pass=" + this.pass + "]";
    }


    public ShaderConstants constants() {
        ShaderConstants.Builder constants = ShaderConstants.builder();
        for (ChunkShaderComponent.Factory<?> component : components) {
            constants.addAll(component.getDefines());
        }

        if (this.pass.supportsFragmentDiscard()) {
            constants.add("USE_FRAGMENT_DISCARD");
        }

        if (this.pass.hasNoLightmap()) {
            constants.add("CELERITAS_NO_LIGHTMAP");
        }

        constants.addAll(pass.extraDefines());

        org.embeddedt.embeddium.impl.render.chunk.vertex.format.ChunkVertexType vertexType = pass.vertexType();
        org.embeddedt.embeddium.impl.render.chunk.compile.sorting.ChunkPrimitiveType primitiveType = pass.primitiveType();

        vertexType.getDefines().forEach(constants::add);
        constants.addAll(primitiveType.getDefines());

        return constants.build();
    }
}
