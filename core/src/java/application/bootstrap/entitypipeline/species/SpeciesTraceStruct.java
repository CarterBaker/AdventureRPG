package application.bootstrap.entitypipeline.species;

import engine.root.StructPackage;

public class SpeciesTraceStruct extends StructPackage {

    /*
     * One particle a body answers to and the partial pressure of it, in
     * pascals, where the answer turns: the least it can live on for the one it
     * breathes, the most it bears for one that poisons it.
     */

    // Internal
    private final short particleID;
    private final float partialPressure;

    // Constructor \\

    public SpeciesTraceStruct(short particleID, float partialPressure) {

        // Internal
        this.particleID = particleID;
        this.partialPressure = partialPressure;
    }

    // Accessible \\

    public short getParticleID() {
        return particleID;
    }

    public float getPartialPressure() {
        return partialPressure;
    }
}
