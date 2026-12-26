package net.minecraft.src;

import org.embeddedt.embeddium.impl.gl.device.RenderDevice;
import org.embeddedt.embeddium.impl.render.chunk.DefaultChunkRenderer;
import org.embeddedt.embeddium.impl.render.chunk.RenderPassConfiguration;
import org.embeddedt.embeddium.impl.render.chunk.shader.ChunkShaderInterface;
import org.embeddedt.embeddium.impl.render.chunk.shader.ChunkShaderTextureSlot;

/**
 * Draws Celeritas' terrain: the block atlas on texture unit 0 and the light map on unit 1, where 1.6.4 keeps them.
 *
 * Obsidian Edition: ported from Angelica's AngelicaChunkRenderer (https://github.com/GTNewHorizons/Angelica), licensed
 * under the GNU Lesser General Public License v3.0. See docs/licences/ANGELICA.md. Shader-pack support left out.
 */
final class CeleritasChunkRenderer extends DefaultChunkRenderer {
	CeleritasChunkRenderer(RenderDevice var1, RenderPassConfiguration<?> var2) {
		super(var1, var2);
	}

	protected void configureShaderInterface(ChunkShaderInterface var1) {
		var1.setTextureSlot(ChunkShaderTextureSlot.BLOCK, 0);
		var1.setTextureSlot(ChunkShaderTextureSlot.LIGHT, 1);
		// Obsidian Edition: how strong coloured light is (ColouredLight)
		var1.setColourStrength(Minecraft.getMinecraft().gameSettings.colourStrength);
	}
}
