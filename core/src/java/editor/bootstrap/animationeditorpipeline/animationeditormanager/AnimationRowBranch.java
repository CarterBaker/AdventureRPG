package editor.bootstrap.animationeditorpipeline.animationeditormanager;

import application.bootstrap.geometrypipeline.rig.RigHandle;
import editor.bootstrap.animationeditorpipeline.animationdocument.AnimationDocumentInstance;
import editor.bootstrap.animationeditorpipeline.util.AnimationEditorChannel;
import editor.runtime.characterview.panel.CharacterViewRowStruct;
import editor.runtime.characterview.util.CharacterViewUtility;
import editor.runtime.EditorSetting;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class AnimationRowBranch extends BranchPackage {

    /*
     * Lists the animation editor's rows. The Properties tab holds first the
     * selected bone at the playhead — its key there or the way to make one,
     * its rotation, position and scale — and the pose tools that work on
     * every bone at once, then the clip's character, rig, length and
     * looping. The Palette tab lists every clip posed on the character's rig
     * under a folding header for each folder they lie in, the one open
     * marked. Every value shown is read through AnimationPropertyBranch, the
     * same path that edits it.
     */

    // Internal
    private AnimationEditorManager animationEditorManager;
    private AnimationPropertyBranch animationPropertyBranch;

    // Base \\

    @Override
    protected void get() {
        this.animationEditorManager = get(AnimationEditorManager.class);
        this.animationPropertyBranch = get(AnimationPropertyBranch.class);
    }

    // Clip \\

    // The clip's settings, as the Properties tab lists them: the character it plays on, the rig it keys, how long it
    // runs and whether it loops
    void buildClipRows(AnimationDocumentInstance document, ObjectArrayList<CharacterViewRowStruct> rows) {

        RigHandle rigHandle = document.getRigHandle();

        rows.add(CharacterViewRowStruct.header(EditorSetting.ANIMATION_EDITOR_HEADER_CLIP));
        addChoice(document, rows, EditorSetting.ANIMATION_EDITOR_KEY_CHARACTER,
                EditorSetting.ANIMATION_EDITOR_LABEL_CHARACTER);
        rows.add(CharacterViewRowStruct.text(
                EditorSetting.ANIMATION_EDITOR_KEY_RIG,
                EditorSetting.ANIMATION_EDITOR_LABEL_RIG,
                rigHandle != null ? rigHandle.getRigName() : EditorSetting.CHARACTER_VIEW_NONE));
        rows.add(CharacterViewRowStruct.text(
                EditorSetting.ANIMATION_EDITOR_KEY_LENGTH,
                EditorSetting.ANIMATION_EDITOR_LABEL_LENGTH,
                CharacterViewUtility.formatNumber(document.getDuration()) + EditorSetting.ANIMATION_EDITOR_TIME_SUFFIX));
        addChoice(document, rows, EditorSetting.ANIMATION_EDITOR_KEY_LOOP, EditorSetting.ANIMATION_EDITOR_LABEL_LOOP);
    }

    // Picks \\

    // Every clip posed on the rig of the character chosen, as the Palette tab lists them: a folding header for each
    // folder they lie in, then its clips by name, the one open marked; each row's key names the clip's place in the
    // list handed in
    void buildPickRows(
            ObjectArrayList<String> clipNames,
            String openClipName,
            ObjectArrayList<CharacterViewRowStruct> rows) {

        if (animationEditorManager.getCharacterRig() == null) {
            rows.add(CharacterViewRowStruct.header(EditorSetting.ANIMATION_EDITOR_PALETTE_NO_CHARACTER));
            return;
        }

        if (clipNames.isEmpty()) {
            rows.add(CharacterViewRowStruct.header(EditorSetting.ANIMATION_EDITOR_PALETTE_NO_ANIMATIONS));
            return;
        }

        String folder = null;

        for (int i = 0; i < clipNames.size(); i++) {

            String clipName = clipNames.get(i);
            int split = clipName.lastIndexOf(EditorSetting.CHARACTER_VIEW_RESOURCE_SEPARATOR);
            String clipFolder = split >= 0
                    ? clipName.substring(0, split)
                    : EditorSetting.ANIMATION_EDITOR_HEADER_ROOT_FOLDER;

            if (!clipFolder.equals(folder)) {
                folder = clipFolder;
                rows.add(CharacterViewRowStruct.header(folder));
            }

            rows.add(CharacterViewRowStruct.item(
                    CharacterViewUtility.toKey(EditorSetting.ANIMATION_EDITOR_KEY_CLIP, i),
                    clipName.substring(split + 1),
                    clipName.equals(openClipName)));
        }
    }

    // Properties \\

    void buildPropertyRows(AnimationDocumentInstance document, ObjectArrayList<CharacterViewRowStruct> rows) {

        RigHandle rigHandle = document.getRigHandle();

        if (rigHandle == null) {
            rows.add(CharacterViewRowStruct.header(EditorSetting.ANIMATION_EDITOR_STATUS_NO_RIG));
            return;
        }

        int boneIndex = animationEditorManager.getSelectedBoneIndex();

        rows.add(CharacterViewRowStruct.header(rigHandle.getBone(boneIndex).getName()));
        addKeyRows(document, rows, boneIndex);

        for (AnimationEditorChannel channel : AnimationEditorChannel.VALUES) {

            rows.add(CharacterViewRowStruct.header(channel.getLabel()));

            for (int axis = 0; axis < EditorSetting.CHARACTER_VIEW_AXIS_LABELS.length; axis++) {

                String key = CharacterViewUtility.toKey(channel.getField(), axis);

                rows.add(CharacterViewRowStruct.number(
                        key,
                        EditorSetting.CHARACTER_VIEW_AXIS_LABELS[axis],
                        animationPropertyBranch.getValueText(document, key)));
            }
        }

        addPoseRows(rigHandle, rows);
    }

    private void addKeyRows(
            AnimationDocumentInstance document,
            ObjectArrayList<CharacterViewRowStruct> rows,
            int boneIndex) {

        int keyIndex = animationPropertyBranch.findKeyIndexAt(document, boneIndex);
        String time = CharacterViewUtility.formatNumber(animationEditorManager.getTime())
                + EditorSetting.ANIMATION_EDITOR_TIME_SUFFIX;

        if (keyIndex == EngineSetting.INDEX_NOT_FOUND) {
            rows.add(CharacterViewRowStruct.header(EditorSetting.ANIMATION_EDITOR_HEADER_NO_KEY + time));
            rows.add(CharacterViewRowStruct.action(
                    EditorSetting.ANIMATION_EDITOR_KEY_ADD_KEY,
                    EditorSetting.ANIMATION_EDITOR_LABEL_ADD_KEY));
        } else {
            rows.add(CharacterViewRowStruct.header(EditorSetting.ANIMATION_EDITOR_HEADER_KEY + (keyIndex + 1)
                    + EditorSetting.CHARACTER_VIEW_COUNT_SEPARATOR
                    + animationPropertyBranch.getKeyCount(document.getRigHandle().getBone(boneIndex).getName())
                    + EditorSetting.ANIMATION_EDITOR_KEY_AT + time));
            rows.add(CharacterViewRowStruct.action(
                    EditorSetting.ANIMATION_EDITOR_KEY_DELETE_KEY,
                    EditorSetting.ANIMATION_EDITOR_LABEL_DELETE_KEY));
            rows.add(CharacterViewRowStruct.action(
                    EditorSetting.ANIMATION_EDITOR_KEY_KEY_EARLIER,
                    EditorSetting.ANIMATION_EDITOR_LABEL_KEY_EARLIER));
            rows.add(CharacterViewRowStruct.action(
                    EditorSetting.ANIMATION_EDITOR_KEY_KEY_LATER,
                    EditorSetting.ANIMATION_EDITOR_LABEL_KEY_LATER));
        }

        rows.add(CharacterViewRowStruct.action(
                EditorSetting.ANIMATION_EDITOR_KEY_PREVIOUS_KEY,
                EditorSetting.ANIMATION_EDITOR_LABEL_PREVIOUS_KEY));
        rows.add(CharacterViewRowStruct.action(
                EditorSetting.ANIMATION_EDITOR_KEY_NEXT_KEY,
                EditorSetting.ANIMATION_EDITOR_LABEL_NEXT_KEY));
    }

    private void addPoseRows(RigHandle rigHandle, ObjectArrayList<CharacterViewRowStruct> rows) {

        rows.add(CharacterViewRowStruct.header(EditorSetting.ANIMATION_EDITOR_HEADER_POSE));
        rows.add(CharacterViewRowStruct.action(
                EditorSetting.ANIMATION_EDITOR_KEY_KEY_POSE,
                EditorSetting.ANIMATION_EDITOR_LABEL_KEY_POSE));
        rows.add(CharacterViewRowStruct.action(
                EditorSetting.ANIMATION_EDITOR_KEY_COPY_POSE,
                EditorSetting.ANIMATION_EDITOR_LABEL_COPY_POSE));

        if (animationEditorManager.hasClipboard(rigHandle))
            rows.add(CharacterViewRowStruct.action(
                    EditorSetting.ANIMATION_EDITOR_KEY_PASTE_POSE,
                    EditorSetting.ANIMATION_EDITOR_LABEL_PASTE_POSE));

        rows.add(CharacterViewRowStruct.action(
                EditorSetting.ANIMATION_EDITOR_KEY_MIRROR_POSE,
                EditorSetting.ANIMATION_EDITOR_LABEL_MIRROR_POSE));
    }

    // Utility \\

    private void addChoice(
            AnimationDocumentInstance document,
            ObjectArrayList<CharacterViewRowStruct> rows,
            String key,
            String label) {

        rows.add(CharacterViewRowStruct.choice(key, label, animationPropertyBranch.getValueText(document, key)));
    }
}
