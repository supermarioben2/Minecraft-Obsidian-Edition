package net.minecraft.src;

import java.nio.ByteBuffer;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GLContext;

/**
 * Obsidian Edition: the Gamma slider. Makes the whole finished picture lighter or darker, menus too, like the Gamma of the
 * console editions. In the middle it does nothing and costs nothing.
 *
 * After McplusGamma of Minecraft: Silver Edition, MIT licence (docs/licences/SILVER.md).
 */
final class ScreenGamma {
	static final float NORMAL = 0.5F;
	private static final String CURVE = "#version 120\nvarying vec2 at;uniform sampler2D scene;uniform vec2 curve;\n"
		+ "void main(){gl_FragColor=vec4(clamp(mix(pow(texture2D(scene,at).rgb,vec3(curve.x)),vec3(1.0),curve.y),0.0,1.0),1.0);}";
	private static int program;
	private static int curve;
	private static int picture;
	private static int width, height;
	private static boolean broken;

	private ScreenGamma() {
	}

	/** Steps of 1%, and the middle is easy to hit. */
	static float round(float value) {
		return Math.abs(value - NORMAL) < 0.025F ? NORMAL : (float)Math.round(value * 100.0F) / 100.0F;
	}

	/** After everything of a frame is drawn, and before it is shown. */
	static void apply(Minecraft mc) {
		float value = mc.gameSettings.screenGamma;
		if(value == NORMAL || broken || mc.displayWidth <= 0 || mc.displayHeight <= 0) {
			return;
		}

		EyeEffects.begin();

		try {
			if(program == 0) {
				make();
			}

			GL11.glBindTexture(GL11.GL_TEXTURE_2D, picture);
			if(width != mc.displayWidth || height != mc.displayHeight) {
				width = mc.displayWidth;
				height = mc.displayHeight;
				GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGB8, width, height, 0, GL11.GL_RGB, GL11.GL_UNSIGNED_BYTE, (ByteBuffer)null);
			}

			GL11.glViewport(0, 0, width, height);
			GL11.glCopyTexSubImage2D(GL11.GL_TEXTURE_2D, 0, 0, 0, 0, 0, width, height);
			GL20.glUseProgram(program);
			// lighter lifts what is black a little too
			GL20.glUniform2f(curve, value > NORMAL ? 1.0F / (1.0F + (value - NORMAL) * 1.5F) : 1.0F + (NORMAL - value) * 1.2F, value > NORMAL ? (value - NORMAL) * 0.3F : 0.0F);
			EyeEffects.cover();
		} catch (RuntimeException problem) {
			broken = true;
			mc.getLogAgent().logWarning("Gamma is off: " + problem.getMessage());
		}

		EyeEffects.end();
	}

	static boolean isSupported() {
		return !broken && GLContext.getCapabilities().OpenGL20;
	}

	private static void make() {
		if(!GLContext.getCapabilities().OpenGL20) {
			throw new RuntimeException("it needs OpenGL 2.0");
		}

		int made = EyeEffects.program(CURVE);
		curve = GL20.glGetUniformLocation(made, "curve");
		picture = GL11.glGenTextures();
		EyeEffects.texture(picture, GL11.GL_RGB8, 16, 16, GL11.GL_RGB, GL11.GL_NEAREST);
		width = height = 0;
		program = made;
	}
}
