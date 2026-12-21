package editor.bootstrap.animationtreeeditorpipeline.animationtreeeditor;

import editor.bootstrap.animationtreeeditorpipeline.AnimationTreeEditorSetting;

public enum AnimationTreeEditorView {

    /*
     * What the animation tree editor's right panel shows of the selected
     * layer: the layer's own blend, the selected node, the node each movement
     * state and action enters, the bones the layer touches, or the
     * cross-fades between its nodes.
     */

    LAYER(AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_VIEW_LAYER),
    NODE(AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_VIEW_NODE),
    STATES(AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_VIEW_STATES),
    MASK(AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_VIEW_MASK),
    TRANSITIONS(AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_VIEW_TRANSITIONS);

    // Internal
    private final String label;

    // Constructor \\

    AnimationTreeEditorView(String label) {
        this.label = label;
    }

    // Accessible \\

    public String getLabel() {
        return label;
    }
}
