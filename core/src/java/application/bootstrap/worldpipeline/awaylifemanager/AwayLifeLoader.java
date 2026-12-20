package application.bootstrap.worldpipeline.awaylifemanager;

import java.io.File;

import application.bootstrap.worldpipeline.awaylife.AwayLifeHandle;
import engine.root.EngineSetting;
import engine.root.LoaderPackage;
import engine.util.io.FileUtility;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;

class AwayLifeLoader extends LoaderPackage {

    /*
     * Scans the away life ARPG directory and loads every away life into
     * AwayLifeManager, one to a file, named by its path below the directory.
     * Supports on-demand loading by name, and requestAll() so AwayLifeManager
     * completes its palette before any character comes back to the world.
     */

    // Internal
    private File root;
    private AwayLifeManager awayLifeManager;
    private AwayLifeBuilder awayLifeBuilder;

    // File Registry
    private Object2ObjectOpenHashMap<String, File> awayLifeName2File;

    // Internal \\

    @Override
    protected void create() {
        this.awayLifeBuilder = create(AwayLifeBuilder.class);
    }

    @Override
    protected void get() {
        this.awayLifeManager = get(AwayLifeManager.class);
    }

    @Override
    protected void scan() {

        this.root = new File(EngineSetting.AWAY_LIFE_PATH);
        this.awayLifeName2File = new Object2ObjectOpenHashMap<>();

        FileUtility.verifyDirectory(root, "Away life root directory not found: " + root.getAbsolutePath());

        for (File file : FileUtility.collectFiles(root, EngineSetting.ARPG_FILE_EXTENSIONS)) {
            String awayLifeName = FileUtility.getPathWithFileNameWithoutExtension(root, file);

            awayLifeName2File.put(awayLifeName, file);
            queueFile(file);
        }
    }

    // Load \\

    @Override
    protected void load(File file) {

        String awayLifeName = FileUtility.getPathWithFileNameWithoutExtension(root, file);
        AwayLifeHandle awayLifeHandle = awayLifeBuilder.build(file, awayLifeName);

        awayLifeManager.addAwayLifeHandle(awayLifeHandle);
    }

    // On-Demand \\

    void request(String awayLifeName) {

        if (awayLifeManager.hasAwayLife(awayLifeName))
            return;

        File file = awayLifeName2File.get(awayLifeName);

        if (file == null)
            throwException("On-demand away life load failed — no file found for: \"" + awayLifeName + "\"");

        request(file);
    }
}
