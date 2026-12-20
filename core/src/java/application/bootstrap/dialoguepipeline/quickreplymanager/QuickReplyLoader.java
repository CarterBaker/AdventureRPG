package application.bootstrap.dialoguepipeline.quickreplymanager;

import java.io.File;

import application.bootstrap.dialoguepipeline.DialogueSetting;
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
     * Scans the quick reply ARPG directory and loads every quick reply into QuickReplyManager. Each quick reply's name
     * is mapped to its file during scan, so a name asked for before the bootstrap batch reaches it loads its file on
     * demand.
     */

    // Internal
    private File root;
    private QuickReplyManager quickReplyManager;
    private QuickReplyBuilder internalQuickReplyBuilder;

    // File Registry
    private Object2ObjectOpenHashMap<String, File> quickReplyName2File;

    // Internal \\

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
        this.internalQuickReplyBuilder = create(QuickReplyBuilder.class);
    }

    @Override
    protected void get() {
        this.quickReplyManager = get(QuickReplyManager.class);
    }

    // Load \\

    @Override
    protected void load(File file) {

        ObjectArrayList<QuickReplyHandle> quickReplies = internalQuickReplyBuilder.build(file);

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

    // Scan \\

    private void mapNames(File file) {

        ArpgArrayStruct quickReplyArray =
                ArpgUtility.validateArray(ArpgUtility.loadObject(file), DialogueSetting.QUICK_REPLY_KEY_QUICK_REPLIES);

        for (int i = 0; i < quickReplyArray.size(); i++) {
            ArpgObjectStruct quickReplyArpg = quickReplyArray.get(i).getAsObject();

            quickReplyName2File
                    .put(ArpgUtility.validateString(quickReplyArpg, DialogueSetting.QUICK_REPLY_KEY_NAME), file);
        }
    }
}
