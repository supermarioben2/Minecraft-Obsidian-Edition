package net.minecraft.src;

import java.nio.FloatBuffer;
import org.embeddedt.embeddium.impl.render.chunk.fog.FogService;
import org.embeddedt.embeddium.impl.render.chunk.shader.ChunkFogMode;
import org.embeddedt.embeddium.impl.render.chunk.shader.ChunkShaderComponent;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;

/**
 * Tells Celeritas' terrain shaders the fog 1.6.4 has just set up (EntityRenderer.setupFog), read back from OpenGL.
 * Created by name from ChunkShaderFogComponent, so it must stay public with a public constructor.
 *
 * Obsidian Edition: ported from Angelica's AngelicaFogService (https://github.com/GTNewHorizons/Angelica), licensed under
 * the GNU Lesser General Public License v3.0. See docs/licences/ANGELICA.md. Angelica keeps the fog state in its GL state
 * manager, which isn't ported; this reads it from OpenGL instead, a few calls per terrain pass.
 */
public final class CeleritasFogService implements FogService {
	private final FloatBuffer buffer = BufferUtils.createFloatBuffer(16);
	private final float[] fogColor = new float[4];

	public CeleritasFogService() {
	}

	private float get(int var1) {
		this.buffer.clear();
		GL11.glGetFloat(var1, this.buffer);
		return this.buffer.get(0);
	}

	public float getFogEnd() {
		return this.get(GL11.GL_FOG_END);
	}

	public float getFogStart() {
		return this.get(GL11.GL_FOG_START);
	}

	public float getFogDensity() {
		return this.get(GL11.GL_FOG_DENSITY);
	}

	public int getFogShapeIndex() {
		return 0;
	}

	public float getFogCutoff() {
		return this.getFogEnd();
	}

	public float[] getFogColor() {
		this.buffer.clear();
		GL11.glGetFloat(GL11.GL_FOG_COLOR, this.buffer);
		this.buffer.get(this.fogColor, 0, 4);
		return this.fogColor;
	}

	public ChunkShaderComponent.Factory<?> getFogMode() {
		return !GL11.glIsEnabled(GL11.GL_FOG) ? ChunkFogMode.NONE : ChunkFogMode.fromGLMode(GL11.glGetInteger(GL11.GL_FOG_MODE));
	}
}
