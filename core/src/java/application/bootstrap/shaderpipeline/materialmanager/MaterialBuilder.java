package application.bootstrap.shaderpipeline.materialmanager;

import java.io.File;

import application.bootstrap.shaderpipeline.ShaderSetting;
import application.bootstrap.shaderpipeline.material.MaterialData;
import application.bootstrap.shaderpipeline.material.MaterialHandle;
import application.bootstrap.shaderpipeline.shader.ShaderHandle;
import application.bootstrap.shaderpipeline.shadermanager.ShaderManager;
import application.bootstrap.shaderpipeline.texturemanager.TextureManager;
import application.bootstrap.shaderpipeline.ubo.UBOHandle;
import application.bootstrap.shaderpipeline.ubomanager.UBOManager;
import application.bootstrap.shaderpipeline.uniforms.UniformAttributeStruct;
import application.bootstrap.shaderpipeline.uniforms.UniformStruct;
import application.bootstrap.shaderpipeline.uniforms.UniformType;
import application.bootstrap.shaderpipeline.uniforms.UniformUtility;
import engine.root.BuilderPackage;
import engine.root.EngineSetting;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;

class MaterialBuilder extends BuilderPackage {

    /*
     * Parses material ARPG files into MaterialHandles during bootstrap.
     * Uniforms are cloned from the compiled shader — the optional "uniforms"
     * block applies default values to named uniforms. Sampler uniforms with
     * string values are resolved through TextureManager to GPU handles.
     */

    // Internal
    private ShaderManager shaderManager;
    private UBOManager uboManager;
    private MaterialManager materialManager;
    private TextureManager textureManager;

    // Internal \\

    @Override
    protected void get() {

        // Internal
        this.shaderManager = get(ShaderManager.class);
        this.uboManager = get(UBOManager.class);
        this.materialManager = get(MaterialManager.class);
        this.textureManager = get(TextureManager.class);
    }

    // Build \\

    void build(File file, String materialName) {

        if (materialManager.hasMaterial(materialName))
            return;

        ArpgObjectStruct arpg = ArpgUtility.loadObject(file);
        String shaderName = ArpgUtility.validateString(arpg, ShaderSetting.MATERIAL_KEY_SHADER);
        ShaderHandle shaderHandle = shaderManager.getShaderHandleFromShaderName(shaderName);

        // UBOs
        Object2ObjectOpenHashMap<String, UBOHandle> sourceUBOs = new Object2ObjectOpenHashMap<>();

        if (arpg.has(ShaderSetting.MATERIAL_KEY_UBOS)) {
            ArpgObjectStruct ubosArpg = arpg.getAsObject(ShaderSetting.MATERIAL_KEY_UBOS);

            for (String uboName : ubosArpg.keySet())
                sourceUBOs.put(uboName, uboManager.getUBOHandleFromUBOName(uboName));
        }

        Object2ObjectOpenHashMap<String, UniformStruct<?>> shaderUniforms = shaderHandle.getCompiledUniforms();
        Object2ObjectOpenHashMap<String, UniformStruct<?>> uniforms = new Object2ObjectOpenHashMap<>();

        for (String uniformName : shaderUniforms.keySet())
            uniforms.put(uniformName, seedTileSampler(uniformName, shaderUniforms.get(uniformName).clone()));

        if (arpg.has(ShaderSetting.MATERIAL_KEY_UNIFORMS)) {

            ArpgObjectStruct uniformsArpg = arpg.getAsObject(ShaderSetting.MATERIAL_KEY_UNIFORMS);

            for (String uniformName : uniformsArpg.keySet()) {

                UniformStruct<?> uniform = uniforms.get(uniformName);

                if (uniform == null)
                    throwException("Material '" + materialName
                            + "' references unknown uniform: " + uniformName);

                ArpgObjectStruct uniformArpg = uniformsArpg.getAsObject(uniformName);
                UniformAttributeStruct<?> attribute = uniform.attribute();

                if (isSamplerType(attribute.getUniformType())
                        && uniformArpg.has(ShaderSetting.MATERIAL_KEY_UNIFORM_VALUE)
                        && uniformArpg.get(ShaderSetting.MATERIAL_KEY_UNIFORM_VALUE).isValue()
                        && !uniformArpg.get(ShaderSetting.MATERIAL_KEY_UNIFORM_VALUE).getAsValue().isNumber()) {

                    String textureName = uniformArpg.get(ShaderSetting.MATERIAL_KEY_UNIFORM_VALUE).getAsString();
                    int gpuHandle = resolveTextureHandle(textureName, uniformName, materialName);

                    @SuppressWarnings("unchecked")
                    UniformAttributeStruct<Integer> samplerAttr = (UniformAttributeStruct<Integer>) attribute;

                    samplerAttr.set(gpuHandle);
                } else {
                    UniformUtility.applyFromArpgObject(attribute, uniformName, uniformArpg);
                }
            }
        }

        // Construct
        int materialID = materialManager.registerMaterialName(materialName);
        MaterialData materialData = new MaterialData(
                materialName,
                materialID,
                shaderHandle,
                sourceUBOs,
                uniforms);

        MaterialHandle materialHandle = create(MaterialHandle.class);

        materialHandle.constructor(materialData);
        materialManager.addMaterial(materialHandle);
    }

    // Sampler Resolution \\

    private boolean isSamplerType(UniformType type) {
        return type == UniformType.SAMPLE_IMAGE_2D
                || type == UniformType.SAMPLE_IMAGE_2D_ARRAY;
    }

    @SuppressWarnings("unchecked")
    private UniformStruct<?> seedTileSampler(String uniformName, UniformStruct<?> uniformStruct) {

        int gpuHandle = textureManager.getTileSamplerHandle(uniformName);

        if (gpuHandle != EngineSetting.GL_HANDLE_NONE)
            ((UniformAttributeStruct<Integer>) uniformStruct.attribute()).set(gpuHandle);

        return uniformStruct;
    }

    private int resolveTextureHandle(
            String textureName,
            String uniformName,
            String materialName) {

        int gpuHandle = textureManager.hasTexture(textureName)
                ? textureManager.getTextureHandleFromTextureName(textureName).getGpuHandle()
                : textureManager.getTextureHandleFromArrayName(textureName).getGpuHandle();

        if (gpuHandle == EngineSetting.GL_HANDLE_NONE)
            throwException("Material '" + materialName + "' binds streamed texture '" + textureName + "' to "
                    + uniformName + "; streamed tiles are read through the tile samplers by tile ID.");

        return gpuHandle;
    }
}