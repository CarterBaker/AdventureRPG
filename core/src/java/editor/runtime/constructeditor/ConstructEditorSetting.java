package editor.runtime.constructeditor;

import editor.runtime.characterview.panel.CharacterViewTemplateStruct;
import engine.input.Buttons;

public class ConstructEditorSetting {

    /*
     * Constants used only by ConstructEditorContext and ConnectionsContext —
     * the button the editor's tools apply with, the shortcut that turns a
     * stroke to taking away, how far the pointer's ray is walked through the
     * cells, the width of an NPC's marker, their menus, the row templates the
     * Palette tab lists their choices with, and the text of their status
     * lines.
     */

    // Input
    public static final int BUTTON_APPLY = Buttons.LEFT;

    // Shortcuts — held with the Brush or Fill, Ctrl takes away what they would lay
    public static final String SHORTCUT_INVERT_STROKE = "ConstructEditor/InvertStroke";

    // Cast — the most cells the pointer's ray walks before it gives up
    public static final int CAST_MAX_STEPS = 512;

    // Shown — an NPC's marker post is this many sub-voxels across
    public static final int SPAWN_MARKER_WIDTH_SUB_VOXELS = 4;

    // Menus — entry points in the order the menu lists them
    public static final String MENU_VIEWER = "editor/ConstructEditor/Viewer";
    public static final String MENU_CONNECTIONS = "editor/ConstructEditor/Connections";
    public static final int ENTRY_STATUS = 0;

    // Rows — the templates of the editor's menu the Palette tab lists its rows with
    public static final String TEMPLATE_HEADER_ROW = "editor/ConstructEditor/construct_editor_header_row";
    public static final String TEMPLATE_ITEM_ROW = "editor/ConstructEditor/construct_editor_item_row";
    public static final String TEMPLATE_ITEM_ROW_SELECTED =
            "editor/ConstructEditor/construct_editor_item_row_selected";
    public static final String ELEMENT_ROW_LABEL = "construct_editor_row_label";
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

    // Layers — the title the Layers tab gives the editor's layers
    public static final String LAYER_TITLE = "Construct Editor";

    // Text
    public static final String STATUS_PREFIX = "Construct Editor  |  ";
    public static final String STATUS_NONE = "No construct chosen — pick one in the Palette tab or the Hierarchy";
    public static final String STATUS_SEPARATOR = "  ·  ";
    public static final String STATUS_BLOCKS = " blocks";
    public static final String STATUS_LAYER_SEPARATOR = " / ";
    public static final String STATUS_AS_AUTHORED = "as authored";
    public static final String STATUS_BUILT_IN = "built in ";

    // Connections Rows — the Connections tab's pieces, picked up and carried while held
    public static final String TEMPLATE_CONNECTIONS_ITEM_ROW = "editor/ConstructEditor/connections_item_row";
    public static final String TEMPLATE_CONNECTIONS_ITEM_ROW_SELECTED =
            "editor/ConstructEditor/connections_item_row_selected";
    public static final CharacterViewTemplateStruct CONNECTIONS_ROW_TEMPLATES = new CharacterViewTemplateStruct(
            TEMPLATE_HEADER_ROW,
            TEMPLATE_CONNECTIONS_ITEM_ROW,
            TEMPLATE_CONNECTIONS_ITEM_ROW_SELECTED,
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

    // Connections Layers — the title the Layers tab gives the assembly
    public static final String CONNECTIONS_LAYER_TITLE = "Connections";

    // Connections Text
    public static final String CONNECTIONS_STATUS_PREFIX = "Connections  |  ";
    public static final String CONNECTIONS_STATUS_NONE =
            "No pieces — click or drag a partial construct from the Palette tab";
    public static final String CONNECTIONS_STATUS_PIECES = " pieces";
}
