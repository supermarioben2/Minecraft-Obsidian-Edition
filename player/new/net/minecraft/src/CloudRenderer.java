package net.minecraft.src;

import org.lwjgl.opengl.GL11;

/**
 * Obsidian Edition: clouds built once and drawn from the graphics card, instead of every cloud face being sent again
 * each frame as vanilla does.
 *
 * Ported from Angelica 2.0.0-alpha25's CloudRenderer (https://github.com/GTNewHorizons/Angelica, LGPL-3.0, see
 * docs/licences/ANGELICA.md), which Angelica backported from Minecraft Forge 1.12 under the LGPL 2.1:
 *
 *   Minecraft Forge, Copyright (c) 2016.
 *   This library is free software; you can redistribute it and/or modify it under the terms of the GNU Lesser General
 *   Public License as published by the Free Software Foundation version 2.1 of the License. It is distributed in the
 *   hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or
 *   FITNESS FOR A PARTICULAR PURPOSE. See the GNU Lesser General Public License for more details.
 *
 * Changes from Angelica: the mesh is kept in a display list (1.6.4's own way of keeping geometry on the graphics card)
 * instead of GTNHLib's vertex array object; the cloud mode follows the Graphics setting and the size follows Render
 * Distance, as Angelica does when its NotFine cloud settings are on "Default" (those settings aren't ported here); and
 * the lightmap's texture unit, which this borrows to tint the clouds, is put back as it was.
 */
public class CloudRenderer implements ResourceManagerReloadListener {
	private static final float PX_SIZE = 1.0F / 256.0F;
	/** Number of slices a top face will span. */
	private static final int TOP_SECTIONS = 12;
	private static final int HEIGHT = 4;
	private static final float INSET = 0.001F;
	private static final float ALPHA = 0.8F;
	private static final ResourceLocation TEXTURE = new ResourceLocation("textures/environment/clouds.png");
	private static CloudRenderer instance;
	private final Minecraft mc;
	private int displayList = -1;
	private int cloudMode = -1;
	private int renderDistance = -1;
	private int scaleMult = 1;
	private float cloudElevation;
	private DynamicTexture colorTexture;
	private int textureColor;
	private int textureWidth;
	private int textureHeight;

	private CloudRenderer(Minecraft mc) {
		this.mc = mc;
		((ReloadableResourceManager)mc.getResourceManager()).registerReloadListener(this);
	}

	public static CloudRenderer getCloudRenderer() {
		if(instance == null) {
			instance = new CloudRenderer(Minecraft.getMinecraft());
		}

		return instance;
	}

	private int getScale() {
		return (this.cloudMode == 2 ? 12 : 8) * this.scaleMult;
	}

	private float ceilToScale(float value) {
		float scale = (float)this.getScale();
		return (float)Math.ceil((double)(value / scale)) * scale;
	}

	private void vertices(Tessellator tessellator) {
		boolean fancy = this.cloudMode == 2;
		float scale = (float)this.getScale();
		float cullDist = 2.0F * scale;
		float bottomColor = fancy ? 0.7F : 1.0F;
		float sectEnd = this.ceilToScale((float)(this.renderDistance * 2 * 16));
		float sectStart = -sectEnd;
		float sectStep = this.ceilToScale(sectEnd * 2.0F / (float)TOP_SECTIONS);
		float sectPx = PX_SIZE / scale;
		tessellator.startDrawingQuads();
		float sectX0 = sectStart;
		float sectX1 = sectX0;

		while(sectX1 < sectEnd) {
			sectX1 += sectStep;
			if(sectX1 > sectEnd) {
				sectX1 = sectEnd;
			}

			float sectZ0 = sectStart;
			float sectZ1 = sectZ0;

			while(sectZ1 < sectEnd) {
				sectZ1 += sectStep;
				if(sectZ1 > sectEnd) {
					sectZ1 = sectEnd;
				}

				float u0 = sectX0 * sectPx;
				float u1 = sectX1 * sectPx;
				float v0 = sectZ0 * sectPx;
				float v1 = sectZ1 * sectPx;
				// Bottom
				tessellator.setColorRGBA_F(bottomColor, bottomColor, bottomColor, ALPHA);
				tessellator.addVertexWithUV((double)sectX0, 0.0D, (double)sectZ0, (double)u0, (double)v0);
				tessellator.addVertexWithUV((double)sectX1, 0.0D, (double)sectZ0, (double)u1, (double)v0);
				tessellator.addVertexWithUV((double)sectX1, 0.0D, (double)sectZ1, (double)u1, (double)v1);
				tessellator.addVertexWithUV((double)sectX0, 0.0D, (double)sectZ1, (double)u0, (double)v1);
				if(fancy) {
					double height = (double)(HEIGHT * this.scaleMult);
					// Top
					tessellator.setColorRGBA_F(1.0F, 1.0F, 1.0F, ALPHA);
					tessellator.addVertexWithUV((double)sectX0, height, (double)sectZ0, (double)u0, (double)v0);
					tessellator.addVertexWithUV((double)sectX0, height, (double)sectZ1, (double)u0, (double)v1);
					tessellator.addVertexWithUV((double)sectX1, height, (double)sectZ1, (double)u1, (double)v1);
					tessellator.addVertexWithUV((double)sectX1, height, (double)sectZ0, (double)u1, (double)v0);
					float slice;
					float sliceCoord0;
					float sliceCoord1;

					for(slice = sectX0; slice < sectX1; ) {
						sliceCoord0 = slice * sectPx;
						sliceCoord1 = sliceCoord0 + PX_SIZE;
						// X sides
						if(slice > -cullDist) {
							slice += INSET;
							tessellator.setColorRGBA_F(0.9F, 0.9F, 0.9F, ALPHA);
							tessellator.addVertexWithUV((double)slice, 0.0D, (double)sectZ1, (double)sliceCoord0, (double)v1);
							tessellator.addVertexWithUV((double)slice, height, (double)sectZ1, (double)sliceCoord1, (double)v1);
							tessellator.addVertexWithUV((double)slice, height, (double)sectZ0, (double)sliceCoord1, (double)v0);
							tessellator.addVertexWithUV((double)slice, 0.0D, (double)sectZ0, (double)sliceCoord0, (double)v0);
							slice -= INSET;
						}

						slice += scale;
						if(slice <= cullDist) {
							slice -= INSET;
							tessellator.setColorRGBA_F(0.9F, 0.9F, 0.9F, ALPHA);
							tessellator.addVertexWithUV((double)slice, 0.0D, (double)sectZ0, (double)sliceCoord0, (double)v0);
							tessellator.addVertexWithUV((double)slice, height, (double)sectZ0, (double)sliceCoord1, (double)v0);
							tessellator.addVertexWithUV((double)slice, height, (double)sectZ1, (double)sliceCoord1, (double)v1);
							tessellator.addVertexWithUV((double)slice, 0.0D, (double)sectZ1, (double)sliceCoord0, (double)v1);
							slice += INSET;
						}
					}

					for(slice = sectZ0; slice < sectZ1; ) {
						sliceCoord0 = slice * sectPx;
						sliceCoord1 = sliceCoord0 + PX_SIZE;
						// Z sides
						if(slice > -cullDist) {
							slice += INSET;
							tessellator.setColorRGBA_F(0.8F, 0.8F, 0.8F, ALPHA);
							tessellator.addVertexWithUV((double)sectX0, 0.0D, (double)slice, (double)u0, (double)sliceCoord0);
							tessellator.addVertexWithUV((double)sectX0, height, (double)slice, (double)u0, (double)sliceCoord1);
							tessellator.addVertexWithUV((double)sectX1, height, (double)slice, (double)u1, (double)sliceCoord1);
							tessellator.addVertexWithUV((double)sectX1, 0.0D, (double)slice, (double)u1, (double)sliceCoord0);
							slice -= INSET;
						}

						slice += scale;
						if(slice <= cullDist) {
							slice -= INSET;
							tessellator.setColorRGBA_F(0.8F, 0.8F, 0.8F, ALPHA);
							tessellator.addVertexWithUV((double)sectX1, 0.0D, (double)slice, (double)u1, (double)sliceCoord0);
							tessellator.addVertexWithUV((double)sectX1, height, (double)slice, (double)u1, (double)sliceCoord1);
							tessellator.addVertexWithUV((double)sectX0, height, (double)slice, (double)u0, (double)sliceCoord1);
							tessellator.addVertexWithUV((double)sectX0, 0.0D, (double)slice, (double)u0, (double)sliceCoord0);
							slice += INSET;
						}
					}
				}

				sectZ0 = sectZ1;
			}

			sectX0 = sectX1;
		}

	}

	private void dispose() {
		if(this.displayList >= 0) {
			GLAllocation.deleteDisplayLists(this.displayList);
			this.displayList = -1;
		}

	}

	private void build() {
		this.displayList = GLAllocation.generateDisplayLists(1);
		GL11.glNewList(this.displayList, GL11.GL_COMPILE);
		Tessellator tessellator = Tessellator.instance;
		this.vertices(tessellator);
		tessellator.draw();
		GL11.glEndList();
	}

	/** Corrects misalignment of UV offset when on negative coords. */
	private int fullCoord(double coord, int scale) {
		return (int)coord / scale - (coord < 0.0D ? 1 : 0);
	}

	private boolean isBuilt() {
		return this.displayList >= 0;
	}

	public void checkSettings() {
		int quality = this.mc.gameSettings.fancyGraphics ? 2 : 1;
		boolean enabled = this.mc.gameSettings.shouldRenderClouds() && this.mc.theWorld != null && this.mc.theWorld.provider.isSurfaceWorld();
		// 1.6.4's Far, Normal, Short and Tiny are 16, 8, 4 and 2 chunks.
		int distance = 16 >> (this.mc.gameSettings.renderDistance & 3);
		if(this.isBuilt() && (!enabled || quality != this.cloudMode || distance != this.renderDistance)) {
			this.dispose();
		}

		this.cloudMode = quality;
		this.renderDistance = distance;
		this.cloudElevation = this.mc.theWorld == null ? 128.0F : this.mc.theWorld.provider.getCloudHeight();
		if(enabled && !this.isBuilt()) {
			this.build();
		}

		if(this.textureWidth <= 0) {
			this.reloadTextures();
		}

	}

	public boolean render(int cloudTicks, float partialTicks) {
		this.checkSettings();
		if(!this.isBuilt() || this.textureWidth <= 0 || this.textureHeight <= 0) {
			return false;
		}

		Entity entity = this.mc.renderViewEntity;
		double totalOffset = (double)((float)cloudTicks + partialTicks);
		double x = entity.prevPosX + (entity.posX - entity.prevPosX) * (double)partialTicks + totalOffset * 0.03D;
		double y = (double)this.cloudElevation - (entity.lastTickPosY + (entity.posY - entity.lastTickPosY) * (double)partialTicks) + 0.33D;
		double z = entity.prevPosZ + (entity.posZ - entity.prevPosZ) * (double)partialTicks;
		int scale = this.getScale();
		if(this.cloudMode == 2) {
			z += 0.33D * (double)scale;
		}

		// Integer UVs to translate the texture matrix by.
		int offU = this.fullCoord(x, scale);
		int offV = this.fullCoord(z, scale);
		GL11.glPushMatrix();
		// Translate by the remainder after the UV offset.
		GL11.glTranslated((double)(offU * scale) - x, y, (double)(offV * scale) - z);
		// Modulo to prevent texture samples becoming inaccurate at extreme offsets.
		offU %= this.textureWidth;
		offV %= this.textureHeight;
		// Translate the texture.
		GL11.glMatrixMode(GL11.GL_TEXTURE);
		GL11.glTranslatef((float)offU * PX_SIZE, (float)offV * PX_SIZE, 0.0F);
		GL11.glMatrixMode(GL11.GL_MODELVIEW);
		GL11.glDisable(GL11.GL_CULL_FACE);
		GL11.glEnable(GL11.GL_BLEND);
		// Angelica blends alpha separately (ONE, ZERO); 1.6.4 has no separate alpha blending here, so this is vanilla's blend.
		GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
		// Color multiplier.
		Vec3 color = this.mc.theWorld.getCloudColour(partialTicks);
		float r = (float)color.xCoord;
		float g = (float)color.yCoord;
		float b = (float)color.zCoord;
		if(this.mc.gameSettings.anaglyph) {
			float tempR = r * 0.3F + g * 0.59F + b * 0.11F;
			float tempG = r * 0.3F + g * 0.7F;
			float tempB = r * 0.3F + b * 0.7F;
			r = tempR;
			g = tempG;
			b = tempB;
		}

		// Apply a color multiplier through a texture on the second texture unit, as the colours are in the mesh.
		int newColor = -16777216 | (int)(r * 255.0F) << 16 | (int)(g * 255.0F) << 8 | (int)(b * 255.0F);
		if(this.colorTexture == null || this.textureColor != newColor) {
			if(this.colorTexture == null) {
				this.colorTexture = new DynamicTexture(1, 1);
			}

			this.colorTexture.getTextureData()[0] = newColor;
			this.colorTexture.updateDynamicTexture();
			this.textureColor = newColor;
		}

		OpenGlHelper.setActiveTexture(OpenGlHelper.lightmapTexUnit);
		boolean lightmapWasOn = GL11.glIsEnabled(GL11.GL_TEXTURE_2D);
		int lightmapTexture = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
		GL11.glBindTexture(GL11.GL_TEXTURE_2D, this.colorTexture.getGlTextureId());
		GL11.glEnable(GL11.GL_TEXTURE_2D);
		OpenGlHelper.setActiveTexture(OpenGlHelper.defaultTexUnit);
		this.mc.getTextureManager().bindTexture(TEXTURE);
		// Depth pass to prevent insides rendering from the outside.
		GL11.glColorMask(false, false, false, false);
		GL11.glCallList(this.displayList);
		// Full render.
		if(!this.mc.gameSettings.anaglyph) {
			GL11.glColorMask(true, true, true, true);
		} else if(EntityRenderer.anaglyphField == 0) {
			GL11.glColorMask(false, true, true, true);
		} else if(EntityRenderer.anaglyphField == 1) {
			GL11.glColorMask(true, false, false, true);
		}

		GL11.glCallList(this.displayList);
		// Put the lightmap's unit back.
		OpenGlHelper.setActiveTexture(OpenGlHelper.lightmapTexUnit);
		GL11.glBindTexture(GL11.GL_TEXTURE_2D, lightmapTexture);
		if(!lightmapWasOn) {
			GL11.glDisable(GL11.GL_TEXTURE_2D);
		}

		OpenGlHelper.setActiveTexture(OpenGlHelper.defaultTexUnit);
		// Reset texture matrix.
		GL11.glMatrixMode(GL11.GL_TEXTURE);
		GL11.glLoadIdentity();
		GL11.glMatrixMode(GL11.GL_MODELVIEW);
		GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
		GL11.glDisable(GL11.GL_BLEND);
		GL11.glEnable(GL11.GL_CULL_FACE);
		GL11.glPopMatrix();
		return true;
	}

	private void reloadTextures() {
		this.mc.getTextureManager().bindTexture(TEXTURE);
		this.textureWidth = GL11.glGetTexLevelParameteri(GL11.GL_TEXTURE_2D, 0, GL11.GL_TEXTURE_WIDTH);
		this.textureHeight = GL11.glGetTexLevelParameteri(GL11.GL_TEXTURE_2D, 0, GL11.GL_TEXTURE_HEIGHT);
	}

	public void onResourceManagerReload(ResourceManager resourceManager) {
		this.textureWidth = 0;
		this.textureHeight = 0;
	}
}
