package editor.bootstrap.recorderpipeline.recording;

import application.bootstrap.renderpipeline.RenderSetting;

public enum RecorderOverlay {

    /*
     * The targets a window draws over the world, each on its own layer: the
     * vitality effects closing in from the edges, every menu and the HUD,
     * and the inventory's own scene. The interface channel captures each
     * one's pixels as the window drew it and plays them back through a
     * target made from the same definition, on the same layer, so it
     * composites exactly as it did. Recording files name overlays by their
     * lower-case constant names.
     */

    VITALITY(RenderSetting.FBO_VITALITY, RenderSetting.LAYER_VITALITY),
    MENUS(RenderSetting.FBO_UI, RenderSetting.LAYER_UI),
    INVENTORY(RenderSetting.FBO_INVENTORY, RenderSetting.LAYER_INVENTORY);

    // Values
    public static final RecorderOverlay[] VALUES = values();

    // Internal
    private final String fboName;
    private final int layer;

    // Constructor \\

    RecorderOverlay(String fboName, int layer) {

        this.fboName = fboName;
        this.layer = layer;
    }

    // Accessible \\

    public String getFboName() {
        return fboName;
    }

    public int getLayer() {
        return layer;
    }
}
