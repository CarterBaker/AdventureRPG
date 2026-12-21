package editor.bootstrap.stylebuilderpipeline;

import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterViewTemplateStruct;
import editor.bootstrap.filemenupipeline.filemenu.FileMenuTableStruct;
import editor.bootstrap.filemenupipeline.util.FileMenuAction;

public class StyleBuilderSetting {

    /*
     * Every constant the style builder pipeline owns, the window it runs in included:
     * its manager and branches first, then its runtime context.
     */

    // Style Builder Manager
    public static final String STYLE_BUILDER_LAYER_HULL = "HULL";
    public static final String STYLE_BUILDER_MESSAGE_NONE = "Select a style first";
    public static final String STYLE_BUILDER_LABEL_HULL = "Hull";
    public static final String STYLE_BUILDER_LABEL_SEPARATOR = "  ·  ";
    public static final String STYLE_BUILDER_PALETTE_STYLES = "Styles";
    public static final String STYLE_BUILDER_ROW_STYLE = "style:";
    public static final String STYLE_BUILDER_ROW_AS_BUILT = "as_built";
    public static final String STYLE_BUILDER_AS_BUILT = "As Built";
    public static final String STYLE_BUILDER_MESSAGE_PICK_SLOT = "Pick a slot in the Layers tab, then drop a material";
    public static final String STYLE_BUILDER_MESSAGE_NOT_TEXTURE = "Only a texture of the game's packs paints a slot";
    public static final String STYLE_BUILDER_MESSAGE_SAVED = "Saved ";
    public static final String STYLE_BUILDER_MESSAGE_SAVE_FAILED = "Could not save ";
    public static final String STYLE_BUILDER_MESSAGE_REVERTED = "Reverted ";

    // Preview
    public static final int PREVIEW_CUBE_SUB_VOXELS = 16;
    public static final int PREVIEW_GAP_SUB_VOXELS = 8;
    public static final int PREVIEW_PICKED_SUB_VOXELS = 32;

    // Menus
    public static final String MENU_VIEWER = "editor/StyleBuilder/Viewer";
    public static final int ENTRY_STATUS = 0;

    // Rows
    public static final String TEMPLATE_HEADER_ROW = "editor/StyleBuilder/style_builder_header_row";
    public static final String TEMPLATE_ITEM_ROW = "editor/StyleBuilder/style_builder_item_row";
    public static final String TEMPLATE_ITEM_ROW_SELECTED = "editor/StyleBuilder/style_builder_item_row_selected";
    public static final String ELEMENT_ROW_LABEL = "style_builder_row_label";
    public static final CharacterViewTemplateStruct ROW_TEMPLATES = new CharacterViewTemplateStruct(
            TEMPLATE_HEADER_ROW,
            TEMPLATE_ITEM_ROW,
            TEMPLATE_ITEM_ROW_SELECTED,
            null,
            null,
            null,
            null,
            null,
            ELEMENT_ROW_LABEL,
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            null);

    // Layers
    public static final String LAYER_TITLE = "Style Builder";

    // Text
    public static final String STATUS_PREFIX = "Style Builder  |  ";
    public static final String STATUS_NONE = "No style chosen — pick one in the Palette tab or the Hierarchy";
    public static final String STATUS_SEPARATOR = "  ·  ";
    public static final String STATUS_MATERIALS = " materials";
    public static final String STATUS_TOO_MANY = " — more than a ship should keep resident; share materials";

    // Style Builder Context
    public static final FileMenuTableStruct FILE_MENU_SHIP_STYLES = new FileMenuTableStruct(
            "editor.bootstrap.editormenupipeline.editormenueventsmanager.menus.StyleBuilderBranch")
            .with(FileMenuAction.NEW, "newStyle")
            .with(FileMenuAction.DUPLICATE, "duplicateStyle")
            .with(FileMenuAction.SAVE, "save")
            .with(FileMenuAction.REVERT, "revert");
}
