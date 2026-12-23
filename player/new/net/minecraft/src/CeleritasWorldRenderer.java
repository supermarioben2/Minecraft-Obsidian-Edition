package net.minecraft.src;

import java.nio.FloatBuffer;
import java.util.List;
import org.embeddedt.embeddium.impl.gl.device.CommandList;
import org.embeddedt.embeddium.impl.render.chunk.ChunkRenderMatrices;
import org.embeddedt.embeddium.impl.render.chunk.vertex.format.ChunkMeshFormats;
import org.embeddedt.embeddium.impl.render.terrain.SimpleWorldRenderer;
import org.joml.Matrix4f;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;

/**
 * Celeritas' terrain renderer for a 1.6.4 world: what RenderGlobal hands terrain work to when Celeritas is on.
 *
 * Obsidian Edition: ported from Angelica's CeleritasWorldRenderer (https://github.com/GTNewHorizons/Angelica), licensed
 * under the GNU Lesser General Public License v3.0. See docs/licences/ANGELICA.md. Changed for 1.6.4: the matrices are
 * read back from OpenGL (Angelica keeps them in its GL state manager), block entities have no render passes, and
 * shader-pack and dynamic-light code is left out.
 */
final class CeleritasWorldRenderer extends SimpleWorldRenderer<WorldClient, CeleritasSectionManager, CeleritasRenderLayer, TileEntity, Float> {
	private final Minecraft mc;
	private final FloatBuffer matrixBuffer = BufferUtils.createFloatBuffer(16);
	private boolean useEntityCulling = true;

	CeleritasWorldRenderer(Minecraft var1) {
		this.mc = var1;
	}

	WorldClient getWorld() {
		return this.world;
	}

	public boolean isActive() {
		return this.world != null && this.renderSectionManager != null;
	}

	/** The render distance in chunks: half the width of the square of chunks the vanilla renderer keeps. */
	static int renderDistanceChunks(GameSettings var0) {
		int var1 = 64 << 3 - var0.renderDistance;
		if(var1 > 400) {
			var1 = 400;
		}

		return var1 / 32;
	}

	public int getEffectiveRenderDistance() {
		return renderDistanceChunks(this.mc.gameSettings);
	}

	public int getMinimumBuildHeight() {
		return 0;
	}

	public int getMaximumBuildHeight() {
		return 256;
	}

	private Matrix4f readMatrix(int var1) {
		this.matrixBuffer.clear();
		GL11.glGetFloat(var1, this.matrixBuffer);
		return new Matrix4f(this.matrixBuffer);
	}

	protected ChunkRenderMatrices createChunkRenderMatrices() {
		return new ChunkRenderMatrices(this.readMatrix(GL11.GL_PROJECTION_MATRIX), this.readMatrix(GL11.GL_MODELVIEW_MATRIX));
	}

	protected CeleritasSectionManager createRenderSectionManager(CommandList var1) {
		return CeleritasSectionManager.create(ColouredLight.isOn() ? org.embeddedt.embeddium.impl.render.chunk.vertex.format.impl.ColouredChunkVertex.INSTANCE : CeleritasOptions.compactVertexFormat() ? ChunkMeshFormats.COMPACT : ChunkMeshFormats.VANILLA_LIKE, this.world, this.renderDistance, var1);
	}

	public void setupTerrain(org.embeddedt.embeddium.impl.render.viewport.Viewport var1, SimpleWorldRenderer.CameraState var2, int var3, boolean var4, boolean var5) {
		org.embeddedt.embeddium.impl.render.viewport.CameraTransform var6 = var1.getTransform();
		if(var6.x != 0.0D || var6.y != 0.0D || var6.z != 0.0D) {
			this.renderSectionManager.setCameraPosition(var6.x, var6.y, var6.z);
			this.useEntityCulling = CeleritasOptions.entityCulling();
			super.setupTerrain(var1, var2, var3, var4, var5);
		}
	}

	protected void renderBlockEntityList(List<TileEntity> var1, Float var2) {
		float var3 = var2.floatValue();
		for(int var4 = 0; var4 < var1.size(); ++var4) {
			TileEntity var5 = (TileEntity)var1.get(var4);
			// A block entity is drawn around its block; one block of margin covers chests opening and moving pistons.
			if(this.currentViewport == null || this.currentViewport.isBoxVisible((double)(var5.xCoord - 1), (double)(var5.yCoord - 1), (double)(var5.zCoord - 1), (double)(var5.xCoord + 2), (double)(var5.yCoord + 2), (double)(var5.zCoord + 2))) {
				TileEntityRenderer.instance.renderTileEntity(var5, var3);
			}
		}
	}

	int renderBlockEntities(float var1) {
		return this.renderBlockEntities(Float.valueOf(var1));
	}

	/** Entity culling: whether an entity may be visible, by whether a terrain section around it is visible. */
	boolean isEntityVisible(Entity var1) {
		if(this.useEntityCulling && this.renderSectionManager != null) {
			AxisAlignedBB var2 = var1.boundingBox;
			return var2 == null || this.isBoxVisible(var2.minX, var2.minY, var2.minZ, var2.maxX, var2.maxY, var2.maxZ);
		} else {
			return true;
		}
	}
}
