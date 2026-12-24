package editor.bootstrap.charactereditorpipeline.charactereditormanager;

import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.entitypipeline.appearance.AppearanceData;
import application.bootstrap.entitypipeline.appearance.AppearanceOptionKind;
import application.bootstrap.entitypipeline.feature.FeatureHandle;
import application.bootstrap.entitypipeline.feature.FeatureSlot;
import application.bootstrap.entitypipeline.featuremanager.FeatureManager;
import application.bootstrap.entitypipeline.race.RaceData;
import application.bootstrap.geometrypipeline.rig.RigHandle;
import application.bootstrap.geometrypipeline.skinnedbuffer.SkinnedOverlayStruct;
import application.bootstrap.geometrypipeline.skinnedbuffer.SkinnedVariantStruct;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import application.bootstrap.menupipeline.MenuSetting;
import application.bootstrap.progressionpipeline.gendermanager.GenderManager;
import editor.bootstrap.charactereditorpipeline.CharacterEditorSetting;
import editor.bootstrap.charactereditorpipeline.characterdocument.CharacterDocumentInstance;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterEditorColorStruct;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterEditorSide;
import editor.bootstrap.charactereditorpipeline.util.CharacterViewUtility;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.mathematics.matrices.Matrix4;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class CharacterPropertyBranch extends BranchPackage {

    /*
     * The one place every value in the character editor's panels is read,
     * stepped, typed, cycled or acted on, by the key its row carries. Template
     * values are read from the live ARPG and written through
     * CharacterEditBranch, clamped to the range the game reads them in;
     * preview values — the pose, the gender, the tone worn, the build and
     * head shape — live on the manager and never touch the race. A
     * slider's range is the Face Editor's to write, through the same path its
     * own range rows take, so both tools keep one rule for it. The
     * keys of the Mesh, Sculpt and Weights panels pass straight to
     * CharacterMeshPropertyBranch, those of the Rig panels to
     * CharacterRigPropertyBranch and those of the Paint panel to
     * CharacterPaintPropertyBranch.
     */

    // Internal
    private CharacterEditorManager characterEditorManager;
    private CharacterEditBranch characterEditBranch;
    private CharacterMeshPropertyBranch characterMeshPropertyBranch;
    private CharacterRigPropertyBranch characterRigPropertyBranch;
    private CharacterPosePropertyBranch characterPosePropertyBranch;
    private CharacterPaintPropertyBranch characterPaintPropertyBranch;
    private CharacterUVBranch characterUVBranch;
    private CharacterGroomBranch characterGroomBranch;
    private CharacterSliderBranch characterSliderBranch;
    private FeatureManager featureManager;
    private GenderManager genderManager;

    // Internal \\

    @Override
    protected void get() {

        this.characterEditorManager = get(CharacterEditorManager.class);
        this.characterEditBranch = get(CharacterEditBranch.class);
        this.characterMeshPropertyBranch = get(CharacterMeshPropertyBranch.class);
        this.characterRigPropertyBranch = get(CharacterRigPropertyBranch.class);
        this.characterPosePropertyBranch = get(CharacterPosePropertyBranch.class);
        this.characterPaintPropertyBranch = get(CharacterPaintPropertyBranch.class);
        this.characterUVBranch = get(CharacterUVBranch.class);
        this.characterGroomBranch = get(CharacterGroomBranch.class);
        this.characterSliderBranch = get(CharacterSliderBranch.class);
        this.featureManager = get(FeatureManager.class);
        this.genderManager = get(GenderManager.class);
    }

    // Selection \\

    void select(CharacterDocumentInstance characterDocumentInstance, String key) {

        String keyName = CharacterViewUtility.getKeyName(key);
        int index = CharacterViewUtility.getKeyIndex(key);

        if (characterMeshPropertyBranch.handles(keyName))
            characterMeshPropertyBranch.select(key);
        else if (characterRigPropertyBranch.handles(keyName))
            characterRigPropertyBranch.select(key);
        else if (characterPaintPropertyBranch.handles(keyName))
            characterPaintPropertyBranch.select(key);
        else if (characterSliderBranch.handles(keyName))
            characterSliderBranch.select(key);
        else if (keyName.equals(CharacterEditorSetting.CHARACTER_EDITOR_KEY_BONE))
            characterEditorManager.selectBone(index);
        else if (keyName.equals(CharacterEditorSetting.CHARACTER_EDITOR_KEY_ANCHOR))
            characterEditorManager.selectAnchor(index);
    }

    // Values \\

    String getValueText(CharacterDocumentInstance characterDocumentInstance, String key) {

        if (isGroomKey(key))
            return characterGroomBranch.getValueText(key);

        if (isMeshKey(key))
            return characterMeshPropertyBranch.getValueText(key);

        if (isRigKey(key))
            return characterRigPropertyBranch.getValueText(key);

        if (isPoseKey(key))
            return characterPosePropertyBranch.getValueText(key);

        if (isPaintKey(key))
            return characterPaintPropertyBranch.getValueText(key);

        if (isUVKey(key))
            return characterUVBranch.getValueText(key);

        if (isSliderKey(key))
            return characterSliderBranch.getValueText(key);

        if (isNumberKey(key))
            return CharacterViewUtility.formatNumber(getNumber(characterDocumentInstance, key));

        return getChoiceText(characterDocumentInstance, key);
    }

    boolean isValueValid(CharacterDocumentInstance characterDocumentInstance, String key, String text) {

        if (isGroomKey(key))
            return characterGroomBranch.isValueValid(key, text);

        if (isMeshKey(key))
            return characterMeshPropertyBranch.isValueValid(key, text);

        if (isRigKey(key))
            return characterRigPropertyBranch.isValueValid(key, text);

        if (isPoseKey(key))
            return characterPosePropertyBranch.isValueValid(key, text);

        if (isPaintKey(key))
            return characterPaintPropertyBranch.isValueValid(key, text);

        if (isUVKey(key))
            return characterUVBranch.isValueValid(key, text);

        if (isSliderKey(key))
            return characterSliderBranch.isValueValid(key, text);

        return isNumberKey(key) && hasTarget(characterDocumentInstance, key) && CharacterViewUtility.isNumber(text);
    }

    void setValue(CharacterDocumentInstance characterDocumentInstance, String key, String text) {

        if (isGroomKey(key)) {
            characterGroomBranch.setValue(key, text);
            return;
        }

        if (isMeshKey(key)) {
            characterMeshPropertyBranch.setValue(key, text);
            return;
        }

        if (isRigKey(key)) {
            characterRigPropertyBranch.setValue(key, text);
            return;
        }

        if (isPoseKey(key)) {
            characterPosePropertyBranch.setValue(key, text);
            return;
        }

        if (isPaintKey(key)) {
            characterPaintPropertyBranch.setValue(key, text);
            return;
        }

        if (isUVKey(key)) {
            characterUVBranch.setValue(key, text);
            return;
        }

        if (isSliderKey(key)) {
            characterSliderBranch.setValue(key, text);
            return;
        }

        writeNumber(characterDocumentInstance, key, CharacterViewUtility.parseNumber(text));
    }

    void step(CharacterDocumentInstance characterDocumentInstance, String key, int direction) {

        if (isGroomKey(key)) {
            characterGroomBranch.step(key, direction);
            return;
        }

        if (isMeshKey(key)) {
            characterMeshPropertyBranch.step(key, direction);
            return;
        }

        if (isRigKey(key)) {
            characterRigPropertyBranch.step(key, direction);
            return;
        }

        if (isPoseKey(key)) {
            characterPosePropertyBranch.step(key, direction);
            return;
        }

        if (isPaintKey(key)) {
            characterPaintPropertyBranch.step(key, direction);
            return;
        }

        if (isUVKey(key)) {
            characterUVBranch.step(key, direction);
            return;
        }

        if (isSliderKey(key)) {
            characterSliderBranch.step(key, direction);
            return;
        }

        if (isNumberKey(key) && hasTarget(characterDocumentInstance, key))
            writeNumber(
                    characterDocumentInstance, key,
                    getNumber(characterDocumentInstance, key) + direction * getStep(key));
    }

    private boolean isGroomKey(String key) {
        return characterGroomBranch.handles(CharacterViewUtility.getKeyName(key));
    }

    private boolean isMeshKey(String key) {
        return characterMeshPropertyBranch.handles(CharacterViewUtility.getKeyName(key));
    }

    private boolean isRigKey(String key) {
        return characterRigPropertyBranch.handles(CharacterViewUtility.getKeyName(key));
    }

    private boolean isPoseKey(String key) {
        return characterPosePropertyBranch.handles(CharacterViewUtility.getKeyName(key));
    }

    private boolean isPaintKey(String key) {
        return characterPaintPropertyBranch.handles(CharacterViewUtility.getKeyName(key));
    }

    private boolean isUVKey(String key) {
        return characterUVBranch.handles(CharacterViewUtility.getKeyName(key));
    }

    private boolean isSliderKey(String key) {
        return characterSliderBranch.handles(CharacterViewUtility.getKeyName(key));
    }

    // Numbers \\

    private boolean isNumberKey(String key) {

        String keyName = CharacterViewUtility.getKeyName(key);
        CharacterEditorColorStruct characterEditorColorStruct = CharacterViewUtility.findEditorColor(keyName);

        if (characterEditorColorStruct != null)
            return keyName.equals(characterEditorColorStruct.getColorKey())
                    || keyName.equals(characterEditorColorStruct.getToneColorKey());

        return keyName.equals(CharacterEditorSetting.CHARACTER_EDITOR_KEY_THIN)
                || keyName.equals(CharacterEditorSetting.CHARACTER_EDITOR_KEY_HEAVY)
                || keyName.equals(CharacterEditorSetting.CHARACTER_EDITOR_KEY_DETAIL)
                || keyName.equals(CharacterEditorSetting.CHARACTER_EDITOR_KEY_SHAPE)
                || keyName.equals(CharacterEditorSetting.CHARACTER_EDITOR_KEY_SHAPE_MIN)
                || keyName.equals(CharacterEditorSetting.CHARACTER_EDITOR_KEY_SHAPE_MAX)
                || keyName.equals(CharacterEditorSetting.CHARACTER_EDITOR_KEY_BLINK)
                || keyName.equals(CharacterEditorSetting.CHARACTER_EDITOR_KEY_WEIGHT)
                || keyName.equals(CharacterEditorSetting.CHARACTER_EDITOR_KEY_HEAD)
                || keyName.equals(CharacterEditorSetting.CHARACTER_EDITOR_KEY_GIRTH)
                || keyName.equals(CharacterEditorSetting.CHARACTER_EDITOR_KEY_ANCHOR_POSITION)
                || keyName.equals(CharacterEditorSetting.CHARACTER_EDITOR_KEY_ANCHOR_ROTATION)
                || keyName.equals(CharacterEditorSetting.CHARACTER_EDITOR_KEY_ANCHOR_SIZE);
    }

    private boolean hasTarget(CharacterDocumentInstance characterDocumentInstance, String key) {

        String keyName = CharacterViewUtility.getKeyName(key);
        CharacterEditorColorStruct characterEditorColorStruct = CharacterViewUtility.findEditorColor(keyName);
        boolean appearance = getAppearanceArpg() != null;

        if (characterEditorColorStruct != null && keyName.equals(characterEditorColorStruct.getToneColorKey()))
            return appearance && getToneIndex(characterEditorColorStruct) != EngineSetting.INDEX_NOT_FOUND;

        if (characterEditorColorStruct != null)
            return appearance;

        return switch (keyName) {
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_THIN,
                    CharacterEditorSetting.CHARACTER_EDITOR_KEY_HEAVY,
                    CharacterEditorSetting.CHARACTER_EDITOR_KEY_DETAIL -> appearance;
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_GIRTH ->
                    appearance && resolveRig(characterDocumentInstance) != null;
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_WEIGHT,
                    CharacterEditorSetting.CHARACTER_EDITOR_KEY_HEAD,
                    CharacterEditorSetting.CHARACTER_EDITOR_KEY_BLINK -> true;
            default -> getSelectedAnchor() != null;
        };
    }

    float getNumber(CharacterDocumentInstance characterDocumentInstance, String key) {

        String keyName = CharacterViewUtility.getKeyName(key);
        int axis = CharacterViewUtility.getKeyIndex(key);
        ArpgObjectStruct appearance = getAppearanceArpg();
        CharacterEditorColorStruct characterEditorColorStruct = CharacterViewUtility.findEditorColor(keyName);

        if (characterEditorColorStruct != null && keyName.equals(characterEditorColorStruct.getColorKey()))
            return CharacterViewUtility.getComponent(
                    CharacterViewUtility.findObject(
                            CharacterViewUtility.findObject(
                                    appearance, CharacterEditorSetting.CHARACTER_EDITOR_FIELD_COLORS),
                            characterEditorColorStruct.getField()),
                    CharacterEditorSetting.CHARACTER_EDITOR_FIELD_DEFAULT,
                    axis,
                    CharacterEditorSetting.CHARACTER_EDITOR_COLOR_DEFAULT);

        if (characterEditorColorStruct != null)
            return getToneArpg(characterEditorColorStruct).get(axis).getAsFloat();

        return switch (keyName) {
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_THIN ->
                    getBuildFactor(CharacterEditorSetting.CHARACTER_EDITOR_FIELD_THIN);
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_HEAVY ->
                    getBuildFactor(CharacterEditorSetting.CHARACTER_EDITOR_FIELD_HEAVY);
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_DETAIL -> getDetail(getDetailNames()[axis]);
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_BLINK -> characterEditorManager.getBlink();
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_WEIGHT -> characterEditorManager.getWeightRatio();
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_HEAD ->
                    getAxis(characterEditorManager.getHeadProportion(), axis);
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_GIRTH -> getGirth(characterDocumentInstance);
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_ANCHOR_POSITION -> CharacterViewUtility.getComponent(
                    getSelectedAnchor(), CharacterEditorSetting.CHARACTER_EDITOR_FIELD_POSITION, axis, 0f);
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_ANCHOR_ROTATION -> CharacterViewUtility.getComponent(
                    getSelectedAnchor(), CharacterEditorSetting.CHARACTER_EDITOR_FIELD_ROTATION, axis, 0f);
            default -> CharacterViewUtility.getComponent(
                    getSelectedAnchor(), CharacterEditorSetting.CHARACTER_EDITOR_FIELD_SIZE, axis,
                    EntitySetting.DEFAULT_ENTITY_SIZE);
        };
    }

    private void writeNumber(CharacterDocumentInstance characterDocumentInstance, String key, float value) {

        String keyName = CharacterViewUtility.getKeyName(key);
        int axis = CharacterViewUtility.getKeyIndex(key);
        CharacterEditorColorStruct characterEditorColorStruct = CharacterViewUtility.findEditorColor(keyName);
        float channel = CharacterViewUtility.clamp(value, 0f, 1f);

        if (characterEditorColorStruct != null && keyName.equals(characterEditorColorStruct.getColorKey())) {
            characterEditBranch.setColorChannel(characterDocumentInstance, characterEditorColorStruct, axis, channel);
            return;
        }

        if (characterEditorColorStruct != null) {
            characterEditBranch.setToneChannel(
                    characterDocumentInstance, characterEditorColorStruct, getToneIndex(characterEditorColorStruct),
                    axis, channel);
            return;
        }

        switch (keyName) {
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_THIN ->
                    characterEditBranch.setBuildFactor(
                            characterDocumentInstance, CharacterEditorSetting.CHARACTER_EDITOR_FIELD_THIN,
                            clampBuildFactor(value));
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_HEAVY ->
                    characterEditBranch.setBuildFactor(
                            characterDocumentInstance, CharacterEditorSetting.CHARACTER_EDITOR_FIELD_HEAVY,
                            clampBuildFactor(value));
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_DETAIL -> characterEditBranch.setDetail(
                    characterDocumentInstance,
                    getDetailNames()[axis],
                    CharacterViewUtility.clamp(
                            value,
                            CharacterEditorSetting.CHARACTER_EDITOR_DETAIL_MIN,
                            CharacterEditorSetting.CHARACTER_EDITOR_DETAIL_MAX));
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_BLINK -> characterEditorManager.setBlink(
                    CharacterViewUtility.round(channel));
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_WEIGHT -> characterEditorManager.setWeightRatio(
                    CharacterViewUtility.round(channel));
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_HEAD -> characterEditorManager.setHeadProportion(
                    axis,
                    CharacterViewUtility.round(CharacterViewUtility.clamp(
                            value,
                            MenuSetting.CREATOR_HEAD_PROPORTION_MIN,
                            MenuSetting.CREATOR_HEAD_PROPORTION_MAX)));
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_GIRTH ->
                    characterEditBranch.setGirth(
                            characterDocumentInstance,
                            resolveRig(characterDocumentInstance)
                                    .getBone(characterEditorManager.getSelectedBoneIndex())
                                    .getName(),
                            CharacterViewUtility.clamp(
                                    value, CharacterEditorSetting.CHARACTER_EDITOR_GIRTH_MIN,
                                    CharacterEditorSetting.CHARACTER_EDITOR_GIRTH_MAX));
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_ANCHOR_POSITION -> characterEditBranch.setAnchorComponent(
                    characterDocumentInstance, characterEditorManager.getSelectedAnchorIndex(),
                    CharacterEditorSetting.CHARACTER_EDITOR_FIELD_POSITION, axis, value, 0f);
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_ANCHOR_ROTATION -> characterEditBranch.setAnchorComponent(
                    characterDocumentInstance, characterEditorManager.getSelectedAnchorIndex(),
                    CharacterEditorSetting.CHARACTER_EDITOR_FIELD_ROTATION, axis, value, 0f);
            default -> characterEditBranch.setAnchorComponent(
                    characterDocumentInstance, characterEditorManager.getSelectedAnchorIndex(),
                    CharacterEditorSetting.CHARACTER_EDITOR_FIELD_SIZE, axis,
                    Math.max(CharacterEditorSetting.CHARACTER_EDITOR_ANCHOR_SIZE_MIN, value),
                    EntitySetting.DEFAULT_ENTITY_SIZE);
        }
    }

    float getStep(String key) {

        String keyName = CharacterViewUtility.getKeyName(key);

        if (CharacterViewUtility.findEditorColor(keyName) != null)
            return CharacterEditorSetting.CHARACTER_EDITOR_COLOR_STEP;

        return switch (keyName) {
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_THIN, CharacterEditorSetting.CHARACTER_EDITOR_KEY_HEAVY ->
                    CharacterEditorSetting.CHARACTER_EDITOR_BUILD_FACTOR_STEP;
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_WEIGHT ->
                    CharacterEditorSetting.CHARACTER_EDITOR_WEIGHT_STEP;
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_DETAIL ->
                    CharacterEditorSetting.CHARACTER_EDITOR_DETAIL_STEP;
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_BLINK ->
                    CharacterEditorSetting.CHARACTER_EDITOR_SHAPE_STEP;
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_HEAD -> CharacterEditorSetting.CHARACTER_EDITOR_HEAD_STEP;
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_GIRTH ->
                    CharacterEditorSetting.CHARACTER_EDITOR_GIRTH_STEP;
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_ANCHOR_POSITION ->
                    CharacterEditorSetting.CHARACTER_EDITOR_POSITION_STEP;
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_ANCHOR_ROTATION ->
                    CharacterEditorSetting.CHARACTER_EDITOR_ROTATION_STEP;
            default -> CharacterEditorSetting.CHARACTER_EDITOR_SIZE_STEP;
        };
    }

    private float clampBuildFactor(float value) {
        return CharacterViewUtility.clamp(
                value,
                CharacterEditorSetting.CHARACTER_EDITOR_BUILD_FACTOR_MIN,
                CharacterEditorSetting.CHARACTER_EDITOR_BUILD_FACTOR_MAX);
    }

    private float getBuildFactor(String factorField) {

        ArpgObjectStruct build = CharacterViewUtility.findObject(
                getAppearanceArpg(),
                CharacterEditorSetting.CHARACTER_EDITOR_FIELD_BUILD);

        return build != null
                ? ArpgUtility.getFloat(build, factorField, EntitySetting.DEFAULT_BUILD_FACTOR)
                : EntitySetting.DEFAULT_BUILD_FACTOR;
    }

    private float getDetail(String detailName) {

        ArpgObjectStruct detail = CharacterViewUtility.findObject(
                CharacterViewUtility.findObject(
                        getAppearanceArpg(), CharacterEditorSetting.CHARACTER_EDITOR_FIELD_DETAILS),
                detailName);

        return detail != null
                ? ArpgUtility.getFloat(detail, CharacterEditorSetting.CHARACTER_EDITOR_FIELD_DEFAULT, 0f)
                : 0f;
    }

    String[] getColorNames() {
        return getBlockNames(CharacterEditorSetting.CHARACTER_EDITOR_FIELD_COLORS);
    }

    String[] getDetailNames() {
        return getBlockNames(CharacterEditorSetting.CHARACTER_EDITOR_FIELD_DETAILS);
    }

    String getColorLabel(String colorName) {
        return getBlockLabel(CharacterEditorSetting.CHARACTER_EDITOR_FIELD_COLORS, colorName);
    }

    String getDetailLabel(String detailName) {
        return getBlockLabel(CharacterEditorSetting.CHARACTER_EDITOR_FIELD_DETAILS, detailName);
    }

    boolean isLayerAmount(String detailName) {

        ArpgObjectStruct appearance = getAppearanceArpg();

        if (appearance == null
                || !ArpgUtility.hasArray(appearance, CharacterEditorSetting.CHARACTER_EDITOR_FIELD_LAYERS))
            return false;

        ArpgArrayStruct layers = appearance.getAsArray(CharacterEditorSetting.CHARACTER_EDITOR_FIELD_LAYERS);

        for (int i = 0; i < layers.size(); i++)
            if (detailName.equals(ArpgUtility.getString(
                    layers.get(i).getAsObject(), CharacterEditorSetting.CHARACTER_EDITOR_FIELD_LAYER_DETAIL, "")))
                return true;

        return false;
    }

    private String[] getBlockNames(String blockField) {

        ArpgObjectStruct block = CharacterViewUtility.findObject(getAppearanceArpg(), blockField);

        return block != null ? block.keySet().toArray(new String[0]) : new String[0];
    }

    private String getBlockLabel(String blockField, String name) {

        ArpgObjectStruct entry = CharacterViewUtility.findObject(
                CharacterViewUtility.findObject(getAppearanceArpg(), blockField), name);

        return entry != null
                ? ArpgUtility.getString(entry, CharacterEditorSetting.CHARACTER_EDITOR_FIELD_LABEL, name)
                : name;
    }

    private float getGirth(CharacterDocumentInstance characterDocumentInstance) {

        ArpgObjectStruct bones = CharacterViewUtility.findObject(
                CharacterViewUtility.findObject(
                        getAppearanceArpg(), CharacterEditorSetting.CHARACTER_EDITOR_FIELD_BUILD),
                CharacterEditorSetting.CHARACTER_EDITOR_FIELD_BONES);
        String boneName =
                resolveRig(characterDocumentInstance).getBone(characterEditorManager.getSelectedBoneIndex()).getName();

        return bones != null ? ArpgUtility.getFloat(bones, boneName, 0f) : 0f;
    }

    private float getAxis(Vector3 vector, int axis) {
        return axis == 0 ? vector.x : axis == 1 ? vector.y : vector.z;
    }

    // Choices \\

    void cycle(CharacterDocumentInstance characterDocumentInstance, String key, int direction) {

        if (isGroomKey(key)) {
            characterGroomBranch.cycle(direction);
            return;
        }

        if (isMeshKey(key)) {
            characterMeshPropertyBranch.cycle(key, direction);
            return;
        }

        if (isRigKey(key)) {
            characterRigPropertyBranch.cycle(key, direction);
            return;
        }

        if (isSliderKey(key)) {
            characterSliderBranch.cycle(key);
            return;
        }

        String keyName = CharacterViewUtility.getKeyName(key);
        CharacterEditorColorStruct characterEditorColorStruct = CharacterViewUtility.findEditorColor(keyName);

        if (characterEditorColorStruct != null && keyName.equals(characterEditorColorStruct.getToneKey())) {
            cycleTone(characterEditorColorStruct, direction);
            return;
        }

        switch (keyName) {
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_POSE -> characterEditorManager.stepPose(direction);
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_SIDE -> characterEditorManager.setSide(
                    characterEditorManager.getRegion(),
                    CharacterEditorSide.VALUES[Math.floorMod(
                            characterEditorManager.getSide(characterEditorManager.getRegion()).ordinal() + direction,
                            CharacterEditorSide.VALUES.length)]);
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_GENDER ->
                    cycleGender(characterDocumentInstance, direction);
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_PLAYABLE -> togglePlayable(characterDocumentInstance);
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_OFFERED -> toggleOffered(characterDocumentInstance, key);
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_OVERLAY_STYLE ->
                    cycleOverlayStyle(
                            characterDocumentInstance,
                            CharacterViewUtility.getKeyArgument(key),
                            direction);
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_FEATURE ->
                    cycleFeature(
                            characterDocumentInstance,
                            ArpgUtility.toEnum(CharacterViewUtility.getKeyArgument(key), FeatureSlot.class), direction);
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_FEATURE_VARIANT ->
                    cycleFeatureVariant(
                            characterDocumentInstance,
                            ArpgUtility.toEnum(CharacterViewUtility.getKeyArgument(key), FeatureSlot.class), direction);
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_GEAR -> characterEditorManager.stepGear(
                    CharacterViewUtility.getKeyArgument(key), direction);
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_ANCHOR_BOX ->
                    cycleAnchorBox(characterDocumentInstance, direction);
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_ANCHOR_BONE ->
                    cycleAnchorBone(characterDocumentInstance, direction);
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_ANCHOR_HOLD -> toggleAnchorHold(characterDocumentInstance);
            default -> {
            }
        }
    }

    private String getChoiceText(CharacterDocumentInstance characterDocumentInstance, String key) {

        String keyName = CharacterViewUtility.getKeyName(key);
        CharacterEditorColorStruct characterEditorColorStruct = CharacterViewUtility.findEditorColor(keyName);

        if (characterEditorColorStruct != null && keyName.equals(characterEditorColorStruct.getToneKey()))
            return getToneText(characterEditorColorStruct);

        ArpgObjectStruct anchor = getSelectedAnchor();

        return switch (keyName) {
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_POSE -> characterEditorManager.getPoseLabel();
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_SIDE -> characterEditorManager
                    .getSide(characterEditorManager.getRegion())
                    .getLabel();
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_GENDER -> genderManager
                    .getGenderHandleFromGenderID(characterEditorManager.getPreviewGenderID())
                    .getDisplayName();
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_PLAYABLE -> toSwitchText(
                    characterDocumentInstance.hasPreview() && characterDocumentInstance.getPreviewData().isPlayable());
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_OFFERED ->
                    toSwitchText(isOffered(characterDocumentInstance, key));
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_FEATURE ->
                    getFeatureText(CharacterViewUtility.getKeyArgument(key));
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_FEATURE_VARIANT ->
                    getFeatureVariantText(
                            characterDocumentInstance,
                            ArpgUtility.toEnum(CharacterViewUtility.getKeyArgument(key), FeatureSlot.class));
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_OVERLAY_STYLE ->
                    getOverlayStyleText(
                            characterDocumentInstance,
                            CharacterViewUtility.getKeyArgument(key));
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_GEAR ->
                    getGearText(CharacterViewUtility.getKeyArgument(key));
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_ANCHOR_BOX -> anchor != null
                    ? getAnchorBoxName(characterEditorManager.getSelectedAnchorIndex())
                    : "";
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_ANCHOR_BONE -> anchor != null
                    ? ArpgUtility.getString(anchor, CharacterEditorSetting.CHARACTER_EDITOR_FIELD_BONE, "")
                    : "";
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_ANCHOR_HOLD -> isAnchorHeld(anchor)
                    ? CharacterEditorSetting.CHARACTER_VIEW_YES
                    : CharacterEditorSetting.CHARACTER_VIEW_NO;
            default -> "";
        };
    }

    private String getGearText(String boxName) {

        ItemDefinitionHandle itemDefinitionHandle = characterEditorManager.getPreviewGear(boxName);

        return itemDefinitionHandle != null ? itemDefinitionHandle.getDisplayName()
                : CharacterEditorSetting.CHARACTER_VIEW_NONE;
    }

    // Creator \\

    static String toOfferedKey(AppearanceOptionKind kind, int index) {
        return CharacterViewUtility.toKey(
                CharacterEditorSetting.CHARACTER_EDITOR_KEY_OFFERED,
                kind.name() + CharacterEditorSetting.CHARACTER_EDITOR_OFFERED_SEPARATOR + index);
    }

    private boolean isOffered(CharacterDocumentInstance characterDocumentInstance, String key) {

        if (!characterDocumentInstance.hasPreview() || !characterDocumentInstance.getPreviewData().hasAppearance())
            return false;

        String[] parts = CharacterViewUtility.getKeyArgument(key)
                .split(CharacterEditorSetting.CHARACTER_EDITOR_OFFERED_SEPARATOR);

        return characterDocumentInstance.getPreviewData().getAppearanceData().isOffered(
                ArpgUtility.toEnum(parts[0], AppearanceOptionKind.class), Integer.parseInt(parts[1]));
    }

    private void toggleOffered(CharacterDocumentInstance characterDocumentInstance, String key) {

        if (getAppearanceArpg() == null)
            return;

        String[] parts = CharacterViewUtility.getKeyArgument(key)
                .split(CharacterEditorSetting.CHARACTER_EDITOR_OFFERED_SEPARATOR);
        AppearanceOptionKind kind = ArpgUtility.toEnum(parts[0], AppearanceOptionKind.class);

        characterEditBranch.setOffered(
                characterDocumentInstance,
                kind.getFlagBlock(),
                characterDocumentInstance.getPreviewData().getAppearanceData()
                        .getMemberName(kind, Integer.parseInt(parts[1])),
                !isOffered(characterDocumentInstance, key));
    }

    private void togglePlayable(CharacterDocumentInstance characterDocumentInstance) {
        if (characterDocumentInstance.hasPreview())
            characterEditBranch.setPlayable(
                    characterDocumentInstance, !characterDocumentInstance.getPreviewData().isPlayable());
    }

    private String toSwitchText(boolean on) {
        return on
                ? CharacterEditorSetting.CHARACTER_EDITOR_SWITCH_ON
                : CharacterEditorSetting.CHARACTER_EDITOR_SWITCH_OFF;
    }

    // Genders \\

    private void cycleGender(CharacterDocumentInstance characterDocumentInstance, int direction) {

        int count =
                characterDocumentInstance.hasPreview()
                        ? characterDocumentInstance.getPreviewData().getGenderCount()
                        : 0;

        if (count > 0)
            characterEditorManager.setGenderIndex(Math.floorMod(characterEditorManager.getGenderIndex() + direction,
                    count));
    }

    // Tones \\

    private void cycleTone(CharacterEditorColorStruct characterEditorColorStruct, int direction) {

        ArpgArrayStruct palette = getPaletteArpg(characterEditorColorStruct);
        int count = palette != null ? palette.size() : 0;
        int next = Math.floorMod(getToneIndex(characterEditorColorStruct) + 1 + direction, count + 1) - 1;

        characterEditorManager.setToneIndex(characterEditorColorStruct.getField(), next);
    }

    private String getToneText(CharacterEditorColorStruct characterEditorColorStruct) {

        int toneIndex = characterEditorManager.getToneIndex(characterEditorColorStruct.getField());

        if (toneIndex == EngineSetting.INDEX_NOT_FOUND)
            return CharacterEditorSetting.CHARACTER_EDITOR_TONE_DEFAULT;

        return (toneIndex + 1) + CharacterEditorSetting.CHARACTER_VIEW_COUNT_SEPARATOR
                + getPaletteArpg(characterEditorColorStruct).size();
    }

    private ArpgArrayStruct getPaletteArpg(CharacterEditorColorStruct characterEditorColorStruct) {

        ArpgObjectStruct palettes = CharacterViewUtility.findObject(
                getAppearanceArpg(),
                CharacterEditorSetting.CHARACTER_EDITOR_FIELD_PALETTES);

        return palettes != null && ArpgUtility.hasArray(palettes, characterEditorColorStruct.getField())
                ? palettes.getAsArray(characterEditorColorStruct.getField())
                : null;
    }

    private ArpgArrayStruct getToneArpg(CharacterEditorColorStruct characterEditorColorStruct) {
        return getPaletteArpg(characterEditorColorStruct).get(getToneIndex(characterEditorColorStruct)).getAsArray();
    }

    private int getToneIndex(CharacterEditorColorStruct characterEditorColorStruct) {
        return characterEditorManager.getToneIndex(characterEditorColorStruct.getField());
    }

    private void addTone(
            CharacterDocumentInstance characterDocumentInstance,
            CharacterEditorColorStruct characterEditorColorStruct) {

        if (getAppearanceArpg() == null)
            return;

        String colorKey = getToneIndex(characterEditorColorStruct) == EngineSetting.INDEX_NOT_FOUND
                ? characterEditorColorStruct.getColorKey()
                : characterEditorColorStruct.getToneColorKey();

        characterEditBranch.addTone(
                characterDocumentInstance, characterEditorColorStruct,
                getNumber(
                        characterDocumentInstance, CharacterViewUtility.toKey(colorKey, EngineSetting.RGBA_RED_OFFSET)),
                getNumber(
                        characterDocumentInstance,
                        CharacterViewUtility.toKey(colorKey, EngineSetting.RGBA_GREEN_OFFSET)),
                getNumber(
                        characterDocumentInstance,
                        CharacterViewUtility.toKey(colorKey, EngineSetting.RGBA_BLUE_OFFSET)));
        characterEditorManager.setToneIndex(
                characterEditorColorStruct.getField(), getPaletteArpg(characterEditorColorStruct).size() - 1);
    }

    private void removeTone(
            CharacterDocumentInstance characterDocumentInstance,
            CharacterEditorColorStruct characterEditorColorStruct) {

        int toneIndex = characterEditorManager.getToneIndex(characterEditorColorStruct.getField());

        if (toneIndex == EngineSetting.INDEX_NOT_FOUND)
            return;

        characterEditBranch.removeTone(characterDocumentInstance, characterEditorColorStruct, toneIndex);

        ArpgArrayStruct palette = getPaletteArpg(characterEditorColorStruct);
        int remaining = palette != null ? palette.size() : 0;

        characterEditorManager.setToneIndex(characterEditorColorStruct.getField(), Math.min(toneIndex, remaining - 1));
    }

    // Features \\

    private ObjectArrayList<String> getFeatureOptions(FeatureSlot featureSlot) {

        ObjectArrayList<String> options = new ObjectArrayList<>();
        AppearanceData appearanceData = resolveAppearanceData();
        ObjectArrayList<FeatureHandle> features = featureManager.getFeatureHandlesForSlot(featureSlot);

        for (int i = 0; i < features.size(); i++)
            if (appearanceData == null || appearanceData.isCompatible(features.get(i)))
                options.add(features.get(i).getFeatureName());

        options.sort(String.CASE_INSENSITIVE_ORDER);

        if (isWorn(findFeatureName(getAppearanceArpg(), featureSlot)))
            options.add(0, EntitySetting.APPEARANCE_FEATURE_NONE);

        options.add(0, null);

        return options;
    }

    private void cycleFeature(
            CharacterDocumentInstance characterDocumentInstance,
            FeatureSlot featureSlot,
            int direction) {

        ObjectArrayList<String> options = getFeatureOptions(featureSlot);

        if (getAppearanceArpg() == null || options.isEmpty())
            return;

        int current = options.indexOf(getGenderFeatureName(featureSlot));
        int next = Math.floorMod(current + direction, options.size());

        characterEditBranch.setFeature(
                characterDocumentInstance, getPreviewGenderName(), featureSlot, options.get(next));
    }

    private String getGenderFeatureName(FeatureSlot featureSlot) {
        return findFeatureName(
                CharacterViewUtility.findObject(
                        CharacterViewUtility.findObject(
                                characterEditorManager.getTemplateArpg(),
                                CharacterEditorSetting.CHARACTER_EDITOR_FIELD_GENDERS),
                        getPreviewGenderName()),
                featureSlot);
    }

    private String findFeatureName(ArpgObjectStruct owner, FeatureSlot featureSlot) {

        ArpgObjectStruct features = CharacterViewUtility.findObject(
                owner,
                CharacterEditorSetting.CHARACTER_EDITOR_FIELD_FEATURES);
        String slotKey = ArpgUtility.toEnumName(featureSlot);

        return features != null && ArpgUtility.hasString(features, slotKey)
                ? features.get(slotKey).getAsString()
                : null;
    }

    // Feature Variants \\

    boolean hasFeatureVariants(CharacterDocumentInstance characterDocumentInstance, FeatureSlot featureSlot) {

        FeatureHandle featureHandle = resolveStartingFeature(characterDocumentInstance, featureSlot);

        return featureHandle != null && featureHandle.hasVariants();
    }

    private void cycleFeatureVariant(
            CharacterDocumentInstance characterDocumentInstance,
            FeatureSlot featureSlot,
            int direction) {

        FeatureHandle featureHandle = resolveStartingFeature(characterDocumentInstance, featureSlot);

        if (featureHandle == null || !featureHandle.hasVariants())
            return;

        SkinnedVariantStruct skinnedVariantStruct = featureHandle.getVariants();
        String variantName = getGenderVariantName(featureSlot);
        int current = variantName != null ? skinnedVariantStruct.find(variantName) : EngineSetting.INDEX_NOT_FOUND;
        int next = Math.floorMod(current + 1 + direction, skinnedVariantStruct.getCount() + 1) - 1;

        characterEditBranch.setFeatureVariant(
                characterDocumentInstance, getPreviewGenderName(), featureSlot,
                next == EngineSetting.INDEX_NOT_FOUND ? null : skinnedVariantStruct.getName(next));
    }

    private String getFeatureVariantText(CharacterDocumentInstance characterDocumentInstance, FeatureSlot featureSlot) {

        FeatureHandle featureHandle = resolveStartingFeature(characterDocumentInstance, featureSlot);

        if (featureHandle == null || !featureHandle.hasVariants())
            return CharacterEditorSetting.CHARACTER_VIEW_NONE;

        String variantName = getGenderVariantName(featureSlot);
        SkinnedVariantStruct skinnedVariantStruct = featureHandle.getVariants();

        return variantName != null
                ? variantName
                : skinnedVariantStruct.getName(skinnedVariantStruct.getDefault())
                        + CharacterEditorSetting.CHARACTER_EDITOR_VARIANT_DEFAULT_SUFFIX;
    }

    private FeatureHandle resolveStartingFeature(
            CharacterDocumentInstance characterDocumentInstance,
            FeatureSlot featureSlot) {
        return characterDocumentInstance.hasPreview() && characterDocumentInstance.getPreviewData().hasAppearance()
                ? characterDocumentInstance.getPreviewData().getAppearanceData()
                        .getStartingFeature(characterEditorManager.getPreviewGenderID(), featureSlot)
                : null;
    }

    private String getGenderVariantName(FeatureSlot featureSlot) {

        ArpgObjectStruct variants = CharacterViewUtility.findObject(
                CharacterViewUtility.findObject(
                        CharacterViewUtility.findObject(
                                characterEditorManager.getTemplateArpg(),
                                CharacterEditorSetting.CHARACTER_EDITOR_FIELD_GENDERS),
                        getPreviewGenderName()),
                CharacterEditorSetting.CHARACTER_EDITOR_FIELD_FEATURE_VARIANTS);
        String slotKey = ArpgUtility.toEnumName(featureSlot);

        return variants != null && ArpgUtility.hasString(variants, slotKey)
                ? variants.get(slotKey).getAsString()
                : null;
    }

    // Overlay Styles \\

    private void cycleOverlayStyle(
            CharacterDocumentInstance characterDocumentInstance,
            String layerName,
            int direction) {

        SkinnedOverlayStruct skinnedOverlayStruct = resolveOverlay(characterDocumentInstance, layerName);

        if (skinnedOverlayStruct == null)
            return;

        int styleIndex =
                Math.floorMod(skinnedOverlayStruct.getDefaultStyle() + direction, skinnedOverlayStruct.getStyleCount());

        characterEditBranch.setOverlayDefault(
                characterDocumentInstance, getPreviewGenderName(), layerName,
                skinnedOverlayStruct.getStyleName(styleIndex));
    }

    private String getOverlayStyleText(CharacterDocumentInstance characterDocumentInstance, String layerName) {

        SkinnedOverlayStruct skinnedOverlayStruct = resolveOverlay(characterDocumentInstance, layerName);

        return skinnedOverlayStruct != null
                ? skinnedOverlayStruct.getStyleName(skinnedOverlayStruct.getDefaultStyle())
                : "";
    }

    private SkinnedOverlayStruct resolveOverlay(CharacterDocumentInstance characterDocumentInstance, String layerName) {

        if (!characterDocumentInstance.hasPreview() || !characterDocumentInstance.getPreviewData().hasAppearance())
            return null;

        int layerIndex = characterDocumentInstance.getPreviewData().getAppearanceData().findLayer(layerName);

        return layerIndex != EngineSetting.INDEX_NOT_FOUND
                ? characterDocumentInstance.getPreviewData().getGender(characterEditorManager.getPreviewGenderID())
                        .getOverlay(layerIndex)
                : null;
    }

    String getPreviewGenderName() {
        return genderManager.getGenderHandleFromGenderID(characterEditorManager.getPreviewGenderID()).getGenderName();
    }

    private String getFeatureText(String slotKey) {

        FeatureSlot featureSlot = ArpgUtility.toEnum(slotKey, FeatureSlot.class);
        String featureName = getGenderFeatureName(featureSlot);
        String defaultName = findFeatureName(getAppearanceArpg(), featureSlot);

        if (featureName == null && isWorn(defaultName))
            return defaultName + CharacterEditorSetting.CHARACTER_EDITOR_FEATURE_DEFAULT_SUFFIX;

        return isWorn(featureName) ? featureName : CharacterEditorSetting.CHARACTER_VIEW_NONE;
    }

    private boolean isWorn(String featureName) {
        return featureName != null && !featureName.equals(EntitySetting.APPEARANCE_FEATURE_NONE);
    }

    // Anchors \\

    private void cycleAnchorBox(CharacterDocumentInstance characterDocumentInstance, int direction) {

        ArpgArrayStruct boxesArpg = getBoxesArpg();
        int anchorIndex = characterEditorManager.getSelectedAnchorIndex();

        if (getSelectedAnchor() == null)
            return;

        int boxIndex = Math.floorMod(
                CharacterViewUtility.findAnchorBox(boxesArpg, anchorIndex) + direction, boxesArpg.size());

        characterEditBranch.moveAnchor(characterDocumentInstance, anchorIndex, boxIndex);
        selectLastAnchor(boxIndex);
    }

    private void cycleAnchorBone(CharacterDocumentInstance characterDocumentInstance, int direction) {

        ArpgObjectStruct anchor = getSelectedAnchor();
        RigHandle rigHandle = resolveRig(characterDocumentInstance);

        if (anchor == null || rigHandle == null)
            return;

        String boneName = ArpgUtility.getString(anchor, CharacterEditorSetting.CHARACTER_EDITOR_FIELD_BONE, "");
        int current = rigHandle.hasBone(boneName) ? rigHandle.getBoneIndex(boneName) : 0;
        int next = Math.floorMod(current + direction, rigHandle.getBoneCount());

        characterEditBranch.setAnchorBone(
                characterDocumentInstance,
                characterEditorManager.getSelectedAnchorIndex(),
                rigHandle.getBone(next).getName());
    }

    private void toggleAnchorHold(CharacterDocumentInstance characterDocumentInstance) {

        ArpgObjectStruct anchor = getSelectedAnchor();

        if (anchor != null)
            characterEditBranch.setAnchorHold(
                    characterDocumentInstance,
                    characterEditorManager.getSelectedAnchorIndex(),
                    !isAnchorHeld(anchor));
    }

    private boolean isAnchorHeld(ArpgObjectStruct anchor) {
        return anchor != null
                && ArpgUtility.getBoolean(anchor, CharacterEditorSetting.CHARACTER_EDITOR_FIELD_HOLD, false);
    }

    private void addAnchor(CharacterDocumentInstance characterDocumentInstance) {

        RigHandle rigHandle = resolveRig(characterDocumentInstance);
        ArpgArrayStruct boxesArpg = getBoxesArpg();

        if (rigHandle == null || boxesArpg == null || boxesArpg.isEmpty())
            return;

        int boxIndex = resolveAnchorBox(boxesArpg);
        int boneIndex = characterEditorManager.getSelectedBoneIndex();
        Matrix4 joint = rigHandle.getBindWorldMatrix(boneIndex);
        float size = CharacterEditorSetting.CHARACTER_EDITOR_ANCHOR_SIZE_DEFAULT;
        ArpgObjectStruct anchor = new ArpgObjectStruct();

        anchor.addProperty(CharacterEditorSetting.CHARACTER_EDITOR_FIELD_BONE, rigHandle.getBone(boneIndex).getName());
        anchor.add(CharacterEditorSetting.CHARACTER_EDITOR_FIELD_POSITION,
                CharacterViewUtility.toArray(joint.getM03(), joint.getM13(), joint.getM23()));
        anchor.add(CharacterEditorSetting.CHARACTER_EDITOR_FIELD_ROTATION, CharacterViewUtility.toArray(0f, 0f, 0f));

        if (ArpgUtility.getBoolean(
                boxesArpg.get(boxIndex).getAsObject(), CharacterEditorSetting.CHARACTER_EDITOR_FIELD_HAND, false))
            anchor.addProperty(CharacterEditorSetting.CHARACTER_EDITOR_FIELD_HOLD, true);
        else
            anchor.add(
                    CharacterEditorSetting.CHARACTER_EDITOR_FIELD_SIZE, CharacterViewUtility.toArray(size, size, size));

        characterEditBranch.addAnchor(characterDocumentInstance, boxIndex, anchor);
        selectLastAnchor(boxIndex);
    }

    private int resolveAnchorBox(ArpgArrayStruct boxesArpg) {

        if (getSelectedAnchor() != null)
            return CharacterViewUtility.findAnchorBox(boxesArpg, characterEditorManager.getSelectedAnchorIndex());

        for (int i = 0; i < boxesArpg.size(); i++)
            if (CharacterViewUtility.countBoxAnchors(boxesArpg, i) == 0)
                return i;

        return 0;
    }

    private void selectLastAnchor(int boxIndex) {

        ArpgArrayStruct boxesArpg = getBoxesArpg();

        characterEditorManager.selectAnchor(CharacterViewUtility.countAnchorsBefore(boxesArpg, boxIndex)
                + CharacterViewUtility.countBoxAnchors(boxesArpg, boxIndex) - 1);
    }

    private void duplicateAnchor(CharacterDocumentInstance characterDocumentInstance) {

        ArpgObjectStruct anchor = getSelectedAnchor();

        if (anchor == null)
            return;

        int boxIndex = CharacterViewUtility.findAnchorBox(
                getBoxesArpg(), characterEditorManager.getSelectedAnchorIndex());

        characterEditBranch.addAnchor(characterDocumentInstance, boxIndex, anchor.deepCopy());
        selectLastAnchor(boxIndex);
    }

    private void removeAnchor(CharacterDocumentInstance characterDocumentInstance) {

        int anchorIndex = characterEditorManager.getSelectedAnchorIndex();

        if (getSelectedAnchor() == null)
            return;

        characterEditBranch.removeAnchor(characterDocumentInstance, anchorIndex);
        characterEditorManager.selectAnchor(Math.min(anchorIndex, getAnchorCount() - 1));
    }

    // Actions \\

    void act(CharacterDocumentInstance characterDocumentInstance, String key) {

        if (isGroomKey(key)) {
            characterGroomBranch.act(key);
            return;
        }

        if (isMeshKey(key)) {
            characterMeshPropertyBranch.act(key);
            return;
        }

        if (isRigKey(key)) {
            characterRigPropertyBranch.act(key);
            return;
        }

        if (isPaintKey(key)) {
            characterPaintPropertyBranch.act(key);
            return;
        }

        if (isUVKey(key)) {
            characterUVBranch.act(key);
            return;
        }

        if (isSliderKey(key)) {
            characterSliderBranch.act(key);
            return;
        }

        String keyName = CharacterViewUtility.getKeyName(key);
        CharacterEditorColorStruct characterEditorColorStruct = CharacterViewUtility.findEditorColor(keyName);

        if (characterEditorColorStruct != null && keyName.equals(characterEditorColorStruct.getAddToneKey())) {
            addTone(characterDocumentInstance, characterEditorColorStruct);
            return;
        }

        if (characterEditorColorStruct != null && keyName.equals(characterEditorColorStruct.getRemoveToneKey())) {
            removeTone(characterDocumentInstance, characterEditorColorStruct);
            return;
        }

        switch (keyName) {
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_ADD_ANCHOR -> addAnchor(characterDocumentInstance);
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_DUPLICATE_ANCHOR ->
                    duplicateAnchor(characterDocumentInstance);
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_REMOVE_ANCHOR -> removeAnchor(characterDocumentInstance);
            default -> {
            }
        }
    }

    // Race \\

    ArpgObjectStruct getAppearanceArpg() {
        return CharacterViewUtility.findObject(
                characterEditorManager.getTemplateArpg(),
                CharacterEditorSetting.CHARACTER_EDITOR_FIELD_APPEARANCE);
    }

    ArpgArrayStruct getBoxesArpg() {

        ArpgObjectStruct race = characterEditorManager.getTemplateArpg();

        return race != null && ArpgUtility.hasArray(race, CharacterEditorSetting.CHARACTER_EDITOR_FIELD_EQUIPMENT)
                ? race.getAsArray(CharacterEditorSetting.CHARACTER_EDITOR_FIELD_EQUIPMENT)
                : null;
    }

    int getAnchorCount() {
        return CharacterViewUtility.countAnchors(getBoxesArpg());
    }

    ArpgObjectStruct getSelectedAnchor() {

        int anchorIndex = characterEditorManager.getSelectedAnchorIndex();

        return anchorIndex >= 0 && anchorIndex < getAnchorCount()
                ? CharacterViewUtility.findAnchor(getBoxesArpg(), anchorIndex)
                : null;
    }

    String getAnchorBoxName(int anchorIndex) {

        ArpgArrayStruct boxesArpg = getBoxesArpg();
        int boxIndex = CharacterViewUtility.findAnchorBox(boxesArpg, anchorIndex);

        return boxIndex != EngineSetting.INDEX_NOT_FOUND
                ? ArpgUtility.getString(boxesArpg.get(boxIndex).getAsObject(),
                        CharacterEditorSetting.CHARACTER_EDITOR_FIELD_BOX_NAME, "")
                : "";
    }

    // Preview \\

    RigHandle resolveRig(CharacterDocumentInstance characterDocumentInstance) {
        return characterDocumentInstance.hasPreview()
                ? characterDocumentInstance.getPreviewData().getRigHandle()
                : null;
    }

    private AppearanceData resolveAppearanceData() {

        CharacterDocumentInstance characterDocumentInstance = characterEditorManager.getActiveDocument();

        if (characterDocumentInstance == null || !characterDocumentInstance.hasPreview())
            return null;

        RaceData raceData = characterDocumentInstance.getPreviewData();

        return raceData.hasAppearance() ? raceData.getAppearanceData() : null;
    }
}
