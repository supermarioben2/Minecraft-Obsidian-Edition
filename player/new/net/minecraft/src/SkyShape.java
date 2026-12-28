package net.minecraft.src;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GLContext;

/**
 * Obsidian Edition: keeps the sun, the moon, the stars and the Milky Way from being stretched at the edges of the view.
 *
 * On a flat screen everything away from the middle is stretched, a circle at the angle a by 1/cos(a) across and 1/cos(a)^2
 * outwards: with a field of view of 90 degrees up to four times at the sides. The sun and the moon are single things with an
 * outline, where any of that shows, so they are as large everywhere as in the middle. The stars and the Milky Way fill the sky,
 * and the spaces between the stars grow with the land when the player turns; if they kept their size, the whole sky would seem to
 * shrink and swell. So they are drawn exactly as in the original until they are stretched by SKY_STRETCH_FREE, and from there on
 * the stretching levels off towards SKY_STRETCH_MOST, without a step. Nothing changes its place in the sky.
 *
 * The graphics card does it, so that the stars stay in their display lists: the middle of a thing is sent as the place of all its
 * corners, and the way from there to the corner as their normal.
 */
final class SkyShape {
	private static final String VERTEX = "#version 110\n"
		+ "uniform bool band;\n"
		+ "uniform vec2 limits;\n"
		// how much of this stretching is left, 1 for all of it
		+ "float left(float stretch) {\n"
		+ "	float over = max(stretch - limits.x, 0.0);\n"
		+ "	float room = max(limits.y - limits.x, 0.0001);\n"
		+ "	return over > 0.0 ? (limits.x + room * (1.0 - exp(-over / room))) / stretch : 1.0;\n"
		+ "}\n"
		+ "void main() {\n"
		+ "	gl_FrontColor = gl_Color;\n"
		+ "	gl_TexCoord[0] = gl_MultiTexCoord0;\n"
		+ "	vec3 way = gl_Normal;\n"
		+ "	if (band) {\n"
		// how much the screen stretches the way out of the band, at the place in the band below this corner
		+ "		vec3 to = normalize((gl_ModelViewMatrix * vec4(gl_Vertex.xyz + vec3(way.x, 0.0, way.z), 1.0)).xyz);\n"
		+ "		vec3 away = normalize((gl_ModelViewMatrix * vec4(0.0, 1.0, 0.0, 0.0)).xyz);\n"
		+ "		float ahead = max(-to.z, 0.05);\n"
		+ "		way.y *= left(length(away.xy / ahead + to.xy * away.z / (ahead * ahead)));\n"
		+ "		gl_Position = gl_ModelViewProjectionMatrix * vec4(gl_Vertex.xyz + way, 1.0);\n"
		+ "	} else {\n"
		+ "		vec4 middle = gl_ModelViewMatrix * gl_Vertex;\n"
		+ "		way = (gl_ModelViewMatrix * vec4(way, 0.0)).xyz;\n"
		+ "		vec3 to = normalize(middle.xyz);\n"
		+ "		float ahead = max(-to.z, 0.05);\n"
		+ "		float aside = length(to.xy);\n"
		+ "		if (aside > 0.01) {\n"
		+ "			vec3 across = vec3(-to.y, to.x, 0.0) / aside;\n"
		+ "			vec3 outwards = cross(across, to);\n"
		+ "			way += across * dot(way, across) * (left(1.0 / ahead) - 1.0) + outwards * dot(way, outwards) * (left(1.0 / (ahead * ahead)) - 1.0);\n"
		+ "		}\n"
		+ "		gl_Position = gl_ProjectionMatrix * vec4(middle.xyz + way, 1.0);\n"
		+ "	}\n"
		+ "}\n";
	private static final String FRAGMENT = "#version 110\n"
		+ "uniform sampler2D picture;\nuniform bool plain;\n"
		+ "void main() {\n"
		+ "	gl_FragColor = plain ? gl_Color : gl_Color * texture2D(picture, gl_TexCoord[0].st);\n"
		+ "}\n";
	/** 0: not made yet, -1: this computer can't, and everything is drawn as in the original. */
	private static int program;
	private static int band;
	private static int limits;
	private static int plain;

	private SkyShape() {
	}

	private static boolean isOn() {
		if(program == 0) {
			make();
		}

		return program > 0;
	}

	/** From here on, what is drawn with vertex() is kept from being stretched, as the sun and the moon are until setStretch(). */
	static void begin() {
		if(isOn()) {
			GL20.glUseProgram(program);
			GL20.glUniform1i(band, 0);
			setStretch(LightTuning.MOON_STRETCH_FREE, LightTuning.MOON_STRETCH_MOST);
			GL20.glUniform1i(plain, 0);
		}

	}

	static void end() {
		if(program > 0) {
			GL20.glUseProgram(0);
			GL11.glNormal3f(0.0F, 0.0F, 1.0F);
		}

	}

	/** Between begin() and end(): stretched as in the original up to the first, and never more than the second. */
	static void setStretch(float free, float most) {
		if(program > 0) {
			GL20.glUniform2f(limits, free, most);
		}

	}

	/**
	 * Between begin() and end(): for clouds along a band (the plane y = 0) instead of single things. Only its width is kept from
	 * being stretched, as clouds that got smaller by themselves would come apart towards the edges.
	 */
	static void setBand(boolean on) {
		if(program > 0) {
			GL20.glUniform1i(band, on ? 1 : 0);
		}

	}

	/** Between begin() and end(): without a picture. */
	static void setPlain(boolean on) {
		if(program > 0) {
			GL20.glUniform1i(plain, on ? 1 : 0);
		}

	}

	/** One corner: the middle of the thing it belongs to, and the way from there. */
	static void vertex(double x, double y, double z, double wayX, double wayY, double wayZ) {
		if(isOn()) {
			GL11.glNormal3f((float)wayX, (float)wayY, (float)wayZ);
			GL11.glVertex3d(x, y, z);
		} else {
			GL11.glVertex3d(x + wayX, y + wayY, z + wayZ);
		}

	}

	/** A square straight above (100) or below (-100), with this part of the picture. */
	static void quad(double size, double height, double u, double v, double u2, double v2) {
		// seen from inside the sky, so the corners go round the other way below
		double side = height > 0.0D ? -size : size;
		GL11.glBegin(GL11.GL_QUADS);
		GL11.glTexCoord2d(u, v);
		vertex(0.0D, height, 0.0D, -size, 0.0D, side);
		GL11.glTexCoord2d(u2, v);
		vertex(0.0D, height, 0.0D, size, 0.0D, side);
		GL11.glTexCoord2d(u2, v2);
		vertex(0.0D, height, 0.0D, size, 0.0D, -side);
		GL11.glTexCoord2d(u, v2);
		vertex(0.0D, height, 0.0D, -size, 0.0D, -side);
		GL11.glEnd();
	}

	private static int compile(int type, String source) {
		int shader = GL20.glCreateShader(type);
		GL20.glShaderSource(shader, source);
		GL20.glCompileShader(shader);
		if(GL20.glGetShaderi(shader, GL20.GL_COMPILE_STATUS) == 0) {
			throw new RuntimeException(GL20.glGetShaderInfoLog(shader, 2000));
		}

		return shader;
	}

	private static void make() {
		program = -1;
		if(!GLContext.getCapabilities().OpenGL20) {
			return;
		}

		try {
			int vertex = compile(GL20.GL_VERTEX_SHADER, VERTEX);
			int fragment = compile(GL20.GL_FRAGMENT_SHADER, FRAGMENT);
			int made = GL20.glCreateProgram();
			GL20.glAttachShader(made, vertex);
			GL20.glAttachShader(made, fragment);
			GL20.glLinkProgram(made);
			GL20.glDeleteShader(vertex);
			GL20.glDeleteShader(fragment);
			if(GL20.glGetProgrami(made, GL20.GL_LINK_STATUS) == 0) {
				throw new RuntimeException(GL20.glGetProgramInfoLog(made, 2000));
			}

			band = GL20.glGetUniformLocation(made, "band");
			limits = GL20.glGetUniformLocation(made, "limits");
			plain = GL20.glGetUniformLocation(made, "plain");
			GL20.glUseProgram(made);
			GL20.glUniform1i(GL20.glGetUniformLocation(made, "picture"), 0);
			GL20.glUseProgram(0);
			program = made;
		} catch (RuntimeException error) {
			System.err.println("The sky can't be kept in shape on this graphics card: " + error.getMessage());
		}

	}
}
