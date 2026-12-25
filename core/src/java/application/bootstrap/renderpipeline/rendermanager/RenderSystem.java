package application.bootstrap.renderpipeline.rendermanager;

import application.bootstrap.geometrypipeline.compositebuffer.CompositeBufferInstance;
import application.bootstrap.geometrypipeline.mesh.MeshData;
import application.bootstrap.geometrypipeline.mesh.MeshHandle;
import application.bootstrap.geometrypipeline.model.ModelInstance;
import application.bootstrap.geometrypipeline.skinnedbuffer.SkinnedAppearanceStruct;
import application.bootstrap.geometrypipeline.skinnedbuffer.SkinnedBufferInstance;
import application.bootstrap.geometrypipeline.skinnedbuffermanager.SkinnedBufferManager;
import application.bootstrap.geometrypipeline.vaomanager.VAOManager;
import application.bootstrap.renderpipeline.RenderSetting;
import application.bootstrap.renderpipeline.cameramanager.CameraManager;
import application.bootstrap.renderpipeline.fbo.FBOInstance;
import application.bootstrap.renderpipeline.render.MaskStruct;
import application.bootstrap.renderpipeline.render.RenderBatchStruct;
import application.bootstrap.renderpipeline.render.RenderCallStruct;
import application.bootstrap.renderpipeline.render.RenderQueueHandle;
import application.bootstrap.renderpipeline.render.RetainedCallInstance;
import application.bootstrap.renderpipeline.render.RetainedTargetStruct;
import application.bootstrap.renderpipeline.render.SkinnedBatchStruct;
import application.bootstrap.shaderpipeline.material.MaterialInstance;
import application.bootstrap.shaderpipeline.shader.ShaderHandle;
import application.bootstrap.shaderpipeline.ubo.UBOHandle;
import application.bootstrap.shaderpipeline.ubo.UBOInstance;
import application.bootstrap.shaderpipeline.uniforms.UniformStruct;
import application.kernel.profilerpipeline.profilermanager.ProfilerManager;
import application.kernel.windowpipeline.window.WindowInstance;
import engine.graphics.color.Color;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import engine.util.mathematics.matrices.Matrix4;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntIterator;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class RenderSystem extends SystemPackage {

    /*
     * Drives all draw submission and flushing for a window's render queue —
     * depth-sorted batches, retained draws, screen passes, and skinned characters. A target's
     * per-frame and retained batches draw merged by depth band, the frame's first within a band, and the bands
     * laid over the skinned characters after them, so what blends there blends over a character too. Each render
     * target pass and each shader batch inside it is a profiler GPU scope,
     * and every draw is counted against it. The screen clears to nothing on
     * a transparent window and to black on any other, and screen passes lay
     * their alpha over as coverage, so whatever a transparent window leaves
     * undrawn shows the desktop behind it.
     */

    // Internal
    private CompositeRenderSystem compositeRenderSystem;
    private VAOManager vaoManager;
    private CameraManager cameraManager;
    private SkinnedBufferManager skinnedBufferManager;
    private ProfilerManager profilerManager;

    // Skinned VAO Cache
    private Int2ObjectOpenHashMap<Object2IntOpenHashMap<SkinnedBufferInstance>> windowID2SkinnedVAOCache;

    // Internal \\

    @Override
    protected void create() {
        this.windowID2SkinnedVAOCache = new Int2ObjectOpenHashMap<>();
    }

    @Override
    protected void get() {

        this.compositeRenderSystem = get(CompositeRenderSystem.class);
        this.vaoManager = get(VAOManager.class);
        this.cameraManager = get(CameraManager.class);
        this.skinnedBufferManager = get(SkinnedBufferManager.class);
        this.profilerManager = get(ProfilerManager.class);
    }

    // Draw \\

    void drawToMappedTargets(WindowInstance osWindowInstance) {

        compositeRenderSystem.deleteRetiredVAOs(osWindowInstance);

        RenderQueueHandle renderQueueHandle = osWindowInstance.getRenderQueueHandle();

        if (renderQueueHandle == null)
            return;

        Object[] fboObjects = renderQueueHandle.queuedFbos.elements();
        int fboCount = renderQueueHandle.queuedFbos.size();

        for (int f = 0; f < fboCount; f++) {
            FBOInstance targetFBOInstance = (FBOInstance) fboObjects[f];

            if (targetFBOInstance == null)
                continue;

            WindowInstance windowInstance = renderQueueHandle.fbo2Window.get(targetFBOInstance);

            if (windowInstance != null)
                cameraManager.pushCamera(windowInstance);

            profilerManager.beginGpuPass(osWindowInstance, targetFBOInstance.getFboData().getName());
            bindTarget(osWindowInstance, targetFBOInstance);
            RenderGLSLUtility.enableDepth();

            if (targetFBOInstance.getFboData().isPremultipliedBlend())
                RenderGLSLUtility.enablePremultipliedBlending();
            else
                RenderGLSLUtility.enableBlending();

            RenderGLSLUtility.disableCulling();

            Color clearColor = targetFBOInstance.getFboData().getClearColor();

            RenderGLSLUtility.clearBuffer(clearColor.r, clearColor.g, clearColor.b, clearColor.a);
            RenderGLSLUtility.clearDepthBuffer();

            drawDepthSortedBatches(renderQueueHandle, targetFBOInstance, osWindowInstance, false);
            drawSkinnedBatches(renderQueueHandle, targetFBOInstance, osWindowInstance);
            drawDepthSortedBatches(renderQueueHandle, targetFBOInstance, osWindowInstance, true);

            compositeRenderSystem.draw(renderQueueHandle, targetFBOInstance, osWindowInstance);
            targetFBOInstance.unbind();
            profilerManager.endGpuScope(osWindowInstance);
        }

        renderQueueHandle.rewindFrame();
    }

    void drawToTarget(WindowInstance windowInstance, FBOInstance fboInstance) {

        RenderQueueHandle renderQueueHandle = windowInstance.getRenderQueueHandle();

        if (renderQueueHandle == null)
            return;

        profilerManager.beginGpuPass(windowInstance, EngineSetting.PROFILER_GPU_SCREEN_PASS);
        bindTarget(windowInstance, fboInstance);
        RenderGLSLUtility.enableDepth();
        RenderGLSLUtility.enableScreenBlending();
        RenderGLSLUtility.disableCulling();
        RenderGLSLUtility.clearBuffer(0f, 0f, 0f, resolveScreenClearAlpha(windowInstance));
        RenderGLSLUtility.clearDepthBuffer();

        drawScreenPass(renderQueueHandle, windowInstance, RenderSetting.SCREEN_ORDER_BACKGROUND);
        compositeRenderSystem.drawScreen(renderQueueHandle, windowInstance);
        drawScreenPass(renderQueueHandle, windowInstance, RenderSetting.SCREEN_ORDER_FOREGROUND);

        renderQueueHandle.rewindFrame();

        if (fboInstance != null)
            fboInstance.unbind();

        profilerManager.endGpuScope(windowInstance);
    }

    private void drawDepthSortedBatches(
            RenderQueueHandle renderQueueHandle,
            FBOInstance fboInstance,
            WindowInstance windowInstance,
            boolean overSkinned) {

        IntArrayList depthOrder = renderQueueHandle.fbo2DepthOrder.get(fboInstance);

        Int2ObjectOpenHashMap<ObjectArrayList<RenderBatchStruct>> depth2BatchList
                = renderQueueHandle.fbo2Depth2BatchList.get(fboInstance);

        RetainedTargetStruct retainedTargetStruct = renderQueueHandle.getRetainedTarget(fboInstance);
        IntArrayList retainedDepthOrder = retainedTargetStruct == null ? null : retainedTargetStruct.getDepthOrder();
        int frameDepthCount = depthOrder == null || depth2BatchList == null ? 0 : depthOrder.size();
        int retainedDepthCount = retainedDepthOrder == null ? 0 : retainedDepthOrder.size();
        int frameIndex = 0;
        int retainedIndex = 0;

        while (frameIndex < frameDepthCount || retainedIndex < retainedDepthCount) {

            int frameDepth = frameIndex < frameDepthCount ? depthOrder.getInt(frameIndex) : Integer.MAX_VALUE;
            int retainedDepth = retainedIndex < retainedDepthCount
                    ? retainedDepthOrder.getInt(retainedIndex)
                    : Integer.MAX_VALUE;

            boolean drawn = Math.min(frameDepth, retainedDepth) >= RenderSetting.DEPTH_OVER_SKINNED == overSkinned;

            if (frameDepth <= retainedDepth) {
                if (drawn)
                    drawBatches(depth2BatchList.get(frameDepth), windowInstance);

                frameIndex++;
            } else {
                if (drawn)
                    drawBatches(retainedTargetStruct.getDepthBatchList(retainedIndex), windowInstance);

                retainedIndex++;
            }
        }
    }

    private void drawScreenPass(RenderQueueHandle renderQueueHandle, WindowInstance windowInstance, int order) {

        ObjectArrayList<RenderBatchStruct> batchList = renderQueueHandle.screenOrder2BatchList.get(order);

        if (batchList == null)
            return;

        RenderGLSLUtility.disableDepth();
        RenderGLSLUtility.enableScreenBlending();
        drawBatches(batchList, windowInstance);
        RenderGLSLUtility.enableDepth();
    }

    private float resolveScreenClearAlpha(WindowInstance windowInstance) {
        return internal.windowPlatform.isTransparent(windowInstance)
                ? EngineSetting.SCREEN_CLEAR_ALPHA_TRANSPARENT
                : EngineSetting.SCREEN_CLEAR_ALPHA_OPAQUE;
    }

    private void drawBatches(ObjectArrayList<RenderBatchStruct> batchList, WindowInstance windowInstance) {

        if (batchList == null)
            return;

        Object[] batchElements = batchList.elements();
        int batchCount = batchList.size();

        MaskStruct activeMaskStruct = null;

        for (int b = 0; b < batchCount; b++) {

            RenderBatchStruct renderBatchStruct = (RenderBatchStruct) batchElements[b];

            if (renderBatchStruct.isEmpty())
                continue;

            MaterialInstance materialInstance = renderBatchStruct.getRepresentativeMaterial();

            profilerManager.beginGpuBatch(windowInstance, materialInstance.getShaderHandle().getShaderName());
            bindMaterial(materialInstance);
            bindSourceUBOs(renderBatchStruct);

            boolean tessellated = materialInstance.usesTessellation();

            if (tessellated)
                RenderGLSLUtility.setPatchVertices(materialInstance.getPatchVertexCount());

            ObjectArrayList<RenderCallStruct> renderCalls = renderBatchStruct.getRenderCalls();
            Object[] callElements = renderCalls.elements();
            int callCount = renderCalls.size();

            for (int i = 0; i < callCount; i++) {

                RenderCallStruct renderCallStruct = (RenderCallStruct) callElements[i];
                MaskStruct callMaskStruct = renderCallStruct.getMask();

                if (callMaskStruct == null ? activeMaskStruct != null : !callMaskStruct.matches(activeMaskStruct)) {
                    if (callMaskStruct != null)
                        RenderGLSLUtility.enableScissor(
                                callMaskStruct.getX(), callMaskStruct.getY(),
                                callMaskStruct.getW(), callMaskStruct.getH());
                    else
                        RenderGLSLUtility.disableScissor();

                    activeMaskStruct = callMaskStruct;
                }

                pushInstanceUBOs(renderCallStruct);
                pushInstanceUniforms(renderCallStruct);
                drawBatchedRenderCall(renderCallStruct, windowInstance, tessellated);
            }

            renderBatchStruct.clear();
            profilerManager.endGpuScope(windowInstance);
        }

        if (activeMaskStruct != null)
            RenderGLSLUtility.disableScissor();
    }

    private void bindTarget(WindowInstance windowInstance, FBOInstance fboInstance) {

        if (fboInstance == null) {
            internal.windowPlatform.makeContextCurrent(windowInstance);
            RenderGLSLUtility.unbindFramebuffer();
            RenderGLSLUtility.setViewport(windowInstance.getWidth(), windowInstance.getHeight());
            return;
        }

        fboInstance.bind();
    }

    private void bindMaterial(MaterialInstance materialInstance) {
        RenderGLSLUtility.useShader(materialInstance.getShaderHandle().getGpuHandle());
    }

    private void bindSourceUBOs(RenderBatchStruct renderBatchStruct) {

        UBOHandle[] handles = renderBatchStruct.getRepresentativeMaterial().getSourceUBOArray();
        ShaderHandle shaderHandle = renderBatchStruct.getRepresentativeMaterial().getShaderHandle();

        for (int i = 0; i < handles.length; i++) {
            UBOHandle uboHandle = handles[i];

            bindUBO(shaderHandle, uboHandle.getBlockName(), uboHandle.getBindingPoint(), uboHandle.getGpuHandle());
        }
    }

    private void pushInstanceUBOs(RenderCallStruct renderCallStruct) {

        UBOInstance[] instances = renderCallStruct.getCachedInstanceUBOs();
        int instanceCount = renderCallStruct.getCachedInstanceUBOCount();
        ShaderHandle shaderHandle = renderCallStruct.getMaterialInstance().getShaderHandle();

        for (int i = 0; i < instanceCount; i++) {
            UBOInstance uboInstance = instances[i];

            bindUBO(
                    shaderHandle,
                    uboInstance.getBlockName(),
                    uboInstance.getBindingPoint(),
                    uboInstance.getGpuHandle());
        }
    }

    private void bindUBO(ShaderHandle shaderHandle, String blockName, int bindingPoint, int gpuHandle) {

        if (shaderHandle.claimBlockBinding(bindingPoint))
            RenderGLSLUtility.bindUniformBlockToProgram(shaderHandle.getGpuHandle(), blockName, bindingPoint);

        RenderGLSLUtility.bindUniformBuffer(bindingPoint, gpuHandle);
    }

    private void pushInstanceUniforms(RenderCallStruct renderCallStruct) {

        UniformStruct<?>[] uniforms = renderCallStruct.getCachedUniforms();
        int uniformCount = renderCallStruct.getCachedUniformCount();
        int textureUnit = 0;

        for (int i = 0; i < uniformCount; i++) {

            UniformStruct<?> uniform = uniforms[i];

            if (uniform.attribute().isSampler()) {
                uniform.attribute().bindTexture(textureUnit);
                RenderGLSLUtility.bindSamplerUniform(uniform.getUniformHandle(), textureUnit);
                textureUnit++;
            }
            else
                uniform.push();
        }
    }

    private void drawBatchedRenderCall(
            RenderCallStruct renderCallStruct,
            WindowInstance windowInstance,
            boolean tessellated) {

        ModelInstance modelInstance = renderCallStruct.getModelInstance();
        MeshData meshData = modelInstance.getMeshData();
        int vao = vaoManager.getVAOForWindow(meshData, windowInstance.getWindowID());

        RenderGLSLUtility.bindVAO(vao);

        int triangles;

        if (tessellated) {
            RenderGLSLUtility.drawPatches(meshData.getVertexCount());
            triangles = meshData.getVertexCount() / RenderSetting.QUAD_VERTEX_COUNT
                    * (RenderSetting.QUAD_INDEX_COUNT / RenderSetting.TRIANGLE_VERTEX_COUNT);
        } else {
            RenderGLSLUtility.drawElements(modelInstance.getIndexCount(), modelInstance.getIndexType());
            triangles = modelInstance.getIndexCount() / RenderSetting.TRIANGLE_VERTEX_COUNT;
        }

        RenderGLSLUtility.unbindVAO();
        profilerManager.recordDraw(windowInstance, triangles);
    }

    // Submit \\

    void pushRenderCall(
            ModelInstance modelInstance,
            FBOInstance fboInstance,
            int depth,
            MaskStruct maskStruct,
            WindowInstance windowInstance) {

        RenderQueueHandle renderQueueHandle = windowInstance.getShownRenderQueueHandle();

        if (renderQueueHandle == null || renderQueueHandle.isRenderBufferFull() || fboInstance == null)
            return;

        RenderCallStruct renderCallStruct = renderQueueHandle.nextCall();

        renderCallStruct.init(modelInstance, maskStruct);

        MaterialInstance materialInstance = modelInstance.getMaterial();
        int materialID = materialInstance.getMaterialID();

        Int2ObjectOpenHashMap<Int2ObjectOpenHashMap<RenderBatchStruct>> depth2MaterialBatches =
                renderQueueHandle.fbo2Depth2MaterialBatches.get(fboInstance);

        if (depth2MaterialBatches == null) {
            depth2MaterialBatches = renderQueueHandle.acquireDepthBatchMap();
            renderQueueHandle.fbo2Depth2MaterialBatches.put(fboInstance, depth2MaterialBatches);
            renderQueueHandle.fbo2Depth2BatchList.put(fboInstance, renderQueueHandle.acquireDepthBatchListMap());
            renderQueueHandle.fbo2DepthOrder.put(fboInstance, renderQueueHandle.acquireDepthOrder());
            ensureFboQueued(renderQueueHandle, fboInstance, windowInstance);
        }

        Int2ObjectOpenHashMap<RenderBatchStruct> materialBatches = depth2MaterialBatches.get(depth);

        if (materialBatches == null) {
            materialBatches = renderQueueHandle.acquireMaterialBatchMap();
            depth2MaterialBatches.put(depth, materialBatches);
            renderQueueHandle.fbo2Depth2BatchList.get(fboInstance).put(depth, renderQueueHandle.acquireBatchList());

            IntArrayList depths = renderQueueHandle.fbo2DepthOrder.get(fboInstance);
            int index = 0;

            while (index < depths.size() && depths.getInt(index) < depth)
                index++;

            depths.add(index, depth);
        }

        RenderBatchStruct renderBatchStruct = materialBatches.get(materialID);

        if (renderBatchStruct == null) {
            renderBatchStruct = renderQueueHandle.acquireRenderBatch(materialInstance);
            materialBatches.put(materialID, renderBatchStruct);
            renderQueueHandle.fbo2Depth2BatchList.get(fboInstance).get(depth).add(renderBatchStruct);
        }

        renderBatchStruct.addRenderCall(renderCallStruct);
    }

    void pushRetainedCall(
            RetainedCallInstance retainedCallInstance,
            FBOInstance fboInstance,
            int depth,
            WindowInstance windowInstance) {

        RenderQueueHandle renderQueueHandle = windowInstance.getShownRenderQueueHandle();

        if (renderQueueHandle == null || fboInstance == null || !renderQueueHandle.claimRetainedCall())
            return;

        if (!retainedCallInstance.isBoundTo(renderQueueHandle, fboInstance, depth))
            bindRetainedCall(retainedCallInstance, renderQueueHandle, fboInstance, depth);
        else
            retainedCallInstance.refreshSnapshot();

        RetainedTargetStruct retainedTargetStruct = retainedCallInstance.getRetainedTarget();

        if (!retainedTargetStruct.isQueued()) {
            ensureFboQueued(renderQueueHandle, fboInstance, windowInstance);
            renderQueueHandle.markRetainedTargetQueued(retainedTargetStruct);
        }

        RenderBatchStruct renderBatchStruct = retainedCallInstance.getRenderBatch();

        if (renderBatchStruct.isEmpty())
            renderQueueHandle.markRetainedBatchPushed(renderBatchStruct);

        renderBatchStruct.addRenderCall(retainedCallInstance.getRenderCallStruct());
    }

    private void bindRetainedCall(
            RetainedCallInstance retainedCallInstance,
            RenderQueueHandle renderQueueHandle,
            FBOInstance fboInstance,
            int depth) {

        retainedCallInstance.unbind();

        RetainedTargetStruct retainedTargetStruct = renderQueueHandle.acquireRetainedTarget(fboInstance);
        RenderBatchStruct renderBatchStruct = retainedTargetStruct.resolveBatch(
                depth, retainedCallInstance.getModelInstance().getMaterial());

        retainedCallInstance.bind(renderQueueHandle, fboInstance, depth, retainedTargetStruct, renderBatchStruct);
    }

    void pushScreenCall(ModelInstance modelInstance, MaskStruct maskStruct, WindowInstance windowInstance, int order) {

        RenderQueueHandle renderQueueHandle = windowInstance.getShownRenderQueueHandle();

        if (renderQueueHandle == null || renderQueueHandle.isRenderBufferFull())
            return;

        RenderCallStruct renderCallStruct = renderQueueHandle.nextCall();

        renderCallStruct.init(modelInstance, maskStruct);

        MaterialInstance materialInstance = modelInstance.getMaterial();
        int materialID = materialInstance.getMaterialID();

        Int2ObjectOpenHashMap<RenderBatchStruct> materialBatches
                = renderQueueHandle.screenOrder2MaterialBatches.get(order);

        if (materialBatches == null) {
            materialBatches = renderQueueHandle.acquireMaterialBatchMap();
            renderQueueHandle.screenOrder2MaterialBatches.put(order, materialBatches);
            renderQueueHandle.screenOrder2BatchList.put(order, renderQueueHandle.acquireBatchList());

            IntArrayList orders = renderQueueHandle.screenDepthOrder;
            int index = 0;

            while (index < orders.size() && orders.getInt(index) < order)
                index++;

            orders.add(index, order);
        }

        RenderBatchStruct renderBatchStruct = materialBatches.get(materialID);

        if (renderBatchStruct == null) {
            renderBatchStruct = renderQueueHandle.acquireRenderBatch(materialInstance);
            materialBatches.put(materialID, renderBatchStruct);
            renderQueueHandle.screenOrder2BatchList.get(order).add(renderBatchStruct);
        }

        renderBatchStruct.addRenderCall(renderCallStruct);
    }

    void pushCompositeCall(
            MaterialInstance materialInstance,
            CompositeBufferInstance compositeBufferInstance,
            MaskStruct maskStruct,
            FBOInstance fboInstance,
            WindowInstance windowInstance) {
        compositeRenderSystem.submit(
                materialInstance, compositeBufferInstance, maskStruct, fboInstance, windowInstance);
    }

    void releaseCompositeBuffer(CompositeBufferInstance compositeBufferInstance) {
        compositeRenderSystem.releaseBuffer(compositeBufferInstance);
    }

    void removeWindowResources(WindowInstance windowInstance) {

        compositeRenderSystem.removeWindow(windowInstance);
        removeSkinnedVAOs(windowInstance);
    }

    private void removeSkinnedVAOs(WindowInstance windowInstance) {

        Object2IntOpenHashMap<SkinnedBufferInstance> buffer2VAO
                = windowID2SkinnedVAOCache.remove(windowInstance.getWindowID());

        if (buffer2VAO == null)
            return;

        internal.windowPlatform.makeContextCurrent(windowInstance.getGLWindow());

        IntIterator iterator = buffer2VAO.values().iterator();

        while (iterator.hasNext())
            RenderGLSLUtility.deleteVAO(iterator.nextInt());

        internal.windowPlatform.restoreMainContext();
    }

    // Skinned \\

    void pushSkinnedCall(
            MeshHandle meshHandle,
            MaterialInstance materialInstance,
            Matrix4 modelMatrix,
            SkinnedAppearanceStruct skinnedAppearanceStruct,
            Matrix4[] skinningMatrices,
            FBOInstance fboInstance,
            WindowInstance windowInstance) {

        RenderQueueHandle renderQueueHandle = windowInstance.getShownRenderQueueHandle();

        if (renderQueueHandle == null || fboInstance == null)
            return;

        SkinnedBufferInstance skinnedBufferInstance = skinnedBufferManager.getSkinnedBuffer(
                meshHandle, materialInstance);

        skinnedBufferInstance.addInstance(modelMatrix, skinnedAppearanceStruct, skinningMatrices);

        ensureSkinnedBatchQueued(
                renderQueueHandle, fboInstance, skinnedBufferInstance, materialInstance, windowInstance);
    }

    private void ensureSkinnedBatchQueued(
            RenderQueueHandle renderQueueHandle,
            FBOInstance fboInstance,
            SkinnedBufferInstance skinnedBufferInstance,
            MaterialInstance materialInstance,
            WindowInstance windowInstance) {

        ObjectArrayList<SkinnedBatchStruct> batches = renderQueueHandle.fbo2SkinnedBatchList.get(fboInstance);

        if (batches == null) {
            batches = renderQueueHandle.acquireSkinnedBatchList();
            renderQueueHandle.fbo2SkinnedBatchList.put(fboInstance, batches);
        }

        Object[] elements = batches.elements();
        int count = batches.size();

        for (int i = 0; i < count; i++)
            if (((SkinnedBatchStruct) elements[i]).getSkinnedBuffer() == skinnedBufferInstance)
                return;

        batches.add(renderQueueHandle.acquireSkinnedBatch(skinnedBufferInstance, materialInstance));
        ensureFboQueued(renderQueueHandle, fboInstance, windowInstance);
    }

    void ensureTargetQueued(FBOInstance fboInstance, WindowInstance windowInstance) {

        RenderQueueHandle renderQueueHandle = windowInstance.getShownRenderQueueHandle();

        if (renderQueueHandle == null || fboInstance == null)
            return;

        ensureFboQueued(renderQueueHandle, fboInstance, windowInstance);
    }

    private void ensureFboQueued(
            RenderQueueHandle renderQueueHandle,
            FBOInstance fboInstance,
            WindowInstance windowInstance) {

        if (renderQueueHandle.queuedFbos.contains(fboInstance))
            return;

        renderQueueHandle.queuedFbos.add(fboInstance);
        renderQueueHandle.fbo2Window.put(fboInstance, windowInstance);
    }

    private void drawSkinnedBatches(
            RenderQueueHandle renderQueueHandle,
            FBOInstance fboInstance,
            WindowInstance windowInstance) {

        ObjectArrayList<SkinnedBatchStruct> batches = renderQueueHandle.fbo2SkinnedBatchList.get(fboInstance);

        if (batches == null || batches.isEmpty())
            return;

        Object[] elements = batches.elements();
        int count = batches.size();

        for (int i = 0; i < count; i++) {

            SkinnedBatchStruct skinnedBatchStruct = (SkinnedBatchStruct) elements[i];
            SkinnedBufferInstance skinnedBufferInstance = skinnedBatchStruct.getSkinnedBuffer();

            if (skinnedBufferInstance.isEmpty())
                continue;

            skinnedBufferManager.upload(skinnedBufferInstance);

            MaterialInstance materialInstance = skinnedBatchStruct.getMaterial();

            materialInstance.setUniform(RenderSetting.UNIFORM_BONE_PALETTE, skinnedBufferInstance.getPaletteTexture());
            materialInstance.setUniform(
                    RenderSetting.UNIFORM_MORPH_TARGETS, skinnedBufferInstance.getMeshHandle().getMorphTexture());
            materialInstance.setUniform(
                    RenderSetting.UNIFORM_APPEARANCE_BASE, skinnedBufferInstance.getAppearanceBase());
            materialInstance.setUniform(RenderSetting.UNIFORM_MORPH_BASE, skinnedBufferInstance.getMorphBase());

            profilerManager.beginGpuBatch(windowInstance, materialInstance.getShaderHandle().getShaderName());
            bindSkinnedMaterial(skinnedBatchStruct, materialInstance);

            int vao = getOrCreateSkinnedVAO(skinnedBufferInstance, windowInstance);

            RenderGLSLUtility.bindVAO(vao);
            RenderGLSLUtility.drawElementsInstanced(
                    skinnedBufferInstance.getMeshHandle().getIndexCount(),
                    skinnedBufferInstance.getMeshHandle().getIndexType(),
                    skinnedBufferInstance.getInstanceCount());
            RenderGLSLUtility.unbindVAO();

            profilerManager.recordDraw(windowInstance, skinnedBufferInstance.getMeshHandle().getIndexCount()
                    / RenderSetting.TRIANGLE_VERTEX_COUNT * skinnedBufferInstance.getInstanceCount());
            profilerManager.endGpuScope(windowInstance);
        }
    }

    private void bindSkinnedMaterial(SkinnedBatchStruct skinnedBatchStruct, MaterialInstance materialInstance) {

        ShaderHandle shaderHandle = materialInstance.getShaderHandle();

        RenderGLSLUtility.useShader(shaderHandle.getGpuHandle());

        UBOHandle[] handles = skinnedBatchStruct.getMaterial().getSourceUBOArray();

        for (int i = 0; i < handles.length; i++) {
            UBOHandle uboHandle = handles[i];

            bindUBO(shaderHandle, uboHandle.getBlockName(), uboHandle.getBindingPoint(), uboHandle.getGpuHandle());
        }

        pushMaterialUniforms(materialInstance);
    }

    private void pushMaterialUniforms(MaterialInstance materialInstance) {

        var keys = materialInstance.getUniformKeys();

        if (keys == null || keys.isEmpty())
            return;

        int textureUnit = 0;

        for (int i = 0; i < keys.size(); i++) {

            UniformStruct<?> uniform = materialInstance.getUniform(keys.get(i));

            if (uniform.attribute().isSampler()) {
                uniform.attribute().bindTexture(textureUnit);
                RenderGLSLUtility.bindSamplerUniform(uniform.getUniformHandle(), textureUnit);
                textureUnit++;
            }
            else
                uniform.push();
        }
    }

    private int getOrCreateSkinnedVAO(SkinnedBufferInstance skinnedBufferInstance, WindowInstance windowInstance) {

        int windowID = windowInstance.getWindowID();
        Object2IntOpenHashMap<SkinnedBufferInstance> buffer2VAO = windowID2SkinnedVAOCache.get(windowID);

        if (buffer2VAO == null) {
            buffer2VAO = new Object2IntOpenHashMap<>();
            buffer2VAO.defaultReturnValue(0);
            windowID2SkinnedVAOCache.put(windowID, buffer2VAO);
        }

        int vao = buffer2VAO.getInt(skinnedBufferInstance);

        if (vao != 0)
            return vao;

        vao = RenderGLSLUtility.createInstancedVAO(
                skinnedBufferInstance.getMeshHandle().getVertexHandle(),
                skinnedBufferInstance.getMeshHandle().getMeshData().getVAOData(),
                skinnedBufferInstance.getMeshHandle().getIndexHandle(),
                skinnedBufferInstance.getInstanceVBO(),
                RenderSetting.SKINNED_INSTANCE_ATTRIBUTE_SIZES);

        buffer2VAO.put(skinnedBufferInstance, vao);

        return vao;
    }
}