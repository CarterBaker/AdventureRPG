package application.bootstrap.craftingpipeline.worktypemanager;

import java.io.File;

import application.bootstrap.craftingpipeline.worktype.WorkTypeHandle;
import engine.root.EngineSetting;
import engine.root.LoaderPackage;
import engine.util.io.FileUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class WorkTypeLoader extends LoaderPackage {

    /*
     * Scans the work ARPG directory and loads every kind of work into WorkTypeManager, which asks for them all in its
     * awake().
     */

    // Internal
    private WorkTypeManager workTypeManager;
    private WorkTypeBuilder workTypeBuilder;

    // Internal \\

    @Override
    protected void create() {
        this.workTypeBuilder = create(WorkTypeBuilder.class);
    }

    @Override
    protected void get() {
        this.workTypeManager = get(WorkTypeManager.class);
    }

    @Override
    protected void scan() {

        File root = new File(EngineSetting.WORK_TYPE_PATH);

        FileUtility.verifyDirectory(root, "Work directory not found: " + root.getAbsolutePath());

        for (File file : FileUtility.collectFiles(root, EngineSetting.ARPG_FILE_EXTENSIONS))
            queueFile(file);
    }

    // Load \\

    @Override
    protected void load(File file) {

        ObjectArrayList<WorkTypeHandle> workTypeHandles = workTypeBuilder.build(file);

        for (int i = 0; i < workTypeHandles.size(); i++)
            workTypeManager.addWorkTypeHandle(workTypeHandles.get(i));
    }
}
