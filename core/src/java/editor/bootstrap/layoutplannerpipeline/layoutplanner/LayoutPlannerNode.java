package editor.bootstrap.layoutplannerpipeline.layoutplanner;

import application.bootstrap.worldpipeline.layout.LayoutKind;

public enum LayoutPlannerNode {

    /*
     * A layout as the Layout Planner shows it in the Layers tab: the layout
     * itself, the root, and under it one node for each stage the planner lays
     * it out in, each owning the fields that shape that stage, whether its
     * eye hides what it lays in the preview, whether its fields are the road
     * construct the preview draws rather than the layout's own file, and the
     * kind of layout whose formula has the stage, null for every kind. The
     * stages: Layout (how often it is chosen and how far it reaches), Ground
     * (the heights and slope it may stand on), Streets (its streets, how they
     * bend and the road it is linked by), Roads (the road construct each kind
     * of road is drawn as), Lots (its setback, how many buildings stand and
     * the roles they fill), Overpasses (how many buildings bridge its
     * streets), Wall (the curtain wall's ring and its towers' spacing),
     * Outposts (the outposts off its edge and the trails out to them) and
     * Dungeon (how many pieces it joins, how it branches, their roles).
     */

    LAYOUT("Layout", false, false, null),
    GROUND("Ground", false, false, null),
    STREETS("Streets", true, false, LayoutKind.VILLAGE),
    ROADS("Roads", false, true, LayoutKind.VILLAGE),
    LOTS("Lots", true, false, LayoutKind.VILLAGE),
    OVERPASSES("Overpasses", false, false, LayoutKind.VILLAGE),
    WALL("Wall", true, false, LayoutKind.VILLAGE),
    OUTPOSTS("Outposts", false, false, LayoutKind.VILLAGE),
    DUNGEON("Dungeon", false, false, LayoutKind.DUNGEON);

    // Display
    public final String displayName;
    public final boolean hideable;
    public final boolean editsRoad;
    public final LayoutKind kind;

    // Constructor \\

    LayoutPlannerNode(String displayName, boolean hideable, boolean editsRoad, LayoutKind kind) {

        this.displayName = displayName;
        this.hideable = hideable;
        this.editsRoad = editsRoad;
        this.kind = kind;
    }

    // Accessible \\

    public boolean shapes(LayoutKind shaped) {
        return kind == null || kind == shaped;
    }
}
