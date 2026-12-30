package net.minecraft.src;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.Proxy;
import java.net.URL;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.zip.Inflater;
import java.util.zip.InflaterInputStream;
import javax.imageio.ImageIO;
import org.apache.commons.io.FileUtils;
import org.apache.commons.io.IOUtils;

/**
 * Obsidian Edition: uses Mojang's own textures and sounds from other versions of the game, older and newer, without shipping
 * them. After an idea of TX Loader by glowredman (https://github.com/glowredman/TX-Loader), see docs/licences/TX-LOADER.md; none
 * of its code is used.
 *
 * The list in obsidian/version_assets.json names every file, where exactly it is and its fingerprint, all worked out in advance
 * by scripts/version_assets.py. So the game asks Mojang nothing about versions: it downloads each file once, a request for some
 * bytes at a fixed address that is the same for every player, and keeps it. With nothing missing, or an empty list, there is no
 * connection at all. See docs/version-assets.md for how to add files, and docs/privacy.md.
 */
final class VersionAssets {
	/** Mojang's download servers. Nothing else is ever contacted. */
	private static final String[] HOSTS = new String[]{"resources.download.minecraft.net", "piston-data.mojang.com", "launcher.mojang.com"};
	private static final String LIST = "/obsidian/version_assets.json";
	private static final int MOST_BYTES = 32 << 20;
	private static final int TIMEOUT_MS = 15000;
	/** Set once files have arrived that the game has to load. */
	private static volatile boolean arrived;

	private VersionAssets() {
	}

	/** One file. Its name in the game's folder is its fingerprint, so nothing from the list decides where anything is written. */
	private static final class Asset {
		final ResourceLocation name;
		final String address;
		/** Where it is in the file at that address, or -1 if it is all of it. */
		final int from;
		final int packedSize;
		final boolean packed;
		final int size;
		final String hash;
		/** Above the player's resource packs instead of below. */
		final boolean force;
		/** x, y, width and height of the part of a picture that is used, or null. */
		final int[] cut;
		final File file;
		volatile boolean ready;

		Asset(JsonObject entry, File folder) {
			this.name = new ResourceLocation(entry.get("name").getAsString());
			this.address = entry.get("address").getAsString();
			this.size = entry.get("size").getAsInt();
			this.hash = entry.get("sha1").getAsString();
			this.from = entry.has("from") ? entry.get("from").getAsInt() : -1;
			this.packedSize = entry.has("packed") ? entry.get("packed").getAsInt() : this.size;
			this.packed = entry.has("packed");
			this.force = entry.has("force") && entry.get("force").getAsBoolean();
			JsonArray cut = entry.has("cut") ? entry.getAsJsonArray("cut") : null;
			this.cut = cut == null ? null : new int[]{cut.get(0).getAsInt(), cut.get(1).getAsInt(), cut.get(2).getAsInt(), cut.get(3).getAsInt()};
			if(!this.hash.matches("[0-9a-f]{40}") || this.size < 1 || this.size > MOST_BYTES || this.packedSize < 1 || this.packedSize > MOST_BYTES) {
				throw new IllegalArgumentException(this.name.toString());
			}

			this.file = new File(folder, this.hash);
			// whether it is still what it was is checked in the background
			this.ready = this.file.length() == (long)this.size;
		}
	}

	/** Adds what the list has to the game's resource packs. Those a player chooses go in between. */
	static void start(Minecraft mc, List below, List above) {
		try {
			InputStream in = VersionAssets.class.getResourceAsStream(LIST);
			if(in != null) {
				start(new JsonParser().parse(new InputStreamReader(in, "UTF-8")).getAsJsonArray(), new File(mc.x, "version-assets"), mc.getProxy(), mc.getLogAgent(), below, above);
			}
		} catch (Exception e) {
			mc.getLogAgent().logWarning("The list of files from other versions can't be read");
		}
	}

	static void start(JsonArray list, File folder, final Proxy proxy, final ILogAgent log, List below, List above) {
		if(list.size() == 0) {
			return;
		}

		final List<Asset> all = new ArrayList<Asset>();
		Map<ResourceLocation, Asset> normal = new HashMap<ResourceLocation, Asset>();
		Map<ResourceLocation, Asset> forced = new HashMap<ResourceLocation, Asset>();
		for(JsonElement entry : list) {
			Asset asset = new Asset(entry.getAsJsonObject(), folder);
			all.add(asset);
			(asset.force ? forced : normal).put(asset.name, asset);
		}

		if(!normal.isEmpty()) {
			below.add(new Pack(normal));
		}

		if(!forced.isEmpty()) {
			above.add(new Pack(forced));
		}

		Thread thread = new Thread("Files from other versions") {
			public void run() {
				fetch(all, proxy, log);
			}
		};
		thread.setDaemon(true);
		thread.setPriority(Thread.MIN_PRIORITY);
		thread.start();
	}

	/** Once after new files have arrived. Asked every tick. */
	static boolean hasNew() {
		if(!arrived) {
			return false;
		}

		arrived = false;
		return true;
	}

	private static void fetch(List<Asset> all, Proxy proxy, ILogAgent log) {
		Map<String, Boolean> done = new HashMap<String, Boolean>();
		boolean changed = false;
		int missing = 0;
		for(Asset asset : all) {
			Boolean here = done.get(asset.hash);
			if(here == null) {
				here = Boolean.valueOf(isHere(asset) || download(asset, proxy));
				done.put(asset.hash, here);
			}

			changed |= asset.ready != here.booleanValue();
			asset.ready = here.booleanValue();
			missing += asset.ready ? 0 : 1;
		}

		if(missing > 0) {
			// not why: an error message can hold an address
			log.logWarning(missing + " of " + all.size() + " files from other versions could not be downloaded. The game tries again at its next start.");
		}

		if(changed) {
			arrived = true;
		}
	}

	private static boolean isHere(Asset asset) {
		try {
			return asset.file.length() == (long)asset.size && asset.hash.equals(hash(FileUtils.readFileToByteArray(asset.file)));
		} catch (IOException e) {
			return false;
		}
	}

	private static boolean download(Asset asset, Proxy proxy) {
		File part = new File(asset.file.getPath() + ".part");
		try {
			byte[] data = request(asset, proxy);
			if(!asset.hash.equals(hash(data))) {
				return false;
			}

			FileUtils.writeByteArrayToFile(part, data);
			asset.file.delete();
			return part.renameTo(asset.file);
		} catch (IOException e) {
			return false;
		} catch (RuntimeException e) {
			return false;
		}
	}

	/**
	 * A plain request for some bytes at a fixed address. It names no player, account, computer or version of anything: Java's own
	 * headers, which would tell its version, are replaced. Answers can't send it elsewhere and leave nothing behind.
	 */
	private static byte[] request(Asset asset, Proxy proxy) throws IOException {
		URL url = new URL(asset.address);
		boolean known = false;
		for(String host : HOSTS) {
			known |= host.equals(url.getHost());
		}

		if(!known || !"https".equals(url.getProtocol()) || url.getPort() != -1 || url.getUserInfo() != null || url.getQuery() != null) {
			throw new IOException("Not one of Mojang's download addresses");
		}

		HttpURLConnection connection = (HttpURLConnection)url.openConnection(proxy);
		try {
			connection.setInstanceFollowRedirects(false);
			connection.setUseCaches(false);
			connection.setConnectTimeout(TIMEOUT_MS);
			connection.setReadTimeout(TIMEOUT_MS);
			connection.setRequestProperty("User-Agent", "Java");
			connection.setRequestProperty("Accept", "*/*");
			if(asset.from >= 0) {
				connection.setRequestProperty("Range", "bytes=" + asset.from + "-" + (asset.from + asset.packedSize - 1));
			}

			int code = connection.getResponseCode();
			if(code != 200 && (code != 206 || asset.from < 0)) {
				throw new IOException("Answered with code " + code);
			}

			InputStream in = connection.getInputStream();
			if(code == 200 && asset.from > 0) {
				// something in between sent the whole file
				IOUtils.skipFully(in, (long)asset.from);
			}

			byte[] data = new byte[asset.packedSize];
			new DataInputStream(in).readFully(data);
			if(asset.packed) {
				Inflater inflater = new Inflater(true);
				try {
					byte[] whole = new byte[asset.size];
					new DataInputStream(new InflaterInputStream(new ByteArrayInputStream(data), inflater)).readFully(whole);
					data = whole;
				} finally {
					inflater.end();
				}
			}

			return data;
		} finally {
			connection.disconnect();
		}
	}

	private static String hash(byte[] data) {
		try {
			StringBuilder text = new StringBuilder(40);
			for(byte b : MessageDigest.getInstance("SHA-1").digest(data)) {
				text.append(Character.forDigit(b >> 4 & 15, 16)).append(Character.forDigit(b & 15, 16));
			}

			return text.toString();
		} catch (NoSuchAlgorithmException e) {
			throw new IllegalStateException(e);
		}
	}

	/** The files that are there, as a resource pack. */
	private static final class Pack implements ResourcePack {
		private final Map<ResourceLocation, Asset> assets;
		private final Set<String> domains = new HashSet<String>();

		Pack(Map<ResourceLocation, Asset> assets) {
			this.assets = assets;
			for(ResourceLocation name : assets.keySet()) {
				this.domains.add(name.getResourceDomain());
			}
		}

		public boolean resourceExists(ResourceLocation name) {
			Asset asset = this.assets.get(name);
			return asset != null && asset.ready;
		}

		public InputStream getInputStream(ResourceLocation name) throws IOException {
			Asset asset = this.assets.get(name);
			if(asset == null || !asset.ready) {
				throw new FileNotFoundException(name.toString());
			}

			if(asset.cut == null) {
				return new FileInputStream(asset.file);
			}

			BufferedImage sheet = ImageIO.read(asset.file);
			BufferedImage part = new BufferedImage(asset.cut[2], asset.cut[3], BufferedImage.TYPE_INT_ARGB);
			part.setRGB(0, 0, asset.cut[2], asset.cut[3], sheet.getRGB(asset.cut[0], asset.cut[1], asset.cut[2], asset.cut[3], (int[])null, 0, asset.cut[2]), 0, asset.cut[2]);
			ByteArrayOutputStream out = new ByteArrayOutputStream();
			ImageIO.write(part, "png", out);
			return new ByteArrayInputStream(out.toByteArray());
		}

		public Set getResourceDomains() {
			return this.domains;
		}

		public MetadataSection getPackMetadata(MetadataSerializer serializer, String section) {
			return null;
		}

		public BufferedImage getPackImage() {
			return null;
		}

		public String getPackName() {
			return "Files from other versions";
		}
	}
}
