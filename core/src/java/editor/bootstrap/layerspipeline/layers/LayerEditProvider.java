package editor.bootstrap.layerspipeline.layers;

import application.kernel.windowpipeline.window.WindowInstance;

public interface LayerEditProvider {

    /*
     * A window whose layer stack the Layers tab edits. While it is the window
     * worked in last, the tab's foot offers each edit it takes and mutes the
     * rest, and an edit run there, by its icon or its key, is handed here
     * with the window it was run from, over which a rename opens its dialog.
     * A stack edited from the Layers tab is never edited from the Tools tab.
     */

    boolean takesLayerEdit(LayerEdit edit);

    void editLayers(LayerEdit edit, WindowInstance windowInstance);
}
