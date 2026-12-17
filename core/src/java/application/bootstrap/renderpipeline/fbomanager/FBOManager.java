package application.bootstrap.renderpipeline.fbomanager;

import java.nio.ByteBuffer;

import application.bootstrap.renderpipeline.fbo.AttachmentStruct;
import application.bootstrap.renderpipeline.fbo.FBOData;
import application.bootstrap.renderpipeline.fbo.FBOInstance;
import application.bootstrap.renderpipeline.fbo.FBOSizingStrategy;
import application.bootstrap.renderpipeline.rendermanager.FBORenderSystem;
import application.kernel.windowpipeline.window.WindowInstance;
import application.kernel.windowpipeline.windowmanager.WindowManager;
import engine.root.ManagerPackage;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class FBOManager extends ManagerPackage {

    /*
     * Owns FBO registration, canonical instances and per-window clones, keeping
     * every window-relative instance sized to its window. Only OS windows
     * resize global FBOs. Reparented windows rebuild their framebuffers in the
     * new GL context, and released clones are deleted a frame later inside the
     * context that owns them. writeColor() fills a target's color from pixels
     * read back earlier, so a recording can draw an overlay it captured.
     */

    // Internal
    private FBOBuilder fboBuilder;
    private WindowManager windowManager;
    private FBORenderSystem fboRenderSystem;

    // Data Registry
    private Object2ObjectOpenHashMap<String, FBOData> fboName2Data;
    private ObjectArrayList<FBOData> orderedFboData;

    // Instance Registry
    private Object2ObjectOpenHashMap<String, FBOInstance> fboName2Instance;

    // Resize Tracking
    private Object2ObjectOpenHashMap<WindowInstance, ObjectArrayList<FBOInstance>> window2RelativeInstances;

    // Clone Tracking
    private Object2ObjectOpenHashMap<WindowInstance, ObjectArrayList<FBOInstance>> window2ClonedInstances;

    // Release
    private Object2ObjectOpenHashMap<WindowInstance, ObjectArrayList<FBOInstance>> glWindow2PendingReleases;

    // Internal \\

    @Override
    protected void create() {

        this.fboName2Data = new Object2ObjectOpenHashMap<>();
        this.fboName2Instance = new Object2ObjectOpenHashMap<>();
        this.orderedFboData = new ObjectArrayList<>();
        this.window2RelativeInstances = new Object2ObjectOpenHashMap<>();
        this.window2ClonedInstances = new Object2ObjectOpenHashMap<>();
        this.glWindow2PendingReleases = new Object2ObjectOpenHashMap<>();
        create(FBOLoader.class);
    }

    @Override
    protected void get() {

        this.fboBuilder = get(FBOBuilder.class);
        this.windowManager = get(WindowManager.class);
        this.fboRenderSystem = get(FBORenderSystem.class);
    }

    @Override
    protected void update() {
        flushPendingReleases();
    }

    // Management \\

    void addFboData(FBOData fboData) {

        String name = fboData.getName();

        if (fboName2Data.containsKey(name))
            return;

        fboName2Data.put(name, fboData);
        orderedFboData.add(fboData);
    }

    // On-Demand \\

    public void request(String fboName) {
        ((FBOLoader) internalLoader).request(fboName);
    }

    // Bind \\

    public void bind(FBOInstance fboInstance) {

        if (fboInstance == null) {
            unbind();
            return;
        }

        if (fboInstance.getFramebuffers().isEmpty()) {
            unbind();
            return;
        }

        FBOGLSLUtility.bindFramebuffer(fboInstance.getFramebuffers().getInt(0));
        FBOGLSLUtility.setViewport(fboInstance.getWidth(), fboInstance.getHeight());
    }

    public void unbind() {
        FBOGLSLUtility.unbindFramebuffer();
    }

    // Resize \\

    public void resize(FBOInstance fboInstance, int width, int height) {

        if (fboInstance == null || width <= 0 || height <= 0)
            return;

        if (fboInstance.getWidth() == width && fboInstance.getHeight() == height)
            return;

        ObjectArrayList<AttachmentStruct> attachments = fboInstance.getFboData().getAttachments();
        int colorIndex = 0;

        for (int i = 0; i < attachments.size(); i++) {
            AttachmentStruct attachmentStruct = attachments.get(i);

            if (attachmentStruct.isDepth()) {
                if (!fboInstance.getDepthTextures().isEmpty())
                    FBOGLSLUtility.resizeDepthTexture(fboInstance.getDepthTextures().getInt(0), width, height);
            }
            else {

                if (colorIndex < fboInstance.getTextures().size())
                    FBOGLSLUtility.resizeColorTexture(
                            fboInstance.getTextures().getInt(colorIndex),
                            attachmentStruct.getInternalFormat(),
                            width, height);

                colorIndex++;
            }
        }

        fboInstance.setSize(width, height);
    }

    public void resize(String name, int width, int height) {
        resize(getFbo(name), width, height);
    }

    public void resizeWindowRelative(WindowInstance windowInstance, int width, int height) {
        if (!windowInstance.hasNativeHandle()) {
            resizeTracked(windowInstance, width, height);
        } else {
            resizeTracked(null, width, height);
            resizeTracked(windowInstance, width, height);
        }
    }

    // Write \\

    public void writeColor(
            FBOInstance fboInstance,
            int width,
            int height,
            ByteBuffer bgraPixels,
            WindowInstance windowInstance) {

        WindowInstance previousWindowInstance = enterContext(windowInstance);

        resize(fboInstance, width, height);
        FBOGLSLUtility.writeColorTexture(fboInstance.getTextures().getInt(0), width, height, bgraPixels);
        exitContext(previousWindowInstance);
    }

    // Migration \\

    public void migrateWindowFbos(WindowInstance windowInstance, WindowInstance previousGLWindowInstance) {

        ObjectArrayList<FBOInstance> instances = window2ClonedInstances.get(windowInstance);

        if (instances == null || previousGLWindowInstance == windowInstance.getGLWindow())
            return;

        WindowInstance previousWindowInstance = windowManager.getContextWindow();
        deleteFramebuffers(previousGLWindowInstance, instances);
        internal.windowPlatform.makeContextCurrent(windowInstance.getGLWindow());

        for (int i = 0; i < instances.size(); i++) {
            FBOInstance fboInstance = instances.get(i);
            fboInstance.getFramebuffers().add(fboBuilder.buildFramebuffer(
                    fboInstance.getFboData(), fboInstance.getTextures(), fboInstance.getDepthTextures()));
        }

        exitContext(previousWindowInstance);
    }

    // Release \\

    public void releaseWindowFbos(WindowInstance windowInstance) {

        ObjectArrayList<FBOInstance> instances = window2ClonedInstances.remove(windowInstance);
        window2RelativeInstances.remove(windowInstance);

        if (instances == null)
            return;

        WindowInstance glWindowInstance = windowInstance.getGLWindow();
        ObjectArrayList<FBOInstance> pending = glWindow2PendingReleases.get(glWindowInstance);

        if (pending == null) {
            pending = new ObjectArrayList<>();
            glWindow2PendingReleases.put(glWindowInstance, pending);
        }

        pending.addAll(instances);
    }

    private void flushPendingReleases() {

        if (glWindow2PendingReleases.isEmpty())
            return;

        WindowInstance previousWindowInstance = windowManager.getContextWindow();

        for (Object2ObjectOpenHashMap.Entry<WindowInstance, ObjectArrayList<FBOInstance>> entry
                : glWindow2PendingReleases.object2ObjectEntrySet()) {
            deleteFramebuffers(entry.getKey(), entry.getValue());
            deleteTextures(entry.getValue());
        }

        glWindow2PendingReleases.clear();
        exitContext(previousWindowInstance);
    }

    private void deleteFramebuffers(WindowInstance windowInstance, ObjectArrayList<FBOInstance> instances) {

        boolean contextAlive = windowInstance.hasNativeHandle();

        if (contextAlive)
            internal.windowPlatform.makeContextCurrent(windowInstance);

        for (int i = 0; i < instances.size(); i++) {

            IntArrayList framebuffers = instances.get(i).getFramebuffers();

            if (contextAlive)
                for (int j = 0; j < framebuffers.size(); j++)
                    FBOGLSLUtility.deleteFramebuffer(framebuffers.getInt(j));

            framebuffers.clear();
        }
    }

    private void deleteTextures(ObjectArrayList<FBOInstance> instances) {

        for (int i = 0; i < instances.size(); i++) {

            FBOInstance fboInstance = instances.get(i);

            for (int j = 0; j < fboInstance.getTextures().size(); j++)
                FBOGLSLUtility.deleteTexture(fboInstance.getTextures().getInt(j));

            for (int j = 0; j < fboInstance.getDepthTextures().size(); j++)
                FBOGLSLUtility.deleteTexture(fboInstance.getDepthTextures().getInt(j));

            fboInstance.getTextures().clear();
            fboInstance.getDepthTextures().clear();
            fboRenderSystem.removeBlitModel(fboInstance);
        }
    }

    // Utility \\

    private FBOData resolveFboData(String name) {

        FBOData fboData = fboName2Data.get(name);

        if (fboData == null) {
            request(name);
            fboData = fboName2Data.get(name);
        }

        if (fboData == null)
            throwException("FBO not found in catalog: " + name);

        return fboData;
    }

    private void resizeTracked(WindowInstance windowInstance, int width, int height) {

        ObjectArrayList<FBOInstance> instances = window2RelativeInstances.get(windowInstance);

        if (instances == null)
            return;

        Object[] elements = instances.elements();
        int count = instances.size();

        for (int i = 0; i < count; i++) {
            FBOInstance fboInstance = (FBOInstance) elements[i];
            FBOData fboData = fboInstance.getFboData();

            resize(fboInstance, fboData.scaleWindowDimension(width), fboData.scaleWindowDimension(height));
        }
    }

    private void track(
            Object2ObjectOpenHashMap<WindowInstance, ObjectArrayList<FBOInstance>> window2Instances,
            FBOInstance fboInstance,
            WindowInstance windowInstance) {

        ObjectArrayList<FBOInstance> instances = window2Instances.get(windowInstance);

        if (instances == null) {
            instances = new ObjectArrayList<>();
            window2Instances.put(windowInstance, instances);
        }

        instances.add(fboInstance);
    }

    private WindowInstance enterContext(WindowInstance windowInstance) {

        WindowInstance previousWindowInstance = windowManager.getContextWindow();

        internal.windowPlatform.makeContextCurrent(windowInstance.getGLWindow());

        return previousWindowInstance;
    }

    private void exitContext(WindowInstance previousWindowInstance) {
        if (previousWindowInstance != null)
            internal.windowPlatform.makeContextCurrent(previousWindowInstance.getGLWindow());
        else
            internal.windowPlatform.restoreMainContext();
    }

    // Accessible \\

    public FBOInstance getFbo(String name) {
        FBOInstance fboInstance = fboName2Instance.get(name);

        if (fboInstance != null)
            return fboInstance;

        FBOData fboData = resolveFboData(name);
        fboInstance = fboBuilder.buildInstance(fboData);
        fboName2Instance.put(name, fboInstance);

        if (fboData.getSizingStrategy() == FBOSizingStrategy.WINDOW_RELATIVE)
            track(window2RelativeInstances, fboInstance, null);

        return fboInstance;
    }

    public FBOInstance cloneFbo(String name, WindowInstance windowInstance) {
        FBOData fboData = resolveFboData(name);

        WindowInstance previousWindowInstance = enterContext(windowInstance);
        FBOInstance fboInstance = fboBuilder.buildInstance(fboData);
        exitContext(previousWindowInstance);

        track(window2ClonedInstances, fboInstance, windowInstance);

        if (fboData.getSizingStrategy() == FBOSizingStrategy.WINDOW_RELATIVE)
            track(window2RelativeInstances, fboInstance, windowInstance);

        return fboInstance;
    }
}
