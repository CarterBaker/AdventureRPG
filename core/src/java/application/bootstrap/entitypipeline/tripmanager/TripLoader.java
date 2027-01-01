package application.bootstrap.entitypipeline.tripmanager;

import java.io.File;

import application.bootstrap.entitypipeline.trip.TripHandle;
import engine.root.EngineSetting;
import engine.root.LoaderPackage;
import engine.util.io.FileUtility;

class TripLoader extends LoaderPackage {

    /*
     * Scans the trip ARPG directory and loads every trip into TripManager, one to a file, named by its path below the
     * directory. TripManager asks for all of them before any resident comes into the world.
     */

    // Internal
    private File root;
    private TripManager tripManager;
    private TripBuilder tripBuilder;

    // Internal \\

    @Override
    protected void create() {
        this.tripBuilder = create(TripBuilder.class);
    }

    @Override
    protected void get() {
        this.tripManager = get(TripManager.class);
    }

    @Override
    protected void scan() {

        this.root = new File(EngineSetting.TRIP_PATH);

        FileUtility.verifyDirectory(root, "Trip root directory not found: " + root.getAbsolutePath());

        for (File file : FileUtility.collectFiles(root, EngineSetting.ARPG_FILE_EXTENSIONS))
            queueFile(file);
    }

    // Load \\

    @Override
    protected void load(File file) {

        String tripName = FileUtility.getPathWithFileNameWithoutExtension(root, file);
        TripHandle tripHandle = tripBuilder.build(file, tripName);

        tripManager.addTripHandle(tripHandle);
    }
}
