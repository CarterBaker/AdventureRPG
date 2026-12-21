package editor.bootstrap.charactereditorpipeline.charactereditormanager;

import application.bootstrap.entitypipeline.appearance.AppearanceData;
import application.bootstrap.entitypipeline.appearance.AppearanceOptionKind;
import application.bootstrap.entitypipeline.appearance.AppearanceShapeStruct;
import application.bootstrap.entitypipeline.feature.FeatureSlot;
import application.bootstrap.entitypipeline.inventory.EquipmentSlot;
import application.bootstrap.entitypipeline.race.RaceGenderStruct;
import application.bootstrap.geometrypipeline.rig.RigHandle;
import application.bootstrap.geometrypipeline.skinnedbuffer.SkinnedDetail;
import application.bootstrap.geometrypipeline.skinnedbuffer.SkinnedOverlay;
import editor.bootstrap.charactereditorpipeline.CharacterEditorSetting;
import editor.bootstrap.charactereditorpipeline.characterdocument.CharacterDocumentInstance;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterEditorColor;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterEditorMode;
import editor.runtime.EditorSetting;
import editor.runtime.characterview.panel.CharacterViewRowStruct;
import editor.runtime.characterview.util.CharacterViewUtility;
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

        for (SkinnedOverlay skinnedOverlay : SkinnedOverlay.VALUES) {

            if (raceGenderStruct.getOverlay(skinnedOverlay) == null)
                continue;

            if (!headed) {
                rows.add(CharacterViewRowStruct.header(CharacterEditorSetting.CHARACTER_EDITOR_HEADER_OVERLAYS));
                headed = true;
            }

            String overlayName = ArpgUtility.toEnumName(skinnedOverlay);

            addChoice(characterDocumentInstance, rows,
                    CharacterViewUtility.toKey(CharacterEditorSetting.CHARACTER_EDITOR_KEY_OVERLAY_STYLE, overlayName),
                    overlayName);
            addNumber(characterDocumentInstance, rows,
                    CharacterViewUtility.toKey(
                            CharacterEditorSetting.CHARACTER_EDITOR_KEY_DETAIL, skinnedOverlay.getDetail().getIndex()),
                    CharacterEditorSetting.CHARACTER_EDITOR_LABEL_OVERLAY_AMOUNT);
            addOffered(characterDocumentInstance, rows, AppearanceOptionKind.OVERLAY, skinnedOverlay.getIndex());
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

        for (EquipmentSlot equipmentSlot : EquipmentSlot.VALUES) {

            if (equipmentSlot.isHand() || !equipmentSlot.getEquipmentType().isWornOnBody())
                continue;

            String slotName = ArpgUtility.toEnumName(equipmentSlot);

            addChoice(
                    characterDocumentInstance, rows,
                    CharacterViewUtility.toKey(CharacterEditorSetting.CHARACTER_EDITOR_KEY_GEAR, slotName), slotName);
        }
    }

    private void addAnchorRows(ObjectArrayList<CharacterViewRowStruct> rows) {

        rows.add(CharacterViewRowStruct.header(CharacterEditorSetting.CHARACTER_EDITOR_HEADER_ANCHORS));

        ArpgArrayStruct anchors = characterPropertyBranch.getAnchorsArpg();

        if (anchors == null)
            return;

        for (int i = 0; i < anchors.size(); i++) {

            ArpgObjectStruct anchor = anchors.get(i).getAsObject();
            String label = ArpgUtility.getString(anchor, CharacterEditorSetting.CHARACTER_EDITOR_FIELD_SLOT, "")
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

        for (CharacterEditorColor color : CharacterEditorColor.VALUES) {

            rows.add(CharacterViewRowStruct.header(color.getLabel()));
            addOffered(characterDocumentInstance, rows, AppearanceOptionKind.COLOR, color.getSkinnedColor().getIndex());
            addChannels(characterDocumentInstance, rows, color.getColorKey(), "");
            addChoice(
                    characterDocumentInstance, rows, color.getToneKey(),
                    CharacterEditorSetting.CHARACTER_EDITOR_LABEL_TONE);

            boolean toneWorn = characterEditorManager.getToneIndex(color) != EngineSetting.INDEX_NOT_FOUND;

            if (toneWorn)
                addChannels(
                        characterDocumentInstance, rows, color.getToneColorKey(),
                        CharacterEditorSetting.CHARACTER_EDITOR_LABEL_TONE_PREFIX);

            rows.add(CharacterViewRowStruct.action(
                    color.getAddToneKey(),
                    CharacterEditorSetting.CHARACTER_EDITOR_LABEL_ADD_TONE));

            if (toneWorn)
                rows.add(CharacterViewRowStruct.action(
                        color.getRemoveToneKey(),
                        CharacterEditorSetting.CHARACTER_EDITOR_LABEL_REMOVE_TONE));
        }

        rows.add(CharacterViewRowStruct.header(CharacterEditorSetting.CHARACTER_EDITOR_HEADER_DETAILS));

        for (SkinnedDetail skinnedDetail : SkinnedDetail.VALUES) {

            if (SkinnedOverlay.findByDetail(skinnedDetail) != null)
                continue;

            addNumber(
                    characterDocumentInstance, rows,
                    CharacterViewUtility.toKey(
                            CharacterEditorSetting.CHARACTER_EDITOR_KEY_DETAIL, skinnedDetail.getIndex()),
                    CharacterEditorSetting.CHARACTER_EDITOR_DETAIL_LABELS[skinnedDetail.getIndex()]);
            addOffered(characterDocumentInstance, rows, AppearanceOptionKind.DETAIL, skinnedDetail.getIndex());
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
                CharacterEditorSetting.CHARACTER_EDITOR_LABEL_GIRTH + EditorSetting.CHARACTER_VIEW_STATUS_SEPARATOR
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

        addChoice(characterDocumentInstance, rows, CharacterEditorSetting.CHARACTER_EDITOR_KEY_ANCHOR_SLOT,
                CharacterEditorSetting.CHARACTER_EDITOR_LABEL_SLOT);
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
        for (int axis = 0; axis < EditorSetting.CHARACTER_VIEW_AXIS_LABELS.length; axis++)
            addNumber(
                    characterDocumentInstance, rows, CharacterViewUtility.toKey(keyName, axis),
                    label + CharacterEditorSetting.CHARACTER_VIEW_LABEL_SPACE
                            + EditorSetting.CHARACTER_VIEW_AXIS_LABELS[axis]);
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
