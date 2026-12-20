package application.bootstrap.entitypipeline.schedulemanager;

import java.io.File;

import application.bootstrap.entitypipeline.schedule.ScheduleHandle;
import engine.root.EngineSetting;
import engine.root.LoaderPackage;
import engine.util.io.FileUtility;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;

class ScheduleLoader extends LoaderPackage {

    /*
     * Scans the schedule ARPG directory and loads every schedule into
     * ScheduleManager, one to a file, named by its path below the directory.
     * Supports on-demand loading by name, and requestAll() so ScheduleManager
     * completes its palette before any resident comes into the world.
     */

    // Internal
    private File root;
    private ScheduleManager scheduleManager;
    private ScheduleBuilder scheduleBuilder;

    // File Registry
    private Object2ObjectOpenHashMap<String, File> scheduleName2File;

    // Internal \\

    @Override
    protected void create() {
        this.scheduleBuilder = create(ScheduleBuilder.class);
    }

    @Override
    protected void get() {
        this.scheduleManager = get(ScheduleManager.class);
    }

    @Override
    protected void scan() {

        this.root = new File(EngineSetting.SCHEDULE_PATH);
        this.scheduleName2File = new Object2ObjectOpenHashMap<>();

        FileUtility.verifyDirectory(root, "Schedule root directory not found: " + root.getAbsolutePath());

        for (File file : FileUtility.collectFiles(root, EngineSetting.ARPG_FILE_EXTENSIONS)) {
            String scheduleName = FileUtility.getPathWithFileNameWithoutExtension(root, file);

            scheduleName2File.put(scheduleName, file);
            queueFile(file);
        }
    }

    // Load \\

    @Override
    protected void load(File file) {

        String scheduleName = FileUtility.getPathWithFileNameWithoutExtension(root, file);
        ScheduleHandle scheduleHandle = scheduleBuilder.build(file, scheduleName);

        scheduleManager.addScheduleHandle(scheduleHandle);
    }

    // On-Demand \\

    void request(String scheduleName) {

        if (scheduleManager.hasSchedule(scheduleName))
            return;

        File file = scheduleName2File.get(scheduleName);

        if (file == null)
            throwException("On-demand schedule load failed — no file found for: \"" + scheduleName + "\"");

        request(file);
    }
}
