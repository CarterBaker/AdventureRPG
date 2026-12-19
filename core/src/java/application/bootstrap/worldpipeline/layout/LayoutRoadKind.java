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

    private static final LayoutRoadKind[] VALUES = values();

    private final String tag;

    LayoutRoadKind(String tag) {
        this.tag = tag;
    }

    public String getTag() {
        return tag;
    }

    // The kind laid where no road construct carries this one's tag, null past the street
    public LayoutRoadKind getFallback() {
        return ordinal() > 0 ? VALUES[ordinal() - 1] : null;
    }
}
