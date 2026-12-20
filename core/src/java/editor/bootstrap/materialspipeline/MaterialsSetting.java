package editor.bootstrap.materialspipeline;

import editor.runtime.EditorSetting;

public class MaterialsSetting {

    /*
     * Every constant the materials pipeline owns: material fields, parameters, maps, thumbnails and status text.
     */

    // Materials Manager
    public static final String MATERIALS_DEFAULT_MATERIAL = EditorSetting.CHARACTER_HAIR_DEFAULT_TEXTURE;
    public static final String MATERIALS_EXPORT_DIRECTORY = "Materials";
    public static final String MATERIALS_MESSAGE_NOT_IMAGE = "Not an image the map can take: ";
    public static final String MATERIALS_MESSAGE_IMAGE = "Image laid: ";
    public static final int MATERIALS_PARAMETER_TILING = 3;
    public static final String MATERIALS_MESSAGE_NOT_WRITTEN = "The material could not be written: ";
    public static final String MATERIALS_MESSAGE_CREATED = "Material made: ";
    public static final String MATERIALS_MESSAGE_NOT_READ = "The material could not be read: ";
    public static final String MATERIALS_MESSAGE_SAVED = "Material saved: ";
    public static final String MATERIALS_MESSAGE_REVERTED = "Material reverted: ";
    public static final String MATERIALS_MESSAGE_NOT_DELETED = "The material could not be deleted: ";
    public static final String MATERIALS_MESSAGE_DELETED = "Material deleted: ";
    public static final String MATERIALS_MESSAGE_EXPORT_FIRST =
            "Export the material first; Import takes its exported maps";
    public static final String MATERIALS_MESSAGE_NONE_OPEN = "No material is open: File, New or Open makes one";
    public static final float[] MATERIALS_PARAMETER_DEFAULT = { 1f, 1f, 1f, 1f, 1f, 0f, 0f };

    // Material Document Struct
    public static final float[] MATERIALS_PARAMETER_MIN = { 0f, 0f, 0f, 0.25f, 0f, -1f, -1f };
    public static final float[] MATERIALS_PARAMETER_MAX = { 1f, 1f, 1f, 8f, 2f, 1f, 1f };

    // Material Document Branch
    public static final String MATERIALS_WORKSPACE_DIRECTORY = "Materials";
    public static final String MATERIALS_FIELD_BASE = "base";
    public static final String MATERIALS_FIELD_MAPS = "maps";
    public static final String MATERIALS_FIELD_IMAGES = "images";
    public static final String MATERIALS_FIELD_PARAMETERS = "parameters";
    public static final String[] MATERIALS_PARAMETER_KEYS = {
            "red", "green", "blue", "tiling", "normal_strength", "roughness", "metallic" };

    // Material Sample Branch
    public static final String MATERIALS_PREVIEW_IMAGE_PREFIX = "material/preview/";
    public static final int MATERIALS_MAP_ALBEDO = 0;
    public static final int MATERIALS_MAP_NORMAL = 1;
    public static final int MATERIALS_PARAMETER_NORMAL_STRENGTH = 4;
    public static final int MATERIALS_MAP_ROUGHNESS = 5;
    public static final int MATERIALS_PARAMETER_ROUGHNESS = 5;
    public static final int MATERIALS_MAP_METALLIC = 4;
    public static final int MATERIALS_PARAMETER_METALLIC = 6;
    public static final int MATERIALS_PARAMETER_RED = 0;
    public static final int MATERIALS_PARAMETER_GREEN = 1;
    public static final int MATERIALS_PARAMETER_BLUE = 2;
    public static final float MATERIALS_NORMAL_MIDDLE = 0.5f;

    // Material Thumbnail Branch
    public static final int MATERIALS_THUMBNAIL_SIZE = 96;
    public static final int MATERIALS_THUMBNAIL_MAP = 0;

    // Material Row Branch
    public static final String MATERIALS_KEY_BASE = "material_base";
    public static final String MATERIALS_LABEL_BASE = "Base";
    public static final String MATERIALS_HEADER_MAPS = "Maps";
    public static final String MATERIALS_KEY_MAP = "material_map";
    public static final String MATERIALS_KEY_IMAGE = "material_image";
    public static final String MATERIALS_LABEL_IMAGE_PREFIX = "Choose ";
    public static final String MATERIALS_LABEL_IMAGE_SUFFIX = " Image";
    public static final String MATERIALS_HEADER_PARAMETERS = "Settings";
    public static final String MATERIALS_KEY_PARAMETER = "material_parameter";
    public static final String[] MATERIALS_PARAMETER_LABELS = {
            "Base Color Red", "Base Color Green", "Base Color Blue", "Tiling", "Normal Strength", "Roughness Offset",
            "Metallic Offset" };
    public static final float[] MATERIALS_PARAMETER_STEP = { 0.01f, 0.01f, 0.01f, 0.25f, 0.05f, 0.05f, 0.05f };
    public static final String MATERIALS_KEY_MATERIAL = "material_chosen";
    public static final String MATERIALS_LABEL_MATERIAL = "Material";
    public static final String MATERIALS_TEXT_NEW_HINT = "File, New makes a material from this one";
    public static final String MATERIALS_TEXT_FROM_BASE = "From Base";

    // Material History Branch
    public static final int MATERIALS_HISTORY_MAX_STEPS = 64;

    // Menus
    public static final String MENU_MATERIALS = "editor/Materials/Materials";

    // Templates
    public static final String TEMPLATE_HEADER_ROW = "editor/Materials/materials_header_row";
    public static final String TEMPLATE_TEXT_ROW = "editor/Materials/materials_text_row";
    public static final String TEMPLATE_DETAIL_ROW = "editor/Materials/materials_detail_row";
    public static final String TEMPLATE_GRID_ROW = "editor/Materials/materials_grid_row";
    public static final String TEMPLATE_MATERIAL_TILE = "editor/Materials/materials_material_tile";
    public static final String TEMPLATE_MATERIAL_TILE_SELECTED = "editor/Materials/materials_material_tile_selected";
    public static final String TEMPLATE_DOCUMENT_ROW = "editor/Materials/materials_document_row";
    public static final String TEMPLATE_DOCUMENT_ROW_SELECTED = "editor/Materials/materials_document_row_selected";

    // Elements
    public static final String ELEMENT_ROW_LABEL = "materials_row_label";
    public static final String ELEMENT_ROW_THUMBNAIL = "materials_row_thumbnail";
    public static final String ELEMENT_ROW_VALUE = "materials_row_value";

    // Grid
    public static final float TILE_MIN_WIDTH_PIXELS = 76f;
    public static final float TILE_MAX_WIDTH_PIXELS = 112f;
    public static final float TILE_SPACING_PIXELS = 4f;
    public static final float TILE_LABEL_PIXELS = 18f;

    // Entry Points
    public static final int ENTRY_STATUS = 0;
    public static final int ENTRY_MATERIALS = 1;
    public static final int ENTRY_DETAILS = 2;
    public static final int ENTRY_LIST_TITLE = 3;

    // Text
    public static final String TEXT_NO_MATERIALS = "No materials yet: import a texture through the Image Editor";
    public static final String TEXT_NAME = "Name";
    public static final String TEXT_PACK = "Pack";
    public static final String TEXT_BASE = "Base";
    public static final String TEXT_WORKSPACE = "Workspace";
    public static final String TEXT_DRAGGING = "Let go over an Item Editor's part to colour it";
    public static final String TEXT_PICK_HINT = "Pick a material for the Hair tab's strands and Brush";
    public static final String TEXT_DRAG_HINT = "Drag a material onto an item's part in the Item Editor";
    public static final String TEXT_HAIR_HINT = "Hair cards draw as intended only with hair materials";
    public static final String TEXT_PAINT_HINT = "The Paint tab's Material tool lays every map of the material chosen";
    public static final String TEXT_DOCUMENT_HINT = "Hair and items take its base until it is imported";

    // Formats
    public static final String FORMAT_LIST_TITLE = "Materials (%d)";
    public static final String FORMAT_STATUS = "Chosen: %s";
}
