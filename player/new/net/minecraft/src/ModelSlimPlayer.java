package net.minecraft.src;

/**
 * The player model with 3 pixel wide arms, for skins made for them ("slim", like Alex). They leave the fourth
 * column of the arms empty, which the wide arms of 1.6.4 showed as black stripes.
 * Behaviour modelled on Minecraft Silver Edition (MIT), written separately.
 */
public class ModelSlimPlayer extends ModelBiped {
	public ModelSlimPlayer() {
		super(0.0F);
		this.bipedRightArm = this.slimArm(this.bipedRightArm, -2.0F);
		this.bipedLeftArm = this.slimArm(this.bipedLeftArm, -1.0F);
	}

	/** An arm in the place of the wide one, with its shoulder against the body in the same way. */
	private ModelRenderer slimArm(ModelRenderer var1, float var2) {
		ModelRenderer var3 = new ModelRenderer(this, 40, 16);
		var3.mirror = var1.mirror;
		var3.addBox(var2, -2.0F, -2.0F, 3, 12, 4, 0.0F);
		var3.setRotationPoint(var1.rotationPointX, var1.rotationPointY, var1.rotationPointZ);
		// arrows stick in a random part from this list, so the wide arm must not stay in it
		this.r.remove(var3);
		this.r.set(this.r.indexOf(var1), var3);
		return var3;
	}
}
