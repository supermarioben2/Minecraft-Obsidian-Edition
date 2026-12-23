package org.embeddedt.embeddium.impl.render.chunk.terrain.material.parameters;



public enum AlphaCutoffParameter {
    ZERO(0.0f),
    ONE_TENTH(0.1f),
    HALF(0.5f),
    ONE(1.0f);

    private final float cutoff;

    public static AlphaCutoffParameter valueOf(float val) {
        for (AlphaCutoffParameter param : AlphaCutoffParameter.values()) {
            if (Math.abs(param.cutoff() - val) < 0.001f) {
                return param;
            }
        }
        throw new IllegalArgumentException();
    }

    // Obsidian Edition: written out from Lombok.
    private AlphaCutoffParameter(float cutoff) {
        this.cutoff = cutoff;
    }

    public float cutoff() {
        return this.cutoff;
    }
}
