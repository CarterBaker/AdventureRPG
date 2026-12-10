package editor.bootstrap.worldeditorpipeline.util;

import editor.bootstrap.propertiespipeline.util.PaletteContent;
import editor.bootstrap.toolpipeline.util.ToolCanvas;
import editor.runtime.EditorSetting;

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

    STARS(EditorSetting.GLOBE_SPACE_LAYER_STARS, null, PaletteContent.NONE, false, false, false, true),
    SUN(EditorSetting.GLOBE_SPACE_LAYER_SUN, null, PaletteContent.NONE, false, false, false, true),
    MOON(EditorSetting.GLOBE_SPACE_LAYER_MOON, null, PaletteContent.NONE, false, false, false, true),
    BIOMES(
            EditorSetting.WORLD_EDITOR_LAYER_BIOMES, ToolCanvas.BIOMES, PaletteContent.BIOMES,
            true, false, false, false),
    HEIGHTS(
            EditorSetting.WORLD_EDITOR_LAYER_HEIGHTS, ToolCanvas.HEIGHTS, PaletteContent.NONE,
            false, true, false, false),
    CUBE(EditorSetting.WORLD_EDITOR_LAYER_CUBE, ToolCanvas.CUBE, PaletteContent.NONE, false, true, true, false),
    ATMOSPHERE(EditorSetting.GLOBE_SPACE_LAYER_ATMOSPHERE, null, PaletteContent.NONE, false, true, false, true),
    PLAYERS(EditorSetting.WORLD_EDITOR_LAYER_PLAYERS, null, PaletteContent.NONE, false, true, false, false);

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

    // True for the layer that also places what the World Editor's mode places
    public boolean isPlacing() {
        return placing;
    }

    // True for the layer drawn over the biomes
    public boolean isOverlay() {
        return overlay;
    }

    // True for a layer the tools work on, false for one only shown or hidden, which takes no tool canvas
    public boolean isWorked() {
        return toolCanvas != null;
    }

    // True for the globe's block cube, which is turned rather than painted and holds no image
    public boolean isCube() {
        return cube;
    }

    // True for a layer of the world in space around a globe, only shown or hidden
    public boolean isSpace() {
        return space;
    }

    // True for a layer listed only while the world is a globe
    public boolean isGlobeOnly() {
        return cube || space;
    }
}
