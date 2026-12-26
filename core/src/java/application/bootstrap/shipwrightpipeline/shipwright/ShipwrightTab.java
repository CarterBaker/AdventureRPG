package application.bootstrap.shipwrightpipeline.shipwright;

import application.bootstrap.shipwrightpipeline.ShipwrightSetting;
import application.bootstrap.vehiclepipeline.vehicle.VehicleCategory;
import engine.root.EngineSetting;

public enum ShipwrightTab {

    /*
     * The tabs of a drafting table's catalogue, each the options of one part of the work: the kind of vehicle drawn, a
     * ship, an airship or a spaceship; the hull — the deck's outline, the waist cut through it and the roof laid over
     * it, each mirrored or one side alone; the fittings — walls, railings and lips, doors and windows, the floors laid
     * over openings, the gun platforms cannons stand on, the helm, the console and the capstan, the machines, stairs,
     * ladders and ramps; the styles the whole ship is dressed in, as built first; the masts; and every piece of
     * furniture. A tab lists its fixed options first, each the tool that works it, the option of that tool and the
     * section it is listed under, then the options of one tool whose count follows the ship or the game: every style
     * kept, every mast stepped, or every furnishing past the fittings and the machines.
     */

    KIND(ShipwrightSetting.SHIPWRIGHT_TAB_KIND,
            new ShipwrightTool[] { ShipwrightTool.KIND, ShipwrightTool.KIND, ShipwrightTool.KIND },
            new int[] {
                    VehicleCategory.SHIP.ordinal(), VehicleCategory.AIRSHIP.ordinal(),
                    VehicleCategory.SPACESHIP.ordinal() },
            new String[] {
                    ShipwrightSetting.SHIPWRIGHT_TAB_KIND, ShipwrightSetting.SHIPWRIGHT_TAB_KIND,
                    ShipwrightSetting.SHIPWRIGHT_TAB_KIND },
            null,
            0),
    HULL(ShipwrightSetting.SHIPWRIGHT_TAB_HULL,
            new ShipwrightTool[] {
                    ShipwrightTool.DECK, ShipwrightTool.DECK, ShipwrightTool.WAIST, ShipwrightTool.WAIST,
                    ShipwrightTool.ROOF, ShipwrightTool.ROOF },
            new int[] {
                    ShipwrightSetting.SHIPWRIGHT_OPTION_MIRRORED, ShipwrightSetting.SHIPWRIGHT_OPTION_ONE_SIDE,
                    ShipwrightSetting.SHIPWRIGHT_OPTION_MIRRORED, ShipwrightSetting.SHIPWRIGHT_OPTION_ONE_SIDE,
                    ShipwrightSetting.SHIPWRIGHT_OPTION_MIRRORED, ShipwrightSetting.SHIPWRIGHT_OPTION_ONE_SIDE },
            new String[] {
                    ShipwrightSetting.SHIPWRIGHT_SECTION_HULL, ShipwrightSetting.SHIPWRIGHT_SECTION_HULL,
                    ShipwrightSetting.SHIPWRIGHT_SECTION_HULL, ShipwrightSetting.SHIPWRIGHT_SECTION_HULL,
                    ShipwrightSetting.SHIPWRIGHT_SECTION_HULL, ShipwrightSetting.SHIPWRIGHT_SECTION_HULL },
            null,
            0),
    FITTINGS(ShipwrightSetting.SHIPWRIGHT_TAB_FITTINGS,
            new ShipwrightTool[] {
                    ShipwrightTool.WALLS, ShipwrightTool.WALLS, ShipwrightTool.WALLS, ShipwrightTool.WALLS,
                    ShipwrightTool.OPENINGS, ShipwrightTool.OPENINGS,
                    ShipwrightTool.OPENINGS, ShipwrightTool.OPENINGS, ShipwrightTool.OPENINGS,
                    ShipwrightTool.OPENINGS,
                    ShipwrightTool.FURNITURE, ShipwrightTool.FURNITURE, ShipwrightTool.FURNITURE,
                    ShipwrightTool.FURNITURE, ShipwrightTool.FURNITURE, ShipwrightTool.FURNITURE,
                    ShipwrightTool.FURNITURE, ShipwrightTool.FURNITURE, ShipwrightTool.FURNITURE,
                    ShipwrightTool.FURNITURE, ShipwrightTool.FURNITURE, ShipwrightTool.FURNITURE,
                    ShipwrightTool.FURNITURE, ShipwrightTool.FURNITURE,
                    ShipwrightTool.STAIRS, ShipwrightTool.STAIRS, ShipwrightTool.STAIRS, ShipwrightTool.STAIRS },
            new int[] {
                    ShipWall.FULL.ordinal(), ShipWall.HALF.ordinal(), ShipWall.RAILING.ordinal(),
                    ShipWall.LIP.ordinal(),
                    ShipOpening.DOOR.ordinal(), ShipOpening.WINDOW.ordinal(),
                    ShipOpening.HATCH.ordinal(), ShipOpening.GRATE.ordinal(), ShipOpening.GLASS.ordinal(),
                    ShipOpening.PLATFORM.ordinal(),
                    ShipwrightSetting.SHIPWRIGHT_ITEM_HELM, ShipwrightSetting.SHIPWRIGHT_ITEM_CONSOLE,
                    ShipwrightSetting.SHIPWRIGHT_ITEM_CAPSTAN,
                    ShipMachine.INBOARD.toItem(), ShipMachine.OUTBOARD.toItem(), ShipMachine.FAN.toItem(),
                    ShipMachine.ENVELOPE.toItem(), ShipMachine.THRUSTER.toItem(), ShipMachine.GEAR.toItem(),
                    ShipMachine.LIFE_SUPPORT.toItem(), ShipMachine.SHIELD.toItem(), ShipMachine.GRAVITY.toItem(),
                    ShipMachine.NAVIGATION.toItem(), ShipMachine.LASER.toItem(),
                    ShipClimb.STAIR.ordinal(), ShipClimb.LADDER.ordinal(), ShipClimb.BOARDING.ordinal(),
                    ShipClimb.RAMP.ordinal() },
            new String[] {
                    ShipwrightSetting.SHIPWRIGHT_SECTION_WALLS, ShipwrightSetting.SHIPWRIGHT_SECTION_WALLS,
                    ShipwrightSetting.SHIPWRIGHT_SECTION_WALLS, ShipwrightSetting.SHIPWRIGHT_SECTION_WALLS,
                    ShipwrightSetting.SHIPWRIGHT_SECTION_OPENINGS, ShipwrightSetting.SHIPWRIGHT_SECTION_OPENINGS,
                    ShipwrightSetting.SHIPWRIGHT_SECTION_FLOORS, ShipwrightSetting.SHIPWRIGHT_SECTION_FLOORS,
                    ShipwrightSetting.SHIPWRIGHT_SECTION_FLOORS, ShipwrightSetting.SHIPWRIGHT_SECTION_GUNS,
                    ShipwrightSetting.SHIPWRIGHT_TEXT_FITTINGS, ShipwrightSetting.SHIPWRIGHT_TEXT_FITTINGS,
                    ShipwrightSetting.SHIPWRIGHT_TEXT_FITTINGS,
                    ShipwrightSetting.SHIPWRIGHT_SECTION_DRIVES, ShipwrightSetting.SHIPWRIGHT_SECTION_DRIVES,
                    ShipwrightSetting.SHIPWRIGHT_SECTION_DRIVES, ShipwrightSetting.SHIPWRIGHT_SECTION_DRIVES,
                    ShipwrightSetting.SHIPWRIGHT_SECTION_DRIVES, ShipwrightSetting.SHIPWRIGHT_SECTION_DRIVES,
                    ShipwrightSetting.SHIPWRIGHT_SECTION_SPACE, ShipwrightSetting.SHIPWRIGHT_SECTION_SPACE,
                    ShipwrightSetting.SHIPWRIGHT_SECTION_SPACE, ShipwrightSetting.SHIPWRIGHT_SECTION_SPACE,
                    ShipwrightSetting.SHIPWRIGHT_SECTION_SPACE,
                    ShipwrightSetting.SHIPWRIGHT_SECTION_CLIMBS, ShipwrightSetting.SHIPWRIGHT_SECTION_CLIMBS,
                    ShipwrightSetting.SHIPWRIGHT_SECTION_CLIMBS, ShipwrightSetting.SHIPWRIGHT_SECTION_CLIMBS },
            null,
            0),
    STYLES(ShipwrightSetting.SHIPWRIGHT_TAB_STYLES,
            new ShipwrightTool[0],
            new int[0],
            new String[0],
            ShipwrightTool.STYLES,
            0),
    MASTS(ShipwrightSetting.SHIPWRIGHT_TAB_MASTS,
            new ShipwrightTool[0],
            new int[0],
            new String[0],
            ShipwrightTool.MASTS,
            0),
    FURNITURE(ShipwrightSetting.SHIPWRIGHT_TAB_FURNITURE,
            new ShipwrightTool[0],
            new int[0],
            new String[0],
            ShipwrightTool.FURNITURE,
            ShipwrightSetting.SHIPWRIGHT_ITEM_FURNISHINGS);

    // Values
    public static final ShipwrightTab[] VALUES = values();

    // Identity
    private final String title;

    // Entry
    private final ShipwrightTool[] entryTools;
    private final int[] entryOptions;
    private final String[] entrySections;

    // Following
    private final ShipwrightTool followingTool;
    private final int followingOffset;

    // Constructor \\

    ShipwrightTab(
            String title,
            ShipwrightTool[] entryTools,
            int[] entryOptions,
            String[] entrySections,
            ShipwrightTool followingTool,
            int followingOffset) {

        // Identity
        this.title = title;

        // Entries
        this.entryTools = entryTools;
        this.entryOptions = entryOptions;
        this.entrySections = entrySections;

        // Following
        this.followingTool = followingTool;
        this.followingOffset = followingOffset;
    }

    // Lookup \\

    public int findEntry(ShipwrightTool tool, int option) {

        for (int i = 0; i < entryTools.length; i++)
            if (entryTools[i] == tool && entryOptions[i] == option)
                return i;

        return EngineSetting.INDEX_NOT_FOUND;
    }

    public boolean follows(ShipwrightTool tool, int option) {
        return followingTool == tool && option >= followingOffset;
    }

    public static ShipwrightTab of(ShipwrightTool tool, int option) {

        for (int i = 0; i < VALUES.length; i++)
            if (VALUES[i].findEntry(tool, option) != EngineSetting.INDEX_NOT_FOUND)
                return VALUES[i];

        for (int i = 0; i < VALUES.length; i++)
            if (VALUES[i].followingTool == tool)
                return VALUES[i];

        return HULL;
    }

    public ShipwrightTab next() {
        return VALUES[(ordinal() + 1) % VALUES.length];
    }

    // Accessible \\

    public String getTitle() {
        return title;
    }

    public int getEntryCount() {
        return entryTools.length;
    }

    public ShipwrightTool getEntryTool(int entry) {
        return entryTools[entry];
    }

    public int getEntryOption(int entry) {
        return entryOptions[entry];
    }

    public String getEntrySection(int entry) {
        return entrySections[entry];
    }

    public boolean hasFollowing() {
        return followingTool != null;
    }

    public ShipwrightTool getFollowingTool() {
        return followingTool;
    }

    public int getFollowingOffset() {
        return followingOffset;
    }

    public ShipwrightTool getFirstTool() {
        return entryTools.length > 0 ? entryTools[0] : followingTool;
    }
}
