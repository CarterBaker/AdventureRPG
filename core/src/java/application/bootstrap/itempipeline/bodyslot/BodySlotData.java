package application.bootstrap.itempipeline.bodyslot;

import engine.root.DataPackage;

public class BodySlotData extends DataPackage {

    /*
     * Immutable body slot loaded from ARPG: a number and the label it is
     * known by. A slot means nothing to a skeleton; it only marks what may be
     * worn together, since two things that take the same slot never are.
     * Owned by BodySlotHandle for the engine lifetime.
     */

    // Identity
    private final int slot;
    private final String label;

    // Constructor \\

    public BodySlotData(int slot, String label) {

        // Identity
        this.slot = slot;
        this.label = label;
    }

    // Accessible \\

    public int getSlot() {
        return slot;
    }

    public String getLabel() {
        return label;
    }
}
