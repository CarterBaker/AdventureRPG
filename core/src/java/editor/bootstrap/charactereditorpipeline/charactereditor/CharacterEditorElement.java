package editor.bootstrap.charactereditorpipeline.charactereditor;

public enum CharacterEditorElement {

    /*
     * What a click and a sweep of Select take hold of on a mesh: its vertices, its edges or its faces, as Blender's
     * 1, 2 and 3 choose. An edge or a face is held by its vertices, so whatever works on a selection works on any of
     * them. The order is that of the tools' Select By choice.
     */

    VERTEX,
    EDGE,
    FACE;

    // Values
    public static final CharacterEditorElement[] VALUES = values();
}
