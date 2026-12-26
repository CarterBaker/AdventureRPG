package application.bootstrap.worldpipeline.passage;

import application.bootstrap.worldpipeline.layout.LayoutRangeStruct;
import engine.root.StructPackage;

public class PassageArchStruct extends StructPackage {

    /*
     * The natural bridges a passage open to the sky leaves standing across it, from its "arches": how far apart
     * they stand, and how thick and wide the rock left uncut is.
     */

    // Arches
    private final LayoutRangeStruct spacingBlocksLayoutRangeStruct;
    private final LayoutRangeStruct thicknessBlocksLayoutRangeStruct;
    private final LayoutRangeStruct widthBlocksLayoutRangeStruct;

    // Constructor \\

    public PassageArchStruct(
            LayoutRangeStruct spacingBlocksLayoutRangeStruct,
            LayoutRangeStruct thicknessBlocksLayoutRangeStruct,
            LayoutRangeStruct widthBlocksLayoutRangeStruct) {

        // Arches
        this.spacingBlocksLayoutRangeStruct = spacingBlocksLayoutRangeStruct;
        this.thicknessBlocksLayoutRangeStruct = thicknessBlocksLayoutRangeStruct;
        this.widthBlocksLayoutRangeStruct = widthBlocksLayoutRangeStruct;
    }

    // Accessible \\

    public LayoutRangeStruct getSpacingBlocks() {
        return spacingBlocksLayoutRangeStruct;
    }

    public LayoutRangeStruct getThicknessBlocks() {
        return thicknessBlocksLayoutRangeStruct;
    }

    public LayoutRangeStruct getWidthBlocks() {
        return widthBlocksLayoutRangeStruct;
    }
}
