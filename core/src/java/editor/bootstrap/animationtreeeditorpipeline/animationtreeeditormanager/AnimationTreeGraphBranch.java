package editor.bootstrap.animationtreeeditorpipeline.animationtreeeditormanager;

import editor.bootstrap.animationtreeeditorpipeline.AnimationTreeEditorSetting;
import editor.bootstrap.animationtreeeditorpipeline.animationtreeeditor.AnimationTreeEditorView;
import editor.bootstrap.charactereditorpipeline.CharacterEditorSetting;
import editor.bootstrap.charactereditorpipeline.util.CharacterViewUtility;
import editor.bootstrap.toolpipeline.tool.NodeGraphStruct;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class AnimationTreeGraphBranch extends BranchPackage {

    /*
     * Draws the layer picked as a state machine, the way a game engine's
     * animator draws one: the Entry card lists the node each movement state
     * and action enters and links to each, every node lists the clips it
     * plays and links to the nodes it cross-fades into, and every node feeds
     * the layer's Output, which lists how the layer blends, with the Bone
     * Mask beside it; the Transitions card lists every cross-fade. A card
     * clicked opens what it stands for in the Properties tab, through the
     * view the panel rows already show.
     */

    // Internal
    private AnimationTreeEditorManager animationTreeEditorManager;
    private AnimationTreePropertyBranch animationTreePropertyBranch;

    // Internal \\

    @Override
    protected void get() {

        this.animationTreeEditorManager = get(AnimationTreeEditorManager.class);
        this.animationTreePropertyBranch = get(AnimationTreePropertyBranch.class);
    }

    // Graph \\

    void buildGraph(NodeGraphStruct nodeGraphStruct) {

        ArpgObjectStruct layer = animationTreePropertyBranch.getLayerArpg();

        if (layer == null)
            return;

        AnimationTreeEditorView view = animationTreeEditorManager.getView();
        ObjectArrayList<String> nodeNames = animationTreePropertyBranch.getNodeNames();

        int entry = nodeGraphStruct.addNode(
                AnimationTreeEditorSetting.ANIMATION_TREE_GRAPH_KEY_ENTRY,
                AnimationTreeEditorSetting.ANIMATION_TREE_GRAPH_TITLE_ENTRY,
                view == AnimationTreeEditorView.STATES);

        nodeGraphStruct.markFraming(entry);
        addEntryLines(nodeGraphStruct, layer);

        for (int i = 0; i < nodeNames.size(); i++)
            addAnimationNode(nodeGraphStruct, layer, nodeNames.get(i), view);

        addTransitionsNode(nodeGraphStruct, layer, view);

        int output = nodeGraphStruct.addNode(
                AnimationTreeEditorSetting.ANIMATION_TREE_GRAPH_KEY_OUTPUT,
                animationTreeEditorManager.getSelectedLayerName(),
                view == AnimationTreeEditorView.LAYER);

        nodeGraphStruct.markFraming(output);
        nodeGraphStruct.markTrailing(output);
        addOutputLines(nodeGraphStruct, layer);

        int mask = nodeGraphStruct.addNode(
                AnimationTreeEditorSetting.ANIMATION_TREE_GRAPH_KEY_MASK,
                AnimationTreeEditorSetting.ANIMATION_TREE_GRAPH_TITLE_MASK,
                view == AnimationTreeEditorView.MASK);

        nodeGraphStruct.markTrailing(mask);
        addMaskLines(nodeGraphStruct, layer);

        linkEntry(nodeGraphStruct, layer, entry);
        linkTransitions(nodeGraphStruct, layer);

        for (int i = 0; i < nodeNames.size(); i++)
            nodeGraphStruct.addLink(nodeGraphStruct.findNode(toNodeKey(nodeNames.get(i))), output);

        nodeGraphStruct.addLink(mask, output);
    }

    private void addAnimationNode(
            NodeGraphStruct nodeGraphStruct,
            ArpgObjectStruct layer,
            String nodeName,
            AnimationTreeEditorView view) {

        nodeGraphStruct.addNode(
                toNodeKey(nodeName),
                nodeName,
                view == AnimationTreeEditorView.NODE
                        && nodeName.equals(animationTreeEditorManager.getSelectedNodeName()));

        ArpgObjectStruct node = layer
                .getAsObject(AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_NODES)
                .getAsObject(nodeName);

        if (!ArpgUtility.hasArray(node, AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_CLIPS)) {
            nodeGraphStruct.addLine(
                    ArpgUtility.getString(
                            node, AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_CLIP,
                            CharacterEditorSetting.CHARACTER_VIEW_NONE));
            return;
        }

        nodeGraphStruct.addLine(AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KIND_BLEND_SPACE
                + AnimationTreeEditorSetting.ANIMATION_TREE_GRAPH_LINE_OPEN
                + ArpgUtility.getString(node, AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_PARAMETER, "")
                + AnimationTreeEditorSetting.ANIMATION_TREE_GRAPH_LINE_CLOSE);

        ArpgArrayStruct clips = node.getAsArray(AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_CLIPS);

        for (int i = 0; i < clips.size(); i++) {

            ArpgObjectStruct clip = clips.get(i).getAsObject();

            nodeGraphStruct.addLine(
                    ArpgUtility.getString(
                            clip, AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_CLIP,
                            CharacterEditorSetting.CHARACTER_VIEW_NONE)
                            + AnimationTreeEditorSetting.ANIMATION_TREE_GRAPH_LINE_AT
                            + ArpgUtility.getFloat(
                                    clip, AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_VALUE, 0f));
        }
    }

    private void addTransitionsNode(
            NodeGraphStruct nodeGraphStruct,
            ArpgObjectStruct layer,
            AnimationTreeEditorView view) {

        int transitions = nodeGraphStruct.addNode(
                AnimationTreeEditorSetting.ANIMATION_TREE_GRAPH_KEY_TRANSITIONS,
                AnimationTreeEditorSetting.ANIMATION_TREE_GRAPH_TITLE_TRANSITIONS,
                view == AnimationTreeEditorView.TRANSITIONS);

        nodeGraphStruct.markFraming(transitions);

        int count = animationTreePropertyBranch.getTransitionCount();

        if (count == 0) {
            nodeGraphStruct.addLine(CharacterEditorSetting.CHARACTER_VIEW_NONE);
            return;
        }

        ArpgArrayStruct list = layer.getAsArray(AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_TRANSITIONS);

        for (int i = 0; i < count; i++) {

            ArpgObjectStruct transition = list.get(i).getAsObject();

            nodeGraphStruct.addLine(
                    ArpgUtility.getString(transition, AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_FROM, "")
                            + AnimationTreeEditorSetting.ANIMATION_TREE_GRAPH_LINE_ARROW
                            + ArpgUtility.getString(
                                    transition, AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_TO, ""));
        }
    }

    // Lines \\

    private void addEntryLines(NodeGraphStruct nodeGraphStruct, ArpgObjectStruct layer) {

        addMapLines(nodeGraphStruct, layer, AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_STATES);
        addMapLines(nodeGraphStruct, layer, AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_ACTIONS);

        if (ArpgUtility.hasString(layer, AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_DEFAULT))
            nodeGraphStruct.addLine(AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_DEFAULT
                    + AnimationTreeEditorSetting.ANIMATION_TREE_GRAPH_LINE_ARROW
                    + layer.get(AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_DEFAULT).getAsString());
    }

    private void addMapLines(NodeGraphStruct nodeGraphStruct, ArpgObjectStruct layer, String mapField) {

        ArpgObjectStruct map = CharacterViewUtility.findObject(layer, mapField);

        if (map == null)
            return;

        for (String key : map.keySet())
            if (ArpgUtility.hasString(map, key))
                nodeGraphStruct.addLine(
                        key + AnimationTreeEditorSetting.ANIMATION_TREE_GRAPH_LINE_ARROW + map.get(key).getAsString());
    }

    private void addOutputLines(NodeGraphStruct nodeGraphStruct, ArpgObjectStruct layer) {

        boolean base = animationTreeEditorManager.getSelectedLayerIndex() == 0;

        nodeGraphStruct.addLine(base
                ? AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_LABEL_BASE
                : ArpgUtility.getString(layer, AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_MODE,
                        AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_LABEL_OVERRIDE));

        if (!base)
            nodeGraphStruct.addLine(
                    AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_LABEL_WEIGHT
                            + AnimationTreeEditorSetting.ANIMATION_TREE_GRAPH_LINE_VALUE
                            + animationTreePropertyBranch.getValueText(
                                    AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_LAYER_WEIGHT));

        nodeGraphStruct.addLine(
                AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_LABEL_BLEND
                        + AnimationTreeEditorSetting.ANIMATION_TREE_GRAPH_LINE_VALUE
                        + animationTreePropertyBranch.getValueText(
                                AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_LAYER_BLEND));
    }

    private void addMaskLines(NodeGraphStruct nodeGraphStruct, ArpgObjectStruct layer) {

        ArpgObjectStruct mask =
                CharacterViewUtility.findObject(layer, AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_MASK);

        nodeGraphStruct.addLine(mask == null
                ? AnimationTreeEditorSetting.ANIMATION_TREE_GRAPH_MASK_WHOLE_BODY
                : mask.size() + AnimationTreeEditorSetting.ANIMATION_TREE_GRAPH_MASK_BONES);
    }

    // Links \\

    private void linkEntry(NodeGraphStruct nodeGraphStruct, ArpgObjectStruct layer, int entry) {

        linkMap(nodeGraphStruct, layer, AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_STATES, entry);
        linkMap(nodeGraphStruct, layer, AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_ACTIONS, entry);

        if (ArpgUtility.hasString(layer, AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_DEFAULT))
            linkOnce(
                    nodeGraphStruct, entry,
                    layer.get(AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_DEFAULT).getAsString());
    }

    private void linkMap(NodeGraphStruct nodeGraphStruct, ArpgObjectStruct layer, String mapField, int entry) {

        ArpgObjectStruct map = CharacterViewUtility.findObject(layer, mapField);

        if (map == null)
            return;

        for (String key : map.keySet())
            if (ArpgUtility.hasString(map, key))
                linkOnce(nodeGraphStruct, entry, map.get(key).getAsString());
    }

    private void linkTransitions(NodeGraphStruct nodeGraphStruct, ArpgObjectStruct layer) {

        int count = animationTreePropertyBranch.getTransitionCount();

        if (count == 0)
            return;

        ArpgArrayStruct list = layer.getAsArray(AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_TRANSITIONS);

        for (int i = 0; i < count; i++) {

            ArpgObjectStruct transition = list.get(i).getAsObject();
            int from = nodeGraphStruct.findNode(
                    toNodeKey(
                            ArpgUtility.getString(
                                    transition, AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_FROM,
                                    "")));

            if (from != EngineSetting.INDEX_NOT_FOUND)
                linkOnce(
                        nodeGraphStruct, from,
                        ArpgUtility.getString(
                                transition, AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_TO, ""));
        }
    }

    private void linkOnce(NodeGraphStruct nodeGraphStruct, int from, String nodeName) {

        int to = nodeGraphStruct.findNode(toNodeKey(nodeName));

        if (to != EngineSetting.INDEX_NOT_FOUND && !nodeGraphStruct.hasLink(from, to))
            nodeGraphStruct.addLink(from, to);
    }

    // Picks \\

    void pickNode(String nodeKey) {
        switch (nodeKey) {
            case AnimationTreeEditorSetting.ANIMATION_TREE_GRAPH_KEY_ENTRY ->
                    animationTreeEditorManager.setView(AnimationTreeEditorView.STATES);
            case AnimationTreeEditorSetting.ANIMATION_TREE_GRAPH_KEY_TRANSITIONS ->
                    animationTreeEditorManager.setView(AnimationTreeEditorView.TRANSITIONS);
            case AnimationTreeEditorSetting.ANIMATION_TREE_GRAPH_KEY_OUTPUT ->
                    animationTreeEditorManager.setView(AnimationTreeEditorView.LAYER);
            case AnimationTreeEditorSetting.ANIMATION_TREE_GRAPH_KEY_MASK ->
                    animationTreeEditorManager.setView(AnimationTreeEditorView.MASK);
            default -> animationTreePropertyBranch.select(nodeKey);
        }
    }

    // Utility \\

    private String toNodeKey(String nodeName) {
        return CharacterViewUtility.toKey(AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_NODE, nodeName);
    }
}
