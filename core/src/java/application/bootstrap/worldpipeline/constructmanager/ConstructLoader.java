package application.bootstrap.worldpipeline.constructmanager;

import java.io.File;

import application.bootstrap.worldpipeline.construct.ConstructData;
import application.bootstrap.worldpipeline.construct.ConstructHandle;
import engine.root.EngineSetting;
import engine.root.LoaderPackage;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.io.FileUtility;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;

class ConstructLoader extends LoaderPackage {

    /*
     * Scans the construct ARPG directory and loads every construct definition
     * into ConstructManager. Supports on-demand loading by construct name, and
     * requestAll() so ConstructManager can complete its palette before the
     * first chunk generates.
     */

    // Internal
    private File root;
    private ConstructManager constructManager;
    private ConstructBuilder internalBuilder;

    // File Registry
    private Object2ObjectOpenHashMap<String, File> constructName2File;

    // Base \\

    @Override
    protected void create() {
        this.internalBuilder = create(ConstructBuilder.class);
    }

    @Override
    protected void get() {
        this.constructManager = get(ConstructManager.class);
    }

    @Override
    protected void scan() {

        this.root = new File(EngineSetting.CONSTRUCT_PATH);
        this.constructName2File = new Object2ObjectOpenHashMap<>();

        FileUtility.verifyDirectory(root, "Construct root directory not found: " + root.getAbsolutePath());

        for (File file : FileUtility.collectFiles(root, EngineSetting.ARPG_FILE_EXTENSIONS)) {
            String constructName = FileUtility.getPathWithFileNameWithoutExtension(root, file);
            constructName2File.put(constructName, file);
            queueFile(file);
        }
    }

    // Load \\

    @Override
    protected void load(File file) {

        String constructName = FileUtility.getPathWithFileNameWithoutExtension(root, file);
        ConstructHandle constructHandle = internalBuilder.build(file, constructName);

        if (constructHandle == null)
            throwException("Failed to build construct from: " + file.getAbsolutePath());

        constructManager.addConstructHandle(constructHandle);
    }

    // A construct's data parsed from ARPG through the same builder a file loads through
    ConstructData parse(ArpgObjectStruct arpg, String constructName, short constructID) {
        return internalBuilder.parse(arpg, constructName, constructID);
    }

    // On-Demand \\

    void request(String constructName) {

        if (constructManager.hasConstruct(constructName))
            return;

        File file = constructName2File.get(constructName);

        if (file == null)
            throwException("On-demand construct load failed — no file found for: \"" + constructName + "\"");

        request(file);
    }
}
