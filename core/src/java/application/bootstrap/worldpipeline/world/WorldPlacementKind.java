package application.bootstrap.worldpipeline.world;

public enum WorldPlacementKind {

    /*
     * What a hand-placed entry in a world's companion file stands up: a whole
     * settlement laid out around it, one construct on its own, or a camera
     * the main menu looks out from, which stands nothing up, so generation
     * never reads it and a change to it regenerates nothing.
     */

    SETTLEMENT(true),
    CONSTRUCT(true),
    CAMERA(false);

    // Values
    public static final WorldPlacementKind[] VALUES = values();

    // Internal
    private final boolean generated;

    // Constructor \\

    WorldPlacementKind(boolean generated) {
        this.generated = generated;
    }

    // Accessible \\

    public boolean isGenerated() {
        return generated;
    }
}
