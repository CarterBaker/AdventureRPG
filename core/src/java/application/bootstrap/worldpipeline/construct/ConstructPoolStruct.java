package application.bootstrap.worldpipeline.construct;

import engine.root.StructPackage;

public class ConstructPoolStruct extends StructPackage {

    /*
     * The constructs one draw picks among, name-sorted, with the running weight totals one roll picks among them with.
     * A ConstructTagStruct holds one for every architecture its constructs occur in.
     */

    // Pool
    private final ConstructHandle[] constructs;
    private final float[] cumulativeWeights;

    // Constructor \\

    public ConstructPoolStruct(ConstructHandle[] constructs, float[] cumulativeWeights) {

        // Pool
        this.constructs = constructs;
        this.cumulativeWeights = cumulativeWeights;
    }

    // Accessible \\

    public ConstructHandle[] getConstructs() {
        return constructs;
    }

    public float[] getCumulativeWeights() {
        return cumulativeWeights;
    }
}
