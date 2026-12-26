package application.bootstrap.universepipeline.particle;

import application.bootstrap.progressionpipeline.util.ValueMapStruct;
import engine.root.DataPackage;
import engine.util.mathematics.vectors.Vector3;

public class ParticleData extends DataPackage {

    /*
     * Immutable definition of one kind of particle, which atmospheres and
     * substances alike are mixed from, a gas such as oxygen or a mineral such
     * as hematite: the atoms it is built from, each with its share of the
     * particle's weight, the formula they are written as, and how heavy it is,
     * in grams per mole. Its scattering is how strongly one atmosphere of it
     * throws red, green and blue light aside, which colors the air of a planet
     * seen from space, and nothing for a particle no air holds. Owned by
     * ParticleHandle for the engine lifetime.
     */

    // Identity
    private final String particleName;
    private final short particleID;

    // Matter
    private final ValueMapStruct atomsValueMapStruct;
    private final String formula;
    private final float molarMass;

    // Light
    private final Vector3 scattering;

    // Constructor \\

    public ParticleData(
            String particleName,
            short particleID,
            ValueMapStruct atomsValueMapStruct,
            String formula,
            float molarMass,
            Vector3 scattering) {

        // Identity
        this.particleName = particleName;
        this.particleID = particleID;

        // Matter
        this.atomsValueMapStruct = atomsValueMapStruct;
        this.formula = formula;
        this.molarMass = molarMass;

        // Light
        this.scattering = scattering;
    }

    // Accessible \\

    public String getParticleName() {
        return particleName;
    }

    public short getParticleID() {
        return particleID;
    }

    public ValueMapStruct getAtoms() {
        return atomsValueMapStruct;
    }

    public String getFormula() {
        return formula;
    }

    public float getMolarMass() {
        return molarMass;
    }

    public Vector3 getScattering() {
        return scattering;
    }
}
