package org.embeddedt.embeddium.impl.render.chunk.vertex.format.impl;

import java.util.Map;

/**
 * Obsidian Edition: CompactChunkVertex with coloured light. A vertex is as large as before: its light is block | sky << 8 |
 * colour << 16 (5 bits red, 6 green, 5 blue) instead of block | sky << 16. See ColouredLight.
 */
public final class ColouredChunkVertex extends CompactChunkVertex {
    public static final ColouredChunkVertex INSTANCE = new ColouredChunkVertex();

    @Override
    public Map<String, String> getDefines() {
        Map<String, String> map = super.getDefines();
        map.put("USE_COLOURED_LIGHT", "");
        return map;
    }
}
