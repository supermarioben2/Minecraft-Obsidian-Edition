package org.embeddedt.embeddium.impl.render.chunk.occlusion;

import org.embeddedt.embeddium.impl.render.chunk.AbstractSection;
import org.embeddedt.embeddium.impl.render.chunk.RenderSection;

public class OcclusionNode extends AbstractSection {
    private int incomingDirections;
    private int lastVisibleFrame = -1;

    private int adjacentMask;
    public OcclusionNode
            adjacentDown,
            adjacentUp,
            adjacentNorth,
            adjacentSouth,
            adjacentWest,
            adjacentEast;

    /**
     * The occlusion culling data which determines this chunk's connectedness on the visibility graph.
     */
    private long visibilityData = VisibilityEncoding.NULL;

    private final RenderSection section;
    private final int renderRegionId;

    public OcclusionNode(RenderSection section) {
        super(section.getChunkX(), section.getChunkY(), section.getChunkZ());
        this.section = section;
        this.renderRegionId = section.getRegion().getId();
    }

    public OcclusionNode getAdjacent(int direction) {
        switch (direction) {
            case GraphDirection.DOWN:
                return this.adjacentDown;
            case GraphDirection.UP:
                return this.adjacentUp;
            case GraphDirection.NORTH:
                return this.adjacentNorth;
            case GraphDirection.SOUTH:
                return this.adjacentSouth;
            case GraphDirection.WEST:
                return this.adjacentWest;
            case GraphDirection.EAST:
                return this.adjacentEast;
            default:
                return null;
        }
    }

    public void setAdjacentNode(int direction, OcclusionNode node) {
        if (node == null) {
            this.adjacentMask &= ~GraphDirectionSet.of(direction);
        } else {
            this.adjacentMask |= GraphDirectionSet.of(direction);
        }

        switch (direction) {
            case GraphDirection.DOWN:
                this.adjacentDown = node;
                break;
            case GraphDirection.UP:
                this.adjacentUp = node;
                break;
            case GraphDirection.NORTH:
                this.adjacentNorth = node;
                break;
            case GraphDirection.SOUTH:
                this.adjacentSouth = node;
                break;
            case GraphDirection.WEST:
                this.adjacentWest = node;
                break;
            case GraphDirection.EAST:
                this.adjacentEast = node;
                break;
            default: {
                break;
            }
        }
    }

    public int getAdjacentMask() {
        return this.adjacentMask;
    }

    public void setLastVisibleFrame(int frame) {
        this.lastVisibleFrame = frame;
    }

    public int getLastVisibleFrame() {
        return this.lastVisibleFrame;
    }

    public int getIncomingDirections() {
        return this.incomingDirections;
    }

    public void addIncomingDirections(int directions) {
        this.incomingDirections |= directions;
    }

    public void setIncomingDirections(int directions) {
        this.incomingDirections = directions;
    }

    public RenderSection getRenderSection() {
        return this.section;
    }

    // Obsidian Edition: written out from Lombok's @Getter/@Setter.
    public long getVisibilityData() {
        return this.visibilityData;
    }

    public void setVisibilityData(long visibilityData) {
        this.visibilityData = visibilityData;
    }

    public int getRenderRegionId() {
        return this.renderRegionId;
    }
}
