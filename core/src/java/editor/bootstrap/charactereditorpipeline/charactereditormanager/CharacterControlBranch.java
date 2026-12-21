package editor.bootstrap.charactereditorpipeline.charactereditormanager;

import java.util.Arrays;
import java.util.function.Consumer;

import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.entitypipeline.bonecontrolmanager.BoneControlManager;
import editor.bootstrap.charactereditorpipeline.CharacterEditorSetting;
import editor.bootstrap.charactereditorpipeline.util.CharacterViewUtility;
import editor.bootstrap.infopipeline.InfoSetting;
import editor.bootstrap.infopipeline.infoentry.InfoEntryStruct;
import editor.bootstrap.infopipeline.infomanager.InfoManager;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.root.UtilityPackage.InternalException;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class CharacterControlBranch extends BranchPackage {

    /*
     * Owns the controls of the active race's rig as the Appearance rows
     * edit them: the rig's controls document (InfoManager's Bone Controls
     * entry named after the rig, made the first time a control is added),
     * the bone sliders picked to make the next control from, and every edit
     * of a control — added over the sliders picked, removed, a drive's
     * Increase flipped, a key set where the control stands. Every change,
     * made here or in the Info Panel, is handed to BoneControlManager and
     * the race's preview built again, so the preview shows the controls as
     * they now stand. Saving and reverting the character saves and reverts
     * the document with it.
     */

    // Internal
    private InfoManager infoManager;
    private BoneControlManager boneControlManager;
    private CharacterEditorManager characterEditorManager;

    // Picked
    private ObjectArrayList<String> pickedSliders;

    // Internal \\

    @Override
    protected void create() {

        // Picked
        this.pickedSliders = new ObjectArrayList<>();
    }

    @Override
    protected void get() {

        this.infoManager = get(InfoManager.class);
        this.boneControlManager = get(BoneControlManager.class);
        this.characterEditorManager = get(CharacterEditorManager.class);
    }

    // Entry \\

    void refreshEntry(InfoEntryStruct infoEntryStruct) {

        try {
            boneControlManager.updateBoneControls(infoEntryStruct.getEntryName(), infoEntryStruct.getArpg());
        } catch (InternalException e) {
            errorLog(e.getMessage());
            characterEditorManager.setStatusMessage(e.getMessage());
            return;
        }

        characterEditorManager.rebuildActivePreview();
    }

    private ArpgObjectStruct getControlsArpg() {

        String rigName = characterEditorManager.getActiveRigName();

        if (rigName == null)
            return null;

        InfoEntryStruct infoEntryStruct =
                infoManager.findEntry(InfoSetting.INFO_SCHEMA_BONE_CONTROLS, rigName, rigName);

        return infoEntryStruct != null ? infoEntryStruct.getArpg() : null;
    }

    private void editControls(Consumer<ArpgArrayStruct> editor) {

        String rigName = characterEditorManager.getActiveRigName();

        if (rigName == null)
            return;

        if (getControlsArpg() == null)
            infoManager.createDocument(InfoSetting.INFO_SCHEMA_BONE_CONTROLS, rigName, root -> {
            });

        infoManager.editEntry(InfoSetting.INFO_SCHEMA_BONE_CONTROLS, rigName, rigName, root -> editor.accept(
                CharacterViewUtility.requireArray(root, CharacterEditorSetting.CHARACTER_CONTROL_FIELD_CONTROLS)));
    }

    private void editDrive(String controlName, String sliderName, Consumer<ArpgObjectStruct> editor) {
        editControls(controls -> {

            ArpgObjectStruct drive = findDrive(controls, controlName, sliderName);

            if (drive != null)
                editor.accept(drive);
        });
    }

    private ArpgObjectStruct findDrive(ArpgArrayStruct controls, String controlName, String sliderName) {

        int controlIndex = findControl(controls, controlName);

        if (controlIndex == EngineSetting.INDEX_NOT_FOUND)
            return null;

        ArpgArrayStruct drives = controls.get(controlIndex).getAsObject()
                .getAsArray(CharacterEditorSetting.CHARACTER_CONTROL_FIELD_DRIVES);

        for (int i = 0; i < drives.size(); i++) {

            ArpgObjectStruct drive = drives.get(i).getAsObject();

            if (ArpgUtility.getString(
                    drive, CharacterEditorSetting.CHARACTER_CONTROL_FIELD_SLIDER, "").equals(sliderName))
                return drive;
        }

        return null;
    }

    private int findControl(ArpgArrayStruct controls, String controlName) {

        for (int i = 0; i < controls.size(); i++)
            if (ArpgUtility.getString(
                    controls.get(i).getAsObject(), CharacterEditorSetting.CHARACTER_CONTROL_FIELD_NAME,
                    "").equals(controlName))
                return i;

        return EngineSetting.INDEX_NOT_FOUND;
    }

    // Picked \\

    void togglePick(String sliderName) {

        if (!pickedSliders.remove(sliderName))
            pickedSliders.add(sliderName);

        characterEditorManager.notifyChanged();
    }

    boolean isPicked(String sliderName) {
        return pickedSliders.contains(sliderName);
    }

    // Controls \\

    void addControl(String groupName) {

        if (pickedSliders.size() < CharacterEditorSetting.CHARACTER_CONTROL_MIN_SLIDERS) {
            characterEditorManager.setStatusMessage(CharacterEditorSetting.CHARACTER_CONTROL_MESSAGE_PICK);
            return;
        }

        String controlName = resolveNewName();
        ArpgObjectStruct controlArpg = new ArpgObjectStruct();
        ArpgArrayStruct drivesArpg = new ArpgArrayStruct();

        for (int i = 0; i < pickedSliders.size(); i++) {

            ArpgObjectStruct driveArpg = new ArpgObjectStruct();

            driveArpg.addProperty(CharacterEditorSetting.CHARACTER_CONTROL_FIELD_SLIDER, pickedSliders.get(i));
            drivesArpg.add(driveArpg);
        }

        controlArpg.addProperty(CharacterEditorSetting.CHARACTER_CONTROL_FIELD_NAME, controlName);
        controlArpg.addProperty(CharacterEditorSetting.CHARACTER_CONTROL_FIELD_GROUP, groupName);
        controlArpg.add(CharacterEditorSetting.CHARACTER_CONTROL_FIELD_DRIVES, drivesArpg);

        editControls(controls -> controls.add(controlArpg));
        pickedSliders.clear();
        characterEditorManager.setStatusMessage(CharacterEditorSetting.CHARACTER_CONTROL_MESSAGE_ADDED + controlName);
    }

    private String resolveNewName() {

        ArpgObjectStruct controlsArpg = getControlsArpg();
        ArpgArrayStruct controls = controlsArpg != null
                && ArpgUtility.hasArray(controlsArpg, CharacterEditorSetting.CHARACTER_CONTROL_FIELD_CONTROLS)
                        ? controlsArpg.getAsArray(CharacterEditorSetting.CHARACTER_CONTROL_FIELD_CONTROLS)
                        : new ArpgArrayStruct();

        for (int n = 1;; n++) {

            String name = CharacterEditorSetting.CHARACTER_CONTROL_NEW_NAME + n;

            if (findControl(controls, name) == EngineSetting.INDEX_NOT_FOUND)
                return name;
        }
    }

    void removeControl(String controlName) {

        editControls(controls -> {

            int controlIndex = findControl(controls, controlName);

            if (controlIndex != EngineSetting.INDEX_NOT_FOUND)
                controls.remove(controlIndex);
        });

        characterEditorManager.setStatusMessage(CharacterEditorSetting.CHARACTER_CONTROL_MESSAGE_REMOVED + controlName);
    }

    // Drives \\

    void setIncrease(String controlName, String sliderName, boolean increase) {
        editDrive(controlName, sliderName, drive -> drive.addProperty(
                CharacterEditorSetting.CHARACTER_CONTROL_FIELD_INCREASE, increase));
    }

    void setKey(String controlName, String sliderName, float place, float share) {
        editDrive(controlName, sliderName, drive -> writeKeys(drive, placeKey(readKeys(drive), place, share)));
    }

    float[] placeKey(float[] keys, float place, float share) {

        int keyCount = keys.length / CharacterEditorSetting.CHARACTER_CONTROL_KEY_FLOATS;
        int nearest = EngineSetting.INDEX_NOT_FOUND;

        for (int k = 0; k < keyCount; k++)
            if (nearest == EngineSetting.INDEX_NOT_FOUND
                    || Math.abs(keys[k * CharacterEditorSetting.CHARACTER_CONTROL_KEY_FLOATS] - place)
                            < Math.abs(keys[nearest * CharacterEditorSetting.CHARACTER_CONTROL_KEY_FLOATS] - place))
                nearest = k;

        boolean onKey =
                nearest != EngineSetting.INDEX_NOT_FOUND
                        && Math.abs(
                                keys[nearest * CharacterEditorSetting.CHARACTER_CONTROL_KEY_FLOATS]
                                        - place) <= CharacterEditorSetting.CHARACTER_CONTROL_KEY_REACH;
        float[] placed = !onKey && keyCount < EntitySetting.BONE_CONTROL_MAX_KEYS
                ? Arrays.copyOf(keys, keys.length + CharacterEditorSetting.CHARACTER_CONTROL_KEY_FLOATS)
                : Arrays.copyOf(keys, keys.length);

        if (placed.length > keys.length)
            nearest = keyCount;

        placed[nearest * CharacterEditorSetting.CHARACTER_CONTROL_KEY_FLOATS] = place;
        placed[nearest * CharacterEditorSetting.CHARACTER_CONTROL_KEY_FLOATS + 1] = share;

        return sortKeys(placed);
    }

    float[] readKeys(ArpgObjectStruct drive) {

        if (!ArpgUtility.hasArray(drive, CharacterEditorSetting.CHARACTER_CONTROL_FIELD_KEYS))
            return new float[0];

        ArpgArrayStruct keysArpg = drive.getAsArray(CharacterEditorSetting.CHARACTER_CONTROL_FIELD_KEYS);
        float[] keys =
                new float[keysArpg.size() - keysArpg.size() % CharacterEditorSetting.CHARACTER_CONTROL_KEY_FLOATS];

        for (int i = 0; i < keys.length; i++)
            keys[i] = keysArpg.get(i).getAsFloat();

        return keys;
    }

    private float[] sortKeys(float[] keys) {

        for (int a = 0; a < keys.length / CharacterEditorSetting.CHARACTER_CONTROL_KEY_FLOATS; a++)
            for (int b = a + 1; b < keys.length / CharacterEditorSetting.CHARACTER_CONTROL_KEY_FLOATS; b++)
                if (keys[b * CharacterEditorSetting.CHARACTER_CONTROL_KEY_FLOATS]
                        < keys[a * CharacterEditorSetting.CHARACTER_CONTROL_KEY_FLOATS]) {
                    float place = keys[a * CharacterEditorSetting.CHARACTER_CONTROL_KEY_FLOATS];
                    float share = keys[a * CharacterEditorSetting.CHARACTER_CONTROL_KEY_FLOATS + 1];

                    keys[a * CharacterEditorSetting.CHARACTER_CONTROL_KEY_FLOATS] =
                            keys[b * CharacterEditorSetting.CHARACTER_CONTROL_KEY_FLOATS];
                    keys[a * CharacterEditorSetting.CHARACTER_CONTROL_KEY_FLOATS + 1] =
                            keys[b * CharacterEditorSetting.CHARACTER_CONTROL_KEY_FLOATS + 1];
                    keys[b * CharacterEditorSetting.CHARACTER_CONTROL_KEY_FLOATS] = place;
                    keys[b * CharacterEditorSetting.CHARACTER_CONTROL_KEY_FLOATS + 1] = share;
                }

        return keys;
    }

    private void writeKeys(ArpgObjectStruct drive, float[] keys) {

        ArpgArrayStruct keysArpg = new ArpgArrayStruct();

        for (float key : keys)
            keysArpg.add(CharacterViewUtility.round(key));

        drive.add(CharacterEditorSetting.CHARACTER_CONTROL_FIELD_KEYS, keysArpg);
    }

    // Files \\

    boolean save() {

        String rigName = characterEditorManager.getActiveRigName();

        if (rigName == null || !infoManager.isDocumentDirty(InfoSetting.INFO_SCHEMA_BONE_CONTROLS, rigName))
            return true;

        return infoManager.saveDocument(InfoSetting.INFO_SCHEMA_BONE_CONTROLS, rigName);
    }

    void revert() {

        String rigName = characterEditorManager.getActiveRigName();

        pickedSliders.clear();

        if (rigName != null && infoManager.isDocumentDirty(InfoSetting.INFO_SCHEMA_BONE_CONTROLS, rigName))
            infoManager.revertDocument(InfoSetting.INFO_SCHEMA_BONE_CONTROLS, rigName);
    }

    boolean isDirty() {

        String rigName = characterEditorManager.getActiveRigName();

        return rigName != null && infoManager.isDocumentDirty(InfoSetting.INFO_SCHEMA_BONE_CONTROLS, rigName);
    }
}
