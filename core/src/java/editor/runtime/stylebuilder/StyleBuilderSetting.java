package editor.runtime.stylebuilder;

import editor.runtime.characterview.panel.CharacterViewTemplateStruct;

public class StyleBuilderSetting {

    /*
     * Constants used only by StyleBuilderContext — how its preview lays the
     * slots out, its menu, the row templates the Palette tab lists styles
     * with, and the text of its status line.
     */

    // Preview — every slot a cube of its material along x a gap apart, in sub-voxels, the slot picked standing taller
    public static final int PREVIEW_CUBE_SUB_VOXELS = 16;
    public static final int PREVIEW_GAP_SUB_VOXELS = 8;
    public static final int PREVIEW_PICKED_SUB_VOXELS = 32;

    // Menus — entry points in the order the menu lists them
    public static final String MENU_VIEWER = "editor/StyleBuilder/Viewer";
    public static final int ENTRY_STATUS = 0;

    // Rows — the templates of the builder's menu the Palette tab lists its rows with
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

    // Layers — the title the Layers tab gives the builder's slots
    public static final String LAYER_TITLE = "Style Builder";

    // Text
    public static final String STATUS_PREFIX = "Style Builder  |  ";
    public static final String STATUS_NONE = "No style chosen — pick one in the Palette tab or the Hierarchy";
    public static final String STATUS_SEPARATOR = "  ·  ";
    public static final String STATUS_MATERIALS = " materials";
    public static final String STATUS_TOO_MANY = " — more than a ship should keep resident; share materials";
}
