package application.bootstrap.shaderpipeline.shadermanager;

import application.bootstrap.shaderpipeline.shader.ShaderHandle;
import application.bootstrap.shaderpipeline.ubo.UBOHandle;
import application.bootstrap.shaderpipeline.ubomanager.UBOManager;
import application.bootstrap.shaderpipeline.uniforms.ShaderSettingUtility;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.registry.RegistryUtility;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class ShaderManager extends ManagerPackage {

    /*
     * Owns registration and retrieval for all compiled shader programs.
     * Source file parsing lives entirely in bootstrap and never reaches here.
     * Triggers on-demand loading when a requested shader name is not yet
     * in the palette. Shader IDs are assigned in registration order. Keeps
     * the index of every shader token setting, built once, that shader
     * sources and UBO descriptors resolve their ENGINE_ names through.
     */

    // Internal
    private UBOManager uboManager;

    // Palette
    private Object2IntOpenHashMap<String> shaderName2ShaderID;
    private ObjectArrayList<ShaderHandle> shaderID2ShaderHandle;

    // Settings
    private Object2ObjectOpenHashMap<String, Object> settingName2SettingValue;

    // Internal \\

    @Override
    protected void create() {

        // Palette
        this.shaderName2ShaderID = RegistryUtility.createNameIndex();
        this.shaderID2ShaderHandle = RegistryUtility.createPalette();

        // Settings
        this.settingName2SettingValue = ShaderSettingUtility.indexSettings();

        create(ShaderLoader.class);
    }

    @Override
    protected void get() {
        this.uboManager = get(UBOManager.class);
    }

    @Override
    protected void dispose() {

        for (int shaderID = 0; shaderID < shaderID2ShaderHandle.size(); shaderID++) {

            ShaderHandle shaderHandle = shaderID2ShaderHandle.get(shaderID);

            if (shaderHandle != null)
                ShaderGLSLUtility.deleteShaderProgram(shaderHandle.getGpuHandle());
        }

        RegistryUtility.clearPalette(shaderName2ShaderID, shaderID2ShaderHandle);
    }

    // Management \\

    int registerShaderName(String shaderName) {
        return RegistryUtility.registerID(
                shaderName2ShaderID, shaderID2ShaderHandle, shaderName, EngineSetting.REGISTRY_INT_ID_COUNT);
    }

    void addShaderHandle(ShaderHandle shaderHandle) {
        shaderID2ShaderHandle.set(shaderHandle.getShaderID(), shaderHandle);
    }

    void bindShaderToUBO(ShaderHandle shaderHandle, String blockName) {

        UBOHandle uboHandle = uboManager.getUBOHandleFromUBOName(blockName);

        if (shaderHandle.claimBlockBinding(uboHandle.getBindingPoint()))
            ShaderGLSLUtility.bindUniformBlock(shaderHandle.getGpuHandle(), blockName, uboHandle.getBindingPoint());
    }

    // Accessible \\

    public Object2ObjectOpenHashMap<String, Object> getSettingName2SettingValue() {
        return settingName2SettingValue;
    }

    public void request(String shaderName) {
        ((ShaderLoader) internalLoader).request(shaderName);
    }

    public boolean hasShader(String shaderName) {
        return RegistryUtility.getHandle(shaderName2ShaderID, shaderID2ShaderHandle, shaderName) != null;
    }

    public int getShaderIDFromShaderName(String shaderName) {

        if (!hasShader(shaderName))
            request(shaderName);

        return shaderName2ShaderID.getInt(shaderName);
    }

    public ShaderHandle getShaderHandleFromShaderID(int shaderID) {

        ShaderHandle shaderHandle = RegistryUtility.getHandle(shaderID2ShaderHandle, shaderID);

        if (shaderHandle == null)
            throwException("Shader ID not found: " + shaderID);

        return shaderHandle;
    }

    public ShaderHandle getShaderHandleFromShaderName(String shaderName) {
        return getShaderHandleFromShaderID(getShaderIDFromShaderName(shaderName));
    }
}