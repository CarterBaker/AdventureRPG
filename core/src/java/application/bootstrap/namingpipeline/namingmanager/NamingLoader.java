package application.bootstrap.namingpipeline.namingmanager;

import java.io.File;

import engine.root.EngineSetting;
import engine.root.LoaderPackage;
import engine.util.io.FileUtility;

class NamingLoader extends LoaderPackage {

    /*
     * Scans the naming ARPG directory and loads every naming into NamingManager at bootstrap, each named by its path.
     */

    // Internal
    private File root;
    private NamingManager namingManager;
    private NamingBuilder namingBuilder;

    // Internal \\

    @Override
    protected void scan() {

        this.root = new File(EngineSetting.NAMING_PATH);

        FileUtility.verifyDirectory(root, "Naming directory not found: " + root.getAbsolutePath());

        for (File file : FileUtility.collectFiles(root, EngineSetting.ARPG_FILE_EXTENSIONS))
            queueFile(file);
    }

    @Override
    protected void create() {
        this.namingBuilder = create(NamingBuilder.class);
    }

    @Override
    protected void get() {
        this.namingManager = get(NamingManager.class);
    }

    // Load \\

    @Override
    protected void load(File file) {
        namingManager.addNamingHandle(namingBuilder.build(file, root));
    }
}
