package editor.bootstrap.charactereditorpipeline.charactereditor;

import editor.bootstrap.charactereditorpipeline.CharacterEditorSetting;
import editor.bootstrap.toolpipeline.util.EditorTool;

public enum CharacterEditorTransform {

    /*
     * The ways a mesh selection follows the pointer while a transform is
     * held: Grab moves it, Rotate turns it about its centre, and Scale grows
     * or shrinks it from its centre, each free or held to one axis, and each
     * also the tool that drags it, Move, Rotate or Scale. Inset, Bevel and
     * Edge Slide reshape the faces about the selection by an amount the
     * pointer drags, and have no tool of their own.
     */

    GRAB(CharacterEditorSetting.CHARACTER_EDITOR_TRANSFORM_GRAB, EditorTool.MOVE),
    ROTATE(CharacterEditorSetting.CHARACTER_EDITOR_TRANSFORM_ROTATE, EditorTool.ROTATE),
    SCALE(CharacterEditorSetting.CHARACTER_EDITOR_TRANSFORM_SCALE, EditorTool.SCALE),
    INSET(CharacterEditorSetting.CHARACTER_EDITOR_TRANSFORM_INSET, null),
    BEVEL(CharacterEditorSetting.CHARACTER_EDITOR_TRANSFORM_BEVEL, null),
    SLIDE(CharacterEditorSetting.CHARACTER_EDITOR_TRANSFORM_SLIDE, null);

    // Values
    public static final CharacterEditorTransform[] VALUES = values();

    // Internal
    private final String label;
    private final EditorTool tool;

    // Constructor \\

    CharacterEditorTransform(String label, EditorTool tool) {

        this.label = label;
        this.tool = tool;
    }

    // Tool \\

    public static CharacterEditorTransform forTool(EditorTool tool) {

        for (int i = 0; i < VALUES.length; i++)
            if (VALUES[i].tool == tool)
                return VALUES[i];

        return null;
    }

    // Accessible \\

    public boolean isReshape() {
        return tool == null;
    }

    public String getLabel() {
        return label;
    }
}
