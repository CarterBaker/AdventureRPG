package application.bootstrap.furnishingpipeline.fillingmanager;

import java.io.File;

import application.bootstrap.furnishingpipeline.filling.FillingHandle;
import engine.root.EngineSetting;
import engine.root.LoaderPackage;
import engine.util.io.FileUtility;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;

class FillingLoader extends LoaderPackage {

    /*
     * Scans the filling ARPG directory and loads every filling into FillingManager, one to a file, named by its path
     * below the directory. Supports on-demand loading by name, and requestAll() so the palette is complete before any
     * chunk generates.
     */

    // Internal
    private File root;
    private FillingManager fillingManager;
    private FillingBuilder fillingBuilder;

    // File Registry
    private Object2ObjectOpenHashMap<String, File> fillingName2File;

    // Internal \\

    @Override
    protected void create() {
        this.fillingBuilder = create(FillingBuilder.class);
    }

    @Override
    protected void get() {
        this.fillingManager = get(FillingManager.class);
    }

    @Override
    protected void scan() {

        this.root = new File(EngineSetting.FILLING_PATH);
        this.fillingName2File = new Object2ObjectOpenHashMap<>();

        FileUtility.verifyDirectory(root, "Filling root directory not found: " + root.getAbsolutePath());

        for (File file : FileUtility.collectFiles(root, EngineSetting.ARPG_FILE_EXTENSIONS)) {
            String fillingName = FileUtility.getPathWithFileNameWithoutExtension(root, file);

            fillingName2File.put(fillingName, file);
            queueFile(file);
        }
    }

    // Load \\

    @Override
    protected void load(File file) {

        String fillingName = FileUtility.getPathWithFileNameWithoutExtension(root, file);
        FillingHandle fillingHandle = fillingBuilder.build(file, fillingName);

        fillingManager.addFillingHandle(fillingHandle);
    }

    // On-Demand \\

    void request(String fillingName) {

        if (fillingManager.hasFilling(fillingName))
            return;

        File file = fillingName2File.get(fillingName);

        if (file == null)
            throwException("On-demand filling load failed — no file found for: \"" + fillingName + "\"");

        request(file);
    }
}
