package application.bootstrap.brushpipeline;

import application.bootstrap.brushpipeline.brushmanager.BrushManager;
import engine.root.PipelinePackage;

public class BrushPipeline extends PipelinePackage {

    /*
     * Registers the brushes, the tips every tool that strokes stamps with,
     * whichever window it strokes in, in the editor or at the game's design
     * table.
     */

    // Internal \\

    @Override
    protected void create() {
        create(BrushManager.class);
    }
}
