package application.bootstrap.worldpipeline.passage;

import application.bootstrap.worldpipeline.layout.LayoutRangeStruct;
import engine.root.StructPackage;

public class PassageLedgeStruct extends StructPackage {

    /*
     * The ledge a passage open to the sky keeps along both its walls, from its "ledge": how high over the floor it
     * lies and how wide it is, and the alcoves hollowed into the wall behind it, how far apart they lie and how
     * long, deep and high each is, where a layout stands homes under the rock.
     */

    // Ledge
    private final LayoutRangeStruct heightBlocksLayoutRangeStruct;
    private final int widthBlocks;

    // Alcoves
    private final LayoutRangeStruct alcoveSpacingBlocksLayoutRangeStruct;
    private final LayoutRangeStruct alcoveLengthBlocksLayoutRangeStruct;
    private final LayoutRangeStruct alcoveDepthBlocksLayoutRangeStruct;
    private final LayoutRangeStruct alcoveHeightBlocksLayoutRangeStruct;

    // Constructor \\

    public PassageLedgeStruct(
            LayoutRangeStruct heightBlocksLayoutRangeStruct,
            int widthBlocks,
            LayoutRangeStruct alcoveSpacingBlocksLayoutRangeStruct,
            LayoutRangeStruct alcoveLengthBlocksLayoutRangeStruct,
            LayoutRangeStruct alcoveDepthBlocksLayoutRangeStruct,
            LayoutRangeStruct alcoveHeightBlocksLayoutRangeStruct) {

        // Ledge
        this.heightBlocksLayoutRangeStruct = heightBlocksLayoutRangeStruct;
        this.widthBlocks = widthBlocks;

        // Alcoves
        this.alcoveSpacingBlocksLayoutRangeStruct = alcoveSpacingBlocksLayoutRangeStruct;
        this.alcoveLengthBlocksLayoutRangeStruct = alcoveLengthBlocksLayoutRangeStruct;
        this.alcoveDepthBlocksLayoutRangeStruct = alcoveDepthBlocksLayoutRangeStruct;
        this.alcoveHeightBlocksLayoutRangeStruct = alcoveHeightBlocksLayoutRangeStruct;
    }

    // Accessible \\

    public LayoutRangeStruct getHeightBlocks() {
        return heightBlocksLayoutRangeStruct;
    }

    public int getWidthBlocks() {
        return widthBlocks;
    }

    public LayoutRangeStruct getAlcoveSpacingBlocks() {
        return alcoveSpacingBlocksLayoutRangeStruct;
    }

    public LayoutRangeStruct getAlcoveLengthBlocks() {
        return alcoveLengthBlocksLayoutRangeStruct;
    }

    public LayoutRangeStruct getAlcoveDepthBlocks() {
        return alcoveDepthBlocksLayoutRangeStruct;
    }

    public LayoutRangeStruct getAlcoveHeightBlocks() {
        return alcoveHeightBlocksLayoutRangeStruct;
    }
}
