package editor.bootstrap.stylebuilderpipeline;

import editor.bootstrap.stylebuilderpipeline.stylebuildermanager.StyleBuilderManager;
import engine.root.PipelinePackage;

public class StyleBuilderPipeline extends PipelinePackage {

    /*
     * Registers the ship style the Style Builder works on and the slot picked
     * in it, so the builder, the Layers tab and the Palette tab show the same
     * style.
     */

    // Internal \\

    @Override
    protected void create() {
        create(StyleBuilderManager.class);
    }
}
