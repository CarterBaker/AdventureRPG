package application.bootstrap.universepipeline.particle;

import engine.root.DataPackage;
import engine.util.mathematics.vectors.Vector3;

public class ParticleData extends DataPackage {

    /*
     * Immutable definition of one kind of particle an atmosphere is mixed
     * from, a gas such as oxygen or methane, and how heavy it is, in grams per
     * mole, by the atoms it is built from. Its scattering is how strongly one
     * atmosphere of it throws red, green and blue light aside, which colors
     * the air of a planet seen from space. Owned by ParticleHandle for the
     * engine lifetime.
     */

    // Identity
    private final String particleName;
    private final short particleID;

    // Matter
    private final float molarMass;

    // Light
    private final Vector3 scattering;

    // Constructor \\

    public ParticleData(String particleName, short particleID, float molarMass, Vector3 scattering) {

        // Identity
        this.particleName = particleName;
        this.particleID = particleID;

        // Matter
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

    public float getMolarMass() {
        return molarMass;
    }

    public Vector3 getScattering() {
        return scattering;
    }
}
