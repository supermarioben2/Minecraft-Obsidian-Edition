package net.minecraft.src;

import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.util.Random;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL14;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL21;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GLContext;

/**
 * Obsidian Edition: how eyes see the dark. Whatever is dark in view, even a cave seen from daylight, is blurred, without
 * colour and never darker than a dark grey with noise in it. In the dark, eyes slowly get used to it and make out what is
 * near; coming back into the light dazzles.
 *
 * Based on More Darkness by Payangar (https://github.com/payangar-dev/more-darkness), MIT licence: how eyes adapt, sight
 * without colour, the reach of dark sight and glare; and on the Realistic Dark shader
 * (https://modrinth.com/shader/realistic-dark), public domain (CC0): blur, noise and the colour eigengrau. See
 * docs/licences/NIGHT.md.
 *
 * While this is on, the world is drawn into a picture of our own instead of the window (start), and draw puts it into the
 * window. So nothing needs to be copied, and nothing is read from the window: NVIDIA's driver crashed (a division by zero
 * on its own thread) when the depth was read from a window that was just being resized. Spots that are light enough cost
 * next to nothing, and how light the picture is gets measured on the graphics card and fetched later, so the game never waits for it.
 */
final class EyeEffects {
	/** The hand is drawn within this much of the depth, nearer than any land can be. */
	static final float HAND_DEPTH = 0.125F;
	/** What the darkest dark looks like: nothing, what eyes make out of nothing, or the sky of the End (its picture's average, as 1.6.4 shows it). */
	static final String[] DARKEST_NAMES = new String[]{"Black", "Eigengrau", "End Void"};
	private static final float[][] DARKEST = new float[][]{{0.0F, 0.0F, 0.0F}, {22.0F, 22.0F, 29.0F}, {18.0F, 14.0F, 24.0F}};
	private static final long METER_NANOS = 50000000L;
	private static final int[][] SIZES = new int[][]{{320, 180}, {160, 90}, {80, 45}, {40, 23}, {20, 12}};

	private static float adapted = -1.0F;
	private static float seen = -1.0F;
	/** What eyes are getting used to: follows what is seen, so that they start and stop gently. */
	private static float aim = -1.0F;
	private static World lastWorld;
	private static long lastFrame;
	private static long lastMeter;
	private static boolean broken;
	private static boolean made;
	private static boolean measured;
	private static int width, height;
	private static int picture, depth, sightPicture;
	private static int worldFrame, sightFrame;
	/** Whether the world is being drawn into worldFrame. */
	private static boolean drawing;
	private static int grainTexture;
	private static final int GRAIN_SIZE = 256;
	private static final long GRAIN_NANOS = 33333333L;
	private static int meterTexture, meterFrame, meterBuffer;
	private static final int[] textures = new int[5];
	/** The view without detail, made along with the halo: the light that hangs in the mist. */
	private static final int[] soft = new int[5];
	private static final int[] frames = new int[5];
	private static int sightProgram, finalProgram, brightProgram, downProgram, upProgram;
	private static int sightSettings, sightView, sightLeast, finalEye, finalLook, finalSize, finalDay, finalBlack, finalLeast, finalHaze, finalFar, finalView, finalOutside, finalUnder, finalMist, finalPlace, finalGrain, finalDrift, brightGain, brightView, brightUnder, brightReach, downSize, upSize;
	private static final ByteBuffer pixel = BufferUtils.createByteBuffer(4);

	private static final String VERTEX = "#version 120\nvarying vec2 at;void main(){gl_Position=vec4(gl_Vertex.xy,0.0,1.0);at=gl_Vertex.xy*0.5+0.5;}";
	private static final String LUMA = "float luma(vec3 c){return dot(c,vec3(0.2126,0.7152,0.0722));}\n";
	/** Beyond the reach of dark sight, what only dark sight lit goes black again; real lights stay. */
	private static final String SIGHT = "#version 120\nvarying vec2 at;uniform sampler2D scene;uniform sampler2D depths;uniform vec4 settings;uniform vec2 view;uniform float least;\n" + LUMA
		+ "void main(){vec3 c=texture2D(scene,at).rgb;float d=texture2D(depths,at).r;float z=d*2.0-1.0;\n"
		+ "float away=2.0*settings.z*settings.w/(settings.w+settings.z-z*(settings.w-settings.z));vec2 ray=(at*2.0-1.0)*view;away*=sqrt(1.0+dot(ray,ray));\n"
		+ "float beyond=smoothstep(settings.x*0.7,settings.x*1.5,away)*(1.0-step(0.999999,d))*step(0.125,d);\n"
		+ "gl_FragColor=vec4(c*mix(1.0,max(least,smoothstep(settings.y*0.3,settings.y*2.0,luma(c))),beyond),1.0);}";
	private static final String DOWN = "#version 120\nvarying vec2 at;uniform sampler2D scene;uniform sampler2D other;uniform vec2 size;\n"
		+ "vec4 less(sampler2D scene){vec2 h=0.5/size;return (texture2D(scene,at)*4.0+texture2D(scene,at-h)+texture2D(scene,at+h)+texture2D(scene,at+vec2(h.x,-h.y))+texture2D(scene,at-vec2(h.x,-h.y)))/8.0;}\n"
		+ "void main(){gl_FragData[0]=less(scene);gl_FragData[1]=less(other);}";
	private static final String UP = "#version 120\nvarying vec2 at;uniform sampler2D scene;uniform sampler2D other;uniform vec2 size;vec4 more(sampler2D scene){vec2 h=0.5/size;\n"
		+ "vec4 s=texture2D(scene,at+vec2(-h.x*2.0,0.0))+texture2D(scene,at+vec2(h.x*2.0,0.0))+texture2D(scene,at+vec2(0.0,h.y*2.0))+texture2D(scene,at+vec2(0.0,-h.y*2.0));\n"
		+ "s+=(texture2D(scene,at+vec2(-h.x,h.y))+texture2D(scene,at+h)+texture2D(scene,at+vec2(h.x,-h.y))+texture2D(scene,at-h))*2.0;return s/12.0;}\n"
		+ "void main(){gl_FragData[0]=more(scene);gl_FragData[1]=more(other);}";
	/** Below 0 is what lies under the end of the sea: land too far away to be drawn, not the sky. */
	private static final String HORIZON = "uniform vec2 view;uniform vec4 under;float horizon(vec2 at,float far){vec2 ray=(at*2.0-1.0)*view;float ahead=length(vec2(ray.x,under.y+ray.y*under.x));return under.z+far*0.5*(ray.y*under.y-under.x)/max(ahead,0.001);}\n";
	private static final String BRIGHT = "#version 120\nvarying vec2 at;uniform sampler2D scene;uniform sampler2D depths;uniform float gain;uniform float reach;\n" + HORIZON + "void main(){vec3 c=texture2D(scene,at).rgb;gl_FragData[0]=vec4(clamp(max(c*gain-1.0,vec3(0.0))/8.0,0.0,1.0),1.0);\n"
		// lamps are kept from outshining all else in the mist, and dark steps are kept fine. The last part is how much sky there is around
		+ "gl_FragData[1]=vec4(sqrt(min(c,vec3(0.7))),step(0.99999,texture2D(depths,at).r)*(under.w<0.999?step(0.0,horizon(at,reach)):1.0));}";
	/** Stars and the Milky Way have no edges to blur, and in what is nearly light the blur can't be seen, so there it is left out.
	 * eye: how much is made out in the dark, whether darkness is shown, glare, halo. look: noise, blur, size of the grain, how much of the second grain there is. */
	private static final String FINAL = "#version 120\nvarying vec2 at;uniform sampler2D scene;uniform sampler2D halo;uniform vec4 eye;uniform vec4 look;uniform vec2 size;uniform float day;uniform vec3 black;uniform float least;\n"
		+ "uniform sampler2D depths;uniform vec4 haze;uniform vec3 far;uniform vec3 outside;uniform sampler2D grains;uniform vec4 grain;uniform vec4 drift;uniform sampler2D air;uniform vec4 mist;uniform vec4 place;\n" + HORIZON + LUMA
		// what eyes make out of nothing: a fine grain that keeps turning into another one in place, and faint clouds that drift through it
		+ "float murmur(){vec2 p=(floor(gl_FragCoord.xy/look.z)+0.5)/256.0;float a=texture2D(grains,p+grain.xy).r-0.5;float b=texture2D(grains,p.yx+grain.zw).r-0.5;\n"
		+ "vec2 q=at*vec2(size.x/size.y,1.0);float cloud=texture2D(grains,q*0.55+drift.xy).g+texture2D(grains,q.yx*0.8+drift.zw).g-1.0;\n"
		+ "return max(0.0,0.5+" + LightTuning.NOISE_CLOUDS + "*cloud+" + LightTuning.NOISE_GRAIN + "*mix(a,b,look.w)/sqrt(look.w*look.w+(1.0-look.w)*(1.0-look.w)));}\n"
		+ "float brightness(vec3 c){return max(luma(c),max(c.r,max(c.g,c.b))*0.95);}\n"
		// c: a spot, b: the same blurred, sight: how much is made out, sun: whether it's in daylight
		// All of it grows with one share of darkness that has no edge anywhere. A dark spot of something well lit is not dark, so its surroundings count too
		+ "vec3 seen(vec3 c,vec3 b,vec3 floor0,float sight,float sun){float bright=max(brightness(c),brightness(b));float s=1.0-smoothstep(0.0," + LightTuning.DARK_BELOW + ",bright);\n"
		// in daylight only what gets next to no light, and never so much that a darker spot ends up lighter than its surroundings.
		// Leaves in deep shade keep their colour
		+ "float most=max(c.r,max(c.g,c.b));float w=max(0.0,1.0-bright/" + LightTuning.DARK_BELOW_BY_DAY + ")*(1.0-0.85*smoothstep(0.15,0.6,(most-min(c.r,min(c.g,c.b)))/max(most,0.001))*smoothstep(0.01,0.045,most));\n"
		+ "float all=s*s;vec3 r=mix(c,b,all);r=mix(r,vec3(luma(r)),all*" + LightTuning.COLOUR_LOSS + ")*mix(1.0,mix(" + LightTuning.UNUSED_EYES + ",1.0,sight),s)+floor0*all;\n"
		// the last light of Beta Darkness is seen as it is
		+ "r=max(r,min(c,vec3(least)));\n"
		+ "return mix(r,mix(c,vec3(luma(b)),w)+floor0*w,sun);}\n"
		+ "void main(){vec3 c=texture2D(scene,at).rgb;\n"
		// Realistic Dark: each spot by its own brightness, wherever the player stands. A clear colour, as of water or moonlit land, counts as light.
		// It is judged without the haze in front of it, which then goes back on top: darkness far away is the same as near by.
		// The sky, and what is behind haze, is outside, wherever the player stands. The hand is nearer than HAND_DEPTH
		+ "float deep=0.0;if(eye.y>0.0){float d=texture2D(depths,at).r;float sky=step(0.99999,d);float f=0.0;vec4 wide=outside.z<0.0?vec4(0.0):texture2D(air,at);\n"
		// from a cave, what is empty below the sea is land too far away to be drawn, not the sky. With the sky right above it, it is the haze on the horizon
		+ "bool gone=false;if(sky>0.5&&mist.z>0.0){c*=mix(1.0,min(under.w," + LightTuning.CAVE_FOG + "),mist.z);gone=mist.z>0.5;sky=gone?0.0:sky;}else if(sky>0.5&&under.w<0.999){if(horizon(at,far.x)<0.0){float over=smoothstep(0.03,0.2,wide.a);c*=mix(under.w,1.0,over);sky=over;gone=over<0.5;}}\n"
		+ "vec2 ray=(at*2.0-1.0)*view;float away=0.0;if(d>0.125&&sky<0.5&&!gone)away=0.1*far.x/(far.x+0.05-(d*2.0-1.0)*(far.x-0.05))*sqrt(1.0+dot(ray,ray));\n"
		+ "if(haze.a>0.0&&away>0.0){vec3 most=c/max(haze.rgb,vec3(0.004));f=min(clamp((away-far.y)/(haze.a-far.y),0.0,0.98),min(most.r,min(most.g,most.b)));}\n"
		+ "vec3 thin=haze.rgb*f;vec3 own=max(c-thin,vec3(0.0))/(1.0-f);if(haze.a>0.0)deep=mist.z*(gone?1.0:clamp((away-far.y)/(haze.a-far.y),0.0,1.0));float out0=max(sky,f*(1.0-mist.z));\n"
		// what lies in daylight outside looks the same from a cave: no mist, no darkness. It is outside if the sky is near, be it in view or above the player
		+ "if(outside.y>0.0&&away>0.0)out0=max(out0,(1.0-mist.z)*smoothstep(0.02,0.25,max(wide.a,outside.z))*max(smoothstep(" + LightTuning.OUTSIDE_FROM + "," + LightTuning.OUTSIDE_FULL + ",brightness(own)),smoothstep(" + LightTuning.OUTSIDE_BLOCKS + "," + LightTuning.OUTSIDE_BLOCKS_FULL + ",away)));\n"
		+ "float sight=mix(eye.x,outside.x,out0);float sun=mix(day,outside.y,out0);\n"
		+ "float limit=sun<1.0?" + LightTuning.DARK_BELOW + ":" + LightTuning.DARK_BELOW_BY_DAY + ";bool dark=brightness(own)<limit;bool dim=f>0.0&&brightness(haze.rgb)<limit;\n"
		+ "bool misty=mist.x>0.0&&away>0.0&&sun<1.0;\n"
		+ "if(dark||dim||misty){vec3 floor0=black+murmur()*look.x*(1.0-" + LightTuning.VOID_HIDES_NOISE + "*deep);if(dark){vec2 r=vec2(size.y/size.x,1.0)*look.y;vec2 e=r*0.5;\n"
		+ "vec3 b=c*9.0;if(sky<0.5&&!gone&&brightness(own)<0.26)b=c+texture2D(scene,at+vec2(r.x,0.0)).rgb+texture2D(scene,at-vec2(r.x,0.0)).rgb+texture2D(scene,at+vec2(0.0,r.y)).rgb+texture2D(scene,at-vec2(0.0,r.y)).rgb\n"
		+ "+texture2D(scene,at+e).rgb+texture2D(scene,at-e).rgb+texture2D(scene,at+vec2(e.x,-e.y)).rgb+texture2D(scene,at+vec2(-e.x,e.y)).rgb;\n"
		+ "own=seen(own,max(b/9.0-thin,vec3(0.0))/(1.0-f),floor0,sight,sun);}\n"
		+ "c=mix(own,dim?seen(haze.rgb,haze.rgb,floor0,sight,sun):haze.rgb,f);\n"
		// deep: how much void fog is in front of a spot. It swallows the noise, the mist and the glow of lamps, which would lie on top of it
		// mist has no light of its own, only what hangs in the air around it: none in a black cave, that of a lamp near a lamp. It drifts in
		// patches that stay in their place in the world, halfway to what is behind them, and is gone before land meets the sky. What is well lit stays clear
		+ "if(misty){vec3 way=vec3(ray.x,ray.y*under.y-under.x,under.y+ray.y*under.x);way=vec3(way.z*place.x+way.x*place.y,way.y,way.z*place.y-way.x*place.x)*(min(away,40.0)*0.5/sqrt(1.0+dot(ray,ray))/64.0);\n"
		+ "float patch0=texture2D(grains,place.zw+way.xz+way.y*vec2(0.37,0.61)+drift.xy).g;vec3 glow=wide.rgb;glow*=glow*" + LightTuning.MIST_GLOW + ";\n"
		+ "c=mix(c,seen(glow,glow,floor0,sight,sun),mist.x*(1.0-sun)*(1.0-exp(-away/mist.y))*(1.0-smoothstep(45.0,120.0,away))*(1.0-f)*(1.0-" + LightTuning.VOID_HIDES_MIST + "*deep)*(1.0-smoothstep(0.3,0.75,brightness(c)))*clamp(patch0*2.4-0.5,0.15,1.0));}}}\n"
		+ "if(eye.z>0.0)c=mix(c,1.0-exp(-c*exp2(eye.z)),smoothstep(0.0,0.4,eye.z));\n"
		+ "if(eye.w>0.0)c+=texture2D(halo,at).rgb*8.0*eye.w*(1.0-" + LightTuning.VOID_HIDES_HALO + "*deep);\n"
		+ "gl_FragColor=vec4(min(c,1.0),1.0);}";

	private EyeEffects() {
	}

	private static boolean isOn() {
		Minecraft mc = Minecraft.getMinecraft();
		GameSettings settings = mc.gameSettings;
		if(broken || settings.anaglyph || mc.theWorld == null || !Darkness.isOn(mc.theWorld) || !settings.eyeAdaptation && settings.darkNoise <= 0.0F && settings.darkestColour == 0 && !settings.eerieMist) {
			return false;
		}

		if(!GLContext.getCapabilities().OpenGL30) {
			broken = true;
			return false;
		}

		return mc.theWorld == lastWorld || mc.renderViewEntity != null;
	}

	/** The world was left: it must not stay in memory. The next frame in a world starts afresh. */
	static void forgetWorld() {
		lastWorld = null;
	}

	/** How far eyes have got used to the dark, 0 to 1. The first seconds bring little. */
	static float rods() {
		if(!isOn() || !Minecraft.getMinecraft().gameSettings.eyeAdaptation) {
			return 0.0F;
		}

		float progress = clamp((LightTuning.DARK_START - adapted) / (LightTuning.DARK_START - LightTuning.DARK_FULL), 1.0F);
		return progress * progress * (3.0F - 2.0F * progress);
	}

	/** The light dark sight adds everywhere; drawDarkSight takes it away again further off. Less in the open, under the stars. */
	static float darkSight() {
		return LightTuning.DARK_SIGHT * rods() * (1.0F - LightTuning.DARK_SIGHT_LOST_OUTSIDE * Darkness.open());
	}

	private static float clamp(float value, float most) {
		return Math.max(0.0F, Math.min(most, value));
	}

	private static boolean nightVision() {
		return Minecraft.getMinecraft().thePlayer.isPotionActive(Potion.nightVision);
	}

	/** Draws into sightPicture and returns true if there is something to do. The hand is left as it is. */
	private static boolean drawDarkSight(int scene, float fieldOfView, float far) {
		if(!Minecraft.getMinecraft().gameSettings.eyeAdaptation || nightVision()) {
			return false;
		}

		float floor = darkSight();
		// without dark sight nothing was added that could be taken away
		if(floor < 0.002F) {
			return false;
		}

		// what is there without it stays
		float least = Darkness.least(lastWorld);
		floor += least * (1.0F - floor);

		GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, sightFrame);
		begin();
		GL11.glViewport(0, 0, width, height);
		sources(scene);
		GL20.glUseProgram(sightProgram);
		GL20.glUniform4f(sightSettings, LightTuning.DARK_SIGHT_REACH * (1.0F - 0.35F * Darkness.voidFog(lastWorld, 1.0F)), floor, 0.05F, far);
		GL20.glUniform1f(sightLeast, least / floor);
		float tall = (float)Math.tan(Math.toRadians((double)fieldOfView) / 2.0D);
		GL20.glUniform2f(sightView, tall * (float)width / (float)height, tall);
		cover();
		end();
		return true;
	}

	/** Before the world is drawn. */
	static void start() {
		drawing = isOn() && ready();
		if(drawing) {
			GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, worldFrame);
		}

		// both eyes of a 3D picture are smoothed together
		if(!EntityRenderer.anaglyphEnable || EntityRenderer.anaglyphField == 0) {
			Antialiasing.start(drawing ? worldFrame : 0);
		}
	}

	/** Whether the world is drawn into a picture of our own, whose depth draw will want. */
	static boolean isDrawing() {
		return drawing;
	}

	/** After the hand and before the screens: everything else. */
	static void draw(float fieldOfView, float far, float hazeRed, float hazeGreen, float hazeBlue) {
		if(!drawing) {
			if(!EntityRenderer.anaglyphEnable || EntityRenderer.anaglyphField == 1) {
				Antialiasing.finish(0);
			}

			lastFrame = 0L;
			return;
		}

		drawing = false;
		// before the noise and the mist, which it would smooth away
		int scene = Antialiasing.finish(picture);

		Minecraft mc = Minecraft.getMinecraft();
		long now = System.nanoTime();
		float seconds = lastFrame == 0L ? 0.016F : Math.min((float)(now - lastFrame) / 1.0E9F, 0.1F);
		lastFrame = now;
		if(mc.theWorld != lastWorld) {
			lastWorld = mc.theWorld;
			adapted = aim = seen = -1.0F;
			measured = false;
		}

		boolean sighted = drawDarkSight(scene, fieldOfView, far);
		if(now - lastMeter >= METER_NANOS) {
			lastMeter = now;
			measure(sighted ? sightFrame : worldFrame);
		}

		adapt(seconds);
		boolean adapts = mc.gameSettings.eyeAdaptation;
		boolean sees = nightVision();
		float rods = sees ? 0.0F : rods();
		// only eyes used to real darkness are dazzled, not those that look from the shade of a tree to the sky
		float glare = adapts ? LightTuning.GLARE * clamp(aim - adapted - 0.7F, 1.4F) * clamp((-1.8F - adapted) / 0.8F, 1.0F) : 0.0F;
		float gain = adapts && !sees ? clamp((-2.02F - adapted) * 0.6F, 1.8F) : 0.0F;
		int source = sighted ? sightPicture : scene;
		// begin keeps which buffer is drawn into, and the window has others than our pictures: so it is bound first
		GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, 0);
		begin();
		sources(source);
		boolean halo = gain >= 0.05F;
		float day = Darkness.sunlit(mc.theWorld);
		// not in water or lava, which have a murk of their own
		float deep = Darkness.voidFog(mc.theWorld, 1.0F);
		boolean mist = mc.gameSettings.eerieMist && !sees && day < 1.0F && !mc.renderViewEntity.isInsideOfMaterial(Material.water) && !mc.renderViewEntity.isInsideOfMaterial(Material.lava);
		float tall = (float)Math.tan(Math.toRadians((double)fieldOfView) / 2.0D);
		float wide = tall * (float)width / (float)height;
		float pitch = (float)Math.toRadians((double)mc.renderViewEntity.rotationPitch);
		float overSea = (float)(mc.renderViewEntity.posY - mc.theWorld.getHorizon()) + 3.0F;
		float caveFog = mc.gameSettings.thirdPersonView != 2 ? mc.entityRenderer.caveFog() : 1.0F;
		float dayOutside = Darkness.dayOutside(mc.theWorld);
		// from a cave it also tells what is outside
		boolean around = mist || caveFog < 0.999F || day < 1.0F && dayOutside > 0.0F;
		if(halo || around) {
			GL20.glUseProgram(brightProgram);
			GL20.glUniform2f(brightView, wide, tall);
			GL20.glUniform4f(brightUnder, MathHelper.sin(pitch), MathHelper.cos(pitch), overSea, caveFog);
			GL20.glUniform1f(brightReach, far);
			makeHalo(gain);
		}

		GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, 0);
		GL11.glViewport(0, 0, width, height);

		GL20.glUseProgram(finalProgram);
		// a bright moon helps to make out the land under the open sky as much as eyes used to the dark do
		// and so does the glow of the End
		boolean end = mc.theWorld.provider.dimensionId == 1;
		float moon = LightTuning.MOON_SIGHT * NightSky.moonlight(mc.theWorld, 1.0F);
		float sight = end ? 1.0F : Math.max(rods, moon * Darkness.open());
		GL20.glUniform3f(finalOutside, end ? 1.0F : Math.max(rods, moon), dayOutside, around ? Darkness.open() : -1.0F);
		GL20.glUniform2f(finalView, wide, tall);
		GL20.glUniform4f(finalUnder, MathHelper.sin(pitch), MathHelper.cos(pitch), overSea, caveFog);
		// the fog as it was set up for the land; that of lava and clouds doesn't grow evenly and is left as it is
		boolean fog = SceneState.fogMode == GL11.GL_LINEAR;
		GL20.glUniform4f(finalHaze, hazeRed, hazeGreen, hazeBlue, fog ? SceneState.fogEnd : 0.0F);
		GL20.glUniform3f(finalFar, far, SceneState.fogStart, 0.0F);
		GL20.glUniform4f(finalEye, sight, sees ? 0.0F : 1.0F, glare < 0.01F ? 0.0F : glare, halo ? LightTuning.HALO : 0.0F);
		// two grains take turns, and the second is mirrored, so that one never looks like the other having moved
		long grain = now / GRAIN_NANOS;
		boolean odd = (grain & 1L) != 0L;
		long even = odd ? grain + 1L : grain;
		long uneven = odd ? grain : grain + 1L;
		float passed = (float)(now % GRAIN_NANOS) / (float)GRAIN_NANOS;
		GL20.glUniform4f(finalLook, mc.gameSettings.darkNoise * LightTuning.NOISE, LightTuning.BLUR, (float)Math.max(1, (height + 360) / 1080), odd ? 1.0F - passed : passed);
		GL20.glUniform4f(finalGrain, place(even * 2L), place(even * 2L + 1L), place(uneven * 2L), place(uneven * 2L + 1L));
		// slow enough not to be seen moving; the times are those of whole turns, so nothing jumps
		GL20.glUniform4f(finalDrift, turn(now, 61L), turn(now, 83L), -turn(now, 71L), turn(now, 97L));
		GL20.glUniform2f(finalSize, (float)width, (float)height);
		// Realistic Dark calls dark what is under 0.2. In daylight that would grey out leaves and shade, so only what gets next to no light counts.
		GL20.glUniform1f(finalDay, day);
		GL20.glUniform4f(finalMist, mist ? LightTuning.MIST : 0.0F, LightTuning.MIST_BLOCKS, deep, 0.0F);
		if(mist) {
			// the patches repeat every 64 blocks
			float yaw = (float)Math.toRadians((double)mc.renderViewEntity.rotationYaw);
			GL20.glUniform4f(finalPlace, -MathHelper.sin(yaw), -MathHelper.cos(yaw), part(mc.renderViewEntity.posX), part(mc.renderViewEntity.posZ));
		}

		if(around) {
			GL13.glActiveTexture(GL13.GL_TEXTURE4);
			GL11.glBindTexture(GL11.GL_TEXTURE_2D, soft[0]);
		}

		float[] darkest = DARKEST[mc.gameSettings.darkestColour];
		GL20.glUniform3f(finalBlack, darkest[0] / 255.0F, darkest[1] / 255.0F, darkest[2] / 255.0F);
		GL20.glUniform1f(finalLeast, Darkness.least(mc.theWorld));
		if(halo) {
			GL13.glActiveTexture(GL13.GL_TEXTURE2);
			GL11.glBindTexture(GL11.GL_TEXTURE_2D, textures[0]);
		}

		GL13.glActiveTexture(GL13.GL_TEXTURE3);
		GL11.glBindTexture(GL11.GL_TEXTURE_2D, grainTexture);
		GL13.glActiveTexture(GL13.GL_TEXTURE0);
		GL11.glBindTexture(GL11.GL_TEXTURE_2D, source);
		cover();
		end();
	}

	/** Where in its picture a grain starts: somewhere else each time, so that it never looks as if it moved. */
	private static float place(long step) {
		long mixed = step * -7046029254386353131L;
		mixed = (mixed ^ mixed >>> 32) * -4658895280553007687L;
		return (float)(mixed >>> 40 & (long)(GRAIN_SIZE - 1)) / (float)GRAIN_SIZE;
	}

	private static float part(double place) {
		return (float)(place / 64.0D - Math.floor(place / 64.0D));
	}

	private static float turn(long nanos, long seconds) {
		return (float)((double)(nanos % (seconds * 1000000000L)) / ((double)seconds * 1.0E9D));
	}

	private static void adapt(float seconds) {
		boolean darker = aim < adapted;
		aim += (seen - aim) * (1.0F - (float)Math.exp((double)(-seconds / LightTuning.NOTICE_SECONDS)));
		adapted += (aim - adapted) * (1.0F - (float)Math.exp((double)(-seconds / (darker ? LightTuning.TO_DARK_SECONDS : LightTuning.TO_LIGHT_SECONDS))));
		adapted = Math.max(adapted, LightTuning.DARK_FULL);
	}

	/** Reads the last measurement, which is long finished, and starts the next. */
	private static void measure(int from) {
		GL15.glBindBuffer(GL21.GL_PIXEL_PACK_BUFFER, meterBuffer);
		if(measured) {
			pixel.clear();
			GL15.glGetBufferSubData(GL21.GL_PIXEL_PACK_BUFFER, 0L, pixel);
			float light = (float)((pixel.get(0) & 255) + (pixel.get(1) & 255) + (pixel.get(2) & 255)) / 765.0F;
			seen = (float)(Math.log((double)Math.max(light, 0.004F)) / Math.log(2.0D));
			float most = LightTuning.LAMP_LIGHT * (1.0F - Darkness.sunlit(lastWorld));
			seen = Math.min(seen, most);
		}

		GL11.glPushAttrib(GL11.GL_SCISSOR_BIT | GL11.GL_TEXTURE_BIT);
		GL11.glDisable(GL11.GL_SCISSOR_TEST);
		GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, from);
		GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, meterFrame);
		GL30.glBlitFramebuffer(0, 0, width, height, 0, 0, 64, 64, GL11.GL_COLOR_BUFFER_BIT, GL11.GL_LINEAR);
		GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, 0);
		GL11.glBindTexture(GL11.GL_TEXTURE_2D, meterTexture);
		GL30.glGenerateMipmap(GL11.GL_TEXTURE_2D);
		GL11.glGetTexImage(GL11.GL_TEXTURE_2D, 6, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, 0L);
		GL15.glBindBuffer(GL21.GL_PIXEL_PACK_BUFFER, 0);
		GL11.glPopAttrib();

		measured = true;
	}

	private static void makeHalo(float gain) {
		GL11.glColorMask(true, true, true, true);
		GL20.glUseProgram(brightProgram);
		GL20.glUniform1f(brightGain, (float)Math.pow(2.0D, (double)gain));
		into(0);
		GL20.glUseProgram(downProgram);

		for(int step = 1; step < SIZES.length; ++step) {
			GL20.glUniform2f(downSize, (float)SIZES[step][0], (float)SIZES[step][1]);
			chain(step - 1);
			into(step);
		}

		GL20.glUseProgram(upProgram);

		for(int step = SIZES.length - 2; step >= 0; --step) {
			GL20.glUniform2f(upSize, (float)SIZES[step + 1][0], (float)SIZES[step + 1][1]);
			chain(step + 1);
			into(step);
		}

		GL11.glColorMask(true, true, true, false);
	}

	private static void chain(int step) {
		GL13.glActiveTexture(GL13.GL_TEXTURE4);
		GL11.glBindTexture(GL11.GL_TEXTURE_2D, soft[step]);
		GL13.glActiveTexture(GL13.GL_TEXTURE0);
		GL11.glBindTexture(GL11.GL_TEXTURE_2D, textures[step]);
	}

	private static void into(int step) {
		GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, frames[step]);
		GL11.glViewport(0, 0, SIZES[step][0], SIZES[step][1]);
		cover();
	}

	static void begin() {
		GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT | GL11.GL_VIEWPORT_BIT | GL11.GL_TEXTURE_BIT | GL11.GL_POLYGON_BIT);
		GL13.glActiveTexture(GL13.GL_TEXTURE0);
		GL11.glDisable(GL11.GL_BLEND);
		GL11.glDisable(GL11.GL_ALPHA_TEST);
		GL11.glDisable(GL11.GL_DEPTH_TEST);
		GL11.glDisable(GL11.GL_CULL_FACE);
		GL11.glDisable(GL11.GL_SCISSOR_TEST);
		GL11.glDepthMask(false);
		GL11.glColorMask(true, true, true, false);
	}

	static void end() {
		GL20.glUseProgram(0);
		GL11.glPopAttrib();
	}

	private static void sources(int colours) {
		GL13.glActiveTexture(GL13.GL_TEXTURE1);
		GL11.glBindTexture(GL11.GL_TEXTURE_2D, depth);
		GL13.glActiveTexture(GL13.GL_TEXTURE0);
		GL11.glBindTexture(GL11.GL_TEXTURE_2D, colours);
	}

	static void cover() {
		GL11.glBegin(GL11.GL_TRIANGLES);
		GL11.glVertex2f(-1.0F, -1.0F);
		GL11.glVertex2f(3.0F, -1.0F);
		GL11.glVertex2f(-1.0F, 3.0F);
		GL11.glEnd();
	}

	private static boolean ready() {
		Minecraft mc = Minecraft.getMinecraft();
		if(made && mc.displayWidth == width && mc.displayHeight == height) {
			return true;
		}

		int before = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);

		try {
			if(!made) {
				make();
				made = true;
			} else {
				GL30.glDeleteFramebuffers(worldFrame);
				GL30.glDeleteFramebuffers(sightFrame);
				GL11.glDeleteTextures(picture);
				GL11.glDeleteTextures(sightPicture);
				GL11.glDeleteTextures(depth);
			}

			picture = GL11.glGenTextures();
			sightPicture = GL11.glGenTextures();
			depth = GL11.glGenTextures();
			width = mc.displayWidth;
			height = mc.displayHeight;
			// finer steps than the window has, in as many bytes, so that dark slopes have no bands
			texture(picture, GL11.GL_RGB10_A2, width, height, GL11.GL_RGBA, GL11.GL_LINEAR);
			texture(sightPicture, GL11.GL_RGB10_A2, width, height, GL11.GL_RGBA, GL11.GL_LINEAR);
			texture(depth, GL14.GL_DEPTH_COMPONENT24, width, height, GL11.GL_DEPTH_COMPONENT, GL11.GL_NEAREST);
			sightFrame = frame(sightPicture, 0);
			worldFrame = frame(picture, depth);
		} catch (RuntimeException problem) {
			broken = true;
			mc.getLogAgent().logWarning("Eye adaptation is off: " + problem.getMessage());
		}

		GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, 0);
		GL11.glBindTexture(GL11.GL_TEXTURE_2D, before);
		return !broken;
	}

	private static void make() {
		sightProgram = program(SIGHT);
		sightSettings = GL20.glGetUniformLocation(sightProgram, "settings");
		sightView = GL20.glGetUniformLocation(sightProgram, "view");
		sightLeast = GL20.glGetUniformLocation(sightProgram, "least");
		GL20.glUniform1i(GL20.glGetUniformLocation(sightProgram, "depths"), 1);
		brightProgram = program(BRIGHT);
		brightGain = GL20.glGetUniformLocation(brightProgram, "gain");
		brightView = GL20.glGetUniformLocation(brightProgram, "view");
		brightUnder = GL20.glGetUniformLocation(brightProgram, "under");
		brightReach = GL20.glGetUniformLocation(brightProgram, "reach");
		GL20.glUniform1i(GL20.glGetUniformLocation(brightProgram, "depths"), 1);
		downProgram = program(DOWN);
		downSize = GL20.glGetUniformLocation(downProgram, "size");
		upProgram = program(UP);
		upSize = GL20.glGetUniformLocation(upProgram, "size");
		finalProgram = program(FINAL);
		finalEye = GL20.glGetUniformLocation(finalProgram, "eye");
		finalLook = GL20.glGetUniformLocation(finalProgram, "look");
		finalSize = GL20.glGetUniformLocation(finalProgram, "size");
		finalDay = GL20.glGetUniformLocation(finalProgram, "day");
		finalBlack = GL20.glGetUniformLocation(finalProgram, "black");
		finalLeast = GL20.glGetUniformLocation(finalProgram, "least");
		finalHaze = GL20.glGetUniformLocation(finalProgram, "haze");
		finalFar = GL20.glGetUniformLocation(finalProgram, "far");
		finalView = GL20.glGetUniformLocation(finalProgram, "view");
		finalOutside = GL20.glGetUniformLocation(finalProgram, "outside");
		finalUnder = GL20.glGetUniformLocation(finalProgram, "under");
		GL20.glUniform1i(GL20.glGetUniformLocation(finalProgram, "depths"), 1);
		GL20.glUniform1i(GL20.glGetUniformLocation(finalProgram, "halo"), 2);
		GL20.glUniform1i(GL20.glGetUniformLocation(finalProgram, "grains"), 3);
		finalGrain = GL20.glGetUniformLocation(finalProgram, "grain");
		finalDrift = GL20.glGetUniformLocation(finalProgram, "drift");
		finalMist = GL20.glGetUniformLocation(finalProgram, "mist");
		finalPlace = GL20.glGetUniformLocation(finalProgram, "place");
		GL20.glUniform1i(GL20.glGetUniformLocation(finalProgram, "air"), 4);
		GL20.glUseProgram(downProgram);
		GL20.glUniform1i(GL20.glGetUniformLocation(downProgram, "other"), 4);
		GL20.glUseProgram(upProgram);
		GL20.glUniform1i(GL20.glGetUniformLocation(upProgram, "other"), 4);
		GL20.glUseProgram(0);

		IntBuffer both = BufferUtils.createIntBuffer(2);
		both.put(GL30.GL_COLOR_ATTACHMENT0).put(GL30.GL_COLOR_ATTACHMENT1).flip();

		for(int step = 0; step < SIZES.length; ++step) {
			textures[step] = GL11.glGenTextures();
			texture(textures[step], GL11.GL_RGBA8, SIZES[step][0], SIZES[step][1], GL11.GL_RGBA, GL11.GL_LINEAR);
			soft[step] = GL11.glGenTextures();
			texture(soft[step], GL11.GL_RGBA8, SIZES[step][0], SIZES[step][1], GL11.GL_RGBA, GL11.GL_LINEAR);
			frames[step] = frame(textures[step], 0);
			GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT1, GL11.GL_TEXTURE_2D, soft[step], 0);
			GL20.glDrawBuffers(both);
			if(GL30.glCheckFramebufferStatus(GL30.GL_FRAMEBUFFER) != GL30.GL_FRAMEBUFFER_COMPLETE) {
				throw new RuntimeException("two pictures to draw into at once couldn't be made");
			}
		}

		meterTexture = GL11.glGenTextures();
		texture(meterTexture, GL11.GL_RGBA8, 64, 64, GL11.GL_RGBA, GL11.GL_LINEAR);
		GL30.glGenerateMipmap(GL11.GL_TEXTURE_2D);
		meterFrame = frame(meterTexture, 0);
		makeGrain();
		meterBuffer = GL15.glGenBuffers();
		GL15.glBindBuffer(GL21.GL_PIXEL_PACK_BUFFER, meterBuffer);
		GL15.glBufferData(GL21.GL_PIXEL_PACK_BUFFER, 4L, GL15.GL_STREAM_READ);
		GL15.glBindBuffer(GL21.GL_PIXEL_PACK_BUFFER, 0);
	}

	/** Red: a grain as fine as can be, without clumps. Green: soft clouds. Both go on over the edges without a seam. */
	private static void makeGrain() {
		Random random = new Random(29L);
		int count = GRAIN_SIZE * GRAIN_SIZE;
		float[] rough = new float[count];
		float[] clouds = new float[count];

		for(int index = 0; index < count; ++index) {
			rough[index] = (float)random.nextGaussian();
		}

		for(int cells = 4; cells <= 16; cells *= 2) {
			float[] corners = new float[cells * cells];

			for(int index = 0; index < corners.length; ++index) {
				corners[index] = random.nextFloat() - 0.5F;
			}

			for(int index = 0; index < count; ++index) {
				float x = (float)(index % GRAIN_SIZE * cells) / (float)GRAIN_SIZE;
				float y = (float)(index / GRAIN_SIZE * cells) / (float)GRAIN_SIZE;
				int left = (int)x;
				int top = (int)y;
				float across = NightSky.smooth(0.0F, 1.0F, x - (float)left);
				float down = NightSky.smooth(0.0F, 1.0F, y - (float)top);
				int right = (left + 1) % cells;
				int bottom = (top + 1) % cells * cells;
				float upper = corners[top * cells + left] * (1.0F - across) + corners[top * cells + right] * across;
				float lower = corners[bottom + left] * (1.0F - across) + corners[bottom + right] * across;
				clouds[index] += (upper * (1.0F - down) + lower * down) * 4.0F / (float)cells;
			}
		}

		ByteBuffer pixels = BufferUtils.createByteBuffer(count * 4);

		for(int index = 0; index < count; ++index) {
			int x = index % GRAIN_SIZE;
			int y = index - x;
			int above = (y + count - GRAIN_SIZE) % count;
			int below = (y + GRAIN_SIZE) % count;
			int before = (x + GRAIN_SIZE - 1) % GRAIN_SIZE;
			int after = (x + 1) % GRAIN_SIZE;
			// less what its neighbours have in common: that is what makes clumps
			float around = (rough[y + before] + rough[y + after] + rough[above + x] + rough[below + x]) / 4.0F;
			float fine = (rough[index] - 0.8F * around) / 1.08F;
			pixels.put(level(0.5F + fine * 0.15F)).put(level(0.5F + clouds[index] * 0.6F)).put((byte)0).put((byte)-1);
		}

		pixels.flip();
		grainTexture = GL11.glGenTextures();
		GL11.glBindTexture(GL11.GL_TEXTURE_2D, grainTexture);
		GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
		GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
		GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL11.GL_REPEAT);
		GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL11.GL_REPEAT);
		GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA8, GRAIN_SIZE, GRAIN_SIZE, 0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, pixels);
	}

	private static byte level(float value) {
		return (byte)(int)(clamp(value, 1.0F) * 255.0F + 0.5F);
	}

	static void texture(int texture, int kind, int wide, int tall, int format, int filter) {
		GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
		GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, filter);
		GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, filter);
		GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
		GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
		GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, kind, wide, tall, 0, format, GL11.GL_UNSIGNED_BYTE, (ByteBuffer)null);
	}

	static int frame(int texture, int depthTexture) {
		int frame = GL30.glGenFramebuffers();
		GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, frame);
		GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D, texture, 0);
		if(depthTexture != 0) {
			GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_DEPTH_ATTACHMENT, GL11.GL_TEXTURE_2D, depthTexture, 0);
		}

		if(GL30.glCheckFramebufferStatus(GL30.GL_FRAMEBUFFER) != GL30.GL_FRAMEBUFFER_COMPLETE) {
			throw new RuntimeException("a picture to draw into couldn't be made");
		}

		return frame;
	}

	static int program(String fragment) {
		int made = GL20.glCreateProgram();
		int[] parts = new int[]{shader(GL20.GL_VERTEX_SHADER, VERTEX), shader(GL20.GL_FRAGMENT_SHADER, fragment)};
		GL20.glAttachShader(made, parts[0]);
		GL20.glAttachShader(made, parts[1]);
		GL20.glLinkProgram(made);
		if(GL20.glGetProgrami(made, GL20.GL_LINK_STATUS) == 0) {
			throw new RuntimeException(GL20.glGetProgramInfoLog(made, 2000));
		}

		GL20.glDeleteShader(parts[0]);
		GL20.glDeleteShader(parts[1]);
		GL20.glUseProgram(made);
		GL20.glUniform1i(GL20.glGetUniformLocation(made, "scene"), 0);
		return made;
	}

	private static int shader(int type, String source) {
		int shader = GL20.glCreateShader(type);
		GL20.glShaderSource(shader, source);
		GL20.glCompileShader(shader);
		if(GL20.glGetShaderi(shader, GL20.GL_COMPILE_STATUS) == 0) {
			throw new RuntimeException(GL20.glGetShaderInfoLog(shader, 2000));
		}

		return shader;
	}
}
