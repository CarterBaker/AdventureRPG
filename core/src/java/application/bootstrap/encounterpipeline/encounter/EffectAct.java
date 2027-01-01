package application.bootstrap.encounterpipeline.encounter;

@FunctionalInterface
public interface EffectAct {

    /*
     * Carries out one effect of an encounter, as much of it as the amount says. The reference is what the effect is of,
     * as its resolver numbered it, or the reserved ID for an effect of nothing.
     */

    void act(EncounterTurnStruct encounterTurnStruct, int reference, float amount);
}
