package application.bootstrap.worldpipeline.construct;

import application.bootstrap.worldpipeline.block.BlockHandle;
import engine.root.StructPackage;

public class ConstructPaletteEntryStruct extends StructPackage {

    /*
     * One block a construct lays, resolved once while it builds: the block,
     * its packed orientation, the sub-block mask it fills, full for a whole
     * block, the coverage grown over it, NONE for a bare block, and the
     * content it holds, NONE for an empty one, and the architecture block
     * slot it is laid in, RESERVED for none. A construct's own palette
     * names these by key so its layers and block entries refer to them by a
     * single character.
     */

    // Block
    private final BlockHandle blockHandle;
    private final short orientation;
    private final int mask;
    private final short coverage;
    private final short content;
    private final short blockSlotID;

    // Constructor \\

    public ConstructPaletteEntryStruct(
            BlockHandle blockHandle,
            short orientation,
            int mask,
            short coverage,
            short content,
            short blockSlotID) {

        // Block
        this.blockHandle = blockHandle;
        this.orientation = orientation;
        this.mask = mask;
        this.coverage = coverage;
        this.content = content;
        this.blockSlotID = blockSlotID;
    }

    // Accessible \\

    public BlockHandle getBlockHandle() {
        return blockHandle;
    }

    public short getOrientation() {
        return orientation;
    }

    public int getMask() {
        return mask;
    }

    public short getCoverage() {
        return coverage;
    }

    public short getContent() {
        return content;
    }

    public short getBlockSlotID() {
        return blockSlotID;
    }
}
