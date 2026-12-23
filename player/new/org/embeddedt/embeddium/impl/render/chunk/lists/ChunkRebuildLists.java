package org.embeddedt.embeddium.impl.render.chunk.lists;

import org.embeddedt.embeddium.impl.render.chunk.ChunkUpdateType;
import org.embeddedt.embeddium.impl.render.chunk.RenderSection;

import java.util.ArrayDeque;
import java.util.EnumMap;
import java.util.Map;

/**
 * The list of render sections that need to be rebuilt.
 * @param byUpdateType a map from update type to the appropriate list of sections
 * @param hasAdditionalUpdates whether there were additional updates not queued for efficiency reasons
 */
// Obsidian Edition: a record in Celeritas, written as a Java 8 class.
public final class ChunkRebuildLists {
    private final Map<ChunkUpdateType, ArrayDeque<RenderSection>> byUpdateType;
    private final boolean hasAdditionalUpdates;
    private final Map<ChunkUpdateType, Integer> queueOverflowCounts;

    public ChunkRebuildLists(Map<ChunkUpdateType, ArrayDeque<RenderSection>> byUpdateType, boolean hasAdditionalUpdates, Map<ChunkUpdateType, Integer> queueOverflowCounts) {
        this.byUpdateType = byUpdateType;
        this.hasAdditionalUpdates = hasAdditionalUpdates;
        this.queueOverflowCounts = queueOverflowCounts;
    }

    public Map<ChunkUpdateType, ArrayDeque<RenderSection>> byUpdateType() {
        return this.byUpdateType;
    }

    public boolean hasAdditionalUpdates() {
        return this.hasAdditionalUpdates;
    }

    public Map<ChunkUpdateType, Integer> queueOverflowCounts() {
        return this.queueOverflowCounts;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ChunkRebuildLists)) return false;
        ChunkRebuildLists other = (ChunkRebuildLists) o;
        return java.util.Objects.equals(this.byUpdateType, other.byUpdateType) && this.hasAdditionalUpdates == other.hasAdditionalUpdates && java.util.Objects.equals(this.queueOverflowCounts, other.queueOverflowCounts);
    }

    @Override
    public int hashCode() {
        return java.util.Objects.hash(this.byUpdateType, this.hasAdditionalUpdates, this.queueOverflowCounts);
    }

    @Override
    public String toString() {
        return "ChunkRebuildLists[" + "byUpdateType=" + this.byUpdateType + ", " + "hasAdditionalUpdates=" + this.hasAdditionalUpdates + ", " + "queueOverflowCounts=" + this.queueOverflowCounts + "]";
    }

    public static final ChunkRebuildLists EMPTY;

    public int getUpdateCount(ChunkUpdateType type) {
        return byUpdateType.get(type).size() + queueOverflowCounts.getOrDefault(type, 0);
    }

    public boolean isEmpty() {
        if (hasAdditionalUpdates) {
            return false;
        }
        for (ArrayDeque<RenderSection> queue : byUpdateType.values()) {
            if (!queue.isEmpty()) {
                return false;
            }
        }
        return true;
    }

    static {
        Map<ChunkUpdateType, ArrayDeque<RenderSection>> rebuildLists = new EnumMap<>(ChunkUpdateType.class);

        for (ChunkUpdateType type : ChunkUpdateType.values()) {
            rebuildLists.put(type, new ArrayDeque<>());
        }

        EMPTY = new ChunkRebuildLists(rebuildLists, false, new EnumMap<>(ChunkUpdateType.class));
    }
}
