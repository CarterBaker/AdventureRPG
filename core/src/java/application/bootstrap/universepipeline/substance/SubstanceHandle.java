package application.bootstrap.universepipeline.substance;

import application.bootstrap.progressionpipeline.util.ValueMapStruct;
import engine.root.HandlePackage;

public class SubstanceHandle extends HandlePackage {

    /*
     * Persistent reference to a loaded substance definition. Registered and
     * owned by SubstanceManager. Delegates all accessors through
     * SubstanceData.
     */

    // Internal
    private SubstanceData substanceData;

    // Constructor \\

    public void constructor(SubstanceData substanceData) {

        // Internal
        this.substanceData = substanceData;
    }

    // Accessible \\

    public String getSubstanceName() {
        return substanceData.getSubstanceName();
    }

    public short getSubstanceID() {
        return substanceData.getSubstanceID();
    }

    public String getDisplayName() {
        return substanceData.getDisplayName();
    }

    public float getDensity() {
        return substanceData.getDensity();
    }

    public ValueMapStruct getAtoms() {
        return substanceData.getAtoms();
    }

    public String getFormula() {
        return substanceData.getFormula();
    }

    public boolean hasFormula() {
        return !substanceData.getFormula().isEmpty();
    }
}
