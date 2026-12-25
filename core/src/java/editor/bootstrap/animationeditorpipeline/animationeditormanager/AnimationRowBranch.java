package editor.bootstrap.animationeditorpipeline.animationeditormanager;

import application.bootstrap.geometrypipeline.rig.RigHandle;
import editor.bootstrap.animationeditorpipeline.AnimationEditorSetting;
import editor.bootstrap.animationeditorpipeline.animationdocument.AnimationDocumentInstance;
import editor.bootstrap.animationeditorpipeline.animationeditor.AnimationEditorChannel;
import editor.bootstrap.charactereditorpipeline.CharacterEditorSetting;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterViewRowStruct;
import editor.bootstrap.charactereditorpipeline.util.CharacterViewUtility;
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

    // Internal \\

    @Override
    protected void get() {

        this.animationEditorManager = get(AnimationEditorManager.class);
        this.animationPropertyBranch = get(AnimationPropertyBranch.class);
    }

    // Clip \\

    void buildClipRows(
            AnimationDocumentInstance animationDocumentInstance,
            ObjectArrayList<CharacterViewRowStruct> rows) {

        RigHandle rigHandle = animationDocumentInstance.getRigHandle();

        rows.add(CharacterViewRowStruct.header(AnimationEditorSetting.ANIMATION_EDITOR_HEADER_CLIP));
        addChoice(animationDocumentInstance, rows, AnimationEditorSetting.ANIMATION_EDITOR_KEY_CHARACTER,
                AnimationEditorSetting.ANIMATION_EDITOR_LABEL_CHARACTER);
        rows.add(CharacterViewRowStruct.text(
                AnimationEditorSetting.ANIMATION_EDITOR_KEY_RIG,
                AnimationEditorSetting.ANIMATION_EDITOR_LABEL_RIG,
                rigHandle != null ? rigHandle.getRigName() : CharacterEditorSetting.CHARACTER_VIEW_NONE));
        rows.add(
                CharacterViewRowStruct.text(
                        AnimationEditorSetting.ANIMATION_EDITOR_KEY_LENGTH,
                        AnimationEditorSetting.ANIMATION_EDITOR_LABEL_LENGTH,
                        CharacterViewUtility.formatNumber(animationDocumentInstance.getDuration())
                                + AnimationEditorSetting.ANIMATION_EDITOR_TIME_SUFFIX));
        addChoice(
                animationDocumentInstance, rows, AnimationEditorSetting.ANIMATION_EDITOR_KEY_LOOP,
                AnimationEditorSetting.ANIMATION_EDITOR_LABEL_LOOP);
    }

    // Picks \\

    void buildPickRows(
            ObjectArrayList<String> clipNames,
            String openClipName,
            ObjectArrayList<CharacterViewRowStruct> rows) {

        if (animationEditorManager.getCharacterRig() == null) {
            rows.add(CharacterViewRowStruct.header(AnimationEditorSetting.ANIMATION_EDITOR_PALETTE_NO_CHARACTER));
            return;
        }

        if (clipNames.isEmpty()) {
            rows.add(CharacterViewRowStruct.header(AnimationEditorSetting.ANIMATION_EDITOR_PALETTE_NO_ANIMATIONS));
            return;
        }

        String folder = null;

        for (int i = 0; i < clipNames.size(); i++) {

            String clipName = clipNames.get(i);
            int split = clipName.lastIndexOf(CharacterEditorSetting.CHARACTER_VIEW_RESOURCE_SEPARATOR);
            String clipFolder = split >= 0
                    ? clipName.substring(0, split)
                    : AnimationEditorSetting.ANIMATION_EDITOR_HEADER_ROOT_FOLDER;

            if (!clipFolder.equals(folder)) {
                folder = clipFolder;
                rows.add(CharacterViewRowStruct.header(folder));
            }

            rows.add(CharacterViewRowStruct.item(
                    CharacterViewUtility.toKey(AnimationEditorSetting.ANIMATION_EDITOR_KEY_CLIP, i),
                    clipName.substring(split + 1),
                    clipName.equals(openClipName)));
        }
    }

    // Properties \\

    void buildPropertyRows(
            AnimationDocumentInstance animationDocumentInstance,
            ObjectArrayList<CharacterViewRowStruct> rows) {

        RigHandle rigHandle = animationDocumentInstance.getRigHandle();

        if (rigHandle == null) {
            rows.add(CharacterViewRowStruct.header(AnimationEditorSetting.ANIMATION_EDITOR_STATUS_NO_RIG));
            return;
        }

        int boneIndex = animationEditorManager.getSelectedBoneIndex();

        rows.add(CharacterViewRowStruct.header(rigHandle.getBone(boneIndex).getName()));
        addKeyRow(animationDocumentInstance, rows, boneIndex);

        for (AnimationEditorChannel channel : AnimationEditorChannel.VALUES) {

            rows.add(CharacterViewRowStruct.header(channel.getLabel()));

            for (int axis = 0; axis < CharacterEditorSetting.CHARACTER_VIEW_AXIS_LABELS.length; axis++) {

                String key = CharacterViewUtility.toKey(channel.getField(), axis);

                rows.add(CharacterViewRowStruct.number(
                        key,
                        CharacterEditorSetting.CHARACTER_VIEW_AXIS_LABELS[axis],
                        animationPropertyBranch.getValueText(animationDocumentInstance, key)));
            }
        }
    }

    private void addKeyRow(
            AnimationDocumentInstance animationDocumentInstance,
            ObjectArrayList<CharacterViewRowStruct> rows,
            int boneIndex) {

        int keyIndex = animationPropertyBranch.findKeyIndexAt(animationDocumentInstance, boneIndex);
        String time = CharacterViewUtility.formatNumber(animationEditorManager.getTime())
                + AnimationEditorSetting.ANIMATION_EDITOR_TIME_SUFFIX;

        rows.add(CharacterViewRowStruct.header(keyIndex == EngineSetting.INDEX_NOT_FOUND
                ? AnimationEditorSetting.ANIMATION_EDITOR_HEADER_NO_KEY + time
                : AnimationEditorSetting.ANIMATION_EDITOR_HEADER_KEY + (keyIndex + 1)
                        + CharacterEditorSetting.CHARACTER_VIEW_COUNT_SEPARATOR
                        + animationPropertyBranch.getKeyCount(
                                animationDocumentInstance.getRigHandle().getBone(boneIndex).getName())
                        + AnimationEditorSetting.ANIMATION_EDITOR_KEY_AT + time));
    }

    // Utility \\

    private void addChoice(
            AnimationDocumentInstance animationDocumentInstance,
            ObjectArrayList<CharacterViewRowStruct> rows,
            String key,
            String label) {
        rows.add(
                CharacterViewRowStruct.choice(
                        key, label, animationPropertyBranch.getValueText(animationDocumentInstance, key)));
    }
}
