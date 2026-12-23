package com.mitchej123.lwjgl;

import org.embeddedt.embeddium.impl.util.log.LogManager;
import org.embeddedt.embeddium.impl.util.log.Logger;


/**
 * Loads LWJGLService via ServiceLoader, picking highest priority.
 */
public final class LWJGLServiceProvider {
    private static final Logger LOGGER = LogManager.getLogger("Celeritas/LWJGLService");

    public static final LWJGLService LWJGL = loadService();
    public static final int POINTER_SIZE = LWJGL.getPointerSize();
    public static final long NULL = 0L;

    private LWJGLServiceProvider() {}

    private static LWJGLService loadService() {
        // Obsidian Edition: Minecraft 1.6.4 has LWJGL 2, and the game is one jar, so the LWJGL 2 service is used
        // directly instead of being looked up with a ServiceLoader.
        LWJGLService service = new com.mitchej123.lwjgl.lwjgl2.LWJGL2Service();
        LOGGER.info("Using LWJGLService: {}", service.getClass().getName());
        return service;
    }
}
