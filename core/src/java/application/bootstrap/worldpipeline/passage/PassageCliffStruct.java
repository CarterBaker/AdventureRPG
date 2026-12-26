package application.bootstrap.worldpipeline.passage;

import application.bootstrap.worldpipeline.layout.LayoutRangeStruct;
import engine.root.StructPackage;

public class PassageCliffStruct extends StructPackage {

    /*
     * The walls of a passage open to the sky, from its "cliff": how far below the land its floor aims, how far its
     * walls lean back for each block they rise, and how far apart up them its shelves lie and how wide each is.
     */

    // Depth
    private final LayoutRangeStruct depthBlocksLayoutRangeStruct;

    // Walls
    private final float lean;
    private final LayoutRangeStruct shelfSpacingBlocksLayoutRangeStruct;
    private final LayoutRangeStruct shelfBlocksLayoutRangeStruct;

    // Constructor \\

    public PassageCliffStruct(
            LayoutRangeStruct depthBlocksLayoutRangeStruct,
            float lean,
            LayoutRangeStruct shelfSpacingBlocksLayoutRangeStruct,
            LayoutRangeStruct shelfBlocksLayoutRangeStruct) {

        // Depth
        this.depthBlocksLayoutRangeStruct = depthBlocksLayoutRangeStruct;

        // Walls
        this.lean = lean;
        this.shelfSpacingBlocksLayoutRangeStruct = shelfSpacingBlocksLayoutRangeStruct;
        this.shelfBlocksLayoutRangeStruct = shelfBlocksLayoutRangeStruct;
    }

    // Accessible \\

    public LayoutRangeStruct getDepthBlocks() {
        return depthBlocksLayoutRangeStruct;
    }

    public float getLean() {
        return lean;
    }

    public LayoutRangeStruct getShelfSpacingBlocks() {
        return shelfSpacingBlocksLayoutRangeStruct;
    }

    public LayoutRangeStruct getShelfBlocks() {
        return shelfBlocksLayoutRangeStruct;
    }
}
