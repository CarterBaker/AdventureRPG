package application.bootstrap.worldpipeline.megachunk;

import application.bootstrap.worldpipeline.gridslot.GridSlotDetailLevel;

public enum MegaData {

    /*
     * The stages a mega chunk moves through, batching then rendering, then the
     * stand-ins for the trees rooted in it built and rendered as a layer of
     * their own, with the same requires, leads-to and detail level rules as
     * ChunkData.
     */

    BATCH_DATA(false, null),
    RENDER_DATA(true, GridSlotDetailLevel.NEAR),
    TREE_DATA(true, GridSlotDetailLevel.NEAR),
    TREE_RENDER_DATA(true, GridSlotDetailLevel.NEAR);

    // Identity
    public final int index;
    public final boolean dumpable;
    public final GridSlotDetailLevel maximumGridSlotDetailLevel;
    public MegaData[] requires;
    public MegaData[] leadsTo;

    // Values
    public static final MegaData[] VALUES = values();
    public static final int LENGTH = VALUES.length;

    static {

        BATCH_DATA.link(
                new MegaData[] {},
                new MegaData[] { RENDER_DATA, TREE_DATA });
        RENDER_DATA.link(
                new MegaData[] { BATCH_DATA },
                new MegaData[] {});
        TREE_DATA.link(
                new MegaData[] { BATCH_DATA },
                new MegaData[] { TREE_RENDER_DATA });
        TREE_RENDER_DATA.link(
                new MegaData[] { BATCH_DATA, TREE_DATA },
                new MegaData[] {});
    }

    // Constructor \\

    MegaData(boolean dumpable, GridSlotDetailLevel maximumGridSlotDetailLevel) {

        this.index = this.ordinal();
        this.dumpable = dumpable;
        this.maximumGridSlotDetailLevel = maximumGridSlotDetailLevel;
    }

    // Utility \\

    private void link(MegaData[] requires, MegaData[] leadsTo) {

        this.requires = requires;
        this.leadsTo = leadsTo;
    }
}
