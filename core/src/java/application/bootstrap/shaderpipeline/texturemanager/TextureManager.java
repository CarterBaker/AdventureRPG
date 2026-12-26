package application.bootstrap.shaderpipeline.texturemanager;

import java.io.File;
import java.nio.ByteBuffer;
import java.nio.FloatBuffer;

import application.bootstrap.shaderpipeline.ShaderSetting;
import application.bootstrap.shaderpipeline.texture.TextureArrayStruct;
import application.bootstrap.shaderpipeline.texture.TextureBakeStruct;
import application.bootstrap.shaderpipeline.texture.TextureData;
import application.bootstrap.shaderpipeline.texture.TextureHandle;
import application.bootstrap.shaderpipeline.texture.TextureTileSetStruct;
import application.bootstrap.shaderpipeline.texture.TextureTileStruct;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.registry.RegistryUtility;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class TextureManager extends ManagerPackage {

    /*
     * Owns every texture tile and the tile lookup chain, name to ID to handle,
     * and the streaming that keeps each tile's tiers resident on the GPU.
     * Every baked tile's definition loads at bootstrap, so a tile ID is known
     * the moment it is asked for; its tiers stream into fixed pools as the
     * texture users that reference it come near, and a shader reads whatever
     * is resident through the tile lookup, the fallback pool when nothing is.
     * Tile and array IDs are assigned in registration order. Font atlases
     * register through the same palette as single-layer arrays of their own.
     */

    // Internal
    private TexturePoolBranch texturePoolBranch;
    private TextureStreamBranch textureStreamBranch;
    private AliasLibraryStruct aliasLibraryStruct;

    // Tile Palette
    private Object2IntOpenHashMap<String> textureName2TileID;
    private ObjectArrayList<TextureHandle> tileID2TextureHandle;

    // Array Palette
    private Object2IntOpenHashMap<String> arrayName2ArrayID;
    private ObjectArrayList<TextureHandle> arrayID2TextureHandle;

    // Internal \\

    @Override
    protected void create() {

        this.textureName2TileID = RegistryUtility.createNameIndex();
        this.tileID2TextureHandle = RegistryUtility.createPalette();
        this.arrayName2ArrayID = RegistryUtility.createNameIndex();
        this.arrayID2TextureHandle = RegistryUtility.createPalette();

        this.texturePoolBranch = create(TexturePoolBranch.class);
        this.textureStreamBranch = create(TextureStreamBranch.class);
        create(TextureLoader.class);
    }

    @Override
    protected void awake() {
        internalLoader.requestAll();
    }

    @Override
    protected void start() {
        textureStreamBranch.completeStreaming();
    }

    @Override
    protected void dispose() {

        for (int arrayID = 0; arrayID < arrayID2TextureHandle.size(); arrayID++) {

            TextureHandle textureHandle = arrayID2TextureHandle.get(arrayID);

            if (textureHandle != null)
                TextureGLSLUtility.deleteTextureArray(textureHandle.getGpuHandle());
        }

        RegistryUtility.clearPalette(textureName2TileID, tileID2TextureHandle);
        RegistryUtility.clearPalette(arrayName2ArrayID, arrayID2TextureHandle);
    }

    // Management \\

    void setAliasLibrary(AliasLibraryStruct aliasLibraryStruct) {

        this.aliasLibraryStruct = aliasLibraryStruct;
        texturePoolBranch.stageExtra(0, TextureBakeUtility.bakeDefaultExtra(aliasLibraryStruct,
                new TextureCompressionScratchStruct()));
        texturePoolBranch.flush();
    }

    int registerTileName(String tileName) {
        return RegistryUtility.registerID(
                textureName2TileID, tileID2TextureHandle, tileName, EngineSetting.REGISTRY_INT_ID_COUNT);
    }

    int registerArrayName(String arrayName) {
        return RegistryUtility.registerID(
                arrayName2ArrayID, arrayID2TextureHandle, arrayName, EngineSetting.REGISTRY_INT_ID_COUNT);
    }

    void addStreamedTile(
            TextureHandle textureHandle,
            File[] tierFiles,
            int tierCount,
            byte[][] fallbackMaps,
            byte[] extraMap) {

        int tileID = textureHandle.getTileID();

        addTextureHandle(textureHandle);
        textureStreamBranch.addTile(tileID, tierCount, tierFiles);
        texturePoolBranch.stageFallback(texturePoolBranch.assignFallbackLayer(tileID), fallbackMaps);

        if (extraMap != null)
            texturePoolBranch.stageExtra(texturePoolBranch.assignExtraLayer(tileID), extraMap);
    }

    void flushUploads() {

        texturePoolBranch.flush();
        texturePoolBranch.pushLookup();
    }

    private void addTextureHandle(TextureHandle textureHandle) {

        tileID2TextureHandle.set(textureHandle.getTileID(), textureHandle);

        if (arrayID2TextureHandle.get(textureHandle.getArrayID()) == null)
            arrayID2TextureHandle.set(textureHandle.getArrayID(), textureHandle);
    }

    public void register(TextureArrayStruct textureArrayStruct, int gpuHandle) {

        float invAtlas = 1.0f / textureArrayStruct.getAtlasPixelSize();
        int arrayID = registerArrayName(textureArrayStruct.getName());

        for (TextureTileStruct tile : textureArrayStruct.getTileCoordinateMap().values()) {

            TextureData textureData = new TextureData(
                    tile.getName(), registerTileName(tile.getName()),
                    arrayID, textureArrayStruct.getName(),
                    gpuHandle,
                    tile.getTileWidth(), tile.getTileHeight(),
                    tile.getAtlasX() * invAtlas,
                    tile.getAtlasY() * invAtlas,
                    (tile.getAtlasX() + tile.getTileWidth()) * invAtlas,
                    (tile.getAtlasY() + tile.getTileHeight()) * invAtlas,
                    EngineSetting.PACKED_COLOR_WHITE,
                    null);

            TextureHandle textureHandle = create(TextureHandle.class);

            textureHandle.constructor(textureData);
            addTextureHandle(textureHandle);
        }
    }

    // On-Demand \\

    public void request(String arrayName) {
        ((TextureLoader) internalLoader).request(arrayName);
    }

    public ObjectArrayList<String> getPackNames() {
        return ((TextureLoader) internalLoader).getArrayNames();
    }

    // Streaming \\

    public int registerTextureUser(IntArrayList tileIDs, float minX, float minZ, float maxX, float maxZ) {
        return textureStreamBranch.registerUser(tileIDs, false, minX, minZ, maxX, maxZ);
    }

    public int registerScreenTextureUser(IntArrayList tileIDs) {
        return textureStreamBranch.registerUser(tileIDs, true, 0f, 0f, 0f, 0f);
    }

    public int syncScreenTextureUser(
            int user,
            TextureTileSetStruct shownTextureTileSetStruct,
            TextureTileSetStruct wantedTextureTileSetStruct) {

        if (wantedTextureTileSetStruct.isEmpty()) {

            if (user != EngineSetting.INDEX_NOT_FOUND)
                removeTextureUser(user);

            return EngineSetting.INDEX_NOT_FOUND;
        }

        if (user != EngineSetting.INDEX_NOT_FOUND
                && wantedTextureTileSetStruct.getTileIDs().equals(shownTextureTileSetStruct.getTileIDs()))
            return user;

        shownTextureTileSetStruct.clear();
        shownTextureTileSetStruct.addAll(wantedTextureTileSetStruct);

        if (user == EngineSetting.INDEX_NOT_FOUND)
            return registerScreenTextureUser(shownTextureTileSetStruct.getTileIDs());

        setTextureUserTiles(user, shownTextureTileSetStruct.getTileIDs());

        return user;
    }

    public void setTextureUserTiles(int user, IntArrayList tileIDs) {
        textureStreamBranch.setUserTiles(user, tileIDs);
    }

    public void setTextureUserBounds(int user, float minX, float minZ, float maxX, float maxZ) {
        textureStreamBranch.setUserBounds(user, minX, minZ, maxX, maxZ);
    }

    public void removeTextureUser(int user) {
        textureStreamBranch.removeUser(user);
    }

    public void pushTextureStreamViewer(
            float viewerX,
            float viewerZ,
            float velocityX,
            float velocityZ,
            float fieldOfViewDegrees,
            int windowHeight) {
        textureStreamBranch.pushViewer(viewerX, viewerZ, velocityX, velocityZ, fieldOfViewDegrees, windowHeight);
    }

    public void completeTextureStreaming() {
        textureStreamBranch.completeStreaming();
    }

    public void applyTextureQuality(int quality) {
        textureStreamBranch.applyQuality(quality);
    }

    public void applyTextureAnisotropy(int anisotropy) {
        texturePoolBranch.applyAnisotropy(anisotropy);
    }

    public float getTextureAnisotropy() {
        return texturePoolBranch.getAnisotropy();
    }

    public int getTileSamplerHandle(String uniformName) {
        return texturePoolBranch.getSamplerHandle(uniformName);
    }

    public void replaceTileBake(int tileID, TextureBakeStruct textureBakeStruct) {
        textureStreamBranch.replaceBake(tileID, textureBakeStruct);
    }

    public void applyTileBake(TextureBakeStruct textureBakeStruct) {
        applyTileBake(new File(ShaderSetting.BAKED_TEXTURE_PATH), textureBakeStruct);
    }

    public void applyTileBake(File bakeRoot, TextureBakeStruct textureBakeStruct) {

        if (hasTexture(textureBakeStruct.getTileName())) {
            replaceTileBake(getTileIDFromTextureName(textureBakeStruct.getTileName()), textureBakeStruct);
            return;
        }

        loadBakedTile(bakeRoot, textureBakeStruct.getTileName());
    }

    public void loadBakedTile(File bakeRoot, String tileName) {
        ((TextureLoader) internalLoader).loadBakedTile(bakeRoot, tileName);
    }

    // Accessible \\

    public AliasLibraryStruct getAliasLibrary() {
        return aliasLibraryStruct;
    }

    public boolean hasTexture(String textureName) {
        return RegistryUtility.getHandle(textureName2TileID, tileID2TextureHandle, textureName) != null;
    }

    public int getTileIDFromTextureName(String textureName) {

        if (!hasTexture(textureName)) {
            String arrayName = textureName.contains(ShaderSetting.TEXTURE_TILE_NAME_SEPARATOR)
                    ? textureName.substring(0, textureName.lastIndexOf(ShaderSetting.TEXTURE_TILE_NAME_SEPARATOR))
                    : textureName;

            request(arrayName);
        }

        if (!hasTexture(textureName))
            throwException("Texture not found after load: \"" + textureName + "\"");

        return textureName2TileID.getInt(textureName);
    }

    public TextureHandle getTextureHandleFromTileID(int tileID) {

        TextureHandle textureHandle = RegistryUtility.getHandle(tileID2TextureHandle, tileID);

        if (textureHandle == null)
            throwException("No handle registered for tile ID: " + tileID);

        return textureHandle;
    }

    public TextureHandle getTextureHandleFromTextureName(String textureName) {
        return getTextureHandleFromTileID(getTileIDFromTextureName(textureName));
    }

    public boolean hasArray(String arrayName) {
        return RegistryUtility.getHandle(arrayName2ArrayID, arrayID2TextureHandle, arrayName) != null;
    }

    public int getArrayIDFromArrayName(String arrayName) {

        if (!hasArray(arrayName))
            request(arrayName);

        if (!hasArray(arrayName))
            throwException("Array not found after load: \"" + arrayName + "\"");

        return arrayName2ArrayID.getInt(arrayName);
    }

    public TextureHandle getTextureHandleFromArrayID(int arrayID) {

        TextureHandle textureHandle = RegistryUtility.getHandle(arrayID2TextureHandle, arrayID);

        if (textureHandle == null)
            throwException("No handle registered for array ID: " + arrayID);

        return textureHandle;
    }

    public TextureHandle getTextureHandleFromArrayName(String arrayName) {
        return getTextureHandleFromArrayID(getArrayIDFromArrayName(arrayName));
    }

    public ObjectArrayList<String> getTextureNamesInArray(String arrayName) {

        int arrayID = getArrayIDFromArrayName(arrayName);
        ObjectArrayList<String> textureNames = new ObjectArrayList<>();

        for (int tileID = 0; tileID < tileID2TextureHandle.size(); tileID++) {

            TextureHandle textureHandle = tileID2TextureHandle.get(tileID);

            if (textureHandle != null && textureHandle.getArrayID() == arrayID)
                textureNames.add(textureHandle.getTileName());
        }

        textureNames.sort(String.CASE_INSENSITIVE_ORDER);

        return textureNames;
    }

    public int createFloatTexture2D(
            float[] pixels,
            int width,
            int height,
            int channelCount,
            int wrapMode,
            int filterMode) {
        return TextureGLSLUtility.createFloatTexture2D(pixels, width, height, channelCount, wrapMode, filterMode);
    }

    public int createHalfFloatTexture2D(
            float[] pixels,
            int width,
            int height,
            int channelCount,
            int wrapMode,
            int filterMode) {
        return TextureGLSLUtility.createHalfFloatTexture2D(pixels, width, height, channelCount, wrapMode, filterMode);
    }

    public int createTexture2D(int width, int height, int wrapMode, int filterMode) {
        return TextureGLSLUtility.createTexture2D(width, height, wrapMode, filterMode);
    }

    public void updateTexture2D(int handle, int x, int y, int width, int height, ByteBuffer pixels) {
        TextureGLSLUtility.updateTexture2D(handle, x, y, width, height, pixels);
    }

    public void updateFloatTexture2D(int handle, int width, int height, int channelCount, FloatBuffer pixels) {
        TextureGLSLUtility.updateFloatTexture2D(handle, width, height, channelCount, pixels);
    }

    public void deleteTexture2D(int handle) {
        TextureGLSLUtility.deleteTexture2D(handle);
    }
}
