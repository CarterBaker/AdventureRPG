package application.bootstrap.worldpipeline.layout;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.construct.ConstructType;

public enum LayoutPart {

    /*
     * One step a layout is planned through, each its own formula and branch,
     * run in the order the layout lists them: a centre construct placed by
     * its site rule; a round street ringing it, or ringing the heart at a
     * distance of its own; streets running out from the
     * heart, fanned around it or to one side, winding over the land or held
     * straight through it; one main street straight
     * through; a grid of streets, cut to a circle when it has a radius; lanes branching off the streets laid; an
     * approach winding from the streets up to a centre set apart; a curtain
     * wall with gates and towers; buildings bridged over the spokes; lots
     * lining every street, or only those within a band of distances from the
     * heart, stepped up slopes when terraced; trails out to
     * outposts; a dungeon's start piece, the passages cut on from it or, with
     * nothing before them, straight into the land, its growth, its end and its
     * caps; and what stands in the places its passages leave.
     * Each part names the keys a step of it may set, those it must, what it
     * needs from the steps before it, what it gives the steps after, and the
     * type of construct its roles draw.
     */

    CENTER(
            new String[] { WorldSetting.LAYOUT_KEY_ROLE, WorldSetting.LAYOUT_KEY_SITE },
            new String[] { WorldSetting.LAYOUT_KEY_ROLE },
            new LayoutProduct[] {},
            new LayoutProduct[] { LayoutProduct.CENTER },
            ConstructType.SIMPLE),
    RING(
            new String[] { WorldSetting.LAYOUT_KEY_RADIUS_BLOCKS },
            new String[] {},
            new LayoutProduct[] { LayoutProduct.CENTER },
            new LayoutProduct[] { LayoutProduct.STREETS },
            ConstructType.SIMPLE),
    SPOKES(
            new String[] {
                    WorldSetting.LAYOUT_KEY_COUNT, WorldSetting.LAYOUT_KEY_LENGTH_BLOCKS, WorldSetting.LAYOUT_KEY_BEND,
                    WorldSetting.LAYOUT_KEY_SPREAD_DEGREES, WorldSetting.LAYOUT_KEY_STRAIGHT },
            new String[] { WorldSetting.LAYOUT_KEY_COUNT, WorldSetting.LAYOUT_KEY_LENGTH_BLOCKS },
            new LayoutProduct[] {},
            new LayoutProduct[] { LayoutProduct.STREETS, LayoutProduct.SPOKES, LayoutProduct.EXITS },
            ConstructType.SIMPLE),
    AXIS(
            new String[] { WorldSetting.LAYOUT_KEY_LENGTH_BLOCKS, WorldSetting.LAYOUT_KEY_BEND },
            new String[] { WorldSetting.LAYOUT_KEY_LENGTH_BLOCKS },
            new LayoutProduct[] {},
            new LayoutProduct[] { LayoutProduct.STREETS, LayoutProduct.SPOKES, LayoutProduct.EXITS },
            ConstructType.SIMPLE),
    GRID(
            new String[] {
                    WorldSetting.LAYOUT_KEY_COUNT, WorldSetting.LAYOUT_KEY_SPACING_BLOCKS,
                    WorldSetting.LAYOUT_KEY_LENGTH_BLOCKS, WorldSetting.LAYOUT_KEY_RADIUS_BLOCKS },
            new String[] {
                    WorldSetting.LAYOUT_KEY_COUNT, WorldSetting.LAYOUT_KEY_SPACING_BLOCKS,
                    WorldSetting.LAYOUT_KEY_LENGTH_BLOCKS },
            new LayoutProduct[] {},
            new LayoutProduct[] { LayoutProduct.STREETS, LayoutProduct.SPOKES, LayoutProduct.EXITS },
            ConstructType.SIMPLE),
    LANES(
            new String[] { WorldSetting.LAYOUT_KEY_COUNT, WorldSetting.LAYOUT_KEY_LENGTH_BLOCKS,
                    WorldSetting.LAYOUT_KEY_BEND },
            new String[] { WorldSetting.LAYOUT_KEY_COUNT, WorldSetting.LAYOUT_KEY_LENGTH_BLOCKS },
            new LayoutProduct[] { LayoutProduct.STREETS },
            new LayoutProduct[] { LayoutProduct.STREETS },
            ConstructType.SIMPLE),
    APPROACH(
            new String[] { WorldSetting.LAYOUT_KEY_BEND },
            new String[] {},
            new LayoutProduct[] { LayoutProduct.CENTER, LayoutProduct.STREETS },
            new LayoutProduct[] { LayoutProduct.STREETS },
            ConstructType.SIMPLE),
    WALL(
            new String[] { WorldSetting.LAYOUT_KEY_RADIUS_BLOCKS, WorldSetting.LAYOUT_KEY_SPACING_BLOCKS },
            new String[] { WorldSetting.LAYOUT_KEY_RADIUS_BLOCKS },
            new LayoutProduct[] { LayoutProduct.STREETS },
            new LayoutProduct[] {},
            ConstructType.SIMPLE),
    OVERPASSES(
            new String[] { WorldSetting.LAYOUT_KEY_COUNT },
            new String[] { WorldSetting.LAYOUT_KEY_COUNT },
            new LayoutProduct[] { LayoutProduct.SPOKES },
            new LayoutProduct[] {},
            ConstructType.SIMPLE),
    LOTS(
            new String[] {
                    WorldSetting.LAYOUT_KEY_SETBACK_BLOCKS, WorldSetting.LAYOUT_KEY_MAX_LOTS,
                    WorldSetting.LAYOUT_KEY_FILL, WorldSetting.LAYOUT_KEY_ROLES, WorldSetting.LAYOUT_KEY_TERRACE,
                    WorldSetting.LAYOUT_KEY_FROM_BLOCKS, WorldSetting.LAYOUT_KEY_TO_BLOCKS },
            new String[] { WorldSetting.LAYOUT_KEY_MAX_LOTS, WorldSetting.LAYOUT_KEY_FILL },
            new LayoutProduct[] { LayoutProduct.STREETS },
            new LayoutProduct[] {},
            ConstructType.SIMPLE),
    TRAILS(
            new String[] { WorldSetting.LAYOUT_KEY_COUNT, WorldSetting.LAYOUT_KEY_LENGTH_BLOCKS,
                    WorldSetting.LAYOUT_KEY_CHANCE },
            new String[] { WorldSetting.LAYOUT_KEY_COUNT, WorldSetting.LAYOUT_KEY_LENGTH_BLOCKS },
            new LayoutProduct[] { LayoutProduct.EXITS },
            new LayoutProduct[] {},
            ConstructType.SIMPLE),
    DUNGEON_START(
            new String[] { WorldSetting.LAYOUT_KEY_ROLE },
            new String[] { WorldSetting.LAYOUT_KEY_ROLE },
            new LayoutProduct[] {},
            new LayoutProduct[] { LayoutProduct.DUNGEON },
            ConstructType.PARTIAL),
    DUNGEON_PASSAGE(
            new String[] {
                    WorldSetting.LAYOUT_KEY_ROLE, WorldSetting.LAYOUT_KEY_COUNT,
                    WorldSetting.LAYOUT_KEY_LENGTH_BLOCKS, WorldSetting.LAYOUT_KEY_BEND,
                    WorldSetting.LAYOUT_KEY_CHANCE },
            new String[] { WorldSetting.LAYOUT_KEY_ROLE, WorldSetting.LAYOUT_KEY_COUNT,
                    WorldSetting.LAYOUT_KEY_LENGTH_BLOCKS },
            new LayoutProduct[] {},
            new LayoutProduct[] { LayoutProduct.DUNGEON, LayoutProduct.STANDS },
            ConstructType.PASSAGE),
    DUNGEON_GROW(
            new String[] { WorldSetting.LAYOUT_KEY_FILL, WorldSetting.LAYOUT_KEY_COUNT,
                    WorldSetting.LAYOUT_KEY_CHANCE },
            new String[] { WorldSetting.LAYOUT_KEY_FILL, WorldSetting.LAYOUT_KEY_COUNT },
            new LayoutProduct[] { LayoutProduct.DUNGEON },
            new LayoutProduct[] {},
            ConstructType.PARTIAL),
    DUNGEON_END(
            new String[] { WorldSetting.LAYOUT_KEY_ROLE },
            new String[] { WorldSetting.LAYOUT_KEY_ROLE },
            new LayoutProduct[] { LayoutProduct.DUNGEON },
            new LayoutProduct[] {},
            ConstructType.PARTIAL),
    DUNGEON_CAP(
            new String[] { WorldSetting.LAYOUT_KEY_ROLE },
            new String[] { WorldSetting.LAYOUT_KEY_ROLE },
            new LayoutProduct[] { LayoutProduct.DUNGEON },
            new LayoutProduct[] {},
            ConstructType.PARTIAL),
    DUNGEON_LOTS(
            new String[] {
                    WorldSetting.LAYOUT_KEY_STAND, WorldSetting.LAYOUT_KEY_MAX_LOTS, WorldSetting.LAYOUT_KEY_FILL,
                    WorldSetting.LAYOUT_KEY_ROLES, WorldSetting.LAYOUT_KEY_CHANCE },
            new String[] { WorldSetting.LAYOUT_KEY_STAND, WorldSetting.LAYOUT_KEY_MAX_LOTS,
                    WorldSetting.LAYOUT_KEY_FILL },
            new LayoutProduct[] { LayoutProduct.STANDS },
            new LayoutProduct[] {},
            ConstructType.SIMPLE);

    // Values
    public static final LayoutPart[] VALUES = values();

    // Keys
    private final String[] keys;
    private final String[] requiredKeys;

    // Products
    private final int needs;
    private final int gives;

    // Draws
    private final ConstructType drawnType;

    // Constructor \\

    LayoutPart(
            String[] keys,
            String[] requiredKeys,
            LayoutProduct[] needs,
            LayoutProduct[] gives,
            ConstructType drawnType) {

        // Keys
        this.keys = keys;
        this.requiredKeys = requiredKeys;

        // Products
        this.needs = toBits(needs);
        this.gives = toBits(gives);

        // Draws
        this.drawnType = drawnType;
    }

    private static int toBits(LayoutProduct[] layoutProducts) {

        int bits = 0;

        for (LayoutProduct layoutProduct : layoutProducts)
            bits |= layoutProduct.getBit();

        return bits;
    }

    // Accessible \\

    public boolean readsKey(String key) {

        for (String readKey : keys)
            if (readKey.equals(key))
                return true;

        return false;
    }

    public String[] getRequiredKeys() {
        return requiredKeys;
    }

    public int getNeeds() {
        return needs;
    }

    public int getGives() {
        return gives;
    }

    public ConstructType getDrawnType() {
        return drawnType;
    }
}
