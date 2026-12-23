package net.minecraft.src;

import org.embeddedt.embeddium.impl.model.light.LightPipeline;
import org.embeddedt.embeddium.impl.model.light.data.QuadLightData;
import org.embeddedt.embeddium.impl.model.light.flat.FlatLightPipeline;
import org.embeddedt.embeddium.impl.model.light.smooth.SmoothLightPipeline;
import org.embeddedt.embeddium.impl.model.quad.properties.ModelQuadFacing;
import org.embeddedt.embeddium.impl.render.chunk.ChunkColorWriter;
import org.embeddedt.embeddium.impl.render.chunk.RenderPassConfiguration;
import org.embeddedt.embeddium.impl.render.chunk.compile.ChunkBuildBuffers;
import org.embeddedt.embeddium.impl.render.chunk.compile.ChunkBuildContext;
import org.embeddedt.embeddium.impl.render.chunk.data.MinecraftBuiltRenderSectionData;
import org.embeddedt.embeddium.impl.render.chunk.sprite.SpriteTransparencyLevel;
import org.embeddedt.embeddium.impl.render.chunk.vertex.format.ChunkVertexEncoder;
import org.embeddedt.embeddium.impl.util.QuadUtil;

/**
 * Everything one chunk-building thread keeps between builds: its world copy, its own Tessellator (which only collects
 * vertices), and Celeritas' lighting. copyRawBuffer turns what a block drew into Celeritas mesh data.
 *
 * Obsidian Edition: ported from Angelica's AngelicaChunkBuildContext (https://github.com/GTNewHorizons/Angelica), licensed
 * under the GNU Lesser General Public License v3.0. See docs/licences/ANGELICA.md. Shader-pack code left out.
 */
final class CeleritasBuildContext extends ChunkBuildContext {
	final CeleritasWorldSlice worldSlice;
	final Tessellator tessellator = Tessellator.createCapture();
	private final TextureMap textureAtlas;
	private final ChunkVertexEncoder.Vertex[] vertices = ChunkVertexEncoder.Vertex.uninitializedQuad();
	private final CeleritasLightCache lightDataCache = new CeleritasLightCache();
	private final SmoothLightPipeline smoothLightPipeline;
	private final FlatLightPipeline flatLightPipeline;
	private final QuadLightData quadLightData = new QuadLightData();
	private final CeleritasQuadView quadView;
	private boolean lightPipelineReady;
	private int originX;
	private int originY;
	private int originZ;
	int localX;
	int localY;
	int localZ;
	/** The dynamic lights near the section being built (DynamicLights.near), or null. */
	double[] dynamicLights;
	/** Whether vertices carry the light's colour (ColouredLight), and what is around each corner of the section, once looked up. */
	private final boolean coloured;
	private final int[] lightAround = new int[18 * 18 * 18];
	private World mainThreadWorld;
	private boolean anyColour;

	CeleritasBuildContext(RenderPassConfiguration<?> var1, World var2) {
		super(var1);
		this.coloured = var1.getVertexTypeForPass(CeleritasPasses.SOLID_MATERIAL.pass) == org.embeddedt.embeddium.impl.render.chunk.vertex.format.impl.ColouredChunkVertex.INSTANCE;
		this.textureAtlas = (TextureMap)Minecraft.getMinecraft().getTextureManager().getTexture(TextureMap.locationBlocksTexture);
		this.worldSlice = new CeleritasWorldSlice(var2);
		this.smoothLightPipeline = new SmoothLightPipeline(this.lightDataCache, CeleritasDiffuse.INSTANCE, false);
		this.flatLightPipeline = new FlatLightPipeline(this.lightDataCache, CeleritasDiffuse.INSTANCE, false);
		this.quadView = new CeleritasQuadView(this.vertices);
	}

	void setupLightPipeline(IBlockAccess var1, int var2, int var3, int var4) {
		this.originX = var2;
		this.originY = var3;
		this.originZ = var4;
		this.lightDataCache.setWorld(var1);
		this.lightDataCache.reset(var2, var3, var4);
		this.smoothLightPipeline.reset();
		this.flatLightPipeline.reset();
		this.lightPipelineReady = true;
		if(this.coloured) {
			this.mainThreadWorld = var1 == this.worldSlice ? null : Minecraft.getMinecraft().theWorld;
			this.anyColour = this.mainThreadWorld != null || this.worldSlice.hasColouredLight();
			if(this.anyColour) {
				java.util.Arrays.fill(this.lightAround, -1);
			}
		}
	}

	/** ColouredLight.vertexLight for a vertex of this section. */
	private int colouredLight(ChunkVertexEncoder.Vertex var1, boolean var2) {
		int var3 = 0;
		if(this.anyColour && !var2) {
			int var4 = MathHelper.floor_float(var1.x - 0.5F);
			int var5 = MathHelper.floor_float(var1.y - 0.5F);
			int var6 = MathHelper.floor_float(var1.z - 0.5F);
			boolean var7 = var4 >= -1 && var4 < 17 && var5 >= -1 && var5 < 17 && var6 >= -1 && var6 < 17;
			int var8 = var7 ? ((var5 + 1) * 18 + var6 + 1) * 18 + var4 + 1 : 0;
			var3 = var7 ? this.lightAround[var8] : -1;
			if(var3 < 0) {
				var4 += this.originX;
				var5 += this.originY;
				var6 += this.originZ;
				var3 = this.mainThreadWorld == null ? this.worldSlice.colouredLightAround(var4, var5, var6) : ColouredLight.around(this.mainThreadWorld, var4, var5, var6);
				if(var7) {
					this.lightAround[var8] = var3;
				}
			}
		}

		return ColouredLight.vertexLight(var1.light, var3, var2, this.dynamicLights, (double)this.originX + (double)var1.x, (double)this.originY + (double)var1.y, (double)this.originZ + (double)var1.z);
	}

	private org.embeddedt.embeddium.impl.render.chunk.terrain.material.Material selectMaterial(org.embeddedt.embeddium.impl.render.chunk.terrain.material.Material var1, TextureAtlasSprite var2) {
		if(CeleritasOptions.renderPassOptimization() && var2 != null && var2.getClass() == TextureAtlasSprite.class && !var2.hasAnimationMetadata()) {
			SpriteTransparencyLevel var3 = var2.transparencyLevel;
			if(var3 == SpriteTransparencyLevel.OPAQUE && var1 == CeleritasPasses.CUTOUT_MIPPED_MATERIAL) {
				return CeleritasPasses.SOLID_MATERIAL;
			}

			if(var1 == CeleritasPasses.TRANSLUCENT_MATERIAL && var3 != SpriteTransparencyLevel.TRANSLUCENT) {
				return CeleritasPasses.CUTOUT_MIPPED_MATERIAL;
			}
		}

		return var1;
	}

	/** Turns the quads one block drew into the Tessellator into Celeritas mesh data. */
	@SuppressWarnings("unchecked")
	void copyRawBuffer(ChunkBuildBuffers var1, org.embeddedt.embeddium.impl.render.chunk.terrain.material.Material var2, boolean var3, boolean var34) {
		Tessellator var4 = this.tessellator;
		int var5 = var4.getVertexCount();
		if(var5 != 0) {
			if((var5 & 3) != 0) {
				throw new IllegalStateException("Only quads are supported, got " + var5 + " vertices");
			}

			int[] var6 = var4.getRawBuffer();
			int[] var7 = var4.getVertexStates();
			java.util.Collection<TextureAtlasSprite> var8 = ((MinecraftBuiltRenderSectionData<TextureAtlasSprite, TileEntity>)var1.getSectionContextBundle()).animatedSprites;
			boolean var9 = this.lightPipelineReady && CeleritasOptions.smoothLighting();
			int var10 = 0;
			int var11 = 0;
			int var12 = 0;
			int var13 = this.originX + this.localX;
			int var14 = this.originY + this.localY;
			int var15 = this.originZ + this.localZ;

			for(int var16 = 0; var16 < var5 / 4; ++var16) {
				float var17 = 0.0F;
				float var18 = 0.0F;
				int var19 = -1;

				for(int var20 = 0; var20 < 4; ++var20) {
					ChunkVertexEncoder.Vertex var21 = this.vertices[var20];
					var21.x = Float.intBitsToFloat(var6[var10++]);
					var21.y = Float.intBitsToFloat(var6[var10++]);
					var21.z = Float.intBitsToFloat(var6[var10++]);
					var21.u = Float.intBitsToFloat(var6[var10++]);
					var21.v = Float.intBitsToFloat(var6[var10++]);
					var17 += var21.u;
					var18 += var21.v;
					var21.color = var6[var10++];
					var21.vanillaNormal = var6[var10++];
					var21.light = var6[var10++];
					var19 &= var7[var11++];
				}

				int var22 = QuadUtil.calculateNormal(this.vertices);
				ModelQuadFacing var23 = QuadUtil.findNormalFace(var22);
				TextureAtlasSprite var24 = this.textureAtlas == null ? null : this.textureAtlas.findSpriteAt(var17 * 0.25F, var18 * 0.25F);
				if(var24 != null && var24.hasAnimationMetadata()) {
					var8.add(var24);
				}

				if(var9 && (var19 & Tessellator.RENDERED_WITH_VANILLA_AO) != 0) {
					this.quadView.setup(var22, this.localX, this.localY, this.localZ);
					ModelQuadFacing var25 = this.quadView.getLightFace();
					LightPipeline var26 = var3 ? this.smoothLightPipeline : this.flatLightPipeline;
					var26.calculate(this.quadView, var13, var14, var15, this.quadLightData, this.quadView.getCullFace(), var25, true, true);

					for(int var27 = 0; var27 < 4; ++var27) {
						ChunkVertexEncoder.Vertex var28 = this.vertices[var27];
						var28.trueNormal = var22;
						var28.color = ChunkColorWriter.EMBEDDIUM.writeColor(var28.color, this.quadLightData.br[var27]);
						var28.light = this.quadLightData.lm[var27];
					}
				} else {
					for(int var29 = 0; var29 < 4; ++var29) {
						this.vertices[var29].trueNormal = var22;
					}
				}

				if(this.coloured) {
					for(int var35 = 0; var35 < 4; ++var35) {
						this.vertices[var35].light = this.colouredLight(this.vertices[var35], var34);
					}
				} else if(this.dynamicLights != null) {
					// after the smooth lighting, which would replace it
					for(int var32 = 0; var32 < 4; ++var32) {
						ChunkVertexEncoder.Vertex var33 = this.vertices[var32];
						var33.light = DynamicLights.light(this.dynamicLights, (double)this.originX + (double)var33.x, (double)this.originY + (double)var33.y, (double)this.originZ + (double)var33.z, var33.light);
					}
				}

				int var30 = 1 << var23.ordinal();
				org.embeddedt.embeddium.impl.render.chunk.terrain.material.Material var31;
				if((var12 & var30) != 0) {
					var31 = var2;
				} else {
					var31 = this.selectMaterial(var2, var24);
					if(var31 == var2) {
						var12 |= var30;
					}
				}

				var1.get(var31).getVertexBuffer(var23).push(this.vertices, var31);
			}
		}
	}
}
