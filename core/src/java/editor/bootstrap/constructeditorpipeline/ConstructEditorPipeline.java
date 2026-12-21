package editor.bootstrap.constructeditorpipeline;

import editor.bootstrap.constructeditorpipeline.connectionsmanager.ConnectionsManager;
import editor.bootstrap.constructeditorpipeline.constructeditormanager.ConstructEditorManager;
import engine.root.PipelinePackage;

public class ConstructEditorPipeline extends PipelinePackage {

    /*
     * Registers the construct the Construct Editor paints, its layer picked
     * and what its Palette holds, so every construct editor tab, the Layers
     * tab and the Palette tab work on the same construct, and the assembly of
     * partial constructs the Connections tab joins by their connectors.
     */

    // Internal \\

    @Override
    protected void create() {

        create(ConstructEditorManager.class);
        create(ConnectionsManager.class);
    }
}
