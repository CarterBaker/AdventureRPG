package application.bootstrap.renderpipeline.pbomanager;

import java.nio.ByteBuffer;

import application.bootstrap.renderpipeline.fbo.FBOInstance;
import application.bootstrap.renderpipeline.pbo.PBOInstance;
import application.kernel.windowpipeline.window.WindowInstance;
import application.kernel.windowpipeline.windowmanager.WindowManager;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;

public class PBOManager extends ManagerPackage {

    /*
     * Owns pixel-pack buffers and the asynchronous readback behind every
     * PBOInstance. Buffers are regenerated when the serving window changes and
     * reallocated in place when only the size changes. A capture reads the
     * front buffer, or a render target's first color attachment. Callers make
     * the right context current first.
     */

    // Internal
    private WindowManager windowManager;

    // Internal \\

    @Override
    protected void get() {
        this.windowManager = get(WindowManager.class);
    }

    // Creation \\

    public PBOInstance createPbo(WindowInstance windowInstance, int width, int height) {

        WindowInstance previousWindowInstance = windowManager.getContextWindow();

        internal.windowPlatform.makeContextCurrent(windowInstance);

        int pboA = PBOGLSLUtility.genPackBuffer();
        int pboB = PBOGLSLUtility.genPackBuffer();

        allocateBoth(pboA, pboB, width, height);

        if (previousWindowInstance != null)
            internal.windowPlatform.makeContextCurrent(previousWindowInstance);
        else
            internal.windowPlatform.restoreMainContext();

        PBOInstance pboInstance = create(PBOInstance.class);

        pboInstance.constructor(pboA, pboB, windowInstance, width, height);

        return pboInstance;
    }

    // Capture \\

    public boolean capture(
            PBOInstance pboInstance,
            WindowInstance windowInstance,
            int width,
            int height,
            ByteBuffer destination) {

        reconcile(pboInstance, windowInstance, width, height);

        int retrieveSlot = 1 - pboInstance.getWriteSlot();
        boolean hasFrame = pboInstance.getPending()[retrieveSlot];

        if (hasFrame)
            retrieveSlot(pboInstance, retrieveSlot, destination);

        queueSlot(pboInstance, pboInstance.getWriteSlot());
        pboInstance.getPending()[pboInstance.getWriteSlot()] = true;
        pboInstance.advanceWriteSlot();

        return hasFrame;
    }

    public boolean captureFbo(
            PBOInstance pboInstance,
            WindowInstance windowInstance,
            FBOInstance fboInstance,
            ByteBuffer destination) {

        reconcile(pboInstance, windowInstance, fboInstance.getWidth(), fboInstance.getHeight());

        int retrieveSlot = 1 - pboInstance.getWriteSlot();
        boolean hasFrame = pboInstance.getPending()[retrieveSlot];

        if (hasFrame)
            retrieveSlot(pboInstance, retrieveSlot, destination);

        PBOGLSLUtility.bindPackBuffer(pboInstance.getPboHandles()[pboInstance.getWriteSlot()]);
        PBOGLSLUtility.queueFramebufferRead(
                fboInstance.getFramebuffers().getInt(0), pboInstance.getWidth(), pboInstance.getHeight());
        PBOGLSLUtility.unbindPackBuffer();
        pboInstance.getPending()[pboInstance.getWriteSlot()] = true;
        pboInstance.advanceWriteSlot();

        return hasFrame;
    }

    public void queue(PBOInstance pboInstance, WindowInstance windowInstance, int width, int height) {

        reconcile(pboInstance, windowInstance, width, height);

        queueSlot(pboInstance, pboInstance.getWriteSlot());
        pboInstance.getPending()[pboInstance.getWriteSlot()] = true;
        pboInstance.advanceWriteSlot();
    }

    public boolean tryRetrieve(PBOInstance pboInstance, ByteBuffer destination) {

        int retrieveSlot = 1 - pboInstance.getWriteSlot();

        if (!pboInstance.getPending()[retrieveSlot])
            return false;

        retrieveSlot(pboInstance, retrieveSlot, destination);

        return true;
    }

    // Utility \\

    private void reconcile(PBOInstance pboInstance, WindowInstance windowInstance, int width, int height) {

        boolean windowChanged = pboInstance.getAllocatedWindow() != windowInstance;

        if (!windowChanged && pboInstance.getWidth() == width && pboInstance.getHeight() == height)
            return;

        if (windowChanged) {
            pboInstance.setPboHandles(PBOGLSLUtility.genPackBuffer(), PBOGLSLUtility.genPackBuffer());
            pboInstance.setAllocatedWindow(windowInstance);
        }

        allocateBoth(pboInstance.getPboHandles()[0], pboInstance.getPboHandles()[1], width, height);
        pboInstance.setSize(width, height);
        pboInstance.getPending()[0] = false;
        pboInstance.getPending()[1] = false;
    }

    private void allocateBoth(int pboA, int pboB, int width, int height) {

        int byteCount = width * height * EngineSetting.BYTES_PER_PIXEL_BGRA;

        PBOGLSLUtility.bindPackBuffer(pboA);
        PBOGLSLUtility.allocatePackBuffer(byteCount);
        PBOGLSLUtility.bindPackBuffer(pboB);
        PBOGLSLUtility.allocatePackBuffer(byteCount);
        PBOGLSLUtility.unbindPackBuffer();
    }

    private void queueSlot(PBOInstance pboInstance, int slot) {

        PBOGLSLUtility.bindPackBuffer(pboInstance.getPboHandles()[slot]);
        PBOGLSLUtility.queueRead(pboInstance.getWidth(), pboInstance.getHeight());
        PBOGLSLUtility.unbindPackBuffer();
    }

    private void retrieveSlot(PBOInstance pboInstance, int slot, ByteBuffer destination) {

        int byteCount = pboInstance.getWidth() * pboInstance.getHeight() * EngineSetting.BYTES_PER_PIXEL_BGRA;

        PBOGLSLUtility.bindPackBuffer(pboInstance.getPboHandles()[slot]);
        PBOGLSLUtility.retrieve(byteCount, destination);
        PBOGLSLUtility.unbindPackBuffer();
        pboInstance.getPending()[slot] = false;
    }
}
