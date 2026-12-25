package application.bootstrap.itempipeline.itempatternmanager;

import java.io.File;

import engine.root.EngineSetting;
import engine.root.LoaderPackage;
import engine.util.io.FileUtility;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;

class ItemPatternLoader extends LoaderPackage {

    /*
     * Scans the item pattern ARPG directory and loads each pattern into ItemPatternManager, one to a file, named by
     * its path below the directory, with the bootstrap batch or as soon as an item names it.
     */

    // Internal
    private File root;
    private ItemPatternManager itemPatternManager;
    private ItemPatternBuilder itemPatternBuilder;

    // File Registry
    private Object2ObjectOpenHashMap<String, File> itemPatternName2File;

    // Internal \\

    @Override
    protected void scan() {

        this.root = new File(EngineSetting.ITEM_PATTERN_PATH);
        this.itemPatternName2File = new Object2ObjectOpenHashMap<>();

        FileUtility.verifyDirectory(root, "Item pattern directory not found: " + root.getAbsolutePath());

        for (File file : FileUtility.collectFiles(root, EngineSetting.ARPG_FILE_EXTENSIONS)) {
            itemPatternName2File.put(FileUtility.getPathWithFileNameWithoutExtension(root, file), file);
            queueFile(file);
        }
    }

    @Override
    protected void create() {
        this.itemPatternBuilder = create(ItemPatternBuilder.class);
    }

    @Override
    protected void get() {
        this.itemPatternManager = get(ItemPatternManager.class);
    }

    // Load \\

    @Override
    protected void load(File file) {
        itemPatternManager.addItemPatternHandle(
                itemPatternBuilder.build(file, FileUtility.getPathWithFileNameWithoutExtension(root, file)));
    }

    // On-Demand \\

    void request(String itemPatternName) {

        File file = itemPatternName2File.get(itemPatternName);

        if (file == null)
            throwException("On-demand item pattern load failed — no file found for: \"" + itemPatternName + "\"");

        request(file);
    }
}
