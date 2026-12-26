package application.bootstrap.universepipeline.substance;

import application.bootstrap.progressionpipeline.util.ValueMapStruct;
import engine.root.DataPackage;

public class SubstanceData extends DataPackage {

    /*
     * Immutable definition of one thing the solid world is made of, a metal, a
     * mineral, a wood or a hide: the name it is shown by, how dense it is, in
     * tonnes to a cubic meter, and the atoms its particles come to, each with
     * its share of the weight. Its formula is that of its one particle, and
     * empty for a mixture. Owned by SubstanceHandle for
     * the engine lifetime.
     */

    // Identity
    private final String substanceName;
    private final short substanceID;
    private final String displayName;

    // Matter
    private final float density;
    private final ValueMapStruct atomsValueMapStruct;
    private final String formula;

    // Constructor \\

    public SubstanceData(
            String substanceName,
            short substanceID,
            String displayName,
            float density,
            ValueMapStruct atomsValueMapStruct,
            String formula) {

        // Identity
        this.substanceName = substanceName;
        this.substanceID = substanceID;
        this.displayName = displayName;

        // Matter
        this.density = density;
        this.atomsValueMapStruct = atomsValueMapStruct;
        this.formula = formula;
    }

    // Accessible \\

    public String getSubstanceName() {
        return substanceName;
    }

    public short getSubstanceID() {
        return substanceID;
    }

    public String getDisplayName() {
        return displayName;
    }

    public float getDensity() {
        return density;
    }

    public ValueMapStruct getAtoms() {
        return atomsValueMapStruct;
    }

    public String getFormula() {
        return formula;
    }
}
