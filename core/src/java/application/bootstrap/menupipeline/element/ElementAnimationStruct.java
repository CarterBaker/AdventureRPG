package application.bootstrap.menupipeline.element;

import engine.root.StructPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class ElementAnimationStruct extends StructPackage {

    /*
     * Immutable keyframe animation for one menu element, parsed from the element's "animation" block. Sampled against
     * the owning menu's clock: the first keyframe holds until delay has passed, the last holds once the timeline ends.
     * A looping animation replays its timeline after resting on the last keyframe for repeatDelay seconds.
     */

    // Timing
    private final float delay;
    private final boolean loop;
    private final float repeatDelay;
    private final ObjectArrayList<ElementKeyframeStruct> keyframes;

    // Constructor \\

    public ElementAnimationStruct(
            float delay,
            boolean loop,
            float repeatDelay,
            ObjectArrayList<ElementKeyframeStruct> keyframes) {

        this.delay = delay;
        this.loop = loop;
        this.repeatDelay = repeatDelay;
        this.keyframes = keyframes;
    }

    // Sample \\

    public void sample(float elapsed, ElementPoseStruct elementPoseStruct) {

        ElementKeyframeStruct firstElementKeyframeStruct = keyframes.get(0);
        ElementKeyframeStruct lastElementKeyframeStruct = keyframes.get(keyframes.size() - 1);
        float time = elapsed - delay;

        if (time <= firstElementKeyframeStruct.getTime()) {
            elementPoseStruct.set(firstElementKeyframeStruct);
            return;
        }

        float period = lastElementKeyframeStruct.getTime() + repeatDelay;

        if (loop && period > 0f)
            time %= period;

        if (time >= lastElementKeyframeStruct.getTime()) {
            elementPoseStruct.set(lastElementKeyframeStruct);
            return;
        }

        for (int i = 1; i < keyframes.size(); i++) {

            ElementKeyframeStruct toElementKeyframeStruct = keyframes.get(i);

            if (time > toElementKeyframeStruct.getTime())
                continue;

            ElementKeyframeStruct fromElementKeyframeStruct = keyframes.get(i - 1);
            float span = toElementKeyframeStruct.getTime() - fromElementKeyframeStruct.getTime();
            float progress = span > 0f ? (time - fromElementKeyframeStruct.getTime()) / span : 1f;

            elementPoseStruct
                    .blend(fromElementKeyframeStruct, toElementKeyframeStruct,
                    toElementKeyframeStruct.getEase().apply(progress));
            return;
        }

        elementPoseStruct.set(lastElementKeyframeStruct);
    }
}
