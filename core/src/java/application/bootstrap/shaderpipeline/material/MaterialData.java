package application.bootstrap.shaderpipeline.material;

import application.bootstrap.shaderpipeline.shader.ShaderHandle;
import application.bootstrap.shaderpipeline.ubo.UBOHandle;
import application.bootstrap.shaderpipeline.ubo.UBOInstance;
import application.bootstrap.shaderpipeline.uniforms.UniformStruct;
import engine.root.DataPackage;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class MaterialData extends DataPackage {

    /*
     * Full material definition. On a MaterialHandle this is the original parsed
     * definition — authoritative and never mutated by external systems. On a
     * MaterialInstance this is a deep-copied clone — safe to mutate and discard.
     * uniformKeys mirrors the uniforms map for zero-allocation clone iteration. The UBO revision counts every
     * change of an attached instance UBO, so a retained draw knows when its snapshot of them is stale.
     */

    // Identity
    private final String materialName;
    private final int materialID;
    private final ShaderHandle shaderHandle;

    // Source UBOs
    private final Object2ObjectOpenHashMap<String, UBOHandle> sourceUBOs;
    private final UBOHandle[] sourceUBOArray;

    // Per Instance State
    private final Object2ObjectOpenHashMap<String, UniformStruct<?>> uniforms;
    private final ObjectArrayList<String> uniformKeys;
    private final Int2ObjectOpenHashMap<UBOInstance> instanceUBOs;
    private int uboRevision;

    // Constructor — original \\

    public MaterialData(
            String materialName,
            int materialID,
            ShaderHandle shaderHandle,
            Object2ObjectOpenHashMap<String, UBOHandle> sourceUBOs,
            Object2ObjectOpenHashMap<String, UniformStruct<?>> uniforms) {

        this.materialName = materialName;
        this.materialID = materialID;
        this.shaderHandle = shaderHandle;
        this.sourceUBOs = sourceUBOs;
        this.sourceUBOArray = sourceUBOs.values().toArray(new UBOHandle[sourceUBOs.size()]);
        this.uniforms = uniforms;
        this.uniformKeys = new ObjectArrayList<>(uniforms.keySet());
        this.instanceUBOs = new Int2ObjectOpenHashMap<>();
    }

    // Constructor — clone \\

    public MaterialData(MaterialData materialData) {

        // Identity
        this.materialName = materialData.materialName;
        this.materialID = materialData.materialID;
        this.shaderHandle = materialData.shaderHandle;
        this.sourceUBOs = materialData.sourceUBOs;
        this.sourceUBOArray = materialData.sourceUBOArray;

        // Per Instance State
        this.uniforms = new Object2ObjectOpenHashMap<>(materialData.uniforms.size());
        this.uniformKeys = new ObjectArrayList<>(materialData.uniformKeys);
        this.instanceUBOs = new Int2ObjectOpenHashMap<>();

        for (int i = 0; i < materialData.uniformKeys.size(); i++) {
            String key = materialData.uniformKeys.get(i);

            this.uniforms.put(key, materialData.uniforms.get(key).clone());
        }
    }

    // Utility \\

    public void setUBO(UBOInstance uboInstance) {
        if (instanceUBOs.put(uboInstance.getBindingPoint(), uboInstance) != uboInstance)
            uboRevision++;
    }

    @SuppressWarnings("unchecked")
    public <T> void setUniform(String uniformName, T value) {

        UniformStruct<?> uniform = uniforms.get(uniformName);

        if (uniform == null)
            throwException("Uniform '" + uniformName + "' not found in material '" + materialName + "'");

        ((UniformStruct<T>) uniform).attribute().set(value);
    }

    // Accessible \\

    public String getMaterialName() {
        return materialName;
    }

    public int getMaterialID() {
        return materialID;
    }

    public ShaderHandle getShaderHandle() {
        return shaderHandle;
    }

    public Object2ObjectOpenHashMap<String, UBOHandle> getSourceUBOs() {
        return sourceUBOs;
    }

    public UBOHandle[] getSourceUBOArray() {
        return sourceUBOArray;
    }

    public Int2ObjectOpenHashMap<UBOInstance> getInstanceUBOs() {
        return instanceUBOs;
    }

    public UBOInstance getInstanceUBO(int bindingPoint) {
        return instanceUBOs.get(bindingPoint);
    }

    public int getUBORevision() {
        return uboRevision;
    }

    public Object2ObjectOpenHashMap<String, UniformStruct<?>> getUniforms() {
        return uniforms;
    }

    public ObjectArrayList<String> getUniformKeys() {
        return uniformKeys;
    }

    public UniformStruct<?> getUniform(String uniformName) {
        return uniforms.get(uniformName);
    }

    public boolean usesTessellation() {
        return shaderHandle.usesTessellation();
    }

    public int getPatchVertexCount() {
        return shaderHandle.getPatchVertexCount();
    }
}