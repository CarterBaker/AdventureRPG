package application.bootstrap.worldpipeline.worlditemmanager;

import application.bootstrap.geometrypipeline.compositebuffer.CompositeBufferInstance;
import application.bootstrap.geometrypipeline.compositebuffermanager.CompositeBufferManager;
import application.bootstrap.geometrypipeline.mesh.MeshHandle;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import application.bootstrap.itempipeline.itemmodelmanager.ItemModelManager;
import application.bootstrap.renderpipeline.fbo.FBOInstance;
import application.bootstrap.renderpipeline.rendermanager.RenderManager;
import application.bootstrap.shaderpipeline.materialmanager.MaterialManager;
import application.bootstrap.shaderpipeline.texture.TextureTileSetStruct;
import application.bootstrap.shaderpipeline.texturemanager.TextureManager;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.grid.GridInstance;
import application.bootstrap.worldpipeline.worlditem.WorldItemCompositeInstance;
import application.bootstrap.worldpipeline.worlditem.WorldItemInstance;
import application.bootstrap.worldpipeline.worldstreammanager.WorldStreamManager;
import application.kernel.windowpipeline.window.WindowInstance;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import engine.util.mathematics.extras.Coordinate2Long;
import engine.util.mathematics.extras.Coordinate4Long;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.Reference2ObjectOpenHashMap;

public class WorldItemRenderSystem extends SystemPackage {

    /*
     * Owns the composite buffers for world items, one for each mesh in each
     * material, so an item drawn as the parts of its pattern lies in one for
     * every part and every item with the same part shares it. Chunks push and pull their
     * items in O(1) by coordinate, single items add and remove at runtime with
     * swap-remove fixups, and every frame each grid's buffers are pushed into
     * its world target so items are depth tested and lit with the terrain. An
     * item can be hidden while it stays placed — an open chest is drawn open
     * by whoever opened it — and is shown again from its chunk's list. Chunk
     * lists are pooled and instance data is staged in one scratch array, so
     * streaming items in and out allocates nothing. A chunk pushed again first
     * takes back what it pushed before, so no item is ever left in a buffer
     * without a chunk to pull it.
     */

    // Internal
    private MaterialManager materialManager;
    private ItemModelManager itemModelManager;
    private CompositeBufferManager compositeBufferManager;
    private RenderManager renderManager;
    private WorldStreamManager worldStreamManager;
    private TextureManager textureManager;

    // Composites
    private Int2ObjectOpenHashMap<Reference2ObjectOpenHashMap<MeshHandle, WorldItemCompositeInstance>>
            materialID2Composites;
    private ObjectArrayList<WorldItemCompositeInstance> composites;

    // Chunks
    private Long2ObjectOpenHashMap<ObjectArrayList<WorldItemInstance>> chunkCoord2Items;
    private ObjectArrayList<ObjectArrayList<WorldItemInstance>> itemListPool;

    // Texture Users
    private Long2IntOpenHashMap chunkCoord2TextureUser;
    private TextureTileSetStruct textureTileSetStruct;

    // Scratch
    private float[] instanceDataScratch;

    // Internal \\

    @Override
    protected void create() {

        this.materialID2Composites = new Int2ObjectOpenHashMap<>();
        this.composites = new ObjectArrayList<>();
        this.chunkCoord2Items = new Long2ObjectOpenHashMap<>();
        this.itemListPool = new ObjectArrayList<>();
        this.chunkCoord2TextureUser = new Long2IntOpenHashMap();
        this.chunkCoord2TextureUser.defaultReturnValue(EngineSetting.INDEX_NOT_FOUND);
        this.textureTileSetStruct = new TextureTileSetStruct();
        this.instanceDataScratch = new float[countInstanceFloats()];
    }

    @Override
    protected void get() {

        this.materialManager = get(MaterialManager.class);
        this.itemModelManager = get(ItemModelManager.class);
        this.compositeBufferManager = get(CompositeBufferManager.class);
        this.renderManager = get(RenderManager.class);
        this.worldStreamManager = get(WorldStreamManager.class);
        this.textureManager = get(TextureManager.class);
    }

    @Override
    protected void update() {

        if (!worldStreamManager.hasGrids())
            return;

        ObjectArrayList<GridInstance> grids = worldStreamManager.getGrids();

        for (int composite = 0; composite < composites.size(); composite++) {

            WorldItemCompositeInstance worldItemCompositeInstance = composites.get(composite);
            CompositeBufferInstance compositeBufferInstance = worldItemCompositeInstance.getCompositeBuffer();

            if (compositeBufferInstance.isEmpty())
                continue;

            for (int i = 0; i < grids.size(); i++) {
                WindowInstance windowInstance = grids.get(i).getWindowInstance();
                FBOInstance fboInstance = grids.get(i).getRenderTargetFbo();

                if (windowInstance == null || fboInstance == null || grids.get(i).isGroundHidden())
                    continue;

                renderManager.ensureFboRendered(fboInstance, windowInstance);
                renderManager.pushCompositeCall(worldItemCompositeInstance.getMaterial(), compositeBufferInstance,
                        fboInstance, windowInstance);
            }
        }
    }

    // Chunk Push / Pull \\

    public void push(long chunkCoordinate, ObjectArrayList<WorldItemInstance> items) {

        pull(chunkCoordinate);

        if (items.isEmpty())
            return;

        int chunkX = Coordinate2Long.unpackX(chunkCoordinate);
        int chunkZ = Coordinate2Long.unpackY(chunkCoordinate);
        ObjectArrayList<WorldItemInstance> stored = acquireItemList();

        for (int i = 0; i < items.size(); i++) {
            WorldItemInstance worldItemInstance = items.get(i);

            addToBuffer(worldItemInstance, chunkX, chunkZ);
            stored.add(worldItemInstance);
        }

        chunkCoord2Items.put(chunkCoordinate, stored);
        refreshTextureUser(chunkCoordinate);
    }

    public void pull(long chunkCoordinate) {

        ObjectArrayList<WorldItemInstance> items = chunkCoord2Items.remove(chunkCoordinate);

        if (items == null)
            return;

        refreshTextureUser(chunkCoordinate);

        for (int i = 0; i < items.size(); i++)
            removeFromBuffer(items.get(i));

        items.clear();
        itemListPool.push(items);
    }

    private ObjectArrayList<WorldItemInstance> acquireItemList() {
        return itemListPool.isEmpty() ? new ObjectArrayList<>() : itemListPool.pop();
    }

    // Runtime Single Instance \\

    public void addItem(WorldItemInstance worldItemInstance, long chunkCoordinate) {

        int chunkX = Coordinate2Long.unpackX(chunkCoordinate);
        int chunkZ = Coordinate2Long.unpackY(chunkCoordinate);

        addToBuffer(worldItemInstance, chunkX, chunkZ);

        ObjectArrayList<WorldItemInstance> items = chunkCoord2Items.get(chunkCoordinate);

        if (items == null) {
            items = acquireItemList();
            chunkCoord2Items.put(chunkCoordinate, items);
        }

        items.add(worldItemInstance);
        refreshTextureUser(chunkCoordinate);
    }

    public void removeItem(WorldItemInstance worldItemInstance) {

        removeFromBuffer(worldItemInstance);

        ObjectArrayList<WorldItemInstance> list = chunkCoord2Items.get(worldItemInstance.getChunkCoordinate());

        if (list != null)
            list.remove(worldItemInstance);

        refreshTextureUser(worldItemInstance.getChunkCoordinate());
    }

    // Texture Users \\

    private void refreshTextureUser(long chunkCoordinate) {

        ObjectArrayList<WorldItemInstance> items = chunkCoord2Items.get(chunkCoordinate);
        int user = chunkCoord2TextureUser.get(chunkCoordinate);

        textureTileSetStruct.clear();

        for (int i = 0; items != null && i < items.size(); i++)
            itemModelManager.collectTiles(
                    items.get(i).getItemDefinitionHandle(), items.get(i).getLook(), textureTileSetStruct);

        if (textureTileSetStruct.isEmpty()) {

            if (user != EngineSetting.INDEX_NOT_FOUND)
                textureManager.removeTextureUser(chunkCoord2TextureUser.remove(chunkCoordinate));

            return;
        }

        if (user != EngineSetting.INDEX_NOT_FOUND) {
            textureManager.setTextureUserTiles(user, textureTileSetStruct.getTileIDs());
            return;
        }

        float minX = Coordinate2Long.unpackX(chunkCoordinate) * (float) EngineSetting.CHUNK_SIZE;
        float minZ = Coordinate2Long.unpackY(chunkCoordinate) * (float) EngineSetting.CHUNK_SIZE;

        float maxX = minX + EngineSetting.CHUNK_SIZE;
        float maxZ = minZ + EngineSetting.CHUNK_SIZE;

        chunkCoord2TextureUser.put(chunkCoordinate,
                textureManager.registerTextureUser(textureTileSetStruct.getTileIDs(), minX, minZ, maxX, maxZ));
    }

    // Visibility \\

    public void hideItem(WorldItemInstance worldItemInstance) {
        removeFromBuffer(worldItemInstance);
    }

    public void showItem(WorldItemInstance worldItemInstance) {

        ObjectArrayList<WorldItemInstance> list = chunkCoord2Items.get(worldItemInstance.getChunkCoordinate());

        if (worldItemInstance.isDrawn() || list == null || !list.contains(worldItemInstance))
            return;

        addToBuffer(
                worldItemInstance,
                Coordinate2Long.unpackX(worldItemInstance.getChunkCoordinate()),
                Coordinate2Long.unpackY(worldItemInstance.getChunkCoordinate()));
    }

    // Buffer \\

    private void addToBuffer(WorldItemInstance worldItemInstance, int chunkX, int chunkZ) {

        long packed = worldItemInstance.getPackedPosition();
        int subX = Coordinate4Long.unpackX(packed);
        int subY = Coordinate4Long.unpackY(packed);
        int subZ = Coordinate4Long.unpackZ(packed);
        int orientation = Coordinate4Long.unpackW(packed);

        float svr = EngineSetting.SUB_VOXEL_RESOLUTION;
        float[] data = instanceDataScratch;

        data[WorldSetting.WORLD_ITEM_INSTANCE_CHUNK_X] = Float.intBitsToFloat(chunkX);
        data[WorldSetting.WORLD_ITEM_INSTANCE_CHUNK_Z] = Float.intBitsToFloat(chunkZ);
        data[WorldSetting.WORLD_ITEM_INSTANCE_X] = subX / svr;
        data[WorldSetting.WORLD_ITEM_INSTANCE_Z] = subZ / svr;
        data[WorldSetting.WORLD_ITEM_INSTANCE_Y] = subY / svr;
        data[WorldSetting.WORLD_ITEM_INSTANCE_ORIENTATION] = orientation;

        for (int mesh = 0; mesh < worldItemInstance.getMeshCount(); mesh++)
            getOrCreateComposite(worldItemInstance, mesh).add(worldItemInstance, mesh, data);

        worldItemInstance.setDrawn(true);
    }

    private void removeFromBuffer(WorldItemInstance worldItemInstance) {

        if (!worldItemInstance.isDrawn())
            return;

        for (int mesh = 0; mesh < worldItemInstance.getMeshCount(); mesh++)
            worldItemInstance.getComposite(mesh).remove(worldItemInstance, mesh);

        worldItemInstance.setDrawn(false);
    }

    private static int countInstanceFloats() {

        int count = 0;

        for (int attributeSize : WorldSetting.WORLD_ITEM_INSTANCE_ATTRIBUTE_SIZES)
            count += attributeSize;

        return count;
    }

    // Composite \\

    private WorldItemCompositeInstance getOrCreateComposite(WorldItemInstance worldItemInstance, int meshIndex) {

        ItemDefinitionHandle itemDefinitionHandle = worldItemInstance.getItemDefinitionHandle();
        MeshHandle meshHandle =
                itemModelManager.getMeshHandle(itemDefinitionHandle, worldItemInstance.getLook(), meshIndex);
        int materialID = itemModelManager.resolveMaterial(
                itemDefinitionHandle.getMaterialID(), meshHandle.getMeshData());
        Reference2ObjectOpenHashMap<MeshHandle, WorldItemCompositeInstance> meshHandle2Composite =
                materialID2Composites.get(materialID);

        if (meshHandle2Composite == null) {
            meshHandle2Composite = new Reference2ObjectOpenHashMap<>();
            materialID2Composites.put(materialID, meshHandle2Composite);
        }

        WorldItemCompositeInstance worldItemCompositeInstance = meshHandle2Composite.get(meshHandle);

        if (worldItemCompositeInstance == null) {

            CompositeBufferInstance compositeBufferInstance = create(CompositeBufferInstance.class);

            compositeBufferManager.constructor(compositeBufferInstance, meshHandle,
                    WorldSetting.WORLD_ITEM_INSTANCE_ATTRIBUTE_SIZES);
            worldItemCompositeInstance = create(WorldItemCompositeInstance.class);
            worldItemCompositeInstance.constructor(
                    materialManager.cloneMaterial(materialID), compositeBufferInstance);
            meshHandle2Composite.put(meshHandle, worldItemCompositeInstance);
            composites.add(worldItemCompositeInstance);
        }

        return worldItemCompositeInstance;
    }
}
