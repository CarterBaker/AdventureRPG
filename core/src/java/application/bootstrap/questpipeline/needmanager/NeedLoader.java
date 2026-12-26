package application.bootstrap.questpipeline.needmanager;

import java.io.File;

import application.bootstrap.questpipeline.need.NeedHandle;
import engine.root.EngineSetting;
import engine.root.LoaderPackage;
import engine.util.io.FileUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class NeedLoader extends LoaderPackage {

    /*
     * Scans the need ARPG directory and loads every kind of need into NeedManager at bootstrap.
     */

    // Internal
    private File root;
    private NeedManager needManager;
    private NeedBuilder needBuilder;

    // Internal \\

    @Override
    protected void scan() {

        this.root = new File(EngineSetting.NEED_PATH);

        FileUtility.verifyDirectory(root, "Need directory not found: " + root.getAbsolutePath());

        for (File file : FileUtility.collectFiles(root, EngineSetting.ARPG_FILE_EXTENSIONS))
            queueFile(file);
    }

    @Override
    protected void create() {
        this.needBuilder = create(NeedBuilder.class);
    }

    @Override
    protected void get() {
        this.needManager = get(NeedManager.class);
    }

    // Load \\

    @Override
    protected void load(File file) {

        ObjectArrayList<NeedHandle> needs = needBuilder.build(file);

        for (int i = 0; i < needs.size(); i++)
            needManager.addNeedHandle(needs.get(i));
    }
}
