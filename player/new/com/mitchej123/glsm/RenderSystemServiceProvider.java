package com.mitchej123.glsm;

import org.embeddedt.embeddium.impl.util.log.LogManager;
import org.embeddedt.embeddium.impl.util.log.Logger;


/**
 * Loads RenderSystemService via ServiceLoader, picking highest priority.
 */
public final class RenderSystemServiceProvider {
    private static final Logger LOGGER = LogManager.getLogger("Celeritas/RenderSystem");

    public static final RenderSystemService RENDER_SYSTEM = loadService();

    private RenderSystemServiceProvider() {}

    private static RenderSystemService loadService() {
        // Obsidian Edition: only Angelica's GLSM and Iris use this, and neither is ported, so none is set.
        return null;
    }
}
