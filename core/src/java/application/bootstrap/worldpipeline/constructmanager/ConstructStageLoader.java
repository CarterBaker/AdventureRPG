package application.bootstrap.worldpipeline.constructmanager;

import java.io.File;

import application.bootstrap.worldpipeline.WorldSetting;
import engine.root.EngineSetting;
import engine.root.LoaderPackage;
import engine.util.io.FileUtility;

class ConstructStageLoader extends LoaderPackage {

    /*
     * Loads the order structures are built in from its ARPG file into ConstructBuildManager, which requests it in its
     * awake().
     */

    // Internal
    private ConstructBuildManager constructBuildManager;
    private ConstructStageBuilder internalConstructStageBuilder;

    // Internal \\

    @Override
    protected void create() {
        this.internalConstructStageBuilder = create(ConstructStageBuilder.class);
    }

    @Override
    protected void get() {
        this.constructBuildManager = get(ConstructBuildManager.class);
    }

    @Override
    protected void scan() {
        for (File file : FileUtility.collectFiles(
                new File(WorldSetting.CONSTRUCT_STAGES_PATH), EngineSetting.ARPG_FILE_EXTENSIONS))
            queueFile(file);
    }

    // Load \\

    @Override
    protected void load(File file) {
        constructBuildManager.setStages(internalConstructStageBuilder.build(file));
    }
}
