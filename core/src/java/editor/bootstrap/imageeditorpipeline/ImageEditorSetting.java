package editor.bootstrap.imageeditorpipeline;

import application.bootstrap.imagepipeline.ImageSetting;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterViewTemplateStruct;
import editor.bootstrap.filemenupipeline.filemenu.FileMenuTableStruct;
import editor.bootstrap.filemenupipeline.util.FileMenuAction;
import engine.input.Buttons;

public class ImageEditorSetting {

    /*
     * Every constant the image editor pipeline owns, the window it runs in included: the image editor, the Maps tab,
     * imports and exports, then its runtime context.
     */

    // Image Editor Manager
    public static final String IMAGE_IMPORT_DEFAULT_PACK = "surface/standard";
    public static final String IMAGE_EDITOR_MESSAGE_NONE = "File, New makes an image; the Image row steps through those"
            + " saved";
    public static final String IMAGE_EDITOR_MESSAGE_CREATED = "Image made: ";
    public static final String IMAGE_EXPORT_MESSAGE_NOT_WRITTEN = "A map could not be written for ";
    public static final String IMAGE_EXPORT_MESSAGE_WRITTEN = "Exported maps: ";
    public static final String IMAGE_EXPORT_MESSAGE_TO = " to ";
    public static final String IMAGE_IMPORT_MESSAGE_EXPORT_FIRST =
            "Export the image first; Import takes its exported maps";
    public static final String IMAGE_IMPORT_MESSAGE_REFUSED =
            "Import takes a pack under textures and a texture name with no underscore";
    public static final String IMAGE_IMPORT_MESSAGE_IMPORTED = "Imported and baked the texture ";
    public static final String IMAGE_EDITOR_MESSAGE_NOT_READ = "Image could not be read: ";
    public static final String IMAGE_EDITOR_MESSAGE_REVERTED = "Image reverted: ";
    public static final String IMAGE_EDITOR_MESSAGE_NOT_DELETED = "Image could not be deleted: ";
    public static final String IMAGE_EDITOR_MESSAGE_DELETED = "Image deleted: ";
    public static final String IMAGE_EDITOR_MESSAGE_NOT_SAVED = "Image could not be saved: ";
    public static final String IMAGE_EDITOR_MESSAGE_SAVED = "Image saved: ";
    public static final String IMAGE_STAMP_MESSAGE_NOT_READ = "A stamp picture could not be read: ";
    public static final String IMAGE_STAMP_MESSAGE_PRESSED = "Pressed the stamp ";
    public static final int IMAGE_PAINT_HSB_BRIGHTNESS = 2;
    public static final String IMAGE_EDITOR_MESSAGE_NO_IMAGE = "No image open: File, New makes one";
    public static final String MAPS_MESSAGE_NOT_GENERATED = "This map is not there yet: Generate makes it";
    public static final int IMAGE_EDITOR_SIZE_MIN = 1;
    public static final int IMAGE_EDITOR_SIZE_MAX = 8192;
    public static final int IMAGE_EDITOR_BACKGROUND_PAINT = 3;
    public static final int[] IMAGE_EDITOR_BACKGROUND_COLORS = { 0x00000000, 0xFFFFFFFF, 0x000000FF, 0x00000000 };

    // Image Project Branch
    public static final String IMAGE_EDITOR_USER_DIRECTORY = "Images";
    public static final String IMAGE_FILE_KEY_MAPS = "maps";
    public static final String IMAGE_FILE_KEY_SETTINGS = "settings";

    // Image Editor Layer Branch
    public static final String IMAGE_EDITOR_MESSAGE_LAYER_FULL =
            "An image holds at most " + ImageSetting.IMAGE_MAX_LAYERS
            + " layers";
    public static final String IMAGE_EDITOR_MESSAGE_LAYER_ADDED = "Layer added: ";
    public static final String IMAGE_EDITOR_MESSAGE_LAYER_LAST = "An image keeps at least one layer";
    public static final String IMAGE_EDITOR_MESSAGE_LAYER_REMOVED = "Layer deleted: ";
    public static final String IMAGE_EDITOR_MESSAGE_LAYER_END = "The layer already stands at that end of the stack";
    public static final String IMAGE_EDITOR_MESSAGE_LAYER_MOVED = "Layer moved: ";

    // Image Editor Map Branch
    public static final String MAPS_MESSAGE_ALBEDO = "The albedo is the layers themselves: pick another map to"
            + " generate";
    public static final String MAPS_MESSAGE_GENERATED = "Generated ";
    public static final String MAPS_MESSAGE_CLEARED = "Cleared ";

    // Map Row Utility
    public static final String MAPS_GENERATED_SUFFIX = " (generated)";
    public static final String MAPS_HEADER_SETTINGS_SUFFIX = " Settings";
    public static final String MAPS_HEADER_ALBEDO = "The albedo is the image's own layers";
    public static final String MAPS_LABEL_GENERATE = "Generate";
    public static final String MAPS_LABEL_CLEAR = "Clear";
    public static final String MAP_GENERATE_VALUE_FORMAT = "%.2f";

    // Image Editor Row Branch
    public static final String IMAGE_EDITOR_KEY_IMAGE = "image_editor_image";
    public static final String IMAGE_EDITOR_LABEL_IMAGE = "Image";
    public static final String IMAGE_EDITOR_VALUE_NO_IMAGE = "None";
    public static final String IMAGE_EDITOR_HEADER_NO_IMAGE = "No image open: File, New makes one";
    public static final String IMAGE_EDITOR_HEADER_SIZE = "Size ";
    public static final String IMAGE_EDITOR_SIZE_SEPARATOR = " x ";
    public static final String IMAGE_EDITOR_UNSAVED_SUFFIX = " (unsaved)";
    public static final String IMAGE_EDITOR_HEADER_LAYER = "Layer";
    public static final String IMAGE_EDITOR_KEY_LAYER_NAME = "image_editor_layer_name";
    public static final String IMAGE_EDITOR_LABEL_LAYER_NAME = "Name";
    public static final String IMAGE_EDITOR_KEY_OPACITY = "image_editor_opacity";
    public static final String IMAGE_EDITOR_LABEL_OPACITY = "Opacity";
    public static final float IMAGE_EDITOR_OPACITY_MIN = 0f;
    public static final float IMAGE_EDITOR_OPACITY_MAX = 1f;
    public static final float IMAGE_EDITOR_OPACITY_STEP = 0.05f;
    public static final String IMAGE_EDITOR_HEADER_MAPS = "Maps of ";
    public static final String IMAGE_EDITOR_KEY_MAP_ITEM = "image_editor_map_item";
    public static final String IMAGE_EDITOR_KEY_MAP_SETTING = "image_editor_map_setting";
    public static final String IMAGE_EDITOR_KEY_MAP_GENERATE = "image_editor_map_generate";
    public static final String IMAGE_EDITOR_KEY_MAP_CLEAR = "image_editor_map_clear";

    // Image Exchange Branch
    public static final String IMAGE_EXPORT_DIRECTORY = "Exports";
    public static final String IMAGE_IMPORT_ALIAS_SEPARATOR = "_";
    public static final String IMAGE_IMPORT_MESSAGE_NOT_COPIED = "The maps could not be copied into the textures: ";
    public static final String IMAGE_IMPORT_MESSAGE_NO_MAPS =
            "None of the exported maps is one the game's textures take";
    public static final String IMAGE_EXPORT_EXTENSION = ".png";

    // Image Project Instance
    public static final String IMAGE_EDITOR_DOCUMENT_PREFIX = "image_editor/";

    // Materials
    public static final String MATERIAL_IMAGE = "editor/ImageEditorMaterial";

    // Uniforms
    public static final String UNIFORM_IMAGE_TEXTURE = "u_imageTexture";
    public static final String UNIFORM_HAS_IMAGE = "u_hasImage";
    public static final String UNIFORM_IMAGE_EXTENT = "u_imageExtent";

    // Render Order
    public static final int DEPTH_IMAGE = 0;

    // Pointer
    public static final int BUTTON_PAINT = Buttons.LEFT;
    public static final String SHORTCUT_ERASE_STROKE = "ImageEditor/EraseStroke";
    public static final String SHORTCUT_LINE_STROKE = "ImageEditor/LineStroke";
    public static final String SHORTCUT_PICK_COLOR = "ImageEditor/PickColor";

    // Image Editor Context
    public static final FileMenuTableStruct FILE_MENU_IMAGE_EDITOR = new FileMenuTableStruct(
            "editor.bootstrap.editormenupipeline.editormenueventsmanager.menus.ImageEditorBranch")
            .with(FileMenuAction.NEW, "newImage")
            .with(FileMenuAction.OPEN, "openImage")
            .with(FileMenuAction.DUPLICATE, "copyImage")
            .with(FileMenuAction.SAVE, "saveImage")
            .with(FileMenuAction.SAVE_ALL, "saveAllImages")
            .with(FileMenuAction.REVERT, "revertImage")
            .with(FileMenuAction.DELETE, "deleteImage")
            .with(FileMenuAction.UNDO, "undo")
            .with(FileMenuAction.REDO, "redo")
            .with(FileMenuAction.IMPORT, "importImage")
            .with(FileMenuAction.EXPORT, "exportImage");
    public static final CharacterViewTemplateStruct IMAGE_EDITOR_ROW_TEMPLATES = new CharacterViewTemplateStruct(
            "editor/ImageEditor/image_editor_header_row",
            "editor/ImageEditor/image_editor_item_row",
            "editor/ImageEditor/image_editor_item_row_selected",
            "editor/ImageEditor/image_editor_number_row",
            "editor/ImageEditor/image_editor_text_row",
            "editor/ImageEditor/image_editor_choice_row",
            "editor/ImageEditor/image_editor_action_row",
            "editor/ImageEditor/image_editor_pair_row",
            "image_editor_row_label",
            "image_editor_row_value",
            "image_editor_row_value_button",
            "image_editor_row_decrease",
            "image_editor_row_increase",
            "image_editor_row_track",
            "image_editor_row_knob",
            "image_editor_row_pair_label",
            "image_editor_row_pair_value",
            "image_editor_row_pair_value_button");
}
