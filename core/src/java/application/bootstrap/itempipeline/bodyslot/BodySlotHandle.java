package application.bootstrap.itempipeline.bodyslot;

import engine.root.HandlePackage;

public class BodySlotHandle extends HandlePackage {

    /*
     * Persistent reference to a loaded body slot. Registered and owned by
     * BodySlotManager. Delegates all accessors through BodySlotData.
     */

    // Internal
    private BodySlotData bodySlotData;

    // Constructor \\

    public void constructor(BodySlotData bodySlotData) {

        // Internal
        this.bodySlotData = bodySlotData;
    }

    // Accessible \\

    public int getSlot() {
        return bodySlotData.getSlot();
    }

    public String getLabel() {
        return bodySlotData.getLabel();
    }
}
