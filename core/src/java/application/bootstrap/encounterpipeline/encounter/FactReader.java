package application.bootstrap.encounterpipeline.encounter;

@FunctionalInterface
public interface FactReader {

    /*
     * Reads one fact of an encounter as a number: a count, an amount, a share, or 1 when it is so and 0 when it is not.
     * The reference is what the fact is of, as its resolver numbered it, or the reserved ID for a fact of nothing.
     */

    float read(EncounterTurnStruct encounterTurnStruct, int reference);
}
