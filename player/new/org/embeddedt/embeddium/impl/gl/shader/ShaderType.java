package org.embeddedt.embeddium.impl.gl.shader;

import org.embeddedt.embeddium.impl.gl.lwjgl2.GL20C;
import org.embeddedt.embeddium.impl.gl.lwjgl2.GL32C;
import org.embeddedt.embeddium.impl.gl.lwjgl2.GL42C;
import org.embeddedt.embeddium.impl.gl.lwjgl2.GL43C;

/**
 * An enumeration over the supported OpenGL shader types.
 */
public enum ShaderType {
    VERTEX(GL20C.GL_VERTEX_SHADER, "vsh"),
    FRAGMENT(GL20C.GL_FRAGMENT_SHADER, "fsh"),
    GEOM(GL32C.GL_GEOMETRY_SHADER, "gsh"),
    TESS_CTRL(GL42C.GL_TESS_CONTROL_SHADER, "tcs"),
    TESS_EVALUATE(GL42C.GL_TESS_EVALUATION_SHADER, "tes"),
    COMPUTE(GL43C.GL_COMPUTE_SHADER, "csh");

    @Deprecated
    public static final ShaderType TESSELATION_CONTROL = ShaderType.TESS_CTRL;
    @Deprecated
    public static final ShaderType TESSELATION_EVAL = ShaderType.TESS_EVALUATE;
    @Deprecated
    public static final ShaderType GEOMETRY = ShaderType.GEOM;

    public final int id;
    public final String fileExtension;

    // Obsidian Edition: written out from Lombok.
    private ShaderType(int id, String fileExtension) {
        this.id = id;
        this.fileExtension = fileExtension;
    }
}
