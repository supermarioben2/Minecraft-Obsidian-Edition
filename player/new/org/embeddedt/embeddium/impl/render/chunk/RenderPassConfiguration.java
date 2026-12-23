package org.embeddedt.embeddium.impl.render.chunk;

import org.embeddedt.embeddium.impl.render.chunk.compile.sorting.ChunkPrimitiveType;
import org.embeddedt.embeddium.impl.render.chunk.terrain.TerrainRenderPass;
import org.embeddedt.embeddium.impl.render.chunk.terrain.material.Material;
import org.embeddedt.embeddium.impl.render.chunk.vertex.format.ChunkVertexType;

import java.util.Collection;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Stream;

// Obsidian Edition: a record in Celeritas, written as a Java 8 class.
public final class RenderPassConfiguration<R> {
    private final Map<R, Material> chunkRenderTypeToMaterialMap;
    private final Map<R, Collection<TerrainRenderPass>> vanillaRenderStages;
    private final Material defaultSolidMaterial;
    private final Material defaultCutoutMippedMaterial;
    private final Material defaultTranslucentMaterial;

    public RenderPassConfiguration(Map<R, Material> chunkRenderTypeToMaterialMap, Map<R, Collection<TerrainRenderPass>> vanillaRenderStages, Material defaultSolidMaterial, Material defaultCutoutMippedMaterial, Material defaultTranslucentMaterial) {
        this.chunkRenderTypeToMaterialMap = chunkRenderTypeToMaterialMap;
        this.vanillaRenderStages = vanillaRenderStages;
        this.defaultSolidMaterial = defaultSolidMaterial;
        this.defaultCutoutMippedMaterial = defaultCutoutMippedMaterial;
        this.defaultTranslucentMaterial = defaultTranslucentMaterial;
    }

    public Map<R, Material> chunkRenderTypeToMaterialMap() {
        return this.chunkRenderTypeToMaterialMap;
    }

    public Map<R, Collection<TerrainRenderPass>> vanillaRenderStages() {
        return this.vanillaRenderStages;
    }

    public Material defaultSolidMaterial() {
        return this.defaultSolidMaterial;
    }

    public Material defaultCutoutMippedMaterial() {
        return this.defaultCutoutMippedMaterial;
    }

    public Material defaultTranslucentMaterial() {
        return this.defaultTranslucentMaterial;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof RenderPassConfiguration)) return false;
        RenderPassConfiguration<?> other = (RenderPassConfiguration<?>) o;
        return java.util.Objects.equals(this.chunkRenderTypeToMaterialMap, other.chunkRenderTypeToMaterialMap) && java.util.Objects.equals(this.vanillaRenderStages, other.vanillaRenderStages) && java.util.Objects.equals(this.defaultSolidMaterial, other.defaultSolidMaterial) && java.util.Objects.equals(this.defaultCutoutMippedMaterial, other.defaultCutoutMippedMaterial) && java.util.Objects.equals(this.defaultTranslucentMaterial, other.defaultTranslucentMaterial);
    }

    @Override
    public int hashCode() {
        return java.util.Objects.hash(this.chunkRenderTypeToMaterialMap, this.vanillaRenderStages, this.defaultSolidMaterial, this.defaultCutoutMippedMaterial, this.defaultTranslucentMaterial);
    }

    @Override
    public String toString() {
        return "RenderPassConfiguration[" + "chunkRenderTypeToMaterialMap=" + this.chunkRenderTypeToMaterialMap + ", " + "vanillaRenderStages=" + this.vanillaRenderStages + ", " + "defaultSolidMaterial=" + this.defaultSolidMaterial + ", " + "defaultCutoutMippedMaterial=" + this.defaultCutoutMippedMaterial + ", " + "defaultTranslucentMaterial=" + this.defaultTranslucentMaterial + "]";
    }

    @Deprecated
    public ChunkVertexType getVertexTypeForPass(TerrainRenderPass pass) {
        return pass.vertexType();
    }

    @Deprecated
    public ChunkPrimitiveType getPrimitiveTypeForPass(TerrainRenderPass pass) {
        return pass.primitiveType();
    }

    public Material getMaterialForRenderType(Object type) {
        Objects.requireNonNull(type, "Null render type provided");
        Material material = chunkRenderTypeToMaterialMap.get(type);
        if (material == null) {
            throw new IllegalArgumentException(type.toString());
        }
        return material;
    }

    public Stream<TerrainRenderPass> getAllKnownRenderPasses() {
        return vanillaRenderStages().values().stream().flatMap(Collection::stream).distinct();
    }
}
