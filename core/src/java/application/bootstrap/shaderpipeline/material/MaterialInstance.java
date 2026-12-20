package application.bootstrap.shaderpipeline.material;

import application.bootstrap.shaderpipeline.shader.ShaderHandle;
import application.bootstrap.shaderpipeline.ubo.UBOHandle;
import application.bootstrap.shaderpipeline.ubo.UBOInstance;
import application.bootstrap.shaderpipeline.uniforms.UniformStruct;
import engine.root.InstancePackage;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class MaterialInstance extends InstancePackage {

    /*
     * Runtime material cloned from a MaterialHandle. Wraps a deep-copied
     * MaterialData — safe to mutate uniforms and attach instance UBOs.
     * Owned by whoever requested the clone and discarded when no longer needed.
     */

    // Internal
    private MaterialData materialData;

    // Constructor \\

    public void constructor(MaterialData materialData) {
        this.materialData = materialData;
    }

    // Utility \\

    public void setUBO(UBOInstance uboInstance) {
        materialData.setUBO(uboInstance);
    }

    public <T> void setUniform(String uniformName, T value) {
        materialData.setUniform(uniformName, value);
    }

    // Accessible \\

    public MaterialData getMaterialData() {
        return materialData;
    }

    public String getMaterialName() {
        return materialData.getMaterialName();
    }

    public int getMaterialID() {
        return materialData.getMaterialID();
    }

    public ShaderHandle getShaderHandle() {
        return materialData.getShaderHandle();
    }

    public Object2ObjectOpenHashMap<String, UBOHandle> getSourceUBOs() {
        return materialData.getSourceUBOs();
    }

    public UBOHandle[] getSourceUBOArray() {
        return materialData.getSourceUBOArray();
    }

    public Int2ObjectOpenHashMap<UBOInstance> getInstanceUBOs() {
        return materialData.getInstanceUBOs();
    }

    public UBOInstance getInstanceUBO(int bindingPoint) {
        return materialData.getInstanceUBO(bindingPoint);
    }

    public int getUBORevision() {
        return materialData.getUBORevision();
    }

    public Object2ObjectOpenHashMap<String, UniformStruct<?>> getUniforms() {
        return materialData.getUniforms();
    }

    public ObjectArrayList<String> getUniformKeys() {
        return materialData.getUniformKeys();
    }

    public UniformStruct<?> getUniform(String uniformName) {
        return materialData.getUniform(uniformName);
    }

    public boolean usesTessellation() {
        return materialData.usesTessellation();
    }

    public int getPatchVertexCount() {
        return materialData.getPatchVertexCount();
    }
}