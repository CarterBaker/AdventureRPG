package application.bootstrap.worldpipeline.layout;

import application.bootstrap.worldpipeline.WorldSetting;

public enum LayoutRoadKind {

    /*
     * Which kind of road a stretch of a layout is laid with: the streets
     * within a settlement, the roads that join the larger ones, and the paths
     * that join the small ones and wander off to farms, towers and dead ends.
     * Each is drawn from the road constructs carrying its tag, a kind none
     * carries falling back to the kind before it, a path to a road and a road
     * to a street.
     */

    STREET(WorldSetting.CONSTRUCT_TAG_STREET),
    ROAD(WorldSetting.CONSTRUCT_TAG_ROAD),
    PATH(WorldSetting.CONSTRUCT_TAG_PATH);

    // Values
    private static final LayoutRoadKind[] VALUES = values();

    // Tag
    private final String tag;

    // Constructor \\

    LayoutRoadKind(String tag) {
        this.tag = tag;
    }

    // Accessible \\

    public String getTag() {
        return tag;
    }

    public LayoutRoadKind getFallback() {
        return ordinal() > 0 ? VALUES[ordinal() - 1] : null;
    }
}
