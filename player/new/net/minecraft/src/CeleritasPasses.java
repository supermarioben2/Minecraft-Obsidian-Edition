package net.minecraft.src;

import com.google.common.collect.ImmutableListMultimap;
import it.unimi.dsi.fastutil.objects.Reference2ReferenceOpenHashMap;
import java.util.Map;
import org.embeddedt.embeddium.impl.render.chunk.RenderPassConfiguration;
import org.embeddedt.embeddium.impl.render.chunk.compile.sorting.QuadPrimitiveType;
import org.embeddedt.embeddium.impl.render.chunk.terrain.TerrainRenderPass;
import org.embeddedt.embeddium.impl.render.chunk.terrain.material.parameters.AlphaCutoffParameter;
import org.embeddedt.embeddium.impl.render.chunk.vertex.format.ChunkVertexType;
import org.lwjgl.opengl.GL11;

/**
 * Celeritas' terrain passes for 1.6.4: solid (no alpha test), cut-out (leaves, flowers, glass) and translucent (water and
 * ice, drawn back to front).
 *
 * Obsidian Edition: ported from Angelica's AngelicaRenderPassConfiguration (https://github.com/GTNewHorizons/Angelica),
 * licensed under the GNU Lesser General Public License v3.0. See docs/licences/ANGELICA.md.
 */
final class CeleritasPasses {
	static org.embeddedt.embeddium.impl.render.chunk.terrain.material.Material SOLID_MATERIAL;
	static org.embeddedt.embeddium.impl.render.chunk.terrain.material.Material CUTOUT_MIPPED_MATERIAL;
	static org.embeddedt.embeddium.impl.render.chunk.terrain.material.Material TRANSLUCENT_MATERIAL;

	private CeleritasPasses() {
	}

	private static final class PipelineState implements TerrainRenderPass.PipelineState {
		private final int pass;
		private final boolean disableAlphaTest;

		PipelineState(int var1, boolean var2) {
			this.pass = var1;
			this.disableAlphaTest = var2;
		}

		public void setup() {
			if(this.pass == 0) {
				GL11.glAlphaFunc(GL11.GL_GREATER, 0.1F);
			}

			if(this.disableAlphaTest) {
				GL11.glDisable(GL11.GL_ALPHA_TEST);
			}
		}

		public void clear() {
			if(this.disableAlphaTest) {
				GL11.glEnable(GL11.GL_ALPHA_TEST);
			}
		}
	}

	private static TerrainRenderPass.TerrainRenderPassBuilder builder(int var0, boolean var1, ChunkVertexType var2) {
		return TerrainRenderPass.builder().pipelineState(new PipelineState(var0, var1)).vertexType(var2).primitiveType(QuadPrimitiveType.DIRECT);
	}

	static RenderPassConfiguration<CeleritasRenderLayer> build(ChunkVertexType var0) {
		TerrainRenderPass var1 = builder(0, true, var0).name("solid").fragmentDiscard(false).useReverseOrder(false).build();
		TerrainRenderPass var2 = builder(0, false, var0).name("cutout_mipped").fragmentDiscard(true).useReverseOrder(false).build();
		TerrainRenderPass var3 = builder(1, false, var0).name("translucent").fragmentDiscard(false).useReverseOrder(true).useTranslucencySorting(true).build();
		TRANSLUCENT_MATERIAL = new org.embeddedt.embeddium.impl.render.chunk.terrain.material.Material(var3, AlphaCutoffParameter.ZERO, true);
		SOLID_MATERIAL = new org.embeddedt.embeddium.impl.render.chunk.terrain.material.Material(var1, AlphaCutoffParameter.ZERO, true);
		CUTOUT_MIPPED_MATERIAL = new org.embeddedt.embeddium.impl.render.chunk.terrain.material.Material(var2, AlphaCutoffParameter.ONE_TENTH, true);
		ImmutableListMultimap.Builder<CeleritasRenderLayer, TerrainRenderPass> var4 = ImmutableListMultimap.builder();
		var4.put(CeleritasRenderLayer.SOLID, var1);
		var4.put(CeleritasRenderLayer.CUTOUT, var2);
		var4.put(CeleritasRenderLayer.CUTOUT_MIPPED, var2);
		var4.put(CeleritasRenderLayer.TRANSLUCENT, var3);
		Map<CeleritasRenderLayer, org.embeddedt.embeddium.impl.render.chunk.terrain.material.Material> var5 = new Reference2ReferenceOpenHashMap<CeleritasRenderLayer, org.embeddedt.embeddium.impl.render.chunk.terrain.material.Material>(4, 0.5F);
		var5.put(CeleritasRenderLayer.SOLID, SOLID_MATERIAL);
		var5.put(CeleritasRenderLayer.CUTOUT, CUTOUT_MIPPED_MATERIAL);
		var5.put(CeleritasRenderLayer.CUTOUT_MIPPED, CUTOUT_MIPPED_MATERIAL);
		var5.put(CeleritasRenderLayer.TRANSLUCENT, TRANSLUCENT_MATERIAL);
		return new RenderPassConfiguration<CeleritasRenderLayer>(var5, var4.build().asMap(), CUTOUT_MIPPED_MATERIAL, CUTOUT_MIPPED_MATERIAL, TRANSLUCENT_MATERIAL);
	}
}
