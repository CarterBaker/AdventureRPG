package application.bootstrap.worldpipeline.chunk;

import application.bootstrap.worldpipeline.gridslot.GridSlotDetailLevel;

public enum ChunkData {

    /*
     * The stages a chunk moves through, from loading and generation to
     * geometry, merging, rendering, batching, its trees and items. Each stage
     * names the stages it requires and leads to, whether it may be dumped, and
     * the detail level it is kept up to. A chunk's trees are a layer of their
     * own beside its terrain: built from the chunk alone once it generates,
     * and kept only while the chunk is drawn on its own rather than by a mega.
     */

    LOAD_DATA(false, null),
    ESSENTIAL_DATA(false, null),
    GENERATION_DATA(true, GridSlotDetailLevel.NEAR),
    NEIGHBOR_DATA(false, null),
    BUILD_DATA(true, GridSlotDetailLevel.NEAR),
    MERGE_DATA(true, GridSlotDetailLevel.IMMEDIATE),
    RENDER_DATA(true, null),
    BATCH_DATA(false, null),
    TREE_DATA(true, null),
    TREE_RENDER_DATA(true, null),
    ITEM_DATA(true, GridSlotDetailLevel.NEAR),
    ITEM_STAND_DATA(true, GridSlotDetailLevel.NEAR),
    ITEM_RENDER_DATA(true, GridSlotDetailLevel.IMMEDIATE);

    // Identity
    public final int index;
    public final boolean dumpable;
    public final GridSlotDetailLevel minimumGridSlotDetailLevel;
    public ChunkData[] requires;
    public ChunkData[] leadsTo;

    // Values
    public static final ChunkData[] VALUES = values();
    public static final int LENGTH = VALUES.length;

    static {

        LOAD_DATA.link(
                new ChunkData[] {},
                new ChunkData[] { ESSENTIAL_DATA });
        ESSENTIAL_DATA.link(
                new ChunkData[] { LOAD_DATA },
                new ChunkData[] { GENERATION_DATA });
        GENERATION_DATA.link(
                new ChunkData[] { LOAD_DATA, ESSENTIAL_DATA },
                new ChunkData[] { NEIGHBOR_DATA, TREE_DATA, ITEM_DATA });
        NEIGHBOR_DATA.link(
                new ChunkData[] { LOAD_DATA, ESSENTIAL_DATA, GENERATION_DATA },
                new ChunkData[] { BUILD_DATA });
        BUILD_DATA.link(
                new ChunkData[] { LOAD_DATA, ESSENTIAL_DATA, GENERATION_DATA, NEIGHBOR_DATA },
                new ChunkData[] { MERGE_DATA });
        MERGE_DATA.link(
                new ChunkData[] { LOAD_DATA, ESSENTIAL_DATA, GENERATION_DATA, NEIGHBOR_DATA, BUILD_DATA },
                new ChunkData[] { RENDER_DATA });
        RENDER_DATA.link(
                new ChunkData[] { LOAD_DATA, ESSENTIAL_DATA, GENERATION_DATA, NEIGHBOR_DATA, BUILD_DATA, MERGE_DATA },
                new ChunkData[] { BATCH_DATA });
        BATCH_DATA.link(
                new ChunkData[] { LOAD_DATA, ESSENTIAL_DATA, GENERATION_DATA, NEIGHBOR_DATA, BUILD_DATA, MERGE_DATA },
                new ChunkData[] {});
        TREE_DATA.link(
                new ChunkData[] { LOAD_DATA, ESSENTIAL_DATA, GENERATION_DATA },
                new ChunkData[] { TREE_RENDER_DATA });
        TREE_RENDER_DATA.link(
                new ChunkData[] { LOAD_DATA, ESSENTIAL_DATA, GENERATION_DATA, TREE_DATA },
                new ChunkData[] {});
        ITEM_DATA.link(
                new ChunkData[] { LOAD_DATA, ESSENTIAL_DATA, GENERATION_DATA },
                new ChunkData[] { ITEM_STAND_DATA });
        ITEM_STAND_DATA.link(
                new ChunkData[] { LOAD_DATA, ESSENTIAL_DATA, GENERATION_DATA, ITEM_DATA },
                new ChunkData[] { ITEM_RENDER_DATA });
        ITEM_RENDER_DATA.link(
                new ChunkData[] { LOAD_DATA, ESSENTIAL_DATA, GENERATION_DATA, ITEM_DATA, ITEM_STAND_DATA },
                new ChunkData[] {});
    }

    // Constructor \\

    ChunkData(boolean dumpable, GridSlotDetailLevel minimumGridSlotDetailLevel) {

        this.index = this.ordinal();
        this.dumpable = dumpable;
        this.minimumGridSlotDetailLevel = minimumGridSlotDetailLevel;
    }

    // Utility \\

    private void link(ChunkData[] requires, ChunkData[] leadsTo) {

        this.requires = requires;
        this.leadsTo = leadsTo;
    }
}
