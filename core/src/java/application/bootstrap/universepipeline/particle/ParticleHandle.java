package application.bootstrap.universepipeline.particle;

import application.bootstrap.progressionpipeline.util.ValueMapStruct;
import engine.root.HandlePackage;
import engine.util.mathematics.vectors.Vector3;

public class ParticleHandle extends HandlePackage {

    /*
     * Persistent reference to a loaded particle definition. Registered and
     * owned by ParticleManager. Delegates all accessors through ParticleData.
     */

    // Internal
    private ParticleData particleData;

    // Constructor \\

    public void constructor(ParticleData particleData) {

        // Internal
        this.particleData = particleData;
    }

    // Accessible \\

    public String getParticleName() {
        return particleData.getParticleName();
    }

    public short getParticleID() {
        return particleData.getParticleID();
    }

    public ValueMapStruct getAtoms() {
        return particleData.getAtoms();
    }

    public String getFormula() {
        return particleData.getFormula();
    }

    public float getMolarMass() {
        return particleData.getMolarMass();
    }

    public Vector3 getScattering() {
        return particleData.getScattering();
    }
}
