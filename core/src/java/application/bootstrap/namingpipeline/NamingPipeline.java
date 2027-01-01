package application.bootstrap.namingpipeline;

import application.bootstrap.namingpipeline.namingmanager.NamingManager;
import engine.root.PipelinePackage;

public class NamingPipeline extends PipelinePackage {

    /*
     * Registers the naming pipeline, which makes names out of word lists. NamingManager owns every list and draws the
     * names. The pipeline needs no other, and is created ahead of the world pipeline, whose places and provinces it
     * names.
     */

    // Internal \\

    @Override
    protected void create() {
        create(NamingManager.class);
    }
}
