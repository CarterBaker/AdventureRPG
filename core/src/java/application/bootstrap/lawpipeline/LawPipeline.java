package application.bootstrap.lawpipeline;

import application.bootstrap.lawpipeline.crimemanager.CrimeManager;
import application.bootstrap.lawpipeline.lawmanager.LawManager;
import engine.root.PipelinePackage;

public class LawPipeline extends PipelinePackage {

    /*
     * Registers the law pipeline. CrimeManager owns every kind of wrong a being can be charged with and is created
     * first, as LawManager charges beings by it: it watches what players carry out of other people's places and holds
     * what is known of them, and where. The pipeline is created after the shop pipeline, whose way of weighing an
     * item's worth its fines share, and ahead of the entity pipeline, whose people witness and enforce it.
     */

    // Internal \\

    @Override
    protected void create() {

        create(CrimeManager.class);
        create(LawManager.class);
    }
}
