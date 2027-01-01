package application.bootstrap.shoppipeline.shopmanager;

import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import application.bootstrap.itempipeline.itemdefinition.ItemShapeStruct;
import application.bootstrap.itempipeline.itemdefinition.ItemSurfaceStruct;
import application.bootstrap.itempipeline.itemrotationmanager.ItemRotationBufferSystem;
import application.bootstrap.savepipeline.savemanager.SaveManager;
import application.bootstrap.shoppipeline.ShopSetting;
import application.bootstrap.shoppipeline.shop.ShopGoodStruct;
import application.bootstrap.shoppipeline.shop.ShopInstance;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.chunk.ChunkInstance;
import application.bootstrap.worldpipeline.construct.ConstructHandle;
import application.bootstrap.worldpipeline.util.ConstructPlacementUtility;
import application.bootstrap.worldpipeline.util.WorldWrapUtility;
import application.bootstrap.worldpipeline.world.WorldPositionStruct;
import application.bootstrap.worldpipeline.worlditem.WorldItemInstance;
import application.bootstrap.worldpipeline.worlditem.WorldItemOrigin;
import application.bootstrap.worldpipeline.worlditem.WorldItemPlacementStruct;
import application.bootstrap.worldpipeline.worlditemmanager.WorldItemPlacementSystem;
import application.bootstrap.worldpipeline.worlditemmanager.WorldItemSpaceSystem;
import application.bootstrap.worldpipeline.worldspawn.WorldSpawnStruct;
import application.bootstrap.worldpipeline.worldstreammanager.WorldStreamManager;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.extras.Coordinate2Long;
import engine.util.mathematics.extras.Coordinate4Long;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class ShopDisplayBranch extends BranchPackage {

    /*
     * Where a shop's goods stand, for ShopManager. Every piece of furniture in the building whose item names surfaces
     * is a shelf, whoever put it there, and the goods are set along the surfaces in the order of the stock, each in the
     * first that still has room for it. A good stands upright, or lies the way it is lowest when it is much taller than
     * it is wide, turned to fit the board. The room a sold good had is left empty, so what is left never moves. A good
     * no surface has room for is kept in the back, sold only from the keeper's list. standLost() stands again whatever
     * went with a part of the world that left it and came back. The goods are put away and set out
     * again only while nobody sees, and whatever the shop owned that a customer set down elsewhere goes with them.
     */

    // Internal
    private WorldStreamManager worldStreamManager;
    private WorldItemPlacementSystem worldItemPlacementSystem;
    private WorldItemSpaceSystem worldItemSpaceSystem;
    private ItemRotationBufferSystem itemRotationBufferSystem;
    private SaveManager saveManager;

    // Shelves
    private ObjectArrayList<WorldItemInstance> shelves;
    private IntArrayList boxes;
    private IntArrayList usedLengths;

    // Scratch
    private ObjectArrayList<WorldItemInstance> itemScratch;
    private WorldItemPlacementStruct worldItemPlacementStruct;
    private int[] corner;
    private int[] extent;
    private int orientation;

    // Internal \\

    @Override
    protected void create() {

        // Shelves
        this.shelves = new ObjectArrayList<>();
        this.boxes = new IntArrayList();
        this.usedLengths = new IntArrayList();

        // Scratch
        this.itemScratch = new ObjectArrayList<>();
        this.worldItemPlacementStruct = new WorldItemPlacementStruct();
        this.corner = new int[EngineSetting.AXIS_COUNT];
        this.extent = new int[EngineSetting.AXIS_COUNT];
    }

    @Override
    protected void get() {

        // Internal
        this.worldStreamManager = get(WorldStreamManager.class);
        this.worldItemPlacementSystem = get(WorldItemPlacementSystem.class);
        this.worldItemSpaceSystem = get(WorldItemSpaceSystem.class);
        this.itemRotationBufferSystem = get(ItemRotationBufferSystem.class);
        this.saveManager = get(SaveManager.class);
    }

    // Set Out \\

    void setOut(ShopInstance shopInstance) {

        ObjectArrayList<ShopGoodStruct> goods = shopInstance.getGoods();

        collectShelves(shopInstance);

        for (int i = 0; i < goods.size(); i++)
            setOutGood(shopInstance, goods.get(i));

        shelves.clear();
    }

    private void setOutGood(ShopInstance shopInstance, ShopGoodStruct shopGoodStruct) {

        ItemDefinitionHandle itemDefinitionHandle = shopGoodStruct.getItemDefinitionHandle();

        for (int surface = 0; surface < usedLengths.size(); surface++) {

            if (!arrange(itemDefinitionHandle.getShape(), surface))
                continue;

            if (!shopGoodStruct.isSold() && worldItemSpaceSystem.fitsAt(
                    shopInstance.getWorldHandle(),
                    shopInstance.getFrameChunk(),
                    itemDefinitionHandle,
                    orientation,
                    corner[EngineSetting.AXIS_X],
                    corner[EngineSetting.AXIS_Y],
                    corner[EngineSetting.AXIS_Z],
                    worldItemPlacementStruct))
                shopGoodStruct.setWorldItemInstance(worldItemPlacementSystem.placeGood(
                        worldItemPlacementStruct, shopGoodStruct.getItemInstance()));

            return;
        }
    }

    void standLost(ShopInstance shopInstance) {

        ObjectArrayList<ShopGoodStruct> goods = shopInstance.getGoods();

        for (int i = 0; i < goods.size(); i++) {

            WorldItemInstance worldItemInstance = goods.get(i).getWorldItemInstance();

            if (worldItemInstance == null || worldItemPlacementSystem.isPlaced(worldItemInstance))
                continue;

            worldItemPlacementStruct.set(
                    worldItemInstance.getChunkCoordinate(), worldItemInstance.getPackedPosition());
            goods.get(i).setWorldItemInstance(worldItemPlacementSystem.placeGood(
                    worldItemPlacementStruct, goods.get(i).getItemInstance()));
        }
    }

    // Arrange \\

    private boolean arrange(ItemShapeStruct itemShapeStruct, int surface) {

        int upright = WorldSetting.DEFAULT_BLOCK_ORIENTATION;
        int height = getExtent(itemShapeStruct, upright, EngineSetting.AXIS_Y);
        int width = Math.max(
                getExtent(itemShapeStruct, upright, EngineSetting.AXIS_X),
                getExtent(itemShapeStruct, upright, EngineSetting.AXIS_Z));

        if (height <= width * ShopSetting.SHOP_DISPLAY_LEAN_RATIO)
            for (int spin = 0; spin < WorldSetting.CONSTRUCT_ORIENTATION_SPIN_COUNT; spin++)
                if (arrange(itemShapeStruct, surface, upright + spin))
                    return true;

        int lowest = EngineSetting.INDEX_NOT_FOUND;

        for (int turned = 0; turned < WorldSetting.ENCODED_ORIENTATION_COUNT; turned++)
            if (fitsSurface(itemShapeStruct, surface, turned) && (lowest == EngineSetting.INDEX_NOT_FOUND
                    || getExtent(itemShapeStruct, turned, EngineSetting.AXIS_Y)
                            < getExtent(itemShapeStruct, lowest, EngineSetting.AXIS_Y)))
                lowest = turned;

        return lowest != EngineSetting.INDEX_NOT_FOUND && arrange(itemShapeStruct, surface, lowest);
    }

    private boolean arrange(ItemShapeStruct itemShapeStruct, int surface, int turned) {

        if (!fitsSurface(itemShapeStruct, surface, turned))
            return false;

        int base = surface * ShopSetting.SHOP_SURFACE_BOX_STRIDE;
        int lengthAxis = resolveLengthAxis(surface);

        for (int axis = 0; axis < EngineSetting.AXIS_COUNT; axis++) {

            int room = boxes.getInt(base + EngineSetting.AXIS_COUNT + axis);
            int inset = (room - getExtent(itemShapeStruct, turned, axis)) >> 1;

            if (axis == lengthAxis)
                inset = usedLengths.getInt(surface);
            else if (axis == EngineSetting.AXIS_Y)
                inset = 0;

            corner[axis] = boxes.getInt(base + axis) + inset
                    - itemRotationBufferSystem.getShapeMin(itemShapeStruct, turned, axis);
        }

        this.orientation = turned;
        usedLengths.set(surface, usedLengths.getInt(surface)
                + getExtent(itemShapeStruct, turned, lengthAxis) + ShopSetting.SHOP_DISPLAY_GAP_SUB_VOXELS);

        return true;
    }

    private boolean fitsSurface(ItemShapeStruct itemShapeStruct, int surface, int turned) {

        int base = surface * ShopSetting.SHOP_SURFACE_BOX_STRIDE + EngineSetting.AXIS_COUNT;
        int lengthAxis = resolveLengthAxis(surface);

        for (int axis = 0; axis < EngineSetting.AXIS_COUNT; axis++) {

            int used = axis == lengthAxis ? usedLengths.getInt(surface) : 0;

            if (used + getExtent(itemShapeStruct, turned, axis) > boxes.getInt(base + axis))
                return false;
        }

        return true;
    }

    private int getExtent(ItemShapeStruct itemShapeStruct, int turned, int axis) {
        return itemRotationBufferSystem.getShapeMax(itemShapeStruct, turned, axis)
                - itemRotationBufferSystem.getShapeMin(itemShapeStruct, turned, axis) + 1;
    }

    private int resolveLengthAxis(int surface) {

        int base = surface * ShopSetting.SHOP_SURFACE_BOX_STRIDE + EngineSetting.AXIS_COUNT;

        return boxes.getInt(base + EngineSetting.AXIS_X) >= boxes.getInt(base + EngineSetting.AXIS_Z)
                ? EngineSetting.AXIS_X : EngineSetting.AXIS_Z;
    }

    // Shelves \\

    private void collectShelves(ShopInstance shopInstance) {

        shelves.clear();
        boxes.clear();
        usedLengths.clear();
        collectItems(shopInstance);

        for (int i = 0; i < itemScratch.size(); i++)
            if (itemScratch.get(i).getItemDefinitionHandle().hasSurfaces())
                addShelf(itemScratch.get(i));

        itemScratch.clear();

        for (int i = 0; i < shelves.size(); i++)
            collectSurfaces(shopInstance, shelves.get(i));
    }

    private void addShelf(WorldItemInstance worldItemInstance) {

        int place = shelves.size();

        while (place > 0 && isBefore(worldItemInstance, shelves.get(place - 1)))
            place--;

        shelves.add(place, worldItemInstance);
    }

    private static boolean isBefore(WorldItemInstance worldItemInstance, WorldItemInstance otherWorldItemInstance) {
        return worldItemInstance.getChunkCoordinate() != otherWorldItemInstance.getChunkCoordinate()
                ? worldItemInstance.getChunkCoordinate() < otherWorldItemInstance.getChunkCoordinate()
                : worldItemInstance.getPackedPosition() < otherWorldItemInstance.getPackedPosition();
    }

    private void collectSurfaces(ShopInstance shopInstance, WorldItemInstance worldItemInstance) {

        ObjectArrayList<ItemSurfaceStruct> surfaces = worldItemInstance.getItemDefinitionHandle().getSurfaces();
        long packedPosition = worldItemInstance.getPackedPosition();
        long delta = WorldWrapUtility.unwrapToGridCoordinate(
                shopInstance.getWorldHandle(), shopInstance.getFrameChunk(), worldItemInstance.getChunkCoordinate());
        int chunkSubVoxels = EngineSetting.CHUNK_SIZE * EngineSetting.SUB_VOXEL_RESOLUTION;

        corner[EngineSetting.AXIS_X] =
                Coordinate4Long.unpackX(packedPosition) + Coordinate2Long.unpackX(delta) * chunkSubVoxels;
        corner[EngineSetting.AXIS_Y] = Coordinate4Long.unpackY(packedPosition);
        corner[EngineSetting.AXIS_Z] =
                Coordinate4Long.unpackZ(packedPosition) + Coordinate2Long.unpackY(delta) * chunkSubVoxels;

        for (int i = 0; i < surfaces.size(); i++) {
            writeSurface(surfaces.get(i), Coordinate4Long.unpackW(packedPosition));
            usedLengths.add(0);
        }
    }

    private void writeSurface(ItemSurfaceStruct itemSurfaceStruct, int shelfOrientation) {

        for (int axis = 0; axis < EngineSetting.AXIS_COUNT; axis++) {

            int first = itemRotationBufferSystem.rotateCell(shelfOrientation, axis, itemSurfaceStruct.getMinX(),
                    itemSurfaceStruct.getMinY(), itemSurfaceStruct.getMinZ());
            int last = itemRotationBufferSystem.rotateCell(shelfOrientation, axis,
                    itemSurfaceStruct.getMinX() + itemSurfaceStruct.getSizeX() - 1,
                    itemSurfaceStruct.getMinY() + itemSurfaceStruct.getSizeY() - 1,
                    itemSurfaceStruct.getMinZ() + itemSurfaceStruct.getSizeZ() - 1);

            boxes.add(corner[axis] + Math.min(first, last));
            extent[axis] = Math.abs(last - first) + 1;
        }

        for (int axis = 0; axis < EngineSetting.AXIS_COUNT; axis++)
            boxes.add(extent[axis]);
    }

    // Put Away \\

    void putAway(ShopInstance shopInstance) {

        ObjectArrayList<ShopGoodStruct> goods = shopInstance.getGoods();

        for (int i = 0; i < goods.size(); i++)
            putAwayGood(goods.get(i));
    }

    void putAwayGood(ShopGoodStruct shopGoodStruct) {

        WorldItemInstance worldItemInstance = shopGoodStruct.getWorldItemInstance();

        if (worldItemInstance != null && worldItemPlacementSystem.isPlaced(worldItemInstance))
            worldItemPlacementSystem.removeItem(
                    worldStreamManager.getChunkInstance(worldItemInstance.getChunkCoordinate()), worldItemInstance);

        shopGoodStruct.setWorldItemInstance(null);
    }

    void tidy(ShopInstance shopInstance) {

        collectItems(shopInstance);

        for (int i = 0; i < itemScratch.size(); i++) {

            WorldItemInstance worldItemInstance = itemScratch.get(i);

            if (worldItemInstance.getOrigin() != WorldItemOrigin.PLACED
                    || worldItemPlacementSystem.resolveItemInstance(worldItemInstance).getOwnerIdentity()
                            != shopInstance.getIdentity())
                continue;

            worldItemPlacementSystem.removeItem(
                    worldStreamManager.getChunkInstance(worldItemInstance.getChunkCoordinate()), worldItemInstance);
            saveManager.recordItemTaken(worldItemInstance);
        }

        itemScratch.clear();
    }

    // Bounds \\

    private void collectItems(ShopInstance shopInstance) {

        WorldSpawnStruct worldSpawnStruct = shopInstance.getSite();
        ConstructHandle constructHandle = worldSpawnStruct.getConstruct();
        int turns = worldSpawnStruct.getQuarterTurns();
        int size = EngineSetting.CHUNK_SIZE;
        int minX = worldSpawnStruct.getOriginX() + ConstructPlacementUtility.resolveTurnedMinX(constructHandle, turns);
        int maxX = worldSpawnStruct.getOriginX() + ConstructPlacementUtility.resolveTurnedMaxX(constructHandle, turns);
        int minZ = worldSpawnStruct.getOriginZ() + ConstructPlacementUtility.resolveTurnedMinZ(constructHandle, turns);
        int maxZ = worldSpawnStruct.getOriginZ() + ConstructPlacementUtility.resolveTurnedMaxZ(constructHandle, turns);

        itemScratch.clear();

        for (int chunkZ = Math.floorDiv(minZ, size); chunkZ <= Math.floorDiv(maxZ, size); chunkZ++)
            for (int chunkX = Math.floorDiv(minX, size); chunkX <= Math.floorDiv(maxX, size); chunkX++) {

                ChunkInstance chunkInstance = worldStreamManager.getChunkInstance(WorldWrapUtility.wrapAroundWorld(
                        shopInstance.getWorldHandle(),
                        Coordinate2Long.add(shopInstance.getFrameChunk(), chunkX, chunkZ)));

                if (chunkInstance == null)
                    continue;

                ObjectArrayList<WorldItemInstance> items =
                        chunkInstance.getWorldItemInstancePaletteHandle().getItems();

                for (int i = 0; i < items.size(); i++)
                    if (contains(shopInstance, items.get(i)))
                        itemScratch.add(items.get(i));
            }
    }

    boolean contains(ShopInstance shopInstance, WorldItemInstance worldItemInstance) {

        float resolution = EngineSetting.SUB_VOXEL_RESOLUTION;

        return contains(
                shopInstance,
                worldItemInstance.getChunkCoordinate(),
                (worldItemInstance.getMinX() + worldItemInstance.getMaxX()) * EngineSetting.HALF / resolution,
                worldItemInstance.getMinY() / resolution,
                (worldItemInstance.getMinZ() + worldItemInstance.getMaxZ()) * EngineSetting.HALF / resolution);
    }

    boolean contains(ShopInstance shopInstance, EntityInstance entityInstance) {

        Vector3 position = entityInstance.getWorldPositionStruct().getPosition();
        Vector3 size = entityInstance.getSize();

        return entityInstance.getWorldHandle() == shopInstance.getWorldHandle() && contains(
                shopInstance,
                entityInstance.getWorldPositionStruct().getChunkCoordinate(),
                position.x + size.x * EngineSetting.HALF,
                position.y,
                position.z + size.z * EngineSetting.HALF);
    }

    private boolean contains(ShopInstance shopInstance, long chunkCoordinate, float x, float y, float z) {

        if (!shopInstance.isBuilding())
            return isNearKeeper(shopInstance, chunkCoordinate, x, z);

        return ConstructPlacementUtility.contains(
                shopInstance.getWorldHandle(), shopInstance.getSite(), shopInstance.getFrameChunk(), chunkCoordinate, x,
                y, z);
    }

    private boolean isNearKeeper(ShopInstance shopInstance, long chunkCoordinate, float x, float z) {

        WorldPositionStruct worldPositionStruct = shopInstance.getKeeper().getWorldPositionStruct();
        long delta = WorldWrapUtility.unwrapToGridCoordinate(
                shopInstance.getWorldHandle(), worldPositionStruct.getChunkCoordinate(), chunkCoordinate);
        float offsetX = Coordinate2Long.unpackX(delta) * EngineSetting.CHUNK_SIZE + x
                - worldPositionStruct.getPosition().x;
        float offsetZ = Coordinate2Long.unpackY(delta) * EngineSetting.CHUNK_SIZE + z
                - worldPositionStruct.getPosition().z;

        return offsetX * offsetX + offsetZ * offsetZ
                <= ShopSetting.SHOP_PEDDLER_REACH_BLOCKS * ShopSetting.SHOP_PEDDLER_REACH_BLOCKS;
    }
}
