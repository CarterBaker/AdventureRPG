package application.bootstrap.renderpipeline.rendermanager;

import java.nio.FloatBuffer;

import application.bootstrap.geometrypipeline.compositebuffer.CompositeBufferInstance;
import application.bootstrap.renderpipeline.RenderSetting;
import application.bootstrap.renderpipeline.fbo.FBOInstance;
import application.bootstrap.renderpipeline.render.CompositeBatchStruct;
import application.bootstrap.renderpipeline.render.MaskStruct;
import application.bootstrap.renderpipeline.render.RenderQueueHandle;
import application.bootstrap.shaderpipeline.material.MaterialInstance;
import application.bootstrap.shaderpipeline.shader.ShaderHandle;
import application.bootstrap.shaderpipeline.ubo.UBOHandle;
import application.bootstrap.shaderpipeline.uniforms.UniformStruct;
import application.kernel.profilerpipeline.profilermanager.ProfilerManager;
import application.kernel.windowpipeline.window.WindowInstance;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import engine.util.memory.BufferUtility;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class CompositeRenderSystem extends SystemPackage {

    /*
     * Collects instanced composite submissions during update, uploads instance
     * data, and draws every batch after the depth-sorted pass. Into targets
     * with depth it depth-tests like scene geometry; elsewhere it draws on top
     * with blending, scissored to any mask. Iteration is index-based over
     * reused arrays. Each batch is a profiler GPU scope. A released buffer
     * gives back its GPU objects in every window that drew it: its instance
     * data at once, and its vertex arrays, which belong to one window's
     * context, on that window's next draw or when the window closes.
     */

    // Internal
    private ProfilerManager profilerManager;

    // Per Window GPU Cache
    private Object2ObjectOpenHashMap<WindowInstance,
            Object2ObjectOpenHashMap<CompositeBufferInstance, WindowBufferGpuState>> window2BufferGpuState;

    // Retired
    private Object2ObjectOpenHashMap<WindowInstance, IntArrayList> window2RetiredVAOs;

    // Upload Scratch
    private FloatBuffer uploadBuffer;

    // Internal \\

    @Override
    protected void create() {

        this.window2BufferGpuState = new Object2ObjectOpenHashMap<>();
        this.window2RetiredVAOs = new Object2ObjectOpenHashMap<>();
    }

    @Override
    protected void get() {
        this.profilerManager = get(ProfilerManager.class);
    }

    // Submit \\

    public void submit(
            MaterialInstance materialInstance,
            CompositeBufferInstance compositeBufferInstance,
            MaskStruct maskStruct,
            FBOInstance fboInstance,
            WindowInstance windowInstance) {

        if (compositeBufferInstance.isEmpty())
            return;

        RenderQueueHandle renderQueueHandle = windowInstance.getShownRenderQueueHandle();

        if (renderQueueHandle == null)
            return;

        int id = materialInstance.getMaterialID();
        CompositeBatchStruct compositeBatchStruct;

        if (fboInstance == null) {
            compositeBatchStruct = renderQueueHandle.screenCompositeMaterialBatches.get(id);

            if (compositeBatchStruct == null) {
                compositeBatchStruct = renderQueueHandle.acquireCompositeBatch(materialInstance);
                renderQueueHandle.screenCompositeMaterialBatches.put(id, compositeBatchStruct);
                renderQueueHandle.screenCompositeBatchList.add(compositeBatchStruct);
            }
        } else {
            Int2ObjectOpenHashMap<CompositeBatchStruct> materialBatches
                    = renderQueueHandle.fbo2CompositeMaterialBatches.get(fboInstance);

            if (materialBatches == null) {
                materialBatches = renderQueueHandle.acquireCompositeBatchMap();
                renderQueueHandle.fbo2CompositeMaterialBatches.put(fboInstance, materialBatches);
                renderQueueHandle.fbo2CompositeBatchList.put(
                        fboInstance, renderQueueHandle.acquireCompositeBatchList());
                renderQueueHandle.compositeFbos.add(fboInstance);
            }

            compositeBatchStruct = materialBatches.get(id);

            if (compositeBatchStruct == null) {
                compositeBatchStruct = renderQueueHandle.acquireCompositeBatch(materialInstance);
                materialBatches.put(id, compositeBatchStruct);
                renderQueueHandle.fbo2CompositeBatchList.get(fboInstance).add(compositeBatchStruct);
            }
        }

        compositeBatchStruct.add(compositeBufferInstance, materialInstance, maskStruct);
    }

    // Draw \\

    public void draw(RenderQueueHandle renderQueueHandle, FBOInstance fboInstance, WindowInstance windowInstance) {

        ObjectArrayList<CompositeBatchStruct> batches = fboInstance == null
                ? renderQueueHandle.screenCompositeBatchList
                : renderQueueHandle.fbo2CompositeBatchList.get(fboInstance);

        if (batches == null || batches.isEmpty())
            return;

        if (fboInstance == null)
            CompositeRenderGLSLUtility.beginScreenPass();
        else if (!fboInstance.getDepthTextures().isEmpty())
            CompositeRenderGLSLUtility.beginScenePass();
        else
            CompositeRenderGLSLUtility.beginUIPass(fboInstance.getFboData().isPremultipliedBlend());

        Object[] batchElements = batches.elements();
        int batchCount = batches.size();
        MaskStruct activeMaskStruct = null;

        for (int i = 0; i < batchCount; i++) {

            CompositeBatchStruct compositeBatchStruct = (CompositeBatchStruct) batchElements[i];

            if (compositeBatchStruct.isEmpty())
                continue;

            profilerManager.beginGpuBatch(
                    windowInstance, compositeBatchStruct.getMaterial().getShaderHandle().getShaderName());
            bindMaterial(compositeBatchStruct);

            ObjectArrayList<CompositeBufferInstance> buffers = compositeBatchStruct.getBuffers();
            Object[] bufferElements = buffers.elements();
            Object[] materialElements = compositeBatchStruct.getBufferMaterials().elements();
            Object[] maskElements = compositeBatchStruct.getBufferMasks().elements();
            int bufferCount = buffers.size();
            MaterialInstance materialInstance = null;

            for (int j = 0; j < bufferCount; j++) {

                MaterialInstance bufferMaterialInstance = (MaterialInstance) materialElements[j];

                if (bufferMaterialInstance != materialInstance) {
                    pushUniforms(bufferMaterialInstance);
                    materialInstance = bufferMaterialInstance;
                }

                activeMaskStruct = applyMask((MaskStruct) maskElements[j], activeMaskStruct);
                drawBuffer((CompositeBufferInstance) bufferElements[j], windowInstance);
            }

            compositeBatchStruct.clear();
            profilerManager.endGpuScope(windowInstance);
        }

        if (activeMaskStruct != null)
            CompositeRenderGLSLUtility.disableScissor();

        CompositeRenderGLSLUtility.endPass();
    }

    private MaskStruct applyMask(MaskStruct maskStruct, MaskStruct activeMaskStruct) {

        if (maskStruct == null ? activeMaskStruct == null : maskStruct.matches(activeMaskStruct))
            return activeMaskStruct;

        if (maskStruct != null)
            CompositeRenderGLSLUtility.enableScissor(
                    maskStruct.getX(), maskStruct.getY(), maskStruct.getW(), maskStruct.getH());
        else
            CompositeRenderGLSLUtility.disableScissor();

        return maskStruct;
    }

    public void drawScreen(RenderQueueHandle renderQueueHandle, WindowInstance windowInstance) {
        draw(renderQueueHandle, null, windowInstance);
    }

    // Upload and Draw \\

    private void drawBuffer(CompositeBufferInstance compositeBufferInstance, WindowInstance windowInstance) {

        if (compositeBufferInstance.isEmpty())
            return;

        WindowBufferGpuState gpuState = getOrCreateGpuState(compositeBufferInstance, windowInstance);

        if (gpuState.maxInstances < compositeBufferInstance.getMaxInstances()) {
            CompositeRenderGLSLUtility.deleteBuffer(gpuState.instanceVBO);
            CompositeRenderGLSLUtility.deleteVAO(gpuState.compositeVAO);
            gpuState.instanceVBO = EngineSetting.GL_HANDLE_NONE;
            gpuState.compositeVAO = EngineSetting.GL_HANDLE_NONE;
            gpuState.uploadedVersion = RenderSetting.COMPOSITE_UPLOAD_VERSION_UNINITIALIZED;
        }

        ensureGpuObjects(compositeBufferInstance, gpuState);
        upload(compositeBufferInstance, gpuState);

        CompositeRenderGLSLUtility.drawElementsInstanced(
                gpuState.compositeVAO,
                compositeBufferInstance.getIndexCount(),
                compositeBufferInstance.getInstanceCount());

        profilerManager.recordDraw(
                windowInstance,
                compositeBufferInstance.getIndexCount() / RenderSetting.TRIANGLE_VERTEX_COUNT
                        * compositeBufferInstance.getInstanceCount());
    }

    private void upload(CompositeBufferInstance compositeBufferInstance, WindowBufferGpuState gpuState) {

        int cpuVersion = compositeBufferInstance.getCompositeBufferData().getCpuVersion();

        if (gpuState.uploadedVersion == cpuVersion)
            return;

        int floatCount = compositeBufferInstance.getInstanceCount() * compositeBufferInstance.getFloatsPerInstance();

        uploadBuffer = BufferUtility.ensureCapacity(uploadBuffer, floatCount);

        uploadBuffer.put(compositeBufferInstance.getInstanceData(), 0, floatCount);
        uploadBuffer.flip();

        CompositeRenderGLSLUtility.updateInstanceVBO(gpuState.instanceVBO, uploadBuffer, floatCount);
        gpuState.uploadedVersion = cpuVersion;
    }

    // Bind \\

    private void bindMaterial(CompositeBatchStruct compositeBatchStruct) {

        MaterialInstance materialInstance = compositeBatchStruct.getMaterial();
        ShaderHandle shaderHandle = materialInstance.getShaderHandle();

        CompositeRenderGLSLUtility.useShader(shaderHandle.getGpuHandle());

        UBOHandle[] sourceUBOs = compositeBatchStruct.getMaterial().getSourceUBOArray();

        for (int i = 0; i < sourceUBOs.length; i++) {

            UBOHandle uboHandle = sourceUBOs[i];

            if (shaderHandle.claimBlockBinding(uboHandle.getBindingPoint()))
                CompositeRenderGLSLUtility.bindUniformBlock(
                        shaderHandle.getGpuHandle(),
                        uboHandle.getBlockName(),
                        uboHandle.getBindingPoint());

            CompositeRenderGLSLUtility.bindUniformBuffer(uboHandle.getBindingPoint(), uboHandle.getGpuHandle());
        }
    }

    private void pushUniforms(MaterialInstance materialInstance) {

        ObjectArrayList<String> uniformKeys = materialInstance.getUniformKeys();
        int textureUnit = 0;

        for (int i = 0; i < uniformKeys.size(); i++) {
            UniformStruct<?> uniform = materialInstance.getUniform(uniformKeys.get(i));

            if (uniform.attribute().isSampler()) {
                uniform.attribute().bindTexture(textureUnit);
                textureUnit++;
            }

            uniform.push();
        }
    }

    private void ensureGpuObjects(CompositeBufferInstance compositeBufferInstance, WindowBufferGpuState gpuState) {

        if (gpuState.instanceVBO != EngineSetting.GL_HANDLE_NONE
                && gpuState.compositeVAO != EngineSetting.GL_HANDLE_NONE)
            return;

        gpuState.instanceVBO = CompositeRenderGLSLUtility.createDynamicInstanceVBO(
                compositeBufferInstance.getMaxInstances(),
                compositeBufferInstance.getFloatsPerInstance());
        gpuState.compositeVAO = CompositeRenderGLSLUtility.createInstancedVAO(
                compositeBufferInstance.getMeshHandle().getVertexHandle(),
                compositeBufferInstance.getMeshHandle().getAttrSizes(),
                compositeBufferInstance.getMeshHandle().getIndexHandle(),
                gpuState.instanceVBO,
                compositeBufferInstance.getInstanceAttrSizes());
        gpuState.maxInstances = compositeBufferInstance.getMaxInstances();
    }

    private WindowBufferGpuState getOrCreateGpuState(
            CompositeBufferInstance compositeBufferInstance,
            WindowInstance windowInstance) {

        Object2ObjectOpenHashMap<CompositeBufferInstance, WindowBufferGpuState> buffer2State = window2BufferGpuState
                .get(windowInstance);

        if (buffer2State == null) {
            buffer2State = new Object2ObjectOpenHashMap<>();
            window2BufferGpuState.put(windowInstance, buffer2State);
        }

        WindowBufferGpuState gpuState = buffer2State.get(compositeBufferInstance);

        if (gpuState != null)
            return gpuState;

        gpuState = new WindowBufferGpuState();
        buffer2State.put(compositeBufferInstance, gpuState);

        return gpuState;
    }

    // Release \\

    public void releaseBuffer(CompositeBufferInstance compositeBufferInstance) {

        var iterator = window2BufferGpuState.object2ObjectEntrySet().fastIterator();

        while (iterator.hasNext()) {

            var entry = iterator.next();
            WindowBufferGpuState gpuState = entry.getValue().remove(compositeBufferInstance);

            if (gpuState == null)
                continue;

            CompositeRenderGLSLUtility.deleteBuffer(gpuState.instanceVBO);
            retireVAO(entry.getKey(), gpuState.compositeVAO);
        }
    }

    private void retireVAO(WindowInstance windowInstance, int vao) {

        if (vao == EngineSetting.GL_HANDLE_NONE)
            return;

        IntArrayList retiredVAOs = window2RetiredVAOs.get(windowInstance);

        if (retiredVAOs == null) {
            retiredVAOs = new IntArrayList();
            window2RetiredVAOs.put(windowInstance, retiredVAOs);
        }

        retiredVAOs.add(vao);
    }

    public void deleteRetiredVAOs(WindowInstance windowInstance) {

        IntArrayList retiredVAOs = window2RetiredVAOs.get(windowInstance);

        if (retiredVAOs == null || retiredVAOs.isEmpty())
            return;

        for (int i = 0; i < retiredVAOs.size(); i++)
            CompositeRenderGLSLUtility.deleteVAO(retiredVAOs.getInt(i));

        retiredVAOs.clear();
    }

    public void removeWindow(WindowInstance windowInstance) {

        deleteRetiredVAOs(windowInstance);
        window2RetiredVAOs.remove(windowInstance);

        Object2ObjectOpenHashMap<CompositeBufferInstance, WindowBufferGpuState> buffer2State = window2BufferGpuState
                .remove(windowInstance);

        if (buffer2State == null)
            return;

        for (WindowBufferGpuState gpuState : buffer2State.values()) {
            CompositeRenderGLSLUtility.deleteBuffer(gpuState.instanceVBO);
            CompositeRenderGLSLUtility.deleteVAO(gpuState.compositeVAO);
        }
    }

    private static class WindowBufferGpuState {
        private int compositeVAO;
        private int instanceVBO;
        private int uploadedVersion = RenderSetting.COMPOSITE_UPLOAD_VERSION_UNINITIALIZED;
        private int maxInstances;
    }
}
