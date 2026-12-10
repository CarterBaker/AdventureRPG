package application.bootstrap.dialoguepipeline.quickreplymanager;

import java.io.File;

import application.bootstrap.dialoguepipeline.quickreply.QuickReplyHandle;
import engine.root.EngineSetting;
import engine.root.LoaderPackage;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.io.FileUtility;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class QuickReplyLoader extends LoaderPackage {

    /*
     * Scans the quick reply ARPG directory and loads every quick reply into
     * QuickReplyManager. Each quick reply's name is mapped to its file during
     * scan, so a name asked for before the bootstrap batch reaches it loads
     * its file on demand.
     */

    // Internal
    private File root;
    private QuickReplyManager quickReplyManager;
    private QuickReplyBuilder internalBuilder;

    // File Registry
    private Object2ObjectOpenHashMap<String, File> quickReplyName2File;

    // Base \\

    @Override
    protected void scan() {

        this.root = new File(EngineSetting.QUICK_REPLY_PATH);
        this.quickReplyName2File = new Object2ObjectOpenHashMap<>();

        FileUtility.verifyDirectory(root, "Quick reply directory not found: " + root.getAbsolutePath());

        for (File file : FileUtility.collectFiles(root, EngineSetting.ARPG_FILE_EXTENSIONS)) {
            mapNames(file);
            queueFile(file);
        }
    }

    @Override
    protected void create() {
        this.internalBuilder = create(QuickReplyBuilder.class);
    }

    @Override
    protected void get() {
        this.quickReplyManager = get(QuickReplyManager.class);
    }

    // Scan \\

    private void mapNames(File file) {

        ArpgArrayStruct quickReplyArray = ArpgUtility.validateArray(ArpgUtility.loadObject(file), "quick_replies");

        for (int i = 0; i < quickReplyArray.size(); i++) {
            ArpgObjectStruct quickReplyArpg = quickReplyArray.get(i).getAsObject();
            quickReplyName2File.put(ArpgUtility.validateString(quickReplyArpg, "name"), file);
        }
    }

    // Load \\

    @Override
    protected void load(File file) {

        ObjectArrayList<QuickReplyHandle> quickReplies = internalBuilder.build(file);

        for (int i = 0; i < quickReplies.size(); i++)
            quickReplyManager.addQuickReplyHandle(quickReplies.get(i));
    }

    // On-Demand \\

    void request(String quickReplyName) {

        File file = quickReplyName2File.get(quickReplyName);

        if (file == null)
            throwException("On-demand quick reply load failed — no file found for: \"" + quickReplyName + "\"");

        request(file);
    }
}
