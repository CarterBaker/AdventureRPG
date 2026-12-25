package application.bootstrap.worldpipeline.worlditemmanager;

import application.bootstrap.geometrypipeline.compositebuffer.CompositeBufferInstance;
import application.bootstrap.geometrypipeline.compositebuffermanager.CompositeBufferManager;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import application.bootstrap.renderpipeline.fbo.FBOInstance;
import application.bootstrap.renderpipeline.rendermanager.RenderManager;
import application.bootstrap.shaderpipeline.material.MaterialInstance;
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
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.ObjectIterator;

public class WorldItemRenderSystem extends SystemPackage {

    /*
     * Owns the composite buffers for world items. Chunks push and pull their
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
    private CompositeBufferManager compositeBufferManager;
    private RenderManager renderManager;
    private WorldStreamManager worldStreamManager;
    private TextureManager textureManager;

    // Item Definitions
    private Int2ObjectOpenHashMap<WorldItemCompositeInstance> itemDefID2Composite;
    private Int2ObjectOpenHashMap<Int2ObjectOpenHashMap<WorldItemInstance>> itemDefID2SlotMap;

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

        this.itemDefID2Composite = new Int2ObjectOpenHashMap<>();
        this.itemDefID2SlotMap = new Int2ObjectOpenHashMap<>();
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

        ObjectIterator<Int2ObjectMap.Entry<WorldItemCompositeInstance>> iterator = itemDefID2Composite
                .int2ObjectEntrySet()
                .fastIterator();

        while (iterator.hasNext()) {
            WorldItemCompositeInstance worldItemCompositeInstance = iterator.next().getValue();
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
            textureTileSetStruct.addAll(items.get(i).getItemDefinitionHandle().getMeshHandle().getTiles());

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

        if (worldItemInstance.getInstanceSlot() != -1 || list == null || !list.contains(worldItemInstance))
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
        WorldItemCompositeInstance worldItemCompositeInstance =
                getOrCreateComposite(worldItemInstance.getItemDefinitionHandle());
        int itemDefID = worldItemInstance.getItemDefinitionHandle().getItemID();

        float[] data = instanceDataScratch;

        data[WorldSetting.WORLD_ITEM_INSTANCE_CHUNK_X] = Float.intBitsToFloat(chunkX);
        data[WorldSetting.WORLD_ITEM_INSTANCE_CHUNK_Z] = Float.intBitsToFloat(chunkZ);
        data[WorldSetting.WORLD_ITEM_INSTANCE_X] = subX / svr;
        data[WorldSetting.WORLD_ITEM_INSTANCE_Z] = subZ / svr;
        data[WorldSetting.WORLD_ITEM_INSTANCE_Y] = subY / svr;
        data[WorldSetting.WORLD_ITEM_INSTANCE_ORIENTATION] = orientation;

        int slot = worldItemCompositeInstance.getCompositeBuffer().addInstance(data);

        worldItemInstance.setInstanceSlot(slot);

        itemDefID2SlotMap
                .computeIfAbsent(itemDefID, k -> new Int2ObjectOpenHashMap<>())
                .put(slot, worldItemInstance);
    }

    private void removeFromBuffer(WorldItemInstance worldItemInstance) {

        int itemDefID = worldItemInstance.getItemDefinitionHandle().getItemID();
        WorldItemCompositeInstance worldItemCompositeInstance = itemDefID2Composite.get(itemDefID);

        if (worldItemCompositeInstance == null)
            return;

        int slot = worldItemInstance.getInstanceSlot();

        if (slot == -1)
            return;

        CompositeBufferInstance compositeBufferInstance = worldItemCompositeInstance.getCompositeBuffer();
        int movedFromSlot = compositeBufferInstance.removeInstance(slot);

        worldItemInstance.clearInstanceSlot();

        Int2ObjectOpenHashMap<WorldItemInstance> slotMap = itemDefID2SlotMap.get(itemDefID);

        if (slotMap == null)
            return;

        slotMap.remove(slot);

        if (slot != movedFromSlot) {
            WorldItemInstance displacedWorldItemInstance = slotMap.remove(movedFromSlot);

            if (displacedWorldItemInstance != null) {
                displacedWorldItemInstance.setInstanceSlot(slot);
                slotMap.put(slot, displacedWorldItemInstance);
            }
        }
    }

    private static int countInstanceFloats() {

        int count = 0;

        for (int attributeSize : WorldSetting.WORLD_ITEM_INSTANCE_ATTRIBUTE_SIZES)
            count += attributeSize;

        return count;
    }

    // Composite \\

    private WorldItemCompositeInstance getOrCreateComposite(ItemDefinitionHandle itemDefinitionHandle) {

        int itemDefID = itemDefinitionHandle.getItemID();
        WorldItemCompositeInstance worldItemCompositeInstance = itemDefID2Composite.get(itemDefID);

        if (worldItemCompositeInstance == null) {
            MaterialInstance materialInstance = materialManager.cloneMaterial(itemDefinitionHandle.getMaterialID());
            CompositeBufferInstance compositeBufferInstance = create(CompositeBufferInstance.class);

            compositeBufferManager.constructor(compositeBufferInstance, itemDefinitionHandle.getMeshHandle(),
                    WorldSetting.WORLD_ITEM_INSTANCE_ATTRIBUTE_SIZES);
            worldItemCompositeInstance = create(WorldItemCompositeInstance.class);
            worldItemCompositeInstance.constructor(materialInstance, compositeBufferInstance);
            itemDefID2Composite.put(itemDefID, worldItemCompositeInstance);
        }

        return worldItemCompositeInstance;
    }
}
