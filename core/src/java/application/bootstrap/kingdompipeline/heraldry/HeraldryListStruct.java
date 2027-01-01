package application.bootstrap.kingdompipeline.heraldry;

import engine.root.StructPackage;
import engine.util.mathematics.extras.WeightedTableUtility;

public class HeraldryListStruct extends StructPackage {

    /*
     * One weighted list a part of a coat of arms is drawn from: the name of every entry and the value that goes with
     * it, the packed color of a tincture, or whether a division covers the middle of the field.
     */

    // Entries
    private final String[] names;
    private final int[] values;
    private final float[] cumulativeWeights;

    // Constructor \\

    public HeraldryListStruct(String[] names, int[] values, float[] cumulativeWeights) {

        // Entries
        this.names = names;
        this.values = values;
        this.cumulativeWeights = cumulativeWeights;
    }

    // Accessible \\

    public int pick(float roll) {
        return WeightedTableUtility.pick(cumulativeWeights, roll);
    }

    public String getName(int index) {
        return names[index];
    }

    public int getValue(int index) {
        return values[index];
    }
}
