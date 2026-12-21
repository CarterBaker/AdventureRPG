package editor.bootstrap.animationtreeeditorpipeline.animationtreeeditormanager;

import application.bootstrap.animationpipeline.AnimationSetting;
import application.bootstrap.entitypipeline.animationtree.AnimationBlendMode;
import application.bootstrap.entitypipeline.animationtree.AnimationParameter;
import application.bootstrap.entitypipeline.entity.EntityAction;
import application.bootstrap.entitypipeline.entity.EntityState;
import application.bootstrap.geometrypipeline.rig.RigHandle;
import editor.bootstrap.animationtreeeditorpipeline.AnimationTreeEditorSetting;
import editor.bootstrap.animationtreeeditorpipeline.animationtreeeditor.AnimationTreeEditorView;
import editor.bootstrap.animationtreeeditorpipeline.treedocument.TreeDocumentInstance;
import editor.bootstrap.charactereditorpipeline.CharacterEditorSetting;
import editor.bootstrap.charactereditorpipeline.util.CharacterViewUtility;
import engine.root.BranchPackage;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class AnimationTreePropertyBranch extends BranchPackage {

    /*
     * The one place every value in the animation tree editor's panels is
     * read, stepped, typed, cycled or acted on, by the key its row carries.
     * Tree values are read from the live ARPG, defaulting as the builder
     * does, and written through AnimationTreeEditBranch, clamped to the range
     * the builder accepts; simulation values live on the manager and never
     * touch the tree. A node choice steps through the selected layer's nodes,
     * and none where the field may be left out.
     */

    // Internal
    private AnimationTreeEditorManager animationTreeEditorManager;
    private AnimationTreeEditBranch animationTreeEditBranch;

    // Internal \\

    @Override
    protected void get() {

        this.animationTreeEditorManager = get(AnimationTreeEditorManager.class);
        this.animationTreeEditBranch = get(AnimationTreeEditBranch.class);
    }

    // Selection \\

    void select(String key) {

        String keyName = CharacterViewUtility.getKeyName(key);

        switch (keyName) {
            case AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_LAYER -> {
                animationTreeEditorManager.selectLayer(CharacterViewUtility.getKeyIndex(key));
                animationTreeEditorManager.setView(AnimationTreeEditorView.LAYER);
            }
            case AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_LAYER_NODE -> {
                String argument = CharacterViewUtility.getKeyArgument(key);

                selectNodeIn(
                        CharacterViewUtility.getKeyIndex(
                                CharacterViewUtility.toKey(keyName, CharacterViewUtility.getKeyName(argument))),
                        CharacterViewUtility.getKeyArgument(argument));
            }
            case AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_NODE -> selectNodeIn(
                    animationTreeEditorManager.getSelectedLayerIndex(),
                    CharacterViewUtility.getKeyArgument(key));
            default -> {
            }
        }
    }

    private void selectNodeIn(int layerIndex, String nodeName) {

        if (layerIndex != animationTreeEditorManager.getSelectedLayerIndex())
            animationTreeEditorManager.selectLayer(layerIndex);

        animationTreeEditorManager.selectNode(nodeName);
        animationTreeEditorManager.setView(AnimationTreeEditorView.NODE);
    }

    // Values \\

    String getValueText(String key) {

        if (isNumberKey(key))
            return hasTarget(key) ? CharacterViewUtility.formatNumber(getNumber(key)) : "";

        return getChoiceText(key);
    }

    boolean isValueValid(String key, String text) {
        return isNumberKey(key) && hasTarget(key) && CharacterViewUtility.isNumber(text);
    }

    void setValue(TreeDocumentInstance treeDocumentInstance, String key, String text) {
        writeNumber(treeDocumentInstance, key, CharacterViewUtility.parseNumber(text));
    }

    void step(TreeDocumentInstance treeDocumentInstance, String key, int direction) {
        if (isNumberKey(key) && hasTarget(key))
            writeNumber(treeDocumentInstance, key, getNumber(key) + direction * getStep(key));
    }

    // Numbers \\

    private boolean isNumberKey(String key) {
        return switch (CharacterViewUtility.getKeyName(key)) {
            case AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_PARAMETER,
                    AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_LAYER_WEIGHT,
                    AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_LAYER_BLEND,
                    AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_NODE_RATE,
                    AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_NODE_BLEND,
                    AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_NODE_DELAY,
                    AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_SPACE_VALUE,
                    AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_MASK,
                    AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_TRANSITION_BLEND -> true;
            default -> false;
        };
    }

    private boolean hasTarget(String key) {

        int index = CharacterViewUtility.getKeyIndex(key);

        return switch (CharacterViewUtility.getKeyName(key)) {
            case AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_PARAMETER -> index >= 0
                    && index < AnimationParameter.VALUES.length;
            case AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_NODE_RATE,
                    AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_NODE_BLEND,
                    AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_NODE_DELAY -> getNodeArpg() != null;
            case AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_SPACE_VALUE -> index >= 0
                    && index < getSpaceCount();
            case AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_MASK -> getLayerArpg() != null
                    && resolveRig() != null && resolveRig().hasBone(CharacterViewUtility.getKeyArgument(key));
            case AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_TRANSITION_BLEND -> index >= 0
                    && index < getTransitionCount();
            default -> getLayerArpg() != null;
        };
    }

    private float getNumber(String key) {

        int index = CharacterViewUtility.getKeyIndex(key);

        return switch (CharacterViewUtility.getKeyName(key)) {
            case AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_PARAMETER -> getParameter(index);
            case AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_LAYER_WEIGHT -> getLayerWeight();
            case AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_LAYER_BLEND -> getLayerBlend();
            case AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_NODE_RATE -> getNodeRate();
            case AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_NODE_BLEND -> getNodeBlend();
            case AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_NODE_DELAY -> getNodeDelay();
            case AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_SPACE_VALUE -> getSpaceValue(index);
            case AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_MASK -> getMaskWeight(
                    CharacterViewUtility.getKeyArgument(key));
            default -> getTransitionBlend(index);
        };
    }

    private void writeNumber(TreeDocumentInstance treeDocumentInstance, String key, float value) {

        int index = CharacterViewUtility.getKeyIndex(key);

        switch (CharacterViewUtility.getKeyName(key)) {
            case AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_PARAMETER -> writeParameter(index, value);
            case AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_LAYER_WEIGHT -> writeLayerNumber(
                    treeDocumentInstance,
                    AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_WEIGHT,
                    clampWeight(value));
            case AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_LAYER_BLEND -> writeLayerNumber(
                    treeDocumentInstance,
                    AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_BLEND,
                    Math.max(0f, value));
            case AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_NODE_RATE -> writeNodeNumber(
                    treeDocumentInstance,
                    AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_RATE,
                    Math.max(AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_RATE_MIN, value));
            case AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_NODE_BLEND -> writeNodeNumber(
                    treeDocumentInstance,
                    AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_BLEND,
                    Math.max(0f, value));
            case AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_NODE_DELAY -> writeNodeNumber(
                    treeDocumentInstance,
                    AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_DELAY,
                    Math.max(0f, value));
            case AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_SPACE_VALUE ->
                    animationTreeEditBranch.setSpaceValue(
                            treeDocumentInstance, animationTreeEditorManager.getSelectedLayerIndex(),
                            animationTreeEditorManager.getSelectedNodeName(), index, value);
            case AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_MASK -> animationTreeEditBranch.setMaskWeight(
                    treeDocumentInstance,
                    animationTreeEditorManager.getSelectedLayerIndex(),
                    CharacterViewUtility.getKeyArgument(key),
                    clampWeight(value),
                    getBoneNames());
            default -> animationTreeEditBranch.setTransitionBlend(
                    treeDocumentInstance,
                    animationTreeEditorManager.getSelectedLayerIndex(),
                    index,
                    Math.max(0f, value));
        }
    }

    private void writeLayerNumber(TreeDocumentInstance treeDocumentInstance, String field, float value) {
        animationTreeEditBranch.setLayerNumber(
                treeDocumentInstance,
                animationTreeEditorManager.getSelectedLayerIndex(),
                field,
                value);
    }

    private void writeNodeNumber(TreeDocumentInstance treeDocumentInstance, String field, float value) {
        animationTreeEditBranch.setNodeNumber(
                treeDocumentInstance,
                animationTreeEditorManager.getSelectedLayerIndex(),
                animationTreeEditorManager.getSelectedNodeName(),
                field,
                value);
    }

    private void writeParameter(int parameterIndex, float value) {

        AnimationParameter parameter = AnimationParameter.VALUES[parameterIndex];
        float pitchLimit = AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_LOOK_PITCH_LIMIT;
        float yawLimit = AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_LOOK_YAW_LIMIT;
        float written = switch (parameter) {
            case LOOK_PITCH -> CharacterViewUtility.clamp(value, -pitchLimit, pitchLimit);
            case LOOK_YAW -> CharacterViewUtility.clamp(value, -yawLimit, yawLimit);
            default -> value;
        };

        animationTreeEditorManager.setParameter(parameter, CharacterViewUtility.round(written));
    }

    private float getStep(String key) {

        float[] steps = AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_PARAMETER_STEPS;

        return switch (CharacterViewUtility.getKeyName(key)) {
            case AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_PARAMETER ->
                    steps[CharacterViewUtility.getKeyIndex(key)];
            case AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_SPACE_VALUE ->
                    steps[resolveNodeParameter().ordinal()];
            case AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_LAYER_WEIGHT,
                    AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_MASK ->
                    AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_WEIGHT_STEP;
            case AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_NODE_RATE ->
                    AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_RATE_STEP;
            default -> AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_BLEND_STEP;
        };
    }

    private float clampWeight(float value) {
        return CharacterViewUtility.clamp(value, 0f, AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_WEIGHT_FULL);
    }

    // Readers \\

    private float getParameter(int parameterIndex) {
        return animationTreeEditorManager.getParameter(AnimationParameter.VALUES[parameterIndex]);
    }

    private float getLayerWeight() {
        return ArpgUtility.getFloat(
                getLayerArpg(),
                AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_WEIGHT,
                AnimationSetting.DEFAULT_ANIMATION_LAYER_WEIGHT);
    }

    private float getLayerBlend() {
        return ArpgUtility.getFloat(
                getLayerArpg(),
                AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_BLEND,
                AnimationSetting.ANIMATION_BLEND_SECONDS);
    }

    private float getNodeRate() {
        return ArpgUtility.getFloat(
                getNodeArpg(),
                AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_RATE,
                AnimationSetting.DEFAULT_ANIMATION_NODE_RATE);
    }

    private float getNodeBlend() {
        return ArpgUtility.getFloat(
                getNodeArpg(), AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_BLEND, getLayerBlend());
    }

    private float getNodeDelay() {
        return ArpgUtility.getFloat(
                getNodeArpg(),
                AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_DELAY,
                AnimationSetting.DEFAULT_ANIMATION_NODE_DELAY);
    }

    private float getSpaceValue(int entry) {
        return ArpgUtility.getFloat(
                getSpaceEntry(entry), AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_VALUE, 0f);
    }

    private float getTransitionBlend(int transitionIndex) {
        return ArpgUtility.getFloat(
                getTransition(transitionIndex),
                AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_BLEND,
                getLayerBlend());
    }

    private float getMaskWeight(String boneName) {

        ArpgObjectStruct mask = CharacterViewUtility.findObject(
                getLayerArpg(),
                AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_MASK);

        return mask != null
                ? ArpgUtility.getFloat(mask, boneName, 0f)
                : AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_WEIGHT_FULL;
    }

    // Choices \\

    void cycle(TreeDocumentInstance treeDocumentInstance, String key, int direction) {

        String argument = CharacterViewUtility.getKeyArgument(key);
        int index = CharacterViewUtility.getKeyIndex(key);

        switch (CharacterViewUtility.getKeyName(key)) {
            case AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_CHARACTER ->
                    animationTreeEditorManager.cycleCharacter(direction);
            case AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_SIMULATED_STATE -> cycleMovementState(direction);
            case AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_SIMULATED_ACTION ->
                    animationTreeEditorManager.chooseAction(
                            cycleAction(animationTreeEditorManager.getChosenAction(), direction));
            case AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_LAYER_MODE -> toggleLayerMode(
                    treeDocumentInstance);
            case AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_LAYER_DEFAULT -> cycleLayerDefault(
                    treeDocumentInstance, direction);
            case AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_NODE_KIND -> toggleNodeKind(treeDocumentInstance);
            case AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_NODE_CLIP -> cycleNodeClip(
                    treeDocumentInstance, direction);
            case AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_NODE_PARAMETER -> cycleNodeParameter(
                    treeDocumentInstance, direction);
            case AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_NODE_RATE_SCALE -> toggleRateScale(
                    treeDocumentInstance);
            case AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_SPACE_CLIP -> cycleSpaceClip(
                    treeDocumentInstance, index, direction);
            case AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_STATE -> cycleMappedNode(
                    treeDocumentInstance,
                    AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_STATES,
                    argument,
                    direction);
            case AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_ACTION -> cycleMappedNode(
                    treeDocumentInstance,
                    AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_ACTIONS,
                    argument,
                    direction);
            case AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_TRANSITION_FROM -> cycleTransitionNode(
                    treeDocumentInstance,
                    index,
                    AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_FROM,
                    direction);
            case AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_TRANSITION_TO -> cycleTransitionNode(
                    treeDocumentInstance,
                    index,
                    AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_TO,
                    direction);
            default -> {
            }
        }
    }

    private String getChoiceText(String key) {

        String argument = CharacterViewUtility.getKeyArgument(key);
        int index = CharacterViewUtility.getKeyIndex(key);

        return switch (CharacterViewUtility.getKeyName(key)) {
            case AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_CHARACTER -> orNone(
                    animationTreeEditorManager.getCharacterName());
            case AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_SIMULATED_STATE -> ArpgUtility.toEnumName(
                    animationTreeEditorManager.getMovementState());
            case AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_SIMULATED_ACTION -> ArpgUtility.toEnumName(
                    animationTreeEditorManager.getChosenAction());
            case AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_LAYER_MODE -> ArpgUtility.toEnumName(
                    getLayerMode());
            case AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_LAYER_DEFAULT -> orNone(
                    getLayerString(AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_DEFAULT));
            case AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_NODE_KIND -> isBlendSpace()
                    ? AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KIND_BLEND_SPACE
                    : AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KIND_SINGLE;
            case AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_NODE_CLIP -> orNone(
                    getNodeString(AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_CLIP));
            case AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_NODE_PARAMETER -> ArpgUtility.toEnumName(
                    resolveNodeParameter());
            case AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_NODE_RATE_SCALE -> isRateScaled()
                    ? CharacterEditorSetting.CHARACTER_VIEW_YES
                    : CharacterEditorSetting.CHARACTER_VIEW_NO;
            case AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_SPACE_CLIP -> getSpaceClipText(index);
            case AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_STATE -> orNone(
                    getMappedNode(AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_STATES, argument));
            case AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_ACTION -> orNone(
                    getMappedNode(AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_ACTIONS, argument));
            case AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_TRANSITION_FROM -> getTransitionNodeText(
                    index,
                    AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_FROM);
            case AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_TRANSITION_TO -> getTransitionNodeText(
                    index,
                    AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_TO);
            default -> "";
        };
    }

    private String getSpaceClipText(int entry) {

        if (entry < 0 || entry >= getSpaceCount())
            return "";

        return orNone(ArpgUtility.getString(
                getSpaceEntry(entry),
                AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_CLIP,
                null));
    }

    private String getTransitionNodeText(int transitionIndex, String end) {

        if (transitionIndex < 0 || transitionIndex >= getTransitionCount())
            return "";

        return orNone(ArpgUtility.getString(getTransition(transitionIndex), end, null));
    }

    private void cycleMovementState(int direction) {

        int current = animationTreeEditorManager.getMovementState().ordinal();
        int next = Math.floorMod(current + direction, EntityState.VALUES.length);

        animationTreeEditorManager.setMovementState(EntityState.VALUES[next]);
    }

    private void toggleLayerMode(TreeDocumentInstance treeDocumentInstance) {

        AnimationBlendMode blendMode = getLayerMode() == AnimationBlendMode.OVERRIDE
                ? AnimationBlendMode.ADDITIVE
                : AnimationBlendMode.OVERRIDE;

        animationTreeEditBranch.setLayerMode(
                treeDocumentInstance, animationTreeEditorManager.getSelectedLayerIndex(), blendMode);
    }

    private void cycleLayerDefault(TreeDocumentInstance treeDocumentInstance, int direction) {

        String current = getLayerString(AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_DEFAULT);

        animationTreeEditBranch.setLayerDefault(
                treeDocumentInstance,
                animationTreeEditorManager.getSelectedLayerIndex(),
                cycleNode(current, direction, true));
    }

    private void toggleNodeKind(TreeDocumentInstance treeDocumentInstance) {
        animationTreeEditBranch.setNodeBlended(
                treeDocumentInstance,
                animationTreeEditorManager.getSelectedLayerIndex(),
                animationTreeEditorManager.getSelectedNodeName(),
                !isBlendSpace(),
                ArpgUtility.toEnumName(AnimationParameter.SPEED));
    }

    private void cycleNodeClip(TreeDocumentInstance treeDocumentInstance, int direction) {

        String current = getNodeString(AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_CLIP);

        animationTreeEditBranch.setNodeClip(
                treeDocumentInstance,
                animationTreeEditorManager.getSelectedLayerIndex(),
                animationTreeEditorManager.getSelectedNodeName(),
                cycleClip(current, direction));
    }

    private void cycleNodeParameter(TreeDocumentInstance treeDocumentInstance, int direction) {

        int next = Math.floorMod(resolveNodeParameter().ordinal() + direction, AnimationParameter.VALUES.length);

        animationTreeEditBranch.setNodeParameter(
                treeDocumentInstance,
                animationTreeEditorManager.getSelectedLayerIndex(),
                animationTreeEditorManager.getSelectedNodeName(),
                ArpgUtility.toEnumName(AnimationParameter.VALUES[next]));
    }

    private void toggleRateScale(TreeDocumentInstance treeDocumentInstance) {
        animationTreeEditBranch.setNodeRateScaled(
                treeDocumentInstance,
                animationTreeEditorManager.getSelectedLayerIndex(),
                animationTreeEditorManager.getSelectedNodeName(),
                !isRateScaled());
    }

    private void cycleMappedNode(
            TreeDocumentInstance treeDocumentInstance,
            String mapField,
            String key,
            int direction) {
        animationTreeEditBranch.setMappedNode(
                treeDocumentInstance,
                animationTreeEditorManager.getSelectedLayerIndex(),
                mapField,
                key,
                cycleNode(getMappedNode(mapField, key), direction, true));
    }

    private String cycleNode(String current, int direction, boolean allowNone) {

        ObjectArrayList<String> options = new ObjectArrayList<>(getNodeNames());

        if (allowNone)
            options.add(0, null);

        if (options.isEmpty())
            return current;

        int index = options.indexOf(current);

        return options.get(Math.floorMod(index + direction, options.size()));
    }

    private String cycleClip(String current, int direction) {

        ObjectArrayList<String> clipNames = animationTreeEditorManager.getClipNames();

        if (clipNames.isEmpty())
            return current;

        int index = clipNames.indexOf(current);

        return clipNames.get(Math.floorMod(index + direction, clipNames.size()));
    }

    private EntityAction cycleAction(EntityAction current, int direction) {

        int count = EntityAction.VALUES.length - 1;
        int index = Math.floorMod(current.ordinal() - 1 + direction, count);

        return EntityAction.VALUES[index + 1];
    }

    private void cycleSpaceClip(TreeDocumentInstance treeDocumentInstance, int entry, int direction) {

        if (entry < 0 || entry >= getSpaceCount())
            return;

        String current = ArpgUtility.getString(
                getSpaceEntry(entry),
                AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_CLIP,
                null);

        animationTreeEditBranch.setSpaceClip(
                treeDocumentInstance,
                animationTreeEditorManager.getSelectedLayerIndex(),
                animationTreeEditorManager.getSelectedNodeName(),
                entry,
                cycleClip(current, direction));
    }

    private void cycleTransitionNode(
            TreeDocumentInstance treeDocumentInstance,
            int transitionIndex,
            String end,
            int direction) {

        if (transitionIndex < 0 || transitionIndex >= getTransitionCount())
            return;

        String current = ArpgUtility.getString(getTransition(transitionIndex), end, null);
        String next = cycleNode(current, direction, false);

        if (next != null)
            animationTreeEditBranch.setTransitionNode(
                    treeDocumentInstance, animationTreeEditorManager.getSelectedLayerIndex(), transitionIndex, end,
                    next);
    }

    // Actions \\

    void act(TreeDocumentInstance treeDocumentInstance, String key) {

        int index = CharacterViewUtility.getKeyIndex(key);
        int layerIndex = animationTreeEditorManager.getSelectedLayerIndex();
        String nodeName = animationTreeEditorManager.getSelectedNodeName();

        switch (CharacterViewUtility.getKeyName(key)) {
            case AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_PLAY_ACTION ->
                    animationTreeEditorManager.playAction();
            case AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_REMOVE_LAYER -> removeLayer(
                    treeDocumentInstance, layerIndex);
            case AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_LAYER_UP -> moveLayer(
                    treeDocumentInstance, layerIndex, -1);
            case AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_LAYER_DOWN -> moveLayer(
                    treeDocumentInstance, layerIndex, 1);
            case AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_REMOVE_NODE -> {
                if (nodeName != null)
                    animationTreeEditBranch.removeNode(treeDocumentInstance, layerIndex, nodeName);
            }
            case AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_ADD_SPACE_CLIP -> addSpaceClip(
                    treeDocumentInstance, layerIndex, nodeName);
            case AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_REMOVE_SPACE_CLIP -> {
                if (index >= 0 && index < getSpaceCount() && getSpaceCount() > 1)
                    animationTreeEditBranch.removeSpaceClip(treeDocumentInstance, layerIndex, nodeName, index);
            }
            case AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_CLEAR_MASK -> {
                if (getLayerArpg() != null)
                    animationTreeEditBranch.clearMask(treeDocumentInstance, layerIndex);
            }
            case AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_ADD_TRANSITION -> addTransition(
                    treeDocumentInstance, layerIndex);
            case AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_REMOVE_TRANSITION -> {
                if (index >= 0 && index < getTransitionCount())
                    animationTreeEditBranch.removeTransition(treeDocumentInstance, layerIndex, index);
            }
            default -> {
            }
        }
    }

    private void removeLayer(TreeDocumentInstance treeDocumentInstance, int layerIndex) {

        if (getLayerCount() <= 1) {
            animationTreeEditorManager.setStatusMessage(
                    AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_MESSAGE_LAST_LAYER);
            return;
        }

        animationTreeEditBranch.removeLayer(treeDocumentInstance, layerIndex);
        animationTreeEditorManager.selectLayer(Math.min(layerIndex, getLayerCount() - 1));
    }

    private void moveLayer(TreeDocumentInstance treeDocumentInstance, int layerIndex, int direction) {

        int otherIndex = layerIndex + direction;

        if (otherIndex < 0 || otherIndex >= getLayerCount())
            return;

        animationTreeEditBranch.swapLayers(treeDocumentInstance, layerIndex, otherIndex);
        animationTreeEditorManager.selectLayer(otherIndex);
    }

    private void addSpaceClip(TreeDocumentInstance treeDocumentInstance, int layerIndex, String nodeName) {

        if (!isBlendSpace())
            return;

        int count = getSpaceCount();
        ObjectArrayList<String> clipNames = animationTreeEditorManager.getClipNames();
        String clipName = clipNames.isEmpty() ? "" : clipNames.get(0);
        float value = 0f;

        if (count > 0) {

            ArpgObjectStruct spaceEntryArpg = getSpaceEntry(count - 1);
            float step =
                    AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_PARAMETER_STEPS[resolveNodeParameter().ordinal()];

            clipName = ArpgUtility.getString(
                    spaceEntryArpg, AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_CLIP, "");
            value = ArpgUtility.getFloat(
                    spaceEntryArpg, AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_VALUE, 0f)
                    + step;
        }

        animationTreeEditBranch.addSpaceClip(treeDocumentInstance, layerIndex, nodeName, clipName, value);
    }

    private void addTransition(TreeDocumentInstance treeDocumentInstance, int layerIndex) {

        ObjectArrayList<String> nodeNames = getNodeNames();
        String fromNode = animationTreeEditorManager.getSelectedNodeName();

        if (fromNode == null || nodeNames.size() < AnimationTreeEditorSetting.ANIMATION_TREE_TRANSITION_MIN_NODES)
            return;

        String toNode = nodeNames.get(0).equals(fromNode) ? nodeNames.get(1) : nodeNames.get(0);

        animationTreeEditBranch.addTransition(treeDocumentInstance, layerIndex, fromNode, toNode, getLayerBlend());
    }

    // Tree \\

    ArpgArrayStruct getLayersArpg() {

        ArpgObjectStruct tree = animationTreeEditorManager.getTreeArpg();

        return tree != null && ArpgUtility.hasArray(tree, AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_LAYERS)
                ? tree.getAsArray(AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_LAYERS)
                : null;
    }

    int getLayerCount() {

        ArpgArrayStruct layers = getLayersArpg();

        return layers != null ? layers.size() : 0;
    }

    ArpgObjectStruct getLayerArpg(int layerIndex) {
        return layerIndex >= 0 && layerIndex < getLayerCount() ? getLayersArpg().get(layerIndex).getAsObject() : null;
    }

    ArpgObjectStruct getLayerArpg() {
        return getLayerArpg(animationTreeEditorManager.getSelectedLayerIndex());
    }

    ObjectArrayList<String> getNodeNames() {
        return getNodeNames(animationTreeEditorManager.getSelectedLayerIndex());
    }

    ObjectArrayList<String> getNodeNames(int layerIndex) {

        ObjectArrayList<String> nodeNames = new ObjectArrayList<>();
        ArpgObjectStruct nodes = CharacterViewUtility.findObject(
                getLayerArpg(layerIndex),
                AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_NODES);

        if (nodes != null)
            nodeNames.addAll(nodes.keySet());

        return nodeNames;
    }

    ArpgObjectStruct getNodeArpg() {

        String nodeName = animationTreeEditorManager.getSelectedNodeName();
        ArpgObjectStruct nodes = CharacterViewUtility.findObject(
                getLayerArpg(),
                AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_NODES);

        return nodeName != null ? CharacterViewUtility.findObject(nodes, nodeName) : null;
    }

    boolean isBlendSpace() {
        return getNodeArpg() != null && ArpgUtility.hasArray(
                getNodeArpg(),
                AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_CLIPS);
    }

    int getSpaceCount() {
        return isBlendSpace()
                ? getNodeArpg().getAsArray(AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_CLIPS).size()
                : 0;
    }

    private ArpgObjectStruct getSpaceEntry(int entry) {
        return getNodeArpg().getAsArray(
                AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_CLIPS).get(entry).getAsObject();
    }

    int getTransitionCount() {

        ArpgObjectStruct layer = getLayerArpg();

        return layer != null
                && ArpgUtility.hasArray(layer, AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_TRANSITIONS)
                ? layer.getAsArray(AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_TRANSITIONS).size()
                : 0;
    }

    private ArpgObjectStruct getTransition(int transitionIndex) {
        return getLayerArpg()
                .getAsArray(AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_TRANSITIONS)
                .get(transitionIndex)
                .getAsObject();
    }

    boolean hasMask() {
        return CharacterViewUtility.findObject(
                getLayerArpg(), AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_MASK) != null;
    }

    private AnimationBlendMode getLayerMode() {
        return CharacterViewUtility.toEnumOrDefault(
                getLayerString(AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_MODE),
                AnimationBlendMode.class,
                AnimationBlendMode.OVERRIDE);
    }

    private AnimationParameter resolveNodeParameter() {
        return CharacterViewUtility.toEnumOrDefault(
                getNodeString(AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_PARAMETER),
                AnimationParameter.class,
                AnimationParameter.SPEED);
    }

    private boolean isRateScaled() {
        return getNodeArpg() != null
                && ArpgUtility.getBoolean(
                        getNodeArpg(), AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_RATE_SCALE, false);
    }

    private String getLayerString(String field) {

        ArpgObjectStruct layer = getLayerArpg();

        return layer != null && ArpgUtility.hasString(layer, field) ? layer.get(field).getAsString() : null;
    }

    private String getNodeString(String field) {

        ArpgObjectStruct node = getNodeArpg();

        return node != null && ArpgUtility.hasString(node, field) ? node.get(field).getAsString() : null;
    }

    private String getMappedNode(String mapField, String key) {

        ArpgObjectStruct map = CharacterViewUtility.findObject(getLayerArpg(), mapField);

        return map != null && ArpgUtility.hasString(map, key) ? map.get(key).getAsString() : null;
    }

    // Rig \\

    RigHandle resolveRig() {

        TreeDocumentInstance treeDocumentInstance = animationTreeEditorManager.getActiveDocument();

        return treeDocumentInstance != null ? treeDocumentInstance.getRigHandle() : null;
    }

    private ObjectArrayList<String> getBoneNames() {

        RigHandle rigHandle = resolveRig();
        ObjectArrayList<String> boneNames = new ObjectArrayList<>(rigHandle.getBoneCount());

        for (int i = 0; i < rigHandle.getBoneCount(); i++)
            boneNames.add(rigHandle.getBone(i).getName());

        return boneNames;
    }

    // Utility \\

    private String orNone(String text) {
        return text != null && !text.isEmpty() ? text : CharacterEditorSetting.CHARACTER_VIEW_NONE;
    }
}
