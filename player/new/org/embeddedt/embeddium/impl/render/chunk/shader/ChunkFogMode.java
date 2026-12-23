package org.embeddedt.embeddium.impl.render.chunk.shader;

import org.embeddedt.embeddium.impl.util.Java8;
import org.embeddedt.embeddium.impl.gl.shader.ShaderBindingContext;
import org.lwjgl.opengl.GL11;

import java.util.List;
import java.util.function.Function;

public enum ChunkFogMode implements ChunkShaderComponent.Factory<ChunkShaderFogComponent> {
    NONE(ChunkShaderFogComponent.None::new, Java8.listOf()),
    EXP2(ChunkShaderFogComponent.Exp2::new, Java8.listOf("USE_FOG", "USE_FOG_EXP2")),
    // Obsidian Edition: OpenGL's GL_EXP fog, which 1.6.4 uses under water and in lava.
    EXP(ChunkShaderFogComponent.Exp2::new, Java8.listOf("USE_FOG", "USE_FOG_EXP2", "USE_FOG_EXP1")),
    SMOOTH(ChunkShaderFogComponent.Smooth::new, Java8.listOf("USE_FOG", "USE_FOG_SMOOTH"));

    private final Function<ShaderBindingContext, ChunkShaderFogComponent> factory;
    private final List<String> defines;

    ChunkFogMode(Function<ShaderBindingContext, ChunkShaderFogComponent> factory, List<String> defines) {
        this.factory = factory;
        this.defines = defines;
    }

    @Override
    public ChunkShaderFogComponent create(ShaderBindingContext context) {
        return factory.apply(context);
    }

    public List<String> getDefines() {
        return this.defines;
    }

    public static ChunkFogMode fromGLMode(int mode) {
        switch (mode) {
            case 0:
                return ChunkFogMode.NONE;
            case GL11.GL_EXP2:
                return ChunkFogMode.EXP2;
            case GL11.GL_EXP:
                return ChunkFogMode.EXP;
            case GL11.GL_LINEAR:
                return ChunkFogMode.SMOOTH;
            default:
                throw new UnsupportedOperationException("Unknown fog mode: " + mode);
        }
    }
}
