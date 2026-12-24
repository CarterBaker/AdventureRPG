package application.bootstrap.itempipeline.fit;

import engine.root.StructPackage;

public class FitOptionStruct extends StructPackage {

    /*
     * One way a piece of equipment can be worn: every body slot it takes up
     * together, and every slot it covers without taking, as a bulky glove
     * covers the rings under it. Both are masks of BodySlotManager's, one bit
     * a slot.
     */

    // Slots
    private final long slotMask;
    private final long hideMask;

    // Constructor \\

    public FitOptionStruct(long slotMask, long hideMask) {

        // Slots
        this.slotMask = slotMask;
        this.hideMask = hideMask;
    }

    // Accessible \\

    public long getSlotMask() {
        return slotMask;
    }

    public long getHideMask() {
        return hideMask;
    }
}
