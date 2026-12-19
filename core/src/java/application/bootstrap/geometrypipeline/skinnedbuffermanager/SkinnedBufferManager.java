package application.bootstrap.geometrypipeline.skinnedbuffermanager;

import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.geometrypipeline.mesh.MeshHandle;
import application.bootstrap.geometrypipeline.skinnedbuffer.SkinnedBufferData;
import application.bootstrap.geometrypipeline.skinnedbuffer.SkinnedBufferInstance;
import application.bootstrap.shaderpipeline.material.MaterialInstance;
import engine.root.ManagerPackage;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class SkinnedBufferManager extends ManagerPackage {

    /*
     * Creates, grows, uploads and disposes SkinnedBufferInstances, one per
     * rigged mesh and material pair. Appearance and morph weights ride in each
     * instance's palette row, so characters of one template share a material
     * and batch together. The shareable instance VBO and palette texture live
     * here; the
     * context-local VAO is cached per window by RenderSystem.
     */

    // Registry
    private Object2ObjectOpenHashMap<MeshHandle, Object2ObjectOpenHashMap<MaterialInstance, SkinnedBufferInstance>>
            mesh2Material2SkinnedBuffer;
    private ObjectArrayList<SkinnedBufferInstance> activeBuffers;

    // Internal \\

    @Override
    protected void create() {

        // Registry
        this.mesh2Material2SkinnedBuffer = new Object2ObjectOpenHashMap<>();
        this.activeBuffers = new ObjectArrayList<>();
    }

    // Acquire \\

    public SkinnedBufferInstance getSkinnedBuffer(MeshHandle meshHandle, MaterialInstance materialInstance) {

        if (!meshHandle.hasRig())
            throwException("Cannot create a skinned buffer for a mesh with no rig. Check MeshHandle.hasRig() first.");

        Object2ObjectOpenHashMap<MaterialInstance, SkinnedBufferInstance> material2SkinnedBuffer =
                mesh2Material2SkinnedBuffer.get(meshHandle);

        if (material2SkinnedBuffer == null) {
            material2SkinnedBuffer = new Object2ObjectOpenHashMap<>();
            mesh2Material2SkinnedBuffer.put(meshHandle, material2SkinnedBuffer);
        }

        SkinnedBufferInstance existingSkinnedBufferInstance = material2SkinnedBuffer.get(materialInstance);

        if (existingSkinnedBufferInstance != null)
            return existingSkinnedBufferInstance;

        SkinnedBufferData skinnedBufferData = new SkinnedBufferData(meshHandle);
        SkinnedBufferInstance skinnedBufferInstance = create(SkinnedBufferInstance.class);

        skinnedBufferInstance.constructor(skinnedBufferData);

        allocateGpuObjects(skinnedBufferInstance);

        material2SkinnedBuffer.put(materialInstance, skinnedBufferInstance);
        activeBuffers.add(skinnedBufferInstance);

        return skinnedBufferInstance;
    }

    // Frame Lifecycle \\

    public void clearAll() {

        Object[] elements = activeBuffers.elements();
        int count = activeBuffers.size();

        for (int i = 0; i < count; i++)
            ((SkinnedBufferInstance) elements[i]).clear();
    }

    public void upload(SkinnedBufferInstance skinnedBufferInstance) {

        if (skinnedBufferInstance.isEmpty())
            return;

        if (skinnedBufferInstance.needsGpuRealloc())
            reallocateGpuObjects(skinnedBufferInstance);

        SkinnedBufferData skinnedBufferData = skinnedBufferInstance.getSkinnedBufferData();

        if (skinnedBufferData.isNeedsPaletteRealloc())
            reallocatePalette(skinnedBufferData);

        int instanceCount = skinnedBufferData.getInstanceCount();

        SkinnedBufferGLSLUtility.uploadInstanceVBO(
                skinnedBufferData.getInstanceVBO(),
                skinnedBufferData.getInstanceData(),
                instanceCount * GeometrySetting.SKINNED_INSTANCE_FLOATS);

        SkinnedBufferGLSLUtility.uploadPalette(
                skinnedBufferData.getPaletteTexture(),
                skinnedBufferData.getPaletteData(),
                skinnedBufferData.getRowTexels(),
                instanceCount);
    }

    // GPU Allocation \\

    private void allocateGpuObjects(SkinnedBufferInstance skinnedBufferInstance) {

        SkinnedBufferData skinnedBufferData = skinnedBufferInstance.getSkinnedBufferData();

        int vbo = SkinnedBufferGLSLUtility.createDynamicInstanceVBO(skinnedBufferData.getMaxInstances());
        int texture = SkinnedBufferGLSLUtility.createPaletteTexture(skinnedBufferData.getRowTexels(),
                skinnedBufferData.getMaxInstances());

        skinnedBufferData.setInstanceVBO(vbo);
        skinnedBufferData.setPaletteTexture(texture);
    }

    private void reallocateGpuObjects(SkinnedBufferInstance skinnedBufferInstance) {

        SkinnedBufferData skinnedBufferData = skinnedBufferInstance.getSkinnedBufferData();

        SkinnedBufferGLSLUtility.deleteBuffer(skinnedBufferData.getInstanceVBO());
        SkinnedBufferGLSLUtility.deleteTexture(skinnedBufferData.getPaletteTexture());

        int vbo = SkinnedBufferGLSLUtility.createDynamicInstanceVBO(skinnedBufferData.getMaxInstances());
        int texture = SkinnedBufferGLSLUtility.createPaletteTexture(skinnedBufferData.getRowTexels(),
                skinnedBufferData.getMaxInstances());

        skinnedBufferData.setInstanceVBO(vbo);
        skinnedBufferData.setPaletteTexture(texture);
        skinnedBufferData.setNeedsPaletteRealloc(false);

        skinnedBufferInstance.clearNeedsGpuRealloc();
    }

    private void reallocatePalette(SkinnedBufferData skinnedBufferData) {

        SkinnedBufferGLSLUtility.deleteTexture(skinnedBufferData.getPaletteTexture());
        skinnedBufferData.setPaletteTexture(
                SkinnedBufferGLSLUtility.createPaletteTexture(skinnedBufferData.getRowTexels(),
                skinnedBufferData.getMaxInstances()));
        skinnedBufferData.setNeedsPaletteRealloc(false);
    }

    // Disposal \\

    @Override
    protected void dispose() {

        Object[] elements = activeBuffers.elements();
        int count = activeBuffers.size();

        for (int i = 0; i < count; i++) {
            SkinnedBufferData skinnedBufferData = ((SkinnedBufferInstance) elements[i]).getSkinnedBufferData();

            SkinnedBufferGLSLUtility.deleteBuffer(skinnedBufferData.getInstanceVBO());
            SkinnedBufferGLSLUtility.deleteTexture(skinnedBufferData.getPaletteTexture());
        }

        mesh2Material2SkinnedBuffer.clear();
        activeBuffers.clear();
    }
}