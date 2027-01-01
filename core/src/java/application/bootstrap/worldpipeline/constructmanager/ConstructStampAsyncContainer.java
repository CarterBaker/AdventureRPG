package application.bootstrap.worldpipeline.constructmanager;

import application.bootstrap.furnishingpipeline.filling.FillingLayoutStruct;
import application.bootstrap.worldpipeline.WorldSetting;
import engine.root.AsyncContainerPackage;

public class ConstructStampAsyncContainer extends AsyncContainerPackage {

    /*
     * Thread-local scratch for stamping one construct into one chunk: the
     * lowest solid construct block per column of the chunk that reaches the
     * construct's ground layer, which a foundation is filled up to, and what
     * lies on a marked piece of furniture.
     */

    // Foundation
    int[] columnFloorY;

    // Furnishing
    FillingLayoutStruct fillingLayoutStruct;

    // Internal \\

    @Override
    protected void create() {

        // Foundation
        this.columnFloorY = new int[WorldSetting.CONSTRUCT_STAMP_COLUMN_COUNT];

        // Furnishing
        this.fillingLayoutStruct = new FillingLayoutStruct();
    }
}
