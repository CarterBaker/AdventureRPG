package application.bootstrap.kingdompipeline.heraldrymanager;

import java.io.File;

import engine.root.EngineSetting;
import engine.root.LoaderPackage;
import engine.util.io.FileUtility;

class HeraldryLoader extends LoaderPackage {

    /*
     * Scans the heraldry ARPG directory and loads every heraldry into HeraldryManager at bootstrap, each named by its
     * path.
     */

    // Internal
    private File root;
    private HeraldryManager heraldryManager;
    private HeraldryBuilder heraldryBuilder;

    // Internal \\

    @Override
    protected void scan() {

        this.root = new File(EngineSetting.HERALDRY_PATH);

        FileUtility.verifyDirectory(root, "Heraldry directory not found: " + root.getAbsolutePath());

        for (File file : FileUtility.collectFiles(root, EngineSetting.ARPG_FILE_EXTENSIONS))
            queueFile(file);
    }

    @Override
    protected void create() {
        this.heraldryBuilder = create(HeraldryBuilder.class);
    }

    @Override
    protected void get() {
        this.heraldryManager = get(HeraldryManager.class);
    }

    // Load \\

    @Override
    protected void load(File file) {
        heraldryManager.addHeraldryHandle(heraldryBuilder.build(file, root));
    }
}
