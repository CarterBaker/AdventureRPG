package editor.bootstrap.animationtreeeditorpipeline.animationtreeeditormanager;

import editor.bootstrap.animationtreeeditorpipeline.util.AnimationTreeEditorView;
import editor.runtime.EditorSetting;
import editor.runtime.characterview.util.CharacterViewUtility;
import editor.runtime.nodegraph.NodeGraphStruct;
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

    // Base \\

    @Override
    protected void get() {
        this.animationTreeEditorManager = get(AnimationTreeEditorManager.class);
        this.animationTreePropertyBranch = get(AnimationTreePropertyBranch.class);
    }

    // Graph \\

    void buildGraph(NodeGraphStruct graph) {

        ArpgObjectStruct layer = animationTreePropertyBranch.getLayerArpg();

        if (layer == null)
            return;

        AnimationTreeEditorView view = animationTreeEditorManager.getView();
        ObjectArrayList<String> nodeNames = animationTreePropertyBranch.getNodeNames();

        int entry = graph.addNode(
                EditorSetting.ANIMATION_TREE_GRAPH_KEY_ENTRY,
                EditorSetting.ANIMATION_TREE_GRAPH_TITLE_ENTRY,
                view == AnimationTreeEditorView.STATES);
        graph.markFraming(entry);
        addEntryLines(graph, layer);

        for (int i = 0; i < nodeNames.size(); i++)
            addAnimationNode(graph, layer, nodeNames.get(i), view);

        addTransitionsNode(graph, layer, view);

        int output = graph.addNode(
                EditorSetting.ANIMATION_TREE_GRAPH_KEY_OUTPUT,
                animationTreeEditorManager.getSelectedLayerName(),
                view == AnimationTreeEditorView.LAYER);
        graph.markFraming(output);
        graph.markTrailing(output);
        addOutputLines(graph, layer);

        int mask = graph.addNode(
                EditorSetting.ANIMATION_TREE_GRAPH_KEY_MASK,
                EditorSetting.ANIMATION_TREE_GRAPH_TITLE_MASK,
                view == AnimationTreeEditorView.MASK);
        graph.markTrailing(mask);
        addMaskLines(graph, layer);

        linkEntry(graph, layer, entry);
        linkTransitions(graph, layer);

        for (int i = 0; i < nodeNames.size(); i++)
            graph.addLink(graph.findNode(toNodeKey(nodeNames.get(i))), output);

        graph.addLink(mask, output);
    }

    private void addAnimationNode(
            NodeGraphStruct graph,
            ArpgObjectStruct layer,
            String nodeName,
            AnimationTreeEditorView view) {

        graph.addNode(
                toNodeKey(nodeName),
                nodeName,
                view == AnimationTreeEditorView.NODE
                        && nodeName.equals(animationTreeEditorManager.getSelectedNodeName()));

        ArpgObjectStruct node = layer
                .getAsObject(EditorSetting.ANIMATION_TREE_EDITOR_FIELD_NODES)
                .getAsObject(nodeName);

        if (!ArpgUtility.hasArray(node, EditorSetting.ANIMATION_TREE_EDITOR_FIELD_CLIPS)) {
            graph.addLine(ArpgUtility.getString(node, EditorSetting.ANIMATION_TREE_EDITOR_FIELD_CLIP,
                    EditorSetting.CHARACTER_VIEW_NONE));
            return;
        }

        graph.addLine(EditorSetting.ANIMATION_TREE_EDITOR_KIND_BLEND_SPACE
                + EditorSetting.ANIMATION_TREE_GRAPH_LINE_OPEN
                + ArpgUtility.getString(node, EditorSetting.ANIMATION_TREE_EDITOR_FIELD_PARAMETER, "")
                + EditorSetting.ANIMATION_TREE_GRAPH_LINE_CLOSE);

        ArpgArrayStruct clips = node.getAsArray(EditorSetting.ANIMATION_TREE_EDITOR_FIELD_CLIPS);

        for (int i = 0; i < clips.size(); i++) {

            ArpgObjectStruct clip = clips.get(i).getAsObject();
            graph.addLine(ArpgUtility.getString(clip, EditorSetting.ANIMATION_TREE_EDITOR_FIELD_CLIP,
                    EditorSetting.CHARACTER_VIEW_NONE)
                    + EditorSetting.ANIMATION_TREE_GRAPH_LINE_AT
                    + ArpgUtility.getFloat(clip, EditorSetting.ANIMATION_TREE_EDITOR_FIELD_VALUE, 0f));
        }
    }

    private void addTransitionsNode(NodeGraphStruct graph, ArpgObjectStruct layer, AnimationTreeEditorView view) {

        int transitions = graph.addNode(
                EditorSetting.ANIMATION_TREE_GRAPH_KEY_TRANSITIONS,
                EditorSetting.ANIMATION_TREE_GRAPH_TITLE_TRANSITIONS,
                view == AnimationTreeEditorView.TRANSITIONS);
        graph.markFraming(transitions);

        int count = animationTreePropertyBranch.getTransitionCount();

        if (count == 0) {
            graph.addLine(EditorSetting.CHARACTER_VIEW_NONE);
            return;
        }

        ArpgArrayStruct list = layer.getAsArray(EditorSetting.ANIMATION_TREE_EDITOR_FIELD_TRANSITIONS);

        for (int i = 0; i < count; i++) {

            ArpgObjectStruct transition = list.get(i).getAsObject();
            graph.addLine(ArpgUtility.getString(transition, EditorSetting.ANIMATION_TREE_EDITOR_FIELD_FROM, "")
                    + EditorSetting.ANIMATION_TREE_GRAPH_LINE_ARROW
                    + ArpgUtility.getString(transition, EditorSetting.ANIMATION_TREE_EDITOR_FIELD_TO, ""));
        }
    }

    // Lines \\

    // The node each state and action enters, then the one played when none does
    private void addEntryLines(NodeGraphStruct graph, ArpgObjectStruct layer) {

        addMapLines(graph, layer, EditorSetting.ANIMATION_TREE_EDITOR_FIELD_STATES);
        addMapLines(graph, layer, EditorSetting.ANIMATION_TREE_EDITOR_FIELD_ACTIONS);

        if (ArpgUtility.hasString(layer, EditorSetting.ANIMATION_TREE_EDITOR_FIELD_DEFAULT))
            graph.addLine(EditorSetting.ANIMATION_TREE_EDITOR_FIELD_DEFAULT
                    + EditorSetting.ANIMATION_TREE_GRAPH_LINE_ARROW
                    + layer.get(EditorSetting.ANIMATION_TREE_EDITOR_FIELD_DEFAULT).getAsString());
    }

    private void addMapLines(NodeGraphStruct graph, ArpgObjectStruct layer, String mapField) {

        ArpgObjectStruct map = CharacterViewUtility.findObject(layer, mapField);

        if (map == null)
            return;

        for (String key : map.keySet())
            if (ArpgUtility.hasString(map, key))
                graph.addLine(key + EditorSetting.ANIMATION_TREE_GRAPH_LINE_ARROW + map.get(key).getAsString());
    }

    private void addOutputLines(NodeGraphStruct graph, ArpgObjectStruct layer) {

        boolean base = animationTreeEditorManager.getSelectedLayerIndex() == 0;

        graph.addLine(base
                ? EditorSetting.ANIMATION_TREE_EDITOR_LABEL_BASE
                : ArpgUtility.getString(layer, EditorSetting.ANIMATION_TREE_EDITOR_FIELD_MODE,
                        EditorSetting.ANIMATION_TREE_EDITOR_LABEL_OVERRIDE));

        if (!base)
            graph.addLine(EditorSetting.ANIMATION_TREE_EDITOR_LABEL_WEIGHT
                    + EditorSetting.ANIMATION_TREE_GRAPH_LINE_VALUE
                    + animationTreePropertyBranch.getValueText(EditorSetting.ANIMATION_TREE_EDITOR_KEY_LAYER_WEIGHT));

        graph.addLine(EditorSetting.ANIMATION_TREE_EDITOR_LABEL_BLEND
                + EditorSetting.ANIMATION_TREE_GRAPH_LINE_VALUE
                + animationTreePropertyBranch.getValueText(EditorSetting.ANIMATION_TREE_EDITOR_KEY_LAYER_BLEND));
    }

    private void addMaskLines(NodeGraphStruct graph, ArpgObjectStruct layer) {

        ArpgObjectStruct mask = CharacterViewUtility.findObject(layer, EditorSetting.ANIMATION_TREE_EDITOR_FIELD_MASK);

        graph.addLine(mask == null
                ? EditorSetting.ANIMATION_TREE_GRAPH_MASK_WHOLE_BODY
                : mask.size() + EditorSetting.ANIMATION_TREE_GRAPH_MASK_BONES);
    }

    // Links \\

    // From the Entry to every node a state, an action or the default enters, once each
    private void linkEntry(NodeGraphStruct graph, ArpgObjectStruct layer, int entry) {

        linkMap(graph, layer, EditorSetting.ANIMATION_TREE_EDITOR_FIELD_STATES, entry);
        linkMap(graph, layer, EditorSetting.ANIMATION_TREE_EDITOR_FIELD_ACTIONS, entry);

        if (ArpgUtility.hasString(layer, EditorSetting.ANIMATION_TREE_EDITOR_FIELD_DEFAULT))
            linkOnce(graph, entry, layer.get(EditorSetting.ANIMATION_TREE_EDITOR_FIELD_DEFAULT).getAsString());
    }

    private void linkMap(NodeGraphStruct graph, ArpgObjectStruct layer, String mapField, int entry) {

        ArpgObjectStruct map = CharacterViewUtility.findObject(layer, mapField);

        if (map == null)
            return;

        for (String key : map.keySet())
            if (ArpgUtility.hasString(map, key))
                linkOnce(graph, entry, map.get(key).getAsString());
    }

    // Every cross-fade as a link from the node it leaves to the node it enters
    private void linkTransitions(NodeGraphStruct graph, ArpgObjectStruct layer) {

        int count = animationTreePropertyBranch.getTransitionCount();

        if (count == 0)
            return;

        ArpgArrayStruct list = layer.getAsArray(EditorSetting.ANIMATION_TREE_EDITOR_FIELD_TRANSITIONS);

        for (int i = 0; i < count; i++) {

            ArpgObjectStruct transition = list.get(i).getAsObject();
            int from = graph.findNode(toNodeKey(
                    ArpgUtility.getString(transition, EditorSetting.ANIMATION_TREE_EDITOR_FIELD_FROM, "")));

            if (from != EngineSetting.INDEX_NOT_FOUND)
                linkOnce(graph, from,
                        ArpgUtility.getString(transition, EditorSetting.ANIMATION_TREE_EDITOR_FIELD_TO, ""));
        }
    }

    private void linkOnce(NodeGraphStruct graph, int from, String nodeName) {

        int to = graph.findNode(toNodeKey(nodeName));

        if (to != EngineSetting.INDEX_NOT_FOUND && !graph.hasLink(from, to))
            graph.addLink(from, to);
    }

    // Picks \\

    // A card clicked opens what it stands for in the Properties tab
    void pickNode(String nodeKey) {

        switch (nodeKey) {
            case EditorSetting.ANIMATION_TREE_GRAPH_KEY_ENTRY ->
                    animationTreeEditorManager.setView(AnimationTreeEditorView.STATES);
            case EditorSetting.ANIMATION_TREE_GRAPH_KEY_TRANSITIONS ->
                    animationTreeEditorManager.setView(AnimationTreeEditorView.TRANSITIONS);
            case EditorSetting.ANIMATION_TREE_GRAPH_KEY_OUTPUT ->
                    animationTreeEditorManager.setView(AnimationTreeEditorView.LAYER);
            case EditorSetting.ANIMATION_TREE_GRAPH_KEY_MASK ->
                    animationTreeEditorManager.setView(AnimationTreeEditorView.MASK);
            default -> animationTreePropertyBranch.select(nodeKey);
        }
    }

    // Utility \\

    private String toNodeKey(String nodeName) {
        return CharacterViewUtility.toKey(EditorSetting.ANIMATION_TREE_EDITOR_KEY_NODE, nodeName);
    }
}
