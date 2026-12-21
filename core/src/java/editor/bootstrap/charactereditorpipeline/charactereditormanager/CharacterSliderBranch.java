package editor.bootstrap.charactereditorpipeline.charactereditormanager;

import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.entitypipeline.appearance.AppearanceData;
import application.bootstrap.entitypipeline.appearance.AppearanceDriveStruct;
import application.bootstrap.entitypipeline.appearance.AppearanceShapeStruct;
import application.bootstrap.entitypipeline.util.BoneControlCurveUtility;
import editor.bootstrap.charactereditorpipeline.CharacterEditorSetting;
import editor.bootstrap.charactereditorpipeline.characterdocument.CharacterDocumentInstance;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterViewRowStruct;
import editor.bootstrap.charactereditorpipeline.util.CharacterViewUtility;
import editor.bootstrap.propertiespipeline.util.LabelUtility;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class CharacterSliderBranch extends BranchPackage {

    /*
     * The one place every slider of the Appearance rows is listed, read,
     * stepped, typed, cycled, picked or acted on, by the key its row carries.
     * Every slider the creator offers — each bone slider the rig's bones
     * offer, each control of the rig and each shape key — is listed under
     * its group in the order the race first lists each, with the value the
     * game starts the previewed gender at, that gender's Min and Max beneath
     * it (widening the slider's own range when they pass it) and whether the
     * player is offered it. A bone slider can be picked for the next
     * control, made with Add Control. Under each control come the bone
     * sliders it drives, each with an adjust slider showing where the bone
     * stands now and, dragged, setting a key of its curve where the control
     * stands, its Increase flag and the bone slider's own Min and Max, the
     * same values as its own rows. A control pushes from zero, so a key
     * cannot be set while the control stands there.
     */

    // Internal
    private CharacterEditorManager characterEditorManager;
    private CharacterEditBranch characterEditBranch;
    private CharacterControlBranch characterControlBranch;
    private CharacterPropertyBranch characterPropertyBranch;

    // Scratch
    private float[] curveScratch;

    // Internal \\

    @Override
    protected void create() {
        this.curveScratch = new float[EntitySetting.BONE_CONTROL_CURVE_SCRATCH_FLOATS];
    }

    @Override
    protected void get() {

        this.characterEditorManager = get(CharacterEditorManager.class);
        this.characterEditBranch = get(CharacterEditBranch.class);
        this.characterControlBranch = get(CharacterControlBranch.class);
        this.characterPropertyBranch = get(CharacterPropertyBranch.class);
    }

    // Keys \\

    boolean handles(String keyName) {
        return switch (keyName) {
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_SHAPE,
                    CharacterEditorSetting.CHARACTER_EDITOR_KEY_SHAPE_MIN,
                    CharacterEditorSetting.CHARACTER_EDITOR_KEY_SHAPE_MAX,
                    CharacterEditorSetting.CHARACTER_EDITOR_KEY_SHAPE_PLAYER,
                    CharacterEditorSetting.CHARACTER_EDITOR_KEY_SHAPE_PICK,
                    CharacterEditorSetting.CHARACTER_EDITOR_KEY_DRIVE_ADJUST,
                    CharacterEditorSetting.CHARACTER_EDITOR_KEY_DRIVE_INCREASE,
                    CharacterEditorSetting.CHARACTER_EDITOR_KEY_CONTROL_ADD,
                    CharacterEditorSetting.CHARACTER_EDITOR_KEY_CONTROL_REMOVE -> true;
            default -> false;
        };
    }

    // Rows \\

    void buildRows(CharacterDocumentInstance characterDocumentInstance, ObjectArrayList<CharacterViewRowStruct> rows) {

        AppearanceData appearanceData = resolveAppearanceData();

        if (appearanceData == null)
            return;

        boolean anyBoneSlider = false;

        for (int i = 0; i < appearanceData.getShapeCount(); i++) {

            String groupName = appearanceData.getShape(i).getGroupName();

            anyBoneSlider |= appearanceData.getShape(i).hasBoneTargets();

            if (isGroupListedBefore(appearanceData, groupName, i))
                continue;

            rows.add(CharacterViewRowStruct.header(LabelUtility.toWords(groupName)));

            for (int j = i; j < appearanceData.getShapeCount(); j++)
                if (appearanceData.getShape(j).getGroupName().equals(groupName))
                    addSlider(appearanceData, rows, j);
        }

        if (anyBoneSlider)
            rows.add(CharacterViewRowStruct.action(
                    CharacterEditorSetting.CHARACTER_EDITOR_KEY_CONTROL_ADD,
                    CharacterEditorSetting.CHARACTER_EDITOR_LABEL_CONTROL_ADD));
    }

    private boolean isGroupListedBefore(AppearanceData appearanceData, String groupName, int shapeIndex) {

        for (int i = 0; i < shapeIndex; i++)
            if (appearanceData.getShape(i).getGroupName().equals(groupName))
                return true;

        return false;
    }

    private void addSlider(
            AppearanceData appearanceData,
            ObjectArrayList<CharacterViewRowStruct> rows,
            int shapeIndex) {

        AppearanceShapeStruct appearanceShapeStruct = appearanceData.getShape(shapeIndex);
        String key = CharacterViewUtility.toKey(CharacterEditorSetting.CHARACTER_EDITOR_KEY_SHAPE, shapeIndex);
        short genderID = characterEditorManager.getPreviewGenderID();

        rows.add(CharacterViewRowStruct.ranged(
                key,
                toLabel(appearanceShapeStruct),
                getValueText(key),
                getNumber(key),
                appearanceData.getShapeMin(genderID, shapeIndex),
                appearanceData.getShapeMax(genderID, shapeIndex),
                getStep(key)));
        addRange(rows, shapeIndex);
        rows.add(CharacterViewRowStruct.choice(
                CharacterViewUtility.toKey(CharacterEditorSetting.CHARACTER_EDITOR_KEY_SHAPE_PLAYER, shapeIndex),
                CharacterEditorSetting.CHARACTER_EDITOR_LABEL_SHAPE_PLAYER,
                toSwitchText(appearanceShapeStruct.isShownToPlayer())));

        if (appearanceShapeStruct.hasBoneTargets())
            rows.add(CharacterViewRowStruct.item(
                    CharacterViewUtility.toKey(CharacterEditorSetting.CHARACTER_EDITOR_KEY_SHAPE_PICK, shapeIndex),
                    CharacterEditorSetting.CHARACTER_EDITOR_LABEL_SHAPE_PICK,
                    characterControlBranch.isPicked(appearanceShapeStruct.getShapeName())));

        if (!appearanceShapeStruct.isControl())
            return;

        for (int d = 0; d < appearanceShapeStruct.getDriveCount(); d++)
            addDrive(appearanceData, rows, shapeIndex, d);

        rows.add(CharacterViewRowStruct.action(
                CharacterViewUtility.toKey(CharacterEditorSetting.CHARACTER_EDITOR_KEY_CONTROL_REMOVE, shapeIndex),
                CharacterEditorSetting.CHARACTER_EDITOR_LABEL_CONTROL_REMOVE));
    }

    private void addRange(ObjectArrayList<CharacterViewRowStruct> rows, int shapeIndex) {

        String minKey = CharacterViewUtility.toKey(CharacterEditorSetting.CHARACTER_EDITOR_KEY_SHAPE_MIN, shapeIndex);
        String maxKey = CharacterViewUtility.toKey(CharacterEditorSetting.CHARACTER_EDITOR_KEY_SHAPE_MAX, shapeIndex);

        rows.add(CharacterViewRowStruct.pair(
                minKey,
                CharacterEditorSetting.CHARACTER_EDITOR_LABEL_SHAPE_MIN,
                getValueText(minKey),
                maxKey,
                CharacterEditorSetting.CHARACTER_EDITOR_LABEL_SHAPE_MAX,
                getValueText(maxKey)));
    }

    private void addDrive(
            AppearanceData appearanceData,
            ObjectArrayList<CharacterViewRowStruct> rows,
            int controlIndex,
            int driveIndex) {

        int sliderIndex = appearanceData.getShape(controlIndex).getDrive(driveIndex).getSliderIndex();
        AppearanceShapeStruct sliderAppearanceShapeStruct = appearanceData.getShape(sliderIndex);
        String adjustKey =
                toDriveKey(CharacterEditorSetting.CHARACTER_EDITOR_KEY_DRIVE_ADJUST, controlIndex, driveIndex);

        rows.add(CharacterViewRowStruct.ranged(
                adjustKey,
                CharacterEditorSetting.CHARACTER_EDITOR_LABEL_DRIVE_PREFIX + toLabel(sliderAppearanceShapeStruct),
                getValueText(adjustKey),
                getNumber(adjustKey),
                sliderAppearanceShapeStruct.getMin(),
                sliderAppearanceShapeStruct.getMax(),
                getStep(adjustKey)));
        rows.add(CharacterViewRowStruct.choice(
                toDriveKey(CharacterEditorSetting.CHARACTER_EDITOR_KEY_DRIVE_INCREASE, controlIndex, driveIndex),
                CharacterEditorSetting.CHARACTER_EDITOR_LABEL_DRIVE_INCREASE,
                toSwitchText(appearanceData.getShape(controlIndex).getDrive(driveIndex).isIncrease())));
        addRange(rows, sliderIndex);
    }

    private String toLabel(AppearanceShapeStruct appearanceShapeStruct) {

        String name = appearanceShapeStruct.getShapeName();
        int separator = name.lastIndexOf(EntitySetting.BONE_SLIDER_NAME_SEPARATOR);

        if (separator == EngineSetting.INDEX_NOT_FOUND)
            return LabelUtility.toWords(name);

        return LabelUtility.toWords(name.substring(0, separator))
                + CharacterEditorSetting.CHARACTER_EDITOR_LABEL_SLIDER_JOIN
                + LabelUtility.toWords(name.substring(separator + EntitySetting.BONE_SLIDER_NAME_SEPARATOR.length()));
    }

    private String toSwitchText(boolean on) {
        return on
                ? CharacterEditorSetting.CHARACTER_EDITOR_SWITCH_ON
                : CharacterEditorSetting.CHARACTER_EDITOR_SWITCH_OFF;
    }

    private String toDriveKey(String keyName, int controlIndex, int driveIndex) {
        return CharacterViewUtility.toKey(
                keyName, controlIndex * CharacterEditorSetting.CHARACTER_EDITOR_DRIVE_KEY_STRIDE + driveIndex);
    }

    // Values \\

    String getValueText(String key) {

        AppearanceData appearanceData = resolveAppearanceData();

        if (appearanceData == null || !hasTarget(appearanceData, key))
            return "";

        return switch (CharacterViewUtility.getKeyName(key)) {
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_SHAPE_PLAYER -> toSwitchText(
                    appearanceData.getShape(CharacterViewUtility.getKeyIndex(key)).isShownToPlayer());
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_DRIVE_INCREASE ->
                    toSwitchText(resolveDrive(appearanceData, key).isIncrease());
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_SHAPE_PICK,
                    CharacterEditorSetting.CHARACTER_EDITOR_KEY_CONTROL_ADD,
                    CharacterEditorSetting.CHARACTER_EDITOR_KEY_CONTROL_REMOVE -> "";
            default -> CharacterViewUtility.formatNumber(getNumber(key));
        };
    }

    float getNumber(String key) {

        AppearanceData appearanceData = resolveAppearanceData();

        if (appearanceData == null || !hasTarget(appearanceData, key))
            return 0f;

        int index = CharacterViewUtility.getKeyIndex(key);
        short genderID = characterEditorManager.getPreviewGenderID();

        return switch (CharacterViewUtility.getKeyName(key)) {
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_SHAPE -> getStartingValue(appearanceData, index);
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_SHAPE_MIN -> appearanceData.getShapeMin(genderID, index);
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_SHAPE_MAX -> appearanceData.getShapeMax(genderID, index);
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_DRIVE_ADJUST -> resolveTotal(
                    appearanceData, resolveDrive(appearanceData, key).getSliderIndex());
            default -> 0f;
        };
    }

    float getStep(String key) {

        AppearanceData appearanceData = resolveAppearanceData();

        if (appearanceData == null || !hasTarget(appearanceData, key))
            return CharacterEditorSetting.CHARACTER_EDITOR_SHAPE_STEP;

        boolean drive =
                CharacterViewUtility.getKeyName(key).equals(CharacterEditorSetting.CHARACTER_EDITOR_KEY_DRIVE_ADJUST);
        AppearanceShapeStruct appearanceShapeStruct = drive
                ? appearanceData.getShape(resolveDrive(appearanceData, key).getSliderIndex())
                : appearanceData.getShape(CharacterViewUtility.getKeyIndex(key));

        return Math.max(
                1f / CharacterEditorSetting.CHARACTER_VIEW_DECIMAL_SCALE,
                CharacterViewUtility.round((appearanceShapeStruct.getMax() - appearanceShapeStruct.getMin())
                        / CharacterEditorSetting.CHARACTER_EDITOR_SLIDER_STEPS));
    }

    boolean isValueValid(String key, String text) {

        AppearanceData appearanceData = resolveAppearanceData();

        return appearanceData != null && hasTarget(appearanceData, key) && isNumberKey(key)
                && CharacterViewUtility.isNumber(text);
    }

    void setValue(String key, String text) {
        if (isValueValid(key, text))
            write(key, CharacterViewUtility.parseNumber(text));
    }

    void step(String key, int direction) {

        AppearanceData appearanceData = resolveAppearanceData();

        if (appearanceData != null && hasTarget(appearanceData, key) && isNumberKey(key))
            write(key, getNumber(key) + direction * getStep(key));
    }

    private boolean isNumberKey(String key) {
        return switch (CharacterViewUtility.getKeyName(key)) {
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_SHAPE,
                    CharacterEditorSetting.CHARACTER_EDITOR_KEY_SHAPE_MIN,
                    CharacterEditorSetting.CHARACTER_EDITOR_KEY_SHAPE_MAX,
                    CharacterEditorSetting.CHARACTER_EDITOR_KEY_DRIVE_ADJUST -> true;
            default -> false;
        };
    }

    private void write(String key, float value) {

        int index = CharacterViewUtility.getKeyIndex(key);

        switch (CharacterViewUtility.getKeyName(key)) {
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_SHAPE -> setStartingValue(index, value);
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_SHAPE_MIN -> setRangeEnd(index, false, value);
            case CharacterEditorSetting.CHARACTER_EDITOR_KEY_SHAPE_MAX -> setRangeEnd(index, true, value);
            default -> adjustDrive(key, value);
        }
    }

    // Choices \\

    void cycle(String key) {

        AppearanceData appearanceData = resolveAppearanceData();

        if (appearanceData == null || !hasTarget(appearanceData, key))
            return;

        String keyName = CharacterViewUtility.getKeyName(key);

        if (keyName.equals(CharacterEditorSetting.CHARACTER_EDITOR_KEY_SHAPE_PLAYER)) {

            AppearanceShapeStruct appearanceShapeStruct =
                    appearanceData.getShape(CharacterViewUtility.getKeyIndex(key));

            characterEditBranch.setSliderPlayer(
                    characterEditorManager.getActiveDocument(), appearanceShapeStruct.getShapeName(),
                    !appearanceShapeStruct.isShownToPlayer());
        }
        else if (keyName.equals(CharacterEditorSetting.CHARACTER_EDITOR_KEY_DRIVE_INCREASE)) {

            AppearanceDriveStruct appearanceDriveStruct = resolveDrive(appearanceData, key);

            characterControlBranch.setIncrease(
                    resolveControl(appearanceData, key).getShapeName(),
                    appearanceData.getShape(appearanceDriveStruct.getSliderIndex()).getShapeName(),
                    !appearanceDriveStruct.isIncrease());
        }
    }

    void select(String key) {

        AppearanceData appearanceData = resolveAppearanceData();

        if (appearanceData != null && hasTarget(appearanceData, key)
                && CharacterViewUtility.getKeyName(key).equals(CharacterEditorSetting.CHARACTER_EDITOR_KEY_SHAPE_PICK))
            characterControlBranch.togglePick(
                    appearanceData.getShape(CharacterViewUtility.getKeyIndex(key)).getShapeName());
    }

    // Actions \\

    void act(String key) {

        AppearanceData appearanceData = resolveAppearanceData();

        if (appearanceData == null || !hasTarget(appearanceData, key))
            return;

        if (CharacterViewUtility.getKeyName(key).equals(CharacterEditorSetting.CHARACTER_EDITOR_KEY_CONTROL_ADD))
            characterControlBranch.addControl(EntitySetting.APPEARANCE_SHAPE_GROUP_DEFAULT);
        else if (
                CharacterViewUtility.getKeyName(key).equals(CharacterEditorSetting.CHARACTER_EDITOR_KEY_CONTROL_REMOVE))
            characterControlBranch.removeControl(
                    appearanceData.getShape(CharacterViewUtility.getKeyIndex(key)).getShapeName());
    }

    // Edits \\

    private void setStartingValue(int shapeIndex, float value) {

        AppearanceData appearanceData = resolveAppearanceData();
        AppearanceShapeStruct appearanceShapeStruct = appearanceData.getShape(shapeIndex);
        short genderID = characterEditorManager.getPreviewGenderID();
        float rounded = CharacterViewUtility.round(CharacterViewUtility.clamp(
                value,
                appearanceData.getShapeMin(genderID, shapeIndex),
                appearanceData.getShapeMax(genderID, shapeIndex)));
        CharacterDocumentInstance characterDocumentInstance = characterEditorManager.getActiveDocument();

        if (findGenderShapes(appearanceShapeStruct) != null)
            characterEditBranch.setGenderShape(
                    characterDocumentInstance, getPreviewGenderName(), appearanceShapeStruct.getShapeName(), rounded);
        else
            characterEditBranch.setSliderField(
                    characterDocumentInstance, appearanceShapeStruct.getShapeName(),
                    CharacterEditorSetting.CHARACTER_EDITOR_FIELD_DEFAULT, rounded);

        characterEditorManager.setShapeValue(shapeIndex, Float.NaN);
    }

    private void setRangeEnd(int shapeIndex, boolean upper, float value) {

        AppearanceData appearanceData = resolveAppearanceData();
        AppearanceShapeStruct appearanceShapeStruct = appearanceData.getShape(shapeIndex);
        short genderID = characterEditorManager.getPreviewGenderID();
        String key = CharacterViewUtility.toKey(CharacterEditorSetting.CHARACTER_EDITOR_KEY_SHAPE, shapeIndex);
        float step = getStep(key);
        float min = appearanceData.getShapeMin(genderID, shapeIndex);
        float max = appearanceData.getShapeMax(genderID, shapeIndex);
        CharacterDocumentInstance characterDocumentInstance = characterEditorManager.getActiveDocument();

        if (upper)
            max = CharacterViewUtility.round(Math.max(value, min + step));
        else
            min = CharacterViewUtility.round(Math.min(value, max - step));

        if (max > appearanceShapeStruct.getMax())
            characterEditBranch.setSliderField(
                    characterDocumentInstance, appearanceShapeStruct.getShapeName(),
                    CharacterEditorSetting.CHARACTER_EDITOR_FIELD_MAX, max);

        if (min < appearanceShapeStruct.getMin())
            characterEditBranch.setSliderField(
                    characterDocumentInstance, appearanceShapeStruct.getShapeName(),
                    CharacterEditorSetting.CHARACTER_EDITOR_FIELD_MIN, min);

        characterEditBranch.setGenderRange(
                characterDocumentInstance, getPreviewGenderName(), appearanceShapeStruct.getShapeName(), min, max);
        characterEditorManager.setShapeValue(shapeIndex, Float.NaN);
    }

    private void adjustDrive(String key, float value) {

        AppearanceData appearanceData = resolveAppearanceData();
        AppearanceShapeStruct controlAppearanceShapeStruct = resolveControl(appearanceData, key);
        int controlIndex =
                CharacterViewUtility.getKeyIndex(key) / CharacterEditorSetting.CHARACTER_EDITOR_DRIVE_KEY_STRIDE;
        int driveIndex =
                CharacterViewUtility.getKeyIndex(key) % CharacterEditorSetting.CHARACTER_EDITOR_DRIVE_KEY_STRIDE;
        AppearanceDriveStruct appearanceDriveStruct = controlAppearanceShapeStruct.getDrive(driveIndex);
        AppearanceShapeStruct sliderAppearanceShapeStruct =
                appearanceData.getShape(appearanceDriveStruct.getSliderIndex());
        float controlValue = characterEditorManager.getShapeValue(controlIndex);
        float place = appearanceData.toPlace(controlIndex, controlValue);
        float zero = appearanceData.getZeroPlace(controlIndex);

        if (Math.abs(place - zero) <= CharacterEditorSetting.CHARACTER_CONTROL_KEY_REACH) {
            characterEditorManager.setStatusMessage(CharacterEditorSetting.CHARACTER_CONTROL_MESSAGE_AT_ZERO);
            return;
        }

        float target = sliderAppearanceShapeStruct.clamp(value);
        float others = resolveTotal(appearanceData, appearanceDriveStruct.getSliderIndex())
                - appearanceData.resolvePush(controlIndex, driveIndex, controlValue, curveScratch);
        float push = (
                target - others) / (sliderAppearanceShapeStruct.getMax()
                        - sliderAppearanceShapeStruct.getMin()) * (appearanceDriveStruct.isIncrease()
                        ? 1f
                        : -1f);
        float[] keys = appearanceDriveStruct.getKeys();
        float share = 0f;

        for (int pass = 0; pass < CharacterEditorSetting.CHARACTER_CONTROL_SOLVE_PASSES; pass++) {

            share = CharacterViewUtility.clamp(
                    BoneControlCurveUtility.evaluate(keys, zero, curveScratch) + push, 0f, 1f);
            keys = characterControlBranch.placeKey(appearanceDriveStruct.getKeys(), place, share);
        }

        characterControlBranch.setKey(
                controlAppearanceShapeStruct.getShapeName(), sliderAppearanceShapeStruct.getShapeName(), place, share);
    }

    // Reading \\

    private float resolveTotal(AppearanceData appearanceData, int sliderIndex) {

        float total = characterEditorManager.getShapeValue(sliderIndex);

        for (int c = 0; c < appearanceData.getShapeCount(); c++) {

            AppearanceShapeStruct controlAppearanceShapeStruct = appearanceData.getShape(c);

            for (int d = 0; d < controlAppearanceShapeStruct.getDriveCount(); d++)
                if (controlAppearanceShapeStruct.getDrive(d).getSliderIndex() == sliderIndex)
                    total += appearanceData.resolvePush(c, d, characterEditorManager.getShapeValue(c), curveScratch);
        }

        return appearanceData.getShape(sliderIndex).clamp(total);
    }

    private float getStartingValue(AppearanceData appearanceData, int shapeIndex) {

        AppearanceShapeStruct appearanceShapeStruct = appearanceData.getShape(shapeIndex);
        ArpgObjectStruct shapes = findGenderShapes(appearanceShapeStruct);

        return shapes != null
                ? ArpgUtility.getFloat(
                        shapes, appearanceShapeStruct.getShapeName(), appearanceShapeStruct.getDefaultValue())
                : appearanceShapeStruct.getDefaultValue();
    }

    private ArpgObjectStruct findGenderShapes(AppearanceShapeStruct appearanceShapeStruct) {

        ArpgObjectStruct shapes = CharacterViewUtility.findObject(
                CharacterViewUtility.findObject(
                        CharacterViewUtility.findObject(
                                characterEditorManager.getTemplateArpg(),
                                CharacterEditorSetting.CHARACTER_EDITOR_FIELD_GENDERS),
                        getPreviewGenderName()),
                CharacterEditorSetting.CHARACTER_EDITOR_FIELD_SHAPES);

        return shapes != null && ArpgUtility.hasNumber(shapes, appearanceShapeStruct.getShapeName()) ? shapes : null;
    }

    private String getPreviewGenderName() {
        return characterPropertyBranch.getPreviewGenderName();
    }

    private boolean hasTarget(AppearanceData appearanceData, String key) {

        String keyName = CharacterViewUtility.getKeyName(key);

        if (keyName.equals(CharacterEditorSetting.CHARACTER_EDITOR_KEY_CONTROL_ADD))
            return true;

        if (keyName.equals(CharacterEditorSetting.CHARACTER_EDITOR_KEY_DRIVE_ADJUST)
                || keyName.equals(CharacterEditorSetting.CHARACTER_EDITOR_KEY_DRIVE_INCREASE)) {

            AppearanceShapeStruct controlAppearanceShapeStruct = resolveControl(appearanceData, key);
            int driveIndex =
                    CharacterViewUtility.getKeyIndex(key) % CharacterEditorSetting.CHARACTER_EDITOR_DRIVE_KEY_STRIDE;

            return controlAppearanceShapeStruct != null && driveIndex < controlAppearanceShapeStruct.getDriveCount();
        }

        int index = CharacterViewUtility.getKeyIndex(key);

        return index >= 0 && index < appearanceData.getShapeCount();
    }

    private AppearanceShapeStruct resolveControl(AppearanceData appearanceData, String key) {

        int controlIndex =
                CharacterViewUtility.getKeyIndex(key) / CharacterEditorSetting.CHARACTER_EDITOR_DRIVE_KEY_STRIDE;

        return controlIndex >= 0 && controlIndex < appearanceData.getShapeCount()
                && appearanceData.getShape(controlIndex).isControl()
                        ? appearanceData.getShape(controlIndex)
                        : null;
    }

    private AppearanceDriveStruct resolveDrive(AppearanceData appearanceData, String key) {
        return resolveControl(
                appearanceData,
                key).getDrive(CharacterViewUtility.getKeyIndex(
                        key) % CharacterEditorSetting.CHARACTER_EDITOR_DRIVE_KEY_STRIDE);
    }

    private AppearanceData resolveAppearanceData() {

        CharacterDocumentInstance characterDocumentInstance = characterEditorManager.getActiveDocument();

        return characterDocumentInstance != null && characterDocumentInstance.hasPreview()
                && characterDocumentInstance.getPreviewData().hasAppearance()
                ? characterDocumentInstance.getPreviewData().getAppearanceData()
                : null;
    }
}
