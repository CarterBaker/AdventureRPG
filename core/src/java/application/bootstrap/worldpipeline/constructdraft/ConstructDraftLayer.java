package application.bootstrap.worldpipeline.constructdraft;

public enum ConstructDraftLayer {

    /*
     * The layers of cells a storey of a drawn structure holds, each kept
     * under its key in the drawing a construct builds from
     * (ConstructDrawingBranch), in the order the sheet draws them. A cell of
     * the stairs keeps its turn and a worn cell how worn it is.
     */

    FLOORS("floors"),
    WALLS("walls"),
    HALF_WALLS("half_walls"),
    RAILINGS("railings"),
    WINDOWS("windows"),
    DOORWAYS("doorways"),
    STAIRS("stairs"),
    WEAR("wear");

    // Values
    public static final ConstructDraftLayer[] VALUES = values();

    // Internal
    private final String key;

    // Constructor \\

    ConstructDraftLayer(String key) {
        this.key = key;
    }

    // Accessible \\

    public String getKey() {
        return key;
    }
}
