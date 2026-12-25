package editor.bootstrap.worldeditorpipeline.worldeditor;

import application.bootstrap.worldpipeline.world.WorldPlacementStruct;
import engine.root.StructPackage;

public class WorldPlacementEditStruct extends StructPackage {

    /*
     * One change to the placements that stand on a world: the placement taken
     * away, the one stood in its place, either of them null, and the undo
     * step the change belongs to.
     */

    // Placements
    private final WorldPlacementStruct removedWorldPlacementStruct;
    private WorldPlacementStruct addedWorldPlacementStruct;

    // Step
    private final int step;

    // Constructor \\

    public WorldPlacementEditStruct(
            WorldPlacementStruct removedWorldPlacementStruct,
            WorldPlacementStruct addedWorldPlacementStruct,
            int step) {

        // Placements
        this.removedWorldPlacementStruct = removedWorldPlacementStruct;
        this.addedWorldPlacementStruct = addedWorldPlacementStruct;

        // Step
        this.step = step;
    }

    // Accessible \\

    public WorldPlacementStruct getRemoved() {
        return removedWorldPlacementStruct;
    }

    public WorldPlacementStruct getAdded() {
        return addedWorldPlacementStruct;
    }

    public void setAdded(WorldPlacementStruct addedWorldPlacementStruct) {
        this.addedWorldPlacementStruct = addedWorldPlacementStruct;
    }

    public int getStep() {
        return step;
    }
}
