package application.bootstrap.entitypipeline.possessionmanager;

import java.io.File;

import application.bootstrap.entitypipeline.possession.PossessionHandle;
import engine.root.EngineSetting;
import engine.root.LoaderPackage;
import engine.util.io.FileUtility;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;

class PossessionLoader extends LoaderPackage {

    /*
     * Scans the possession ARPG directory and loads every possession into
     * PossessionManager, one to a file, named by its path below the directory.
     * Supports on-demand loading by name, and requestAll() so PossessionManager
     * completes its palette before any resident comes into the world.
     */

    // Internal
    private File root;
    private PossessionManager possessionManager;
    private PossessionBuilder possessionBuilder;

    // File Registry
    private Object2ObjectOpenHashMap<String, File> possessionName2File;

    // Internal \\

    @Override
    protected void create() {
        this.possessionBuilder = create(PossessionBuilder.class);
    }

    @Override
    protected void get() {
        this.possessionManager = get(PossessionManager.class);
    }

    @Override
    protected void scan() {

        this.root = new File(EngineSetting.POSSESSION_PATH);
        this.possessionName2File = new Object2ObjectOpenHashMap<>();

        FileUtility.verifyDirectory(root, "Possession root directory not found: " + root.getAbsolutePath());

        for (File file : FileUtility.collectFiles(root, EngineSetting.ARPG_FILE_EXTENSIONS)) {
            String possessionName = FileUtility.getPathWithFileNameWithoutExtension(root, file);

            possessionName2File.put(possessionName, file);
            queueFile(file);
        }
    }

    // Load \\

    @Override
    protected void load(File file) {

        String possessionName = FileUtility.getPathWithFileNameWithoutExtension(root, file);
        PossessionHandle possessionHandle = possessionBuilder.build(file, possessionName);

        possessionManager.addPossessionHandle(possessionHandle);
    }

    // On-Demand \\

    void request(String possessionName) {

        if (possessionManager.hasPossession(possessionName))
            return;

        File file = possessionName2File.get(possessionName);

        if (file == null)
            throwException("On-demand possession load failed — no file found for: \"" + possessionName + "\"");

        request(file);
    }
}
