package application.bootstrap.shaderpipeline.ubomanager;

import java.nio.ByteBuffer;

import application.bootstrap.shaderpipeline.ShaderSetting;
import application.bootstrap.shaderpipeline.ubo.UBOData;
import application.bootstrap.shaderpipeline.ubo.UBOHandle;
import application.bootstrap.shaderpipeline.ubo.UBOInstance;
import application.bootstrap.shaderpipeline.uniforms.UniformAttributeStruct;
import application.bootstrap.shaderpipeline.uniforms.UniformData;
import application.bootstrap.shaderpipeline.uniforms.UniformStruct;
import application.bootstrap.shaderpipeline.uniforms.UniformUtility;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.registry.RegistryUtility;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.ReferenceOpenHashSet;

public class UBOManager extends ManagerPackage {

    /*
     * Single authority on UBO lifetime, binding point allocation, and all GPU
     * operations. Owns all UBOHandles permanently. External callers receive a
     * UBOInstance via createUBOInstance() and push updates via push(). Handle
     * and Instance never touch GL directly. UBO IDs are assigned in
     * registration order. destroyInstance() frees an instance's buffer once,
     * however many times it is called.
     */

    // Internal
    private int nextAvailableBinding;
    private IntOpenHashSet usedBindings;

    // Palette
    private Object2IntOpenHashMap<String> uboName2UBOID;
    private ObjectArrayList<UBOHandle> uboID2UBOHandle;
    private ReferenceOpenHashSet<UBOInstance> activeInstances;

    // Internal \\

    @Override
    protected void create() {

        this.nextAvailableBinding = 0;
        this.usedBindings = new IntOpenHashSet();
        this.uboName2UBOID = RegistryUtility.createNameIndex();
        this.uboID2UBOHandle = RegistryUtility.createPalette();
        this.activeInstances = new ReferenceOpenHashSet<>();

        create(UBOLoader.class);
    }

    @Override
    protected void dispose() {

        for (int uboID = 0; uboID < uboID2UBOHandle.size(); uboID++) {

            UBOHandle uboHandle = uboID2UBOHandle.get(uboID);

            if (uboHandle != null)
                UBOGLSLUtility.deleteUniformBuffer(uboHandle.getGpuHandle());
        }

        for (UBOInstance instance : activeInstances)
            UBOGLSLUtility.deleteUniformBuffer(instance.getGpuHandle());

        RegistryUtility.clearPalette(uboName2UBOID, uboID2UBOHandle);
        activeInstances.clear();
        usedBindings.clear();
    }

    // Management \\

    void buildBuffer(UBOHandle uboHandle) {

        String blockName = uboHandle.getBlockName();

        if (hasUBO(blockName))
            return;

        int binding = resolveBinding(uboHandle.getRequestedBinding(), blockName);
        int id = RegistryUtility.registerID(
                uboName2UBOID, uboID2UBOHandle, blockName, EngineSetting.REGISTRY_INT_ID_COUNT);
        int gpuHandle = UBOGLSLUtility.createUniformBuffer();
        int totalSize = computeStd140BufferSize(uboHandle.getUniformDeclarations());

        uboHandle.initRuntime(id, gpuHandle, binding, totalSize);

        populateUniforms(uboHandle);

        UBOGLSLUtility.allocateUniformBuffer(gpuHandle, totalSize);
        UBOGLSLUtility.bindUniformBufferBase(gpuHandle, binding);

        uboID2UBOHandle.set(id, uboHandle);
    }

    public UBOInstance createUBOInstance(UBOHandle uboHandle) {

        if (uboHandle == null)
            throwException("Cannot create UBO instance — handle is null");

        int newGpuHandle = UBOGLSLUtility.createUniformBuffer();

        UBOGLSLUtility.allocateUniformBuffer(newGpuHandle, uboHandle.getTotalSizeBytes());
        UBOGLSLUtility.bindUniformBufferBase(newGpuHandle, uboHandle.getBindingPoint());

        UBOData uboData = new UBOData(uboHandle.getUBOData(), newGpuHandle);
        UBOInstance uboInstance = create(UBOInstance.class);

        uboInstance.constructor(uboData);
        activeInstances.add(uboInstance);

        Object2ObjectOpenHashMap<String, UniformStruct<?>> sourceUniforms = uboHandle.getCompiledUniforms();
        ObjectArrayList<String> uniformKeys = uboHandle.getUniformKeys();

        for (int i = 0; i < uniformKeys.size(); i++) {
            String key = uniformKeys.get(i);
            UniformStruct<?> source = sourceUniforms.get(key);
            UniformAttributeStruct<?> newAttr = source.attribute().createDefault();

            uboInstance.addCompiledUniform(key, new UniformStruct<>(-1, source.getOffset(), newAttr));
        }

        return uboInstance;
    }

    public void destroyInstance(UBOInstance uboInstance) {
        if (activeInstances.remove(uboInstance))
            UBOGLSLUtility.deleteUniformBuffer(uboInstance.getGpuHandle());
    }

    public void push(UBOHandle uboHandle) {

        ByteBuffer staging = uboHandle.getUBOData().getStagingBuffer();

        staging.rewind();
        UBOGLSLUtility.updateUniformBuffer(uboHandle.getGpuHandle(), 0, staging);
    }

    public void push(UBOInstance uboInstance) {

        ByteBuffer staging = uboInstance.getUBOData().getStagingBuffer();

        staging.rewind();
        UBOGLSLUtility.updateUniformBuffer(uboInstance.getGpuHandle(), 0, staging);
    }

    public void bindBuffersForCurrentContext() {
        for (int uboID = 0; uboID < uboID2UBOHandle.size(); uboID++) {

            UBOHandle uboHandle = uboID2UBOHandle.get(uboID);

            if (uboHandle != null)
                UBOGLSLUtility.bindUniformBufferBase(uboHandle.getGpuHandle(), uboHandle.getBindingPoint());
        }
    }

    // Binding Registry \\

    private int resolveBinding(int requestedBinding, String blockName) {

        if (requestedBinding == ShaderSetting.SHADER_UBO_UNSPECIFIED_BINDING)
            return allocateBindingPoint();

        if (usedBindings.contains(requestedBinding))
            throwException(
                    "Binding point collision: UBO '" + blockName +
                            "' requested binding " + requestedBinding + " which is already in use.");

        usedBindings.add(requestedBinding);

        if (requestedBinding >= nextAvailableBinding)
            nextAvailableBinding = requestedBinding + 1;

        return requestedBinding;
    }

    private int allocateBindingPoint() {

        int binding = nextAvailableBinding++;

        usedBindings.add(binding);

        return binding;
    }

    // Std140 Layout \\

    private int computeStd140BufferSize(ObjectArrayList<UniformData> uniformDeclarations) {

        int offset = 0;

        for (int i = 0; i < uniformDeclarations.size(); i++) {
            UniformData uniformData = uniformDeclarations.get(i);

            offset = UniformUtility.align(offset, UniformUtility.getStd140Alignment(uniformData));
            offset += UniformUtility.getStd140Size(uniformData);
        }

        return UniformUtility.align(offset, ShaderSetting.STD140_BLOCK_ALIGNMENT);
    }

    private void populateUniforms(UBOHandle uboHandle) {

        int offset = 0;
        ObjectArrayList<UniformData> declarations = uboHandle.getUniformDeclarations();

        for (int i = 0; i < declarations.size(); i++) {
            UniformData uniformData = declarations.get(i);

            offset = UniformUtility.align(offset, UniformUtility.getStd140Alignment(uniformData));
            uboHandle.addCompiledUniform(
                    uniformData.getUniformName(),
                    new UniformStruct<>(-1, offset, UniformUtility.createUniformAttribute(uniformData)));
            offset += UniformUtility.getStd140Size(uniformData);
        }
    }

    // Accessible \\

    public void request(String blockName) {
        ((UBOLoader) internalLoader).request(blockName);
    }

    public boolean hasUBO(String uboName) {
        return RegistryUtility.getHandle(uboName2UBOID, uboID2UBOHandle, uboName) != null;
    }

    public int getUBOIDFromUBOName(String uboName) {

        if (!hasUBO(uboName))
            request(uboName);

        return uboName2UBOID.getInt(uboName);
    }

    public UBOHandle getUBOHandleFromUBOID(int uboID) {

        UBOHandle uboHandle = RegistryUtility.getHandle(uboID2UBOHandle, uboID);

        if (uboHandle == null)
            throwException("UBO ID not found: " + uboID);

        return uboHandle;
    }

    public UBOHandle getUBOHandleFromUBOName(String uboName) {
        return getUBOHandleFromUBOID(getUBOIDFromUBOName(uboName));
    }

    public UBOHandle findUBOHandle(String blockName) {

        if (hasUBO(blockName))
            return RegistryUtility.getHandle(uboName2UBOID, uboID2UBOHandle, blockName);

        try {
            request(blockName);
        } catch (Exception e) {
            return null;
        }

        return RegistryUtility.getHandle(uboName2UBOID, uboID2UBOHandle, blockName);
    }
}