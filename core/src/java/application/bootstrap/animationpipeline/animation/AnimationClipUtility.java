package application.bootstrap.animationpipeline.animation;

import engine.root.EngineSetting;
import engine.root.EngineUtility;
import engine.util.mathematics.vectors.Vector3;

public class AnimationClipUtility extends EngineUtility {

    /*
     * Stateless sampling of a clip's bone tracks, shared by every pose the
     * engine strikes and every editor that reads a clip back. A track is
     * sampled at a phase of the clip from the curve of each axis of each
     * channel, as offsets from the bind pose; a looping clip's curves run
     * round their seam, and a one-shot's ease into its holds. An axis with
     * no curve holds its channel's default, and a bone with no track samples
     * as no offset. A morph curve is sampled the same way, holding past
     * either end. Writes into caller-owned
     * vectors, so sampling never allocates.
     */

    // Sampling \\

    public static float sampleMorph(AnimationClipHandle animationClipHandle, int trackIndex, float phase) {
        return (float) animationClipHandle.getMorphTrack(trackIndex).getCurve()
                .evaluate(phase * animationClipHandle.getDuration());
    }

    public static void sampleClip(
            AnimationClipHandle animationClipHandle,
            float phase,
            int boneIndex,
            Vector3 outPosition,
            Vector3 outRotation,
            Vector3 outScale) {

        if (!animationClipHandle.hasBoneTrack(boneIndex)) {
            outPosition.set(0f, 0f, 0f);
            outRotation.set(0f, 0f, 0f);
            outScale.set(1f, 1f, 1f);
            return;
        }

        BoneTrackStruct boneTrackStruct = animationClipHandle.getBoneTrack(boneIndex);
        float time = phase * animationClipHandle.getDuration();

        sampleChannel(boneTrackStruct, AnimationChannel.POSITION, time, outPosition);
        sampleChannel(boneTrackStruct, AnimationChannel.ROTATION, time, outRotation);
        sampleChannel(boneTrackStruct, AnimationChannel.SCALE, time, outScale);
    }

    private static void sampleChannel(
            BoneTrackStruct boneTrackStruct,
            AnimationChannel channel,
            float time,
            Vector3 out) {
        out.set(
                boneTrackStruct.sample(channel.toSlot(EngineSetting.AXIS_X), time),
                boneTrackStruct.sample(channel.toSlot(EngineSetting.AXIS_Y), time),
                boneTrackStruct.sample(channel.toSlot(EngineSetting.AXIS_Z), time));
    }
}
