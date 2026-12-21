package editor.bootstrap.charactereditorpipeline.charactereditormanager;

import application.bootstrap.geometrypipeline.rig.BoneSliderChannel;
import editor.bootstrap.charactereditorpipeline.CharacterEditorSetting;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterViewRowStruct;
import editor.bootstrap.charactereditorpipeline.util.CharacterViewUtility;
import editor.bootstrap.propertiespipeline.util.LabelUtility;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.arpg.ArpgUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class CharacterRigRowBranch extends BranchPackage {

    /*
     * Lists the rows of the Rig panels. The left panel holds every bone of
     * the rig as it is being edited, set in under its parent and marked when
     * it was added since the editor started, the selected one highlighted,
     * each with an eye that hides it, the bones under it and the vertices
     * they carry; the right panel holds the selected bone's name while it can still take
     * a new one, its parent, its bind position, rotation and size, the
     * stiffness, damping, gravity, drag and radius of the spring chain it
     * belongs to with a Yes or No for each collider the chain may rest
     * against, the colliders the bone carries with the selected one's shape,
     * radius, ends and chains, the tools that add, remove and mirror bones
     * and symmetrize the rig, and
     * the rig's history and file. Every value shown is read through
     * CharacterRigPropertyBranch, the same path that edits it.
     */

    // Internal
    private CharacterRigBranch characterRigBranch;
    private CharacterRigPropertyBranch characterRigPropertyBranch;
    private CharacterColliderBranch characterColliderBranch;
    private CharacterEditorManager characterEditorManager;

    // Scratch
    private StringBuilder labelScratchStringBuilder;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.labelScratchStringBuilder = new StringBuilder();
    }

    @Override
    protected void get() {

        this.characterRigBranch = get(CharacterRigBranch.class);
        this.characterRigPropertyBranch = get(CharacterRigPropertyBranch.class);
        this.characterColliderBranch = get(CharacterColliderBranch.class);
        this.characterEditorManager = get(CharacterEditorManager.class);
    }

    // List \\

    void addBoneRows(ObjectArrayList<CharacterViewRowStruct> rows) {

        rows.add(CharacterViewRowStruct.header(CharacterEditorSetting.CHARACTER_EDITOR_HEADER_BONES));

        for (int i = 0; i < characterRigBranch.getBoneCount(); i++)
            rows.add(CharacterViewRowStruct.eyeItem(
                    CharacterViewUtility.toKey(CharacterEditorSetting.CHARACTER_RIG_KEY_BONE, i),
                    toBoneLabel(i),
                    i == characterRigBranch.getSelectedBone(),
                    characterEditorManager.isBoneEyeOpen(characterRigBranch.getBoneName(i))));
    }

    private String toBoneLabel(int boneIndex) {

        labelScratchStringBuilder.setLength(0);

        for (int parent = characterRigBranch.getParent(boneIndex); parent != EngineSetting.INDEX_NOT_FOUND;
                parent = characterRigBranch.getParent(parent))
            labelScratchStringBuilder.append(CharacterEditorSetting.CHARACTER_RIG_INDENT);

        labelScratchStringBuilder.append(characterRigBranch.getBoneName(boneIndex));

        if (!characterRigBranch.isLoaded(boneIndex))
            labelScratchStringBuilder.append(CharacterEditorSetting.CHARACTER_RIG_ADDED_MARKER);

        return labelScratchStringBuilder.toString();
    }

    // Properties \\

    void buildPropertyRows(ObjectArrayList<CharacterViewRowStruct> rows) {

        int boneIndex = characterRigBranch.getSelectedBone();

        if (!characterRigBranch.hasRig() || boneIndex == EngineSetting.INDEX_NOT_FOUND) {
            rows.add(CharacterViewRowStruct.header(CharacterEditorSetting.CHARACTER_RIG_HEADER_NO_RIG));
            return;
        }

        rows.add(CharacterViewRowStruct.header(characterRigBranch.getBoneName(boneIndex)));

        if (characterRigBranch.canRename(boneIndex))
            rows.add(CharacterViewRowStruct.text(
                    CharacterEditorSetting.CHARACTER_RIG_KEY_NAME,
                    CharacterEditorSetting.CHARACTER_RIG_LABEL_NAME,
                    characterRigPropertyBranch.getValueText(CharacterEditorSetting.CHARACTER_RIG_KEY_NAME)));

        if (boneIndex > 0)
            rows.add(CharacterViewRowStruct.choice(
                    CharacterEditorSetting.CHARACTER_RIG_KEY_PARENT,
                    CharacterEditorSetting.CHARACTER_RIG_LABEL_PARENT,
                    characterRigPropertyBranch.getValueText(CharacterEditorSetting.CHARACTER_RIG_KEY_PARENT)));

        addAxes(
                rows, CharacterEditorSetting.CHARACTER_RIG_KEY_POSITION,
                CharacterEditorSetting.CHARACTER_EDITOR_LABEL_POSITION);
        addAxes(
                rows, CharacterEditorSetting.CHARACTER_RIG_KEY_ROTATION,
                CharacterEditorSetting.CHARACTER_EDITOR_LABEL_ROTATION);
        addAxes(
                rows, CharacterEditorSetting.CHARACTER_RIG_KEY_SIZE,
                CharacterEditorSetting.CHARACTER_EDITOR_LABEL_SIZE);
        addSliderRows(rows);
        addSpringRows(rows);
        addColliderRows(rows, boneIndex);
        addStructureRows(rows, boneIndex);
        addFileRows(rows);
    }

    private void addSliderRows(ObjectArrayList<CharacterViewRowStruct> rows) {

        rows.add(CharacterViewRowStruct.header(CharacterEditorSetting.CHARACTER_RIG_HEADER_SLIDERS));

        for (BoneSliderChannel channel : BoneSliderChannel.VALUES) {

            String key = CharacterViewUtility.toKey(CharacterEditorSetting.CHARACTER_RIG_KEY_SLIDER, channel.ordinal());

            rows.add(CharacterViewRowStruct.choice(
                    key,
                    LabelUtility.toWords(ArpgUtility.toEnumName(channel)),
                    characterRigPropertyBranch.getValueText(key)));
        }
    }

    private void addSpringRows(ObjectArrayList<CharacterViewRowStruct> rows) {

        int chainIndex = characterRigPropertyBranch.getSpringChain();

        if (chainIndex == EngineSetting.INDEX_NOT_FOUND)
            return;

        rows.add(CharacterViewRowStruct.header(
                CharacterEditorSetting.CHARACTER_RIG_HEADER_SPRING + characterRigBranch.getSpringName(chainIndex)));

        for (int i = 0; i < CharacterEditorSetting.CHARACTER_RIG_SPRING_FIELDS.length; i++) {

            String key = CharacterViewUtility.toKey(CharacterEditorSetting.CHARACTER_RIG_KEY_SPRING, i);

            rows.add(CharacterViewRowStruct.number(
                    key,
                    CharacterEditorSetting.CHARACTER_RIG_SPRING_LABELS[i],
                    characterRigPropertyBranch.getValueText(key)));
        }

        if (characterColliderBranch.getColliderCount() == 0)
            return;

        rows.add(CharacterViewRowStruct.header(CharacterEditorSetting.CHARACTER_RIG_HEADER_SPRING_COLLIDERS));

        for (int c = 0; c < characterColliderBranch.getColliderCount(); c++) {

            String key = CharacterViewUtility.toKey(CharacterEditorSetting.CHARACTER_RIG_KEY_SPRING_COLLIDER, c);

            rows.add(CharacterViewRowStruct.choice(
                    key,
                    characterColliderBranch.getColliderName(c),
                    characterRigPropertyBranch.getValueText(key)));
        }
    }

    private void addColliderRows(ObjectArrayList<CharacterViewRowStruct> rows, int boneIndex) {

        int selected = characterColliderBranch.getSelectedCollider();
        boolean listed = false;

        for (int c = 0; c < characterColliderBranch.getColliderCount(); c++) {

            if (characterColliderBranch.getColliderBone(c) != boneIndex)
                continue;

            if (!listed)
                rows.add(CharacterViewRowStruct.header(CharacterEditorSetting.CHARACTER_RIG_HEADER_COLLIDERS));

            listed = true;
            rows.add(CharacterViewRowStruct.item(
                    CharacterViewUtility.toKey(CharacterEditorSetting.CHARACTER_RIG_KEY_COLLIDER, c),
                    CharacterEditorSetting.CHARACTER_RIG_LABEL_COLLIDER + characterColliderBranch.getColliderName(c),
                    c == selected));
        }

        if (selected == EngineSetting.INDEX_NOT_FOUND || characterColliderBranch.getColliderBone(selected) != boneIndex)
            return;

        addColliderChoice(
                rows,
                CharacterEditorSetting.CHARACTER_RIG_KEY_COLLIDER_SHAPE,
                CharacterEditorSetting.CHARACTER_RIG_LABEL_SHAPE,
                selected);
        addColliderValue(rows, selected, CharacterEditorSetting.CHARACTER_RIG_COLLIDER_FIELD_RADIUS,
                CharacterEditorSetting.CHARACTER_RIG_LABEL_RADIUS);

        if (characterColliderBranch.isCapsule(selected)) {
            addColliderAxes(rows, selected, CharacterEditorSetting.CHARACTER_RIG_COLLIDER_FIELD_START,
                    CharacterEditorSetting.CHARACTER_RIG_LABEL_START);
            addColliderAxes(rows, selected, CharacterEditorSetting.CHARACTER_RIG_COLLIDER_FIELD_END,
                    CharacterEditorSetting.CHARACTER_RIG_LABEL_END);
        } else
            addColliderAxes(rows, selected, CharacterEditorSetting.CHARACTER_RIG_COLLIDER_FIELD_START,
                    CharacterEditorSetting.CHARACTER_RIG_LABEL_OFFSET);

        addColliderChoice(
                rows,
                CharacterEditorSetting.CHARACTER_RIG_KEY_COLLIDER_CHAINS,
                CharacterEditorSetting.CHARACTER_RIG_LABEL_CHAINS,
                selected);
    }

    private void addColliderChoice(ObjectArrayList<CharacterViewRowStruct> rows, String keyName, String label, int c) {

        String key = CharacterViewUtility.toKey(keyName, c);

        rows.add(CharacterViewRowStruct.choice(key, label, characterRigPropertyBranch.getValueText(key)));
    }

    private void addColliderAxes(ObjectArrayList<CharacterViewRowStruct> rows, int c, int field, String label) {
        for (int axis = 0; axis < CharacterEditorSetting.CHARACTER_VIEW_AXIS_LABELS.length; axis++)
            addColliderValue(
                    rows, c, field + axis,
                    label + CharacterEditorSetting.CHARACTER_VIEW_LABEL_SPACE
                            + CharacterEditorSetting.CHARACTER_VIEW_AXIS_LABELS[axis]);
    }

    private void addColliderValue(ObjectArrayList<CharacterViewRowStruct> rows, int c, int field, String label) {

        String key = CharacterViewUtility.toKey(
                CharacterEditorSetting.CHARACTER_RIG_KEY_COLLIDER_VALUE,
                c * CharacterEditorSetting.CHARACTER_RIG_COLLIDER_STRIDE + field);

        rows.add(CharacterViewRowStruct.number(key, label, characterRigPropertyBranch.getValueText(key)));
    }

    private void addStructureRows(ObjectArrayList<CharacterViewRowStruct> rows, int boneIndex) {

        rows.add(CharacterViewRowStruct.header(CharacterEditorSetting.CHARACTER_RIG_HEADER_STRUCTURE));
        addAction(
                rows, CharacterEditorSetting.CHARACTER_RIG_KEY_ADD_BONE,
                CharacterEditorSetting.CHARACTER_RIG_LABEL_ADD_BONE);

        if (characterRigBranch.canRename(boneIndex))
            addAction(
                    rows, CharacterEditorSetting.CHARACTER_RIG_KEY_REMOVE_BONE,
                    CharacterEditorSetting.CHARACTER_RIG_LABEL_REMOVE_BONE);

        if (characterRigPropertyBranch.isSided(boneIndex))
            addAction(
                    rows, CharacterEditorSetting.CHARACTER_RIG_KEY_MIRROR_BONE,
                    CharacterEditorSetting.CHARACTER_RIG_LABEL_MIRROR_BONE);

        addAction(rows, CharacterEditorSetting.CHARACTER_RIG_KEY_SYMMETRIZE_LEFT,
                CharacterEditorSetting.CHARACTER_RIG_LABEL_SYMMETRIZE_LEFT);
        addAction(rows, CharacterEditorSetting.CHARACTER_RIG_KEY_SYMMETRIZE_RIGHT,
                CharacterEditorSetting.CHARACTER_RIG_LABEL_SYMMETRIZE_RIGHT);
    }

    private void addFileRows(ObjectArrayList<CharacterViewRowStruct> rows) {

        rows.add(CharacterViewRowStruct.header(CharacterEditorSetting.CHARACTER_RIG_HEADER_FILE));
        addAction(
                rows, CharacterEditorSetting.CHARACTER_RIG_KEY_UNDO,
                CharacterEditorSetting.CHARACTER_EDITOR_LABEL_UNDO);
        addAction(
                rows, CharacterEditorSetting.CHARACTER_RIG_KEY_REDO,
                CharacterEditorSetting.CHARACTER_EDITOR_LABEL_REDO);
        addAction(rows, CharacterEditorSetting.CHARACTER_RIG_KEY_SAVE, CharacterEditorSetting.CHARACTER_RIG_LABEL_SAVE);
        addAction(
                rows, CharacterEditorSetting.CHARACTER_RIG_KEY_REVERT,
                CharacterEditorSetting.CHARACTER_RIG_LABEL_REVERT);
    }

    // Utility \\

    private void addAxes(ObjectArrayList<CharacterViewRowStruct> rows, String keyName, String label) {
        for (int axis = 0; axis < CharacterEditorSetting.CHARACTER_VIEW_AXIS_LABELS.length; axis++) {

            String key = CharacterViewUtility.toKey(keyName, axis);

            rows.add(
                    CharacterViewRowStruct.number(
                            key,
                            label + CharacterEditorSetting.CHARACTER_VIEW_LABEL_SPACE
                                    + CharacterEditorSetting.CHARACTER_VIEW_AXIS_LABELS[axis],
                            characterRigPropertyBranch.getValueText(key)));
        }
    }

    private void addAction(ObjectArrayList<CharacterViewRowStruct> rows, String key, String label) {
        rows.add(CharacterViewRowStruct.action(key, label));
    }
}
