package application.bootstrap.shipwrightpipeline.shipstyle;

import application.bootstrap.shipwrightpipeline.ShipwrightSetting;
import engine.root.HandlePackage;

public class ShipStyleHandle extends HandlePackage {

    /*
     * Persistent ship style. Wraps ShipStyleData and delegates all access through it.
     */

    // Internal
    private ShipStyleData shipStyleData;

    // Constructor \\

    public void constructor(ShipStyleData shipStyleData) {
        this.shipStyleData = shipStyleData;
    }

    // Accessible \\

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

    public boolean isPainted(ShipStyleSlot slot) {
        return !shipStyleData.getTexture(slot).equals(ShipwrightSetting.SHIP_STYLE_AS_BUILT);
    }
}
