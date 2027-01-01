package application.bootstrap.universepipeline.particlemanager;

import application.bootstrap.universepipeline.particle.ParticleHandle;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.registry.RegistryUtility;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.shorts.ShortArrayList;

public class ParticleManager extends ManagerPackage {

    /*
     * Owns the particle palette, what every atmosphere and every substance is mixed from: the gases bodies breathe or
     * are poisoned by, the minerals of the ground, the stuff of wood and hide. IDs are assigned in registration order,
     * and a name declared twice is rejected. Also names every particle an atom is found in, which is what can be drawn
     * out of an atmosphere for it.
     */

    // Palette
    private Object2IntOpenHashMap<String> particleName2ParticleID;
    private ObjectArrayList<ParticleHandle> particleID2ParticleHandle;

    // Internal \\

    @Override
    protected void create() {

        // Palette
        this.particleName2ParticleID = RegistryUtility.createNameIndex();
        this.particleID2ParticleHandle = RegistryUtility.createPalette();
        create(ParticleLoader.class);
    }

    @Override
    protected void awake() {
        internalLoader.requestAll();
    }

    // Management \\

    short registerParticleName(String particleName) {
        return (short) RegistryUtility.registerID(
                particleName2ParticleID, particleID2ParticleHandle, particleName,
                EngineSetting.REGISTRY_SHORT_ID_COUNT);
    }

    void addParticleHandle(ParticleHandle particleHandle) {

        short particleID = particleHandle.getParticleID();

        if (particleID2ParticleHandle.get(particleID) != null)
            throwException("Duplicate particle name: '" + particleHandle.getParticleName()
                    + "' is declared more than once — every particle name must be unique");

        particleID2ParticleHandle.set(particleID, particleHandle);
    }

    // Atoms \\

    public short[] collectParticleIDsHoldingAtom(short atomID) {

        if (internalLoader != null)
            internalLoader.requestAll();

        ShortArrayList particleIDs = new ShortArrayList();

        for (int i = 1; i < particleID2ParticleHandle.size(); i++)
            if (particleID2ParticleHandle.get(i).getAtoms().find(atomID, 0f) > 0f)
                particleIDs.add((short) i);

        return particleIDs.toShortArray();
    }

    // Accessible \\

    public boolean hasParticle(String particleName) {
        return RegistryUtility.getHandle(
                particleName2ParticleID, particleID2ParticleHandle, particleName) != null;
    }

    public short getParticleIDFromParticleName(String particleName) {

        if (!hasParticle(particleName) && internalLoader != null)
            ((ParticleLoader) internalLoader).request(particleName);

        if (!hasParticle(particleName))
            throwException("Particle not found after load: \"" + particleName + "\"");

        return (short) particleName2ParticleID.getInt(particleName);
    }

    public ParticleHandle getParticleHandleFromParticleID(short particleID) {

        ParticleHandle particleHandle = RegistryUtility.getHandle(particleID2ParticleHandle, particleID);

        if (particleHandle == null)
            throwException("Particle ID not found: " + particleID);

        return particleHandle;
    }
}
