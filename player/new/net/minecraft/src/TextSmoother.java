package net.minecraft.src;

import java.nio.FloatBuffer;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GLContext;

/**
 * Obsidian Edition: smooths the edges of text. The sampling is Angelica's fontFilter shader (LGPL-3.0). Added here: the
 * game's light, light map and fog, so that text in the world (signs, name tags) keeps looking as it does without smoothing.
 */
class TextSmoother {
	private static final int BOUNDS = 6;
	private static final String VERTEX = "#version 120\n"
		+ "attribute vec4 texBounds;\n"
		+ "uniform bool lit;\nuniform bool rescale;\n"
		+ "varying vec4 tB;\nvarying vec4 color;\nvarying vec2 lightUv;\nvarying float eyeDistance;\n"
		+ "void main() {\n"
		+ "	gl_Position = ftransform();\n"
		+ "	gl_TexCoord[0] = gl_TextureMatrix[0] * gl_MultiTexCoord0;\n"
		+ "	lightUv = (gl_TextureMatrix[1] * gl_MultiTexCoord1).st;\n"
		+ "	eyeDistance = length((gl_ModelViewMatrix * gl_Vertex).xyz);\n"
		+ "	color = gl_Color;\n"
		+ "	if (lit) {\n"
		+ "		vec3 normal = gl_NormalMatrix * gl_Normal * (rescale ? 1.0 / length(gl_NormalMatrix[2]) : 1.0);\n"
		+ "		vec3 light = gl_LightModel.ambient.rgb;\n"
		+ "		for (int i = 0; i < 2; i++) {\n"
		+ "			light += gl_LightSource[i].ambient.rgb + gl_LightSource[i].diffuse.rgb * max(dot(normal, normalize(gl_LightSource[i].position.xyz)), 0.0);\n"
		+ "		}\n"
		+ "		color.rgb = min(color.rgb * light, vec3(1.0));\n"
		+ "	}\n"
		+ "	tB = texBounds;\n"
		+ "}\n";
	private static final String FRAGMENT = "#version 120\n"
		+ "uniform sampler2D sampler;\nuniform sampler2D lightMap;\n"
		+ "uniform int aaMode;\nuniform float strength;\nuniform bool lightMapped;\nuniform int fogMode;\n"
		+ "varying vec4 color;\nvarying vec4 tB;\nvarying vec2 lightUv;\nvarying float eyeDistance;\n"
		+ "float totalWt;\n"
		+ "vec4 txSample(vec2 uv, float du, float dv, vec2 factor) {\n"
		+ "	float weight = exp(-sqrt(du * du + dv * dv) / 6.0);\n"
		+ "	totalWt += weight;\n"
		+ "	vec2 at = uv + factor * vec2(du, dv);\n"
		+ "	if (at.x < tB.x || at.x > tB.y || at.y < tB.z || at.y > tB.w) {\n"
		+ "		return vec4(0.0);\n"
		+ "	}\n"
		+ "	vec4 texel = texture2D(sampler, at);\n"
		+ "	return weight * vec4(texel.rgb * texel.a, texel.a);\n"
		+ "}\n"
		+ "void main() {\n"
		+ "	vec2 uv = gl_TexCoord[0].st;\n"
		+ "	vec2 f = (abs(dFdx(uv)) + abs(dFdy(uv))) * strength;\n"
		+ "	vec4 res = vec4(0.0);\n"
		+ "	totalWt = 0.0;\n"
		+ "	if (aaMode == 1) {\n"
		+ samples(new int[]{2, 6, 6, -2, -2, -6, -6, 2})
		+ "	} else {\n"
		+ samples(new int[]{1, 1, -1, -3, -3, 2, 4, -1, -5, -2, 2, 5, 5, 3, 3, -5, -2, 6, 0, -7, -4, -6, -6, 4, -8, 0, 7, -4, 6, 7, -7, -8})
		+ "	}\n"
		+ "	vec4 col = vec4(res.a > 0.0 ? color.rgb * res.rgb / res.a : color.rgb, color.a * res.a / totalWt);\n"
		+ "	if (lightMapped) {\n"
		+ "		col.rgb *= texture2D(lightMap, lightUv).rgb;\n"
		+ "	}\n"
		+ "	if (fogMode != 0) {\n"
		+ "		float amount = gl_Fog.density * eyeDistance;\n"
		+ "		float clear = fogMode == 1 ? (gl_Fog.end - eyeDistance) * gl_Fog.scale : exp(fogMode == 2 ? -amount : -amount * amount);\n"
		+ "		col.rgb = mix(gl_Fog.color.rgb, col.rgb, clamp(clear, 0.0, 1.0));\n"
		+ "	}\n"
		+ "	gl_FragColor = col;\n"
		+ "}\n";
	/** 0: not made yet, -1: this computer can't. */
	private static int program;
	private static int aaMode;
	private static int strength;
	private static int lit;
	private static int rescale;
	private static int lightMapped;
	private static int fogMode;
	private static FloatBuffer bounds;

	private static String samples(int[] offsets) {
		StringBuilder text = new StringBuilder();
		for(int i = 0; i < offsets.length; i += 2) {
			text.append("		res += txSample(uv, ").append(offsets[i]).append(".0, ").append(offsets[i + 1]).append(".0, f);\n");
		}

		return text.toString();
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
			GL20.glBindAttribLocation(made, BOUNDS, "texBounds");
			GL20.glLinkProgram(made);
			GL20.glDeleteShader(vertex);
			GL20.glDeleteShader(fragment);
			if(GL20.glGetProgrami(made, GL20.GL_LINK_STATUS) == 0) {
				throw new RuntimeException(GL20.glGetProgramInfoLog(made, 2000));
			}

			aaMode = GL20.glGetUniformLocation(made, "aaMode");
			strength = GL20.glGetUniformLocation(made, "strength");
			lit = GL20.glGetUniformLocation(made, "lit");
			rescale = GL20.glGetUniformLocation(made, "rescale");
			lightMapped = GL20.glGetUniformLocation(made, "lightMapped");
			fogMode = GL20.glGetUniformLocation(made, "fogMode");
			GL20.glUseProgram(made);
			GL20.glUniform1i(GL20.glGetUniformLocation(made, "sampler"), 0);
			GL20.glUniform1i(GL20.glGetUniformLocation(made, "lightMap"), 1);
			GL20.glUseProgram(0);
			program = made;
		} catch (RuntimeException error) {
			System.err.println("Text can't be smoothed on this graphics card: " + error.getMessage());
		}

	}

	/** Gets ready to smooth the collected letters. False: draw them as usual. */
	static boolean prepare(FontSettings settings, int[] data, int quads, int quadInts) {
		if(program == 0) {
			make();
		}

		if(program < 0 || GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM) != 0) {
			return false;
		}

		int size = quads * 16;
		if(bounds == null || bounds.capacity() < size) {
			bounds = BufferUtils.createFloatBuffer(Math.max(size, 4096));
		}

		// each corner is told where its letter ends, so that no neighbour in the picture bleeds in
		bounds.clear();
		for(int quad = 0; quad < quads; ++quad) {
			int at = quad * quadInts;
			float u = Float.intBitsToFloat(data[at + 2]);
			float v = Float.intBitsToFloat(data[at + 3]);
			float u2 = Float.intBitsToFloat(data[at + quadInts / 2 + 2]);
			float v2 = Float.intBitsToFloat(data[at + quadInts / 2 + 3]);
			for(int corner = 0; corner < 4; ++corner) {
				bounds.put(u).put(u2).put(v).put(v2);
			}
		}

		bounds.flip();
		OpenGlHelper.setActiveTexture(OpenGlHelper.lightmapTexUnit);
		boolean hasLightMap = GL11.glIsEnabled(GL11.GL_TEXTURE_2D);
		OpenGlHelper.setActiveTexture(OpenGlHelper.defaultTexUnit);
		int fog = !GL11.glIsEnabled(GL11.GL_FOG) ? 0 : GL11.glGetInteger(GL11.GL_FOG_MODE);
		GL20.glUseProgram(program);
		GL20.glUniform1i(aaMode, settings.samples.asInt());
		GL20.glUniform1f(strength, settings.strength.get() / 120.0F);
		GL20.glUniform1i(lit, GL11.glIsEnabled(GL11.GL_LIGHTING) ? 1 : 0);
		GL20.glUniform1i(rescale, GL11.glIsEnabled(GL12.GL_RESCALE_NORMAL) ? 1 : 0);
		GL20.glUniform1i(lightMapped, hasLightMap ? 1 : 0);
		GL20.glUniform1i(fogMode, fog == 0 ? 0 : fog == GL11.GL_LINEAR ? 1 : fog == GL11.GL_EXP ? 2 : 3);
		GL20.glUseProgram(0);
		GL20.glVertexAttribPointer(BOUNDS, 4, false, 0, bounds);
		GL20.glEnableVertexAttribArray(BOUNDS);
		return true;
	}

	static void use(boolean on) {
		GL20.glUseProgram(on ? program : 0);
	}

	static void finish() {
		GL20.glUseProgram(0);
		GL20.glDisableVertexAttribArray(BOUNDS);
	}
}
