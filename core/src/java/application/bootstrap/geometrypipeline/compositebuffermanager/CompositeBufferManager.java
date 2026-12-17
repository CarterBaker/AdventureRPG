package application.bootstrap.geometrypipeline.compositebuffermanager;

import application.bootstrap.geometrypipeline.compositebuffer.CompositeBufferData;
import application.bootstrap.geometrypipeline.compositebuffer.CompositeBufferInstance;
import application.bootstrap.geometrypipeline.mesh.MeshHandle;
import application.bootstrap.renderpipeline.rendermanager.RenderManager;
import engine.root.ManagerPackage;

public class CompositeBufferManager extends ManagerPackage {

    /*
     * Creates, grows, and disposes CompositeBufferInstances.
     * Upload and draw are the responsibility of CompositeRenderSystem.
     * dispose() is the one teardown: it empties the buffer, so a draw queued
     * before its release passes it over, and frees its own GPU objects and
     * every copy the renderer made of it for a window.
     */

    // Internal
    private RenderManager renderManager;

    // Internal \\

    @Override
    protected void get() {
        this.renderManager = get(RenderManager.class);
    }

    // Constructor \\

    public void constructor(
            CompositeBufferInstance compositeBufferInstance,
            MeshHandle meshHandle,
            int[] instanceAttrSizes) {

        CompositeBufferData compositeBufferData = new CompositeBufferData(meshHandle, instanceAttrSizes);

        compositeBufferInstance.constructor(compositeBufferData);

        int vbo = CompositeBufferGLSLUtility.createDynamicInstanceVBO(compositeBufferInstance.getMaxInstances(),
                compositeBufferInstance.getFloatsPerInstance());
        int vao = CompositeBufferGLSLUtility.createInstancedVAO(
                meshHandle.getVertexHandle(),
                meshHandle.getAttrSizes(),
                meshHandle.getIndexHandle(),
                vbo,
                instanceAttrSizes);

        compositeBufferInstance.setInstanceVBO(vbo);
        compositeBufferInstance.setCompositeVAO(vao);
    }

    // Grow \\

    public void grow(CompositeBufferInstance compositeBufferInstance) {

        CompositeBufferGLSLUtility.deleteBuffer(compositeBufferInstance.getInstanceVBO());
        CompositeBufferGLSLUtility.deleteVAO(compositeBufferInstance.getCompositeVAO());

        int vbo = CompositeBufferGLSLUtility.createDynamicInstanceVBO(compositeBufferInstance.getMaxInstances(),
                compositeBufferInstance.getFloatsPerInstance());
        int vao = CompositeBufferGLSLUtility.createInstancedVAO(
                compositeBufferInstance.getMeshHandle().getVertexHandle(),
                compositeBufferInstance.getMeshHandle().getAttrSizes(),
                compositeBufferInstance.getMeshHandle().getIndexHandle(),
                vbo,
                compositeBufferInstance.getInstanceAttrSizes());

        compositeBufferInstance.setInstanceVBO(vbo);
        compositeBufferInstance.setCompositeVAO(vao);
        compositeBufferInstance.clearNeedsGpuRealloc();
    }

    // Dispose \\

    public void dispose(CompositeBufferInstance compositeBufferInstance) {

        compositeBufferInstance.clear();
        CompositeBufferGLSLUtility.deleteBuffer(compositeBufferInstance.getInstanceVBO());
        CompositeBufferGLSLUtility.deleteVAO(compositeBufferInstance.getCompositeVAO());
        renderManager.releaseCompositeBuffer(compositeBufferInstance);
    }
}