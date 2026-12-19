package application.bootstrap.shaderpipeline.texturemanager;

import java.io.File;

import application.bootstrap.shaderpipeline.ShaderSetting;
import application.bootstrap.shaderpipeline.texture.TextureData;
import application.bootstrap.shaderpipeline.texture.TextureHandle;
import application.bootstrap.shaderpipeline.texture.TextureMapType;
import engine.root.BuilderPackage;
import engine.root.EngineSetting;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.io.FileUtility;

class TextureBuilder extends BuilderPackage {

    /*
     * Builds a TextureHandle from one baked tile definition: its size, the
     * average colour and reveal the far tier stands in with, the tier files
     * streaming reads, and the fallback and extra maps the pools take at
     * once, all read from the bake root the definition was found under. A tile
     * spans its whole layer, so its UV region is the unit square and its pixel
     * size is the size it was baked at.
     */

    // Internal
    private TextureManager textureManager;

    // Internal \\

    @Override
    protected void get() {
        this.textureManager = get(TextureManager.class);
    }

    // Build \\

    void build(File bakeRoot, File file, String arrayName) {

        String tileName = TextureBakeUtility.toTileName(arrayName, FileUtility.getFileName(file));
        ArpgObjectStruct arpg = ArpgUtility.loadObject(file);
        int size = ArpgUtility.validateInt(arpg, ShaderSetting.TEXTURE_BAKE_KEY_SIZE);
        File[] tierFiles = new File[ShaderSetting.TEXTURE_TIER_COUNT];
        int tierCount = 0;

        while (tierCount < ShaderSetting.TEXTURE_TIER_COUNT && ShaderSetting.TEXTURE_TIER_SIZES[tierCount] <= size) {

            tierFiles[tierCount] = TextureBakeUtility.resolveTierFile(bakeRoot, tileName, tierCount);

            if (!tierFiles[tierCount].isFile())
                throwException("Baked tier missing for texture '" + tileName + "': " + tierFiles[tierCount]
                        + ". Run gradlew lwjgl3:bake.");

            tierCount++;
        }

        if (tierCount == 0)
            throwException("Baked texture '" + tileName + "' is " + size + " pixels, below the smallest tier.");

        ArpgObjectStruct fallbackArpg = ArpgUtility.validateObject(arpg, ShaderSetting.TEXTURE_BAKE_KEY_FALLBACK);
        byte[][] fallbackMaps = new byte[TextureMapType.TIERED_COUNT][];

        for (int m = 0; m < TextureMapType.TIERED_COUNT; m++)
            fallbackMaps[m] = TextureBakeUtility.readMap(fallbackArpg, TextureMapType.VALUES[m]);

        byte[] extraMap = ArpgUtility.hasBytes(arpg, ShaderSetting.TEXTURE_BAKE_KEY_EXTRA)
                ? ArpgUtility.validateBytes(arpg, ShaderSetting.TEXTURE_BAKE_KEY_EXTRA)
                : null;

        TextureData textureData = new TextureData(
                tileName, textureManager.registerTileName(tileName),
                textureManager.registerArrayName(arrayName), arrayName,
                EngineSetting.GL_HANDLE_NONE,
                size, size,
                0f, 0f, 1f, 1f,
                ArpgUtility.validateInt(arpg, ShaderSetting.TEXTURE_BAKE_KEY_AVERAGE),
                TextureBakeUtility.readReveal(ArpgUtility.validateObject(arpg, ShaderSetting.TEXTURE_BAKE_KEY_REVEAL)));

        TextureHandle textureHandle = create(TextureHandle.class);

        textureHandle.constructor(textureData);
        textureManager.addStreamedTile(textureHandle, tierFiles, tierCount, fallbackMaps, extraMap);
    }
}
