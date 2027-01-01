package application.bootstrap.kingdompipeline.governmentmanager;

import java.io.File;

import application.bootstrap.kingdompipeline.government.GovernmentHandle;
import engine.root.EngineSetting;
import engine.root.LoaderPackage;
import engine.util.io.FileUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class GovernmentLoader extends LoaderPackage {

    /*
     * Scans the government ARPG directory and loads every form of government into GovernmentManager at bootstrap.
     */

    // Internal
    private File root;
    private GovernmentManager governmentManager;
    private GovernmentBuilder governmentBuilder;

    // Internal \\

    @Override
    protected void scan() {

        this.root = new File(EngineSetting.GOVERNMENT_PATH);

        FileUtility.verifyDirectory(root, "Government directory not found: " + root.getAbsolutePath());

        for (File file : FileUtility.collectFiles(root, EngineSetting.ARPG_FILE_EXTENSIONS))
            queueFile(file);
    }

    @Override
    protected void create() {
        this.governmentBuilder = create(GovernmentBuilder.class);
    }

    @Override
    protected void get() {
        this.governmentManager = get(GovernmentManager.class);
    }

    // Load \\

    @Override
    protected void load(File file) {

        ObjectArrayList<GovernmentHandle> governments = governmentBuilder.build(file);

        for (int i = 0; i < governments.size(); i++)
            governmentManager.addGovernmentHandle(governments.get(i));
    }
}
