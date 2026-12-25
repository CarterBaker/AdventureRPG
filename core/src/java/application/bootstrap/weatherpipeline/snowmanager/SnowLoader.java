package application.bootstrap.weatherpipeline.snowmanager;

import java.io.File;

import application.bootstrap.weatherpipeline.snow.SnowHandle;
import engine.root.EngineSetting;
import engine.root.LoaderPackage;
import engine.util.io.FileUtility;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;

class SnowLoader extends LoaderPackage {

    /*
     * Scans the snow ARPG directory and loads every kind of snow into
     * SnowManager. Supports on-demand loading by snow name, the path below
     * the directory without its extension.
     */

    // Internal
    private File root;
    private SnowManager snowManager;
    private SnowBuilder snowBuilder;

    // File Registry
    private Object2ObjectOpenHashMap<String, File> snowName2File;

    // Internal \\

    @Override
    protected void create() {
        this.snowBuilder = create(SnowBuilder.class);
    }

    @Override
    protected void get() {
        this.snowManager = get(SnowManager.class);
    }

    @Override
    protected void scan() {

        this.root = new File(EngineSetting.SNOW_PATH);
        this.snowName2File = new Object2ObjectOpenHashMap<>();

        FileUtility.verifyDirectory(root, "Snow root directory not found: " + root.getAbsolutePath());

        for (File file : FileUtility.collectFiles(root, EngineSetting.ARPG_FILE_EXTENSIONS)) {
            snowName2File.put(FileUtility.getPathWithFileNameWithoutExtension(root, file), file);
            queueFile(file);
        }
    }

    // Load \\

    @Override
    protected void load(File file) {

        SnowHandle snowHandle = snowBuilder.build(file, FileUtility.getPathWithFileNameWithoutExtension(root, file));

        snowManager.addSnowHandle(snowHandle);
    }

    // On-Demand \\

    void request(String snowName) {

        if (snowManager.hasSnow(snowName))
            return;

        File file = snowName2File.get(snowName);

        if (file == null)
            throwException("On-demand snow load failed — no file found for: \"" + snowName + "\"");

        request(file);
    }
}
