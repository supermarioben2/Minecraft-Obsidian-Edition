package net.minecraft.src;

import org.embeddedt.embeddium.impl.render.chunk.fog.FogService;
import org.embeddedt.embeddium.impl.render.chunk.shader.ChunkFogMode;
import org.embeddedt.embeddium.impl.render.chunk.shader.ChunkShaderComponent;

/**
 * Tells Celeritas' terrain shaders the fog 1.6.4 has just set up (EntityRenderer.setupFog).
 * Created by name from ChunkShaderFogComponent, so it must stay public with a public constructor.
 *
 * Obsidian Edition: ported from Angelica's AngelicaFogService (https://github.com/GTNewHorizons/Angelica), licensed under
 * the GNU Lesser General Public License v3.0. See docs/licences/ANGELICA.md. Angelica keeps the fog state in its GL state
 * manager, which isn't ported; here SceneState remembers it.
 */
public final class CeleritasFogService implements FogService {
	public CeleritasFogService() {
	}

	public float getFogEnd() {
		return SceneState.fogEnd;
	}

	public float getFogStart() {
		return SceneState.fogStart;
	}

	public float getCaveFog() {
		return Minecraft.getMinecraft().entityRenderer.caveFog();
	}

	public float getFogDensity() {
		return SceneState.fogDensity;
	}

	public int getFogShapeIndex() {
		return 0;
	}

	public float getFogCutoff() {
		return this.getFogEnd();
	}

	public float[] getFogColor() {
		return SceneState.fogColour;
	}

	/** EntityRenderer.renderWorld switches the fog on before it draws terrain. */
	public ChunkShaderComponent.Factory<?> getFogMode() {
		return ChunkFogMode.fromGLMode(SceneState.fogMode);
	}
}
