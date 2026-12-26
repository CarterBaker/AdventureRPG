package editor.bootstrap.layoutplannerpipeline.layoutplanner;

import application.bootstrap.worldpipeline.layout.LayoutPart;

public enum LayoutPlannerLayer {

    /*
     * What the Layout Planner's preview can hide: the roads and streets laid,
     * the passages cut, the walls raised, and the buildings stood on lots. A step's eye in the
     * Layers tab hides or shows what its part lays, shared by every step of
     * the same layer; a part that lays none of them has no eye.
     */

    STREETS,
    PASSAGES,
    WALL,
    LOTS;

    // Accessible \\

    public static LayoutPlannerLayer of(LayoutPart part) {
        return switch (part) {
            case RING, SPOKES, AXIS, GRID, LANES, APPROACH, TRAILS -> STREETS;
            case WALL -> WALL;
            case CENTER, OVERPASSES, LOTS, DUNGEON_START, DUNGEON_GROW, DUNGEON_END, DUNGEON_CAP, DUNGEON_LOTS -> LOTS;
            case DUNGEON_PASSAGE -> PASSAGES;
        };
    }
}
