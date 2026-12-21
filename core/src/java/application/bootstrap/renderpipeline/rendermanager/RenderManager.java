package application.bootstrap.renderpipeline.rendermanager;

import application.bootstrap.geometrypipeline.compositebuffer.CompositeBufferInstance;
import application.bootstrap.geometrypipeline.mesh.MeshHandle;
import application.bootstrap.geometrypipeline.model.ModelInstance;
import application.bootstrap.geometrypipeline.skinnedbuffer.SkinnedAppearanceStruct;
import application.bootstrap.geometrypipeline.skinnedbuffermanager.SkinnedBufferManager;
import application.bootstrap.renderpipeline.RenderSetting;
import application.bootstrap.renderpipeline.cameramanager.CameraManager;
import application.bootstrap.renderpipeline.fbo.FBOInstance;
import application.bootstrap.renderpipeline.fbomanager.FBOManager;
import application.bootstrap.renderpipeline.render.MaskStruct;
import application.bootstrap.renderpipeline.render.RetainedCallInstance;
import application.bootstrap.shaderpipeline.material.MaterialInstance;
import application.bootstrap.shaderpipeline.ubomanager.UBOManager;
import application.kernel.profilerpipeline.profilermanager.ProfilerManager;
import application.kernel.windowpipeline.window.WindowInstance;
import application.kernel.windowpipeline.windowmanager.WindowManager;
import engine.root.ManagerPackage;
import engine.util.mathematics.matrices.Matrix4;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class RenderManager extends ManagerPackage {

    /*
     * Drives the draw phase across all registered windows — logical windows
     * queue into their OS window's blit queue, OS windows flush their full
     * queue and swap buffers, every capture target gathering its window's
     * layers before the targets draw. Screen pass order 0 draws before FBO
     * composite, order 1 after. Each OS window's full draw is one profiler
     * GPU frame. Per-window state the renderer does not own — the player's
     * position, say — is pushed by window draw steps its owners add, so the
     * renderer never reaches past rendering. A static draw is made once as a
     * RetainedCallInstance its owner keeps: it holds its place in the queue's
     * sorted batches, so a frame that shows it only appends it.
     */

    @FunctionalInterface
    public interface WindowDrawStep {
        void prepare(int windowID);
    }

    // Internal
    private CameraManager cameraManager;
    private WindowManager windowManager;
    private UBOManager uboManager;
    private FBOManager fboManager;
    private FBORenderSystem fboRenderSystem;
    private SkinnedBufferManager skinnedBufferManager;
    private ProfilerManager profilerManager;
    private RenderSystem renderSystem;

    // Window Draw Steps
    private ObjectArrayList<WindowDrawStep> windowDrawSteps;

    // Internal \\

    @Override
    protected void create() {

        this.windowDrawSteps = new ObjectArrayList<>();
        create(CompositeRenderSystem.class);
        this.renderSystem = create(RenderSystem.class);
    }

    @Override
    protected void get() {

        this.cameraManager = get(CameraManager.class);
        this.windowManager = get(WindowManager.class);
        this.uboManager = get(UBOManager.class);
        this.fboManager = get(FBOManager.class);
        this.fboRenderSystem = get(FBORenderSystem.class);
        this.skinnedBufferManager = get(SkinnedBufferManager.class);
        this.profilerManager = get(ProfilerManager.class);
    }

    // Draw \\

    public void draw() {

        ObjectArrayList<WindowInstance> windows = windowManager.getWindows();
        Object[] elements = windows.elements();
        int count = windows.size();

        if (count == 0) {
            windowManager.endRenderWindow();
            internal.windowPlatform.restoreMainContext();
            return;
        }

        for (int i = 0; i < count; i++) {
            WindowInstance windowInstance = (WindowInstance) elements[i];

            if (!windowInstance.hasNativeHandle())
                continue;

            internal.windowPlatform.makeContextCurrent(windowInstance);
            internal.windowPlatform.syncWindowSize(windowInstance);
            windowManager.beginRenderWindow(windowInstance);
            draw(windowInstance);
            internal.windowPlatform.swapBuffers(windowInstance);
        }

        windowManager.endRenderWindow();
        internal.windowPlatform.restoreMainContext();
    }

    public void draw(WindowInstance windowInstance) {

        profilerManager.beginGpuFrame(windowInstance);
        uboManager.bindBuffersForCurrentContext();
        prepareWindow(windowInstance);
        cameraManager.pushCamera(windowInstance);
        fboManager.resizeWindowRelative(windowInstance, windowInstance.getWidth(), windowInstance.getHeight());
        fboRenderSystem.pushCaptures(windowInstance);
        renderSystem.drawToMappedTargets(windowInstance);
        fboRenderSystem.pushBlits(windowInstance);
        drawFinal(windowInstance);
        profilerManager.endGpuScope(windowInstance);
    }

    public void draw(FBOInstance fboInstance) {

        WindowInstance windowInstance = resolveDefaultWindow();

        if (windowInstance == null)
            return;

        uboManager.bindBuffersForCurrentContext();
        prepareWindow(windowInstance);
        cameraManager.pushCamera(windowInstance);
        fboManager.resizeWindowRelative(windowInstance, windowInstance.getWidth(), windowInstance.getHeight());
        renderSystem.drawToMappedTargets(windowInstance);
        fboRenderSystem.pushBlits(windowInstance);
        renderSystem.drawToTarget(windowInstance, fboInstance);
    }

    public void drawFinal(WindowInstance windowInstance) {
        renderSystem.drawToTarget(windowInstance, null);
    }

    public void drawFinal() {

        WindowInstance windowInstance = resolveDefaultWindow();

        if (windowInstance != null)
            drawFinal(windowInstance);
    }

    // Window Draw Steps \\

    public void addWindowDrawStep(WindowDrawStep windowDrawStep) {
        windowDrawSteps.add(windowDrawStep);
    }

    private void prepareWindow(WindowInstance windowInstance) {

        int windowID = windowInstance.getWindowID();

        for (int i = 0; i < windowDrawSteps.size(); i++)
            windowDrawSteps.get(i).prepare(windowID);
    }

    // Render Calls \\

    public void pushRenderCall(ModelInstance modelInstance, FBOInstance fboInstance, int depth) {
        renderSystem.pushRenderCall(modelInstance, fboInstance, depth, null, resolveDefaultWindow());
    }

    public void pushRenderCall(ModelInstance modelInstance, FBOInstance fboInstance, int depth, MaskStruct maskStruct) {
        renderSystem.pushRenderCall(modelInstance, fboInstance, depth, maskStruct, resolveDefaultWindow());
    }

    public void pushRenderCall(
            ModelInstance modelInstance,
            FBOInstance fboInstance,
            int depth,
            WindowInstance windowInstance) {
        renderSystem.pushRenderCall(modelInstance, fboInstance, depth, null, windowInstance);
    }

    public void pushRenderCall(
            ModelInstance modelInstance,
            FBOInstance fboInstance,
            int depth,
            MaskStruct maskStruct,
            WindowInstance windowInstance) {
        renderSystem.pushRenderCall(modelInstance, fboInstance, depth, maskStruct, windowInstance);
    }

    // Retained Calls \\

    public RetainedCallInstance createRetainedCall(ModelInstance modelInstance) {

        RetainedCallInstance retainedCallInstance = create(RetainedCallInstance.class);

        retainedCallInstance.constructor(modelInstance);

        return retainedCallInstance;
    }

    public void pushRetainedCall(
            RetainedCallInstance retainedCallInstance,
            FBOInstance fboInstance,
            int depth,
            WindowInstance windowInstance) {
        renderSystem.pushRetainedCall(retainedCallInstance, fboInstance, depth, windowInstance);
    }

    public void removeRetainedCall(RetainedCallInstance retainedCallInstance) {
        retainedCallInstance.unbind();
    }

    // Screen Calls \\

    public void pushScreenCall(ModelInstance modelInstance) {
        renderSystem.pushScreenCall(modelInstance, null, resolveDefaultWindow(), RenderSetting.SCREEN_ORDER_BACKGROUND);
    }

    public void pushScreenCall(ModelInstance modelInstance, WindowInstance windowInstance) {
        renderSystem.pushScreenCall(modelInstance, null, windowInstance, RenderSetting.SCREEN_ORDER_BACKGROUND);
    }

    public void pushScreenCall(ModelInstance modelInstance, MaskStruct maskStruct) {
        renderSystem.pushScreenCall(
                modelInstance, maskStruct, resolveDefaultWindow(), RenderSetting.SCREEN_ORDER_BACKGROUND);
    }

    public void pushScreenCall(ModelInstance modelInstance, MaskStruct maskStruct, WindowInstance windowInstance) {
        renderSystem.pushScreenCall(modelInstance, maskStruct, windowInstance, RenderSetting.SCREEN_ORDER_BACKGROUND);
    }

    public void pushScreenCall(ModelInstance modelInstance, int order) {
        renderSystem.pushScreenCall(modelInstance, null, resolveDefaultWindow(), order);
    }

    public void pushScreenCall(ModelInstance modelInstance, WindowInstance windowInstance, int order) {
        renderSystem.pushScreenCall(modelInstance, null, windowInstance, order);
    }

    public void pushScreenCall(ModelInstance modelInstance, MaskStruct maskStruct, int order) {
        renderSystem.pushScreenCall(modelInstance, maskStruct, resolveDefaultWindow(), order);
    }

    public void pushScreenCall(
            ModelInstance modelInstance,
            MaskStruct maskStruct,
            WindowInstance windowInstance,
            int order) {
        renderSystem.pushScreenCall(modelInstance, maskStruct, windowInstance, order);
    }

    public void pushCompositeCall(
            MaterialInstance materialInstance,
            CompositeBufferInstance compositeBufferInstance,
            FBOInstance fboInstance) {
        renderSystem.pushCompositeCall(
                materialInstance, compositeBufferInstance, null, fboInstance, resolveDefaultWindow());
    }

    public void pushCompositeCall(
            MaterialInstance materialInstance,
            CompositeBufferInstance compositeBufferInstance,
            FBOInstance fboInstance,
            WindowInstance windowInstance) {
        renderSystem.pushCompositeCall(materialInstance, compositeBufferInstance, null, fboInstance, windowInstance);
    }

    public void pushCompositeCall(
            MaterialInstance materialInstance,
            CompositeBufferInstance compositeBufferInstance,
            MaskStruct maskStruct,
            FBOInstance fboInstance,
            WindowInstance windowInstance) {
        renderSystem.pushCompositeCall(
                materialInstance, compositeBufferInstance, maskStruct, fboInstance, windowInstance);
    }

    public void releaseCompositeBuffer(CompositeBufferInstance compositeBufferInstance) {
        renderSystem.releaseCompositeBuffer(compositeBufferInstance);
    }

    public void ensureFboRendered(FBOInstance fboInstance, WindowInstance windowInstance) {
        renderSystem.ensureTargetQueued(fboInstance, windowInstance);
    }

    // Skinned Calls \\

    public void clearSkinnedBuffers() {
        skinnedBufferManager.clearAll();
    }

    public void pushSkinnedCall(
            MeshHandle meshHandle,
            MaterialInstance materialInstance,
            Matrix4 modelMatrix,
            SkinnedAppearanceStruct skinnedAppearanceStruct,
            Matrix4[] skinningMatrices,
            FBOInstance fboInstance) {
        renderSystem.pushSkinnedCall(
                meshHandle,
                materialInstance,
                modelMatrix,
                skinnedAppearanceStruct,
                skinningMatrices,
                fboInstance,
                resolveDefaultWindow());
    }

    public void pushSkinnedCall(
            MeshHandle meshHandle,
            MaterialInstance materialInstance,
            Matrix4 modelMatrix,
            SkinnedAppearanceStruct skinnedAppearanceStruct,
            Matrix4[] skinningMatrices,
            FBOInstance fboInstance,
            WindowInstance windowInstance) {
        renderSystem.pushSkinnedCall(
                meshHandle,
                materialInstance,
                modelMatrix,
                skinnedAppearanceStruct,
                skinningMatrices,
                fboInstance,
                windowInstance);
    }

    // Window Resources \\

    public void resizeWindowResources(WindowInstance windowInstance) {
        fboManager.resizeWindowRelative(windowInstance, windowInstance.getWidth(), windowInstance.getHeight());
    }

    public void migrateWindowResources(WindowInstance windowInstance, WindowInstance previousGLWindowInstance) {
        fboManager.migrateWindowFbos(windowInstance, previousGLWindowInstance);
    }

    public void removeWindowResources(WindowInstance windowInstance) {

        renderSystem.removeWindowResources(windowInstance);
        fboRenderSystem.removeWindowResources(windowInstance);
        fboManager.releaseWindowFbos(windowInstance);

        if (windowInstance.hasNativeHandle())
            removeProfilerResources(windowInstance);
    }

    private void removeProfilerResources(WindowInstance windowInstance) {

        internal.windowPlatform.makeContextCurrent(windowInstance);
        profilerManager.removeGpuWindow(windowInstance);
        internal.windowPlatform.restoreMainContext();
    }

    // Utility \\

    private WindowInstance resolveDefaultWindow() {

        WindowInstance windowInstance = windowManager.getRenderWindow();

        if (windowInstance != null)
            return windowInstance.getGLWindow();

        WindowInstance contextWindowInstance = windowManager.getContextWindow();

        if (contextWindowInstance != null)
            return contextWindowInstance.getGLWindow();

        return windowManager.getMainWindow();
    }
}
