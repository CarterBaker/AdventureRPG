package application.bootstrap.encounterpipeline.encounter;

import engine.root.StructPackage;

public class EncounterFactStruct extends StructPackage {

    /*
     * One thing that must be so for an encounter or an answer: the fact asked about, what it is of, and the least and
     * the most it may come to. What it is of is kept as written until every registry has loaded, then numbered once.
     */

    // Fact
    private final int factID;
    private final String referenceName;
    private final float min;
    private final float max;

    // Link
    private int reference;

    // Constructor \\

    public EncounterFactStruct(int factID, String referenceName, float min, float max) {

        // Fact
        this.factID = factID;
        this.referenceName = referenceName;
        this.min = min;
        this.max = max;
    }

    // Management \\

    public void link(int reference) {
        this.reference = reference;
    }

    // Accessible \\

    public boolean isMet(float value) {
        return value >= min && value <= max;
    }

    public int getFactID() {
        return factID;
    }

    public String getReferenceName() {
        return referenceName;
    }

    public int getReference() {
        return reference;
    }
}
