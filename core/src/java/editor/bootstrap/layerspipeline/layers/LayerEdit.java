package editor.bootstrap.layerspipeline.layers;

public enum LayerEdit {

    /*
     * The edits the Layers tab makes to a window's stack, as Photoshop's and
     * Krita's Layers panels make them: a new layer above the one picked, the
     * one picked deleted, moved one place up or down the stack, or renamed.
     * Each is an icon at the tab's foot and a key of the tab's own, run on the
     * window worked in last; a window takes only the edits its stack allows.
     */

    ADD,
    REMOVE,
    MOVE_UP,
    MOVE_DOWN,
    RENAME
}
