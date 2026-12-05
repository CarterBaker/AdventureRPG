package editor.bootstrap.layoutplannerpipeline.layoutplanner;

import application.bootstrap.worldpipeline.layout.LayoutKind;

public enum LayoutPlannerNode {

    /*
     * A layout as the Layout Planner shows it in the Layers tab: the layout
     * itself, the root, and under it one node for each stage the planner lays
     * it out in, each owning the fields that shape that stage, whether its
     * eye hides what it lays in the preview, whether its fields are the road
     * construct the preview draws rather than the layout's own file, and the
     * kind of layout whose formula has the stage, null for every kind.
     */

    LAYOUT("Layout", false, false, null), // How often it is chosen and how far it reaches
    GROUND("Ground", false, false, null), // The heights and slope of the ground it may stand on
    STREETS("Streets", true, false, LayoutKind.VILLAGE), // Its streets, how they bend and the road it is linked by
    ROADS("Roads", false, true, LayoutKind.VILLAGE), // The road construct each kind of road is drawn as
    LOTS("Lots", true, false, LayoutKind.VILLAGE), // Its setback, how many buildings stand and the roles they fill
    OVERPASSES("Overpasses", false, false, LayoutKind.VILLAGE), // How many buildings bridge its streets
    WALL("Wall", true, false, LayoutKind.VILLAGE), // The curtain wall's ring and the spacing of its towers
    OUTPOSTS("Outposts", false, false, LayoutKind.VILLAGE), // The outposts off its edge and the trails out to them
    DUNGEON("Dungeon", false, false, LayoutKind.DUNGEON); // How many pieces it joins, how it branches, their roles

    public final String displayName;
    public final boolean hideable;
    public final boolean editsRoad;
    public final LayoutKind kind;

    LayoutPlannerNode(String displayName, boolean hideable, boolean editsRoad, LayoutKind kind) {
        this.displayName = displayName;
        this.hideable = hideable;
        this.editsRoad = editsRoad;
        this.kind = kind;
    }

    // Whether a layout of a kind is planned through this stage
    public boolean shapes(LayoutKind shaped) {
        return kind == null || kind == shaped;
    }
}
