package editor.bootstrap.worldeditorpipeline.worldeditor;

import editor.bootstrap.propertiespipeline.util.PaletteContent;
import editor.bootstrap.toolpipeline.util.ToolCanvas;
import editor.bootstrap.worldeditorpipeline.WorldEditorSetting;

public enum WorldEditorLayer {

    /*
     * The World Editor's layers, bottom first, as the Layers tab stacks them:
     * on a globe the Stars, the Sun and the Moon behind the world, then
     * Biomes, the world image whose colors place every biome, which also
     * places what the editor's mode places, Heights, the grey height layer
     * over it that raises and lowers the ground, drawn over the biomes, the
     * globe's Cube, the globe's Atmosphere, and Players, every player's marker, which is only shown
     * or hidden by its eye and never worked on. The globe's space layers
     * (GlobeSpaceRenderSystem) are only shown or hidden too, and listed only
     * on a globe, as the Cube is. The layer picked is the one
     * the editor's tools work on; each worked layer is its own tool canvas,
     * keeping its own tool and brush size, and names what the Palette tab
     * offers while it is picked: the biomes to paint, or nothing to pick from
     * on the height layer.
     */

    STARS(WorldEditorSetting.GLOBE_SPACE_LAYER_STARS, null, PaletteContent.NONE, false, false, false, true),
    SUN(WorldEditorSetting.GLOBE_SPACE_LAYER_SUN, null, PaletteContent.NONE, false, false, false, true),
    MOON(WorldEditorSetting.GLOBE_SPACE_LAYER_MOON, null, PaletteContent.NONE, false, false, false, true),
    BIOMES(
            WorldEditorSetting.WORLD_EDITOR_LAYER_BIOMES, ToolCanvas.BIOMES, PaletteContent.BIOMES,
            true, false, false, false),
    HEIGHTS(
            WorldEditorSetting.WORLD_EDITOR_LAYER_HEIGHTS, ToolCanvas.HEIGHTS, PaletteContent.NONE,
            false, true, false, false),
    CUBE(WorldEditorSetting.WORLD_EDITOR_LAYER_CUBE, ToolCanvas.CUBE, PaletteContent.NONE, false, true, true, false),
    ATMOSPHERE(WorldEditorSetting.GLOBE_SPACE_LAYER_ATMOSPHERE, null, PaletteContent.NONE, false, true, false, true),
    PLAYERS(WorldEditorSetting.WORLD_EDITOR_LAYER_PLAYERS, null, PaletteContent.NONE, false, true, false, false);

    // Values
    public static final WorldEditorLayer[] VALUES = values();

    // Internal
    private final String label;
    private final ToolCanvas toolCanvas;
    private final PaletteContent paletteContent;
    private final boolean placing;
    private final boolean overlay;
    private final boolean cube;
    private final boolean space;

    // Constructor \\

    WorldEditorLayer(
            String label,
            ToolCanvas toolCanvas,
            PaletteContent paletteContent,
            boolean placing,
            boolean overlay,
            boolean cube,
            boolean space) {

        this.label = label;
        this.toolCanvas = toolCanvas;
        this.paletteContent = paletteContent;
        this.placing = placing;
        this.overlay = overlay;
        this.cube = cube;
        this.space = space;
    }

    // Accessible \\

    public String getLabel() {
        return label;
    }

    public ToolCanvas getToolCanvas() {
        return toolCanvas;
    }

    public PaletteContent getPaletteContent() {
        return paletteContent;
    }

    public boolean isPlacing() {
        return placing;
    }

    public boolean isWorked() {
        return toolCanvas != null;
    }

    public boolean isCube() {
        return cube;
    }

    public boolean isGlobeOnly() {
        return cube || space;
    }
}
