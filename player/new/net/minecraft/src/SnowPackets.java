package net.minecraft.src;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.zip.DataFormatException;
import java.util.zip.Deflater;
import java.util.zip.Inflater;

/**
 * Obsidian Edition: tells players about the snow that lies on blocks (SnowCover) and the world's snow settings (SnowRules).
 * The messages go the same way as chunks and changed blocks, so they arrive in the same order. Other versions ignore them.
 */
final class SnowPackets {
	static final String CHANNEL = "OE|Snow";
	private static final int RULES = 0;
	private static final int CHUNK = 1;
	private static final int CHANGES = 2;
	private static final int SECTION = 2048;

	private SnowPackets() {
	}

	private static Packet250CustomPayload packet(ByteArrayOutputStream bytes) {
		Packet250CustomPayload packet = new Packet250CustomPayload(CHANNEL, bytes.toByteArray());
		packet.isChunkDataPacket = true;
		return packet;
	}

	static Packet rules(SnowRules rules) {
		Packet250CustomPayload packet = new Packet250CustomPayload(CHANNEL, new byte[]{(byte)RULES, (byte)(rules.write() >> 8), (byte)rules.write()});
		return packet;
	}

	/** All snow of a chunk, or null if it has none. */
	static Packet chunk(Chunk chunk) {
		int mask = 0;
		byte[] all = null;
		int length = 0;
		ExtendedBlockStorage[] sections = chunk.getBlockStorageArray();
		for(int i = 0; i < sections.length; ++i) {
			if(sections[i] != null && sections[i].snow != null) {
				if(all == null) {
					all = new byte[(sections.length - i) * SECTION];
				}

				System.arraycopy(sections[i].snow.getData(), 0, all, length, SECTION);
				length += SECTION;
				mask |= 1 << i;
			}
		}

		if(mask == 0) {
			return null;
		}

		Deflater deflater = new Deflater(Deflater.BEST_SPEED);
		try {
			deflater.setInput(all, 0, length);
			deflater.finish();
			byte[] packed = new byte[length + 256];
			int size = deflater.deflate(packed);
			ByteArrayOutputStream bytes = new ByteArrayOutputStream(size + 11);
			DataOutputStream out = new DataOutputStream(bytes);
			out.writeByte(CHUNK);
			out.writeInt(chunk.xPosition);
			out.writeInt(chunk.zPosition);
			out.writeShort(mask);
			// more than fits only with every block of the chunk at random; the first sections then have to do
			if(!deflater.finished() || size > 32000) {
				return null;
			}

			out.write(packed, 0, size);
			return packet(bytes);
		} catch (IOException e) {
			return null;
		} finally {
			deflater.end();
		}
	}

	/** The snow at some places of a chunk, each x << 12 | z << 8 | y. */
	static Packet changes(Chunk chunk, short[] places, int count) {
		ByteArrayOutputStream bytes = new ByteArrayOutputStream(count * 3 + 11);
		DataOutputStream out = new DataOutputStream(bytes);
		try {
			out.writeByte(CHANGES);
			out.writeInt(chunk.xPosition);
			out.writeInt(chunk.zPosition);
			out.writeShort(count);
			for(int i = 0; i < count; ++i) {
				out.writeShort(places[i]);
				out.writeByte(chunk.getSnow(places[i] >> 12 & 15, places[i] & 255, places[i] >> 8 & 15));
			}
		} catch (IOException e) {
			return null;
		}

		return packet(bytes);
	}

	/** Sends one place's block again to a player who may have guessed wrong, with its snow (NetServerHandler). */
	static void sendAgain(NetServerHandler to, World world, int x, int y, int z) {
		if(y >= 0 && y < 256 && SnowCover.canCover(world.getBlockId(x, y, z))) {
			to.sendPacket(changes(world.getChunkFromBlockCoords(x, z), new short[]{(short)((x & 15) << 12 | (z & 15) << 8 | y)}, 1));
		}
	}

	/** On the game's side. Nothing in here is trusted: it can come from any server. */
	static void fromServer(WorldClient world, byte[] data) {
		if(world == null || data == null || data.length < 3) {
			return;
		}

		DataInputStream in = new DataInputStream(new ByteArrayInputStream(data));
		try {
			int kind = in.readByte();
			if(kind == RULES) {
				boolean covered = world.snowRules.covers;
				world.snowRules.read(in.readUnsignedShort());
				if(covered != world.snowRules.covers && world.getChunkProvider().getLoadedChunkCount() > 0) {
					Minecraft.getMinecraft().renderGlobal.loadRenderers();
				}

				return;
			}

			int x = in.readInt();
			int z = in.readInt();
			Chunk chunk = world.getChunkFromChunkCoords(x, z);
			if(chunk == null || chunk.isEmpty()) {
				return;
			}

			if(kind == CHUNK) {
				readChunk(world, chunk, in.readUnsignedShort(), data, 11);
			} else if(kind == CHANGES) {
				for(int count = in.readUnsignedShort(); count > 0; --count) {
					int place = in.readShort();
					int layers = in.readByte();
					if(layers >= 0 && layers <= 8) {
						world.setSnowOn(x << 4 | place >> 12 & 15, place & 255, z << 4 | place >> 8 & 15, layers);
					}
				}
			}
		} catch (IOException e) {
			// cut off: what came is used
		}
	}

	private static void readChunk(WorldClient world, Chunk chunk, int mask, byte[] data, int from) {
		byte[] all = new byte[Integer.bitCount(mask) * SECTION];
		Inflater inflater = new Inflater();
		try {
			inflater.setInput(data, from, data.length - from);
			int length = 0;
			while(length < all.length && !inflater.finished()) {
				int got = inflater.inflate(all, length, all.length - length);
				if(got <= 0) {
					return;
				}

				length += got;
			}
		} catch (DataFormatException e) {
			return;
		} finally {
			inflater.end();
		}

		int at = 0;
		ExtendedBlockStorage[] sections = chunk.getBlockStorageArray();
		for(int i = 0; i < 16; ++i) {
			if((mask & 1 << i) != 0) {
				if(sections[i] != null) {
					sections[i].snow = new NibbleArray(java.util.Arrays.copyOfRange(all, at, at + SECTION), 4);
					sections[i].checkSnow();
					world.markBlockRangeForRenderUpdate(chunk.xPosition << 4, i << 4, chunk.zPosition << 4, (chunk.xPosition << 4) + 15, (i << 4) + 15, (chunk.zPosition << 4) + 15);
				}

				at += SECTION;
			}
		}
	}
}
