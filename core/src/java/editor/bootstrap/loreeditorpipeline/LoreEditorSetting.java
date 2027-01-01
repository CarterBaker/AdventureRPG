package editor.bootstrap.loreeditorpipeline;

import editor.bootstrap.filemenupipeline.filemenu.FileMenuTableStruct;
import editor.bootstrap.filemenupipeline.util.FileMenuAction;
import editor.bootstrap.infopipeline.InfoSetting;

public class LoreEditorSetting {

    /*
     * Every constant the lore editor pipeline owns: its manager first, then its panel and its file menu.
     */

    // Lore Editor Manager
    public static final String[] LORE_EDITOR_SECTION_SCHEMAS = {
            InfoSetting.INFO_SCHEMA_HISTORIES, InfoSetting.INFO_SCHEMA_LORES};
    public static final String[] LORE_EDITOR_SECTION_TITLES = {"What happened", "How the world works"};
    public static final int LORE_EDITOR_SECTION_HISTORIES = 0;
    public static final String LORE_EDITOR_MESSAGE_REFUSED = "Lore not applied: ";

    // Lore Editor Panel System
    public static final String LORE_EDITOR_MENU = "editor/LoreEditor/LoreEditor";
    public static final int ENTRY_STATUS = 0;
    public static final int ENTRY_LIST_ROWS = 1;
    public static final int ENTRY_DETAIL_ROWS = 2;
    public static final String TEMPLATE_HEADER_ROW = "editor/LoreEditor/lore_editor_header_row";
    public static final String TEMPLATE_TEXT_ROW = "editor/LoreEditor/lore_editor_text_row";
    public static final String TEMPLATE_DETAIL_ROW = "editor/LoreEditor/lore_editor_detail_row";
    public static final String TEMPLATE_SECTION_ROW = "editor/LoreEditor/lore_editor_section_row";
    public static final String TEMPLATE_ENTRY_ROW = "editor/LoreEditor/lore_editor_entry_row";
    public static final String TEMPLATE_ENTRY_ROW_SELECTED = "editor/LoreEditor/lore_editor_entry_row_selected";
    public static final String ELEMENT_ROW_LABEL = "lore_editor_row_label";
    public static final String ELEMENT_ROW_VALUE = "lore_editor_row_value";
    public static final String ROW_KEY_SEPARATOR = ":";
    public static final String TEXT_NOT_WRITTEN = "Nothing written yet";
    public static final String TEXT_SECTION_OPENED = "-  ";
    public static final String TEXT_SECTION_CLOSED = "+  ";
    public static final String TEXT_NO_SELECTION = "Pick an entry to see who knows it";
    public static final String TEXT_HINT_EDIT = "Change it in Properties";
    public static final String TEXT_HINT_FILE = "New, Duplicate and Delete: the File menu";
    public static final String TEXT_NOT_HELD = "Nobody knows this until the problem below is put right";
    public static final String TEXT_NOT_PAST = "This has not happened yet, so nobody knows of it";
    public static final String TEXT_KNOWN_BY = "Known by: ";
    public static final String TEXT_KNOWN_BY_EVERYBODY = "every adult";
    public static final String TEXT_KNOWN_BY_SEPARATOR = ", ";
    public static final String TEXT_SURE = "Most people: sure of it";
    public static final String TEXT_FORMAT_SURE_KEENEST = "%s: sure of it";
    public static final String TEXT_HEARD = "Most people: heard of it";
    public static final String TEXT_SHARE_NOBODY = "Nobody";
    public static final String TEXT_SHARE_EVERYBODY = "Everybody";
    public static final String TEXT_FORMAT_SHARE_RARE = "1 in %,d";
    public static final String TEXT_FORMAT_SHARE_COMMON = "%d in 100";
    public static final float SHARE_NOBODY_BELOW = 0.000001f;
    public static final float SHARE_COMMON_FROM = 0.1f;
    public static final float SHARE_EVERYBODY_FROM = 0.995f;
    public static final int SHARE_PERCENT = 100;

    // Lore Editor Context
    public static final FileMenuTableStruct FILE_MENU_LORE_EDITOR = new FileMenuTableStruct(
            "editor.bootstrap.editormenupipeline.editormenueventsmanager.menus.LoreEditorBranch")
            .with(FileMenuAction.NEW, "newEntry")
            .with(FileMenuAction.DUPLICATE, "duplicateEntry")
            .with(FileMenuAction.SAVE, "save")
            .with(FileMenuAction.SAVE_ALL, "saveAll")
            .with(FileMenuAction.REVERT, "revert")
            .with(FileMenuAction.DELETE, "deleteEntry");
}
