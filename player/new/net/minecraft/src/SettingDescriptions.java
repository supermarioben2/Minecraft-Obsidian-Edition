package net.minecraft.src;

/** Obsidian Edition: what Video Settings tells about a setting when the mouse rests on it (GuiVideoSettings). */
final class SettingDescriptions {
	private static final String ON = "options.on";
	private static final String OFF = "options.off";

	private SettingDescriptions() {
	}

	/** What the setting changes, followed by its values and what each of them means, in pairs. */
	static String[] get(EnumOptions option) {
		switch(option) {
		// the first page
		case RENDER_DISTANCE: return new String[]{"How far you can see. Lower is faster.", "Very Far", "up to 512 blocks, less if the game has little memory. Needs the Celeritas renderer", "options.renderDistance.far", "about 160 blocks", "options.renderDistance.normal", "128 blocks", "options.renderDistance.short", "64 blocks", "options.renderDistance.tiny", "32 blocks"};
		case GUI_SCALE: return new String[]{"The size of menus, text and the hotbar.", "options.guiScale.auto", "as large as fits the window", "options.guiScale.small", "normal pixels", "options.guiScale.normal", "twice as large", "options.guiScale.large", "three times as large"};
		case USE_FULLSCREEN: return new String[]{"Whether the game fills the whole screen. F11 does the same.", ON, "the whole screen", OFF, "a window"};
		case FPS_DISPLAY: return new String[]{"Shows how fast the game runs, in the top left corner.", "Off", "nothing", "Counter", "frames per second", "Graph", "how long each frame took", "Counter + Graph", "both"};
		case GAMMA: return new String[]{"How bright dark places look.", "options.gamma.min", "as dark as they should be", "options.gamma.max", "much easier to see, but less spooky"};
		case SCREEN_GAMMA: return new String[]{"Makes the whole picture lighter or darker, menus too. For screens that are too dark or too bright.", "0%", "the darkest", "Normal", "as it is", "100%", "the lightest, and black turns grey"};
		case ENABLE_VSYNC: return new String[]{"Draws in step with your screen.", ON, "no torn pictures, but no more FPS than your screen shows", OFF, "faster, but the picture can tear"};
		case LOW_LATENCY_VSYNC: return new String[]{"Makes the mouse feel quicker. Needs VSync.", ON, "less delay, but slow frames are easier to notice", OFF, "the original VSync"};
		// Visuals
		case MIPMAPS: return new String[]{"Smaller textures for blocks further away. Close up nothing changes.", OFF, "sharp, but distant land flickers", "Low", "calmer", "High", "the calmest"};
		case ANISOTROPIC: return new String[]{"Anisotropic filtering: keeps the ground sharp where it stretches away from you. Needs Mipmaps.", OFF, "distant ground is a little blurry", "2x", "a little sharper", "4x", "sharper", "8x", "much sharper", "16x", "the sharpest, and hardly slower"};
		case ANTIALIASING: return new String[]{"Smooths jagged edges. Menus stay as they are.", OFF, "hard edges", "FXAA", "fast, but softer", "SMAA", "fast and sharper", "MSAA Low", "slower, and not for leaves", "MSAA Medium", "smoother", "MSAA High", "the slowest"};
		case GRAPHICS: return new String[]{"How detailed the world looks.", "options.graphics.fancy", "see-through leaves, 3D clouds and shadows", "options.graphics.fast", "simpler, but faster"};
		case RENDER_CLOUDS: return new String[]{"Whether clouds drift across the sky.", ON, "clouds, in 3D with Fancy graphics", OFF, "no clouds"};
		case FRAMERATE_LIMIT: return new String[]{"The most frames per second the game may draw. Fewer save power and heat.", "performance.max", "no limit", "performance.balanced", "120 FPS", "performance.powersaver", "35 FPS"};
		case PARTICLES: return new String[]{"How many particles there are, such as smoke, rain splashes and flames.", "options.particles.all", "every particle", "options.particles.decreased", "fewer", "options.particles.minimal", "as few as possible, and faster"};
		case VIEW_BOBBING: return new String[]{"Whether the view sways while you walk.", ON, "sways with your steps", OFF, "stays steady"};
		case VERTICAL_BOBBING: return new String[]{"Whether the view tips when you jump and fall. Needs View Bobbing.", ON, "tips up and down, as in old versions", OFF, "stays level"};
		case COLLISION_BOBBING: return new String[]{"Whether the view shifts while you walk without getting anywhere, such as sneaking at an edge. Needs View Bobbing.", ON, "shifts anyway, as in the original", OFF, "stays steady"};
		case ARM_SWAY: return new String[]{"Whether your hand lags behind when you look around.", ON, "lags a little, as in the original", OFF, "stays in place, as in old versions"};
		case OLD_TOOLTIPS: return new String[]{"The box behind item names and notes like this one.", ON, "plain and see-through, as in Beta", OFF, "dark with a purple border"};
		case OLD_ITEMS: return new String[]{"How dropped items look. Blocks and items in frames stay as they are.", ON, "flat pictures that always face you, as in old versions", OFF, "thick, and they spin"};
		case OLD_REEQUIP: return new String[]{"Whether your hand dips when the tool you hold wears down, such as while mining with Unbreaking.", ON, "only dips when you switch items, as in old versions", OFF, "sometimes dips in the middle of a swing, as in the original"};
		case COMMAND_SUGGESTIONS: return new String[]{"A list of what can come next while a command is typed. Tab takes a word, the arrow keys choose, Esc closes it.", ON, "shown for texts that begin with /", OFF, "Tab completes words as in the original"};
		case TOOL_BREAKING: return new String[]{"The sound and the splinters when a tool or armour wears out.", ON, "as in the original", OFF, "it is gone without a sound, as in old versions, so watch its durability bar"};
		case SHOW_VERSION: return new String[]{"Shows the version of the game in the top left corner, as Alpha and Beta did. Hidden while F3 is open.", ON, "shown", OFF, "hidden"};
		case ZOOM: return new String[]{"Whether the zoom key works. Hold it to look closer, and turn the mouse wheel to zoom further.", ON, "the key zooms", OFF, "the key does nothing"};
		case ZOOM_SMOOTH: return new String[]{"How the view moves when you zoom.", ON, "glides in and out", OFF, "jumps at once"};
		case ZOOM_CAMERA: return new String[]{"How the view follows your mouse while you zoom.", "Smooth", "glides like a film camera", "Normal", "follows at once"};
		case USE_SERVER_TEXTURES: return new String[]{"Whether servers may offer you their own resource pack.", ON, "you are asked if a server has one", OFF, "you keep your own look"};
		case ANAGLYPH: return new String[]{"A 3D picture for red and cyan glasses.", ON, "3D, but without eye adaptation, noise and mist", OFF, "the normal picture"};
		// Environment
		case CLOUD_HEIGHT: return new String[]{"How high the clouds are, in blocks. The sea is at 63.", "64", "right above the sea", "128", "the original height", "320", "high above the highest mountains"};
		case SNOW_COVERS: return new String[]{"Snow also lies on grass, flowers, fences, walls, gates, slabs and stairs. In a friend's world their snow settings count.", ON, "snow lies on them, as far as it has fallen", OFF, "only full blocks and leaves carry snow; the rest waits until this is on again"};
		case SNOW_UNDER_TREES: return new String[]{"Where snow gets to below trees, in new land and while it snows.", OFF, "nowhere, as in the original", "Ground", "on the ground under them", "All", "on the lower leaves as well"};
		case SNOW_PILING: return new String[]{"When snow that falls makes the snow on the ground deeper.", OFF, "never, as in the original", "Storms", "in thunderstorms", "Always", "whenever it snows"};
		case SNOW_DEPTH: return new String[]{"How deep falling snow can get. You can still pile up more by hand.", "1 Layer", "thin, as in the original", "6 Layers", "normal", "8 Layers", "a full block"};
		case SNOW_MELTING: return new String[]{"What makes snow melt, one layer at a time.", "Never", "nothing", "By Light", "torches and other lights, as in the original", "Slowly", "also deep snow under the open sky, down to one layer", "Warm Biomes", "also all snow and ice where it is too warm for snow"};
		case SNOW_FALLS: return new String[]{"Whether snow falls down when the block under it goes.", ON, "falls like sand, piles up on other snow and freezes water", OFF, "breaks, as in the original"};
		case SOFT_SNOW: return new String[]{"How deep snow feels under your feet.", ON, "you sink in, walk slower and climb out easily, and falls hurt less", OFF, "nearly as firm as other blocks, as in the original"};
		case HANDY_SNOW: return new String[]{"Easier ways to use snow.", ON, "plants, fences and other blocks go straight into it; use a shovel, or sneak with an empty hand, to take a snowball", OFF, "as in the original"};
		case LEAF_SNOWFLAKES: return new String[]{"Snowflakes that now and then drift down from snowy leaves near you.", ON, "a few snowflakes", OFF, "none"};
		case BETA_GRASS: return new String[]{"The colour of grass, leaves and vines, in your hand too.", OFF, "the paler colours of 1.6.4, different in each biome", "Beta", "bright, rich greens, a little different in each biome; deserts stay brown", "Alpha", "one bright green everywhere, before there were biome colours"};
		// Smooth Scrolling
		case SCROLL_MENUS: return new String[]{"How long lists take to glide when you turn the wheel: settings, worlds, servers, blocks and more. Higher is slower and softer.", OFF, "they jump at once, as in the original", "200 ms", "quick and smooth", "600 ms", "the slowest"};
		case SCROLL_CREATIVE: return new String[]{"How long the items in the Creative inventory take to glide. Higher is slower and softer.", OFF, "whole rows jump at once, as in the original", "200 ms", "quick and smooth", "600 ms", "the slowest"};
		case SCROLL_CHAT: return new String[]{"How long the chat takes to glide when you scroll or a new message comes in. Higher is slower and softer.", OFF, "lines jump at once, as in the original", "200 ms", "quick and smooth", "600 ms", "the slowest"};
		case SCROLL_HOTBAR: return new String[]{"How long the frame takes to slide to another slot. You hold the new item at once either way. Higher is slower and softer.", OFF, "it jumps at once, as in the original", "100 ms", "very quick", "600 ms", "the slowest"};
		case HOTBAR_WRAP: return new String[]{"How the frame gets from the last slot to the first with the wheel, and back. Needs Hotbar Scroll.", ON, "out at one end and in at the other", OFF, "back across the whole hotbar"};
		// Swing Speeds
		case SWING_ALL: return new String[]{"One speed instead of all others. Higher is slower. If quick movement bothers you, try 10 or more.", "Not Set", "every kind has its own speed", "8", "as in Alpha and Beta", OFF, "no swing at all"};
		case SWING_SWORD: return new String[]{"How your arm swings with a sword. Higher is slower.", "8", "as in Alpha and Beta", "6", "the original 1.6.4", OFF, "no swing at all"};
		case SWING_TOOL: return new String[]{"How your arm swings with pickaxes, axes, shovels and hoes. Higher is slower.", "8", "as in Alpha and Beta", "6", "the original 1.6.4", OFF, "no swing at all"};
		case SWING_BLOCK: return new String[]{"How your arm swings with blocks and other things you place. Higher is slower.", "8", "as in Alpha and Beta", "6", "the original 1.6.4", OFF, "no swing at all"};
		case SWING_OTHER: return new String[]{"How your arm swings with everything else, and with an empty hand. Higher is slower.", "8", "as in Alpha and Beta", "6", "the original 1.6.4", OFF, "no swing at all"};
		case SWING_HASTE: return new String[]{"The speed while you have Haste, such as from a beacon. Higher is slower.", "Not Set", "faster with each level", "8", "as in Alpha and Beta", OFF, "no swing at all"};
		case SWING_FATIGUE: return new String[]{"The speed while you have Mining Fatigue. Higher is slower.", "Not Set", "slower with each level", "8", "as in Alpha and Beta", OFF, "no swing at all"};
		// Lighting
		case AMBIENT_OCCLUSION: return new String[]{"Soft shadows in corners and where blocks meet.", "options.ao.off", "each side of a block has one shade", "options.ao.min", "soft shadows, simpler on slabs and stairs", "options.ao.max", "soft shadows on every block"};
		case DYNAMIC_LIGHTS: return new String[]{"Torches light up the land while you hold them, and so do burning mobs. This is how often that light moves along.", "options.off", "no such light", "Fastest", "twice a second", "Fast", "4 times a second", "Fancy", "20 times a second", "Realtime", "at once, but the slowest"};
		case CELERITAS_LIGHTING: return new String[]{"How Smooth Lighting is worked out for the land.", "Celeritas", "finer and more even shading", "Vanilla", "the original shading"};
		case COLOURED_LIGHT: return new String[]{"Lights shine in their own colour, such as orange lava and purple portals.", ON, "coloured light", OFF, "the original light"};
		case COLOUR_STRENGTH: return new String[]{"How strong the colours of light are.", "0%", "white light", "100%", "normal", "200%", "the strongest"};
		case NIGHT_SKY: return new String[]{"The moon, the stars and the Milky Way.", ON, "a moon that moves with its phases, and coloured stars", OFF, "the original sky"};
		case REALISTIC_DARKNESS: return new String[]{"Makes places without light really dark. The settings below belong to it.", ON, "dark caves, and nights that follow the moon", OFF, "the original darkness"};
		case EYE_ADAPTATION: return new String[]{"Whether your eyes slowly get used to the dark.", ON, "you make out what is near after a while", OFF, "the dark stays dark"};
		case EERIE_MIST: return new String[]{"A mist that hangs in dark places.", ON, "drifts through nights and caves", OFF, "clear air"};
		case NIGHT_BRIGHTNESS: return new String[]{"How light the land is on a night without a moon.", "options.off", "pitch black", "100%", "easy to see"};
		case CAVE_BRIGHTNESS: return new String[]{"How light caves are without any lamp.", "options.off", "pitch black", "100%", "you can make out the walls"};
		case BETA_DARKNESS: return new String[]{"Complete darkness as in Alpha and Beta. It adds to the settings around it.", ON, "nearly black, but every block keeps a trace of its own colour", OFF, "only the light the other settings add"};
		case DARKEST_COLOUR: return new String[]{"What complete darkness looks like.", "Black", "plain black", "Eigengrau", "the dark grey you see with your eyes closed", "End Void", "the dark purple of the End's sky"};
		case DARK_NOISE: return new String[]{"A fine grain in the dark, as eyes see it.", "options.off", "no grain", "100%", "the strongest grain"};
		case DARK_NETHER: return new String[]{"Whether Realistic Darkness works in the Nether.", ON, "dark away from lava and fire", OFF, "as light as in the original"};
		case DARK_END: return new String[]{"Whether Realistic Darkness works in the End.", ON, "darker, with a faint glow", OFF, "as light as in the original"};
		case MURKY_WATER: return new String[]{"How far you can see under water.", ON, "less far where it is deep and dark", OFF, "as far as in the original"};
		// Optimisation
		case CELERITAS: return new String[]{"What draws the land.", "Celeritas", "much faster, from the mod Angelica", "Vanilla", "the original way"};
		case CHUNK_THREADS: return new String[]{"Where new land is prepared. Needs the Celeritas renderer.", ON, "in the background, so the game doesn't stutter", OFF, "in between frames"};
		case CAVE_CULLING: return new String[]{"Caves hidden behind the ground. Needs the Celeritas renderer.", ON, "are left out, which is faster", OFF, "are drawn anyway"};
		case ENTITY_CULLING: return new String[]{"Mobs and items hidden behind the ground. Needs the Celeritas renderer.", ON, "are left out, which is faster", OFF, "are drawn anyway"};
		case FPS_REDUCER: return new String[]{"Saves power while you don't play.", ON, "slows down in the background, or after 5 minutes without input", OFF, "always runs at full speed"};
		case ANIMATIONS: return new String[]{"Which moving textures are kept going, such as water, lava and fire.", "Visible Only", "those you can see, which is faster", "All", "all of them"};
		case ITEM_LIMIT: return new String[]{"How many dropped items are drawn at once. With more, the furthest are left out.", "64", "the fastest", "Unlimited", "every item"};
		case SPAWNER_MOBS: return new String[]{"From how far away you see the mob that spins inside a monster spawner.", "options.off", "never", "64 Blocks", "the furthest"};
		case CACHED_CLOUDS: return new String[]{"Keeps the clouds on the graphics card. They look the same.", ON, "faster", OFF, "sent again for every frame"};
		case CACHED_ITEMS: return new String[]{"Keeps the shapes of items on the graphics card. They look the same.", ON, "faster", OFF, "made again for every frame"};
		case BATCHED_TEXT: return new String[]{"Draws the letters of a text together. It looks the same.", ON, "faster", OFF, "one letter at a time"};
		case ADVANCED_OPENGL: return new String[]{"Lets the graphics card find land you can't see. Only the Vanilla renderer uses it.", ON, "can be faster or slower, depending on your computer", OFF, "draws all land in front of you"};
		// Debugging Settings
		case HUD_HIDES_DARKNESS: return new String[]{"What F1 hides besides the hotbar and the hand.", ON, "the dark edges of the view too, as in the original", OFF, "keeps the dark edges"};
		default: return null;
		}
	}
}
