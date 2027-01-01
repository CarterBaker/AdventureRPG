package application.bootstrap.craftingpipeline.build;

import application.bootstrap.craftingpipeline.CraftingSetting;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import engine.root.InstancePackage;

public abstract class BuildInstance extends InstancePackage {

    /*
     * One thing being built in the world, a ship in its yard or a house on its ground: who keeps it, the plan it
     * follows, what has been put into it so far, the strokes the next piece has taken, and who the menu has working at
     * it, putting up or taking down.
     */

    // Build
    private BuildKeeper buildKeeper;
    private BuildPlanStruct buildPlanStruct;
    private BuildStoreStruct buildStoreStruct;

    // Work
    private int strokes;
    private EntityInstance workerEntityInstance;
    private boolean takingDown;
    private float beatSeconds;

    // Constructor \\

    protected void constructor(
            BuildKeeper buildKeeper,
            BuildPlanStruct buildPlanStruct,
            BuildStoreStruct buildStoreStruct) {

        // Build
        this.buildKeeper = buildKeeper;
        this.buildPlanStruct = buildPlanStruct;
        this.buildStoreStruct = buildStoreStruct;
    }

    // Work \\

    public boolean strike() {

        this.strokes = (strokes + 1) % CraftingSetting.BUILD_STROKES_PER_COURSE;

        return strokes == 0;
    }

    public void setWorker(EntityInstance workerEntityInstance, boolean takingDown) {

        this.workerEntityInstance = workerEntityInstance;
        this.takingDown = takingDown;
        this.beatSeconds = 0f;
    }

    public boolean beat(float deltaTime, float seconds) {

        this.beatSeconds += deltaTime;

        if (beatSeconds < seconds)
            return false;

        this.beatSeconds = 0f;

        return true;
    }

    // Accessible \\

    public BuildKeeper getKeeper() {
        return buildKeeper;
    }

    public BuildPlanStruct getPlan() {
        return buildPlanStruct;
    }

    public BuildStoreStruct getStore() {
        return buildStoreStruct;
    }

    public int getFittedCount() {
        return buildStoreStruct.getFittedCount();
    }

    public boolean isFinished() {
        return getFittedCount() >= buildPlanStruct.getCourseCount();
    }

    public boolean isBare() {
        return getFittedCount() <= 1;
    }

    public EntityInstance getWorker() {
        return workerEntityInstance;
    }

    public boolean isTakingDown() {
        return takingDown;
    }
}
