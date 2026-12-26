package application.bootstrap.worldpipeline.passagemanager;

import application.bootstrap.worldpipeline.architecture.ArchitectureHandle;
import application.bootstrap.worldpipeline.construct.ConstructHandle;
import application.bootstrap.worldpipeline.layout.LayoutExitStruct;
import application.bootstrap.worldpipeline.layout.LayoutRandomStruct;
import application.bootstrap.worldpipeline.passage.PassagePathStruct;
import application.bootstrap.worldpipeline.subchunk.SubChunkInstance;
import application.bootstrap.worldpipeline.world.FrameTransformStruct;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.ManagerPackage;

public class PassageManager extends ManagerPackage {

    /*
     * The one way a passage construct is planned against the land or cut into a chunk, as RoadManager is for roads;
     * ConstructManager owns the passage constructs themselves. A passage sets out from the land at a dungeon's site,
     * finding its own way across it, or from an exit of what a dungeon has already laid, on to wherever it ends or
     * round to another exit. Cutting writes only the chunk's own columns and always from the ground there down, so
     * nothing a passage makes stands above the land; what is built along passages is laid once all of them are cut.
     */

    // Internal
    private PassagePlanBranch passagePlanBranch;
    private PassageCutBranch passageCutBranch;
    private PassageBuildBranch passageBuildBranch;

    // Internal \\

    @Override
    protected void create() {

        create(PassageSurveyBranch.class);
        create(PassageLineBranch.class);
        create(PassageFeatureBranch.class);
        this.passagePlanBranch = create(PassagePlanBranch.class);
        create(PassageColumnBranch.class);
        this.passageCutBranch = create(PassageCutBranch.class);
        this.passageBuildBranch = create(PassageBuildBranch.class);
    }

    // Plan \\

    public PassagePathStruct planFromLand(
            WorldHandle worldHandle,
            ConstructHandle constructHandle,
            ArchitectureHandle architectureHandle,
            LayoutRandomStruct layoutRandomStruct,
            double centerX,
            double centerZ,
            double radiusBlocks,
            double lengthBlocks,
            float bend) {
        return passagePlanBranch.planFromLand(worldHandle, constructHandle, architectureHandle, layoutRandomStruct,
                centerX, centerZ, radiusBlocks, lengthBlocks, bend);
    }

    public PassagePathStruct planFromExit(
            WorldHandle worldHandle,
            ConstructHandle constructHandle,
            ArchitectureHandle architectureHandle,
            LayoutRandomStruct layoutRandomStruct,
            double centerX,
            double centerZ,
            double radiusBlocks,
            double lengthBlocks,
            float bend,
            LayoutExitStruct fromLayoutExitStruct,
            LayoutExitStruct toLayoutExitStruct) {
        return passagePlanBranch.planFromExit(worldHandle, constructHandle, architectureHandle, layoutRandomStruct,
                centerX, centerZ, radiusBlocks, lengthBlocks, bend, fromLayoutExitStruct, toLayoutExitStruct);
    }

    // Stamp \\

    public void stampPassages(
            long chunkCoordinate,
            SubChunkInstance[] subChunks,
            PassagePathStruct[] passages,
            FrameTransformStruct frameTransformStruct) {

        for (int i = 0; i < passages.length; i++)
            passageCutBranch.seal(chunkCoordinate, subChunks, passages[i], frameTransformStruct);

        for (int i = 0; i < passages.length; i++)
            passageCutBranch.cut(chunkCoordinate, subChunks, passages[i], frameTransformStruct);

        for (int i = 0; i < passages.length; i++)
            passageBuildBranch.build(chunkCoordinate, subChunks, passages[i], frameTransformStruct);
    }
}
