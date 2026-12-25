package editor.bootstrap.charactereditorpipeline.charactereditor;

import editor.bootstrap.charactereditorpipeline.CharacterEditorSetting;
import editor.bootstrap.propertiespipeline.util.PaletteContent;
import editor.bootstrap.toolpipeline.util.ToolCanvas;

public enum CharacterEditorMode {

    /*
     * What the character editor's panels work on: Appearance the default features, colors, palettes, every slider the
     * creator offers and the build, Equipment the anchors worn and held gear hangs from, Mesh the vertices and faces of
     * a worn part, Topology the edges and faces those vertices are joined by, Sculpt that part's surface under the
     * brush, Weights the bones each of its vertices follows, Paint the texture maps it is coloured by, Rig the bones
     * themselves and the slider channels they offer, and UV the seams that cut the part's surface and the faces
     * unwrapped flat, their UVs laid out in the UV Editor beside it, Pose the bones turned about their joints as a
     * modeller's pose mode turns them, the mesh following, a pose held only to work in that every modelling tab shows,
     * and Hair the strands of the groom open, grown over the part's surface and turned into cards when exported.
     * Sculpt's Brush also places the body part chosen in the Stamps tab, its bones grafted onto the rig and its mesh
     * merged into the body. Each mode that takes viewport input is its own tool canvas; the mesh modes edit the part's
     * mesh file in any pose, their edits carried back to the bind pose, Rig holds the bind pose so the character stands
     * exactly as its mesh and rig are authored, and those that show the vertices draw them over the body. Each carries
     * the hint the status bar shows while it is open, and every other mode either stands in the one pose it names, as
     * Appearance stands idle the way the game's creator shows the player, or lets its rows pick the pose the preview
     * strikes — the mesh modes in the bind pose by default, their vertices moved there alone. Each is its own character
     * tool tab; Mesh, Topology, Sculpt, Weights, Rig and UV list the regions as their layers, Paint the paint layers of
     * the map painted, and the rest work on the whole character; Topology lists the regions too, Hair works on the
     * whole character. The modes that take tools frame the region picked and share their view with one another's tabs
     * stacked in the same dock.
     */

    APPEARANCE(
            CharacterEditorSetting.CHARACTER_EDITOR_MODE_APPEARANCE,
            null,
            false,
            false,
            false,
            false,
            CharacterEditorPose.IDLE,
            null,
            PaletteContent.NONE),
    EQUIPMENT(
            CharacterEditorSetting.CHARACTER_EDITOR_MODE_EQUIPMENT,
            null,
            false,
            false,
            false,
            false,
            null,
            null,
            PaletteContent.ROWS),
    MESH(
            CharacterEditorSetting.CHARACTER_EDITOR_MODE_MESH,
            ToolCanvas.CHARACTER_MESH,
            true,
            false,
            true,
            true,
            null,
            CharacterEditorSetting.CHARACTER_EDITOR_STATUS_MESH_HINT,
            PaletteContent.ROWS),
    TOPOLOGY(
            CharacterEditorSetting.CHARACTER_EDITOR_MODE_TOPOLOGY,
            ToolCanvas.CHARACTER_TOPOLOGY,
            true,
            false,
            true,
            false,
            null,
            CharacterEditorSetting.CHARACTER_EDITOR_STATUS_TOPOLOGY_HINT,
            PaletteContent.ROWS),
    SCULPT(
            CharacterEditorSetting.CHARACTER_EDITOR_MODE_SCULPT,
            ToolCanvas.CHARACTER_SCULPT,
            true,
            false,
            false,
            false,
            null,
            CharacterEditorSetting.CHARACTER_EDITOR_STATUS_SCULPT_HINT,
            PaletteContent.ROWS),
    WEIGHTS(
            CharacterEditorSetting.CHARACTER_EDITOR_MODE_WEIGHTS,
            ToolCanvas.CHARACTER_WEIGHTS,
            true,
            false,
            true,
            true,
            null,
            null,
            PaletteContent.ROWS),
    PAINT(
            CharacterEditorSetting.CHARACTER_EDITOR_MODE_PAINT,
            ToolCanvas.CHARACTER_PAINT,
            true,
            false,
            false,
            false,
            null,
            CharacterEditorSetting.CHARACTER_EDITOR_STATUS_PAINT_HINT,
            PaletteContent.IMAGE),
    HAIR(
            CharacterEditorSetting.CHARACTER_EDITOR_MODE_HAIR,
            ToolCanvas.CHARACTER_HAIR,
            true,
            false,
            false,
            false,
            null,
            CharacterEditorSetting.CHARACTER_EDITOR_STATUS_HAIR_HINT,
            PaletteContent.ROWS),
    RIG(
            CharacterEditorSetting.CHARACTER_EDITOR_MODE_RIG,
            ToolCanvas.CHARACTER_RIG,
            false,
            true,
            false,
            true,
            null,
            CharacterEditorSetting.CHARACTER_EDITOR_STATUS_RIG_HINT,
            PaletteContent.ROWS),
    UV(
            CharacterEditorSetting.CHARACTER_EDITOR_MODE_UV,
            ToolCanvas.CHARACTER_UV,
            true,
            false,
            true,
            false,
            null,
            CharacterEditorSetting.CHARACTER_EDITOR_STATUS_UV_HINT,
            PaletteContent.IMAGE);

    // Values
    public static final CharacterEditorMode[] VALUES = values();

    // Internal
    private final String label;
    private final ToolCanvas toolCanvas;
    private final boolean meshMode;
    private final boolean bindPose;
    private final boolean vertexOverlay;
    private final boolean drawsBones;
    private final CharacterEditorPose standingPose;
    private final String hint;
    private final PaletteContent paletteContent;

    // Constructor \\

    CharacterEditorMode(
            String label,
            ToolCanvas toolCanvas,
            boolean meshMode,
            boolean bindPose,
            boolean vertexOverlay,
            boolean drawsBones,
            CharacterEditorPose standingPose,
            String hint,
            PaletteContent paletteContent) {

        this.label = label;
        this.toolCanvas = toolCanvas;
        this.meshMode = meshMode;
        this.bindPose = bindPose;
        this.vertexOverlay = vertexOverlay;
        this.drawsBones = drawsBones;
        this.standingPose = standingPose;
        this.hint = hint;
        this.paletteContent = paletteContent;
    }

    // Accessible \\

    public String getLabel() {
        return label;
    }

    public PaletteContent getPaletteContent() {
        return paletteContent;
    }

    public boolean isMeshMode() {
        return meshMode;
    }

    public boolean holdsBindPose() {
        return bindPose;
    }

    public CharacterEditorPose getStandingPose() {
        return standingPose;
    }

    public boolean picksPose() {
        return !bindPose && standingPose == null;
    }

    public boolean showsVertices() {
        return vertexOverlay;
    }

    public boolean paintsMaps() {
        return toolCanvas == ToolCanvas.CHARACTER_PAINT;
    }

    public boolean groomsHair() {
        return toolCanvas == ToolCanvas.CHARACTER_HAIR;
    }

    public boolean editsEdges() {
        return toolCanvas == ToolCanvas.CHARACTER_TOPOLOGY || toolCanvas == ToolCanvas.CHARACTER_MESH;
    }

    public boolean placesParts() {
        return toolCanvas == ToolCanvas.CHARACTER_SCULPT || toolCanvas == ToolCanvas.CHARACTER_MESH;
    }

    public boolean editsVertices() {
        return meshMode && !paintsMaps() && !groomsHair();
    }

    public boolean showsColliders() {
        return toolCanvas == ToolCanvas.CHARACTER_RIG;
    }

    public ToolCanvas getToolCanvas() {
        return toolCanvas;
    }

    public boolean isModeling() {
        return toolCanvas != null;
    }

    public boolean drawsBones() {
        return drawsBones;
    }

    public boolean sharesView() {
        return isModeling();
    }

    public boolean takesRegions() {
        return isModeling() && !paintsMaps() && !groomsHair();
    }

    public boolean listsLayers() {
        return takesRegions() || paintsMaps();
    }

    public String getHint() {
        return hint;
    }
}
