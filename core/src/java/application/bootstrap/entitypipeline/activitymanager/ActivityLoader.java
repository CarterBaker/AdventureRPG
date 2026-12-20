package application.bootstrap.entitypipeline.activitymanager;

import java.io.File;

import application.bootstrap.entitypipeline.activity.ActivityHandle;
import engine.root.EngineSetting;
import engine.root.LoaderPackage;
import engine.util.io.FileUtility;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;

class ActivityLoader extends LoaderPackage {

    /*
     * Scans the activity ARPG directory and loads every activity into
     * ActivityManager, one to a file, named by its path below the directory.
     * Supports on-demand loading by name, and requestAll() so ActivityManager
     * completes its palette before any resident comes into the world.
     */

    // Internal
    private File root;
    private ActivityManager activityManager;
    private ActivityBuilder activityBuilder;

    // File Registry
    private Object2ObjectOpenHashMap<String, File> activityName2File;

    // Internal \\

    @Override
    protected void create() {
        this.activityBuilder = create(ActivityBuilder.class);
    }

    @Override
    protected void get() {
        this.activityManager = get(ActivityManager.class);
    }

    @Override
    protected void scan() {

        this.root = new File(EngineSetting.ACTIVITY_PATH);
        this.activityName2File = new Object2ObjectOpenHashMap<>();

        FileUtility.verifyDirectory(root, "Activity root directory not found: " + root.getAbsolutePath());

        for (File file : FileUtility.collectFiles(root, EngineSetting.ARPG_FILE_EXTENSIONS)) {
            String activityName = FileUtility.getPathWithFileNameWithoutExtension(root, file);

            activityName2File.put(activityName, file);
            queueFile(file);
        }
    }

    // Load \\

    @Override
    protected void load(File file) {

        String activityName = FileUtility.getPathWithFileNameWithoutExtension(root, file);
        ActivityHandle activityHandle = activityBuilder.build(file, activityName);

        activityManager.addActivityHandle(activityHandle);
    }

    // On-Demand \\

    void request(String activityName) {

        if (activityManager.hasActivity(activityName))
            return;

        File file = activityName2File.get(activityName);

        if (file == null)
            throwException("On-demand activity load failed — no file found for: \"" + activityName + "\"");

        request(file);
    }
}
