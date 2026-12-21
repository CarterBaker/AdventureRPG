package editor.bootstrap.animationtreeeditorpipeline.animationtreeeditormanager;

import java.util.function.Consumer;

import application.bootstrap.entitypipeline.animationtree.AnimationBlendMode;
import editor.bootstrap.animationtreeeditorpipeline.AnimationTreeEditorSetting;
import editor.bootstrap.animationtreeeditorpipeline.treedocument.TreeDocumentInstance;
import editor.bootstrap.charactereditorpipeline.util.CharacterViewUtility;
import editor.bootstrap.infopipeline.InfoSetting;
import editor.bootstrap.infopipeline.infomanager.InfoManager;
import engine.root.BranchPackage;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgElementStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class AnimationTreeEditBranch extends BranchPackage {

    /*
     * Performs every change the animation tree editor makes to a tree, each
     * through InfoManager so the Info Panel, the preview and every tab see it
     * at once. Edits write only the fields they change and keep every other
     * field and its order, and leave a field at its default out, as authored
     * trees do: an override layer names no mode and a node not scaled by its
     * parameter names no rate scale. Renaming a node carries the new name to
     * every state, action, default and transition that names it; removing one
     * takes those with it. A states, actions or transitions block emptied of
     * its last entry is removed.
     */

    // Internal
    private InfoManager infoManager;

    // Internal \\

    @Override
    protected void get() {
        this.infoManager = get(InfoManager.class);
    }

    // Tree \\

    private void edit(TreeDocumentInstance treeDocumentInstance, Consumer<ArpgObjectStruct> editor) {
        infoManager.editEntry(
                InfoSetting.INFO_SCHEMA_ANIMATION_TREES,
                treeDocumentInstance.getTreeName(),
                treeDocumentInstance.getTreeName(),
                editor);
    }

    private void editLayer(
            TreeDocumentInstance treeDocumentInstance,
            int layerIndex,
            Consumer<ArpgObjectStruct> editor) {
        edit(treeDocumentInstance, tree -> editor.accept(getLayers(tree).get(layerIndex).getAsObject()));
    }

    private void editNode(
            TreeDocumentInstance treeDocumentInstance,
            int layerIndex,
            String nodeName,
            Consumer<ArpgObjectStruct> editor) {
        editLayer(treeDocumentInstance, layerIndex, layer -> editor.accept(
                layer.getAsObject(AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_NODES).getAsObject(nodeName)));
    }

    private ArpgArrayStruct getLayers(ArpgObjectStruct tree) {
        return CharacterViewUtility.requireArray(tree, AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_LAYERS);
    }

    // Layers \\

    void addLayer(TreeDocumentInstance treeDocumentInstance, String layerName) {
        edit(treeDocumentInstance, tree -> {

            ArpgObjectStruct layer = new ArpgObjectStruct();

            layer.addProperty(AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_NAME, layerName);
            layer.add(AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_NODES, new ArpgObjectStruct());
            getLayers(tree).add(layer);
        });
    }

    void removeLayer(TreeDocumentInstance treeDocumentInstance, int layerIndex) {
        edit(treeDocumentInstance, tree -> getLayers(tree).remove(layerIndex));
    }

    void swapLayers(TreeDocumentInstance treeDocumentInstance, int layerIndex, int otherIndex) {
        edit(treeDocumentInstance, tree -> {

            ArpgArrayStruct layers = getLayers(tree);
            ArpgElementStruct layer = layers.get(layerIndex);

            layers.set(layerIndex, layers.get(otherIndex));
            layers.set(otherIndex, layer);
        });
    }

    void renameLayer(TreeDocumentInstance treeDocumentInstance, int layerIndex, String layerName) {
        editLayer(treeDocumentInstance, layerIndex, layer -> layer.addProperty(
                AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_NAME,
                layerName));
    }

    void setLayerMode(TreeDocumentInstance treeDocumentInstance, int layerIndex, AnimationBlendMode blendMode) {
        editLayer(treeDocumentInstance, layerIndex, layer -> {

            if (blendMode == AnimationBlendMode.OVERRIDE)
                layer.remove(AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_MODE);
            else
                layer.addProperty(
                        AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_MODE, ArpgUtility.toEnumName(blendMode));
        });
    }

    void setLayerNumber(TreeDocumentInstance treeDocumentInstance, int layerIndex, String field, float value) {
        editLayer(
                treeDocumentInstance, layerIndex, layer -> layer.addProperty(field, CharacterViewUtility.round(value)));
    }

    void setLayerDefault(TreeDocumentInstance treeDocumentInstance, int layerIndex, String nodeName) {
        editLayer(treeDocumentInstance, layerIndex, layer -> putOrRemove(
                layer, AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_DEFAULT, nodeName));
    }

    // Nodes \\

    void addNode(TreeDocumentInstance treeDocumentInstance, int layerIndex, String nodeName, String clipName) {
        editLayer(treeDocumentInstance, layerIndex, layer -> {

            ArpgObjectStruct nodes = CharacterViewUtility.requireObject(
                    layer,
                    AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_NODES);
            ArpgObjectStruct node = new ArpgObjectStruct();

            node.addProperty(AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_CLIP, clipName);
            nodes.add(nodeName, node);
        });
    }

    void renameNode(TreeDocumentInstance treeDocumentInstance, int layerIndex, String nodeName, String renamed) {
        editLayer(treeDocumentInstance, layerIndex, layer -> {

            ArpgObjectStruct nodes = layer.getAsObject(AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_NODES);
            ArpgObjectStruct reordered = new ArpgObjectStruct();

            for (String key : nodes.keySet())
                reordered.add(key.equals(nodeName) ? renamed : key, nodes.get(key));

            layer.add(AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_NODES, reordered);
            replaceReferences(layer, nodeName, renamed);
        });
    }

    void removeNode(TreeDocumentInstance treeDocumentInstance, int layerIndex, String nodeName) {
        editLayer(treeDocumentInstance, layerIndex, layer -> {

            layer.getAsObject(AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_NODES).remove(nodeName);
            replaceReferences(layer, nodeName, null);
        });
    }

    void setNodeClip(TreeDocumentInstance treeDocumentInstance, int layerIndex, String nodeName, String clipName) {
        editNode(treeDocumentInstance, layerIndex, nodeName, node -> node.addProperty(
                AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_CLIP,
                clipName));
    }

    void setNodeBlended(
            TreeDocumentInstance treeDocumentInstance,
            int layerIndex,
            String nodeName,
            boolean blended,
            String parameterName) {
        editNode(treeDocumentInstance, layerIndex, nodeName, node -> {

            if (blended)
                toBlendSpace(node, parameterName);
            else
                toSingleClip(node);
        });
    }

    private void toBlendSpace(ArpgObjectStruct node, String parameterName) {

        ArpgArrayStruct clips = new ArpgArrayStruct();

        clips.add(
                toSpaceEntry(
                        ArpgUtility.getString(node, AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_CLIP, ""),
                        0f));

        node.remove(AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_CLIP);
        node.addProperty(AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_PARAMETER, parameterName);
        node.add(AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_CLIPS, clips);
    }

    private void toSingleClip(ArpgObjectStruct node) {

        ArpgArrayStruct clips = node.getAsArray(AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_CLIPS);
        String clipName =
                clips.isEmpty()
                        ? ""
                        : ArpgUtility.getString(
                                clips.get(0).getAsObject(), AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_CLIP,
                                "");

        node.remove(AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_CLIPS);
        node.remove(AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_PARAMETER);
        node.remove(AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_RATE_SCALE);
        node.addProperty(AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_CLIP, clipName);
    }

    void setNodeParameter(
            TreeDocumentInstance treeDocumentInstance,
            int layerIndex,
            String nodeName,
            String parameterName) {
        editNode(treeDocumentInstance, layerIndex, nodeName, node -> node.addProperty(
                AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_PARAMETER,
                parameterName));
    }

    void setNodeNumber(
            TreeDocumentInstance treeDocumentInstance,
            int layerIndex,
            String nodeName,
            String field,
            float value) {
        editNode(
                treeDocumentInstance, layerIndex, nodeName,
                node -> node.addProperty(field, CharacterViewUtility.round(value)));
    }

    void setNodeRateScaled(
            TreeDocumentInstance treeDocumentInstance,
            int layerIndex,
            String nodeName,
            boolean rateScaled) {
        editNode(treeDocumentInstance, layerIndex, nodeName, node -> {

            if (rateScaled)
                node.addProperty(AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_RATE_SCALE, true);
            else
                node.remove(AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_RATE_SCALE);
        });
    }

    // Blend Space \\

    void setSpaceClip(
            TreeDocumentInstance treeDocumentInstance,
            int layerIndex,
            String nodeName,
            int entry,
            String clipName) {
        editNode(treeDocumentInstance, layerIndex, nodeName, node -> getSpaceEntry(node, entry).addProperty(
                AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_CLIP,
                clipName));
    }

    void setSpaceValue(
            TreeDocumentInstance treeDocumentInstance,
            int layerIndex,
            String nodeName,
            int entry,
            float value) {
        editNode(treeDocumentInstance, layerIndex, nodeName, node -> getSpaceEntry(node, entry).addProperty(
                AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_VALUE,
                CharacterViewUtility.round(value)));
    }

    void addSpaceClip(
            TreeDocumentInstance treeDocumentInstance,
            int layerIndex,
            String nodeName,
            String clipName,
            float value) {
        editNode(treeDocumentInstance, layerIndex, nodeName, node -> CharacterViewUtility
                .requireArray(node, AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_CLIPS)
                .add(toSpaceEntry(clipName, value)));
    }

    void removeSpaceClip(TreeDocumentInstance treeDocumentInstance, int layerIndex, String nodeName, int entry) {
        editNode(treeDocumentInstance, layerIndex, nodeName, node -> node
                .getAsArray(AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_CLIPS)
                .remove(entry));
    }

    private ArpgObjectStruct getSpaceEntry(ArpgObjectStruct node, int entry) {
        return node.getAsArray(AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_CLIPS).get(entry).getAsObject();
    }

    private ArpgObjectStruct toSpaceEntry(String clipName, float value) {

        ArpgObjectStruct entry = new ArpgObjectStruct();

        entry.addProperty(AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_CLIP, clipName);
        entry.addProperty(
                AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_VALUE, CharacterViewUtility.round(value));

        return entry;
    }

    // States \\

    void setMappedNode(
            TreeDocumentInstance treeDocumentInstance,
            int layerIndex,
            String mapField,
            String key,
            String nodeName) {
        editLayer(treeDocumentInstance, layerIndex, layer -> {

            ArpgObjectStruct map = CharacterViewUtility.requireObject(layer, mapField);

            putOrRemove(map, key, nodeName);

            if (map.isEmpty())
                layer.remove(mapField);
        });
    }

    // Mask \\

    void setMaskWeight(
            TreeDocumentInstance treeDocumentInstance,
            int layerIndex,
            String boneName,
            float value,
            ObjectArrayList<String> boneNames) {
        editLayer(treeDocumentInstance, layerIndex, layer -> {

            if (!ArpgUtility.hasObject(layer, AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_MASK)) {

                ArpgObjectStruct mask = new ArpgObjectStruct();

                for (int i = 0; i < boneNames.size(); i++)
                    mask.addProperty(boneNames.get(i), AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_WEIGHT_FULL);

                layer.add(AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_MASK, mask);
            }

            layer.getAsObject(AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_MASK)
                    .addProperty(boneName, CharacterViewUtility.round(value));
        });
    }

    void clearMask(TreeDocumentInstance treeDocumentInstance, int layerIndex) {
        editLayer(
                treeDocumentInstance, layerIndex,
                layer -> layer.remove(AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_MASK));
    }

    // Transitions \\

    void addTransition(
            TreeDocumentInstance treeDocumentInstance,
            int layerIndex,
            String fromNode,
            String toNode,
            float blend) {
        editLayer(treeDocumentInstance, layerIndex, layer -> {

            ArpgObjectStruct transition = new ArpgObjectStruct();

            transition.addProperty(AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_FROM, fromNode);
            transition.addProperty(AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_TO, toNode);
            transition.addProperty(
                    AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_BLEND, CharacterViewUtility.round(blend));

            ArpgArrayStruct transitions = CharacterViewUtility.requireArray(
                    layer,
                    AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_TRANSITIONS);

            transitions.add(transition);
        });
    }

    void setTransitionNode(
            TreeDocumentInstance treeDocumentInstance,
            int layerIndex,
            int transitionIndex,
            String end,
            String node) {
        editLayer(
                treeDocumentInstance, layerIndex,
                layer -> getTransition(layer, transitionIndex).addProperty(end, node));
    }

    void setTransitionBlend(
            TreeDocumentInstance treeDocumentInstance,
            int layerIndex,
            int transitionIndex,
            float blend) {
        editLayer(treeDocumentInstance, layerIndex, layer -> getTransition(layer, transitionIndex).addProperty(
                AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_BLEND,
                CharacterViewUtility.round(blend)));
    }

    void removeTransition(TreeDocumentInstance treeDocumentInstance, int layerIndex, int transitionIndex) {
        editLayer(treeDocumentInstance, layerIndex, layer -> {

            ArpgArrayStruct transitions =
                    layer.getAsArray(AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_TRANSITIONS);

            transitions.remove(transitionIndex);

            if (transitions.isEmpty())
                layer.remove(AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_TRANSITIONS);
        });
    }

    private ArpgObjectStruct getTransition(ArpgObjectStruct layer, int transitionIndex) {
        return layer.getAsArray(AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_TRANSITIONS)
                .get(transitionIndex)
                .getAsObject();
    }

    // References \\

    private void replaceReferences(ArpgObjectStruct layer, String nodeName, String renamed) {

        replaceMapReferences(layer, AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_STATES, nodeName, renamed);
        replaceMapReferences(layer, AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_ACTIONS, nodeName, renamed);

        if (nodeName.equals(
                ArpgUtility.getString(layer, AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_DEFAULT, null)))
            putOrRemove(layer, AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_DEFAULT, renamed);

        if (!ArpgUtility.hasArray(layer, AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_TRANSITIONS))
            return;

        ArpgArrayStruct transitions =
                layer.getAsArray(AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_TRANSITIONS);

        for (int i = transitions.size() - 1; i >= 0; i--)
            replaceTransitionReferences(transitions, i, nodeName, renamed);

        if (transitions.isEmpty())
            layer.remove(AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_TRANSITIONS);
    }

    private void replaceTransitionReferences(ArpgArrayStruct transitions, int index, String nodeName, String renamed) {

        ArpgObjectStruct transition = transitions.get(index).getAsObject();
        String fromNode =
                ArpgUtility.getString(transition, AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_FROM, "");
        String toNode =
                ArpgUtility.getString(transition, AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_TO, "");
        boolean from = nodeName.equals(fromNode);
        boolean to = nodeName.equals(toNode);

        if (!from && !to)
            return;

        if (renamed == null) {
            transitions.remove(index);
            return;
        }

        if (from)
            transition.addProperty(AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_FROM, renamed);

        if (to)
            transition.addProperty(AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_TO, renamed);
    }

    private void replaceMapReferences(ArpgObjectStruct layer, String mapField, String nodeName, String renamed) {

        if (!ArpgUtility.hasObject(layer, mapField))
            return;

        ArpgObjectStruct map = layer.getAsObject(mapField);
        ObjectArrayList<String> keys = new ObjectArrayList<>(map.keySet());

        for (int i = 0; i < keys.size(); i++)
            if (nodeName.equals(ArpgUtility.getString(map, keys.get(i), "")))
                putOrRemove(map, keys.get(i), renamed);

        if (map.isEmpty())
            layer.remove(mapField);
    }

    private void putOrRemove(ArpgObjectStruct arpg, String key, String value) {
        if (value == null)
            arpg.remove(key);
        else
            arpg.addProperty(key, value);
    }
}
