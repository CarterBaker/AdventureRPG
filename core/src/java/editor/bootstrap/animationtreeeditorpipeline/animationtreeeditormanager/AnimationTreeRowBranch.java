package editor.bootstrap.animationtreeeditorpipeline.animationtreeeditormanager;

import application.bootstrap.entitypipeline.animationtree.AnimationParameter;
import application.bootstrap.entitypipeline.entity.EntityAction;
import application.bootstrap.entitypipeline.entity.EntityState;
import application.bootstrap.geometrypipeline.rig.RigHandle;
import editor.bootstrap.animationeditorpipeline.AnimationEditorSetting;
import editor.bootstrap.animationtreeeditorpipeline.AnimationTreeEditorSetting;
import editor.bootstrap.animationtreeeditorpipeline.animationtreeeditor.AnimationTreeEditorView;
import editor.bootstrap.animationtreeeditorpipeline.treedocument.TreeDocumentInstance;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterViewRowStruct;
import editor.bootstrap.charactereditorpipeline.util.CharacterViewUtility;
import editor.bootstrap.layerspipeline.layers.LayerNodeStruct;
import engine.root.BranchPackage;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class AnimationTreeRowBranch extends BranchPackage {

    /*
     * Lists what the Blend Tree's shared tabs show. The Palette tab lists
     * every entity whose race moves by a tree; the Layers tab every layer of
     * the open tree, topmost first, each a group holding its nodes. The
     * Properties tab holds the simulation (the character, the movement
     * state, every parameter and an action to play) and the selected layer
     * as the view asks: its blend, its selected node, the node each state
     * and action enters, its bone mask, or its transitions. The base layer
     * shows only what the builder lets a base layer declare. Every value
     * shown is read through AnimationTreePropertyBranch, the same path that
     * edits it.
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

    // Simulation \\

    void buildSimulationRows(ObjectArrayList<CharacterViewRowStruct> rows) {
        addSimulationRows(rows);
    }

    // Entities \\

    void buildEntityRows(ObjectArrayList<CharacterViewRowStruct> rows) {

        rows.add(CharacterViewRowStruct.header(AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_HEADER_ENTITIES));

        ObjectArrayList<String> entityNames = animationTreeEditorManager.getEntityNames();

        for (int i = 0; i < entityNames.size(); i++)
            rows.add(
                    CharacterViewRowStruct.item(
                            CharacterViewUtility.toKey(
                                    AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_ENTITY, entityNames.get(i)),
                            entityNames.get(i),
                            entityNames.get(i).equals(animationTreeEditorManager.getCharacterName())));
    }

    private void addSimulationRows(ObjectArrayList<CharacterViewRowStruct> rows) {

        rows.add(CharacterViewRowStruct.header(AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_HEADER_SIMULATE));
        addChoice(rows, AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_CHARACTER,
                AnimationEditorSetting.ANIMATION_EDITOR_LABEL_CHARACTER);
        addChoice(rows, AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_SIMULATED_STATE,
                AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_LABEL_STATE);

        for (AnimationParameter parameter : AnimationParameter.VALUES) {

            String key = CharacterViewUtility.toKey(
                    AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_PARAMETER,
                    parameter.ordinal());

            addNumber(rows, key, ArpgUtility.toEnumName(parameter));
        }

        addChoice(rows, AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_SIMULATED_ACTION,
                AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_LABEL_ACTION);
        rows.add(CharacterViewRowStruct.action(
                AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_PLAY_ACTION,
                AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_LABEL_PLAY_ACTION));
    }

    // Layers \\

    void buildLayers(ObjectArrayList<LayerNodeStruct> roots) {

        int selectedLayer = animationTreeEditorManager.getSelectedLayerIndex();
        boolean nodeView = animationTreeEditorManager.getView() == AnimationTreeEditorView.NODE;

        for (int i = animationTreePropertyBranch.getLayerCount() - 1; i >= 0; i--) {

            LayerNodeStruct layerNodeStruct = new LayerNodeStruct(
                    CharacterViewUtility.toKey(AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_LAYER, i),
                    getLayerLabel(i),
                    i == selectedLayer);
            ObjectArrayList<String> nodeNames = animationTreePropertyBranch.getNodeNames(i);

            for (int j = 0; j < nodeNames.size(); j++)
                layerNodeStruct.addChild(
                        new LayerNodeStruct(
                                CharacterViewUtility.toKey(
                                        CharacterViewUtility.toKey(
                                                AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_LAYER_NODE, i),
                                        nodeNames.get(j)),
                                nodeNames.get(j),
                                i == selectedLayer && nodeView
                                        && nodeNames.get(j).equals(animationTreeEditorManager.getSelectedNodeName())));

            if (i == selectedLayer && !nodeView)
                layerNodeStruct.markChosen();

            roots.add(layerNodeStruct);
        }
    }

    private String getLayerLabel(int layerIndex) {

        ArpgObjectStruct layer = animationTreePropertyBranch.getLayerArpg(layerIndex);

        return ArpgUtility.getString(layer, AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_NAME, "")
                + AnimationTreeEditorSetting.ANIMATION_EDITOR_KEY_COUNT_OPEN
                + (layerIndex == 0
                        ? AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_LABEL_BASE
                        : ArpgUtility.getString(layer, AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_MODE,
                                AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_LABEL_OVERRIDE))
                + AnimationTreeEditorSetting.ANIMATION_EDITOR_KEY_COUNT_CLOSE;
    }

    // Properties \\

    void buildPropertyRows(TreeDocumentInstance treeDocumentInstance, ObjectArrayList<CharacterViewRowStruct> rows) {

        if (animationTreePropertyBranch.getLayerArpg() == null) {
            rows.add(CharacterViewRowStruct.action(
                    AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_ADD_LAYER,
                    AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_LABEL_ADD_LAYER));
            return;
        }

        boolean base = animationTreeEditorManager.getSelectedLayerIndex() == 0;

        switch (animationTreeEditorManager.getView()) {
            case LAYER -> addLayerPropertyRows(rows, base);
            case NODE -> addNodePropertyRows(rows);
            case STATES -> addMapRows(rows, base);
            case MASK -> addMaskRows(rows, base);
            case TRANSITIONS -> addTransitionRows(rows);
        }
    }

    private void addLayerPropertyRows(ObjectArrayList<CharacterViewRowStruct> rows, boolean base) {

        rows.add(CharacterViewRowStruct.header(animationTreeEditorManager.getSelectedLayerName()));
        addAction(rows, AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_ADD_LAYER,
                AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_LABEL_ADD_LAYER);
        addAction(rows, AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_RENAME_LAYER,
                AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_LABEL_RENAME_LAYER);
        addAction(rows, AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_REMOVE_LAYER,
                AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_LABEL_REMOVE_LAYER);
        addAction(rows, AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_LAYER_UP,
                AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_LABEL_LAYER_UP);
        addAction(rows, AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_LAYER_DOWN,
                AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_LABEL_LAYER_DOWN);

        rows.add(CharacterViewRowStruct.header(AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_HEADER_BLEND));

        if (!base) {
            addChoice(rows, AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_LAYER_MODE,
                    AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_LABEL_MODE);
            addNumber(rows, AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_LAYER_WEIGHT,
                    AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_LABEL_WEIGHT);
        }

        addNumber(rows, AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_LAYER_BLEND,
                AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_LABEL_BLEND);
        addChoice(rows, AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_LAYER_DEFAULT,
                AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_LABEL_DEFAULT);
    }

    private void addNodePropertyRows(ObjectArrayList<CharacterViewRowStruct> rows) {

        addAction(rows, AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_ADD_NODE,
                AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_LABEL_ADD_NODE);

        if (animationTreePropertyBranch.getNodeArpg() == null)
            return;

        rows.add(CharacterViewRowStruct.header(animationTreeEditorManager.getSelectedNodeName()));
        addAction(rows, AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_RENAME_NODE,
                AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_LABEL_RENAME_NODE);
        addAction(rows, AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_REMOVE_NODE,
                AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_LABEL_REMOVE_NODE);
        addChoice(rows, AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_NODE_KIND,
                AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_LABEL_KIND);

        if (animationTreePropertyBranch.isBlendSpace())
            addBlendSpaceRows(rows);
        else
            addChoice(rows, AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_NODE_CLIP,
                    AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_LABEL_CLIP);

        rows.add(CharacterViewRowStruct.header(AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_HEADER_PLAYBACK));
        addNumber(rows, AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_NODE_RATE,
                AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_LABEL_RATE);
        addNumber(rows, AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_NODE_BLEND,
                AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_LABEL_BLEND);
        addNumber(rows, AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_NODE_DELAY,
                AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_LABEL_DELAY);
    }

    private void addBlendSpaceRows(ObjectArrayList<CharacterViewRowStruct> rows) {

        addChoice(rows, AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_NODE_PARAMETER,
                AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_LABEL_PARAMETER);
        addChoice(rows, AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_NODE_RATE_SCALE,
                AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_LABEL_RATE_SCALE);

        for (int i = 0; i < animationTreePropertyBranch.getSpaceCount(); i++) {

            rows.add(
                    CharacterViewRowStruct.header(
                            AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_HEADER_SPACE_CLIP + (i + 1)));
            addChoice(
                    rows,
                    CharacterViewUtility.toKey(AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_SPACE_CLIP, i),
                    AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_LABEL_CLIP);
            addNumber(
                    rows,
                    CharacterViewUtility.toKey(AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_SPACE_VALUE, i),
                    AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_LABEL_VALUE);

            if (animationTreePropertyBranch.getSpaceCount() > 1)
                addAction(rows, CharacterViewUtility.toKey(
                        AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_REMOVE_SPACE_CLIP,
                        i),
                        AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_LABEL_REMOVE_SPACE_CLIP);
        }

        addAction(rows, AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_ADD_SPACE_CLIP,
                AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_LABEL_ADD_SPACE_CLIP);
    }

    private void addMapRows(ObjectArrayList<CharacterViewRowStruct> rows, boolean base) {

        rows.add(CharacterViewRowStruct.header(AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_HEADER_STATES));

        for (EntityState state : EntityState.VALUES) {

            String stateName = ArpgUtility.toEnumName(state);

            addChoice(
                    rows,
                    CharacterViewUtility.toKey(AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_STATE, stateName),
                    stateName);
        }

        if (base)
            return;

        rows.add(CharacterViewRowStruct.header(AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_HEADER_ACTIONS));

        for (EntityAction action : EntityAction.VALUES) {

            if (action == EntityAction.NONE)
                continue;

            String actionName = ArpgUtility.toEnumName(action);

            addChoice(
                    rows,
                    CharacterViewUtility.toKey(AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_ACTION, actionName),
                    actionName);
        }
    }

    private void addMaskRows(ObjectArrayList<CharacterViewRowStruct> rows, boolean base) {

        RigHandle rigHandle = animationTreePropertyBranch.resolveRig();

        if (base) {
            rows.add(CharacterViewRowStruct.header(AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_HEADER_BASE_MASK));
            return;
        }

        if (rigHandle == null)
            return;

        rows.add(CharacterViewRowStruct.header(animationTreePropertyBranch.hasMask()
                ? AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_HEADER_MASK
                : AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_HEADER_NO_MASK));

        for (int i = 0; i < rigHandle.getBoneCount(); i++) {

            String boneName = rigHandle.getBone(i).getName();

            addNumber(
                    rows,
                    CharacterViewUtility.toKey(AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_MASK, boneName),
                    boneName);
        }

        if (animationTreePropertyBranch.hasMask())
            addAction(rows, AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_CLEAR_MASK,
                    AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_LABEL_CLEAR_MASK);
    }

    private void addTransitionRows(ObjectArrayList<CharacterViewRowStruct> rows) {

        addAction(rows, AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_ADD_TRANSITION,
                AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_LABEL_ADD_TRANSITION);

        for (int i = 0; i < animationTreePropertyBranch.getTransitionCount(); i++) {

            rows.add(
                    CharacterViewRowStruct.header(
                            AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_HEADER_TRANSITION + (i + 1)));
            addChoice(
                    rows,
                    CharacterViewUtility.toKey(AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_TRANSITION_FROM, i),
                    AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_LABEL_FROM);
            addChoice(
                    rows,
                    CharacterViewUtility.toKey(AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_TRANSITION_TO, i),
                    AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_LABEL_TO);
            addNumber(
                    rows,
                    CharacterViewUtility.toKey(
                            AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_TRANSITION_BLEND, i),
                    AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_LABEL_BLEND);
            addAction(
                    rows,
                    CharacterViewUtility.toKey(
                            AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_REMOVE_TRANSITION, i),
                    AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_LABEL_REMOVE_TRANSITION);
        }
    }

    // Utility \\

    private void addNumber(ObjectArrayList<CharacterViewRowStruct> rows, String key, String label) {
        rows.add(CharacterViewRowStruct.number(key, label, animationTreePropertyBranch.getValueText(key)));
    }

    private void addChoice(ObjectArrayList<CharacterViewRowStruct> rows, String key, String label) {
        rows.add(CharacterViewRowStruct.choice(key, label, animationTreePropertyBranch.getValueText(key)));
    }

    private void addAction(ObjectArrayList<CharacterViewRowStruct> rows, String key, String label) {
        rows.add(CharacterViewRowStruct.action(key, label));
    }
}
