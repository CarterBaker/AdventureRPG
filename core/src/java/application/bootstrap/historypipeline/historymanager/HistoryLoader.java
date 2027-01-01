package application.bootstrap.historypipeline.historymanager;

import java.io.File;

import application.bootstrap.historypipeline.history.HistoryHandle;
import engine.root.EngineSetting;
import engine.root.LoaderPackage;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.io.FileUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class HistoryLoader extends LoaderPackage {

    /*
     * Scans the history ARPG directory and loads everything that happened into HistoryManager at bootstrap. One entry
     * may be built again from its tree while it is edited.
     */

    // Internal
    private File root;
    private HistoryManager historyManager;
    private HistoryBuilder historyBuilder;

    // Internal \\

    @Override
    protected void scan() {

        this.root = new File(EngineSetting.HISTORY_PATH);

        FileUtility.verifyDirectory(root, "History directory not found: " + root.getAbsolutePath());

        for (File file : FileUtility.collectFiles(root, EngineSetting.ARPG_FILE_EXTENSIONS))
            queueFile(file);
    }

    @Override
    protected void create() {
        this.historyBuilder = create(HistoryBuilder.class);
    }

    @Override
    protected void get() {
        this.historyManager = get(HistoryManager.class);
    }

    // Management \\

    void build(ArpgObjectStruct historyArpg) {
        historyManager.addHistoryHandle(historyBuilder.parseHistory(historyArpg));
    }

    // Load \\

    @Override
    protected void load(File file) {

        ObjectArrayList<HistoryHandle> histories = historyBuilder.build(file);

        for (int i = 0; i < histories.size(); i++)
            historyManager.addHistoryHandle(histories.get(i));
    }
}
