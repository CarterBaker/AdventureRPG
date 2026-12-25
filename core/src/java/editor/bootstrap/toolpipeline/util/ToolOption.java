package editor.bootstrap.toolpipeline.util;

import editor.bootstrap.toolpipeline.ToolSetting;

public enum ToolOption {

    /*
     * The settings a tool works with, shown under it in the Tools panel the
     * way a paint program's tool options are. Size is the brush tip's radius,
     * Strength how far each stamp takes what lies under it, and Twist how
     * far, in degrees, a swirl turns what lies at its centre; Scale is how
     * large a body part is placed, Turn how far it turns about the loop it
     * joins by, Comb which way laid fur lies along the surface, Detail
     * the face size the topology brush evens faces toward, Length and Width
     * how long and how wide a new strand of hair grows, and Depth how many
     * layers of cubes one stamp of an item's brush builds or digs at most. Mirror makes
     * every edit to one side of a character to its twin across the body as
     * well, X-Ray picks through the surface as if it were glass, Wireframe
     * draws the edges of the mesh worked over its surface, Gizmo stands the
     * transform handles on the selection, Ghosts how many poses before and after the
     * playhead stand about the character, Motion Path whether the line the
     * bone picked travels is drawn, and Shape which
     * shape a viewer shows a material on, Select By whether a mesh is picked
     * by its vertices, edges or faces, and Piece whether a construct is
     * built of whole blocks or of their sub-block octants. Each canvas declares the range, step and
     * starting value of every option it honours, since each measures in its
     * own units. Most options belong to the tools that carry them; a canvas
     * option belongs to every tool on the canvases that honour it, and is
     * listed under the tool's own.
     */

    SIZE(ToolSetting.TOOL_OPTION_SIZE),
    STRENGTH(ToolSetting.TOOL_OPTION_STRENGTH),
    TWIST(ToolSetting.TOOL_OPTION_TWIST),
    SCALE(ToolSetting.TOOL_OPTION_SCALE),
    COMB(ToolSetting.TOOL_OPTION_COMB),
    TURN(ToolSetting.TOOL_OPTION_TURN),
    DETAIL(ToolSetting.TOOL_OPTION_DETAIL),
    LENGTH(ToolSetting.TOOL_OPTION_LENGTH),
    WIDTH(ToolSetting.TOOL_OPTION_WIDTH),
    MIRROR(ToolSetting.TOOL_OPTION_MIRROR, true),
    XRAY(ToolSetting.TOOL_OPTION_XRAY, true),
    WIREFRAME(ToolSetting.TOOL_OPTION_WIREFRAME, true),
    GIZMO(ToolSetting.TOOL_OPTION_GIZMO, true),
    GHOSTS(ToolSetting.TOOL_OPTION_GHOSTS, true),
    MOTION_PATH(ToolSetting.TOOL_OPTION_MOTION_PATH, true),
    SHAPE(ToolSetting.TOOL_OPTION_SHAPE, true),
    ELEMENT(ToolSetting.TOOL_OPTION_ELEMENT, true),
    DEPTH(ToolSetting.TOOL_OPTION_DEPTH),
    SPACING(ToolSetting.TOOL_OPTION_SPACING),
    PIECE(ToolSetting.TOOL_OPTION_PIECE, true);

    // Values
    public static final ToolOption[] VALUES = values();

    // Internal
    private final String label;
    private final boolean canvasWide;

    // Constructor \\

    ToolOption(String label) {
        this(label, false);
    }

    ToolOption(String label, boolean canvasWide) {

        this.label = label;
        this.canvasWide = canvasWide;
    }

    // Accessible \\

    public String getLabel() {
        return label;
    }

    public boolean isCanvasWide() {
        return canvasWide;
    }
}
