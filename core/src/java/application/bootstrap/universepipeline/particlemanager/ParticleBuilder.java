package application.bootstrap.universepipeline.particlemanager;

import java.io.File;

import application.bootstrap.progressionpipeline.util.ValueMapStruct;
import application.bootstrap.universepipeline.UniverseSetting;
import application.bootstrap.universepipeline.atom.AtomHandle;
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
     * "count", whose masses add up to its own and whose symbols, in the order
     * listed, spell its formula. A gas also names its "scattering", how
     * strongly it throws red, green and blue light aside. Bootstrap-only.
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
        ArpgArrayStruct atomsArpg = ArpgUtility.validateArray(particleArpg, UniverseSetting.PARTICLE_KEY_ATOMS);
        short[] atomIDs = new short[atomsArpg.size()];
        float[] shares = new float[atomsArpg.size()];
        StringBuilder stringBuilder = new StringBuilder();
        float molarMass = 0f;

        for (int i = 0; i < atomIDs.length; i++) {

            ArpgObjectStruct atomArpg = atomsArpg.get(i).getAsObject();
            AtomHandle atomHandle = atomManager.getAtomHandleFromAtomID(atomManager.getAtomIDFromAtomName(
                    ArpgUtility.validateString(atomArpg, UniverseSetting.PARTICLE_KEY_ATOM)));
            int count = ArpgUtility.validateInt(atomArpg, UniverseSetting.PARTICLE_KEY_COUNT);

            atomIDs[i] = atomHandle.getAtomID();
            shares[i] = atomHandle.getMass() * count;
            molarMass += shares[i];
            stringBuilder.append(atomHandle.getSymbol());

            if (count > 1)
                stringBuilder.append(count);
        }

        for (int i = 0; i < shares.length; i++)
            shares[i] /= molarMass;

        ParticleHandle particleHandle = create(ParticleHandle.class);

        particleHandle.constructor(new ParticleData(
                particleName, particleID, new ValueMapStruct(atomIDs, shares), stringBuilder.toString(), molarMass,
                parseScattering(particleArpg)));

        return particleHandle;
    }

    private Vector3 parseScattering(ArpgObjectStruct particleArpg) {
        return particleArpg.has(UniverseSetting.PARTICLE_KEY_SCATTERING)
                ? PlanetArpgUtility.parseColor(particleArpg, UniverseSetting.PARTICLE_KEY_SCATTERING)
                : new Vector3();
    }
}
