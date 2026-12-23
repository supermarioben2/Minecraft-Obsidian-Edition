package net.minecraft.src;

import org.embeddedt.embeddium.api.util.NormI8;
import org.embeddedt.embeddium.impl.model.quad.ModelQuadView;
import org.embeddedt.embeddium.impl.model.quad.properties.ModelQuadFacing;
import org.embeddedt.embeddium.impl.model.quad.properties.ModelQuadFlags;
import org.embeddedt.embeddium.impl.util.QuadUtil;
import org.embeddedt.embeddium.impl.render.chunk.vertex.format.ChunkVertexEncoder;

/**
 * One quad the Tessellator collected, seen as Celeritas' lighting code expects to see it, relative to its block.
 *
 * Obsidian Edition: ported from Angelica's VertexArrayQuadView (https://github.com/GTNewHorizons/Angelica), licensed under
 * the GNU Lesser General Public License v3.0. See docs/licences/ANGELICA.md.
 */
final class CeleritasQuadView implements ModelQuadView {
	private final ChunkVertexEncoder.Vertex[] vertices;
	private int trueNormal;
	private int blockX;
	private int blockY;
	private int blockZ;
	private ModelQuadFacing lightFace;
	private int flags;

	CeleritasQuadView(ChunkVertexEncoder.Vertex[] var1) {
		this.vertices = var1;
	}

	void setup(int var1, int var2, int var3, int var4) {
		this.trueNormal = var1;
		this.blockX = var2;
		this.blockY = var3;
		this.blockZ = var4;
		this.lightFace = null;
		this.flags = 0;
	}

	public float getX(int var1) {
		return this.vertices[var1].x - (float)this.blockX;
	}

	public float getY(int var1) {
		return this.vertices[var1].y - (float)this.blockY;
	}

	public float getZ(int var1) {
		return this.vertices[var1].z - (float)this.blockZ;
	}

	public int getColor(int var1) {
		return this.vertices[var1].color;
	}

	public float getTexU(int var1) {
		return this.vertices[var1].u;
	}

	public float getTexV(int var1) {
		return this.vertices[var1].v;
	}

	public int getLight(int var1) {
		return this.vertices[var1].light;
	}

	public int getFlags() {
		if(this.flags == 0) {
			this.flags = ModelQuadFlags.getQuadFlags(this, this.getLightFace());
		}

		return this.flags;
	}

	public int getColorIndex() {
		return -1;
	}

	public Object celeritas$getSprite() {
		return null;
	}

	public ModelQuadFacing getLightFace() {
		if(this.lightFace == null) {
			this.lightFace = computeLightFace(this.trueNormal);
		}

		return this.lightFace;
	}

	public ModelQuadFacing getNormalFace() {
		return QuadUtil.findNormalFace(this.trueNormal);
	}

	public int getForgeNormal(int var1) {
		return this.vertices[var1].vanillaNormal;
	}

	public int getComputedFaceNormal() {
		return this.trueNormal;
	}

	ModelQuadFacing getCullFace() {
		return (this.getFlags() & ModelQuadFlags.IS_ALIGNED) == 0 ? ModelQuadFacing.UNASSIGNED : this.getNormalFace();
	}

	private static ModelQuadFacing computeLightFace(int var0) {
		float var1 = NormI8.unpackX(var0);
		float var2 = NormI8.unpackY(var0);
		float var3 = NormI8.unpackZ(var0);
		float var4 = Math.abs(var1);
		float var5 = Math.abs(var2);
		float var6 = Math.abs(var3);
		return var5 >= var4 && var5 >= var6 ? (var2 >= 0.0F ? ModelQuadFacing.POS_Y : ModelQuadFacing.NEG_Y) : (var4 >= var6 ? (var1 >= 0.0F ? ModelQuadFacing.POS_X : ModelQuadFacing.NEG_X) : (var3 >= 0.0F ? ModelQuadFacing.POS_Z : ModelQuadFacing.NEG_Z));
	}
}
