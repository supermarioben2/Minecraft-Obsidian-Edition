package net.minecraft.src;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL14;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GLContext;

/**
 * Obsidian Edition: smooth edges. FXAA and SMAA look for jagged edges in the finished picture of the world, which costs
 * little and also smooths leaves and grass; multisampling (MSAA) draws the world with several samples per pixel. Menus and
 * the hotbar aren't touched, and all of them can be changed at any time.
 *
 * The world is drawn into a picture of our own (start), and finish puts it into the window or hands it to EyeEffects. That
 * way it comes before the noise and the mist, which would be smoothed away, and nothing has to be copied from the window.
 *
 * After McplusPostAA and McplusMsaa of Minecraft: Silver Edition, MIT licence (docs/licences/SILVER.md). The shaders are
 * Silver's own, written from the published descriptions of FXAA (NVIDIA) and SMAA (Jimenez and others).
 */
final class Antialiasing {
	static final int OFF = 0;
	private static final int FXAA = 1;
	private static final int SMAA = 2;
	private static final int MSAA_LOW = 3;
	static final String[] NAMES = new String[]{"options.off", "FXAA", "SMAA", "MSAA Low", "MSAA Medium", "MSAA High"};
	/** The kind in use for this frame. */
	private static int mode;
	/** The frame buffer the finished picture belongs into: that of EyeEffects, or 0 for the window. */
	private static int target;
	private static boolean broken;
	private static int madeMode, width, height;
	private static boolean madeForEyes;
	private static int frame, picture, depth, colours;
	private static int edgeFrame, edgePicture, shareFrame, sharePicture;
	private static int fxaa, edges, shares, blend;
	private static int fxaaPixel, edgesPixel, sharesPixel, blendPixel;

	private static final String HEAD = "#version 120\nvarying vec2 at;uniform sampler2D scene;uniform vec2 pixel;\nfloat luma(vec3 c){return dot(c,vec3(0.299,0.587,0.114));}\n";
	/** Finds which way an edge runs, walks along it to both ends, and moves across it by how far the nearer end is. Single spots are softened a little. */
	private static final String FXAA_SHADER = HEAD
		+ "float light(vec2 p){return luma(texture2D(scene,p).rgb);}\n"
		+ "void main(){vec3 c=texture2D(scene,at).rgb;float m=luma(c);\n"
		+ "float n=light(at+vec2(0.0,pixel.y)),s=light(at-vec2(0.0,pixel.y)),e=light(at+vec2(pixel.x,0.0)),w=light(at-vec2(pixel.x,0.0));\n"
		+ "float most=max(m,max(max(n,s),max(e,w))),range=most-min(m,min(min(n,s),min(e,w)));\n"
		+ "if(range<max(0.0312,most*0.125)){gl_FragColor=vec4(c,1.0);return;}\n"
		+ "float ne=light(at+pixel),sw=light(at-pixel),nw=light(at+vec2(-pixel.x,pixel.y)),se=light(at+vec2(pixel.x,-pixel.y));\n"
		+ "float spot=smoothstep(0.0,1.0,clamp(abs((2.0*(n+s+e+w)+ne+nw+se+sw)/12.0-m)/range,0.0,1.0));spot=spot*spot*0.75;\n"
		+ "bool level=abs(nw+sw-2.0*w)+2.0*abs(n+s-2.0*m)+abs(ne+se-2.0*e)>=abs(nw+ne-2.0*n)+2.0*abs(w+e-2.0*m)+abs(sw+se-2.0*s);\n"
		+ "float one=level?s:w,two=level?n:e,across=level?pixel.y:pixel.x,middle,slope;\n"
		+ "if(abs(one-m)>=abs(two-m)){across=-across;middle=0.5*(one+m);slope=abs(one-m);}else{middle=0.5*(two+m);slope=abs(two-m);}\n"
		+ "vec2 p=at+(level?vec2(0.0,across*0.5):vec2(across*0.5,0.0)),along=level?vec2(pixel.x,0.0):vec2(0.0,pixel.y);slope*=0.25;\n"
		+ "vec2 a=p-along,b=p+along;float da=light(a)-middle,db=light(b)-middle;bool enda=abs(da)>=slope,endb=abs(db)>=slope;\n"
		+ "for(int i=0;i<12;i++){if(enda&&endb)break;float far=i<5?1.0:(i<6?1.5:(i<10?2.0:(i<11?4.0:8.0)));\n"
		+ "if(!enda){a-=along*far;da=light(a)-middle;enda=abs(da)>=slope;}if(!endb){b+=along*far;db=light(b)-middle;endb=abs(db)>=slope;}}\n"
		+ "float fara=level?at.x-a.x:at.y-a.y,farb=level?b.x-at.x:b.y-at.y;\n"
		+ "bool right=((fara<farb?da:db)<0.0)!=(m<middle);float move=max(right?0.5-min(fara,farb)/(fara+farb):0.0,spot)*across;\n"
		+ "gl_FragColor=vec4(texture2D(scene,at+(level?vec2(0.0,move):vec2(move,0.0))).rgb,1.0);}";
	/** SMAA, first step. Red: an edge on the left of this pixel, green: above it. A weak edge next to a much stronger one is only a detail. */
	private static final String EDGES_SHADER = HEAD
		+ "float light(float x,float y){return luma(texture2D(scene,(gl_FragCoord.xy+vec2(x,y))*pixel).rgb);}\n"
		+ "void main(){float m=light(0.0,0.0);vec2 near=vec2(light(-1.0,0.0),light(0.0,1.0)),d=abs(m-near),e=step(vec2(0.1),d);\n"
		+ "if(e.x+e.y==0.0){gl_FragColor=vec4(0.0);return;}\n"
		+ "vec2 most=max(d,abs(m-vec2(light(1.0,0.0),light(0.0,-1.0))));most=max(most,abs(near-vec2(light(-2.0,0.0),light(0.0,2.0))));\n"
		+ "gl_FragColor=vec4(e*step(max(most.x,most.y),2.0*d),0.0,0.0);}";
	/** Second step: from where an edge ends and turns, the slanted line is worked out that its staircase stands for, and how much of
	 * the pixels next to it is on the wrong side. x: this pixel's share of the one above, y: the other way round, z and w: the same with the one on the left. */
	private static final String SHARES_SHADER = HEAD
		+ "vec2 edge(float x,float y){return texture2D(scene,(gl_FragCoord.xy+vec2(x,y))*pixel).rg;}\n"
		+ "float turn(float ours,float theirs){return ours>0.5&&theirs<0.5?-0.5:(theirs>0.5&&ours<0.5?0.5:0.0);}\n"
		+ "vec2 area(float before,float after,float a,float b){float middle=0.5*(after+1.0-before),reach=middle+before,x=clamp(middle,0.0,1.0);\n"
		+ "float v=a/reach*(middle*middle-(middle-x)*(middle-x))*0.5,w=b/reach*((1.0-middle)*(1.0-middle)-(x-middle)*(x-middle))*0.5;\n"
		+ "if(middle<=0.0)v=0.0;if(middle>=1.0)w=0.0;return vec2(max(-v,0.0)+max(-w,0.0),max(v,0.0)+max(w,0.0));}\n"
		+ "void main(){vec2 e=edge(0.0,0.0);vec4 o=vec4(0.0);\n"
		+ "if(e.y>0.5){float p=0.0,q=0.0;for(int i=1;i<=16;i++){if(edge(-float(i),0.0).g<0.5)break;p=float(i);}for(int i=1;i<=16;i++){if(edge(float(i),0.0).g<0.5)break;q=float(i);}\n"
		+ "o.xy=area(p,q,p<16.0?turn(edge(-p,0.0).r,edge(-p,1.0).r):0.0,q<16.0?turn(edge(q+1.0,0.0).r,edge(q+1.0,1.0).r):0.0);}\n"
		+ "if(e.x>0.5){float p=0.0,q=0.0;for(int i=1;i<=16;i++){if(edge(0.0,-float(i)).r<0.5)break;p=float(i);}for(int i=1;i<=16;i++){if(edge(0.0,float(i)).r<0.5)break;q=float(i);}\n"
		+ "o.zw=area(p,q,p<16.0?turn(edge(0.0,-p-1.0).g,edge(-1.0,-p-1.0).g):0.0,q<16.0?turn(edge(0.0,q).g,edge(-1.0,q).g):0.0);}\n"
		+ "gl_FragColor=o;}";
	/** Third step: each pixel takes its shares of the four around it. */
	private static final String BLEND_SHADER = HEAD
		+ "uniform sampler2D parts;vec3 colour(float x,float y){return texture2D(scene,(gl_FragCoord.xy+vec2(x,y))*pixel).rgb;}\n"
		+ "vec4 part(float x,float y){return texture2D(parts,(gl_FragCoord.xy+vec2(x,y))*pixel);}\n"
		+ "void main(){vec2 own=part(0.0,0.0).xz;float up=own.x,left=own.y,down=part(0.0,-1.0).y,right=part(1.0,0.0).w,all=up+left+down+right;\n"
		+ "vec3 c=colour(0.0,0.0);if(all>0.0){float k=all>1.0?1.0/all:1.0;\n"
		+ "c=c*(1.0-all*k)+(colour(0.0,1.0)*up+colour(-1.0,0.0)*left+colour(0.0,-1.0)*down+colour(1.0,0.0)*right)*k;}\n"
		+ "gl_FragColor=vec4(c,1.0);}";

	private Antialiasing() {
	}

	static boolean isMultisampling(int kind) {
		return kind >= MSAA_LOW;
	}

	static boolean isSupported() {
		return !broken && GLContext.getCapabilities().OpenGL30;
	}

	/** Before the world is drawn. eyes: the frame buffer EyeEffects has bound, or 0. */
	static void start(int eyes) {
		Minecraft mc = Minecraft.getMinecraft();
		int wanted = mc.gameSettings.antialiasing;
		mode = OFF;
		if(isMultisampling(wanted) && BlockMipmaps.isTooLarge()) {
			// without borders around the textures it would show lines between blocks
			wanted = SMAA;
		}

		if(wanted == OFF) {
			if(madeMode != OFF) {
				free();
			}

			return;
		}

		if(broken || mc.displayWidth <= 0 || mc.displayHeight <= 0) {
			return;
		}

		if(madeMode != wanted || width != mc.displayWidth || height != mc.displayHeight || madeForEyes != (eyes != 0)) {
			make(mc, wanted, eyes != 0);
			GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, eyes);
			if(broken) {
				return;
			}
		}

		mode = wanted;
		target = eyes;
		// EyeEffects has a picture that can be read already
		if(eyes == 0 || isMultisampling(wanted)) {
			GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, frame);
		}
	}

	/** After the world. Returns the picture EyeEffects has to go on with, which is drawn if there was nothing to do. */
	static int finish(int drawn) {
		if(mode == OFF) {
			return drawn;
		}

		int kind = mode;
		mode = OFF;
		// begin and end keep which buffer is drawn into, and that has to be the window's both times
		GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, 0);
		EyeEffects.begin();
		if(isMultisampling(kind)) {
			GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, frame);
			GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, target);
			GL30.glBlitFramebuffer(0, 0, width, height, 0, 0, width, height, target == 0 ? GL11.GL_COLOR_BUFFER_BIT : GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT, GL11.GL_NEAREST);
			GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, 0);
			EyeEffects.end();
			return drawn;
		}

		int source = target == 0 ? picture : drawn;
		int into = target == 0 ? 0 : frame;
		GL11.glViewport(0, 0, width, height);
		if(kind == FXAA) {
			GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, into);
			GL11.glBindTexture(GL11.GL_TEXTURE_2D, source);
			GL20.glUseProgram(fxaa);
			GL20.glUniform2f(fxaaPixel, 1.0F / (float)width, 1.0F / (float)height);
			EyeEffects.cover();
		} else {
			GL11.glColorMask(true, true, true, true);
			step(edgeFrame, source, edges, edgesPixel);
			step(shareFrame, edgePicture, shares, sharesPixel);
			GL11.glColorMask(true, true, true, false);
			GL13.glActiveTexture(GL13.GL_TEXTURE1);
			GL11.glBindTexture(GL11.GL_TEXTURE_2D, sharePicture);
			GL13.glActiveTexture(GL13.GL_TEXTURE0);
			step(into, source, blend, blendPixel);
		}

		GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, 0);
		EyeEffects.end();
		return target == 0 ? drawn : picture;
	}

	private static void step(int into, int from, int program, int pixel) {
		GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, into);
		GL11.glBindTexture(GL11.GL_TEXTURE_2D, from);
		GL20.glUseProgram(program);
		GL20.glUniform2f(pixel, 1.0F / (float)width, 1.0F / (float)height);
		EyeEffects.cover();
	}

	private static void make(Minecraft mc, int kind, boolean eyes) {
		free();
		int before = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);

		try {
			if(!GLContext.getCapabilities().OpenGL30) {
				throw new RuntimeException("it needs OpenGL 3.0");
			}

			madeMode = kind;
			madeForEyes = eyes;
			width = mc.displayWidth;
			height = mc.displayHeight;
			// both ends of a multisampled copy have to be of the same kind
			int format = eyes ? GL11.GL_RGB10_A2 : GL11.GL_RGBA8;
			if(isMultisampling(kind)) {
				int samples = Math.min(2 << kind - MSAA_LOW, GL11.glGetInteger(GL30.GL_MAX_SAMPLES));
				colours = buffer(samples, format);
				depth = buffer(samples, GL14.GL_DEPTH_COMPONENT24);
				frame = GL30.glGenFramebuffers();
				GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, frame);
				GL30.glFramebufferRenderbuffer(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL30.GL_RENDERBUFFER, colours);
			} else {
				makePrograms();
				picture = picture(format, GL11.GL_LINEAR);
				frame = EyeEffects.frame(picture, 0);
				if(kind == SMAA) {
					edgePicture = picture(GL30.GL_RG8, GL11.GL_NEAREST);
					edgeFrame = EyeEffects.frame(edgePicture, 0);
					sharePicture = picture(GL11.GL_RGBA8, GL11.GL_NEAREST);
					shareFrame = EyeEffects.frame(sharePicture, 0);
				}

				if(!eyes) {
					depth = buffer(0, GL14.GL_DEPTH_COMPONENT24);
					GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, frame);
				}
			}

			if(depth != 0) {
				GL30.glFramebufferRenderbuffer(GL30.GL_FRAMEBUFFER, GL30.GL_DEPTH_ATTACHMENT, GL30.GL_RENDERBUFFER, depth);
				if(GL30.glCheckFramebufferStatus(GL30.GL_FRAMEBUFFER) != GL30.GL_FRAMEBUFFER_COMPLETE) {
					throw new RuntimeException("a picture to draw into couldn't be made");
				}
			}
		} catch (RuntimeException problem) {
			free();
			broken = true;
			mc.getLogAgent().logWarning("Antialiasing is off: " + problem.getMessage());
		}

		GL11.glBindTexture(GL11.GL_TEXTURE_2D, before);
	}

	private static int buffer(int samples, int format) {
		int buffer = GL30.glGenRenderbuffers();
		GL30.glBindRenderbuffer(GL30.GL_RENDERBUFFER, buffer);
		GL30.glRenderbufferStorageMultisample(GL30.GL_RENDERBUFFER, samples, format, width, height);
		GL30.glBindRenderbuffer(GL30.GL_RENDERBUFFER, 0);
		return buffer;
	}

	private static int picture(int format, int filter) {
		int picture = GL11.glGenTextures();
		EyeEffects.texture(picture, format, width, height, GL11.GL_RGBA, filter);
		return picture;
	}

	private static void makePrograms() {
		if(fxaa == 0) {
			edges = EyeEffects.program(EDGES_SHADER);
			edgesPixel = GL20.glGetUniformLocation(edges, "pixel");
			shares = EyeEffects.program(SHARES_SHADER);
			sharesPixel = GL20.glGetUniformLocation(shares, "pixel");
			blend = EyeEffects.program(BLEND_SHADER);
			blendPixel = GL20.glGetUniformLocation(blend, "pixel");
			GL20.glUniform1i(GL20.glGetUniformLocation(blend, "parts"), 1);
			fxaa = EyeEffects.program(FXAA_SHADER);
			fxaaPixel = GL20.glGetUniformLocation(fxaa, "pixel");
			GL20.glUseProgram(0);
		}
	}

	/** Nothing is kept on the graphics card while it isn't used. */
	private static void free() {
		if(GLContext.getCapabilities().OpenGL30) {
			// 0 is left out by OpenGL
			GL30.glDeleteFramebuffers(frame);
			GL30.glDeleteFramebuffers(edgeFrame);
			GL30.glDeleteFramebuffers(shareFrame);
			GL30.glDeleteRenderbuffers(colours);
			GL30.glDeleteRenderbuffers(depth);
			GL11.glDeleteTextures(picture);
			GL11.glDeleteTextures(edgePicture);
			GL11.glDeleteTextures(sharePicture);
		}

		frame = edgeFrame = shareFrame = colours = depth = picture = edgePicture = sharePicture = 0;
		madeMode = OFF;
	}
}
