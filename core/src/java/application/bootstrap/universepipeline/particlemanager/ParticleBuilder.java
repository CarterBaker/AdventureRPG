package application.bootstrap.universepipeline.particlemanager;

import java.io.File;

import application.bootstrap.universepipeline.UniverseSetting;
import application.bootstrap.universepipeline.atommanager.AtomManager;
import application.bootstrap.universepipeline.particle.ParticleData;
import application.bootstrap.universepipeline.particle.ParticleHandle;
import application.bootstrap.universepipeline.util.PlanetArpgUtility;
import engine.root.BuilderPackage;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class ParticleBuilder extends BuilderPackage {

    /*
     * Parses particle ARPG files and builds ParticleHandle instances. Each
     * file lists its particles under a "particles" array, each named by its
     * "name" field with the "atoms" it is built from, each an "atom" and its
     * "count", whose masses add up to its own, and how strongly it scatters
     * red, green and blue light. Bootstrap-only.
     */

    // Internal
    private AtomManager atomManager;
    private ParticleManager particleManager;

    // Internal \\

    @Override
    protected void get() {

        this.atomManager = get(AtomManager.class);
        this.particleManager = get(ParticleManager.class);
    }

    // Build \\

    ObjectArrayList<ParticleHandle> build(File arpgFile) {

        ArpgObjectStruct rootArpg = ArpgUtility.loadObject(arpgFile);
        ArpgArrayStruct particleArray = ArpgUtility.validateArray(rootArpg,
                UniverseSetting.PARTICLE_KEY_PARTICLES);
        ObjectArrayList<ParticleHandle> particleHandles = new ObjectArrayList<>();

        for (int i = 0; i < particleArray.size(); i++)
            particleHandles.add(parseParticle(particleArray.get(i).getAsObject()));

        return particleHandles;
    }

    // Parse \\

    private ParticleHandle parseParticle(ArpgObjectStruct particleArpg) {

        String particleName = ArpgUtility.validateString(particleArpg, UniverseSetting.PARTICLE_KEY_NAME);
        short particleID = particleManager.registerParticleName(particleName);
        Vector3 scattering = PlanetArpgUtility.parseColor(particleArpg, UniverseSetting.PARTICLE_KEY_SCATTERING);
        ParticleHandle particleHandle = create(ParticleHandle.class);

        particleHandle.constructor(new ParticleData(
                particleName, particleID, parseMolarMass(particleArpg), scattering));

        return particleHandle;
    }

    private float parseMolarMass(ArpgObjectStruct particleArpg) {

        ArpgArrayStruct atomsArpg = ArpgUtility.validateArray(particleArpg, UniverseSetting.PARTICLE_KEY_ATOMS);
        float molarMass = 0f;

        for (int i = 0; i < atomsArpg.size(); i++) {

            ArpgObjectStruct atomArpg = atomsArpg.get(i).getAsObject();
            short atomID = atomManager.getAtomIDFromAtomName(
                    ArpgUtility.validateString(atomArpg, UniverseSetting.PARTICLE_KEY_ATOM));

            molarMass += atomManager.getAtomHandleFromAtomID(atomID).getMass()
                    * ArpgUtility.validateInt(atomArpg, UniverseSetting.PARTICLE_KEY_COUNT);
        }

        return molarMass;
    }
}
