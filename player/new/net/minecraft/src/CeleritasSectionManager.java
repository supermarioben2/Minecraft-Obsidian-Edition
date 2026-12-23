package net.minecraft.src;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.concurrent.locks.LockSupport;
import java.util.function.BooleanSupplier;
import org.embeddedt.embeddium.impl.gl.device.CommandList;
import org.embeddedt.embeddium.impl.render.chunk.RenderPassConfiguration;
import org.embeddedt.embeddium.impl.render.chunk.RenderSection;
import org.embeddedt.embeddium.impl.render.chunk.RenderSectionManager;
import org.embeddedt.embeddium.impl.render.chunk.compile.ChunkBuildOutput;
import org.embeddedt.embeddium.impl.render.chunk.compile.tasks.ChunkBuilderTask;
import org.embeddedt.embeddium.impl.render.chunk.lists.SectionTicker;
import org.embeddedt.embeddium.impl.render.chunk.occlusion.AsyncOcclusionMode;
import org.embeddedt.embeddium.impl.render.chunk.sprite.GenericSectionSpriteTicker;
import org.embeddedt.embeddium.impl.render.chunk.vertex.format.ChunkVertexType;
import org.embeddedt.embeddium.impl.render.viewport.Viewport;
import org.embeddedt.embeddium.impl.util.PositionUtil;

/**
 * Keeps Celeritas' 16x16x16 terrain sections for 1.6.4: which are loaded, which need building, and how to build one.
 *
 * Obsidian Edition: ported from Angelica's AngelicaRenderSectionManager (https://github.com/GTNewHorizons/Angelica),
 * licensed under the GNU Lesser General Public License v3.0. See docs/licences/ANGELICA.md. Shader-pack (shadow pass)
 * code left out.
 */
final class CeleritasSectionManager extends RenderSectionManager {
	private boolean initialCameraSectionReady;
	private final WorldClient world;
	private final CeleritasSectionCache sectionCache;
	private final boolean threaded;

	private CeleritasSectionManager(RenderPassConfiguration<?> var1, final WorldClient var2, int var3, CommandList var4, int var5, boolean var6) {
		super(var1, () -> new CeleritasBuildContext(var1, var2), CeleritasChunkRenderer::new, var3, var4, 0, 16, var5);
		this.world = var2;
		this.sectionCache = new CeleritasSectionCache(var2);
		this.threaded = var6;
	}

	static CeleritasSectionManager create(ChunkVertexType var0, WorldClient var1, int var2, CommandList var3) {
		boolean var4 = CeleritasOptions.threadedBuilding();
		return new CeleritasSectionManager(CeleritasPasses.build(var0), var1, var2, var3, var4 ? CeleritasOptions.builderThreads() : -1, var4);
	}

	/** The sections by packed position (for RenderGlobal.chunkBuildProgress). */
	it.unimi.dsi.fastutil.longs.Long2ReferenceMap<RenderSection> sectionByPosition() {
		return this.sectionByPosition;
	}

	void setCameraPosition(double var1, double var3, double var5) {
		this.cameraPosition.set(var1, var3, var5);
	}

	private boolean isChunkNotLoaded(int var1, int var2) {
		Chunk var3 = this.world.getChunkFromChunkCoords(var1, var2);
		return var3 == null || var3.isEmpty();
	}

	public void onSectionAdded(int var1, int var2, int var3) {
		super.onSectionAdded(var1, var2, var3);
		if(this.isChunkNotLoaded(var1, var3)) {
			this.renderListManager.updateVisibilityData(var1, var2, var3, 0L);
		}
	}

	public void update(Viewport var1, int var2, boolean var3) {
		if(!this.initialCameraSectionReady) {
			org.joml.Vector3ic var4 = var1.getChunkCoord();
			if(!this.sectionByPosition.containsKey(PositionUtil.packSection(var4.x(), var4.y(), var4.z()))) {
				return;
			}

			this.initialCameraSectionReady = true;
		}

		super.update(var1, var2, var3);
	}

	protected AsyncOcclusionMode getAsyncOcclusionMode() {
		return AsyncOcclusionMode.EVERYTHING;
	}

	protected boolean shouldRespectUpdateTaskQueueSizeLimit() {
		return true;
	}

	protected boolean useFogOcclusion() {
		return CeleritasOptions.fogOcclusion();
	}

	protected boolean isDebugInfoShown() {
		return Minecraft.getMinecraft().gameSettings.showDebugInfo;
	}

	protected boolean shouldUseOcclusionCulling(Viewport var1, boolean var2) {
		return CeleritasOptions.occlusionCulling();
	}

	public boolean isSectionVisuallyEmpty(int var1, int var2, int var3) {
		Chunk var4 = this.world.getChunkFromChunkCoords(var1, var3);
		if(var4 == null || var4.isEmpty()) {
			return true;
		} else {
			ExtendedBlockStorage[] var5 = var4.getBlockStorageArray();
			return var2 < 0 || var2 >= var5.length || var5[var2] == null || var5[var2].isEmpty();
		}
	}

	protected ChunkBuilderTask<ChunkBuildOutput> createRebuildTask(RenderSection var1, int var2) {
		if(this.isSectionVisuallyEmpty(var1.getChunkX(), var1.getChunkY(), var1.getChunkZ())) {
			return null;
		} else if(this.threaded) {
			CeleritasWorldSlice.Context var3 = CeleritasWorldSlice.prepare(this.world, var1.getChunkX(), var1.getChunkY(), var1.getChunkZ(), this.sectionCache);
			return var3 == null ? null : new CeleritasMeshTask(var1, var3, var2, this.cameraPosition);
		} else {
			return new CeleritasMeshTask(var1, (CeleritasWorldSlice.Context)null, var2, this.cameraPosition);
		}
	}

	protected void invalidateCachedSectionData(RenderSection var1) {
		super.invalidateCachedSectionData(var1);
		this.sectionCache.invalidate(var1.getChunkX(), var1.getChunkY(), var1.getChunkZ());
	}

	public void updateChunks(boolean var1) {
		this.sectionCache.cleanup();
		super.updateChunks(var1);
	}

	protected boolean allowImportantRebuilds() {
		return !CeleritasOptions.alwaysDeferChunkUpdates();
	}

	protected SectionTicker createSectionTicker() {
		return new GenericSectionSpriteTicker<TextureAtlasSprite>(TextureAtlasSprite::markVisible);
	}

	public Collection<String> getDebugStrings() {
		List<String> var1 = new ArrayList<String>(super.getDebugStrings());
		int var2 = this.getBuilder().getBusyThreadCount();
		int var3 = this.getBuilder().getTotalThreadCount();
		var1.add(var3 > 0 ? String.format("Chunk Workers: %d/%d busy", new Object[]{Integer.valueOf(var2), Integer.valueOf(var3)}) : "Chunk Workers: single-threaded");
		var1.add(String.format("MT Queue: %d, ran %d (%.1fms)", new Object[]{Integer.valueOf(CeleritasRenderQueue.getQueueDepth()), Integer.valueOf(CeleritasRenderQueue.getLastFrameTasksRan()), Double.valueOf((double)CeleritasRenderQueue.getLastFrameTimeNs() / 1000000.0D)}));
		return var1;
	}

	public void managedBlock(BooleanSupplier var1) {
		while(!var1.getAsBoolean()) {
			Runnable var2 = (Runnable)this.asyncSubmittedTasks.poll();
			if(var2 != null) {
				var2.run();
			} else if(CeleritasRenderQueue.processTasks(1) == 0) {
				LockSupport.parkNanos("Wait", 100000L);
			}
		}
	}
}
