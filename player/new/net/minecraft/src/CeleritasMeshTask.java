package net.minecraft.src;

import it.unimi.dsi.fastutil.objects.Reference2ReferenceMap;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.embeddedt.embeddium.impl.render.chunk.RenderSection;
import org.embeddedt.embeddium.impl.render.chunk.compile.ChunkBuildBuffers;
import org.embeddedt.embeddium.impl.render.chunk.compile.ChunkBuildContext;
import org.embeddedt.embeddium.impl.render.chunk.compile.ChunkBuildOutput;
import org.embeddedt.embeddium.impl.render.chunk.compile.tasks.ChunkBuilderTask;
import org.embeddedt.embeddium.impl.render.chunk.data.BuiltSectionMeshParts;
import org.embeddedt.embeddium.impl.render.chunk.data.MinecraftBuiltRenderSectionData;
import org.embeddedt.embeddium.impl.render.chunk.occlusion.SectionVisibilityBuilder;
import org.embeddedt.embeddium.impl.render.chunk.terrain.TerrainRenderPass;
import org.embeddedt.embeddium.impl.util.task.CancellationToken;
import org.joml.Vector3d;

/**
 * Builds the mesh of one 16x16x16 section: every block is drawn with RenderBlocks into the build's own Tessellator, and
 * the quads are handed to Celeritas. With a world copy (CeleritasWorldSlice) this runs on a chunk-building thread; blocks
 * whose drawing isn't safe off the main thread are sent there and waited for. Without one it reads the world directly
 * and must run on the main thread.
 *
 * Obsidian Edition: ported from Angelica's AngelicaChunkBuilderMeshingTask, ThreadedAngelicaChunkBuilderMeshingTask and
 * AngelicaMainThreadMeshingTask (https://github.com/GTNewHorizons/Angelica), licensed under the GNU Lesser General Public
 * License v3.0. See docs/licences/ANGELICA.md. Changed for 1.6.4: a block draws only in its getRenderBlockPass(), as in
 * WorldRenderer, and block entities the vanilla renderer draws at any distance (beacon beams) go to the global list.
 */
final class CeleritasMeshTask extends ChunkBuilderTask<ChunkBuildOutput> {
	/** Render types 0 to 41 are vanilla's, which only read the world through the IBlockAccess they are given. */
	private static final int MAX_VANILLA_RENDER_TYPE = 41;
	private static final long DEFERRED_BLOCK_TIMEOUT_MS = 10000L;
	static final java.util.concurrent.atomic.AtomicInteger BUILDS = new java.util.concurrent.atomic.AtomicInteger();
	private final RenderSection render;
	private final int buildTime;
	private final int rebuildNumber;
	private final Vector3d camera;
	private final CeleritasWorldSlice.Context context;

	CeleritasMeshTask(RenderSection var1, CeleritasWorldSlice.Context var2, int var3, Vector3d var4) {
		this.render = var1;
		this.context = var2;
		this.buildTime = var3;
		this.rebuildNumber = var1.getRebuildsStarted();
		this.camera = var4;
	}

	private static final class DeferredBlock {
		final int x;
		final int y;
		final int z;
		final Block block;
		final int pass;

		DeferredBlock(int var1, int var2, int var3, Block var4, int var5) {
			this.x = var1;
			this.y = var2;
			this.z = var3;
			this.block = var4;
			this.pass = var5;
		}
	}

	private static boolean canRenderOffThread(Block var0) {
		int var1 = var0.getRenderType();
		return var1 >= 0 && var1 <= MAX_VANILLA_RENDER_TYPE;
	}

	@SuppressWarnings("unchecked")
	public ChunkBuildOutput execute(ChunkBuildContext var1, CancellationToken var2) {
		CeleritasBuildContext var3 = (CeleritasBuildContext)var1;
		int var4 = this.render.getOriginX();
		int var5 = this.render.getOriginY();
		int var6 = this.render.getOriginZ();
		IBlockAccess var7;
		if(this.context != null) {
			var3.worldSlice.copyData(this.context);
			var7 = var3.worldSlice;
		} else {
			var7 = new ChunkCache(Minecraft.getMinecraft().theWorld, var4 - 1, var5 - 1, var6 - 1, var4 + 17, var5 + 17, var6 + 17, 1);
		}

		var3.setupLightPipeline(var7, var4, var5, var6);
		var3.dynamicLights = this.context != null ? this.context.dynamicLights : DynamicLights.near(var4 >> 4, var5 >> 4, var6 >> 4);
		boolean var8 = this.context != null && !CeleritasRenderQueue.isMainThread();
		MinecraftBuiltRenderSectionData<TextureAtlasSprite, TileEntity> var9 = new MinecraftBuiltRenderSectionData<TextureAtlasSprite, TileEntity>();
		SectionVisibilityBuilder var10 = new SectionVisibilityBuilder();
		ChunkBuildBuffers var11 = var3.buffers;
		var11.init(var9, this.render.getSectionIndex());
		Tessellator var12 = var3.tessellator;
		int var13 = var4;
		int var14 = var5;
		int var15 = var6;

		try {
			var12.setTranslation((double)(-var4), (double)(-var5), (double)(-var6));
			List<DeferredBlock> var16 = var8 ? new ArrayList<DeferredBlock>() : null;
			RenderBlocks var17 = new RenderBlocks(var7, var12);

			for(var14 = var5; var14 < var5 + 16; ++var14) {
				if(var2.isCancelled()) {
					return null;
				}

				for(var15 = var6; var15 < var6 + 16; ++var15) {
					for(var13 = var4; var13 < var4 + 16; ++var13) {
						int var18 = var7.getBlockId(var13, var14, var15);
						Block var19 = var18 > 0 ? Block.blocksList[var18] : null;
						if(var19 != null) {
							if(var19.hasTileEntity()) {
								TileEntity var20 = var7.getBlockTileEntity(var13, var14, var15);
								if(var20 != null && TileEntityRenderer.instance.hasSpecialRenderer(var20)) {
									(var20 instanceof TileEntityBeacon ? var9.globalBlockEntities : var9.culledBlockEntities).add(var20);
								}
							}

							int var21 = var19.getRenderBlockPass();
							if(var8 && !canRenderOffThread(var19)) {
								var16.add(new DeferredBlock(var13, var14, var15, var19, var21));
							} else {
								this.renderBlock(var19, var13, var14, var15, var21, var17, var11, var3);
							}

							if(var19.isOpaqueCube()) {
								var10.markOpaque(var13, var14, var15);
							}
						}
					}
				}
			}

			if(var16 != null && !var16.isEmpty()) {
				this.processDeferredBlocks(var16, var3, var11, var7, var4, var5, var6);
			}

			Reference2ReferenceMap<TerrainRenderPass, BuiltSectionMeshParts> var24 = BuiltSectionMeshParts.groupFromBuildBuffers(var11, (float)this.camera.x - (float)var4, (float)this.camera.y - (float)var5, (float)this.camera.z - (float)var6);
			if(!var24.isEmpty()) {
				var9.hasBlockGeometry = true;
			}

			var9.visibilityData = var10.computeVisibilityEncoding();
			BUILDS.incrementAndGet();
			ChunkBuildOutput var25 = new ChunkBuildOutput(this.render, var9, var24, this.buildTime);
			var25.rebuildNumber = this.rebuildNumber;
			return var25;
		} catch (ReportedException var22) {
			throw this.fillCrashInfo(var22.getCrashReport(), var7, var13, var14, var15);
		} catch (Throwable var23) {
			throw this.fillCrashInfo(CrashReport.makeCrashReport(var23, "Encountered exception while building chunk meshes"), var7, var13, var14, var15);
		} finally {
			var12.discardCapture();
			var12.setTranslation(0.0D, 0.0D, 0.0D);
			if(this.context != null) {
				var3.worldSlice.clear();
			}
		}
	}

	private void renderBlock(Block var1, int var2, int var3, int var4, int var5, RenderBlocks var6, ChunkBuildBuffers var7, CeleritasBuildContext var8) {
		org.embeddedt.embeddium.impl.render.chunk.terrain.material.Material var9 = var1.blockMaterial == Material.lava ? CeleritasPasses.SOLID_MATERIAL : (org.embeddedt.embeddium.impl.render.chunk.terrain.material.Material)var7.getRenderPassConfiguration().getMaterialForRenderType(CeleritasRenderLayer.fromVanillaPass(var5));
		var8.localX = var2 & 15;
		var8.localY = var3 & 15;
		var8.localZ = var4 & 15;
		Tessellator var10 = var8.tessellator;
		var10.startDrawingQuads();
		var6.renderBlockByRenderType(var1, var2, var3, var4);
		var6.renderSnowOn(var1, var2, var3, var4);
		// a glowing block's own faces keep their colours, except where it is mostly stone (ColouredLight)
		boolean var12 = Block.lightValue[var1.blockID] != 0 && !(ColouredLight.isOn() && ColouredLight.isLitLikeStone(var1.blockID));
		boolean var11 = Minecraft.isAmbientOcclusionEnabled() && !var12;
		var8.copyRawBuffer(var7, var9, var11, var12);
		var10.discardCapture();
	}

	private void processDeferredBlocks(final List<DeferredBlock> var1, final CeleritasBuildContext var2, final ChunkBuildBuffers var3, final IBlockAccess var4, final int var5, final int var6, final int var7) {
		// The waiting chunk-building thread doesn't touch its Tessellator meanwhile, so the main thread may use it.
		CompletableFuture<Void> var8 = CompletableFuture.runAsync(new Runnable() {
			public void run() {
				RenderBlocks var1x = new RenderBlocks(var4, var2.tessellator);
				for(DeferredBlock var3x : var1) {
					CeleritasMeshTask.this.renderBlock(var3x.block, var3x.x, var3x.y, var3x.z, var3x.pass, var1x, var3, var2);
				}
			}
		}, CeleritasRenderQueue.EXECUTOR);

		for(int var9 = 0; var9 < 2; ++var9) {
			if(Thread.currentThread().isInterrupted()) {
				return;
			}

			try {
				var8.get(DEFERRED_BLOCK_TIMEOUT_MS, TimeUnit.MILLISECONDS);
				return;
			} catch (TimeoutException var11) {
			} catch (InterruptedException var12) {
				Thread.currentThread().interrupt();
				return;
			} catch (ExecutionException var13) {
				throw new RuntimeException("Error during main thread deferred block rendering", var13);
			}
		}
	}

	private ReportedException fillCrashInfo(CrashReport var1, IBlockAccess var2, int var3, int var4, int var5) {
		CrashReportCategory var6 = var1.makeCategory("Block being rendered");
		int var7 = 0;
		int var8 = 0;

		try {
			var7 = var2.getBlockId(var3, var4, var5);
			var8 = var2.getBlockMetadata(var3, var4, var5);
		} catch (Exception var10) {
		}

		var6.addCrashSection("Block", Integer.valueOf(var7));
		var6.addCrashSection("Block location", String.format("World: (%d,%d,%d)", new Object[]{Integer.valueOf(var3), Integer.valueOf(var4), Integer.valueOf(var5)}));
		var6.addCrashSection("Block meta", Integer.valueOf(var8));
		var6.addCrashSection("Chunk section", this.render);
		var6.addCrashSection("Thread", Thread.currentThread().getName());
		return new ReportedException(var1);
	}
}
