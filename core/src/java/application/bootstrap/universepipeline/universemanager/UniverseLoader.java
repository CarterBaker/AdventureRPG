package application.bootstrap.universepipeline.universemanager;

import java.io.File;

import engine.root.EngineSetting;
import engine.root.LoaderPackage;
import engine.util.io.FileUtility;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;

class UniverseLoader extends LoaderPackage {

    /*
     * Scans the universe ARPG directory and loads a universe definition into
     * UniverseManager when it is asked for.
     */

    // Internal
    private File root;
    private UniverseManager universeManager;
    private UniverseBuilder universeBuilder;

    // File Registry
    private Object2ObjectOpenHashMap<String, File> universeName2File;

    // Internal \\

    @Override
    protected void scan() {

        this.root = new File(EngineSetting.UNIVERSE_PATH);
        this.universeName2File = new Object2ObjectOpenHashMap<>();

        FileUtility.verifyDirectory(root, "Universe directory not found: " + root.getAbsolutePath());

        for (File file : FileUtility.collectFiles(root, EngineSetting.ARPG_FILE_EXTENSIONS))
            universeName2File.put(FileUtility.getPathWithFileNameWithoutExtension(root, file), file);
    }

    @Override
    protected void create() {
        this.universeBuilder = create(UniverseBuilder.class);
    }

    @Override
    protected void get() {
        this.universeManager = get(UniverseManager.class);
    }

    // Load \\

    @Override
    protected void load(File file) {

        String universeName = FileUtility.getPathWithFileNameWithoutExtension(root, file);

        universeManager.addUniverseHandle(universeBuilder.build(file, universeName));
    }

    // On-Demand \\

    void request(String universeName) {

        File file = universeName2File.get(universeName);

        if (file == null)
            throwException("On-demand universe load failed — not found in scan registry: \"" + universeName + "\"");

        request(file);
    }
}
