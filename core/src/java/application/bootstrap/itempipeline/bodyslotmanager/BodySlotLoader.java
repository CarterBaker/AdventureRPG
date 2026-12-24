package application.bootstrap.itempipeline.bodyslotmanager;

import java.io.File;

import application.bootstrap.itempipeline.bodyslot.BodySlotHandle;
import engine.root.EngineSetting;
import engine.root.LoaderPackage;
import engine.util.io.FileUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class BodySlotLoader extends LoaderPackage {

    /*
     * Scans the body slot ARPG directory and loads every slot into
     * BodySlotManager. The manager asks for every file at once the first time
     * a slot it does not hold is named, so a fit or a body may name its slots
     * before the bootstrap batch reaches the file.
     */

    // Internal
    private BodySlotManager bodySlotManager;
    private BodySlotBuilder bodySlotBuilder;

    // Internal \\

    @Override
    protected void scan() {

        File root = new File(EngineSetting.BODY_SLOT_PATH);

        FileUtility.verifyDirectory(root, "Body slot directory not found: " + root.getAbsolutePath());

        for (File file : FileUtility.collectFiles(root, EngineSetting.ARPG_FILE_EXTENSIONS))
            queueFile(file);
    }

    @Override
    protected void create() {
        this.bodySlotBuilder = create(BodySlotBuilder.class);
    }

    @Override
    protected void get() {
        this.bodySlotManager = get(BodySlotManager.class);
    }

    // Load \\

    @Override
    protected void load(File file) {

        ObjectArrayList<BodySlotHandle> bodySlots = bodySlotBuilder.build(file);

        for (int i = 0; i < bodySlots.size(); i++)
            bodySlotManager.addBodySlotHandle(bodySlots.get(i));
    }
}
