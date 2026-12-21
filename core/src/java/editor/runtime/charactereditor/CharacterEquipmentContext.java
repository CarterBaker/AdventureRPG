package editor.runtime.charactereditor;

import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterEditorMode;
import editor.bootstrap.tabpipeline.TabSetting;

public class CharacterEquipmentContext extends CharacterToolContext {

    /*
     * The Equipment character tool tab: the anchors worn and held gear hangs
     * from, posed as its Properties rows pick.
     */

    // Tool \\

    @Override
    public CharacterEditorMode getMode() {
        return CharacterEditorMode.EQUIPMENT;
    }

    @Override
    protected String getTabTitle() {
        return TabSetting.TAB_TITLE_CHARACTER_EQUIPMENT;
    }
}
