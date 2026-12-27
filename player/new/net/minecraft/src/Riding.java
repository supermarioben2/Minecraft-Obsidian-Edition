package net.minecraft.src;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

/**
 * Riding in multiplayer without the delay.
 *
 * The server used to move what a player rides, so every turn or step showed only after the keys had gone to the server
 * and the move had come back, plus three ticks of gliding there. A boat was moved on both sides, and the two drifted
 * apart. Now the rider's own game moves a saddled horse, a boat or a steered pig, with the very code the server used, and
 * tells the server each tick where it is. The server checks that move much as it checks a player's own walking, and
 * puts the mount back where it was when the move can't be right. What pushes the mount on the server (mobs, other
 * boats) is passed on to the rider.
 *
 * Both sides need this. The server says that it has it with an empty message when a player joins; games and servers
 * without it never answer, and everything works between them as it always did. Single player is in step with its server
 * already (SinglePlayerTicks) and isn't touched, but a world opened to LAN uses this.
 *
 * Minecarts stay with the server, since a detector rail may switch the track right in front of one. A ridden minecart is
 * sent every tick instead of every third, so that the rider's game can follow it more closely.
 *
 * Obsidian Edition: adapted from Minecraft Silver Edition's McplusRide (MIT licence, see docs/licences/SILVER.md).
 */
final class Riding {
	static final String CHANNEL = "OBSIDIAN|Ride";
	/** For comparisons: the old way, on whichever side this is set. */
	private static final boolean OFF = Boolean.getBoolean("obsidian.vanillaRiding");
	/** The rider's word counts for this many ticks. After that, the server moves the mount itself again. */
	private static final int TRUSTED_TICKS = 20;
	private static final int TICKS_BETWEEN_REFUSALS = 10;
	private static final double FARTHEST_MOVE_SQ = 100.0D;
	private static final int PLACE_BYTES = 34;
	private static final int PUSH_BYTES = 16;
	/** Game: the connection whose server takes the rider's word. */
	private static NetClientHandler serverWithRiding;
	/** For tests: moves the server refused, and pushes it passed on. */
	static volatile int refused;
	static volatile int pushed;

	/** Server: what it knows about a mount that its rider moves. */
	static final class Reins {
		/** The mount's age at the rider's last move, and at the last refusal sent. */
		private int lastMove;
		private int lastRefusal = -TICKS_BETWEEN_REFUSALS;
		/** Right now the rider's move is being made: only blocks can stop it, and falling is worked out after it. */
		boolean moving;
		/** It was hit: its new speed goes to everybody, the rider too, so it isn't sent as a push as well. */
		private boolean hit;
		/** The speed the rider gave it. Anything on top of this came from something that pushed it. */
		private double motionX;
		private double motionY;
		private double motionZ;
	}

	private Riding() {
	}

	/** Whether a rider decides where this goes. Both sides must come to the same answer, or neither would move it. */
	private static boolean isSteered(Entity var0) {
		return !var0.isDead && (var0 instanceof EntityBoat || var0 instanceof EntityHorse && ((EntityHorse)var0).isHorseSaddled() || var0 instanceof EntityPig && ((EntityPig)var0).isSteeredByRider());
	}

	/** Game: this server takes the rider's word (and isn't the one of a single player world, which is in step already). */
	static boolean serverHasRiding() {
		EntityClientPlayerMP var0 = Minecraft.getMinecraft().thePlayer;
		return !OFF && serverWithRiding != null && var0 != null && var0.sendQueue == serverWithRiding && !SinglePlayerTicks.inStep();
	}

	/** Game: the player here rides this and moves it, so what the server says about its place is old news. */
	static boolean isMovedHere(Entity var0) {
		return var0 != null && var0.riddenByEntity instanceof EntityClientPlayerMP && var0.worldObj.isRemote && serverHasRiding() && isSteered(var0);
	}

	/** Server: a minecart with a player in it is sent every tick. */
	static boolean isSentEveryTick(Entity var0) {
		return !OFF && var0 instanceof EntityMinecart && var0.riddenByEntity instanceof EntityPlayer;
	}

	/** Server: tells a player who joins that it takes the rider's word. */
	static void playerJoined(EntityPlayerMP var0) {
		if(!OFF) {
			var0.playerNetServerHandler.sendPacket(new Packet250CustomPayload(CHANNEL, new byte[0]));
		}
	}

	/** Game, every tick while riding: tells the server where the mount is. */
	static void sendPlace(EntityClientPlayerMP var0) {
		if(isMovedHere(var0.ridingEntity)) {
			var0.sendQueue.addToSendQueue(placeOf(var0.ridingEntity));
		}
	}

	private static Packet250CustomPayload placeOf(Entity var0) {
		ByteArrayOutputStream var1 = new ByteArrayOutputStream(PLACE_BYTES);
		DataOutputStream var2 = new DataOutputStream(var1);

		try {
			var2.writeInt(var0.entityId);
			var2.writeDouble(var0.posX);
			var2.writeDouble(var0.posY);
			var2.writeDouble(var0.posZ);
			var2.writeFloat(var0.rotationYaw);
			var2.writeBoolean(var0.onGround);
			var2.writeBoolean(var0 instanceof EntityBoat && ((EntityBoat)var0).crashedHere);
		} catch (IOException var4) {
			throw new IllegalStateException(var4);
		}

		return new Packet250CustomPayload(CHANNEL, var1.toByteArray());
	}

	private static Packet250CustomPayload pushOf(Entity var0, double var1, double var3, double var5) {
		ByteArrayOutputStream var7 = new ByteArrayOutputStream(PUSH_BYTES);
		DataOutputStream var8 = new DataOutputStream(var7);

		try {
			var8.writeInt(var0.entityId);
			var8.writeFloat((float)var1);
			var8.writeFloat((float)var3);
			var8.writeFloat((float)var5);
		} catch (IOException var10) {
			throw new IllegalStateException(var10);
		}

		return new Packet250CustomPayload(CHANNEL, var7.toByteArray());
	}

	/** Game: the server has this too, or something pushed the mount, or a move was refused and the mount is back where it was. */
	static void fromServer(NetClientHandler var0, byte[] var1) {
		if(var1 == null || var1.length == 0) {
			serverWithRiding = var0;
		} else if(var1.length == PUSH_BYTES || var1.length == PLACE_BYTES) {
			EntityClientPlayerMP var2 = Minecraft.getMinecraft().thePlayer;
			Entity var3 = var2 == null ? null : var2.ridingEntity;
			DataInputStream var4 = new DataInputStream(new ByteArrayInputStream(var1));

			try {
				if(isMovedHere(var3) && var4.readInt() == var3.entityId) {
					if(var1.length == PUSH_BYTES) {
						var3.addVelocity((double)var4.readFloat(), (double)var4.readFloat(), (double)var4.readFloat());
					} else {
						var3.setPosition(var4.readDouble(), var4.readDouble(), var4.readDouble());
						var3.motionX = var3.motionY = var3.motionZ = 0.0D;
					}
				}
			} catch (IOException var6) {
				// Can't happen: the length was checked.
			}
		}
	}

	/** Server: the rider's game moved the mount. */
	static void fromRider(EntityPlayerMP var0, byte[] var1) {
		Entity var2 = var0.ridingEntity;
		if(OFF || var2 == null || var1 == null || var1.length != PLACE_BYTES || var2.riddenByEntity != var0 || !isSteered(var2) || var2 instanceof EntityLivingBase && ((EntityLivingBase)var2).getHealth() <= 0.0F) {
			return;
		}

		DataInputStream var3 = new DataInputStream(new ByteArrayInputStream(var1));
		double var4;
		double var6;
		double var8;
		float var10;
		boolean var11;
		boolean var12;

		try {
			if(var3.readInt() != var2.entityId) {
				return;
			}

			var4 = var3.readDouble();
			var6 = var3.readDouble();
			var8 = var3.readDouble();
			var10 = var3.readFloat();
			var11 = var3.readBoolean();
			var12 = var3.readBoolean();
		} catch (IOException var32) {
			return;
		}

		Reins var13 = var2.reins;
		if(var13 == null) {
			var13 = var2.reins = new Reins();
		}

		double var14 = var2.posX;
		double var16 = var2.posY;
		double var18 = var2.posZ;
		double var20 = var4 - var14;
		double var22 = var6 - var16;
		double var24 = var8 - var18;
		// Also false for something that isn't a number.
		boolean var26 = var20 * var20 + var22 * var22 + var24 * var24 < FARTHEST_MOVE_SQ;
		if(var26) {
			var26 = canMove(var2, var13, var20, var22, var24, var4, var6, var8);
		}

		var13.lastMove = var2.ticksExisted;
		if(var26) {
			var2.setPosition(var4, var6, var8);
			var2.onGround = var11;
			var2.updateFallState(var22, var11);
		} else {
			var2.setPosition(var14, var16, var18);
			++refused;
			if(var2.ticksExisted - var13.lastRefusal >= TICKS_BETWEEN_REFUSALS || var2.ticksExisted < var13.lastRefusal) {
				var13.lastRefusal = var2.ticksExisted;
				var0.playerNetServerHandler.sendPacket(placeOf(var2));
			}
		}

		if(var2 instanceof EntityBoat) {
			if(var26) {
				// Its speed makes the splashes others see, and it drifts on with it when the rider gets off.
				var2.motionX += var20 - var13.motionX;
				var2.motionY += var22 - var13.motionY;
				var2.motionZ += var24 - var13.motionZ;
				var13.motionX = var20;
				var13.motionY = var22;
				var13.motionZ = var24;
			}

			if(!Float.isNaN(var10) && !Float.isInfinite(var10)) {
				var2.setRotation(var10, 0.0F);
			}

			if(var12 && var26) {
				((EntityBoat)var2).crash();
			}
		}

		var2.updateRiderPosition();
	}

	/** Server: makes the move here, and says whether blocks stopped it short of where the rider's game had it. */
	private static boolean canMove(Entity var0, Reins var1, double var2, double var4, double var6, double var8, double var10, double var12) {
		double var14 = var0.motionX;
		double var16 = var0.motionY;
		double var18 = var0.motionZ;
		if(var0 instanceof EntityHorse) {
			var0.stepHeight = 1.0F;
		}

		var1.moving = true;

		try {
			var0.moveEntity(var2, var4, var6);
		} finally {
			var1.moving = false;
		}

		// Touching a wall would have taken away a push that hasn't been passed on yet.
		var0.motionX = var14;
		var0.motionY = var16;
		var0.motionZ = var18;
		double var20 = var8 - var0.posX;
		double var22 = var12 - var0.posZ;
		return var20 * var20 + var22 * var22 < 0.0625D && Math.abs(var10 - var0.posY) < 0.5D;
	}

	/** Server: the rider's game moves this, so the server doesn't. */
	static boolean isMovedByRider(Entity var0) {
		Reins var1 = var0.reins;
		if(var1 != null && !var0.worldObj.isRemote) {
			int var2 = var0.ticksExisted - var1.lastMove;
			return var2 >= 0 && var2 < TRUSTED_TICKS && var0.riddenByEntity instanceof EntityPlayerMP && isSteered(var0);
		} else {
			return false;
		}
	}

	/** Server, instead of moving it: passes on to the rider what has pushed it since the last tick. */
	static void passOnPushes(Entity var0) {
		Reins var1 = var0.reins;
		if(var0.velocityChanged && var0 instanceof EntityLivingBase) {
			var1.hit = true;
			return;
		}

		double var2 = var0.motionX - var1.motionX;
		double var4 = var0.motionY - var1.motionY;
		double var6 = var0.motionZ - var1.motionZ;
		if(!var1.hit && var2 * var2 + var4 * var4 + var6 * var6 > 1.0E-8D) {
			++pushed;
			((EntityPlayerMP)var0.riddenByEntity).playerNetServerHandler.sendPacket(pushOf(var0, var2, var4, var6));
		}

		var1.hit = false;
		var0.motionX = var1.motionX;
		var0.motionY = var1.motionY;
		var0.motionZ = var1.motionZ;
	}
}
