package application.bootstrap.shipwrightpipeline.shipwright;

import application.bootstrap.shipwrightpipeline.ShipwrightSetting;

public enum ShipwrightTool {

    /*
     * What the drafting table's cursor does, always on the plan of the deck picked. The kind of vehicle drawn, a ship,
     * an airship or a spaceship, is chosen at once, never set down on the sheet. A deck's outline is drawn mirrored
     * either side of the centre line or, as a porch, out to one side alone, and the waist is cut through a deck's floor
     * and a roof laid over its open floor the same two ways; walls, full or half height, are painted where they stand;
     * a door or a window is set on the wall or side it is cut through, and a hatch in a floor; a staircase is set at
     * its foot facing the way it climbs, a ladder at its foot, a boarding ladder over the side of an open deck and a
     * ramp in the bottom; a style dresses the whole ship, never set down on the sheet; a mast is stepped on the centre
     * line; furniture, cannons, the helm, the console, the capstan and the machines are set down. A painted tool works
     * every octant the cursor crosses while held; any other works the octant it was pressed on once, setting the thing
     * in hand down there or picking up or taking away whatever already stands there. Tools are taken up through the
     * options the catalogue's tabs list, ShipwrightTab.
     */

    KIND(ShipwrightSetting.SHIPWRIGHT_TOOL_KIND, false, null),
    DECK(ShipwrightSetting.SHIPWRIGHT_TOOL_DECK, true, ShipwrightSetting.SHIPWRIGHT_TEXT_PORCH),
    WAIST(ShipwrightSetting.SHIPWRIGHT_TOOL_WAIST, true, ShipwrightSetting.SHIPWRIGHT_TEXT_SIDE_WAIST),
    ROOF(ShipwrightSetting.SHIPWRIGHT_TOOL_ROOF, true, ShipwrightSetting.SHIPWRIGHT_TEXT_SIDE_ROOF),
    WALLS(ShipwrightSetting.SHIPWRIGHT_TOOL_WALLS, true, null),
    OPENINGS(ShipwrightSetting.SHIPWRIGHT_TOOL_OPENINGS, false, null),
    STAIRS(ShipwrightSetting.SHIPWRIGHT_TOOL_STAIRS, false, null),
    STYLES(ShipwrightSetting.SHIPWRIGHT_TOOL_STYLES, false, null),
    MASTS(ShipwrightSetting.SHIPWRIGHT_TOOL_MASTS, false, null),
    FURNITURE(ShipwrightSetting.SHIPWRIGHT_TOOL_FURNITURE, false, null);

    // Values
    public static final ShipwrightTool[] VALUES = values();

    // Identity
    private final String title;
    private final boolean painted;

    // Title
    private final String sideTitle;

    // Constructor \\

    ShipwrightTool(String title, boolean painted, String sideTitle) {

        // Identity
        this.title = title;
        this.painted = painted;

        // Sides
        this.sideTitle = sideTitle;
    }

    // Accessible \\

    public String getTitle() {
        return title;
    }

    public boolean isPainted() {
        return painted;
    }

    public boolean isChosenAtOnce() {
        return this == KIND || this == STYLES;
    }

    public boolean isSided() {
        return sideTitle != null;
    }

    public String getTitle(int option) {
        return option == ShipwrightSetting.SHIPWRIGHT_OPTION_ONE_SIDE && sideTitle != null ? sideTitle : title;
    }
}
