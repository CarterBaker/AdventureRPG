package application.bootstrap.renderpipeline.rendermanager;

import application.bootstrap.geometrypipeline.mesh.MeshData;
import application.bootstrap.geometrypipeline.meshmanager.MeshManager;
import application.bootstrap.geometrypipeline.model.ModelInstance;
import application.bootstrap.renderpipeline.RenderSetting;
import application.bootstrap.renderpipeline.fbo.FBODestinationStruct;
import application.bootstrap.renderpipeline.fbo.FBOInstance;
import application.bootstrap.renderpipeline.fbo.FBOStandInInstance;
import application.bootstrap.shaderpipeline.material.MaterialInstance;
import application.bootstrap.shaderpipeline.materialmanager.MaterialManager;
import application.kernel.windowpipeline.window.WindowInstance;
import engine.root.SystemPackage;
import engine.util.mathematics.vectors.Vector2;
import engine.util.mathematics.vectors.Vector4;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class FBORenderSystem extends SystemPackage {

    /*
     * Composites every window's FBOs onto its screen. Collects pushFbo()
     * submissions with their layer and destination rect, redirects logical
     * windows onto their OS window's region, and blits them in sort order
     * through the blit material. pushFboToTarget() blits an FBO into another
     * FBO through the same material instead, its layer as the draw depth, so
     * a target can gather several FBOs in order before reaching the screen.
     * A window given a capture target also has every layer it pushes
     * gathered into that target, in layer order, just before its OS window
     * draws, so a recording can read back exactly what the window
     * shows at whatever size it renders. A window given a stand-in has every
     * layer it pushes gathered into a target of its own instead of being
     * shown, and the stand-in — drawn from its model once every layer is
     * gathered — shown in their place, and captured in their place too, so
     * what the window shows can be built from what it drew this frame and
     * before. findPushedFbo() answers which target a window has pushed on a
     * layer so far this frame, and withdrawPushedFbos() takes back every
     * target a window has pushed from a layer up.
     */

    // Internal
    private MeshManager meshManager;
    private MaterialManager materialManager;
    private RenderManager renderManager;

    // Blit
    private Object2ObjectOpenHashMap<FBOInstance, ModelInstance> fbo2BlitModel;
    private Object2ObjectOpenHashMap<WindowInstance, ObjectArrayList<FBOInstance>> window2BlitQueue;

    // Capture
    private Object2ObjectOpenHashMap<WindowInstance, FBOInstance> window2CaptureTarget;

    // Stand-In
    private Object2ObjectOpenHashMap<WindowInstance, FBOStandInInstance> window2StandIn;
    private ObjectArrayList<FBOStandInInstance> standIns;

    // Scratch
    private Vector4 destinationVector4;
    private Vector2 resolutionVector2;

    // Internal \\

    @Override
    protected void create() {

        // Blit
        fbo2BlitModel = new Object2ObjectOpenHashMap<>();
        window2BlitQueue = new Object2ObjectOpenHashMap<>();

        // Capture
        window2CaptureTarget = new Object2ObjectOpenHashMap<>();

        // Stand-In
        window2StandIn = new Object2ObjectOpenHashMap<>();
        standIns = new ObjectArrayList<>();

        // Scratch
        destinationVector4 = new Vector4();
        resolutionVector2 = new Vector2();
    }

    @Override
    protected void get() {

        meshManager = get(MeshManager.class);
        materialManager = get(MaterialManager.class);
        renderManager = get(RenderManager.class);
    }

    // Push \\

    public void pushFbo(FBOInstance fboInstance, int layer, WindowInstance windowInstance) {
        pushFbo(fboInstance, layer, windowInstance, null, RenderSetting.SCREEN_ORDER_FOREGROUND);
    }

    public void pushFbo(
            FBOInstance fboInstance,
            int layer,
            WindowInstance windowInstance,
            FBODestinationStruct fboDestinationStruct) {
        pushFbo(fboInstance, layer, windowInstance, fboDestinationStruct, RenderSetting.SCREEN_ORDER_FOREGROUND);
    }

    public void pushFbo(FBOInstance fboInstance, int layer, WindowInstance windowInstance, int screenOrder) {
        pushFbo(fboInstance, layer, windowInstance, null, screenOrder);
    }

    public void pushFbo(
            FBOInstance fboInstance,
            int layer,
            WindowInstance windowInstance,
            FBODestinationStruct fboDestinationStruct,
            int screenOrder) {

        if (fboInstance == null || windowInstance == null)
            return;

        if (windowInstance.isWithdrawn())
            return;

        WindowInstance targetWindowInstance = windowInstance.hasCompositeTarget()
                ? windowInstance.getCompositeTarget() : windowInstance;

        ObjectArrayList<FBOInstance> queue = window2BlitQueue.get(targetWindowInstance);

        if (queue == null) {
            queue = new ObjectArrayList<>();
            window2BlitQueue.put(targetWindowInstance, queue);
        }

        if (queue.size() >= RenderSetting.MAX_RENDER_CALLS_PER_FRAME)
            return;

        int sortKey = windowInstance.getZOrder() * RenderSetting.FBO_LAYER_STRIDE + layer;

        fboInstance.setPushData(
                windowInstance, layer, sortKey, screenOrder, resolveDestRect(windowInstance, fboDestinationStruct));
        queue.add(fboInstance);
    }

    public void pushFboToTarget(
            FBOInstance sourceFBOInstance,
            FBOInstance targetFBOInstance,
            int layer,
            WindowInstance windowInstance) {

        if (sourceFBOInstance == null || targetFBOInstance == null || windowInstance == null)
            return;

        renderManager.pushRenderCall(
                bindBlitModel(sourceFBOInstance, null, windowInstance), targetFBOInstance, layer, windowInstance);
    }

    public FBOInstance findPushedFbo(WindowInstance windowInstance, int layer) {

        WindowInstance targetWindowInstance = windowInstance.hasCompositeTarget()
                ? windowInstance.getCompositeTarget() : windowInstance;
        ObjectArrayList<FBOInstance> queue = window2BlitQueue.get(targetWindowInstance);

        if (queue == null)
            return null;

        for (int i = 0; i < queue.size(); i++) {

            FBOInstance fboInstance = queue.get(i);

            if (fboInstance.getPushWindow() == windowInstance && fboInstance.getPushLayer() == layer)
                return fboInstance;
        }

        return null;
    }

    public void withdrawPushedFbos(WindowInstance windowInstance, int fromLayer) {

        WindowInstance targetWindowInstance = windowInstance.hasCompositeTarget()
                ? windowInstance.getCompositeTarget() : windowInstance;
        ObjectArrayList<FBOInstance> queue = window2BlitQueue.get(targetWindowInstance);

        if (queue == null)
            return;

        for (int i = queue.size() - 1; i >= 0; i--) {

            FBOInstance fboInstance = queue.get(i);

            if (fboInstance.getPushWindow() == windowInstance && fboInstance.getPushLayer() >= fromLayer)
                queue.remove(i);
        }
    }

    // Capture \\

    public void setCaptureTarget(WindowInstance windowInstance, FBOInstance fboInstance) {
        window2CaptureTarget.put(windowInstance, fboInstance);
    }

    public void clearCaptureTarget(WindowInstance windowInstance) {
        window2CaptureTarget.remove(windowInstance);
    }

    public void pushCaptures(WindowInstance windowInstance) {

        if (window2CaptureTarget.isEmpty() && standIns.isEmpty())
            return;

        ObjectArrayList<FBOInstance> queue = window2BlitQueue.get(windowInstance);

        if (queue == null || queue.isEmpty())
            return;

        for (int i = 0; i < queue.size(); i++) {

            FBOInstance fboInstance = queue.get(i);
            WindowInstance sourceWindowInstance = fboInstance.getPushWindow();
            FBOStandInInstance fboStandInInstance = window2StandIn.get(sourceWindowInstance);
            FBOInstance targetFBOInstance = fboStandInInstance != null ? fboStandInInstance.getGatherTarget()
                    : window2CaptureTarget.get(sourceWindowInstance);

            if (targetFBOInstance == null)
                continue;

            if (fboStandInInstance != null)
                fboStandInInstance.setGathered(true);

            renderManager.pushRenderCall(
                    bindBlitModel(fboInstance, null, sourceWindowInstance),
                    targetFBOInstance,
                    fboInstance.getPushLayer(),
                    sourceWindowInstance);
        }

        pushStandIns(windowInstance);
    }

    // Stand-In \\

    public void setStandIn(
            WindowInstance windowInstance,
            FBOInstance gatherTargetFBOInstance,
            FBOInstance fboInstance,
            ModelInstance standInModelInstance) {

        FBOStandInInstance fboStandInInstance = window2StandIn.get(windowInstance);

        if (fboStandInInstance == null) {
            fboStandInInstance = create(FBOStandInInstance.class);
            fboStandInInstance.constructor(windowInstance);
            window2StandIn.put(windowInstance, fboStandInInstance);
            standIns.add(fboStandInInstance);
        }

        fboStandInInstance.set(gatherTargetFBOInstance, fboInstance, standInModelInstance);
    }

    public void clearStandIn(WindowInstance windowInstance) {

        FBOStandInInstance fboStandInInstance = window2StandIn.remove(windowInstance);

        if (fboStandInInstance != null)
            standIns.remove(fboStandInInstance);
    }

    private void pushStandIns(WindowInstance osWindowInstance) {
        for (int i = 0; i < standIns.size(); i++) {

            FBOStandInInstance fboStandInInstance = standIns.get(i);
            WindowInstance sourceWindowInstance = fboStandInInstance.getWindow();
            WindowInstance targetWindowInstance = sourceWindowInstance.hasCompositeTarget()
                    ? sourceWindowInstance.getCompositeTarget() : sourceWindowInstance;

            if (targetWindowInstance != osWindowInstance || !fboStandInInstance.isGathered())
                continue;

            fboStandInInstance.setGathered(false);
            renderManager.pushRenderCall(
                    fboStandInInstance.getStandInModel(),
                    fboStandInInstance.getStandIn(),
                    RenderSetting.FBO_STAND_IN_LAYER,
                    sourceWindowInstance);

            FBOInstance fboInstance = window2CaptureTarget.get(sourceWindowInstance);

            if (fboInstance != null)
                renderManager.pushRenderCall(
                        bindBlitModel(fboStandInInstance.getStandIn(), null, sourceWindowInstance),
                        fboInstance,
                        RenderSetting.FBO_STAND_IN_LAYER,
                        sourceWindowInstance);

            pushFbo(fboStandInInstance.getStandIn(), RenderSetting.FBO_STAND_IN_LAYER, sourceWindowInstance);
        }
    }

    // Blit \\

    public void setBlitOverride(FBOInstance fboInstance, MeshData meshData, MaterialInstance materialInstance) {

        if (fboInstance == null)
            return;

        fboInstance.setBlitOverride(meshData, materialInstance);
        fbo2BlitModel.remove(fboInstance);
    }

    public void pushBlits(WindowInstance windowInstance) {

        ObjectArrayList<FBOInstance> queue = window2BlitQueue.get(windowInstance);

        if (queue == null || queue.isEmpty())
            return;

        for (int i = 1; i < queue.size(); i++) {
            FBOInstance fboInstance = queue.get(i);
            int entryKey = fboInstance.getPushSortKey();
            int j = i - 1;

            while (j >= 0 && queue.get(j).getPushSortKey() > entryKey) {
                queue.set(j + 1, queue.get(j));
                j--;
            }

            queue.set(j + 1, fboInstance);
        }

        for (int i = 0; i < queue.size(); i++) {
            FBOInstance fboInstance = queue.get(i);

            if (isStoodIn(fboInstance))
                continue;

            ModelInstance modelInstance = bindBlitModel(fboInstance, fboInstance.getPushDestRect(), windowInstance);

            renderManager.pushScreenCall(modelInstance, windowInstance, fboInstance.getPushScreenOrder());
        }

        queue.clear();
    }

    public void removeBlitModel(FBOInstance fboInstance) {
        fbo2BlitModel.remove(fboInstance);
    }

    // Window Resources \\

    public void removeWindowResources(WindowInstance windowInstance) {

        window2BlitQueue.remove(windowInstance);
        clearCaptureTarget(windowInstance);
        clearStandIn(windowInstance);
    }

    // Utility \\

    private FBODestinationStruct resolveDestRect(
            WindowInstance windowInstance,
            FBODestinationStruct fboDestinationStruct) {

        if (fboDestinationStruct != null)
            return fboDestinationStruct;

        if (windowInstance.hasCompositeTarget() && windowInstance.hasCompositeRect()) {
            return new FBODestinationStruct(
                    windowInstance.getCompositeX(), windowInstance.getCompositeY(),
                    windowInstance.getCompositeW(), windowInstance.getCompositeH());
        }

        return null;
    }

    private ModelInstance bindBlitModel(
            FBOInstance fboInstance,
            FBODestinationStruct fboDestinationStruct,
            WindowInstance windowInstance) {

        ModelInstance modelInstance = resolveBlitModel(fboInstance);
        MaterialInstance materialInstance = modelInstance.getMaterial();

        if (fboDestinationStruct != null)
            destinationVector4.set(
                    fboDestinationStruct.x,
                    fboDestinationStruct.y,
                    fboDestinationStruct.width,
                    fboDestinationStruct.height);
        else
            destinationVector4.set(
                    RenderSetting.BLIT_FULLSCREEN_SENTINEL,
                    RenderSetting.BLIT_FULLSCREEN_SENTINEL,
                    RenderSetting.BLIT_FULLSCREEN_SENTINEL,
                    RenderSetting.BLIT_FULLSCREEN_SENTINEL);

        resolutionVector2.set(windowInstance.getWidth(), windowInstance.getHeight());

        materialInstance.setUniform(RenderSetting.UNIFORM_SOURCE, fboInstance.getTextureId());
        materialInstance.setUniform(RenderSetting.UNIFORM_DEST_RECT, destinationVector4);
        materialInstance.setUniform(RenderSetting.UNIFORM_RESOLUTION, resolutionVector2);

        return modelInstance;
    }

    private ModelInstance resolveBlitModel(FBOInstance fboInstance) {

        ModelInstance modelInstance = fbo2BlitModel.get(fboInstance);

        if (modelInstance != null)
            return modelInstance;

        MeshData meshData = fboInstance.getBlitMeshOverride();

        if (meshData == null)
            meshData = meshManager.getMeshHandleFromMeshName(RenderSetting.DEFAULT_BLIT_MESH).getMeshData();

        MaterialInstance materialInstance = fboInstance.getBlitMaterialOverride();

        if (materialInstance == null) {
            materialInstance = materialManager.cloneMaterial(RenderSetting.DEFAULT_BLIT_MATERIAL);
            materialInstance.setUniform(
                    RenderSetting.BLIT_PREMULTIPLIED_UNIFORM, fboInstance.getFboData().isPremultipliedBlit());
            materialInstance.setUniform(RenderSetting.BLIT_RESOLVE_UNIFORM, fboInstance.getFboData().isResolveBlit());
        }

        modelInstance = create(ModelInstance.class);
        modelInstance.constructor(meshData, materialInstance);

        fbo2BlitModel.put(fboInstance, modelInstance);

        return modelInstance;
    }

    private boolean isStoodIn(FBOInstance fboInstance) {

        FBOStandInInstance fboStandInInstance = window2StandIn.get(fboInstance.getPushWindow());

        return fboStandInInstance != null && fboStandInInstance.getStandIn() != fboInstance;
    }
}
