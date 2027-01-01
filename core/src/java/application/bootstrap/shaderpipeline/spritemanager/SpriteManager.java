package application.bootstrap.shaderpipeline.spritemanager;

import application.bootstrap.geometrypipeline.model.ModelInstance;
import application.bootstrap.geometrypipeline.modelmanager.ModelManager;
import application.bootstrap.shaderpipeline.ShaderSetting;
import application.bootstrap.shaderpipeline.material.MaterialInstance;
import application.bootstrap.shaderpipeline.materialmanager.MaterialManager;
import application.bootstrap.shaderpipeline.sprite.SpriteData;
import application.bootstrap.shaderpipeline.sprite.SpriteHandle;
import application.bootstrap.shaderpipeline.sprite.SpriteInstance;
import application.bootstrap.shaderpipeline.ubo.UBOHandle;
import application.bootstrap.shaderpipeline.ubo.UBOInstance;
import application.bootstrap.shaderpipeline.ubomanager.UBOManager;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.mathematics.vectors.Vector2;
import engine.util.mathematics.vectors.Vector4;
import engine.util.registry.RegistryUtility;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class SpriteManager extends ManagerPackage {

    /*
     * Owns all loaded SpriteHandles, with IDs assigned in registration order.
     * Drives loading via SpriteLoader and exposes cloneSprite() for runtime
     * instance creation, paired with releaseSprite() for the slice data each
     * clone holds on the GPU. On palette miss, triggers an immediate on-demand
     * load. GPU textures are released on dispose.
     */

    // Internal
    private MaterialManager materialManager;
    private ModelManager modelManager;
    private UBOManager uboManager;

    // Palette
    private Object2IntOpenHashMap<String> spriteName2SpriteID;
    private ObjectArrayList<SpriteHandle> spriteID2SpriteHandle;

    // Internal \\

    @Override
    protected void create() {

        this.spriteName2SpriteID = RegistryUtility.createNameIndex();
        this.spriteID2SpriteHandle = RegistryUtility.createPalette();

        create(SpriteLoader.class);
    }

    @Override
    protected void get() {

        this.materialManager = get(MaterialManager.class);
        this.modelManager = get(ModelManager.class);
        this.uboManager = get(UBOManager.class);
    }

    @Override
    protected void dispose() {

        for (int spriteID = 0; spriteID < spriteID2SpriteHandle.size(); spriteID++) {

            SpriteHandle spriteHandle = spriteID2SpriteHandle.get(spriteID);

            if (spriteHandle != null)
                SpriteGLSLUtility.deleteSprite(spriteHandle.getGpuHandle());
        }

        RegistryUtility.clearPalette(spriteName2SpriteID, spriteID2SpriteHandle);
    }

    // Management \\

    void addSpriteHandle(String spriteName, SpriteHandle spriteHandle) {
        RegistryUtility.registerHandle(
                spriteName2SpriteID,
                spriteID2SpriteHandle,
                spriteName,
                spriteHandle,
                EngineSetting.REGISTRY_INT_ID_COUNT);
    }

    // Accessible \\

    public void request(String spriteName) {
        ((SpriteLoader) internalLoader).request(spriteName);
    }

    private boolean isSpriteRegistered(String spriteName) {
        return RegistryUtility.getHandle(spriteName2SpriteID, spriteID2SpriteHandle, spriteName) != null;
    }

    public boolean hasSprite(String spriteName) {

        if (!isSpriteRegistered(spriteName))
            request(spriteName);

        return isSpriteRegistered(spriteName);
    }

    public int getSpriteIDFromSpriteName(String spriteName) {

        if (!isSpriteRegistered(spriteName))
            request(spriteName);

        return spriteName2SpriteID.getInt(spriteName);
    }

    public SpriteHandle getSpriteHandleFromSpriteID(int spriteID) {

        SpriteHandle spriteHandle = RegistryUtility.getHandle(spriteID2SpriteHandle, spriteID);

        if (spriteHandle == null)
            throwException("Sprite ID not found: " + spriteID);

        return spriteHandle;
    }

    public SpriteHandle getSpriteHandleFromSpriteName(String spriteName) {
        return getSpriteHandleFromSpriteID(getSpriteIDFromSpriteName(spriteName));
    }

    public SpriteInstance cloneSprite(String spriteName) {
        return cloneSprite(spriteName, null);
    }

    public SpriteInstance cloneSprite(String spriteName, String materialName) {

        SpriteHandle spriteHandle = getSpriteHandleFromSpriteName(spriteName);

        SpriteLoader spriteLoader = (SpriteLoader) internalLoader;

        MaterialInstance materialInstance = materialManager.cloneMaterial(materialName != null
                ? materialManager.getMaterialIDFromMaterialName(materialName)
                : spriteLoader.getDefaultMaterialID());

        materialInstance.setUniform(ShaderSetting.UNIFORM_SPRITE, spriteHandle.getGpuHandle());

        UBOHandle uboHandle = uboManager.getUBOHandleFromUBOName(ShaderSetting.SLICE_DATA_UBO);
        UBOInstance uboInstance = uboManager.createUBOInstance(uboHandle);

        uboInstance.updateUniform(ShaderSetting.UNIFORM_BORDER, new Vector4(
                spriteHandle.getBorderLeft(),
                spriteHandle.getBorderBottom(),
                spriteHandle.getBorderRight(),
                spriteHandle.getBorderTop()));
        uboInstance.updateUniform(ShaderSetting.UNIFORM_TEX_SIZE, new Vector2(
                (float) spriteHandle.getWidth(),
                (float) spriteHandle.getHeight()));
        uboInstance.updateUniform(ShaderSetting.SPRITE_STRETCH_UNIFORM, spriteHandle.isStretch() ? 1f : 0f);

        uboManager.push(uboInstance);

        materialInstance.setUBO(uboInstance);

        ModelInstance modelInstance = modelManager.createModel(
                spriteLoader.getDefaultMeshHandle(),
                materialInstance);

        SpriteData spriteData = new SpriteData(
                spriteHandle.getSpriteData(),
                modelInstance,
                uboInstance);

        SpriteInstance spriteInstance = create(SpriteInstance.class);

        spriteInstance.constructor(spriteData);

        return spriteInstance;
    }

    public void releaseSprite(SpriteInstance spriteInstance) {
        uboManager.destroyInstance(spriteInstance.getSliceData());
    }
}
