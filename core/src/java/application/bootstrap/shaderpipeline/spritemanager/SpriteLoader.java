package application.bootstrap.shaderpipeline.spritemanager;

import java.awt.image.BufferedImage;
import java.io.File;

import application.bootstrap.geometrypipeline.mesh.MeshHandle;
import application.bootstrap.geometrypipeline.meshmanager.MeshManager;
import application.bootstrap.geometrypipeline.model.ModelInstance;
import application.bootstrap.geometrypipeline.modelmanager.ModelManager;
import application.bootstrap.shaderpipeline.ShaderSetting;
import application.bootstrap.shaderpipeline.material.MaterialInstance;
import application.bootstrap.shaderpipeline.materialmanager.MaterialManager;
import application.bootstrap.shaderpipeline.sprite.SpriteData;
import application.bootstrap.shaderpipeline.sprite.SpriteHandle;
import engine.root.EngineSetting;
import engine.root.LoaderPackage;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.io.FileUtility;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;

class SpriteLoader extends LoaderPackage {

    /*
     * Discovers sprite image files in scan(), processes one file per load() call,
     * and self-releases when the queue empties. Default mesh and material are
     * resolved in awake() before batching begins.
     */

    // Internal
    private File root;
    private SpriteManager spriteManager;
    private MeshManager meshManager;
    private MaterialManager materialManager;
    private ModelManager modelManager;
    private SpriteBuilder spriteBuilder;

    // Cached Defaults
    private MeshHandle defaultMeshHandle;
    private int defaultMaterialID;

    // File Registry
    private Object2ObjectOpenHashMap<String, File> spriteName2File;

    // Internal \\

    @Override
    protected void scan() {

        this.root = new File(EngineSetting.SPRITE_PATH);
        this.spriteName2File = new Object2ObjectOpenHashMap<>();

        FileUtility.verifyDirectory(root, "Sprite directory not found: " + root.getAbsolutePath());

        for (File file : FileUtility.collectFiles(root, EngineSetting.TEXTURE_FILE_EXTENSIONS)) {
            String resourceName = FileUtility.getPathWithFileNameWithoutExtension(root, file);

            spriteName2File.put(resourceName, file);
            queueFile(file);
        }
    }

    @Override
    protected void create() {
        this.spriteBuilder = create(SpriteBuilder.class);
    }

    @Override
    protected void get() {

        this.spriteManager = get(SpriteManager.class);
        this.meshManager = get(MeshManager.class);
        this.materialManager = get(MaterialManager.class);
        this.modelManager = get(ModelManager.class);
    }

    @Override
    protected void awake() {

        this.defaultMeshHandle = meshManager.getMeshHandleFromMeshName(ShaderSetting.SPRITE_DEFAULT_MESH);

        if (defaultMeshHandle == null)
            throwException("Default sprite mesh not found: '" + ShaderSetting.SPRITE_DEFAULT_MESH + "'");

        this.defaultMaterialID = materialManager.getMaterialIDFromMaterialName(
                ShaderSetting.SPRITE_DEFAULT_MATERIAL);

        if (defaultMaterialID == EngineSetting.INDEX_NOT_FOUND)
            throwException("Default sprite material not found: '" + ShaderSetting.SPRITE_DEFAULT_MATERIAL + "'");
    }

    // Load \\

    @Override
    protected void load(File file) {

        String spriteName = FileUtility.getPathWithFileNameWithoutExtension(root, file);

        try {
            BufferedImage image = spriteBuilder.loadImage(file);
            ArpgObjectStruct companionArpg = spriteBuilder.loadCompanionArpg(file);
            int gpuHandle = SpriteGLSLUtility.pushSprite(image, spriteBuilder.parseRepeat(companionArpg));

            MaterialInstance materialInstance = materialManager.cloneMaterial(defaultMaterialID);

            materialInstance.setUniform(ShaderSetting.UNIFORM_SPRITE, gpuHandle);

            ModelInstance modelInstance = modelManager.createModel(defaultMeshHandle, materialInstance);

            SpriteData spriteData = new SpriteData(
                    spriteName,
                    gpuHandle,
                    image.getWidth(),
                    image.getHeight(),
                    spriteBuilder.parseBorder(companionArpg, ShaderSetting.SPRITE_BORDER_LEFT),
                    spriteBuilder.parseBorder(companionArpg, ShaderSetting.SPRITE_BORDER_BOTTOM),
                    spriteBuilder.parseBorder(companionArpg, ShaderSetting.SPRITE_BORDER_RIGHT),
                    spriteBuilder.parseBorder(companionArpg, ShaderSetting.SPRITE_BORDER_TOP),
                    spriteBuilder.parseStretch(companionArpg),
                    modelInstance);

            SpriteHandle spriteHandle = create(SpriteHandle.class);

            spriteHandle.constructor(spriteData);

            spriteManager.addSpriteHandle(spriteName, spriteHandle);
        } catch (RuntimeException e) {
            throwException("Failed to load sprite: " + file.getAbsolutePath(), e);
        }
    }

    // On-Demand \\

    void request(String spriteName) {

        File file = spriteName2File.get(spriteName);

        if (file == null)
            throwException("On-demand sprite load failed — not found in scan registry: \"" + spriteName + "\"");

        request(file);
    }

    // Accessible \\

    MeshHandle getDefaultMeshHandle() {
        return defaultMeshHandle;
    }

    int getDefaultMaterialID() {
        return defaultMaterialID;
    }
}