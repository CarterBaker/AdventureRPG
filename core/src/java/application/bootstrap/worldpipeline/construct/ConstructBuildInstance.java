package application.bootstrap.worldpipeline.construct;

import application.bootstrap.craftingpipeline.build.BuildInstance;
import application.bootstrap.craftingpipeline.build.BuildKeeper;
import application.bootstrap.worldpipeline.architecture.ArchitectureHandle;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.world.WorldPlacementStruct;

public class ConstructBuildInstance extends BuildInstance {

    /*
     * One structure of a player's going up on its ground: where it is placed and what it will be, and where its
     * anchor and quarter turns came out when it was last looked for from a chunk near it.
     */

    // Build
    private WorldHandle worldHandle;
    private WorldPlacementStruct worldPlacementStruct;
    private ConstructHandle constructHandle;
    private ArchitectureHandle architectureHandle;

    // Anchor
    private long anchorX;
    private long anchorZ;
    private int quarterTurns;

    // Constructor \\

    public void constructor(
            BuildKeeper buildKeeper,
            ConstructBuildPlanStruct constructBuildPlanStruct,
            WorldHandle worldHandle,
            WorldPlacementStruct worldPlacementStruct,
            ConstructHandle constructHandle,
            ArchitectureHandle architectureHandle) {

        constructor(buildKeeper, constructBuildPlanStruct, worldPlacementStruct.getBuildStore());

        // Build
        this.worldHandle = worldHandle;
        this.worldPlacementStruct = worldPlacementStruct;
        this.constructHandle = constructHandle;
        this.architectureHandle = architectureHandle;
    }

    // Anchor \\

    public void setAnchor(long anchorX, long anchorZ, int quarterTurns) {

        this.anchorX = anchorX;
        this.anchorZ = anchorZ;
        this.quarterTurns = quarterTurns;
    }

    // Accessible \\

    @Override
    public ConstructBuildPlanStruct getPlan() {
        return (ConstructBuildPlanStruct) super.getPlan();
    }

    public WorldHandle getWorldHandle() {
        return worldHandle;
    }

    public WorldPlacementStruct getPlacement() {
        return worldPlacementStruct;
    }

    public ConstructHandle getConstructHandle() {
        return constructHandle;
    }

    public ArchitectureHandle getArchitectureHandle() {
        return architectureHandle;
    }

    public long getAnchorX() {
        return anchorX;
    }

    public int getAnchorY() {
        return worldPlacementStruct.getAnchorY();
    }

    public long getAnchorZ() {
        return anchorZ;
    }

    public int getQuarterTurns() {
        return quarterTurns;
    }
}
