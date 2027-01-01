package application.bootstrap.worldpipeline.worlditemmanager;

import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.itempipeline.ItemSetting;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import application.bootstrap.itempipeline.itemdefinition.ItemShapeStruct;
import application.bootstrap.itempipeline.itemdefinition.ItemSurfaceStruct;
import application.bootstrap.itempipeline.itemdefinition.LidClearanceStruct;
import application.bootstrap.itempipeline.itemdefinitionmanager.ItemDefinitionManager;
import application.bootstrap.itempipeline.itemrotationmanager.ItemRotationBufferSystem;
import application.bootstrap.physicspipeline.util.SubBlockSampleUtility;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.blockmanager.BlockManager;
import application.bootstrap.worldpipeline.chunk.ChunkInstance;
import application.bootstrap.worldpipeline.util.WorldWrapUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.worlditem.WorldItemCastStruct;
import application.bootstrap.worldpipeline.worlditem.WorldItemInstance;
import application.bootstrap.worldpipeline.worlditem.WorldItemInstancePaletteHandle;
import application.bootstrap.worldpipeline.worlditem.WorldItemPlacementStruct;
import application.bootstrap.worldpipeline.worldstreammanager.WorldStreamManager;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import engine.util.mathematics.extras.Coordinate2Long;
import engine.util.mathematics.extras.Coordinate4Long;
import engine.util.mathematics.extras.Direction3Vector;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class WorldItemSpaceSystem extends SystemPackage {

    /*
     * The one place world item space is queried. A placed item claims the
     * sub-voxel cells of its shape, turned by its orientation inside the
     * model grid cornered at its packed position, and carries the rough box
     * around them; an open container also claims its lid's clearance. Items
     * are found by the block their corner lies in, searched as far around a
     * block as the farthest-reaching registered item can reach.
     * fits() decides whether a shape may stand somewhere — inside the world,
     * clear of solid blocks and sub-blocks and of every claimed cell, save
     * those of an item it would replace — and
     * resolvePlacement() sets a shape flush on a face and pushes it out until
     * it fits, as resolveCornerPlacement() does from a given corner, while
     * resolveBoardPlacement() stands a thing with a spine on the board aimed
     * at, in the free room nearest the aim. isBare() decides whether anything
     * stands on a piece of furniture, which then stays where it is.
     * isRegionClaimed() keeps blocks out of items, isLidClear() decides whether
     * a container may open, collectSolidBoxes() hands movement the rough boxes
     * near an entity, collectWalkBoxes() hands pathfinding the same with every
     * door, whatever a bare hand opens, kept apart from what is in the way,
     * cast() finds the first claimed cell a ray meets, and
     * findColumnTop() tells precipitation where the highest item over a block
     * column ends. Queries read committed live palettes on the main thread
     * only, visit each candidate once by stamp, and allocate nothing;
     * resolveBounds() alone also runs on the streaming thread and touches no
     * shared state.
     */

    // Internal
    private WorldStreamManager worldStreamManager;
    private BlockManager blockManager;
    private ItemDefinitionManager itemDefinitionManager;
    private ItemRotationBufferSystem itemRotationBufferSystem;

    // Settings
    private int chunkSize;
    private int resolution;
    private int chunkSpan;
    private int subVoxelsPerSubBlock;
    private int worldTopBlock;
    private int worldTop;
    private int placementPushLimit;
    private float rayEpsilon;
    private int axisX;
    private int axisY;
    private int axisZ;

    // Query
    private int queryStamp;
    private boolean queryComplete;
    private ObjectArrayList<WorldItemInstance> candidates;
    private IntArrayList candidateOffsetX;
    private IntArrayList candidateOffsetZ;

    // Open Containers
    private ObjectArrayList<WorldItemInstance> openContainers;
    private IntArrayList openOffsetX;
    private IntArrayList openOffsetZ;

    // Scratch
    private int[] boundsMin;
    private int[] boundsMax;
    private int[] cornerScratch;
    private int[] anchorScratch;
    private int[] boardMin;
    private int[] boardSize;
    private int[] boardCorner;
    private int[] faceScratch;
    private boolean[] solidScratch;
    private int[] solidOrigin;
    private int[] solidSpan;
    private float[] rayOrigin;
    private float[] rayDirection;
    private int[] cellScratch;
    private int[] stepScratch;
    private float[] tMaxScratch;
    private float[] tDeltaScratch;

    // Internal \\

    @Override
    protected void create() {

        // Settings
        this.chunkSize = EngineSetting.CHUNK_SIZE;
        this.resolution = EngineSetting.SUB_VOXEL_RESOLUTION;
        this.chunkSpan = chunkSize * resolution;
        this.subVoxelsPerSubBlock = resolution / EngineSetting.SUB_BLOCK_DIVISIONS;
        this.worldTopBlock = EngineSetting.WORLD_HEIGHT * chunkSize;
        this.worldTop = worldTopBlock * resolution;
        this.placementPushLimit = ItemSetting.ITEM_PLACEMENT_PUSH_LIMIT;
        this.rayEpsilon = ItemSetting.ITEM_RAY_EPSILON;
        this.axisX = EngineSetting.AXIS_X;
        this.axisY = EngineSetting.AXIS_Y;
        this.axisZ = EngineSetting.AXIS_Z;

        // Query
        this.candidates = new ObjectArrayList<>();
        this.candidateOffsetX = new IntArrayList();
        this.candidateOffsetZ = new IntArrayList();

        // Open Containers
        this.openContainers = new ObjectArrayList<>();
        this.openOffsetX = new IntArrayList();
        this.openOffsetZ = new IntArrayList();

        // Scratch
        this.boundsMin = new int[EngineSetting.AXIS_COUNT];
        this.boundsMax = new int[EngineSetting.AXIS_COUNT];
        this.cornerScratch = new int[EngineSetting.AXIS_COUNT];
        this.anchorScratch = new int[EngineSetting.AXIS_COUNT];
        this.boardMin = new int[EngineSetting.AXIS_COUNT];
        this.boardSize = new int[EngineSetting.AXIS_COUNT];
        this.boardCorner = new int[EngineSetting.AXIS_COUNT];
        this.faceScratch = new int[EngineSetting.AXIS_COUNT];
        this.solidSpan = new int[EngineSetting.AXIS_COUNT];
        this.solidOrigin = new int[EngineSetting.AXIS_COUNT];
        this.solidScratch = new boolean[countSolidCells()];
        this.rayOrigin = new float[EngineSetting.AXIS_COUNT];
        this.rayDirection = new float[EngineSetting.AXIS_COUNT];
        this.cellScratch = new int[EngineSetting.AXIS_COUNT];
        this.stepScratch = new int[EngineSetting.AXIS_COUNT];
        this.tMaxScratch = new float[EngineSetting.AXIS_COUNT];
        this.tDeltaScratch = new float[EngineSetting.AXIS_COUNT];
    }

    @Override
    protected void get() {

        // Internal
        this.worldStreamManager = get(WorldStreamManager.class);
        this.blockManager = get(BlockManager.class);
        this.itemDefinitionManager = get(ItemDefinitionManager.class);
        this.itemRotationBufferSystem = get(ItemRotationBufferSystem.class);
    }

    private int countSolidCells() {

        int modelSize = GeometrySetting.SUB_VOXEL_MAX_MODEL_BLOCKS * resolution;
        int span = (WorldSetting.WORLD_ITEM_SHAPE_REACH_MODELS * modelSize - resolution) / subVoxelsPerSubBlock + 1;

        return span * span * span;
    }

    // Bounds \\

    public void resolveBounds(WorldItemInstance worldItemInstance) {

        ItemShapeStruct itemShapeStruct = worldItemInstance.getItemDefinitionHandle().getShape();
        long packed = worldItemInstance.getPackedPosition();
        int orientation = Coordinate4Long.unpackW(packed);
        int cornerX = Coordinate4Long.unpackX(packed);
        int cornerY = Coordinate4Long.unpackY(packed);
        int cornerZ = Coordinate4Long.unpackZ(packed);

        worldItemInstance.setBounds(
                cornerX + rotateShapeMin(itemShapeStruct, orientation, axisX),
                cornerY + rotateShapeMin(itemShapeStruct, orientation, axisY),
                cornerZ + rotateShapeMin(itemShapeStruct, orientation, axisZ),
                cornerX + rotateShapeMax(itemShapeStruct, orientation, axisX) + 1,
                cornerY + rotateShapeMax(itemShapeStruct, orientation, axisY) + 1,
                cornerZ + rotateShapeMax(itemShapeStruct, orientation, axisZ) + 1);
    }

    private void resolveShapeBounds(ItemShapeStruct itemShapeStruct, int orientation, int[] corner) {
        for (int axis = 0; axis < EngineSetting.AXIS_COUNT; axis++) {
            boundsMin[axis] = corner[axis] + rotateShapeMin(itemShapeStruct, orientation, axis);
            boundsMax[axis] = corner[axis] + rotateShapeMax(itemShapeStruct, orientation, axis) + 1;
        }
    }

    private int rotateShapeMin(ItemShapeStruct itemShapeStruct, int orientation, int axis) {
        return itemRotationBufferSystem.getShapeMin(itemShapeStruct, orientation, axis);
    }

    private int rotateShapeMax(ItemShapeStruct itemShapeStruct, int orientation, int axis) {
        return itemRotationBufferSystem.getShapeMax(itemShapeStruct, orientation, axis);
    }

    private void resolveClearanceBounds(LidClearanceStruct lidClearanceStruct, int orientation, int[] corner) {
        for (int axis = 0; axis < EngineSetting.AXIS_COUNT; axis++) {

            int first = itemRotationBufferSystem.rotateCell(
                    orientation, axis, lidClearanceStruct.getMinX(), lidClearanceStruct.getMinY(),
                    lidClearanceStruct.getMinZ());
            int last = itemRotationBufferSystem.rotateCell(
                    orientation, axis, lidClearanceStruct.getMaxX(), lidClearanceStruct.getMaxY(),
                    lidClearanceStruct.getMaxZ());

            boundsMin[axis] = corner[axis] + Math.min(first, last);
            boundsMax[axis] = corner[axis] + Math.max(first, last) + 1;
        }
    }

    // Fit \\

    public boolean fits(
            WorldHandle worldHandle,
            long frameChunk,
            ItemDefinitionHandle itemDefinitionHandle,
            int orientation,
            int cornerX,
            int cornerY,
            int cornerZ,
            WorldItemInstance worldItemInstance) {

        ItemShapeStruct itemShapeStruct = itemDefinitionHandle.getShape();

        cornerScratch[axisX] = cornerX;
        cornerScratch[axisY] = cornerY;
        cornerScratch[axisZ] = cornerZ;
        resolveShapeBounds(itemShapeStruct, orientation, cornerScratch);

        if (boundsMin[axisY] < 0 || boundsMax[axisY] > worldTop)
            return false;

        if (!gatherBounds(worldHandle, frameChunk))
            return false;

        sampleSolidSubBlocks(frameChunk);

        for (int i = 0; i < itemShapeStruct.getCellCount(); i++) {

            int gridX = itemShapeStruct.getOffsetX() + itemShapeStruct.getCellX(i);
            int gridY = itemShapeStruct.getOffsetY() + itemShapeStruct.getCellY(i);
            int gridZ = itemShapeStruct.getOffsetZ() + itemShapeStruct.getCellZ(i);

            int x = cornerX + itemRotationBufferSystem.rotateCell(orientation, axisX, gridX, gridY, gridZ);
            int y = cornerY + itemRotationBufferSystem.rotateCell(orientation, axisY, gridX, gridY, gridZ);
            int z = cornerZ + itemRotationBufferSystem.rotateCell(orientation, axisZ, gridX, gridY, gridZ);

            if (isSampledSolid(x, y, z) || isCellTaken(x, y, z, worldItemInstance))
                return false;
        }

        return true;
    }

    public boolean fitsAt(
            WorldHandle worldHandle,
            long frameChunk,
            ItemDefinitionHandle itemDefinitionHandle,
            int orientation,
            int cornerX,
            int cornerY,
            int cornerZ,
            WorldItemPlacementStruct worldItemPlacementStruct) {

        if (!fits(worldHandle, frameChunk, itemDefinitionHandle, orientation, cornerX, cornerY, cornerZ, null))
            return false;

        writeCorner(worldHandle, frameChunk, orientation, cornerX, cornerY, cornerZ, worldItemPlacementStruct);

        return true;
    }

    public boolean isRegionLoaded(
            WorldHandle worldHandle,
            long frameChunk,
            int minX,
            int minY,
            int minZ,
            int maxX,
            int maxY,
            int maxZ) {

        boundsMin[axisX] = minX * resolution;
        boundsMin[axisY] = Math.max(minY, 0) * resolution;
        boundsMin[axisZ] = minZ * resolution;
        boundsMax[axisX] = maxX * resolution;
        boundsMax[axisY] = Math.min(maxY, worldTopBlock) * resolution;
        boundsMax[axisZ] = maxZ * resolution;

        return gatherBounds(worldHandle, frameChunk);
    }

    // Placement \\

    public boolean resolvePlacement(
            WorldHandle worldHandle,
            long frameChunk,
            ItemDefinitionHandle itemDefinitionHandle,
            int orientation,
            int anchorX,
            int anchorY,
            int anchorZ,
            Direction3Vector face,
            WorldItemPlacementStruct worldItemPlacementStruct) {

        ItemShapeStruct itemShapeStruct = itemDefinitionHandle.getShape();

        anchorScratch[axisX] = anchorX;
        anchorScratch[axisY] = anchorY;
        anchorScratch[axisZ] = anchorZ;
        faceScratch[axisX] = face.x;
        faceScratch[axisY] = face.y;
        faceScratch[axisZ] = face.z;

        for (int axis = 0; axis < EngineSetting.AXIS_COUNT; axis++)
            cornerScratch[axis] = itemRotationBufferSystem.resolveFlushCorner(
                    itemShapeStruct, orientation, axis, anchorScratch[axis], faceScratch[axis]);

        return resolveCornerPlacement(
                worldHandle,
                frameChunk,
                itemDefinitionHandle,
                orientation,
                cornerScratch[axisX],
                cornerScratch[axisY],
                cornerScratch[axisZ],
                face,
                worldItemPlacementStruct);
    }

    public boolean resolveBoardPlacement(
            WorldHandle worldHandle,
            WorldItemCastStruct worldItemCastStruct,
            ItemDefinitionHandle itemDefinitionHandle,
            WorldItemPlacementStruct worldItemPlacementStruct) {

        WorldItemInstance worldItemInstance = worldItemCastStruct.getWorldItemInstance();
        long packed = worldItemInstance.getPackedPosition();
        int hostOrientation = Coordinate4Long.unpackW(packed);

        cornerScratch[axisX] = Coordinate4Long.unpackX(packed);
        cornerScratch[axisY] = Coordinate4Long.unpackY(packed);
        cornerScratch[axisZ] = Coordinate4Long.unpackZ(packed);
        anchorScratch[axisX] = worldItemCastStruct.getAnchorX();
        anchorScratch[axisY] = worldItemCastStruct.getAnchorY();
        anchorScratch[axisZ] = worldItemCastStruct.getAnchorZ();

        if (!itemRotationBufferSystem.findBoard(
                worldItemInstance.getItemDefinitionHandle(), hostOrientation, cornerScratch, anchorScratch, boardMin,
                boardSize))
            return false;

        int orientation = itemRotationBufferSystem.getSpineOrientation(hostOrientation);
        int steps = boardSize[itemRotationBufferSystem.getSurfaceLengthAxis(boardSize)]
                * EngineSetting.HALVES_PER_WHOLE;

        for (int step = 0; step < steps; step++)
            if (itemRotationBufferSystem.resolveBoardCorner(
                    itemDefinitionHandle.getShape(), orientation, boardMin, boardSize, anchorScratch, step, boardCorner)
                    && fitsAt(
                            worldHandle, worldItemCastStruct.getChunkCoordinate(), itemDefinitionHandle, orientation,
                            boardCorner[axisX], boardCorner[axisY], boardCorner[axisZ], worldItemPlacementStruct))
                return true;

        return false;
    }

    public boolean resolveCornerPlacement(
            WorldHandle worldHandle,
            long frameChunk,
            ItemDefinitionHandle itemDefinitionHandle,
            int orientation,
            int baseX,
            int baseY,
            int baseZ,
            Direction3Vector push,
            WorldItemPlacementStruct worldItemPlacementStruct) {

        for (int step = 0; step <= placementPushLimit; step++) {

            int cornerX = baseX + push.x * step;
            int cornerY = baseY + push.y * step;
            int cornerZ = baseZ + push.z * step;

            if (!fits(worldHandle, frameChunk, itemDefinitionHandle, orientation, cornerX, cornerY, cornerZ, null))
                continue;

            writeCorner(worldHandle, frameChunk, orientation, cornerX, cornerY, cornerZ, worldItemPlacementStruct);
            return true;
        }

        writeCorner(worldHandle, frameChunk, orientation, baseX, baseY, baseZ, worldItemPlacementStruct);

        return false;
    }

    private void writeCorner(
            WorldHandle worldHandle,
            long frameChunk,
            int orientation,
            int cornerX,
            int cornerY,
            int cornerZ,
            WorldItemPlacementStruct worldItemPlacementStruct) {

        int chunkOffsetX = Math.floorDiv(cornerX, chunkSpan);
        int chunkOffsetZ = Math.floorDiv(cornerZ, chunkSpan);

        worldItemPlacementStruct.set(
                WorldWrapUtility.wrapAroundWorld(worldHandle,
                Coordinate2Long.add(frameChunk, chunkOffsetX, chunkOffsetZ)),
                Coordinate4Long.pack(
                        Math.floorMod(cornerX, chunkSpan),
                        cornerY,
                        Math.floorMod(cornerZ, chunkSpan),
                        orientation));
    }

    // Blocks \\

    public boolean isRegionClaimed(
            WorldHandle worldHandle,
            long frameChunk,
            int minX,
            int minY,
            int minZ,
            int maxX,
            int maxY,
            int maxZ) {

        boundsMin[axisX] = minX;
        boundsMin[axisY] = minY;
        boundsMin[axisZ] = minZ;
        boundsMax[axisX] = maxX;
        boundsMax[axisY] = maxY;
        boundsMax[axisZ] = maxZ;

        if (!gatherBounds(worldHandle, frameChunk))
            return true;

        if (candidates.isEmpty() && openContainers.isEmpty())
            return false;

        for (int z = minZ; z < maxZ; z++)
            for (int y = minY; y < maxY; y++)
                for (int x = minX; x < maxX; x++)
                    if (isCellTaken(x, y, z, null))
                        return true;

        return false;
    }

    public boolean isBare(WorldHandle worldHandle, WorldItemInstance worldItemInstance) {

        ObjectArrayList<ItemSurfaceStruct> surfaces = worldItemInstance.getItemDefinitionHandle().getSurfaces();
        long packed = worldItemInstance.getPackedPosition();

        for (int i = 0; i < surfaces.size(); i++) {

            cornerScratch[axisX] = Coordinate4Long.unpackX(packed);
            cornerScratch[axisY] = Coordinate4Long.unpackY(packed);
            cornerScratch[axisZ] = Coordinate4Long.unpackZ(packed);
            itemRotationBufferSystem.resolveSurface(
                    surfaces.get(i), Coordinate4Long.unpackW(packed), cornerScratch, boardMin, boardSize);

            if (isRegionClaimed(
                    worldHandle,
                    worldItemInstance.getChunkCoordinate(),
                    boardMin[axisX],
                    boardMin[axisY],
                    boardMin[axisZ],
                    boardMin[axisX] + boardSize[axisX],
                    boardMin[axisY] + 1,
                    boardMin[axisZ] + boardSize[axisZ]))
                return false;
        }

        return true;
    }

    // Lid \\

    public boolean isLidClear(WorldItemInstance worldItemInstance) {

        LidClearanceStruct lidClearanceStruct =
                worldItemInstance.getItemDefinitionHandle().getContainerSpace().getLidClearance();

        if (lidClearanceStruct.isEmpty())
            return true;

        long frameChunk = worldItemInstance.getChunkCoordinate();
        ChunkInstance chunkInstance = worldStreamManager.getChunkInstance(frameChunk);

        if (chunkInstance == null)
            return false;

        long packed = worldItemInstance.getPackedPosition();
        int orientation = Coordinate4Long.unpackW(packed);
        int cornerX = Coordinate4Long.unpackX(packed);
        int cornerY = Coordinate4Long.unpackY(packed);
        int cornerZ = Coordinate4Long.unpackZ(packed);

        cornerScratch[axisX] = cornerX;
        cornerScratch[axisY] = cornerY;
        cornerScratch[axisZ] = cornerZ;
        resolveClearanceBounds(lidClearanceStruct, orientation, cornerScratch);

        if (!gatherBounds(chunkInstance.getWorldHandle(), frameChunk))
            return false;

        for (int i = 0; i < lidClearanceStruct.getCellCount(); i++) {

            int gridX = lidClearanceStruct.getCellX(i);
            int gridY = lidClearanceStruct.getCellY(i);
            int gridZ = lidClearanceStruct.getCellZ(i);

            int x = cornerX + itemRotationBufferSystem.rotateCell(orientation, axisX, gridX, gridY, gridZ);
            int y = cornerY + itemRotationBufferSystem.rotateCell(orientation, axisY, gridX, gridY, gridZ);
            int z = cornerZ + itemRotationBufferSystem.rotateCell(orientation, axisZ, gridX, gridY, gridZ);

            if (isSolid(frameChunk, x, y, z) || isCellTaken(x, y, z, worldItemInstance))
                return false;
        }

        return true;
    }

    public void setOpen(WorldItemInstance worldItemInstance, boolean open) {

        if (!open) {
            openContainers.remove(worldItemInstance);
            return;
        }

        if (!openContainers.contains(worldItemInstance))
            openContainers.add(worldItemInstance);
    }

    // Collision \\

    public void collectSolidBoxes(
            WorldHandle worldHandle,
            long frameChunk,
            float minX,
            float minY,
            float minZ,
            float maxX,
            float maxY,
            float maxZ,
            FloatArrayList out) {

        out.clear();
        collectSolids(worldHandle, frameChunk, minX, minY, minZ, maxX, maxY, maxZ);

        for (int i = 0; i < candidates.size(); i++)
            if (!candidates.get(i).isAjar())
                addSolidBox(i, minX, minY, minZ, maxX, maxY, maxZ, out);
    }

    public void collectWalkBoxes(
            WorldHandle worldHandle,
            long frameChunk,
            float minX,
            float minY,
            float minZ,
            float maxX,
            float maxY,
            float maxZ,
            FloatArrayList out,
            ObjectArrayList<WorldItemInstance> doors,
            FloatArrayList doorBoxes) {

        out.clear();
        doors.clear();
        doorBoxes.clear();
        collectSolids(worldHandle, frameChunk, minX, minY, minZ, maxX, maxY, maxZ);

        for (int i = 0; i < candidates.size(); i++)
            if (candidates.get(i).getItemDefinitionHandle().getHandAction() == null)
                addSolidBox(i, minX, minY, minZ, maxX, maxY, maxZ, out);
            else if (addSolidBox(i, minX, minY, minZ, maxX, maxY, maxZ, doorBoxes))
                doors.add(candidates.get(i));
    }

    private void collectSolids(
            WorldHandle worldHandle,
            long frameChunk,
            float minX,
            float minY,
            float minZ,
            float maxX,
            float maxY,
            float maxZ) {

        beginQuery(worldHandle, frameChunk);
        collect(
                worldHandle,
                frameChunk,
                (int) Math.floor(minX),
                (int) Math.floor(minY),
                (int) Math.floor(minZ),
                (int) Math.floor(maxX),
                (int) Math.floor(maxY),
                (int) Math.floor(maxZ));
    }

    private boolean addSolidBox(
            int candidate,
            float minX,
            float minY,
            float minZ,
            float maxX,
            float maxY,
            float maxZ,
            FloatArrayList out) {

        WorldItemInstance worldItemInstance = candidates.get(candidate);

        if (!worldItemInstance.getItemDefinitionHandle().isSolid())
            return false;

        float boxMinX = (worldItemInstance.getMinX() + candidateOffsetX.getInt(candidate)) / (float) resolution;
        float boxMinY = worldItemInstance.getMinY() / (float) resolution;
        float boxMinZ = (worldItemInstance.getMinZ() + candidateOffsetZ.getInt(candidate)) / (float) resolution;
        float boxMaxX = (worldItemInstance.getMaxX() + candidateOffsetX.getInt(candidate)) / (float) resolution;
        float boxMaxY = worldItemInstance.getMaxY() / (float) resolution;
        float boxMaxZ = (worldItemInstance.getMaxZ() + candidateOffsetZ.getInt(candidate)) / (float) resolution;

        if (boxMaxX <= minX || boxMinX >= maxX
                || boxMaxY <= minY || boxMinY >= maxY
                || boxMaxZ <= minZ || boxMinZ >= maxZ)
            return false;

        out.add(boxMinX);
        out.add(boxMinY);
        out.add(boxMinZ);
        out.add(boxMaxX);
        out.add(boxMaxY);
        out.add(boxMaxZ);

        return true;
    }

    // Cast \\

    public void cast(
            WorldHandle worldHandle,
            long frameChunk,
            Vector3 origin,
            Vector3 direction,
            float maxDistance,
            WorldItemCastStruct worldItemCastStruct) {

        worldItemCastStruct.setHit(false);
        beginQuery(worldHandle, frameChunk);

        int blockX = (int) Math.floor(origin.x);
        int blockY = (int) Math.floor(origin.y);
        int blockZ = (int) Math.floor(origin.z);

        int stepX = direction.x > 0 ? 1 : (direction.x < 0 ? -1 : 0);
        int stepY = direction.y > 0 ? 1 : (direction.y < 0 ? -1 : 0);
        int stepZ = direction.z > 0 ? 1 : (direction.z < 0 ? -1 : 0);

        float tDeltaX = stepX != 0 ? Math.abs(1f / direction.x) : Float.MAX_VALUE;
        float tDeltaY = stepY != 0 ? Math.abs(1f / direction.y) : Float.MAX_VALUE;
        float tDeltaZ = stepZ != 0 ? Math.abs(1f / direction.z) : Float.MAX_VALUE;

        float tMaxX = resolveFirstCrossing(origin.x, direction.x, blockX, stepX);
        float tMaxY = resolveFirstCrossing(origin.y, direction.y, blockY, stepY);
        float tMaxZ = resolveFirstCrossing(origin.z, direction.z, blockZ, stepZ);

        float reach = maxDistance;
        float t = 0f;
        int tested = 0;

        while (t < reach) {

            collect(worldHandle, frameChunk, blockX, blockY, blockZ, blockX, blockY, blockZ);

            for (; tested < candidates.size(); tested++)
                reach = castCandidate(tested, origin, direction, reach, worldItemCastStruct);

            if (tMaxX < tMaxY && tMaxX < tMaxZ) {
                t = tMaxX;
                blockX += stepX;
                tMaxX += tDeltaX;
            } else if (tMaxY < tMaxZ) {
                t = tMaxY;
                blockY += stepY;
                tMaxY += tDeltaY;
            } else {
                t = tMaxZ;
                blockZ += stepZ;
                tMaxZ += tDeltaZ;
            }
        }
    }

    private float resolveFirstCrossing(float origin, float direction, int block, int step) {

        if (step > 0)
            return (block + 1 - origin) / direction;

        if (step < 0)
            return (origin - block) / -direction;

        return Float.MAX_VALUE;
    }

    private float castCandidate(
            int index,
            Vector3 origin,
            Vector3 direction,
            float reach,
            WorldItemCastStruct worldItemCastStruct) {

        WorldItemInstance worldItemInstance = candidates.get(index);

        rayOrigin[axisX] = origin.x * resolution - candidateOffsetX.getInt(index);
        rayOrigin[axisY] = origin.y * resolution;
        rayOrigin[axisZ] = origin.z * resolution - candidateOffsetZ.getInt(index);
        rayDirection[axisX] = direction.x * resolution;
        rayDirection[axisY] = direction.y * resolution;
        rayDirection[axisZ] = direction.z * resolution;

        boundsMin[axisX] = worldItemInstance.getMinX();
        boundsMin[axisY] = worldItemInstance.getMinY();
        boundsMin[axisZ] = worldItemInstance.getMinZ();
        boundsMax[axisX] = worldItemInstance.getMaxX();
        boundsMax[axisY] = worldItemInstance.getMaxY();
        boundsMax[axisZ] = worldItemInstance.getMaxZ();

        float near = 0f;
        float far = reach;
        int faceAxis = EngineSetting.INDEX_NOT_FOUND;

        for (int axis = 0; axis < EngineSetting.AXIS_COUNT; axis++) {

            if (rayDirection[axis] == 0f) {

                if (rayOrigin[axis] < boundsMin[axis] || rayOrigin[axis] >= boundsMax[axis])
                    return reach;

                continue;
            }

            float first = (boundsMin[axis] - rayOrigin[axis]) / rayDirection[axis];
            float second = (boundsMax[axis] - rayOrigin[axis]) / rayDirection[axis];
            float enter = Math.min(first, second);

            if (enter > near) {
                near = enter;
                faceAxis = axis;
            }

            far = Math.min(far, Math.max(first, second));
        }

        if (near > far)
            return reach;

        for (int axis = 0; axis < EngineSetting.AXIS_COUNT; axis++) {

            int cell = (int) Math.floor(rayOrigin[axis] + rayDirection[axis] * (near + rayEpsilon));

            cellScratch[axis] = Math.max(boundsMin[axis], Math.min(boundsMax[axis] - 1, cell));
            stepScratch[axis] = rayDirection[axis] > 0 ? 1 : (rayDirection[axis] < 0 ? -1 : 0);
            tDeltaScratch[axis] = stepScratch[axis] != 0 ? Math.abs(1f / rayDirection[axis]) : Float.MAX_VALUE;

            if (stepScratch[axis] > 0)
                tMaxScratch[axis] = (cellScratch[axis] + 1 - rayOrigin[axis]) / rayDirection[axis];
            else if (stepScratch[axis] < 0)
                tMaxScratch[axis] = (cellScratch[axis] - rayOrigin[axis]) / rayDirection[axis];
            else
                tMaxScratch[axis] = Float.MAX_VALUE;
        }

        float t = near;

        while (true) {

            if (faceAxis != EngineSetting.INDEX_NOT_FOUND
                    && claimsCell(worldItemInstance, cellScratch[axisX], cellScratch[axisY], cellScratch[axisZ])) {
                writeHit(worldItemInstance, t, faceAxis, worldItemCastStruct);
                return t;
            }

            int axis = tMaxScratch[axisX] < tMaxScratch[axisY]
                    ? (tMaxScratch[axisX] < tMaxScratch[axisZ] ? axisX : axisZ)
                    : (tMaxScratch[axisY] < tMaxScratch[axisZ] ? axisY : axisZ);

            t = tMaxScratch[axis];

            if (t >= reach || t > far)
                return reach;

            cellScratch[axis] += stepScratch[axis];
            tMaxScratch[axis] += tDeltaScratch[axis];
            faceAxis = axis;

            if (cellScratch[axis] < boundsMin[axis] || cellScratch[axis] >= boundsMax[axis])
                return reach;
        }
    }

    private void writeHit(
            WorldItemInstance worldItemInstance,
            float distance,
            int faceAxis,
            WorldItemCastStruct worldItemCastStruct) {

        int normal = rayDirection[faceAxis] > 0 ? -1 : 1;
        Direction3Vector face = faceAxis == axisX
                ? Direction3Vector.getDirectionX(normal)
                : faceAxis == axisY
                        ? Direction3Vector.getDirectionY(normal)
                        : Direction3Vector.getDirectionZ(normal);

        worldItemCastStruct.setHit(true);
        worldItemCastStruct.setDistance(distance);
        worldItemCastStruct.setWorldItemInstance(worldItemInstance);
        worldItemCastStruct.setHitFace(face);
        worldItemCastStruct.setChunkCoordinate(worldItemInstance.getChunkCoordinate());
        worldItemCastStruct.setAnchor(
                cellScratch[axisX] + face.x,
                cellScratch[axisY] + face.y,
                cellScratch[axisZ] + face.z);
    }

    // Precipitation \\

    public int findColumnTop(WorldHandle worldHandle, long chunkCoordinate, int blockX, int blockZ) {

        int top = 0;
        int columnMinX = blockX * resolution;
        int columnMinZ = blockZ * resolution;
        int reachBefore = itemDefinitionManager.getMaxReachBefore();
        int reachAfter = itemDefinitionManager.getMaxReachAfter();

        for (int cornerZ = blockZ - reachAfter; cornerZ <= blockZ + reachBefore; cornerZ++)
            for (int cornerX = blockX - reachAfter; cornerX <= blockX + reachBefore; cornerX++) {

                int chunkOffsetX = Math.floorDiv(cornerX, chunkSize);
                int chunkOffsetZ = Math.floorDiv(cornerZ, chunkSize);
                WorldItemInstancePaletteHandle worldItemInstancePaletteHandle = findCommittedPalette(
                        worldHandle, chunkCoordinate, chunkOffsetX, chunkOffsetZ);

                if (worldItemInstancePaletteHandle == null)
                    continue;

                ObjectArrayList<WorldItemInstance> items = worldItemInstancePaletteHandle.getItemsAtColumn(
                        Math.floorMod(cornerX, chunkSize), Math.floorMod(cornerZ, chunkSize));

                if (items == null)
                    continue;

                int offsetX = chunkOffsetX * chunkSpan;
                int offsetZ = chunkOffsetZ * chunkSpan;

                for (int i = 0; i < items.size(); i++) {

                    WorldItemInstance worldItemInstance = items.get(i);

                    if (worldItemInstance.getMinX() + offsetX >= columnMinX + resolution
                            || worldItemInstance.getMaxX() + offsetX <= columnMinX
                            || worldItemInstance.getMinZ() + offsetZ >= columnMinZ + resolution
                            || worldItemInstance.getMaxZ() + offsetZ <= columnMinZ)
                        continue;

                    top = Math.max(top, worldItemInstance.getMaxY());
                }
            }

        return top;
    }

    // Query \\

    private void beginQuery(WorldHandle worldHandle, long frameChunk) {

        queryStamp++;
        queryComplete = true;
        candidates.clear();
        candidateOffsetX.clear();
        candidateOffsetZ.clear();
        openOffsetX.clear();
        openOffsetZ.clear();

        for (int i = 0; i < openContainers.size(); i++) {

            long chunkCoordinate = openContainers.get(i).getChunkCoordinate();

            openOffsetX.add(chunkSpan * (int) WorldWrapUtility.wrappedDeltaX(
                    worldHandle, Coordinate2Long.unpackX(chunkCoordinate), Coordinate2Long.unpackX(frameChunk)));
            openOffsetZ.add(chunkSpan * (int) WorldWrapUtility.wrappedDeltaZ(
                    worldHandle, Coordinate2Long.unpackY(chunkCoordinate), Coordinate2Long.unpackY(frameChunk)));
        }
    }

    private boolean gatherBounds(WorldHandle worldHandle, long frameChunk) {

        beginQuery(worldHandle, frameChunk);
        collect(
                worldHandle,
                frameChunk,
                Math.floorDiv(boundsMin[axisX], resolution),
                Math.floorDiv(boundsMin[axisY], resolution),
                Math.floorDiv(boundsMin[axisZ], resolution),
                Math.floorDiv(boundsMax[axisX] - 1, resolution),
                Math.floorDiv(boundsMax[axisY] - 1, resolution),
                Math.floorDiv(boundsMax[axisZ] - 1, resolution));
        keepWithinBounds();

        return queryComplete;
    }

    private void keepWithinBounds() {

        int kept = 0;

        for (int i = 0; i < candidates.size(); i++) {

            WorldItemInstance worldItemInstance = candidates.get(i);
            int offsetX = candidateOffsetX.getInt(i);
            int offsetZ = candidateOffsetZ.getInt(i);

            if (worldItemInstance.getMinX() + offsetX >= boundsMax[axisX]
                    || worldItemInstance.getMaxX() + offsetX <= boundsMin[axisX]
                    || worldItemInstance.getMinY() >= boundsMax[axisY]
                    || worldItemInstance.getMaxY() <= boundsMin[axisY]
                    || worldItemInstance.getMinZ() + offsetZ >= boundsMax[axisZ]
                    || worldItemInstance.getMaxZ() + offsetZ <= boundsMin[axisZ])
                continue;

            candidates.set(kept, worldItemInstance);
            candidateOffsetX.set(kept, offsetX);
            candidateOffsetZ.set(kept++, offsetZ);
        }

        candidates.size(kept);
        candidateOffsetX.size(kept);
        candidateOffsetZ.size(kept);
    }

    private void collect(
            WorldHandle worldHandle,
            long frameChunk,
            int minBlockX,
            int minBlockY,
            int minBlockZ,
            int maxBlockX,
            int maxBlockY,
            int maxBlockZ) {

        int reachBefore = itemDefinitionManager.getMaxReachBefore();
        int reachAfter = itemDefinitionManager.getMaxReachAfter();
        int firstX = minBlockX - reachAfter;
        int firstZ = minBlockZ - reachAfter;
        int lastX = maxBlockX + reachBefore;
        int lastZ = maxBlockZ + reachBefore;
        int firstY = Math.max(minBlockY - reachAfter, 0);
        int lastY = Math.min(maxBlockY + reachBefore, worldTopBlock - 1);

        if (firstY > lastY)
            return;

        for (int chunkOffsetZ = Math.floorDiv(firstZ, chunkSize);
                chunkOffsetZ <= Math.floorDiv(lastZ, chunkSize);
                chunkOffsetZ++)
            for (int chunkOffsetX = Math.floorDiv(firstX, chunkSize);
                    chunkOffsetX <= Math.floorDiv(lastX, chunkSize);
                    chunkOffsetX++) {

                WorldItemInstancePaletteHandle worldItemInstancePaletteHandle = findCommittedPalette(
                        worldHandle, frameChunk, chunkOffsetX, chunkOffsetZ);

                if (worldItemInstancePaletteHandle == null) {
                    queryComplete = false;
                    continue;
                }

                if (worldItemInstancePaletteHandle.isEmpty())
                    continue;

                int baseX = chunkOffsetX * chunkSize;
                int baseZ = chunkOffsetZ * chunkSize;
                int fromX = Math.max(firstX - baseX, 0);
                int toX = Math.min(lastX - baseX, chunkSize - 1);
                int fromZ = Math.max(firstZ - baseZ, 0);
                int toZ = Math.min(lastZ - baseZ, chunkSize - 1);

                for (int blockZ = fromZ; blockZ <= toZ; blockZ++)
                    for (int blockX = fromX; blockX <= toX; blockX++)
                        for (int blockY = firstY; blockY <= lastY; blockY++)
                            addCandidates(
                                    worldItemInstancePaletteHandle.getItemsAtBlock(blockX, blockY, blockZ),
                                    chunkOffsetX * chunkSpan,
                                    chunkOffsetZ * chunkSpan);
            }
    }

    private void addCandidates(ObjectArrayList<WorldItemInstance> items, int offsetX, int offsetZ) {

        if (items == null)
            return;

        for (int i = 0; i < items.size(); i++) {

            WorldItemInstance worldItemInstance = items.get(i);

            if (!worldItemInstance.visit(queryStamp))
                continue;

            candidates.add(worldItemInstance);
            candidateOffsetX.add(offsetX);
            candidateOffsetZ.add(offsetZ);
        }
    }

    private WorldItemInstancePaletteHandle findCommittedPalette(
            WorldHandle worldHandle,
            long frameChunk,
            int chunkOffsetX,
            int chunkOffsetZ) {

        long chunkCoordinate = WorldWrapUtility.wrapAroundWorld(
                worldHandle, Coordinate2Long.add(frameChunk, chunkOffsetX, chunkOffsetZ));
        ChunkInstance chunkInstance = worldStreamManager.getChunkInstance(chunkCoordinate);

        if (chunkInstance == null || !chunkInstance.getWorldItemInstancePaletteHandle().isCommitted())
            return null;

        return chunkInstance.getWorldItemInstancePaletteHandle();
    }

    // Cells \\

    private boolean isCellTaken(int x, int y, int z, WorldItemInstance ignoredWorldItemInstance) {

        for (int i = 0; i < candidates.size(); i++) {

            WorldItemInstance worldItemInstance = candidates.get(i);

            if (worldItemInstance != ignoredWorldItemInstance
                    && claimsCell(worldItemInstance, x - candidateOffsetX.getInt(i), y, z - candidateOffsetZ.getInt(i)))
                return true;
        }

        for (int i = 0; i < openContainers.size(); i++) {

            WorldItemInstance containerWorldItemInstance = openContainers.get(i);

            if (containerWorldItemInstance != ignoredWorldItemInstance
                    && holdsClearanceCell(containerWorldItemInstance, x - openOffsetX.getInt(i), y, z
                    - openOffsetZ.getInt(i)))
                return true;
        }

        return false;
    }

    private boolean claimsCell(WorldItemInstance worldItemInstance, int x, int y, int z) {

        if (x < worldItemInstance.getMinX() || y < worldItemInstance.getMinY() || z < worldItemInstance.getMinZ()
                || x >= worldItemInstance.getMaxX() || y >= worldItemInstance.getMaxY()
                || z >= worldItemInstance.getMaxZ())
            return false;

        long packed = worldItemInstance.getPackedPosition();
        int orientation = Coordinate4Long.unpackW(packed);
        int gridX = x - Coordinate4Long.unpackX(packed);
        int gridY = y - Coordinate4Long.unpackY(packed);
        int gridZ = z - Coordinate4Long.unpackZ(packed);

        return worldItemInstance.getItemDefinitionHandle().getShape().claimsGridCell(
                itemRotationBufferSystem.unrotateCell(orientation, axisX, gridX, gridY, gridZ),
                itemRotationBufferSystem.unrotateCell(orientation, axisY, gridX, gridY, gridZ),
                itemRotationBufferSystem.unrotateCell(orientation, axisZ, gridX, gridY, gridZ));
    }

    private boolean holdsClearanceCell(WorldItemInstance worldItemInstance, int x, int y, int z) {

        long packed = worldItemInstance.getPackedPosition();
        int orientation = Coordinate4Long.unpackW(packed);
        int gridX = x - Coordinate4Long.unpackX(packed);
        int gridY = y - Coordinate4Long.unpackY(packed);
        int gridZ = z - Coordinate4Long.unpackZ(packed);

        return worldItemInstance.getItemDefinitionHandle().getContainerSpace().getLidClearance().holdsCell(
                itemRotationBufferSystem.unrotateCell(orientation, axisX, gridX, gridY, gridZ),
                itemRotationBufferSystem.unrotateCell(orientation, axisY, gridX, gridY, gridZ),
                itemRotationBufferSystem.unrotateCell(orientation, axisZ, gridX, gridY, gridZ));
    }

    // Solid \\

    private void sampleSolidSubBlocks(long frameChunk) {

        for (int axis = 0; axis < EngineSetting.AXIS_COUNT; axis++) {
            solidOrigin[axis] = Math.floorDiv(boundsMin[axis], subVoxelsPerSubBlock);
            solidSpan[axis] = Math.floorDiv(boundsMax[axis] - 1, subVoxelsPerSubBlock) - solidOrigin[axis] + 1;
        }

        for (int z = 0; z < solidSpan[axisZ]; z++)
            for (int y = 0; y < solidSpan[axisY]; y++)
                for (int x = 0; x < solidSpan[axisX]; x++)
                    solidScratch[toSolidIndex(x, y, z)] = SubBlockSampleUtility.isSolid(
                            worldStreamManager,
                            blockManager,
                            frameChunk,
                            solidOrigin[axisX] + x,
                            solidOrigin[axisY] + y,
                            solidOrigin[axisZ] + z);
    }

    private boolean isSampledSolid(int x, int y, int z) {
        return solidScratch[toSolidIndex(
                Math.floorDiv(x, subVoxelsPerSubBlock) - solidOrigin[axisX],
                Math.floorDiv(y, subVoxelsPerSubBlock) - solidOrigin[axisY],
                Math.floorDiv(z, subVoxelsPerSubBlock) - solidOrigin[axisZ])];
    }

    private int toSolidIndex(int x, int y, int z) {
        return x + solidSpan[axisX] * (y + solidSpan[axisY] * z);
    }

    private boolean isSolid(long frameChunk, int x, int y, int z) {
        return SubBlockSampleUtility.isSolid(
                worldStreamManager,
                blockManager,
                frameChunk,
                Math.floorDiv(x, subVoxelsPerSubBlock),
                Math.floorDiv(y, subVoxelsPerSubBlock),
                Math.floorDiv(z, subVoxelsPerSubBlock));
    }
}
