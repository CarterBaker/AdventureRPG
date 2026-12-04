package application.bootstrap.shipwrightpipeline.shipstyle;

import engine.root.EngineSetting;
import engine.root.HandlePackage;

public class ShipStyleHandle extends HandlePackage {

    /*
     * Persistent ship style. Wraps ShipStyleData and delegates all access
     * through it.
     */

    // Internal
    private ShipStyleData shipStyleData;

    // Constructor \\

    public void constructor(ShipStyleData shipStyleData) {
        this.shipStyleData = shipStyleData;
    }

    // Accessible \\

    public ShipStyleData getShipStyleData() {
        return shipStyleData;
    }

    public String getStyleName() {
        return shipStyleData.getStyleName();
    }

    public String getDisplayName() {
        return shipStyleData.getDisplayName();
    }

    public int getStyleID() {
        return shipStyleData.getStyleID();
    }

    public int getBandHeight() {
        return shipStyleData.getBandHeight();
    }

    public String getTexture(ShipStyleSlot slot) {
        return shipStyleData.getTexture(slot);
    }

    // True when a slot is painted with a material of its own rather than kept as built
    public boolean isPainted(ShipStyleSlot slot) {
        return !shipStyleData.getTexture(slot).equals(EngineSetting.SHIP_STYLE_AS_BUILT);
    }
}
