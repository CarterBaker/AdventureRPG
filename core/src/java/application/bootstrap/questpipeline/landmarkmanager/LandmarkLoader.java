package application.bootstrap.questpipeline.landmarkmanager;

import java.io.File;

import application.bootstrap.questpipeline.landmark.LandmarkHandle;
import engine.root.EngineSetting;
import engine.root.LoaderPackage;
import engine.util.io.FileUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class LandmarkLoader extends LoaderPackage {

    /*
     * Scans the landmark ARPG directory and loads every landmark into LandmarkManager at bootstrap.
     */

    // Internal
    private File root;
    private LandmarkManager landmarkManager;
    private LandmarkBuilder landmarkBuilder;

    // Internal \\

    @Override
    protected void scan() {

        this.root = new File(EngineSetting.LANDMARK_PATH);

        FileUtility.verifyDirectory(root, "Landmark directory not found: " + root.getAbsolutePath());

        for (File file : FileUtility.collectFiles(root, EngineSetting.ARPG_FILE_EXTENSIONS))
            queueFile(file);
    }

    @Override
    protected void create() {
        this.landmarkBuilder = create(LandmarkBuilder.class);
    }

    @Override
    protected void get() {
        this.landmarkManager = get(LandmarkManager.class);
    }

    // Load \\

    @Override
    protected void load(File file) {

        ObjectArrayList<LandmarkHandle> landmarks = landmarkBuilder.build(file);

        for (int i = 0; i < landmarks.size(); i++)
            landmarkManager.addLandmarkHandle(landmarks.get(i));
    }
}
