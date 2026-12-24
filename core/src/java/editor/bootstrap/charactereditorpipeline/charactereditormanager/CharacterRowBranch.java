package editor.bootstrap.charactereditorpipeline.charactereditormanager;

import application.bootstrap.entitypipeline.appearance.AppearanceData;
import application.bootstrap.entitypipeline.appearance.AppearanceOptionKind;
import application.bootstrap.entitypipeline.feature.FeatureSlot;
import application.bootstrap.entitypipeline.race.RaceGenderStruct;
import application.bootstrap.geometrypipeline.rig.RigHandle;
import editor.bootstrap.charactereditorpipeline.CharacterEditorSetting;
import editor.bootstrap.charactereditorpipeline.characterdocument.CharacterDocumentInstance;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterEditorColorStruct;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterEditorMode;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterViewRowStruct;
import editor.bootstrap.charactereditorpipeline.util.CharacterViewUtility;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class CharacterRowBranch extends BranchPackage {

    /*
     * Lists the rows of the character editor's two panels for its mode. The
     * left panel holds how the preview stands and what can be picked — in
     * Appearance everything the player is offered in the game's creator,
     * whether the race is playable, the features and marks worn (each mark
     * with how far it shows), every color with its tones, the details not
     * shown by a mark, each with whether the player is offered it, and
     * every slider under its group, each sliding across the previewed
     * gender's range with that range's two ends beneath it (Blink alone, a
     * preview control, stays on the right), the bones in
     * Build, the anchors in Equipment,
     * the worn parts and the bones in Mesh and Weights, the worn parts in
     * Sculpt and the rig's bones in Rig — and the right panel the values of
     * the mode and of what is picked, the mesh modes' from
     * CharacterMeshRowBranch and the rig's from CharacterRigRowBranch. Every
     * value shown is read through CharacterPropertyBranch, the same path that
     * edits it. Only a mode whose rows pick the pose lists it — Bind,
     * the rig's own poses, then the movements; a race of more than one
     * gender lists the gender the preview is made as, and a part editor
     * whose part is sided the side it shows, its edits mirrored to the
     * other.
     */

    // Internal
    private CharacterEditorManager characterEditorManager;
    private CharacterPropertyBranch characterPropertyBranch;
    private CharacterMeshRowBranch characterMeshRowBranch;
    private CharacterPosePropertyBranch characterPosePropertyBranch;
    private CharacterRigRowBranch characterRigRowBranch;
    private CharacterPaintRowBranch characterPaintRowBranch;
    private CharacterUVBranch characterUVBranch;
    private CharacterGroomBranch characterGroomBranch;
    private CharacterSliderBranch characterSliderBranch;

    // Internal \\

    @Override
    protected void get() {

        this.characterEditorManager = get(CharacterEditorManager.class);
        this.characterPropertyBranch = get(CharacterPropertyBranch.class);
        this.characterMeshRowBranch = get(CharacterMeshRowBranch.class);
        this.characterPosePropertyBranch = get(CharacterPosePropertyBranch.class);
        this.characterRigRowBranch = get(CharacterRigRowBranch.class);
        this.characterPaintRowBranch = get(CharacterPaintRowBranch.class);
        this.characterUVBranch = get(CharacterUVBranch.class);
        this.characterGroomBranch = get(CharacterGroomBranch.class);
        this.characterSliderBranch = get(CharacterSliderBranch.class);
    }

    // Settings \\

    void buildSettingRows(
            CharacterDocumentInstance characterDocumentInstance,
            ObjectArrayList<CharacterViewRowStruct> rows) {

        CharacterEditorMode mode = characterEditorManager.getMode();
        boolean genders =
                characterDocumentInstance.hasPreview()
                        && characterDocumentInstance.getPreviewData().getGenderCount() > 1;
        boolean sided = mode.isModeling() && characterEditorManager.isSided(characterEditorManager.getRegion());

        if (mode.picksPose() || genders || sided)
            rows.add(CharacterViewRowStruct.header(CharacterEditorSetting.CHARACTER_EDITOR_HEADER_PREVIEW));

        if (genders)
            addChoice(characterDocumentInstance, rows, CharacterEditorSetting.CHARACTER_EDITOR_KEY_GENDER,
                    CharacterEditorSetting.CHARACTER_EDITOR_LABEL_GENDER);

        if (mode.picksPose())
            addChoice(characterDocumentInstance, rows, CharacterEditorSetting.CHARACTER_EDITOR_KEY_POSE,
                    CharacterEditorSetting.CHARACTER_EDITOR_LABEL_POSE);

        if (sided)
            addChoice(characterDocumentInstance, rows, CharacterEditorSetting.CHARACTER_EDITOR_KEY_SIDE,
                    CharacterEditorSetting.CHARACTER_EDITOR_LABEL_SIDE);

        if (mode != CharacterEditorMode.APPEARANCE
                || characterPropertyBranch.resolveRig(characterDocumentInstance) == null)
            return;

        addCreatorRows(characterDocumentInstance, rows);
        addFeatureRows(characterDocumentInstance, rows);
        addColorRows(characterDocumentInstance, rows);
        characterSliderBranch.buildRows(characterDocumentInstance, rows);
        addBuildRows(characterDocumentInstance, rows);
    }

    // Picks \\

    void buildPickRows(
            CharacterDocumentInstance characterDocumentInstance,
            ObjectArrayList<CharacterViewRowStruct> rows) {

        if (characterPropertyBranch.resolveRig(characterDocumentInstance) == null)
            return;

        switch (characterEditorManager.getMode()) {
            case EQUIPMENT -> {
                addGearRows(characterDocumentInstance, rows);
                addAnchorRows(rows);
            }
            case MESH, WEIGHTS -> {
                characterMeshRowBranch.addPartRows(characterDocumentInstance, rows);
                addBoneRows(characterEditorManager.getBoneRig(), rows);
            }
            case TOPOLOGY, SCULPT, PAINT, UV, HAIR ->
                    characterMeshRowBranch.addPartRows(characterDocumentInstance, rows);
            case RIG -> characterRigRowBranch.addBoneRows(rows);
        }
    }

    private void addCreatorRows(
            CharacterDocumentInstance characterDocumentInstance,
            ObjectArrayList<CharacterViewRowStruct> rows) {

        rows.add(CharacterViewRowStruct.header(CharacterEditorSetting.CHARACTER_EDITOR_HEADER_CREATOR));
        addChoice(characterDocumentInstance, rows, CharacterEditorSetting.CHARACTER_EDITOR_KEY_PLAYABLE,
                CharacterEditorSetting.CHARACTER_EDITOR_LABEL_PLAYABLE);
    }

    private void addFeatureRows(
            CharacterDocumentInstance characterDocumentInstance,
            ObjectArrayList<CharacterViewRowStruct> rows) {

        if (characterPropertyBranch.getAppearanceArpg() == null) {
            rows.add(CharacterViewRowStruct.header(CharacterEditorSetting.CHARACTER_EDITOR_HEADER_NO_APPEARANCE));
            return;
        }

        rows.add(CharacterViewRowStruct.header(CharacterEditorSetting.CHARACTER_EDITOR_HEADER_FEATURES));

        for (FeatureSlot featureSlot : FeatureSlot.VALUES) {

            String slotName = ArpgUtility.toEnumName(featureSlot);

            addChoice(
                    characterDocumentInstance, rows,
                    CharacterViewUtility.toKey(CharacterEditorSetting.CHARACTER_EDITOR_KEY_FEATURE, slotName),
                    slotName);

            if (characterPropertyBranch.hasFeatureVariants(characterDocumentInstance, featureSlot))
                addChoice(
                        characterDocumentInstance, rows,
                        CharacterViewUtility.toKey(
                                CharacterEditorSetting.CHARACTER_EDITOR_KEY_FEATURE_VARIANT, slotName),
                        slotName + CharacterEditorSetting.CHARACTER_EDITOR_LABEL_VARIANT_SUFFIX);

            addOffered(characterDocumentInstance, rows, AppearanceOptionKind.FEATURE, featureSlot.ordinal());
        }

        addOverlayRows(characterDocumentInstance, rows);
    }

    private void addOverlayRows(
            CharacterDocumentInstance characterDocumentInstance,
            ObjectArrayList<CharacterViewRowStruct> rows) {

        RaceGenderStruct raceGenderStruct =
                characterDocumentInstance.getPreviewData().getGender(characterEditorManager.getPreviewGenderID());
        boolean headed = false;

        AppearanceData appearanceData = characterDocumentInstance.getPreviewData().getAppearanceData();

        for (int i = 0; appearanceData != null && i < appearanceData.getLayerCount(); i++) {

            if (raceGenderStruct.getOverlay(i) == null)
                continue;

            if (!headed) {
                rows.add(CharacterViewRowStruct.header(CharacterEditorSetting.CHARACTER_EDITOR_HEADER_OVERLAYS));
                headed = true;
            }

            String overlayName = appearanceData.getLayer(i).getLayerName();

            addChoice(characterDocumentInstance, rows,
                    CharacterViewUtility.toKey(CharacterEditorSetting.CHARACTER_EDITOR_KEY_OVERLAY_STYLE, overlayName),
                    overlayName);
            addNumber(characterDocumentInstance, rows,
                    CharacterViewUtility.toKey(
                            CharacterEditorSetting.CHARACTER_EDITOR_KEY_DETAIL,
                            appearanceData.getLayer(i).getDetailIndex()),
                    CharacterEditorSetting.CHARACTER_EDITOR_LABEL_OVERLAY_AMOUNT);
            addOffered(characterDocumentInstance, rows, AppearanceOptionKind.OVERLAY, i);
        }
    }

    private void addBoneRows(RigHandle rigHandle, ObjectArrayList<CharacterViewRowStruct> rows) {

        rows.add(CharacterViewRowStruct.header(CharacterEditorSetting.CHARACTER_EDITOR_HEADER_BONES));

        for (int i = 0; i < rigHandle.getBoneCount(); i++)
            rows.add(CharacterViewRowStruct.eyeItem(
                    CharacterViewUtility.toKey(CharacterEditorSetting.CHARACTER_EDITOR_KEY_BONE, i),
                    rigHandle.getBone(i).getName(),
                    i == characterEditorManager.getSelectedBoneIndex(),
                    characterEditorManager.isBoneEyeOpen(rigHandle.getBone(i).getName())));
    }

    private void addGearRows(
            CharacterDocumentInstance characterDocumentInstance,
            ObjectArrayList<CharacterViewRowStruct> rows) {

        rows.add(CharacterViewRowStruct.header(CharacterEditorSetting.CHARACTER_EDITOR_HEADER_GEAR));

        ArpgArrayStruct boxesArpg = characterPropertyBranch.getBoxesArpg();

        for (int i = 0; boxesArpg != null && i < boxesArpg.size(); i++) {

            ArpgObjectStruct boxArpg = boxesArpg.get(i).getAsObject();

            if (ArpgUtility.getBoolean(boxArpg, CharacterEditorSetting.CHARACTER_EDITOR_FIELD_HAND, false))
                continue;

            String boxName = ArpgUtility.getString(boxArpg, CharacterEditorSetting.CHARACTER_EDITOR_FIELD_BOX_NAME, "");

            addChoice(
                    characterDocumentInstance, rows,
                    CharacterViewUtility.toKey(CharacterEditorSetting.CHARACTER_EDITOR_KEY_GEAR, boxName), boxName);
        }
    }

    private void addAnchorRows(ObjectArrayList<CharacterViewRowStruct> rows) {

        rows.add(CharacterViewRowStruct.header(CharacterEditorSetting.CHARACTER_EDITOR_HEADER_ANCHORS));

        int anchorCount = characterPropertyBranch.getAnchorCount();

        for (int i = 0; i < anchorCount; i++) {

            ArpgObjectStruct anchor = CharacterViewUtility.findAnchor(characterPropertyBranch.getBoxesArpg(), i);
            String label = characterPropertyBranch.getAnchorBoxName(i)
                    + CharacterEditorSetting.CHARACTER_VIEW_PAIR_SEPARATOR
                    + ArpgUtility.getString(anchor, CharacterEditorSetting.CHARACTER_EDITOR_FIELD_BONE, "");

            rows.add(CharacterViewRowStruct.item(
                    CharacterViewUtility.toKey(CharacterEditorSetting.CHARACTER_EDITOR_KEY_ANCHOR, i),
                    label,
                    i == characterEditorManager.getSelectedAnchorIndex()));
        }
    }

    // Properties \\

    void buildPropertyRows(
            CharacterDocumentInstance characterDocumentInstance,
            ObjectArrayList<CharacterViewRowStruct> rows) {

        if (!characterDocumentInstance.hasPreview())
            return;

        switch (characterEditorManager.getMode()) {
            case APPEARANCE -> addPreviewRows(characterDocumentInstance, rows);
            case EQUIPMENT -> addAnchorPropertyRows(characterDocumentInstance, rows);
            case MESH -> {
                characterMeshRowBranch.buildMeshRows(rows);
                characterPosePropertyBranch.buildPropertyRows(rows);
            }
            case TOPOLOGY -> characterMeshRowBranch.buildTopologyRows(rows);
            case SCULPT -> characterMeshRowBranch.buildSculptRows(rows);
            case WEIGHTS -> {
                characterMeshRowBranch.buildWeightRows(rows);
                characterPosePropertyBranch.buildPropertyRows(rows);
            }
            case PAINT -> characterPaintRowBranch.buildPropertyRows(rows);
            case RIG -> characterRigRowBranch.buildPropertyRows(rows);
            case UV -> characterUVBranch.buildPropertyRows(rows);
            case HAIR -> characterGroomBranch.buildPropertyRows(rows);
        }
    }

    private void addColorRows(
            CharacterDocumentInstance characterDocumentInstance,
            ObjectArrayList<CharacterViewRowStruct> rows) {

        if (characterPropertyBranch.getAppearanceArpg() == null)
            return;

        String[] colorNames = characterPropertyBranch.getColorNames();

        for (int i = 0; i < colorNames.length; i++) {

            CharacterEditorColorStruct characterEditorColorStruct = new CharacterEditorColorStruct(colorNames[i]);

            rows.add(CharacterViewRowStruct.header(characterPropertyBranch.getColorLabel(colorNames[i])));
            addOffered(characterDocumentInstance, rows, AppearanceOptionKind.COLOR, i);
            addChannels(characterDocumentInstance, rows, characterEditorColorStruct.getColorKey(), "");
            addChoice(
                    characterDocumentInstance, rows, characterEditorColorStruct.getToneKey(),
                    CharacterEditorSetting.CHARACTER_EDITOR_LABEL_TONE);

            boolean toneWorn = characterEditorManager.getToneIndex(colorNames[i]) != EngineSetting.INDEX_NOT_FOUND;

            if (toneWorn)
                addChannels(
                        characterDocumentInstance, rows, characterEditorColorStruct.getToneColorKey(),
                        CharacterEditorSetting.CHARACTER_EDITOR_LABEL_TONE_PREFIX);

            rows.add(CharacterViewRowStruct.action(
                    characterEditorColorStruct.getAddToneKey(),
                    CharacterEditorSetting.CHARACTER_EDITOR_LABEL_ADD_TONE));

            if (toneWorn)
                rows.add(CharacterViewRowStruct.action(
                        characterEditorColorStruct.getRemoveToneKey(),
                        CharacterEditorSetting.CHARACTER_EDITOR_LABEL_REMOVE_TONE));
        }

        rows.add(CharacterViewRowStruct.header(CharacterEditorSetting.CHARACTER_EDITOR_HEADER_DETAILS));

        String[] detailNames = characterPropertyBranch.getDetailNames();

        for (int i = 0; i < detailNames.length; i++) {

            if (characterPropertyBranch.isLayerAmount(detailNames[i]))
                continue;

            addNumber(
                    characterDocumentInstance, rows,
                    CharacterViewUtility.toKey(CharacterEditorSetting.CHARACTER_EDITOR_KEY_DETAIL, i),
                    characterPropertyBranch.getDetailLabel(detailNames[i]));
            addOffered(characterDocumentInstance, rows, AppearanceOptionKind.DETAIL, i);
        }
    }

    private void addPreviewRows(
            CharacterDocumentInstance characterDocumentInstance,
            ObjectArrayList<CharacterViewRowStruct> rows) {

        rows.add(CharacterViewRowStruct.header(CharacterEditorSetting.CHARACTER_EDITOR_HEADER_PREVIEW));
        addNumber(
                characterDocumentInstance, rows, CharacterEditorSetting.CHARACTER_EDITOR_KEY_BLINK,
                CharacterEditorSetting.CHARACTER_EDITOR_LABEL_BLINK);
        rows.add(CharacterViewRowStruct.header(CharacterEditorSetting.CHARACTER_EDITOR_HEADER_PREVIEW_BODY));
        addNumber(characterDocumentInstance, rows, CharacterEditorSetting.CHARACTER_EDITOR_KEY_WEIGHT,
                CharacterEditorSetting.CHARACTER_EDITOR_LABEL_WEIGHT);
        addAxes(
                characterDocumentInstance, rows, CharacterEditorSetting.CHARACTER_EDITOR_KEY_HEAD,
                CharacterEditorSetting.CHARACTER_EDITOR_LABEL_HEAD);
    }

    private void addChannels(
            CharacterDocumentInstance characterDocumentInstance,
            ObjectArrayList<CharacterViewRowStruct> rows,
            String keyName,
            String labelPrefix) {
        for (int channel = 0; channel < CharacterEditorSetting.CHARACTER_VIEW_CHANNEL_LABELS.length; channel++)
            addNumber(characterDocumentInstance, rows, CharacterViewUtility.toKey(keyName, channel),
                    labelPrefix + CharacterEditorSetting.CHARACTER_VIEW_CHANNEL_LABELS[channel]);
    }

    private void addBuildRows(
            CharacterDocumentInstance characterDocumentInstance,
            ObjectArrayList<CharacterViewRowStruct> rows) {

        if (characterPropertyBranch.getAppearanceArpg() == null)
            return;

        rows.add(CharacterViewRowStruct.header(CharacterEditorSetting.CHARACTER_EDITOR_HEADER_BUILD_CURVE));
        addNumber(
                characterDocumentInstance, rows, CharacterEditorSetting.CHARACTER_EDITOR_KEY_THIN,
                CharacterEditorSetting.CHARACTER_EDITOR_LABEL_THIN);
        addNumber(characterDocumentInstance, rows, CharacterEditorSetting.CHARACTER_EDITOR_KEY_HEAVY,
                CharacterEditorSetting.CHARACTER_EDITOR_LABEL_HEAVY);

        RigHandle rigHandle = characterPropertyBranch.resolveRig(characterDocumentInstance);
        String boneName = rigHandle.getBone(characterEditorManager.getSelectedBoneIndex()).getName();

        addNumber(
                characterDocumentInstance, rows, CharacterEditorSetting.CHARACTER_EDITOR_KEY_GIRTH,
                CharacterEditorSetting.CHARACTER_EDITOR_LABEL_GIRTH
                + CharacterEditorSetting.CHARACTER_VIEW_STATUS_SEPARATOR
                        + boneName);
    }

    private void addAnchorPropertyRows(
            CharacterDocumentInstance characterDocumentInstance,
            ObjectArrayList<CharacterViewRowStruct> rows) {

        ArpgObjectStruct anchor = characterPropertyBranch.getSelectedAnchor();

        rows.add(CharacterViewRowStruct.header(CharacterEditorSetting.CHARACTER_EDITOR_HEADER_ANCHOR));
        rows.add(CharacterViewRowStruct.action(
                CharacterEditorSetting.CHARACTER_EDITOR_KEY_ADD_ANCHOR,
                CharacterEditorSetting.CHARACTER_EDITOR_LABEL_ADD_ANCHOR));

        if (anchor == null)
            return;

        rows.add(CharacterViewRowStruct.action(
                CharacterEditorSetting.CHARACTER_EDITOR_KEY_DUPLICATE_ANCHOR,
                CharacterEditorSetting.CHARACTER_EDITOR_LABEL_DUPLICATE_ANCHOR));
        rows.add(CharacterViewRowStruct.action(
                CharacterEditorSetting.CHARACTER_EDITOR_KEY_REMOVE_ANCHOR,
                CharacterEditorSetting.CHARACTER_EDITOR_LABEL_REMOVE_ANCHOR));

        addChoice(characterDocumentInstance, rows, CharacterEditorSetting.CHARACTER_EDITOR_KEY_ANCHOR_BOX,
                CharacterEditorSetting.CHARACTER_EDITOR_LABEL_BOX);
        addChoice(characterDocumentInstance, rows, CharacterEditorSetting.CHARACTER_EDITOR_KEY_ANCHOR_BONE,
                CharacterEditorSetting.CHARACTER_EDITOR_LABEL_BONE);
        addChoice(characterDocumentInstance, rows, CharacterEditorSetting.CHARACTER_EDITOR_KEY_ANCHOR_HOLD,
                CharacterEditorSetting.CHARACTER_EDITOR_LABEL_HOLD);
        addAxes(characterDocumentInstance, rows, CharacterEditorSetting.CHARACTER_EDITOR_KEY_ANCHOR_POSITION,
                CharacterEditorSetting.CHARACTER_EDITOR_LABEL_POSITION);
        addAxes(characterDocumentInstance, rows, CharacterEditorSetting.CHARACTER_EDITOR_KEY_ANCHOR_ROTATION,
                CharacterEditorSetting.CHARACTER_EDITOR_LABEL_ROTATION);

        if (!ArpgUtility.getBoolean(anchor, CharacterEditorSetting.CHARACTER_EDITOR_FIELD_HOLD, false))
            addAxes(characterDocumentInstance, rows, CharacterEditorSetting.CHARACTER_EDITOR_KEY_ANCHOR_SIZE,
                    CharacterEditorSetting.CHARACTER_EDITOR_LABEL_SIZE);
    }

    // Utility \\

    private void addAxes(
            CharacterDocumentInstance characterDocumentInstance,
            ObjectArrayList<CharacterViewRowStruct> rows,
            String keyName,
            String label) {
        for (int axis = 0; axis < CharacterEditorSetting.CHARACTER_VIEW_AXIS_LABELS.length; axis++)
            addNumber(
                    characterDocumentInstance, rows, CharacterViewUtility.toKey(keyName, axis),
                    label + CharacterEditorSetting.CHARACTER_VIEW_LABEL_SPACE
                            + CharacterEditorSetting.CHARACTER_VIEW_AXIS_LABELS[axis]);
    }

    private void addNumber(
            CharacterDocumentInstance characterDocumentInstance,
            ObjectArrayList<CharacterViewRowStruct> rows,
            String key,
            String label) {
        rows.add(
                CharacterViewRowStruct.number(
                        key, label, characterPropertyBranch.getValueText(characterDocumentInstance, key)));
    }

    private void addOffered(
            CharacterDocumentInstance characterDocumentInstance,
            ObjectArrayList<CharacterViewRowStruct> rows,
            AppearanceOptionKind kind,
            int index) {
        addChoice(characterDocumentInstance, rows, CharacterPropertyBranch.toOfferedKey(kind, index),
                CharacterEditorSetting.CHARACTER_EDITOR_LABEL_SHAPE_PLAYER);
    }

    private void addChoice(
            CharacterDocumentInstance characterDocumentInstance,
            ObjectArrayList<CharacterViewRowStruct> rows,
            String key,
            String label) {
        rows.add(
                CharacterViewRowStruct.choice(
                        key, label, characterPropertyBranch.getValueText(characterDocumentInstance, key)));
    }
}
