package editor.bootstrap.charactereditorpipeline.charactereditor;

import editor.bootstrap.charactereditorpipeline.CharacterEditorSetting;
import engine.root.StructPackage;

public class CharacterEditorColorStruct extends StructPackage {

    /*
     * One of the colors the race being edited declares, by name: its default
     * in the template's "colors" block, its palette of tones in "palettes",
     * and its own row keys in the character editor's panel, each the color
     * key prefix, the color's name and the row's suffix.
     * CharacterViewUtility.findEditorColor() reads one back from a key.
     */

    // Identity
    private final String colorName;
    private final String keyPrefix;

    // Constructor \\

    public CharacterEditorColorStruct(String colorName) {

        // Identity
        this.colorName = colorName;
        this.keyPrefix = CharacterEditorSetting.CHARACTER_EDITOR_KEY_COLOR_PREFIX + colorName;
    }

    // Accessible \\

    public String getField() {
        return colorName;
    }

    public String getColorKey() {
        return keyPrefix + CharacterEditorSetting.CHARACTER_EDITOR_KEY_COLOR_SUFFIX;
    }

    public String getToneKey() {
        return keyPrefix + CharacterEditorSetting.CHARACTER_EDITOR_KEY_TONE_SUFFIX;
    }

    public String getToneColorKey() {
        return keyPrefix + CharacterEditorSetting.CHARACTER_EDITOR_KEY_TONE_COLOR_SUFFIX;
    }

    public String getAddToneKey() {
        return keyPrefix + CharacterEditorSetting.CHARACTER_EDITOR_KEY_ADD_TONE_SUFFIX;
    }

    public String getRemoveToneKey() {
        return keyPrefix + CharacterEditorSetting.CHARACTER_EDITOR_KEY_REMOVE_TONE_SUFFIX;
    }
}
