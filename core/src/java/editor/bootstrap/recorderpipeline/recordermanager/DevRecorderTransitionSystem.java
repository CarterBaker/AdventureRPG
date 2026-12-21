package editor.bootstrap.recorderpipeline.recordermanager;

import application.bootstrap.geometrypipeline.meshmanager.MeshManager;
import application.bootstrap.geometrypipeline.model.ModelInstance;
import application.bootstrap.renderpipeline.RenderSetting;
import application.bootstrap.renderpipeline.fbo.FBOInstance;
import application.bootstrap.renderpipeline.fbomanager.FBOManager;
import application.bootstrap.renderpipeline.rendermanager.FBORenderSystem;
import application.bootstrap.shaderpipeline.material.MaterialInstance;
import application.bootstrap.shaderpipeline.materialmanager.MaterialManager;
import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.recorderpipeline.RecorderSetting;
import editor.bootstrap.recorderpipeline.recording.RecorderClipEdge;
import editor.bootstrap.recorderpipeline.recording.RecorderState;
import editor.bootstrap.recorderpipeline.recording.RecordingClipInstance;
import editor.bootstrap.recorderpipeline.recording.RecordingTransitionStruct;
import editor.bootstrap.transitionpipeline.transition.TransitionHandle;
import editor.runtime.dev.DevContext;
import engine.root.SystemPackage;
import engine.util.mathematics.vectors.Vector2;
import engine.util.mathematics.vectors.Vector4;

public class DevRecorderTransitionSystem extends SystemPackage {

    /*
     * Shows the recorder's transitions in this Dev window. While the
     * timeline's picture passes through a transition, the window draws the
     * timeline with the transition's clip on one frame and without it on the
     * next, each gathered into a target of its own in place of being shown,
     * and what is shown — and captured, so an export holds it too — is the
     * two blended by the transition's shader at how far the picture has gone
     * over. A side the timeline shows no picture on is never drawn and blends
     * as the transition's colour. A side not yet drawn since the transition
     * began stands in with the other, so the first frame of a transition
     * never shows anything stale. An export picks the side it renders each
     * frame itself, so both sides of one moment are rendered before it is
     * captured. Updates after DevRecorderExportSystem and before
     * DevRecorderSystem, so the side it sets is the one played that frame.
     */

    // Internal
    private RecorderManager recorderManager;
    private FBOManager fboManager;
    private FBORenderSystem fboRenderSystem;
    private MaterialManager materialManager;
    private MeshManager meshManager;

    // Targets
    private FBOInstance[] sides;
    private FBOInstance fboInstance;
    private ModelInstance modelInstance;

    // Transition
    private RecordingClipInstance recordingClipInstance;
    private RecorderClipEdge shownEdge;
    private boolean[] sidesDrawn;
    private boolean withoutNext;
    private boolean standing;

    // Uniforms
    private Vector4 mixParams;
    private Vector4 sideParams;
    private Vector4 destRect;
    private Vector2 resolution;

    // Internal \\

    @Override
    protected void create() {

        // Transition
        this.sidesDrawn = new boolean[RecorderSetting.RECORDER_TRANSITION_SIDES];

        // Uniforms
        this.mixParams = new Vector4();
        this.sideParams = new Vector4();
        this.destRect = new Vector4(
                RenderSetting.BLIT_FULLSCREEN_SENTINEL,
                RenderSetting.BLIT_FULLSCREEN_SENTINEL,
                RenderSetting.BLIT_FULLSCREEN_SENTINEL,
                RenderSetting.BLIT_FULLSCREEN_SENTINEL);
        this.resolution = new Vector2();
    }

    @Override
    protected void get() {

        this.recorderManager = get(RecorderManager.class);
        this.fboManager = get(FBOManager.class);
        this.fboRenderSystem = get(FBORenderSystem.class);
        this.materialManager = get(MaterialManager.class);
        this.meshManager = get(MeshManager.class);
    }

    @Override
    protected void dispose() {
        releaseStandIn();
    }

    // Update \\

    @Override
    protected void update() {

        RecordingTransitionStruct recordingTransitionStruct = recorderManager.isSessionFor((DevContext) context)
                ? recorderManager.resolveTransition()
                : null;

        if (recordingTransitionStruct == null || !recordingTransitionStruct.isActive()) {
            this.recordingClipInstance = null;
            this.shownEdge = null;
            return;
        }

        if (recordingTransitionStruct.getClip() != recordingClipInstance
                || recordingTransitionStruct.getEdge() != shownEdge) {
            this.recordingClipInstance = recordingTransitionStruct.getClip();
            this.shownEdge = recordingTransitionStruct.getEdge();
            this.sidesDrawn[RecorderSetting.RECORDER_TRANSITION_SIDE_WITH] = false;
            this.sidesDrawn[RecorderSetting.RECORDER_TRANSITION_SIDE_WITHOUT] = false;
        }

        if (recorderManager.getState() == RecorderState.EXPORTING)
            return;

        this.withoutNext = recordingTransitionStruct.isWithoutShown() && !withoutNext;
        recorderManager.setTransitionWithout(withoutNext);
    }

    // Render \\

    @Override
    protected void render() {

        RecordingTransitionStruct recordingTransitionStruct = recorderManager.getTransition();

        if (recordingClipInstance == null || !recordingTransitionStruct.isActive()) {
            releaseStandIn();
            return;
        }

        WindowInstance windowInstance = context.getWindow();

        ensureTargets(windowInstance);

        int drawn = recordingTransitionStruct.isWithoutPlayed()
                ? RecorderSetting.RECORDER_TRANSITION_SIDE_WITHOUT
                : RecorderSetting.RECORDER_TRANSITION_SIDE_WITH;

        this.sidesDrawn[drawn] = true;
        bindBlend(recordingTransitionStruct, windowInstance, drawn);
        fboRenderSystem.setStandIn(windowInstance, sides[drawn], fboInstance, modelInstance);
        this.standing = true;
    }

    private void ensureTargets(WindowInstance windowInstance) {

        if (sides == null) {

            this.sides = new FBOInstance[RecorderSetting.RECORDER_TRANSITION_SIDES];

            for (int i = 0; i < sides.length; i++)
                sides[i] = fboManager.cloneFbo(RecorderSetting.RECORDER_CAPTURE_FBO, windowInstance);

            this.fboInstance = fboManager.cloneFbo(RecorderSetting.RECORDER_CAPTURE_FBO, windowInstance);

            MaterialInstance materialInstance =
                    materialManager.cloneMaterial(RecorderSetting.RECORDER_TRANSITION_MATERIAL);

            this.modelInstance = create(ModelInstance.class);
            modelInstance.constructor(
                    meshManager.getMeshHandleFromMeshName(RenderSetting.DEFAULT_BLIT_MESH).getMeshData(),
                    materialInstance);
        }

        for (int i = 0; i < sides.length; i++)
            fboManager.resize(sides[i], windowInstance.getWidth(), windowInstance.getHeight());

        fboManager.resize(fboInstance, windowInstance.getWidth(), windowInstance.getHeight());
    }

    private void bindBlend(
            RecordingTransitionStruct recordingTransitionStruct,
            WindowInstance windowInstance,
            int drawn) {

        TransitionHandle transitionHandle = recordingTransitionStruct.getTransitionHandle();
        MaterialInstance materialInstance = modelInstance.getMaterial();
        int from = recordingTransitionStruct.isFromWithout()
                ? RecorderSetting.RECORDER_TRANSITION_SIDE_WITHOUT
                : RecorderSetting.RECORDER_TRANSITION_SIDE_WITH;
        int to = RecorderSetting.RECORDER_TRANSITION_SIDES - 1 - from;

        mixParams.set(
                recordingTransitionStruct.getMix(),
                transitionHandle.getKind().ordinal(),
                transitionHandle.getSoftness(),
                (float) windowInstance.getWidth() / Math.max(1, windowInstance.getHeight()));
        sideParams.set(
                transitionHandle.getDirection().getX(),
                transitionHandle.getDirection().getY(),
                isBlank(recordingTransitionStruct, from) ? 1f : 0f,
                isBlank(recordingTransitionStruct, to) ? 1f : 0f);
        resolution.set(windowInstance.getWidth(), windowInstance.getHeight());

        materialInstance.setUniform(RecorderSetting.RECORDER_TRANSITION_UNIFORM_FROM, resolveTexture(from, drawn));
        materialInstance.setUniform(RecorderSetting.RECORDER_TRANSITION_UNIFORM_TO, resolveTexture(to, drawn));
        materialInstance.setUniform(RecorderSetting.RECORDER_TRANSITION_UNIFORM_MIX_PARAMS, mixParams);
        materialInstance.setUniform(RecorderSetting.RECORDER_TRANSITION_UNIFORM_SIDE_PARAMS, sideParams);
        materialInstance.setUniform(RecorderSetting.RECORDER_TRANSITION_UNIFORM_COLOR, transitionHandle.getColor());
        materialInstance.setUniform(RenderSetting.UNIFORM_DEST_RECT, destRect);
        materialInstance.setUniform(RenderSetting.UNIFORM_RESOLUTION, resolution);
    }

    private boolean isBlank(RecordingTransitionStruct recordingTransitionStruct, int side) {
        return side == RecorderSetting.RECORDER_TRANSITION_SIDE_WITHOUT && !recordingTransitionStruct.isWithoutShown();
    }

    private int resolveTexture(int side, int drawn) {
        return sides[sidesDrawn[side] ? side : drawn].getTextureId();
    }

    private void releaseStandIn() {

        if (!standing)
            return;

        fboRenderSystem.clearStandIn(context.getWindow());
        this.standing = false;
    }
}
