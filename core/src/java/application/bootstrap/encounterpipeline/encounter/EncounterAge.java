package application.bootstrap.encounterpipeline.encounter;

public enum EncounterAge {

    /*
     * Whom an encounter may come of by age: GROWN beings only, YOUNG ones only, or ANY.
     */

    GROWN,
    YOUNG,
    ANY;

    // Accessible \\

    public boolean admits(boolean young) {
        return this == ANY || young == (this == YOUNG);
    }
}
