package application.bootstrap.itempipeline.fitmanager;

import java.io.File;

import application.bootstrap.itempipeline.fit.FitHandle;
import engine.root.EngineSetting;
import engine.root.LoaderPackage;
import engine.util.io.FileUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class FitLoader extends LoaderPackage {

    /*
     * Scans the fit ARPG directory and loads every fit into FitManager. The
     * manager asks for every file at once the first time a fit it does not
     * hold is named, so items may name their fit before the bootstrap batch
     * reaches the file.
     */

    // Internal
    private FitManager fitManager;
    private FitBuilder fitBuilder;

    // Internal \\

    @Override
    protected void scan() {

        File root = new File(EngineSetting.FIT_PATH);

        FileUtility.verifyDirectory(root, "Fit directory not found: " + root.getAbsolutePath());

        for (File file : FileUtility.collectFiles(root, EngineSetting.ARPG_FILE_EXTENSIONS))
            queueFile(file);
    }

    @Override
    protected void create() {
        this.fitBuilder = create(FitBuilder.class);
    }

    @Override
    protected void get() {
        this.fitManager = get(FitManager.class);
    }

    // Load \\

    @Override
    protected void load(File file) {

        ObjectArrayList<FitHandle> fits = fitBuilder.build(file);

        for (int i = 0; i < fits.size(); i++)
            fitManager.addFitHandle(fits.get(i));
    }
}
