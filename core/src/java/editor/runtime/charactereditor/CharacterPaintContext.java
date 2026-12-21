package editor.runtime.charactereditor;

import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterEditorMode;
import editor.bootstrap.tabpipeline.TabSetting;

public class CharacterPaintContext extends CharacterToolContext {

    /*
     * The Paint character tool tab: the texture maps of the part open, painted
     * on the paint layer picked in the Layers tab.
     */

    // Tool \\

    @Override
    public CharacterEditorMode getMode() {
        return CharacterEditorMode.PAINT;
    }

    @Override
    protected String getTabTitle() {
        return TabSetting.TAB_TITLE_CHARACTER_PAINT;
    }
}
