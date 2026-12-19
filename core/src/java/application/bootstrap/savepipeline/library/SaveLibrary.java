package application.bootstrap.savepipeline.library;

import application.bootstrap.worldpipeline.WorldSetting;
import engine.root.EngineSetting;

public enum SaveLibrary {

    /*
     * A library a player keeps in their saves beside the characters and the
     * world, shared by every character on the computer: the ships drawn at a
     * drafting table, the structures drawn at an architect's table and the
     * designs painted at an easel, each a folder of its own under the saves.
     */

    VEHICLES(EngineSetting.VEHICLE_SAVE_DIRECTORY),
    STRUCTURES(WorldSetting.CONSTRUCT_DRAFT_SAVE_DIRECTORY),
    DESIGNS(EngineSetting.SHIP_DESIGN_SAVE_DIRECTORY);

    // Values
    public static final SaveLibrary[] VALUES = values();

    // Identity
    private final String directory;

    // Constructor \\

    SaveLibrary(String directory) {

        // Identity
        this.directory = directory;
    }

    // Accessible \\

    public String getDirectory() {
        return directory;
    }
}
