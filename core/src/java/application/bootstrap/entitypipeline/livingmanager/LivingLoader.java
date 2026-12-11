package application.bootstrap.entitypipeline.livingmanager;

import java.io.File;

import application.bootstrap.entitypipeline.living.LivingHandle;
import engine.root.EngineSetting;
import engine.root.LoaderPackage;
import engine.util.io.FileUtility;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;

class LivingLoader extends LoaderPackage {

    /*
     * Scans the living ARPG directory and loads every living into
     * LivingManager, one to a file, named by its path below the directory.
     * Supports on-demand loading by name, and requestAll() so LivingManager
     * completes its palette before any resident comes into the world.
     */

    // Internal
    private File root;
    private LivingManager livingManager;
    private LivingBuilder internalBuilder;

    // File Registry
    private Object2ObjectOpenHashMap<String, File> livingName2File;

    // Base \\

    @Override
    protected void create() {
        this.internalBuilder = create(LivingBuilder.class);
    }

    @Override
    protected void get() {
        this.livingManager = get(LivingManager.class);
    }

    @Override
    protected void scan() {

        this.root = new File(EngineSetting.LIVING_PATH);
        this.livingName2File = new Object2ObjectOpenHashMap<>();

        FileUtility.verifyDirectory(root, "Living root directory not found: " + root.getAbsolutePath());

        for (File file : FileUtility.collectFiles(root, EngineSetting.ARPG_FILE_EXTENSIONS)) {
            String livingName = FileUtility.getPathWithFileNameWithoutExtension(root, file);
            livingName2File.put(livingName, file);
            queueFile(file);
        }
    }

    // Load \\

    @Override
    protected void load(File file) {

        String livingName = FileUtility.getPathWithFileNameWithoutExtension(root, file);
        LivingHandle livingHandle = internalBuilder.build(file, livingName);

        livingManager.addLivingHandle(livingHandle);
    }

    // On-Demand \\

    void request(String livingName) {

        if (livingManager.hasLiving(livingName))
            return;

        File file = livingName2File.get(livingName);

        if (file == null)
            throwException("On-demand living load failed — no file found for: \"" + livingName + "\"");

        request(file);
    }
}
