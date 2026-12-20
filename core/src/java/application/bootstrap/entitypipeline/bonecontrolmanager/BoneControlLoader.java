package application.bootstrap.entitypipeline.bonecontrolmanager;

import java.io.File;

import application.bootstrap.entitypipeline.bonecontrol.BoneControlHandle;
import engine.root.EngineSetting;
import engine.root.LoaderPackage;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.io.FileUtility;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;

class BoneControlLoader extends LoaderPackage {

    /*
     * Scans the bone control ARPG directory and loads the controls of every
     * rig into BoneControlManager at bootstrap, each file named after the rig
     * it serves. A race that loads before the batch reaches its rig's file,
     * as one an NPC asks for while the managers awake, requests that file on
     * demand, so every race finds its rig's controls while it loads.
     */

    // Internal
    private File root;
    private BoneControlManager boneControlManager;
    private BoneControlBuilder boneControlBuilder;

    // File Registry
    private Object2ObjectOpenHashMap<String, File> rigName2File;

    // Internal \\

    @Override
    protected void scan() {

        this.root = new File(EngineSetting.BONE_CONTROL_PATH);
        this.rigName2File = new Object2ObjectOpenHashMap<>();

        FileUtility.verifyDirectory(root, "Bone control ARPG directory not found: " + root.getAbsolutePath());

        for (File file : FileUtility.collectFiles(root, EngineSetting.ARPG_FILE_EXTENSIONS)) {
            rigName2File.put(FileUtility.getPathWithFileNameWithoutExtension(root, file), file);
            queueFile(file);
        }
    }

    @Override
    protected void create() {
        this.boneControlBuilder = create(BoneControlBuilder.class);
    }

    @Override
    protected void get() {
        this.boneControlManager = get(BoneControlManager.class);
    }

    // Load \\

    @Override
    protected void load(File file) {

        String rigName = FileUtility.getPathWithFileNameWithoutExtension(root, file);
        BoneControlHandle boneControlHandle = boneControlBuilder.build(ArpgUtility.loadObject(file), rigName);

        boneControlManager.addBoneControlHandle(boneControlHandle);
    }

    // On-Demand \\

    void request(String rigName) {

        File file = rigName2File.get(rigName);

        if (file != null)
            request(file);
    }

    // Update \\

    void update(BoneControlHandle boneControlHandle, ArpgObjectStruct boneControlArpg, String rigName) {

        if (boneControlHandle == null) {
            boneControlManager.addBoneControlHandle(boneControlBuilder.build(boneControlArpg, rigName));
            return;
        }

        boneControlHandle.constructor(boneControlBuilder.parse(boneControlArpg, rigName,
                boneControlHandle.getBoneControlID()));
    }
}
