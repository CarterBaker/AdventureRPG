package application.bootstrap.shaderpipeline.shader;

import java.io.File;

import application.bootstrap.shaderpipeline.uniforms.UniformData;
import engine.root.StructPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class ShaderSourceStruct extends StructPackage {

    /*
     * Bootstrap-only container for a single parsed GLSL source file. Holds all
     * parse and assembly phase fields, the body without comments or
     * directives included, so a file is read once however many shaders
     * include it. Lives in ShaderLoader's lists during
     * bootstrap and GCs with the loader when the queue empties. Nothing here
     * survives past compilation.
     */

    // Identity
    private final ShaderType shaderType;
    private final String shaderName;
    private final File shaderFile;

    // Parsed
    private String body;
    private String version;
    private final ObjectArrayList<ShaderSourceStruct> directIncludes;
    private final ObjectArrayList<String> bufferBlockNames;
    private final ObjectArrayList<UniformData> uniformDeclarations;

    // Assembly
    private ShaderSourceStruct vertShaderSourceStruct;
    private ShaderSourceStruct fragShaderSourceStruct;
    private ShaderSourceStruct tcsShaderSourceStruct;
    private ShaderSourceStruct tesShaderSourceStruct;
    private int patchVertexCount;

    // Flattened
    private final ObjectArrayList<ShaderSourceStruct> flattenedIncludes;

    // Constructor \\

    public ShaderSourceStruct(ShaderType shaderType, String shaderName, File shaderFile) {

        this.shaderType = shaderType;
        this.shaderName = shaderName;
        this.shaderFile = shaderFile;
        this.directIncludes = new ObjectArrayList<>();
        this.bufferBlockNames = new ObjectArrayList<>();
        this.uniformDeclarations = new ObjectArrayList<>();
        this.flattenedIncludes = new ObjectArrayList<>();
    }

    // Parse Phase \\

    public void setBody(String body) {
        this.body = body;
    }

    public void setVersion(String version) {
        this.version = version;
    }

    public void addDirectInclude(ShaderSourceStruct shaderSourceStruct) {
        directIncludes.add(shaderSourceStruct);
    }

    public void addBufferBlockName(String blockName) {
        bufferBlockNames.add(blockName);
    }

    public void addUniformDeclaration(UniformData uniformData) {
        uniformDeclarations.add(uniformData);
    }

    // Assembly Phase \\

    public void setVert(ShaderSourceStruct vertShaderSourceStruct) {
        this.vertShaderSourceStruct = vertShaderSourceStruct;
    }

    public void setFrag(ShaderSourceStruct fragShaderSourceStruct) {
        this.fragShaderSourceStruct = fragShaderSourceStruct;
    }

    public void setTES(ShaderSourceStruct tesShaderSourceStruct) {
        this.tesShaderSourceStruct = tesShaderSourceStruct;
    }

    public void setTCS(ShaderSourceStruct tcsShaderSourceStruct) {
        this.tcsShaderSourceStruct = tcsShaderSourceStruct;
    }

    public void addFlattenedInclude(ShaderSourceStruct shaderSourceStruct) {
        flattenedIncludes.add(shaderSourceStruct);
    }

    public void setPatchVertexCount(int count) {
        this.patchVertexCount = count;
    }

    // Accessible \\

    public ShaderType getShaderType() {
        return shaderType;
    }

    public String getShaderName() {
        return shaderName;
    }

    public File getShaderFile() {
        return shaderFile;
    }

    public String getBody() {
        return body;
    }

    public String getVersion() {
        return version;
    }

    public ObjectArrayList<ShaderSourceStruct> getDirectIncludes() {
        return directIncludes;
    }

    public ObjectArrayList<String> getBufferBlockNames() {
        return bufferBlockNames;
    }

    public ObjectArrayList<UniformData> getUniformDeclarations() {
        return uniformDeclarations;
    }

    public ShaderSourceStruct getVert() {
        return vertShaderSourceStruct;
    }

    public ShaderSourceStruct getFrag() {
        return fragShaderSourceStruct;
    }

    public ShaderSourceStruct getTES() {
        return tesShaderSourceStruct;
    }

    public ShaderSourceStruct getTCS() {
        return tcsShaderSourceStruct;
    }

    public ObjectArrayList<ShaderSourceStruct> getFlattenedIncludes() {
        return flattenedIncludes;
    }

    public int getPatchVertexCount() {
        return patchVertexCount;
    }
}