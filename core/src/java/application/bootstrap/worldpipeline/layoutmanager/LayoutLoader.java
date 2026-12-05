package application.bootstrap.worldpipeline.layoutmanager;

import java.io.File;

import application.bootstrap.worldpipeline.layout.LayoutHandle;
import engine.root.EngineSetting;
import engine.root.LoaderPackage;
import engine.util.io.FileUtility;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;

class LayoutLoader extends LoaderPackage {

    /*
     * Scans the layout ARPG directory and loads every layout into
     * LayoutManager, one layout per file, named by its path below the
     * directory. Supports on-demand loading by name, and requestAll() so
     * LayoutManager completes its palette before the first chunk generates.
     */

    // Internal
    private File root;
    private LayoutManager layoutManager;
    private LayoutBuilder internalBuilder;

    // File Registry
    private Object2ObjectOpenHashMap<String, File> layoutName2File;

    // Base \\

    @Override
    protected void create() {
        this.internalBuilder = create(LayoutBuilder.class);
    }

    @Override
    protected void get() {
        this.layoutManager = get(LayoutManager.class);
    }

    @Override
    protected void scan() {

        this.root = new File(EngineSetting.LAYOUT_PATH);
        this.layoutName2File = new Object2ObjectOpenHashMap<>();

        FileUtility.verifyDirectory(root, "Layout root directory not found: " + root.getAbsolutePath());

        for (File file : FileUtility.collectFiles(root, EngineSetting.ARPG_FILE_EXTENSIONS)) {
            String layoutName = FileUtility.getPathWithFileNameWithoutExtension(root, file);
            layoutName2File.put(layoutName, file);
            queueFile(file);
        }
    }

    // Load \\

    @Override
    protected void load(File file) {

        String layoutName = FileUtility.getPathWithFileNameWithoutExtension(root, file);
        LayoutHandle layoutHandle = internalBuilder.build(file, layoutName);

        layoutManager.addLayoutHandle(layoutHandle);
    }

    // On-Demand \\

    void request(String layoutName) {

        if (layoutManager.hasLayout(layoutName))
            return;

        File file = layoutName2File.get(layoutName);

        if (file == null)
            throwException("On-demand layout load failed — no file found for: \"" + layoutName + "\"");

        request(file);
    }
}
