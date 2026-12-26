package net.minecraft.src;

import java.nio.FloatBuffer;
import org.joml.Matrix4f;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.util.glu.Project;

/**
 * Obsidian Edition: remembers the camera and the fog the world is drawn with.
 *
 * 1.6.4 lets OpenGL work out the camera and then asks for the result, several times a frame. Each question makes the game
 * wait until the graphics driver has caught up, which took most of the time of a frame. Here the camera is worked out
 * first and then handed to OpenGL, so both have exactly the same numbers and nothing is asked.
 */
final class SceneState {
	static final Matrix4f projection = new Matrix4f();
	static final Matrix4f modelview = new Matrix4f();
	/** What is being worked out, or null while the calls below go straight to OpenGL, as for the hand. */
	private static Matrix4f making;
	private static final FloatBuffer buffer = BufferUtils.createFloatBuffer(16);
	static int fogMode = GL11.GL_EXP;
	static float fogStart, fogEnd = 1.0F, fogDensity = 1.0F;
	static final float[] fogColour = new float[4];

	private SceneState() {
	}

	/** Starts with the projection; then come view and, at the end, finish. */
	static void begin() {
		making = projection.identity();
	}

	static void view() {
		making = modelview.identity();
	}

	/** Hands both to OpenGL and leaves it at the modelview matrix. */
	static void finish() {
		making = null;
		GL11.glMatrixMode(GL11.GL_PROJECTION);
		GL11.glLoadMatrix(write(projection, buffer));
		GL11.glMatrixMode(GL11.GL_MODELVIEW);
		GL11.glLoadMatrix(write(modelview, buffer));
	}

	/** Column after column, as OpenGL has it. The buffer is ready to be read from its start. */
	static FloatBuffer write(Matrix4f matrix, FloatBuffer into) {
		into.clear();
		matrix.get(into);
		return into;
	}

	static void rotate(float degrees, float x, float y, float z) {
		if(making == null) {
			GL11.glRotatef(degrees, x, y, z);
		} else {
			float length = (float)Math.sqrt((double)(x * x + y * y + z * z));
			making.rotate((float)Math.toRadians((double)degrees), x / length, y / length, z / length);
		}
	}

	static void translate(float x, float y, float z) {
		if(making == null) {
			GL11.glTranslatef(x, y, z);
		} else {
			making.translate(x, y, z);
		}
	}

	static void scale(float x, float y, float z) {
		if(making == null) {
			GL11.glScalef(x, y, z);
		} else {
			making.scale(x, y, z);
		}
	}

	static void perspective(float degrees, float aspect, float near, float far) {
		if(making == null) {
			Project.gluPerspective(degrees, aspect, near, far);
		// the first frame has no field of view yet; gluPerspective does nothing then either
		} else if(degrees != 0.0F) {
			making.perspective((float)Math.toRadians((double)degrees), aspect, near, far);
		}
	}

	static void setFogMode(int mode) {
		fogMode = mode;
		GL11.glFogi(GL11.GL_FOG_MODE, mode);
	}

	/** GL_FOG_START, GL_FOG_END or GL_FOG_DENSITY. */
	static void setFog(int what, float value) {
		if(what == GL11.GL_FOG_START) {
			fogStart = value;
		} else if(what == GL11.GL_FOG_END) {
			fogEnd = value;
		} else {
			fogDensity = value;
		}

		GL11.glFogf(what, value);
	}
}
