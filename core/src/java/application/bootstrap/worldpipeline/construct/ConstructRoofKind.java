package application.bootstrap.worldpipeline.construct;

public enum ConstructRoofKind {

    /*
     * The shape a drawn roof is raised in over the cells painted for it. A
     * roof cell rises by its pitch for every cell it lies in from the nearest
     * edge it slopes down to: none for a flat roof, the one edge its turn
     * faces for a shed, the two eaves either side of a ridge running along
     * its turn for a gable, and every side for a hip. Each slope is listed as
     * a quarter turn from the roof's own, so every shape is laid by one rule.
     */

    FLAT(new int[0]),
    SHED(new int[] { 0 }),
    GABLE(new int[] { 1, 3 }),
    HIP(new int[] { 0, 1, 2, 3 });

    public static final ConstructRoofKind[] VALUES = values();

    // Slopes — the quarter turns, from the roof's own, toward each edge it slopes down to
    private final int[] slopeTurns;

    // Constructor \\

    ConstructRoofKind(int[] slopeTurns) {

        // Slopes
        this.slopeTurns = slopeTurns;
    }

    // Accessible \\

    public int getSlopeCount() {
        return slopeTurns.length;
    }

    public int getSlopeTurn(int index) {
        return slopeTurns[index];
    }
}
