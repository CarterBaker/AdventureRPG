package application.bootstrap.animationpipeline.animationmanager;

import java.io.File;

import application.bootstrap.animationpipeline.AnimationSetting;
import application.bootstrap.animationpipeline.animation.AnimationClipHandle;
import application.bootstrap.geometrypipeline.rig.RigHandle;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.registry.RegistryUtility;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class AnimationManager extends ManagerPackage {

    /*
     * Owns the animation clip palette for the engine lifetime. A clip is a
     * self-contained, rig-bound track set — runtime playback position lives
     * on each entity's AnimationStateHandle, never here. Clip IDs are
     * assigned in registration order. Auto-triggers an on-demand load via
     * AnimationLoader on a name-based cache miss. A clip kept in a poses
     * folder (humanoid/poses/Kneeling) is a still a rig can hold, and
     * collectPoseClips() lists those made for one rig, so every race and
     * species holds only the poses made for its own body.
     */

    // Palette
    private Object2IntOpenHashMap<String> clipName2ClipID;
    private ObjectArrayList<AnimationClipHandle> clipID2ClipHandle;

    // Internal \\

    @Override
    protected void create() {

        // Palette
        this.clipName2ClipID = RegistryUtility.createNameIndex();
        this.clipID2ClipHandle = RegistryUtility.createPalette();
        create(AnimationLoader.class);
    }

    // Management \\

    void addClip(String clipName, AnimationClipHandle animationClipHandle) {
        RegistryUtility.registerHandle(
                clipName2ClipID, clipID2ClipHandle, clipName, animationClipHandle,
                EngineSetting.REGISTRY_SHORT_ID_COUNT);
    }

    // On-Demand \\

    public void addAnimationFile(String name, File file) {
        ((AnimationLoader) internalLoader).registerFile(name, file);
    }

    // Preview \\

    public AnimationClipHandle buildPreviewClip(String clipName, ArpgObjectStruct clipArpg) {
        return ((AnimationLoader) internalLoader).buildPreview(clipName, clipArpg);
    }

    public void updateClip(String clipName, ArpgObjectStruct clipArpg) {
        if (hasClip(clipName))
            getClipHandleFromClipName(clipName).constructor(buildPreviewClip(clipName, clipArpg).getClipData());
    }

    // Accessible \\

    public boolean hasClip(String clipName) {
        return RegistryUtility.getHandle(clipName2ClipID, clipID2ClipHandle, clipName) != null;
    }

    public short getClipIDFromClipName(String clipName) {

        if (!hasClip(clipName))
            ((AnimationLoader) internalLoader).request(clipName);

        if (!hasClip(clipName))
            throwException("Animation clip could not be loaded: \"" + clipName + "\"");

        return (short) clipName2ClipID.getInt(clipName);
    }

    public AnimationClipHandle getClipHandleFromClipID(short clipID) {
        return RegistryUtility.getHandle(clipID2ClipHandle, clipID);
    }

    public AnimationClipHandle getClipHandleFromClipName(String clipName) {
        return getClipHandleFromClipID(getClipIDFromClipName(clipName));
    }

    public void collectPoseClips(RigHandle rigHandle, ObjectArrayList<AnimationClipHandle> out) {

        out.clear();

        for (int i = 1; i < clipID2ClipHandle.size(); i++) {

            AnimationClipHandle animationClipHandle = clipID2ClipHandle.get(i);

            if (animationClipHandle != null && animationClipHandle.getRigHandle() == rigHandle
                    && isPoseClip(animationClipHandle.getClipName()))
                out.add(animationClipHandle);
        }

        out.sort((a, b) -> a.getClipName().compareToIgnoreCase(b.getClipName()));
    }

    private boolean isPoseClip(String clipName) {
        return clipName.startsWith(AnimationSetting.ANIMATION_POSE_FOLDER + EngineSetting.PATH_SEPARATOR)
                || clipName.contains(EngineSetting.PATH_SEPARATOR + AnimationSetting.ANIMATION_POSE_FOLDER
                        + EngineSetting.PATH_SEPARATOR);
    }
}
