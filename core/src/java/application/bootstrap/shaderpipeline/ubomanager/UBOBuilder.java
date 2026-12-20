package application.bootstrap.shaderpipeline.ubomanager;

import java.io.File;

import application.bootstrap.shaderpipeline.ShaderSetting;
import application.bootstrap.shaderpipeline.shadermanager.ShaderManager;
import application.bootstrap.shaderpipeline.ubo.UBOData;
import application.bootstrap.shaderpipeline.ubo.UBOHandle;
import application.bootstrap.shaderpipeline.uniforms.ShaderSettingUtility;
import application.bootstrap.shaderpipeline.uniforms.UniformData;
import application.bootstrap.shaderpipeline.uniforms.UniformType;
import engine.root.BuilderPackage;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;

class UBOBuilder extends BuilderPackage {

    /*
     * Parses UBO ARPG descriptors into UBOHandles during bootstrap. Checks the
     * manager palette before creating anything — if the block is already registered
     * the existing handle is returned immediately and nothing is allocated. Array
     * counts name the EngineSetting that sizes them.
     */

    // Internal
    private UBOManager uboManager;
    private ShaderManager shaderManager;

    // Internal \\

    @Override
    protected void get() {

        this.uboManager = get(UBOManager.class);
        this.shaderManager = get(ShaderManager.class);
    }

    // Build \\

    UBOHandle parse(File file) {

        ArpgObjectStruct arpg = ArpgUtility.loadObject(file);
        String blockName = ArpgUtility.validateString(arpg, ShaderSetting.UBO_KEY_BLOCK_NAME);

        if (uboManager.hasUBO(blockName))
            return uboManager.getUBOHandleFromUBOName(blockName);

        int binding = ArpgUtility.getInt(
                arpg, ShaderSetting.UBO_KEY_BINDING, ShaderSetting.SHADER_UBO_UNSPECIFIED_BINDING);

        UBOData uboData = new UBOData(blockName, binding);
        UBOHandle uboHandle = create(UBOHandle.class);

        uboHandle.constructor(uboData);

        parseUniforms(arpg, uboHandle, blockName);

        return uboHandle;
    }

    private void parseUniforms(ArpgObjectStruct arpg, UBOHandle uboHandle, String blockName) {

        ArpgArrayStruct uniformsArpg = ArpgUtility.validateArray(arpg, ShaderSetting.UBO_KEY_UNIFORMS);

        for (int i = 0; i < uniformsArpg.size(); i++) {

            ArpgObjectStruct uniformArpg = uniformsArpg.get(i).getAsObject();
            String name = ArpgUtility.validateString(uniformArpg, ShaderSetting.UBO_KEY_UNIFORM_NAME);
            String type = ArpgUtility.validateString(uniformArpg, ShaderSetting.UBO_KEY_UNIFORM_TYPE);
            int count = ArpgUtility.hasString(uniformArpg, ShaderSetting.UBO_KEY_UNIFORM_COUNT)
                    ? ShaderSettingUtility.resolveInt(
                            shaderManager.getSettingName2SettingValue(),
                            ArpgUtility.validateString(uniformArpg, ShaderSetting.UBO_KEY_UNIFORM_COUNT))
                    : 1;

            uboHandle.addUniformDeclaration(
                    new UniformData(parseUniformType(blockName, name, type), name, count));
        }
    }

    private UniformType parseUniformType(String blockName, String uniformName, String raw) {
        try {
            return UniformType.valueOf(raw);
        } catch (IllegalArgumentException e) {
            throwException("UBO '" + blockName + "' uniform '" + uniformName + "' has unknown type: " + raw);
            return null;
        }
    }
}