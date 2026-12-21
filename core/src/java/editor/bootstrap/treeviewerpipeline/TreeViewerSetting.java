package editor.bootstrap.treeviewerpipeline;

import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterViewTemplateStruct;
import editor.bootstrap.filemenupipeline.filemenu.FileMenuTableStruct;
import editor.bootstrap.filemenupipeline.util.FileMenuAction;
import engine.root.EngineSetting;

public class TreeViewerSetting {

    /*
     * Every constant the tree viewer pipeline owns, the windows it runs in included: its preview, its actions, then the
     * Tree Planner and Tree Viewer contexts.
     */

    // Tree Viewer Manager
    public static final long TREE_VIEWER_FIRST_SEED = 1L;
    public static final float TREE_VIEWER_AGE_DEFAULT = 1f;
    public static final String TREE_PLANNER_PALETTE_HEADER = "Trees";
    public static final String TREE_VIEWER_MESSAGE_NO_TREE = "Select a tree first";
    public static final String TREE_PLANNER_FIELDS_SUFFIX = " Fields";
    public static final String TREE_VIEWER_MESSAGE_SET = "Set ";
    public static final String TREE_VIEWER_KEY_RESEED = "tree_viewer_reseed";
    public static final String TREE_VIEWER_KEY_YOUNGER = "tree_viewer_younger";
    public static final int TREE_VIEWER_STEP_DOWN = -1;
    public static final String TREE_VIEWER_KEY_OLDER = "tree_viewer_older";
    public static final int TREE_VIEWER_STEP_UP = 1;
    public static final String TREE_VIEWER_MESSAGE_RESEEDED = "Grown from a new seed";
    public static final float TREE_VIEWER_AGE_STEP = 0.1f;
    public static final float TREE_VIEWER_AGE_MIN = 0.05f;
    public static final String TREE_VIEWER_MESSAGE_AGED = "Grown to a new age";
    public static final String TREE_VIEWER_MESSAGE_SAVED = "Saved ";
    public static final String TREE_VIEWER_MESSAGE_SAVE_FAILED = "Could not save ";
    public static final String TREE_VIEWER_MESSAGE_REVERTED = "Reverted ";

    // Tree Preview Branch
    public static final int TREE_VIEWER_LAYER_SHARED = EngineSetting.TREE_LOD_LEVEL_COUNT;
    public static final int TREE_VIEWER_LAYER_COUNT = TREE_VIEWER_LAYER_SHARED + 1;
    public static final float TREE_VIEWER_MIN_FRAME_BLOCKS = 2f;

    // Tool Canvas
    public static final String TREE_VIEWER_HEADER_PREVIEW = "Preview";
    public static final String TREE_VIEWER_LABEL_RESEED = "New Seed";
    public static final String TREE_VIEWER_LABEL_YOUNGER = "Younger";
    public static final String TREE_VIEWER_LABEL_OLDER = "Older";

    // Materials
    public static final String MATERIAL_BARK = "editor/TreeViewerBarkMaterial";
    public static final String MATERIAL_LEAF = "editor/TreeViewerLeafMaterial";
    public static final String MATERIAL_IMPOSTOR = "editor/TreeViewerImpostorMaterial";

    // Impostor
    public static final String UNIFORM_IMPOSTOR_CENTER_Y = "u_impostorCenterY";
    public static final String UNIFORM_IMPOSTOR_RADIUS = "u_impostorRadius";
    public static final String UNIFORM_IMPOSTOR_LAYER = "u_impostorLayer";

    // Render Order
    public static final int DEPTH_TREE = 0;

    // Frame
    public static final float FRAME_HEIGHT_SHARE = 0.5f;

    // Menus
    public static final String MENU_VIEWER = "editor/TreeViewer/Viewer";
    public static final int ENTRY_STATUS = 0;

    // Layers
    public static final String LAYER_KEY_LEVEL = "level_";
    public static final String LAYER_KEY_SHARED = "shared";
    public static final String LAYER_NAME_FULL = "LOD 0 (Full)";
    public static final String LAYER_NAME_LEVEL = "LOD ";
    public static final String LAYER_NAME_SHARED = "Impostor";

    // Text
    public static final String STATUS_PREFIX = "Tree Viewer  |  ";
    public static final String STATUS_NONE = "No tree selected in the Hierarchy";
    public static final String STATUS_HIDDEN = "Every layer is hidden";
    public static final String STATUS_NO_IMPOSTOR = " — no impostor baked yet";
    public static final String STATUS_BAKING = "Baking impostor: ";
    public static final String STATUS_QUEUED = " queued";
    public static final String STATUS_SEPARATOR = "  ·  ";
    public static final String STATUS_VERTICES = " vertices";
    public static final String STATUS_AGE = "Age ";
    public static final String STATUS_SEED = "Seed ";
    public static final String STATUS_PERCENT_SIGN = "%";
    public static final float STATUS_PERCENT = 100f;

    // Tree Planner Context
    public static final FileMenuTableStruct FILE_MENU_TREES = new FileMenuTableStruct(
            "editor.bootstrap.editormenupipeline.editormenueventsmanager.menus.TreeViewerBranch")
            .with(FileMenuAction.NEW, "newTree")
            .with(FileMenuAction.DUPLICATE, "duplicateTree")
            .with(FileMenuAction.SAVE, "save")
            .with(FileMenuAction.REVERT, "revert");
    public static final String TREE_PLANNER_TEMPLATE_HEADER_ROW = "editor/TreePlanner/tree_planner_header_row";
    public static final String TREE_PLANNER_TEMPLATE_ITEM_ROW = "editor/TreePlanner/tree_planner_item_row";
    public static final String TREE_PLANNER_TEMPLATE_ITEM_ROW_SELECTED =
            "editor/TreePlanner/tree_planner_item_row_selected";
    public static final String TREE_PLANNER_TEMPLATE_NUMBER_ROW = "editor/TreePlanner/tree_planner_number_row";
    public static final String TREE_PLANNER_TEMPLATE_CHOICE_ROW = "editor/TreePlanner/tree_planner_choice_row";
    public static final String TREE_PLANNER_ELEMENT_ROW_LABEL = "tree_planner_row_label";
    public static final String TREE_PLANNER_ELEMENT_ROW_VALUE = "tree_planner_row_value";
    public static final String TREE_PLANNER_ELEMENT_ROW_VALUE_BUTTON = "tree_planner_row_value_button";
    public static final String TREE_PLANNER_ELEMENT_ROW_DECREASE = "tree_planner_row_decrease";
    public static final String TREE_PLANNER_ELEMENT_ROW_INCREASE = "tree_planner_row_increase";
    public static final String TREE_PLANNER_ELEMENT_ROW_TRACK = "tree_planner_row_track";
    public static final String TREE_PLANNER_ELEMENT_ROW_KNOB = "tree_planner_row_knob";
    public static final CharacterViewTemplateStruct TREE_PLANNER_ROW_TEMPLATES = new CharacterViewTemplateStruct(
            TREE_PLANNER_TEMPLATE_HEADER_ROW,
            TREE_PLANNER_TEMPLATE_ITEM_ROW,
            TREE_PLANNER_TEMPLATE_ITEM_ROW_SELECTED,
            TREE_PLANNER_TEMPLATE_NUMBER_ROW,
            null,
            TREE_PLANNER_TEMPLATE_CHOICE_ROW,
            null,
            null,
            TREE_PLANNER_ELEMENT_ROW_LABEL,
            TREE_PLANNER_ELEMENT_ROW_VALUE,
            TREE_PLANNER_ELEMENT_ROW_VALUE_BUTTON,
            TREE_PLANNER_ELEMENT_ROW_DECREASE,
            TREE_PLANNER_ELEMENT_ROW_INCREASE,
            TREE_PLANNER_ELEMENT_ROW_TRACK,
            TREE_PLANNER_ELEMENT_ROW_KNOB,
            null,
            null,
            null);
    public static final String TREE_PLANNER_PROPERTIES_TITLE = "Tree Planner";
    public static final String TREE_PLANNER_NODE_LINE_SEPARATOR = "  ";
    public static final String TREE_PLANNER_STATUS_NONE =
            "No tree selected — pick one in the Palette tab or the Hierarchy";
    public static final String TREE_PLANNER_STATUS_SEPARATOR = "  ·  ";
    public static final String TREE_PLANNER_STATUS_AGE = "Age ";
    public static final String TREE_PLANNER_STATUS_SEED = "Seed ";
    public static final String TREE_PLANNER_STATUS_PERCENT_SIGN = "%";
    public static final float TREE_PLANNER_STATUS_PERCENT = 100f;

    // Tree Viewer Context
    public static final String VIEW_CAMERA_SHARE_TREE = "tree";
}
