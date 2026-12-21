package editor.bootstrap.worldeditorpipeline.worldeditor;

import application.bootstrap.worldpipeline.world.WorldPlacementKind;
import editor.bootstrap.toolpipeline.util.ToolCanvas;
import editor.bootstrap.worldeditorpipeline.WorldEditorSetting;

public enum WorldEditorMode {

    /*
     * What the World Editor's canvas is working on: Paint, the biome image,
     * painted with the biome palette's biome, Settlements, the
     * settlements and constructs placed by hand on the world, chosen in the
     * Settlement Planner, or Cameras, the views the main menu looks out
     * from, designed in the Camera Planner. A placing mode is its own tool
     * canvas and holds only its own kinds of placement, so its tools never
     * reach another's. The mode follows what is selected to work on, so it
     * is never chosen by hand.
     */

    PAINT(WorldEditorSetting.WORLD_EDITOR_MODE_PAINT, null),
    SETTLEMENTS(
            WorldEditorSetting.WORLD_EDITOR_MODE_SETTLEMENTS,
            ToolCanvas.SETTLEMENTS,
            WorldPlacementKind.SETTLEMENT,
            WorldPlacementKind.CONSTRUCT),
    CAMERAS(WorldEditorSetting.WORLD_EDITOR_MODE_CAMERAS, ToolCanvas.CAMERAS, WorldPlacementKind.CAMERA);

    // Internal
    private final String label;
    private final ToolCanvas toolCanvas;
    private final boolean[] kind2Held;

    // Constructor \\

    WorldEditorMode(String label, ToolCanvas toolCanvas, WorldPlacementKind... kinds) {

        this.label = label;
        this.toolCanvas = toolCanvas;
        this.kind2Held = new boolean[WorldPlacementKind.VALUES.length];

        for (int i = 0; i < kinds.length; i++)
            kind2Held[kinds[i].ordinal()] = true;
    }

    // Accessible \\

    public String getLabel() {
        return label;
    }

    public ToolCanvas getToolCanvas() {
        return toolCanvas;
    }

    public boolean isPlacing() {
        return toolCanvas != null;
    }

    public boolean holds(WorldPlacementKind kind) {
        return kind2Held[kind.ordinal()];
    }
}
