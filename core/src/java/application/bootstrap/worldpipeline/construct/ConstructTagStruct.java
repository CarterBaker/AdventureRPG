package application.bootstrap.worldpipeline.construct;

import engine.root.StructPackage;

public class ConstructTagStruct extends StructPackage {

    /*
     * Every construct of one type carrying one tag, name-sorted, with the
     * running weight totals one roll picks among them with. ConstructManager
     * builds one per type and tag each time the palette changes, so a layout
     * asking for a role draws from every construct carrying it.
     */

    // Pool
    private final ConstructHandle[] constructs;
    private final float[] cumulativeWeights;

    // Constructor \\

    public ConstructTagStruct(ConstructHandle[] constructs, float[] cumulativeWeights) {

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
