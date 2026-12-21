package editor.bootstrap.architecturebuilderpipeline;

import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterViewTemplateStruct;
import editor.bootstrap.filemenupipeline.filemenu.FileMenuTableStruct;
import editor.bootstrap.filemenupipeline.util.FileMenuAction;

public class ArchitectureBuilderSetting {

    /*
     * Every constant the architecture builder pipeline owns, the window it runs in included:
     * its manager and branches first, then its runtime context.
     */

    // Architecture Builder Manager
    public static final String ARCHITECTURE_BUILDER_MESSAGE_NONE = "Select an architecture first";
    public static final String ARCHITECTURE_BUILDER_PALETTE_ARCHITECTURES = "Architectures";
    public static final String ARCHITECTURE_BUILDER_ROW_ARCHITECTURE = "architecture:";
    public static final String ARCHITECTURE_BUILDER_ROW_EMPTY = "empty";
    public static final String ARCHITECTURE_BUILDER_ROW_FILL = "fill:";
    public static final char ARCHITECTURE_BUILDER_LAYER_SEPARATOR = ':';
    public static final String ARCHITECTURE_BUILDER_LABEL_SEPARATOR = "  ·  ";
    public static final String ARCHITECTURE_BUILDER_MESSAGE_SAVED = "Saved ";
    public static final String ARCHITECTURE_BUILDER_MESSAGE_SAVE_FAILED = "Could not save ";
    public static final String ARCHITECTURE_BUILDER_MESSAGE_REVERTED = "Reverted ";
    public static final String ARCHITECTURE_BUILDER_EMPTY_BLOCK = "As Built";
    public static final String ARCHITECTURE_BUILDER_EMPTY_FURNITURE = "Drawn From Its Table";

    // Architecture Slot Kind
    public static final String ARCHITECTURE_BUILDER_LAYER_BLOCKS = "Blocks";
    public static final String ARCHITECTURE_BUILDER_LAYER_FURNITURE = "Furniture";

    // Preview
    public static final int PREVIEW_WALL_PIECES = 8;
    public static final float PREVIEW_GAP_BLOCKS = 1f;

    // Menus
    public static final String MENU_VIEWER = "editor/ArchitectureBuilder/Viewer";
    public static final int ENTRY_STATUS = 0;

    // Rows
    public static final String TEMPLATE_HEADER_ROW = "editor/ArchitectureBuilder/architecture_builder_header_row";
    public static final String TEMPLATE_ITEM_ROW = "editor/ArchitectureBuilder/architecture_builder_item_row";
    public static final String TEMPLATE_ITEM_ROW_SELECTED =
            "editor/ArchitectureBuilder/architecture_builder_item_row_selected";
    public static final String ELEMENT_ROW_LABEL = "architecture_builder_row_label";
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
    public static final String LAYER_TITLE = "Architecture Builder";

    // Text
    public static final String STATUS_PREFIX = "Architecture Builder  |  ";
    public static final String STATUS_NONE = "No architecture chosen — pick one in the Palette tab or the Hierarchy";
    public static final String STATUS_SEPARATOR = "  ·  ";

    // Architecture Builder Context
    public static final FileMenuTableStruct FILE_MENU_ARCHITECTURES = new FileMenuTableStruct(
            "editor.bootstrap.editormenupipeline.editormenueventsmanager.menus.ArchitectureBuilderBranch")
            .with(FileMenuAction.NEW, "newArchitecture")
            .with(FileMenuAction.DUPLICATE, "duplicateArchitecture")
            .with(FileMenuAction.SAVE, "save")
            .with(FileMenuAction.REVERT, "revert");
}
