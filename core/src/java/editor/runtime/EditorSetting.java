package editor.runtime;

public class EditorSetting {

    /*
     * The editor's shared constants and the window contexts' own: the menus each editor window opens, the toolbar's
     * menus the search reads, the name length every name dialog takes, the step count of every value slider, what
     * Open says of a file outside the workspace, the scene target and flat view every viewport draws through, the
     * kinds of view stacked tabs share, the materials the voxel and ship previews draw items with, and the alpha of a
     * hidden layer's eye. A constant only one pipeline reads lives in that pipeline's Setting.
     */

    // Window \\

    // Editor Main Window Context
    public static final String MENU_EDITOR_BASE = "editor/EditorWindow/Base";
    public static final String MENU_EDITOR_TOOLBAR = "editor/EditorWindow/Toolbar";

    // Editor Secondary Window Context
    public static final String MENU_EDITOR_SECONDARY = "editor/EditorWindow/Secondary";
    public static final String MENU_EDITOR_TITLE_BAR = "editor/EditorWindow/TitleBar";

    // Editor Toolbar System
    public static final String[] MENU_BAR_MENU_ELEMENTS = {
            "tools_menu",
            "assets_menu",
            "mesh_menu",
            "animations_menu",
            "materials_menu",
            "world_menu",
            "media_menu",
            "dialogue_menu",
            "debug_menu" };
    public static final String ELEMENT_SEARCH_MENU = "search_menu";

    // Dialogs \\

    // Names
    public static final int NAME_INPUT_MAX_LENGTH = 32;

    // Value Sliders
    public static final int INFO_SLIDER_STEPS = 40;

    // Workspace
    public static final String WORKSPACE_MESSAGE_OUTSIDE = "Open takes a file from ";

    // Viewports \\

    // Scene Target
    public static final String FBO_EDITOR_SCENE = "EditorScene";
    public static final String FBO_EDITOR_VIEWER = "EditorViewer";

    // Flat View
    public static final String MESH_EDITOR_VIEWPORT_QUAD = "editor/EditorViewportQuad";
    public static final String FLAT_VIEW_UNIFORM_UV_TO_CLIP = "u_uvToClip";

    // View Camera Share
    public static final String VIEW_CAMERA_SHARE_CHARACTER = "character";
    public static final String VIEW_CAMERA_SHARE_VOXEL = "voxel";

    // Item Viewer
    public static final String ITEM_VIEWER_MATERIAL = "editor/ShipViewerMaterial";
    public static final String ITEM_VIEWER_PAINTED_MATERIAL = "editor/ShipViewerPaintedMaterial";
    public static final String ITEM_VIEWER_UNIFORM_CUTAWAY_HEIGHT = "u_cutawayHeight";
    public static final float ITEM_VIEWER_CUTAWAY_NONE = 100000f;

    // Layers
    public static final float LAYERS_EYE_HIDDEN_ALPHA = 0.25f;
}
