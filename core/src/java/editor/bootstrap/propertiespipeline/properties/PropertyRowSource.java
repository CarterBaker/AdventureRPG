package editor.bootstrap.propertiespipeline.properties;

import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterViewRowSource;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterViewTemplateStruct;
import editor.bootstrap.propertiespipeline.PropertiesSetting;

public interface PropertyRowSource extends CharacterViewRowSource {

    /*
     * Supplies the value rows of a window that needs no row templates of its own: the Properties tab lists them on its
     * shared ones, steps a number or a choice through stepRow, and types a number or a text through these.
     */

    String getRowText(String key);

    boolean isRowTextValid(String key, String text);

    void setRowText(String key, String text);

    @Override
    default CharacterViewTemplateStruct getRowTemplates() {
        return PropertiesSetting.PROPERTY_ROW_TEMPLATES;
    }
}
