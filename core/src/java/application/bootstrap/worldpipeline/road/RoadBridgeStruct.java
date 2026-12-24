package application.bootstrap.worldpipeline.road;

import engine.root.StructPackage;

public class RoadBridgeStruct extends StructPackage {

    /*
     * How a road crosses water or a deep fall: the deck it is carried on, the
     * rail along each edge, the pillars that stand down to the ground every
     * so many blocks along it, whether it springs masonry arches between
     * those pillars, and how far above the ground the road must
     * run before it takes to a bridge at all. Each block may be laid in an
     * architecture's block slot, RESERVED for none, so the architecture
     * building the road chooses what it is made of.
     */

    // Blocks
    private final short deckBlockID;
    private final short railBlockID;
    private final short pillarBlockID;

    // Slots
    private final short deckSlotID;
    private final short railSlotID;
    private final short pillarSlotID;

    // Shape
    private final int pillarSpacingBlocks;
    private final boolean arch;
    private final int minHeightBlocks;

    // Constructor \\

    public RoadBridgeStruct(
            short deckBlockID,
            short railBlockID,
            short pillarBlockID,
            short deckSlotID,
            short railSlotID,
            short pillarSlotID,
            int pillarSpacingBlocks,
            boolean arch,
            int minHeightBlocks) {

        // Blocks
        this.deckBlockID = deckBlockID;
        this.railBlockID = railBlockID;
        this.pillarBlockID = pillarBlockID;

        // Slots
        this.deckSlotID = deckSlotID;
        this.railSlotID = railSlotID;
        this.pillarSlotID = pillarSlotID;

        // Shape
        this.pillarSpacingBlocks = pillarSpacingBlocks;
        this.arch = arch;
        this.minHeightBlocks = minHeightBlocks;
    }

    // Accessible \\

    public short getDeckBlockID() {
        return deckBlockID;
    }

    public short getRailBlockID() {
        return railBlockID;
    }

    public short getPillarBlockID() {
        return pillarBlockID;
    }

    public short getDeckSlotID() {
        return deckSlotID;
    }

    public short getRailSlotID() {
        return railSlotID;
    }

    public short getPillarSlotID() {
        return pillarSlotID;
    }

    public int getPillarSpacingBlocks() {
        return pillarSpacingBlocks;
    }

    public boolean isArch() {
        return arch;
    }

    public int getMinHeightBlocks() {
        return minHeightBlocks;
    }
}
