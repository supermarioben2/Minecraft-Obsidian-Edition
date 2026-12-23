package com.mitchej123.glsm;

import org.embeddedt.embeddium.impl.util.log.LogManager;
import org.embeddedt.embeddium.impl.util.log.Logger;


/**
 * Loads GLStateManagerService via ServiceLoader, picking highest priority.
 */
public final class GLStateManagerServiceProvider {
    private static final Logger LOGGER = LogManager.getLogger("Celeritas/GLStateManager");

    public static final GLStateManagerService GL_STATE_MANAGER = loadService();

    private GLStateManagerServiceProvider() {}

    private static GLStateManagerService loadService() {
        // Obsidian Edition: Angelica plugs in its own GL state manager here (GLSM), which this port leaves out, so
        // Celeritas's pass-through one is used, which calls OpenGL directly.
        return new com.mitchej123.glsm.impl.PassThroughGLStateManager();
    }
}
