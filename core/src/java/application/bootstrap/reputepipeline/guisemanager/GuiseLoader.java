package application.bootstrap.reputepipeline.guisemanager;

import java.io.File;

import engine.root.EngineSetting;
import engine.root.LoaderPackage;
import engine.util.io.FileUtility;

class GuiseLoader extends LoaderPackage {

    /*
     * Scans the guise ARPG directory and loads every guise into GuiseManager, one to a file, named by its path below
     * the directory.
     */

    // Internal
    private File root;
    private GuiseManager guiseManager;
    private GuiseBuilder guiseBuilder;

    // Internal \\

    @Override
    protected void scan() {

        this.root = new File(EngineSetting.GUISE_PATH);

        FileUtility.verifyDirectory(root, "Guise directory not found: " + root.getAbsolutePath());

        for (File file : FileUtility.collectFiles(root, EngineSetting.ARPG_FILE_EXTENSIONS))
            queueFile(file);
    }

    @Override
    protected void create() {
        this.guiseBuilder = create(GuiseBuilder.class);
    }

    @Override
    protected void get() {
        this.guiseManager = get(GuiseManager.class);
    }

    // Load \\

    @Override
    protected void load(File file) {
        guiseManager.addGuiseHandle(
                guiseBuilder.build(file, FileUtility.getPathWithFileNameWithoutExtension(root, file)));
    }
}
