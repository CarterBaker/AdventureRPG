package application.bootstrap.entitypipeline.player;

import application.bootstrap.worldpipeline.world.WorldPlacementStruct;
import engine.root.InstancePackage;

public class MenuViewInstance extends InstancePackage {

    /*
     * Per-window state of the view a main menu looks out from: the camera
     * chosen for it as the menu opened, and the block column the window's
     * player was last carried to so the world streams around the view,
     * none until it has first been carried. Owned by PlayerManager for as
     * long as its window's menu looks out.
     */

    // Camera
    private WorldPlacementStruct cameraWorldPlacementStruct;

    // Anchor
    private boolean anchored;
    private long anchorX;
    private long anchorZ;

    // Constructor \\

    public void constructor(WorldPlacementStruct cameraWorldPlacementStruct) {
        this.cameraWorldPlacementStruct = cameraWorldPlacementStruct;
    }

    // Management \\

    public void anchor(long anchorX, long anchorZ) {

        this.anchored = true;
        this.anchorX = anchorX;
        this.anchorZ = anchorZ;
    }

    // Accessible \\

    public WorldPlacementStruct getCamera() {
        return cameraWorldPlacementStruct;
    }

    public boolean isAnchoredAt(long columnX, long columnZ) {
        return anchored && anchorX == columnX && anchorZ == columnZ;
    }
}
