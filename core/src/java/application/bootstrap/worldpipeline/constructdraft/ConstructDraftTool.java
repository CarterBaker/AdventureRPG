package application.bootstrap.worldpipeline.constructdraft;

public enum ConstructDraftTool {

    /*
     * The tools of the structure drafting table. A painted tool lays its
     * layer cell by cell as the cursor is dragged, never more than the one
     * cell a click strikes; a placed tool sets one thing down where the
     * stroke begins. The roof paints the cells of a roof of the kind, pitch
     * and turn in hand; wear crumbles cells by the amount in hand. An
     * authoring tool is the editor's alone: wear decides how a structure
     * crumbles and fill marks a piece of furniture with what the generated
     * world sets out on it, so the player's table never offers either and
     * builds exactly what is drawn, its furniture empty.
     */

    FLOOR(ConstructDraftLayer.FLOORS, true, false),
    WALL(ConstructDraftLayer.WALLS, true, false),
    HALF_WALL(ConstructDraftLayer.HALF_WALLS, true, false),
    RAILING(ConstructDraftLayer.RAILINGS, true, false),
    WINDOW(ConstructDraftLayer.WINDOWS, true, false),
    DOORWAY(ConstructDraftLayer.DOORWAYS, true, false),
    STAIR(ConstructDraftLayer.STAIRS, false, false),
    ROOF(null, true, false),
    FURNITURE(null, false, false),
    WEAR(ConstructDraftLayer.WEAR, true, true),
    FILL(null, false, true);

    // Values
    public static final ConstructDraftTool[] VALUES = values();

    // Internal
    private final ConstructDraftLayer layer;
    private final boolean painted;
    private final boolean authoring;

    // Constructor \\

    ConstructDraftTool(ConstructDraftLayer layer, boolean painted, boolean authoring) {

        this.layer = layer;
        this.painted = painted;
        this.authoring = authoring;
    }

    // Accessible \\

    public ConstructDraftLayer getLayer() {
        return layer;
    }

    public boolean isPainted() {
        return painted;
    }

    public boolean isAuthoring() {
        return authoring;
    }
}
