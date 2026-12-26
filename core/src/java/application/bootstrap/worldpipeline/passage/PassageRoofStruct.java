package application.bootstrap.worldpipeline.passage;

import application.bootstrap.worldpipeline.layout.LayoutRangeStruct;
import engine.root.StructPackage;

public class PassageRoofStruct extends StructPackage {

    /*
     * The hollow of a passage under the ground, from its "roof": how high it stands over its floor, how wide and
     * high the chamber it opens into at its end is, a radius of 0 for none, how much ground it keeps over itself,
     * and the block it is lined with in an architecture's slot, RESERVED for one left in bare rock.
     */

    // Hollow
    private final LayoutRangeStruct heightBlocksLayoutRangeStruct;

    // Chamber
    private final LayoutRangeStruct chamberRadiusBlocksLayoutRangeStruct;
    private final LayoutRangeStruct chamberHeightBlocksLayoutRangeStruct;

    // Ground
    private final int coverBlocks;

    // Lining
    private final short liningBlockID;
    private final short liningSlotID;

    // Constructor \\

    public PassageRoofStruct(
            LayoutRangeStruct heightBlocksLayoutRangeStruct,
            LayoutRangeStruct chamberRadiusBlocksLayoutRangeStruct,
            LayoutRangeStruct chamberHeightBlocksLayoutRangeStruct,
            int coverBlocks,
            short liningBlockID,
            short liningSlotID) {

        // Hollow
        this.heightBlocksLayoutRangeStruct = heightBlocksLayoutRangeStruct;

        // Chamber
        this.chamberRadiusBlocksLayoutRangeStruct = chamberRadiusBlocksLayoutRangeStruct;
        this.chamberHeightBlocksLayoutRangeStruct = chamberHeightBlocksLayoutRangeStruct;

        // Ground
        this.coverBlocks = coverBlocks;

        // Lining
        this.liningBlockID = liningBlockID;
        this.liningSlotID = liningSlotID;
    }

    // Accessible \\

    public LayoutRangeStruct getHeightBlocks() {
        return heightBlocksLayoutRangeStruct;
    }

    public LayoutRangeStruct getChamberRadiusBlocks() {
        return chamberRadiusBlocksLayoutRangeStruct;
    }

    public LayoutRangeStruct getChamberHeightBlocks() {
        return chamberHeightBlocksLayoutRangeStruct;
    }

    public int getCoverBlocks() {
        return coverBlocks;
    }

    public short getLiningBlockID() {
        return liningBlockID;
    }

    public short getLiningSlotID() {
        return liningSlotID;
    }
}
