package org.embeddedt.embeddium.impl.render.chunk.fog;

import org.embeddedt.embeddium.impl.render.chunk.shader.ChunkShaderComponent;

public interface FogService {
    float getFogEnd();
    float getFogStart();
    float getFogDensity();
    /** Obsidian Edition: how much fog there is over what gets no light of the sky (Darkness), 1 for all of it. */
    float getCaveFog();
    int getFogShapeIndex();
    float getFogCutoff();
    float[] getFogColor();
    ChunkShaderComponent.Factory<?> getFogMode();
}
