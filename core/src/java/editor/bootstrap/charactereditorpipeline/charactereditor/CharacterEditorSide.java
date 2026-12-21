package editor.bootstrap.charactereditorpipeline.charactereditor;

import editor.bootstrap.charactereditorpipeline.CharacterEditorSetting;

public enum CharacterEditorSide {

    /*
     * Which side of the body a part editor shows and frames when its part
     * has a twin across the body, eyes, hands and feet: every edit made on
     * the side shown is mirrored onto the other. Each side carries the
     * suffix naming its bones and the sign of x its vertices stand on.
     */

    LEFT(CharacterEditorSetting.CHARACTER_EDITOR_SIDE_LEFT, CharacterEditorSetting.CHARACTER_MESH_BONE_SUFFIX_LEFT, 1f),
    RIGHT(
            CharacterEditorSetting.CHARACTER_EDITOR_SIDE_RIGHT, CharacterEditorSetting.CHARACTER_MESH_BONE_SUFFIX_RIGHT,
            -1f);

    // Values
    public static final CharacterEditorSide[] VALUES = values();

    // Internal
    private final String label;
    private final String suffix;
    private final float sign;

    // Constructor \\

    CharacterEditorSide(String label, String suffix, float sign) {

        this.label = label;
        this.suffix = suffix;
        this.sign = sign;
    }

    // Accessible \\

    public String getLabel() {
        return label;
    }

    public String getSuffix() {
        return suffix;
    }

    public boolean namesBone(String boneName) {
        return boneName.endsWith(suffix);
    }

    public boolean holdsX(float x) {
        return x * sign >= -CharacterEditorSetting.CHARACTER_MESH_CENTER_TOLERANCE;
    }
}
