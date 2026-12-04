package application.bootstrap.shipwrightpipeline.shipstyle;

import engine.root.DataPackage;

public class ShipStyleData extends DataPackage {

    /*
     * Immutable ship style read from its file: its name and the name it is
     * shown by, how many octants high the band along the waterline is
     * painted, and the material every slot is painted with, by slot,
     * SHIP_STYLE_AS_BUILT where a slot keeps the material the ship is built
     * with. Owned by ShipStyleHandle.
     */

    // Identity
    private final String styleName;
    private final String displayName;
    private final int styleID;

    // Hull
    private final int bandHeight;

    // Slots — a texture name by ShipStyleSlot
    private final String[] textures;

    // Constructor \\

    public ShipStyleData(String styleName, String displayName, int styleID, int bandHeight, String[] textures) {

        // Identity
        this.styleName = styleName;
        this.displayName = displayName;
        this.styleID = styleID;

        // Hull
        this.bandHeight = bandHeight;

        // Slots
        this.textures = textures;
    }

    // Accessible \\

    public String getStyleName() {
        return styleName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public int getStyleID() {
        return styleID;
    }

    public int getBandHeight() {
        return bandHeight;
    }

    public String getTexture(ShipStyleSlot slot) {
        return textures[slot.ordinal()];
    }
}
