package application.bootstrap.worldpipeline.megastreammanager;

import application.bootstrap.worldpipeline.megachunk.MegaChunkInstance;
import application.bootstrap.worldpipeline.megachunk.MegaData;
import application.bootstrap.worldpipeline.megachunk.MegaDataSyncContainer;
import engine.root.BranchPackage;

public class MegaAssessBranch extends BranchPackage {

    /*
     * Checks whether all expected chunks have contributed geometry to the mega.
     * Sets BATCH_DATA once isReadyToRender() returns true inside the same lock
     * acquisition — readiness check and flag write are atomic.
     */

    // Assess \\

    public void assessMega(MegaChunkInstance megaChunkInstance) {

        MegaDataSyncContainer megaDataSyncContainer = megaChunkInstance.getMegaDataSyncContainer();

        if (!megaDataSyncContainer.tryAcquire())
            return;

        try {
            if (megaChunkInstance.isReadyToRender())
                megaDataSyncContainer.getData()[MegaData.BATCH_DATA.index] = true;
        } finally {
            megaDataSyncContainer.release();
        }
    }
}