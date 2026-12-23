package net.minecraft.src;

import org.embeddedt.embeddium.impl.gl.device.GLRenderDevice;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GLContext;

/**
 * Obsidian Edition: starts Celeritas once, and decides whether this computer can run it. Celeritas' terrain shaders
 * need OpenGL 3.3; without it the vanilla renderer stays in use, whatever the setting says.
 *
 * The state reset is ported from Angelica's CeleritasSetup (https://github.com/GTNewHorizons/Angelica), licensed under
 * the GNU Lesser General Public License v3.0. See docs/licences/ANGELICA.md.
 */
final class CeleritasSetup {
	private static boolean initialized;
	private static Boolean supported;

	private CeleritasSetup() {
	}

	/** Whether this computer's OpenGL can run Celeritas (version 3.3 or later). */
	static boolean isSupported() {
		if(supported == null) {
			boolean var0;
			try {
				var0 = GLContext.getCapabilities().OpenGL33;
			} catch (Throwable var2) {
				var0 = false;
			}

			supported = Boolean.valueOf(var0);
			if(!var0) {
				Minecraft.getMinecraft().getLogAgent().logWarning("Celeritas terrain renderer needs OpenGL 3.3; using the vanilla renderer");
			}
		}

		return supported.booleanValue();
	}

	static void ensureInitialized() {
		if(!initialized) {
			// After Celeritas draws, vanilla's own drawing expects no vertex buffer to be bound.
			GLRenderDevice.VANILLA_STATE_RESETTER = () -> GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, 0);
			CeleritasRenderQueue.setMainThread();
			initialized = true;
		}
	}
}
