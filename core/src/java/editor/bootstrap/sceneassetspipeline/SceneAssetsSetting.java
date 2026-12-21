package editor.bootstrap.sceneassetspipeline;

public class SceneAssetsSetting {

    /*
     * Every constant the scene assets pipeline owns, the panel systems its windows create included.
     */

    // Scene Assets Manager
    public static final String SCENE_ASSETS_STATUS_NO_DEV = "no Dev window";
    public static final float SCENE_ASSETS_OWNER_SECONDS = 2f;
    public static final float SCENE_ASSETS_WATCH_SECONDS = 0.5f;
    public static final String SCENE_ASSETS_STATUS_WATCHING = "watching ";

    // Scene Asset Kind
    public static final String SCENE_ASSETS_LABEL_POINTED = "Pointed at";
    public static final String SCENE_ASSETS_LABEL_BLOCKS = "Blocks in view";
    public static final String SCENE_ASSETS_LABEL_BIOMES = "Biomes in view";
    public static final String SCENE_ASSETS_LABEL_TEXTURES = "Textures in view";
    public static final String SCENE_ASSETS_LABEL_MATERIALS = "Materials in view";
    public static final String SCENE_ASSETS_LABEL_SHADERS = "Shaders in view";

    // Scene Assets Row Branch
    public static final String SCENE_ASSETS_ROW_BLOCK = "Block";
    public static final String SCENE_ASSETS_ROW_BIOME = "Biome";
    public static final String SCENE_ASSETS_ROW_FACE = "Face hit";
    public static final String SCENE_ASSETS_FORMAT_FACE = "%s: %s";
    public static final String SCENE_ASSETS_FORMAT_FACE_TEXTURE = "Texture %s";
    public static final String SCENE_ASSETS_ROW_MATERIAL = "Material";
    public static final String SCENE_ASSETS_ROW_SHADER = "Shader";
    public static final String SCENE_ASSETS_ROW_CELL = "Block position";
    public static final String SCENE_ASSETS_FORMAT_CELL = "%d, %d, %d";
    public static final String SCENE_ASSETS_TEXT_NOTHING_POINTED = "Nothing under the crosshair";
    public static final String SCENE_ASSETS_TEXT_EMPTY = "";
    public static final String SCENE_ASSETS_FORMAT_TEXTURE_BLOCK = "%s  |  %s";
    public static final String SCENE_ASSETS_FORMAT_TEXTURE_BLOCKS = "%s  |  %s and %d more";
    public static final String SCENE_ASSETS_FORMAT_SHADER_MATERIALS = "%d materials";
    public static final String SCENE_ASSETS_TEXT_NO_TEXTURE = "untextured";
    public static final String SCENE_ASSETS_FORMAT_TILE = "%s (%s)";

    // Templates
    public static final String TEMPLATE_SECTION_ROW = "editor/SceneAssets/scene_assets_section_row";
    public static final String TEMPLATE_ROW = "editor/SceneAssets/scene_assets_row";
    public static final String TEMPLATE_LINK_ROW = "editor/SceneAssets/scene_assets_link_row";
    public static final String TEMPLATE_TEXT_ROW = "editor/SceneAssets/scene_assets_text_row";

    // Elements
    public static final String ELEMENT_ROW_LABEL = "scene_assets_row_label";
    public static final String ELEMENT_ROW_VALUE = "scene_assets_row_value";

    // Entry Points
    public static final int ENTRY_TITLE = 0;
    public static final int ENTRY_ROWS = 1;

    // Text
    public static final String TEXT_SECTION_OPENED = "- ";
    public static final String TEXT_SECTION_CLOSED = "+ ";
    public static final String TEXT_HINT_OPEN_DEV = "Open a Dev window: this tab lists what it shows as you play";

    // Formats
    public static final String FORMAT_TITLE = "Scene Assets: %s";
    public static final String FORMAT_ROW_KEY = "%d:%d";
    public static final String ROW_KEY_SEPARATOR = ":";

    // Scene Assets Panel System
    public static final String SCENE_ASSETS_MENU = "editor/SceneAssets/SceneAssets";

    // Dev Scene Assets System
    public static final float SCENE_ASSETS_PICK_SECONDS = 0.1f;
    public static final float SCENE_ASSETS_SCAN_SECONDS = 1f;
    public static final int SCENE_ASSETS_SCAN_COLUMNS = 32;
    public static final int SCENE_ASSETS_SCAN_ROWS = 18;
    public static final float SCENE_ASSETS_SCAN_DISTANCE = 256f;
}
