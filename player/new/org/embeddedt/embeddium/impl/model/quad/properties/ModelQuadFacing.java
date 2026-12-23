package org.embeddedt.embeddium.impl.model.quad.properties;

import org.embeddedt.embeddium.api.util.NormI8;

import java.util.Arrays;

public enum ModelQuadFacing {
    POS_X(1, 0, 0, Axis.X),
    POS_Y(0, 1, 0, Axis.Y),
    POS_Z(0, 0, 1, Axis.Z),
    NEG_X(-1, 0, 0, Axis.X),
    NEG_Y(0, -1, 0, Axis.Y),
    NEG_Z(0, 0, -1, Axis.Z),
    UNASSIGNED(0, 0, 0, null);

    public static final ModelQuadFacing[] VALUES = ModelQuadFacing.values();
    public static final ModelQuadFacing[] DIRECTIONS = Arrays.stream(VALUES).filter(facing -> facing != UNASSIGNED).toArray(ModelQuadFacing[]::new);
    public static final Axis[] AXES = ModelQuadFacing.Axis.values();

    public static final int COUNT = VALUES.length;

    public static final int NONE = 0;
    public static final int ALL = (1 << COUNT) - 1;

    private final int packedNormal;

    private final int stepX, stepY, stepZ;

    private final Axis axis;

    ModelQuadFacing(int stepX, int stepY, int stepZ, Axis axis) {
        this.stepX = stepX;
        this.stepY = stepY;
        this.stepZ = stepZ;
        this.axis = axis;
        this.packedNormal = NormI8.pack(stepX, stepY, stepZ);
    }

    public ModelQuadFacing getOpposite() {
        switch (this) {
            case POS_Y:
                return NEG_Y;
            case NEG_Y:
                return POS_Y;
            case POS_X:
                return NEG_X;
            case NEG_X:
                return POS_X;
            case POS_Z:
                return NEG_Z;
            case NEG_Z:
                return POS_Z;
            default:
                return UNASSIGNED;
        }
    }

    public boolean isDirection() {
        return this != UNASSIGNED;
    }

    public enum Axis {
        X,
        Y,
        Z;

        public ModelQuadFacing getFacing(boolean positive) {
            switch (this) {
                case X:
                    return positive ? POS_X : NEG_X;
                case Y:
                    return positive ? POS_Y : NEG_Y;
                case Z:
                    return positive ? POS_Z : NEG_Z;
                default:
                    throw new IllegalStateException("Unexpected value: " + this);
            }
        }
    };

    // Obsidian Edition: written out from Lombok's @Getter/@Setter.
    public int getPackedNormal() {
        return this.packedNormal;
    }

    public int getStepX() {
        return this.stepX;
    }

    public int getStepY() {
        return this.stepY;
    }

    public int getStepZ() {
        return this.stepZ;
    }

    public Axis getAxis() {
        return this.axis;
    }
}
