package application.bootstrap.shaderpipeline.shadermanager;

import java.io.File;

import application.bootstrap.shaderpipeline.ShaderSetting;
import application.bootstrap.shaderpipeline.shader.ShaderData;
import application.bootstrap.shaderpipeline.shader.ShaderHandle;
import application.bootstrap.shaderpipeline.shader.ShaderSourceStruct;
import application.bootstrap.shaderpipeline.shader.ShaderType;
import application.bootstrap.shaderpipeline.uniforms.UniformAttributeStruct;
import application.bootstrap.shaderpipeline.uniforms.UniformData;
import application.bootstrap.shaderpipeline.uniforms.UniformStruct;
import application.bootstrap.shaderpipeline.uniforms.UniformUtility;
import engine.root.EngineSetting;
import engine.root.LoaderPackage;
import engine.util.io.FileUtility;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class ShaderLoader extends LoaderPackage {

    /*
     * Scans the shader directory, builds ShaderSourceStructs for all GLSL files,
     * parses their content, then batch-assembles compiled ShaderHandles from ARPG
     * definitions each frame. ShaderSourceStructs GC with this loader when the
     * queue empties — nothing from the parse phase survives bootstrap.
     */

    // Internal
    private File root;
    private ShaderManager shaderManager;
    private ShaderBuilder shaderBuilder;

    // Source Registry
    private ObjectArrayList<ShaderSourceStruct> glslSources;
    private Object2ObjectOpenHashMap<String, ShaderSourceStruct> glslKey2Source;

    // File Registry
    private Object2ObjectOpenHashMap<String, File> shaderName2File;

    // Internal \\

    @Override
    protected void scan() {

        this.root = new File(EngineSetting.SHADER_PATH);
        this.glslSources = new ObjectArrayList<>();
        this.glslKey2Source = new Object2ObjectOpenHashMap<>();
        this.shaderName2File = new Object2ObjectOpenHashMap<>();

        FileUtility.verifyDirectory(root, "Shader directory not found: " + root.getAbsolutePath());

        for (File file : FileUtility.collectFiles(root))
            categorizeFile(file);
    }

    @Override
    protected void create() {
        this.shaderBuilder = create(ShaderBuilder.class);
    }

    @Override
    protected void get() {
        this.shaderManager = get(ShaderManager.class);
    }

    @Override
    protected void awake() {
        for (int i = 0; i < glslSources.size(); i++)
            shaderBuilder.parseShaderFile(glslSources.get(i));
    }

    // Load \\

    @Override
    protected void load(File file) {
        shaderManager.addShaderHandle(
                assembleShader(shaderBuilder.buildAssembly(file)));
    }

    // On-Demand \\

    void request(String shaderName) {

        File file = shaderName2File.get(shaderName);

        if (file == null)
            throwException("On-demand shader load failed — not found in scan registry: \"" + shaderName + "\"");

        request(file);
    }

    // Categorize \\

    private void categorizeFile(File file) {

        String extension = FileUtility.getExtension(file);

        if (extension == null || extension.isEmpty())
            return;

        if (EngineSetting.ARPG_FILE_EXTENSIONS.contains(extension)) {
            String resourceName = FileUtility.getPathWithFileNameWithoutExtension(root, file);

            shaderName2File.put(resourceName, file);
            queueFile(file);
            return;
        }

        ShaderType shaderType = null;

        if (EngineSetting.VERT_FILE_EXTENSIONS.contains(extension))
            shaderType = ShaderType.VERT;
        else if (EngineSetting.FRAG_FILE_EXTENSIONS.contains(extension))
            shaderType = ShaderType.FRAG;
        else if (EngineSetting.TCS_FILE_EXTENSIONS.contains(extension))
            shaderType = ShaderType.TCS;
        else if (EngineSetting.TES_FILE_EXTENSIONS.contains(extension))
            shaderType = ShaderType.TES;
        else if (EngineSetting.INCLUDE_FILE_EXTENSIONS.contains(extension))
            shaderType = ShaderType.INCLUDE;

        if (shaderType == null)
            throwException("Unrecognized shader extension: " + file.getName());

        String key = FileUtility.getPathWithFileNameWithExtension(root, file);
        ShaderSourceStruct shaderSourceStruct = new ShaderSourceStruct(
                shaderType,
                FileUtility.getFileName(file),
                file);

        glslSources.add(shaderSourceStruct);
        glslKey2Source.put(key, shaderSourceStruct);
    }

    // Assemble \\

    private ShaderHandle assembleShader(ShaderSourceStruct shaderSourceStruct) {

        int shaderID = shaderManager.registerShaderName(shaderSourceStruct.getShaderName());
        int gpuHandle = ShaderGLSLUtility.createShaderProgram(
                shaderSourceStruct, shaderManager.getSettingName2SettingValue());

        boolean usesTessellation = shaderSourceStruct.getTCS() != null && shaderSourceStruct.getTES() != null;
        int patchVertexCount = usesTessellation ? shaderSourceStruct.getPatchVertexCount() : 0;

        if (usesTessellation && patchVertexCount <= 0)
            throwException("Tessellated shader '" + shaderSourceStruct.getShaderName()
                    + "' — TCS file is missing 'layout(vertices = N) out;'");

        ShaderData shaderData = new ShaderData(
                shaderSourceStruct.getShaderName(),
                shaderID,
                gpuHandle,
                usesTessellation,
                patchVertexCount);

        ShaderHandle shaderHandle = create(ShaderHandle.class);

        shaderHandle.constructor(shaderData);

        assembleBuffers(shaderHandle, shaderSourceStruct);
        assembleUniforms(shaderHandle, shaderSourceStruct);

        return shaderHandle;
    }

    // Buffers \\

    private void assembleBuffers(ShaderHandle shaderHandle, ShaderSourceStruct shaderSourceStruct) {

        addBuffersFromSource(shaderHandle, shaderSourceStruct.getVert());

        if (shaderSourceStruct.getTCS() != null)
            addBuffersFromSource(shaderHandle, shaderSourceStruct.getTCS());

        if (shaderSourceStruct.getTES() != null)
            addBuffersFromSource(shaderHandle, shaderSourceStruct.getTES());

        addBuffersFromSource(shaderHandle, shaderSourceStruct.getFrag());

        ObjectArrayList<ShaderSourceStruct> includes = shaderSourceStruct.getFlattenedIncludes();

        for (int i = 0; i < includes.size(); i++)
            addBuffersFromSource(shaderHandle, includes.get(i));
    }

    private void addBuffersFromSource(ShaderHandle shaderHandle, ShaderSourceStruct shaderSourceStruct) {

        ObjectArrayList<String> blockNames = shaderSourceStruct.getBufferBlockNames();

        for (int i = 0; i < blockNames.size(); i++) {
            shaderManager.bindShaderToUBO(shaderHandle, blockNames.get(i));
            shaderHandle.addCompiledUBOBlockName(blockNames.get(i));
        }
    }

    // Uniforms \\

    private void assembleUniforms(ShaderHandle shaderHandle, ShaderSourceStruct shaderSourceStruct) {

        addUniformsFromSource(shaderHandle, shaderSourceStruct.getVert());

        if (shaderSourceStruct.getTCS() != null)
            addUniformsFromSource(shaderHandle, shaderSourceStruct.getTCS());

        if (shaderSourceStruct.getTES() != null)
            addUniformsFromSource(shaderHandle, shaderSourceStruct.getTES());

        addUniformsFromSource(shaderHandle, shaderSourceStruct.getFrag());

        ObjectArrayList<ShaderSourceStruct> includes = shaderSourceStruct.getFlattenedIncludes();

        for (int i = 0; i < includes.size(); i++)
            addUniformsFromSource(shaderHandle, includes.get(i));
    }

    private void addUniformsFromSource(ShaderHandle shaderHandle, ShaderSourceStruct shaderSourceStruct) {

        ObjectArrayList<UniformData> declarations = shaderSourceStruct.getUniformDeclarations();

        for (int i = 0; i < declarations.size(); i++)
            addUniform(shaderHandle, declarations.get(i));
    }

    private void addUniform(ShaderHandle shaderHandle, UniformData uniformData) {

        String queryName = uniformData.getCount() > 1
                ? uniformData.getUniformName() + ShaderSetting.SHADER_GLSL_ARRAY_FIRST_ELEMENT
                : uniformData.getUniformName();

        int location = ShaderGLSLUtility.getUniformLocation(shaderHandle.getGpuHandle(), queryName);
        UniformAttributeStruct<?> attribute = UniformUtility.createUniformAttribute(uniformData);
        UniformStruct<?> uniform = new UniformStruct<>(location, attribute);

        shaderHandle.addCompiledUniform(uniformData.getUniformName(), uniform);
    }

    // Utility \\

    ShaderSourceStruct getSourceStruct(String key) {

        ShaderSourceStruct shaderSourceStruct = glslKey2Source.get(key);

        if (shaderSourceStruct != null)
            return shaderSourceStruct;

        for (int i = 0; i < glslSources.size(); i++)
            if (glslSources.get(i).getShaderName().equals(key))
                return glslSources.get(i);

        return throwException("Shader source not found for key: " + key);
    }
}
