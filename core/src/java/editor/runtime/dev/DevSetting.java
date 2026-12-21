package editor.runtime.dev;

import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterViewTemplateStruct;

public class DevSetting {

    /*
     * The constants only the Dev window's context reads: the title of its Properties preview, the row templates its
     * info rows are drawn with, and the Layers title of what plays in the Preview.
     */

    // Dev Context
    public static final String DEV_INFO_PROPERTIES_TITLE = "Preview";
    public static final CharacterViewTemplateStruct DEV_INFO_ROW_TEMPLATES = new CharacterViewTemplateStruct(
            "editor/DevInfo/dev_info_header_row",
            null,
            null,
            null,
            "editor/DevInfo/dev_info_text_row",
            null,
            null,
            null,
            "dev_info_row_label",
            "dev_info_row_value",
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            null);
    public static final String RECORDER_LAYERS_TITLE_PREVIEW = "Played in the Preview";
}
