package editor.bootstrap.animationeditorpipeline.animationeditormanager;

import application.bootstrap.animationpipeline.animation.AnimationClipHandle;
import application.bootstrap.entitypipeline.animationtree.AnimationStateHandle;
import application.bootstrap.geometrypipeline.rig.RigHandle;
import editor.bootstrap.animationeditorpipeline.AnimationEditorSetting;
import editor.bootstrap.charactereditorpipeline.CharacterEditorSetting;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterBoneKind;
import editor.bootstrap.charactereditorpipeline.charactereditormanager.CharacterViewPoseSystem;
import editor.bootstrap.charactereditorpipeline.charactereditormanager.CharacterViewRenderSystem;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import engine.util.mathematics.matrices.Matrix4;
import engine.util.mathematics.vectors.Vector3;
import engine.util.mathematics.vectors.Vector4;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.ints.IntArrayList;

public class AnimationEditorGhostSystem extends SystemPackage {

    /*
     * Draws what a clip does around the playhead, as animators read timing and arcs: the skeleton as it stands a few
     * frames before and after, each fainter the further away it is, and the line the bone picked travels through the
     * whole clip with a cube at every key and at the playhead. Both strike the viewport's own pose before the tab
     * poses it at the playhead, keep only where the bones stood, and are worked out again only when the clip, the
     * playhead, the bone or the character changed.
     */

    // Internal
    private AnimationEditorManager animationEditorManager;
    private CharacterViewPoseSystem characterViewPoseSystem;
    private CharacterViewRenderSystem characterViewRenderSystem;

    // Bound
    private AnimationClipHandle animationClipHandle;
    private AnimationStateHandle animationStateHandle;

    // Ghosts
    private IntArrayList ghostBones;
    private FloatArrayList ghostPoints;
    private IntArrayList ghostSteps;
    private float ghostTime;
    private int ghostCount;
    private Vector4 ghostColor;

    // Path
    private FloatArrayList pathPoints;
    private int pathBone;
    private float pathStep;
    private Vector4 beforeColor;
    private Vector4 afterColor;
    private Vector4 keyColor;
    private Vector4 playheadColor;

    // Scratch
    private Vector3 fromScratch;
    private Vector3 toScratch;

    // Internal \\

    @Override
    protected void create() {

        // Ghosts
        this.ghostBones = new IntArrayList();
        this.ghostPoints = new FloatArrayList();
        this.ghostSteps = new IntArrayList();
        this.ghostColor = new Vector4();

        // Path
        this.pathPoints = new FloatArrayList();
        this.beforeColor = toColor(AnimationEditorSetting.ANIMATION_EDITOR_GHOST_BEFORE_COLOR);
        this.afterColor = toColor(AnimationEditorSetting.ANIMATION_EDITOR_GHOST_AFTER_COLOR);
        this.keyColor = toColor(AnimationEditorSetting.ANIMATION_EDITOR_PATH_KEY_COLOR);
        this.playheadColor = toColor(AnimationEditorSetting.ANIMATION_EDITOR_PATH_PLAYHEAD_COLOR);

        // Scratch
        this.fromScratch = new Vector3();
        this.toScratch = new Vector3();
    }

    private Vector4 toColor(float[] color) {
        return new Vector4(
                color[EngineSetting.RGBA_RED_OFFSET],
                color[EngineSetting.RGBA_GREEN_OFFSET],
                color[EngineSetting.RGBA_BLUE_OFFSET],
                color[EngineSetting.RGBA_ALPHA_OFFSET]);
    }

    @Override
    protected void get() {

        this.animationEditorManager = get(AnimationEditorManager.class);
        this.characterViewPoseSystem = get(CharacterViewPoseSystem.class);
        this.characterViewRenderSystem = get(CharacterViewRenderSystem.class);
    }

    // Draw \\

    void drawAround(AnimationClipHandle clip, float time) {

        AnimationStateHandle shownAnimationStateHandle = characterViewPoseSystem.getAnimationStateHandle();
        boolean changed = clip != animationClipHandle || shownAnimationStateHandle != animationStateHandle;

        if (shownAnimationStateHandle != animationStateHandle)
            collectGhostBones(shownAnimationStateHandle.getRigHandle());

        this.animationClipHandle = clip;
        this.animationStateHandle = shownAnimationStateHandle;

        int count = animationEditorManager.getGhostCount();

        if (changed || count != ghostCount || time != ghostTime)
            strikeGhosts(count, time);

        drawGhosts();

        if (!animationEditorManager.isMotionPath()) {
            this.pathBone = EngineSetting.INDEX_NOT_FOUND;
            return;
        }

        if (changed || animationEditorManager.getSelectedBoneIndex() != pathBone)
            tracePath(animationEditorManager.getSelectedBoneIndex());

        drawPath(time);
    }

    // Ghosts \\

    private void collectGhostBones(RigHandle rigHandle) {

        ghostBones.clear();

        for (int i = 0; i < rigHandle.getBoneCount(); i++)
            if (!rigHandle.getBone(i).isRoot() && !rigHandle.isSpringBone(i) && !standsInFace(rigHandle, i))
                ghostBones.add(i);
    }

    private boolean standsInFace(RigHandle rigHandle, int boneIndex) {

        for (int bone = boneIndex; bone != EngineSetting.INDEX_NOT_FOUND;
                bone = rigHandle.getBone(bone).getParentIndex())
            if (CharacterBoneKind.isFacialPartBone(rigHandle, rigHandle.getBone(bone).getName()))
                return bone != boneIndex;

        return false;
    }

    private void strikeGhosts(int count, float time) {

        this.ghostCount = count;
        this.ghostTime = time;
        ghostPoints.clear();
        ghostSteps.clear();

        float spacing =
                AnimationEditorSetting.ANIMATION_EDITOR_GHOST_FRAMES
                / AnimationEditorSetting.ANIMATION_EDITOR_FRAME_RATE;

        for (int step = -count; step <= count; step++)
            if (step != 0)
                strikeGhost(step, time + step * spacing);
    }

    private void strikeGhost(int step, float time) {

        float duration = animationClipHandle.getDuration();
        float struck = time;

        if (animationClipHandle.isLooping())
            struck = time - duration * (float) Math.floor(time / duration);
        else if (time < 0f || time > duration)
            return;

        animationStateHandle.poseClip(animationClipHandle, struck);
        ghostSteps.add(step);

        for (int i = 0; i < ghostBones.size(); i++) {

            int bone = ghostBones.getInt(i);

            addPoint(ghostPoints, animationStateHandle.getWorldMatrix(
                    animationStateHandle.getRigHandle().getBone(bone).getParentIndex()));
            addPoint(ghostPoints, animationStateHandle.getWorldMatrix(bone));
        }
    }

    private void drawGhosts() {

        int point = 0;

        for (int i = 0; i < ghostSteps.size(); i++) {

            int step = ghostSteps.getInt(i);
            float share = 1f - (Math.abs(step) - 1f) / ghostCount;

            ghostColor.set(step < 0 ? beforeColor : afterColor);
            ghostColor.w *= share;

            for (int bone = 0; bone < ghostBones.size(); bone++) {
                readPoint(ghostPoints, point++, fromScratch);
                readPoint(ghostPoints, point++, toScratch);
                characterViewRenderSystem.addGizmoSegment(
                        fromScratch, toScratch, AnimationEditorSetting.ANIMATION_EDITOR_GHOST_WIDTH,
                        CharacterEditorSetting.CHARACTER_VIEW_MARKER_CUBE, ghostColor);
            }
        }
    }

    // Path \\

    private void tracePath(int bone) {

        float duration = animationClipHandle.getDuration();
        int sections = Math.clamp(
                Math.round(duration * AnimationEditorSetting.ANIMATION_EDITOR_FRAME_RATE), 1,
                AnimationEditorSetting.ANIMATION_EDITOR_PATH_SAMPLES);

        this.pathBone = bone;
        this.pathStep = duration / sections;
        pathPoints.clear();

        for (int i = 0; i <= sections; i++) {
            animationStateHandle.poseClip(animationClipHandle, i * pathStep);
            addPoint(pathPoints, animationStateHandle.getWorldMatrix(bone));
        }
    }

    private void drawPath(float time) {

        int pointCount = pathPoints.size() / EngineSetting.VECTOR3_COMPONENT_COUNT;

        for (int i = 1; i < pointCount; i++) {
            readPoint(pathPoints, i - 1, fromScratch);
            readPoint(pathPoints, i, toScratch);
            characterViewRenderSystem.addGizmoSegment(
                    fromScratch, toScratch, AnimationEditorSetting.ANIMATION_EDITOR_PATH_WIDTH,
                    CharacterEditorSetting.CHARACTER_VIEW_MARKER_CUBE, i * pathStep <= time ? beforeColor : afterColor);
        }

        FloatArrayList keyTimes = animationEditorManager.getSelectedKeyTimes();

        for (int i = 0; i < keyTimes.size(); i++)
            drawPathCube(
                    keyTimes.getFloat(i), pointCount, AnimationEditorSetting.ANIMATION_EDITOR_PATH_KEY_SIZE, keyColor);

        drawPathCube(time, pointCount, AnimationEditorSetting.ANIMATION_EDITOR_PATH_PLAYHEAD_SIZE, playheadColor);
    }

    private void drawPathCube(float time, int pointCount, float size, Vector4 color) {

        readPoint(pathPoints, Math.clamp(Math.round(time / pathStep), 0, pointCount - 1), fromScratch);
        characterViewRenderSystem.addGizmoCube(fromScratch, size, color);
    }

    // Utility \\

    private void addPoint(FloatArrayList points, Matrix4 worldMatrix) {

        points.add(worldMatrix.getM03());
        points.add(worldMatrix.getM13());
        points.add(worldMatrix.getM23());
    }

    private void readPoint(FloatArrayList points, int index, Vector3 out) {

        int offset = index * EngineSetting.VECTOR3_COMPONENT_COUNT;

        out.set(
                points.getFloat(offset),
                points.getFloat(offset + EngineSetting.AXIS_Y),
                points.getFloat(offset + EngineSetting.AXIS_Z));
    }
}
