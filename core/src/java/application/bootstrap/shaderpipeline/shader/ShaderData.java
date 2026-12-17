package application.bootstrap.shaderpipeline.shader;

import application.bootstrap.shaderpipeline.uniforms.UniformStruct;
import engine.root.DataPackage;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class ShaderData extends DataPackage {

    /*
     * Persistent runtime payload for a compiled GPU shader program. Owned by
     * ShaderHandle for the full engine session. Contains only what survives
     * past compilation — identity, the GL program integer, compiled uniforms,
     * UBO block names, and the binding points already assigned to its blocks.
     */

    // Identity
    private final String shaderName;
    private final int shaderID;
    private final int gpuHandle;
    private final boolean usesTessellation;
    private final int patchVertexCount;

    // Runtime
    private final Object2ObjectOpenHashMap<String, UniformStruct<?>> compiledUniforms;
    private final ObjectArrayList<String> compiledUBOBlockNames;
    private final IntOpenHashSet boundBindingPoints;

    // Constructor \\

    public ShaderData(
            String shaderName,
            int shaderID,
            int gpuHandle,
            boolean usesTessellation,
            int patchVertexCount) {

        this.shaderName = shaderName;
        this.shaderID = shaderID;
        this.gpuHandle = gpuHandle;
        this.usesTessellation = usesTessellation;
        this.patchVertexCount = patchVertexCount;
        this.compiledUniforms = new Object2ObjectOpenHashMap<>();
        this.compiledUBOBlockNames = new ObjectArrayList<>();
        this.boundBindingPoints = new IntOpenHashSet();
    }

    // Management \\

    void addCompiledUniform(String name, UniformStruct<?> uniformStruct) {
        compiledUniforms.put(name, uniformStruct);
    }

    void addCompiledUBOBlockName(String blockName) {
        compiledUBOBlockNames.add(blockName);
    }

    boolean claimBlockBinding(int bindingPoint) {
        return boundBindingPoints.add(bindingPoint);
    }

    // Accessible \\

    public String getShaderName() {
        return shaderName;
    }

    public int getShaderID() {
        return shaderID;
    }

    public int getGpuHandle() {
        return gpuHandle;
    }

    public Object2ObjectOpenHashMap<String, UniformStruct<?>> getCompiledUniforms() {
        return compiledUniforms;
    }

    public ObjectArrayList<String> getCompiledUBOBlockNames() {
        return compiledUBOBlockNames;
    }

    public boolean usesTessellation() {
        return usesTessellation;
    }

    public int getPatchVertexCount() {
        return patchVertexCount;
    }
}