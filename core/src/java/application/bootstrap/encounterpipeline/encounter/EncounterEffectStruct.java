package application.bootstrap.encounterpipeline.encounter;

import engine.root.StructPackage;

public class EncounterEffectStruct extends StructPackage {

    /*
     * One thing an encounter or an answer brings about: the effect, what it is of, and how much of it. What it is of is
     * kept as written until every registry has loaded, then numbered once.
     */

    // Effect
    private final int effectID;
    private final String referenceName;
    private final float amount;

    // Link
    private int reference;

    // Constructor \\

    public EncounterEffectStruct(int effectID, String referenceName, float amount) {

        // Effect
        this.effectID = effectID;
        this.referenceName = referenceName;
        this.amount = amount;
    }

    // Management \\

    public void link(int reference) {
        this.reference = reference;
    }

    // Accessible \\

    public int getEffectID() {
        return effectID;
    }

    public String getReferenceName() {
        return referenceName;
    }

    public float getAmount() {
        return amount;
    }

    public int getReference() {
        return reference;
    }
}
