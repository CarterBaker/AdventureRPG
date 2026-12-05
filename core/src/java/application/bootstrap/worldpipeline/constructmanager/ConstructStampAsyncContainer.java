package application.bootstrap.worldpipeline.constructmanager;

import engine.root.AsyncContainerPackage;
import engine.root.EngineSetting;

public class ConstructStampAsyncContainer extends AsyncContainerPackage {

    /*
     * Thread-local scratch for stamping one construct into one chunk: the
     * lowest solid construct block per column of the chunk, which a
     * foundation is filled up to.
     */

    static final int COLUMN_COUNT = EngineSetting.CHUNK_SIZE * EngineSetting.CHUNK_SIZE;

    // Foundation
    int[] columnFloorY;

    @Override
    protected void create() {
        this.columnFloorY = new int[COLUMN_COUNT];
    }
}
