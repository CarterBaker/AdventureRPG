package application.bootstrap.universepipeline.particlemanager;

import java.io.File;

import application.bootstrap.universepipeline.UniverseSetting;
import application.bootstrap.universepipeline.particle.ParticleHandle;
import engine.root.EngineSetting;
import engine.root.LoaderPackage;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.io.FileUtility;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class ParticleLoader extends LoaderPackage {

    /*
     * Scans the particle ARPG directory and loads every particle into
     * ParticleManager. Each particle's name is mapped to its file during scan,
     * so a name asked for before the bootstrap batch reaches it loads its file
     * on demand.
     */

    // Internal
    private File root;
    private ParticleManager particleManager;
    private ParticleBuilder particleBuilder;

    // File Registry
    private Object2ObjectOpenHashMap<String, File> particleName2File;

    // Internal \\

    @Override
    protected void scan() {

        this.root = new File(EngineSetting.PARTICLE_PATH);
        this.particleName2File = new Object2ObjectOpenHashMap<>();

        FileUtility.verifyDirectory(root, "Particle directory not found: " + root.getAbsolutePath());

        for (File file : FileUtility.collectFiles(root, EngineSetting.ARPG_FILE_EXTENSIONS)) {
            mapNames(file);
            queueFile(file);
        }
    }

    @Override
    protected void create() {
        this.particleBuilder = create(ParticleBuilder.class);
    }

    @Override
    protected void get() {
        this.particleManager = get(ParticleManager.class);
    }

    // Load \\

    @Override
    protected void load(File file) {

        ObjectArrayList<ParticleHandle> particleHandles = particleBuilder.build(file);

        for (int i = 0; i < particleHandles.size(); i++)
            particleManager.addParticleHandle(particleHandles.get(i));
    }

    // On-Demand \\

    void request(String particleName) {

        File file = particleName2File.get(particleName);

        if (file == null)
            throwException("On-demand particle load failed — no file found for: \"" + particleName + "\"");

        request(file);
    }

    // Scan \\

    private void mapNames(File file) {

        ArpgArrayStruct particleArray = ArpgUtility.validateArray(ArpgUtility.loadObject(file),
                UniverseSetting.PARTICLE_KEY_PARTICLES);

        for (int i = 0; i < particleArray.size(); i++) {
            ArpgObjectStruct particleArpg = particleArray.get(i).getAsObject();

            particleName2File.put(ArpgUtility.validateString(particleArpg,
                    UniverseSetting.PARTICLE_KEY_NAME), file);
        }
    }
}
