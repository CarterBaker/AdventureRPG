package editor.bootstrap.animationeditorpipeline.animationeditormanager;

import application.bootstrap.animationpipeline.animation.AnimationChannel;
import application.bootstrap.geometrypipeline.rig.RigHandle;
import editor.bootstrap.animationeditorpipeline.AnimationEditorSetting;
import editor.bootstrap.animationeditorpipeline.animationdocument.AnimationDocumentInstance;
import editor.bootstrap.animationeditorpipeline.animationeditor.AnimationEditorChannel;
import editor.bootstrap.charactereditorpipeline.CharacterEditorSetting;
import editor.bootstrap.charactereditorpipeline.util.CharacterViewUtility;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.arpg.ArpgUtility;
import engine.util.mathematics.curves.CurveStruct;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class AnimationPropertyBranch extends BranchPackage {

    /*
     * The one place every value in the animation editor's panels is read,
     * stepped, typed, cycled or acted on, by the key its row carries. A bone's
     * pose at the playhead is its curves read there, exactly as the game
     * samples them, each axis it does not key at its default; its keys are
     * the moments any of its curves is keyed. Changing a value where the bone
     * has no key keys it there first, holding the pose it showed. Mirroring swaps every left bone
     * with its right and flips the pose across the body's middle.
     */

    // Internal
    private AnimationEditorManager animationEditorManager;
    private AnimationEditBranch animationEditBranch;

    // Internal \\

    @Override
    protected void get() {

        this.animationEditorManager = get(AnimationEditorManager.class);
        this.animationEditBranch = get(AnimationEditBranch.class);
    }

    // Selection \\

    void select(AnimationDocumentInstance animationDocumentInstance, String key) {
        if (CharacterViewUtility.getKeyName(key).equals(AnimationEditorSetting.ANIMATION_EDITOR_KEY_BONE))
            animationEditorManager.selectBone(CharacterViewUtility.getKeyIndex(key));
    }

    // Values \\

    String getValueText(AnimationDocumentInstance animationDocumentInstance, String key) {

        String keyName = CharacterViewUtility.getKeyName(key);
        AnimationEditorChannel channel = AnimationEditorChannel.fromField(keyName);

        if (channel != null)
            return animationDocumentInstance.hasRig()
                    ? CharacterViewUtility.formatNumber(getChannelValue(animationDocumentInstance, key))
                    : "";

        return switch (keyName) {
            case AnimationEditorSetting.ANIMATION_EDITOR_KEY_CHARACTER ->
                    animationEditorManager.getCharacterName() != null
                            ? animationEditorManager.getCharacterName()
                            : CharacterEditorSetting.CHARACTER_VIEW_NONE;
            case AnimationEditorSetting.ANIMATION_EDITOR_KEY_LOOP -> isLooping()
                    ? CharacterEditorSetting.CHARACTER_VIEW_YES
                    : CharacterEditorSetting.CHARACTER_VIEW_NO;
            default -> "";
        };
    }

    boolean isValueValid(AnimationDocumentInstance animationDocumentInstance, String key, String text) {
        return AnimationEditorChannel.fromField(CharacterViewUtility.getKeyName(key)) != null
                && animationDocumentInstance.hasRig()
                && CharacterViewUtility.isNumber(text);
    }

    void setValue(AnimationDocumentInstance animationDocumentInstance, String key, String text) {

        animationEditorManager.pause();
        writeComponent(animationDocumentInstance, key, CharacterViewUtility.parseNumber(text));
    }

    void step(AnimationDocumentInstance animationDocumentInstance, String key, int direction) {

        AnimationEditorChannel channel = AnimationEditorChannel.fromField(CharacterViewUtility.getKeyName(key));

        if (channel == null || !animationDocumentInstance.hasRig())
            return;

        animationEditorManager.pause();
        writeComponent(
                animationDocumentInstance, key,
                getChannelValue(animationDocumentInstance, key) + direction * channel.getStep());
    }

    private float getChannelValue(AnimationDocumentInstance animationDocumentInstance, String key) {

        AnimationEditorChannel channel = AnimationEditorChannel.fromField(CharacterViewUtility.getKeyName(key));
        float[] pose = samplePose(animationDocumentInstance, animationEditorManager.getSelectedBoneIndex());

        return pose[channel.toPoseIndex(CharacterViewUtility.getKeyIndex(key))];
    }

    private void writeComponent(AnimationDocumentInstance animationDocumentInstance, String key, float value) {

        AnimationEditorChannel channel = AnimationEditorChannel.fromField(CharacterViewUtility.getKeyName(key));
        int boneIndex = animationEditorManager.getSelectedBoneIndex();
        float written = channel == AnimationEditorChannel.SCALE
                ? Math.max(AnimationEditorSetting.ANIMATION_EDITOR_SCALE_MIN, value)
                : value;

        animationEditBranch.setKeyComponent(
                animationDocumentInstance,
                animationDocumentInstance.getRigHandle().getBone(boneIndex).getName(),
                animationEditorManager.getTime(),
                samplePose(animationDocumentInstance, boneIndex),
                channel.getChannel(),
                CharacterViewUtility.getKeyIndex(key),
                written);
    }

    // Pose \\

    float[] samplePose(AnimationDocumentInstance animationDocumentInstance, int boneIndex) {

        float[] pose = new float[AnimationEditorChannel.getPoseLength()];
        CurveStruct[] curves = animationEditBranch.findCurves(
                animationEditorManager.getClipArpg(),
                animationDocumentInstance.getRigHandle().getBone(boneIndex).getName());
        float time = animationEditorManager.getTime();

        for (int slot = 0; slot < pose.length; slot++)
            pose[slot] = curves != null && curves[slot] != null
                    ? (float) curves[slot].evaluate(time)
                    : AnimationChannel.fromSlot(slot).getDefaultValue();

        return pose;
    }

    private float[] mirrorPose(float[] pose) {

        float[] mirrored = pose.clone();
        int yaw = AnimationEditorChannel.ROTATION.toPoseIndex(EngineSetting.AXIS_Y);
        int roll = AnimationEditorChannel.ROTATION.toPoseIndex(EngineSetting.AXIS_Z);
        int sideways = AnimationEditorChannel.POSITION.toPoseIndex(EngineSetting.AXIS_X);

        mirrored[yaw] = -pose[yaw];
        mirrored[roll] = -pose[roll];
        mirrored[sideways] = -pose[sideways];

        return mirrored;
    }

    private boolean isRestPose(float[] pose) {

        for (AnimationEditorChannel channel : AnimationEditorChannel.VALUES)
            for (int axis = 0; axis < CharacterEditorSetting.CHARACTER_VIEW_AXIS_NAMES.length; axis++)
                if (CharacterViewUtility.round(pose[channel.toPoseIndex(axis)]) != channel.getDefaultValue())
                    return false;

        return true;
    }

    // Choices \\

    void cycle(AnimationDocumentInstance animationDocumentInstance, String key, int direction) {
        switch (CharacterViewUtility.getKeyName(key)) {
            case AnimationEditorSetting.ANIMATION_EDITOR_KEY_CHARACTER -> animationEditorManager.cycleCharacter(
                    direction);
            case AnimationEditorSetting.ANIMATION_EDITOR_KEY_LOOP -> animationEditBranch.setLoop(
                    animationDocumentInstance, !isLooping());
            default -> {
            }
        }
    }

    private boolean isLooping() {
        return ArpgUtility.getBoolean(
                animationEditorManager.getClipArpg(),
                AnimationEditorSetting.ANIMATION_EDITOR_FIELD_LOOP,
                false);
    }

    // Actions \\

    void act(AnimationDocumentInstance animationDocumentInstance, String key) {

        if (!animationDocumentInstance.hasRig())
            return;

        animationEditorManager.pause();

        switch (CharacterViewUtility.getKeyName(key)) {
            case AnimationEditorSetting.ANIMATION_EDITOR_KEY_ADD_KEY -> keyBones(
                    animationDocumentInstance, collectSelectedBone(animationDocumentInstance));
            case AnimationEditorSetting.ANIMATION_EDITOR_KEY_DELETE_KEY -> deleteKey(animationDocumentInstance);
            case AnimationEditorSetting.ANIMATION_EDITOR_KEY_PREVIOUS_KEY -> jumpToKey(animationDocumentInstance, -1);
            case AnimationEditorSetting.ANIMATION_EDITOR_KEY_NEXT_KEY -> jumpToKey(animationDocumentInstance, 1);
            case AnimationEditorSetting.ANIMATION_EDITOR_KEY_KEY_EARLIER -> moveKey(animationDocumentInstance, -1);
            case AnimationEditorSetting.ANIMATION_EDITOR_KEY_KEY_LATER -> moveKey(animationDocumentInstance, 1);
            case AnimationEditorSetting.ANIMATION_EDITOR_KEY_KEY_POSE -> keyBones(
                    animationDocumentInstance, collectKeyedBones(animationDocumentInstance));
            case AnimationEditorSetting.ANIMATION_EDITOR_KEY_COPY_POSE -> copyPose(animationDocumentInstance);
            case AnimationEditorSetting.ANIMATION_EDITOR_KEY_PASTE_POSE -> pastePose(animationDocumentInstance);
            case AnimationEditorSetting.ANIMATION_EDITOR_KEY_MIRROR_POSE -> mirrorPose(animationDocumentInstance);
            default -> {
            }
        }
    }

    private void keyBones(AnimationDocumentInstance animationDocumentInstance, ObjectArrayList<String> boneNames) {

        RigHandle rigHandle = animationDocumentInstance.getRigHandle();
        ObjectArrayList<float[]> poses = new ObjectArrayList<>(boneNames.size());

        for (int i = 0; i < boneNames.size(); i++)
            poses.add(samplePose(animationDocumentInstance, rigHandle.getBoneIndex(boneNames.get(i))));

        animationEditBranch.writeKeys(animationDocumentInstance, boneNames, animationEditorManager.getTime(), poses);
    }

    private void deleteKey(AnimationDocumentInstance animationDocumentInstance) {

        String boneName = animationDocumentInstance.getRigHandle().getBone(
                animationEditorManager.getSelectedBoneIndex()).getName();
        FloatArrayList keyTimes = collectKeyTimes(boneName);
        int keyIndex = animationEditBranch.findKeyIndex(keyTimes, animationEditorManager.getTime());

        if (keyIndex != EngineSetting.INDEX_NOT_FOUND)
            animationEditBranch.deleteKey(animationDocumentInstance, boneName, keyTimes.getFloat(keyIndex));
    }

    private void jumpToKey(AnimationDocumentInstance animationDocumentInstance, int direction) {

        FloatArrayList keyTimes = collectKeyTimes(
                animationDocumentInstance.getRigHandle().getBone(
                        animationEditorManager.getSelectedBoneIndex()).getName());
        float time = animationEditorManager.getTime();
        float target = Float.NaN;

        for (int i = 0; i < keyTimes.size(); i++) {

            float keyTime = keyTimes.getFloat(i);
            boolean beyond = direction < 0
                    ? keyTime < time - AnimationEditorSetting.ANIMATION_EDITOR_KEY_EPSILON
                    : keyTime > time + AnimationEditorSetting.ANIMATION_EDITOR_KEY_EPSILON;

            if (beyond && (Float.isNaN(target) || (direction < 0 ? keyTime > target : keyTime < target)))
                target = keyTime;
        }

        if (!Float.isNaN(target))
            animationEditorManager.setTime(target);
    }

    private void moveKey(AnimationDocumentInstance animationDocumentInstance, int direction) {

        String boneName = animationDocumentInstance.getRigHandle().getBone(
                animationEditorManager.getSelectedBoneIndex()).getName();
        FloatArrayList keyTimes = collectKeyTimes(boneName);
        int keyIndex = animationEditBranch.findKeyIndex(keyTimes, animationEditorManager.getTime());

        if (keyIndex == EngineSetting.INDEX_NOT_FOUND)
            return;

        float frame = 1f / AnimationEditorSetting.ANIMATION_EDITOR_FRAME_RATE;
        float epsilon = AnimationEditorSetting.ANIMATION_EDITOR_KEY_EPSILON;
        float keyTime = keyTimes.getFloat(keyIndex);
        float time = CharacterViewUtility.round(keyTime + direction * frame);
        boolean afterPrevious = keyIndex == 0 || time > keyTimes.getFloat(keyIndex - 1) + epsilon;
        boolean beforeNext = keyIndex == keyTimes.size() - 1 || time < keyTimes.getFloat(keyIndex + 1) - epsilon;

        if (time < 0f || !afterPrevious || !beforeNext)
            return;

        animationEditBranch.setKeyTime(animationDocumentInstance, boneName, keyTime, time);
        animationEditorManager.setTime(time);
    }

    private void copyPose(AnimationDocumentInstance animationDocumentInstance) {

        RigHandle rigHandle = animationDocumentInstance.getRigHandle();
        ObjectArrayList<float[]> poses = new ObjectArrayList<>(rigHandle.getBoneCount());

        for (int i = 0; i < rigHandle.getBoneCount(); i++)
            poses.add(samplePose(animationDocumentInstance, i));

        animationEditorManager.setClipboard(rigHandle, poses);
        animationEditorManager.setStatusMessage(AnimationEditorSetting.ANIMATION_EDITOR_MESSAGE_POSE_COPIED);
    }

    private void pastePose(AnimationDocumentInstance animationDocumentInstance) {

        RigHandle rigHandle = animationDocumentInstance.getRigHandle();

        if (!animationEditorManager.hasClipboard(rigHandle))
            return;

        ObjectArrayList<float[]> clipboard = animationEditorManager.getClipboardPoses();
        ObjectArrayList<String> boneNames = new ObjectArrayList<>();
        ObjectArrayList<float[]> poses = new ObjectArrayList<>();

        for (int i = 0; i < rigHandle.getBoneCount(); i++) {

            String boneName = rigHandle.getBone(i).getName();

            if (!isRestPose(clipboard.get(i)) || isKeyed(boneName)) {
                boneNames.add(boneName);
                poses.add(clipboard.get(i));
            }
        }

        animationEditBranch.writeKeys(animationDocumentInstance, boneNames, animationEditorManager.getTime(), poses);
    }

    private void mirrorPose(AnimationDocumentInstance animationDocumentInstance) {

        RigHandle rigHandle = animationDocumentInstance.getRigHandle();
        ObjectArrayList<float[]> sampled = new ObjectArrayList<>(rigHandle.getBoneCount());
        ObjectArrayList<String> boneNames = new ObjectArrayList<>();
        ObjectArrayList<float[]> poses = new ObjectArrayList<>();

        for (int i = 0; i < rigHandle.getBoneCount(); i++)
            sampled.add(samplePose(animationDocumentInstance, i));

        for (int i = 0; i < rigHandle.getBoneCount(); i++) {

            String boneName = rigHandle.getBone(i).getName();
            int partner = resolveMirrorBone(rigHandle, i);

            if (!isKeyed(boneName) && !isKeyed(rigHandle.getBone(partner).getName()))
                continue;

            boneNames.add(boneName);
            poses.add(mirrorPose(sampled.get(partner)));
        }

        animationEditBranch.writeKeys(animationDocumentInstance, boneNames, animationEditorManager.getTime(), poses);
    }

    private int resolveMirrorBone(RigHandle rigHandle, int boneIndex) {

        String boneName = rigHandle.getBone(boneIndex).getName();
        String partnerName = swapSuffix(
                boneName,
                AnimationEditorSetting.ANIMATION_EDITOR_LEFT_SUFFIX,
                AnimationEditorSetting.ANIMATION_EDITOR_RIGHT_SUFFIX);

        if (partnerName == null)
            partnerName = swapSuffix(
                    boneName,
                    AnimationEditorSetting.ANIMATION_EDITOR_RIGHT_SUFFIX,
                    AnimationEditorSetting.ANIMATION_EDITOR_LEFT_SUFFIX);

        return partnerName != null && rigHandle.hasBone(partnerName) ? rigHandle.getBoneIndex(partnerName) : boneIndex;
    }

    private String swapSuffix(String boneName, String suffix, String replacement) {
        return boneName.endsWith(suffix)
                ? boneName.substring(0, boneName.length() - suffix.length()) + replacement
                : null;
    }

    // Keys \\

    private ObjectArrayList<String> collectSelectedBone(AnimationDocumentInstance animationDocumentInstance) {

        ObjectArrayList<String> boneNames = new ObjectArrayList<>(1);

        boneNames.add(
                animationDocumentInstance.getRigHandle().getBone(
                        animationEditorManager.getSelectedBoneIndex()).getName());

        return boneNames;
    }

    private ObjectArrayList<String> collectKeyedBones(AnimationDocumentInstance animationDocumentInstance) {

        RigHandle rigHandle = animationDocumentInstance.getRigHandle();
        ObjectArrayList<String> boneNames = new ObjectArrayList<>();

        for (int i = 0; i < rigHandle.getBoneCount(); i++) {

            String boneName = rigHandle.getBone(i).getName();

            if (isKeyed(boneName) || i == animationEditorManager.getSelectedBoneIndex())
                boneNames.add(boneName);
        }

        return boneNames;
    }

    boolean isKeyed(String boneName) {
        return animationEditBranch.isKeyed(animationEditorManager.getClipArpg(), boneName);
    }

    int getKeyCount(String boneName) {
        return collectKeyTimes(boneName).size();
    }

    int findKeyIndexAt(AnimationDocumentInstance animationDocumentInstance, int boneIndex) {
        return animationEditBranch.findKeyIndex(
                collectKeyTimes(animationDocumentInstance.getRigHandle().getBone(boneIndex).getName()),
                animationEditorManager.getTime());
    }

    private FloatArrayList collectKeyTimes(String boneName) {
        return animationEditBranch.collectKeyTimes(animationEditorManager.getClipArpg(), boneName);
    }
}
