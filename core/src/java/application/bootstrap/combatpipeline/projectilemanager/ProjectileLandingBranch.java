package application.bootstrap.combatpipeline.projectilemanager;

import application.bootstrap.combatpipeline.CombatSetting;
import application.bootstrap.combatpipeline.projectile.ProjectileInstance;
import application.bootstrap.entitypipeline.playermanager.PlayerManager;
import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.itempipeline.item.ItemInstance;
import application.bootstrap.itempipeline.itemdefinition.ItemShapeStruct;
import application.bootstrap.itempipeline.itemrotationmanager.ItemRotationBufferSystem;
import application.bootstrap.physicspipeline.util.SubBlockSampleUtility;
import application.bootstrap.savepipeline.savemanager.SaveManager;
import application.bootstrap.vehiclepipeline.vehicle.VehicleInstance;
import application.bootstrap.vehiclepipeline.vehiclemanager.VehicleCargoSystem;
import application.bootstrap.worldpipeline.blockmanager.BlockPlacementSystem;
import application.bootstrap.worldpipeline.chunk.ChunkInstance;
import application.bootstrap.worldpipeline.util.SubBlockUtility;
import application.bootstrap.worldpipeline.util.WorldWrapUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.world.WorldPositionStruct;
import application.bootstrap.worldpipeline.worlditem.WorldItemInstance;
import application.bootstrap.worldpipeline.worlditem.WorldItemPlacementStruct;
import application.bootstrap.worldpipeline.worlditemmanager.WorldItemPlacementSystem;
import application.bootstrap.worldpipeline.worlditemmanager.WorldItemSpaceSystem;
import application.bootstrap.worldpipeline.worldstreammanager.WorldStreamManager;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.extras.Coordinate2Long;
import engine.util.mathematics.extras.Coordinate3Int;
import engine.util.mathematics.extras.Direction3Vector;
import engine.util.mathematics.extras.TransformUtility;
import engine.util.mathematics.matrices.Matrix4;
import engine.util.mathematics.quaternions.Quaternion;
import engine.util.mathematics.vectors.Vector3;

class ProjectileLandingBranch extends BranchPackage {

    /*
     * Hands a resting projectile back to the world, snapped to the sub-voxel
     * grid. A block piece becomes a sub-block of its block in the nearest
     * octant that can take it — the one it rests in, then the ones around it,
     * climbing a layer at a time — so it only ever exists as a sub-block in
     * the world. Any other item becomes a world item turned to the orientation
     * nearest its tumble, its shape centred where it came to rest and its
     * lowest point set on the ground, raised onto whatever items already lie
     * there so it never sinks into a pile. Anything resting on a vehicle's
     * deck — a block piece too, since a vehicle has no blocks to build on —
     * becomes cargo the same way, turned and set in the vehicle's own frame,
     * and takes flight again when the vehicle has no room for it. settle() is
     * false while there is nowhere to put it yet.
     */

    // Internal
    private WorldStreamManager worldStreamManager;
    private BlockPlacementSystem blockPlacementSystem;
    private WorldItemPlacementSystem worldItemPlacementSystem;
    private WorldItemSpaceSystem worldItemSpaceSystem;
    private ItemRotationBufferSystem itemRotationBufferSystem;
    private VehicleCargoSystem vehicleCargoSystem;
    private PlayerManager playerManager;
    private SaveManager saveManager;

    // Settings
    private int chunkSize;
    private int subVoxelResolution;
    private int worldTopCell;

    // Scratch
    private Matrix4 rotationScratch;
    private Vector3 cornerScratch;
    private Quaternion tumbleScratch;
    private WorldItemPlacementStruct worldItemPlacementStruct;

    // Internal \\

    @Override
    protected void create() {

        // Settings
        this.chunkSize = EngineSetting.CHUNK_SIZE;
        this.subVoxelResolution = EngineSetting.SUB_VOXEL_RESOLUTION;
        this.worldTopCell = EngineSetting.WORLD_HEIGHT * chunkSize;

        // Scratch
        this.rotationScratch = new Matrix4();
        this.cornerScratch = new Vector3();
        this.tumbleScratch = new Quaternion();
        this.worldItemPlacementStruct = new WorldItemPlacementStruct();
    }

    @Override
    protected void get() {

        // Internal
        this.worldStreamManager = get(WorldStreamManager.class);
        this.blockPlacementSystem = get(BlockPlacementSystem.class);
        this.worldItemPlacementSystem = get(WorldItemPlacementSystem.class);
        this.worldItemSpaceSystem = get(WorldItemSpaceSystem.class);
        this.itemRotationBufferSystem = get(ItemRotationBufferSystem.class);
        this.vehicleCargoSystem = get(VehicleCargoSystem.class);
        this.playerManager = get(PlayerManager.class);
        this.saveManager = get(SaveManager.class);
    }

    // Settle \\

    boolean settle(ProjectileInstance projectileInstance) {

        if (projectileInstance.isRestingOnVehicle())
            return settleOnVehicle(projectileInstance);

        if (projectileInstance.getItemInstance().getItemDefinitionHandle().isBlockPiece())
            return settlePiece(projectileInstance);

        return settleItem(projectileInstance);
    }

    // Piece \\

    private boolean settlePiece(ProjectileInstance projectileInstance) {

        Vector3 position = projectileInstance.getWorldPositionStruct().getPosition();
        int subX = SubBlockSampleUtility.toSub(position.x);
        int subY = SubBlockSampleUtility.toSub(projectileInstance.getGroundY() + GeometrySetting.SUB_BLOCK_SIZE
                * EngineSetting.HALF);
        int subZ = SubBlockSampleUtility.toSub(position.z);

        for (int climb = 0; climb < CombatSetting.PROJECTILE_PIECE_CLIMB_LIMIT; climb++)
            if (placePieceAround(projectileInstance, subX, subY + climb, subZ))
                return true;

        return false;
    }

    private boolean placePieceAround(ProjectileInstance projectileInstance, int subX, int subY, int subZ) {

        for (int ring = 0; ring <= CombatSetting.PROJECTILE_PIECE_RING_LIMIT; ring++)
            for (int offsetZ = -1; offsetZ <= 1; offsetZ++)
                for (int offsetX = -1; offsetX <= 1; offsetX++) {

                    if (Math.abs(offsetX) + Math.abs(offsetZ) != ring)
                        continue;

                    if (placePiece(projectileInstance, subX + offsetX, subY, subZ + offsetZ))
                        return true;
                }

        return false;
    }

    private boolean placePiece(ProjectileInstance projectileInstance, int subX, int subY, int subZ) {

        int cellX = Math.floorDiv(subX, EngineSetting.SUB_BLOCK_DIVISIONS);
        int cellY = Math.floorDiv(subY, EngineSetting.SUB_BLOCK_DIVISIONS);
        int cellZ = Math.floorDiv(subZ, EngineSetting.SUB_BLOCK_DIVISIONS);

        if (cellY < 0 || cellY >= worldTopCell)
            return false;

        ChunkInstance chunkInstance = resolveChunk(
                projectileInstance,
                Math.floorDiv(cellX, chunkSize),
                Math.floorDiv(cellZ, chunkSize));

        if (chunkInstance == null)
            return false;

        int packedXYZ = Coordinate3Int.pack(
                Math.floorMod(cellX, chunkSize),
                cellY % chunkSize,
                Math.floorMod(cellZ, chunkSize));
        int octant = SubBlockUtility.getOctant(
                Math.floorMod(subX, EngineSetting.SUB_BLOCK_DIVISIONS),
                Math.floorMod(subY, EngineSetting.SUB_BLOCK_DIVISIONS),
                Math.floorMod(subZ, EngineSetting.SUB_BLOCK_DIVISIONS));

        return blockPlacementSystem.placeSubBlock(
                chunkInstance,
                cellY / chunkSize,
                packedXYZ,
                octant,
                projectileInstance.getItemInstance().getItemDefinitionHandle().getBlockID());
    }

    // Item \\

    private boolean settleItem(ProjectileInstance projectileInstance) {

        ItemInstance itemInstance = projectileInstance.getItemInstance();
        ItemShapeStruct itemShapeStruct = itemInstance.getItemDefinitionHandle().getShape();
        Vector3 position = projectileInstance.getWorldPositionStruct().getPosition();

        int orientation = itemRotationBufferSystem.findNearestOrientation(
                projectileInstance.getOrientation().toMatrix(rotationScratch));
        Matrix4 rotation = itemRotationBufferSystem.getRotation(orientation);

        rotateAboutCentre(
                rotation,
                (itemShapeStruct.getOffsetX() + itemShapeStruct.getSizeX() * EngineSetting.HALF) / subVoxelResolution,
                (itemShapeStruct.getOffsetY() + itemShapeStruct.getSizeY() * EngineSetting.HALF) / subVoxelResolution,
                (itemShapeStruct.getOffsetZ() + itemShapeStruct.getSizeZ() * EngineSetting.HALF) / subVoxelResolution);

        int subX = Math.round((position.x - cornerScratch.x) * subVoxelResolution);
        int subZ = Math.round((position.z - cornerScratch.z) * subVoxelResolution);
        int subY = (int) Math.ceil((projectileInstance.getGroundY() - resolveLowestPoint(rotation, itemShapeStruct))
                * subVoxelResolution - CombatSetting.PROJECTILE_SNAP_EPSILON);

        boolean resolved = worldItemSpaceSystem.resolveCornerPlacement(
                projectileInstance.getWorldHandle(),
                projectileInstance.getWorldPositionStruct().getChunkCoordinate(),
                itemInstance.getItemDefinitionHandle(),
                orientation,
                subX,
                subY,
                subZ,
                Direction3Vector.UP,
                worldItemPlacementStruct);

        if (!resolved)
            return false;

        WorldItemInstance worldItemInstance = worldItemPlacementSystem.placeItem(worldItemPlacementStruct,
                itemInstance);

        if (playerManager.isPlayer(projectileInstance.getThrower()))
            saveManager.recordItemPlaced(worldItemInstance);

        return true;
    }

    // Vehicle \\

    private boolean settleOnVehicle(ProjectileInstance projectileInstance) {

        VehicleInstance vehicleInstance = projectileInstance.getRestVehicle();
        ItemInstance itemInstance = projectileInstance.getItemInstance();
        ItemShapeStruct itemShapeStruct = itemInstance.getItemDefinitionHandle().getShape();
        Vector3 rest = projectileInstance.getRestModelPoint();

        tumbleScratch.set(vehicleInstance.getOrientation()).conjugate().multiply(projectileInstance.getOrientation());

        int orientation = itemRotationBufferSystem.findNearestOrientation(tumbleScratch.toMatrix(rotationScratch));
        Matrix4 rotation = itemRotationBufferSystem.getRotation(orientation);

        rotateAboutCentre(
                rotation,
                (itemShapeStruct.getOffsetX() + itemShapeStruct.getSizeX() * EngineSetting.HALF) / subVoxelResolution,
                (itemShapeStruct.getOffsetY() + itemShapeStruct.getSizeY() * EngineSetting.HALF) / subVoxelResolution,
                (itemShapeStruct.getOffsetZ() + itemShapeStruct.getSizeZ() * EngineSetting.HALF) / subVoxelResolution);

        int subX = Math.round((rest.x - cornerScratch.x) * subVoxelResolution);
        int subZ = Math.round((rest.z - cornerScratch.z) * subVoxelResolution);
        int subY = (int) Math.ceil((rest.y - resolveLowestPoint(rotation, itemShapeStruct)) * subVoxelResolution
                - CombatSetting.PROJECTILE_SNAP_EPSILON);

        if (vehicleCargoSystem.land(vehicleInstance, itemInstance, orientation, subX, subY, subZ))
            return true;

        projectileInstance.resume();

        return false;
    }

    private float resolveLowestPoint(Matrix4 rotation, ItemShapeStruct itemShapeStruct) {

        float lowest = Float.MAX_VALUE;

        for (int corner = 0; corner < EngineSetting.BOX_CORNER_COUNT; corner++) {

            int x = (corner & EngineSetting.BOX_CORNER_BIT_X) != 0 ? itemShapeStruct.getSizeX() : 0;
            int y = (corner & EngineSetting.BOX_CORNER_BIT_Y) != 0 ? itemShapeStruct.getSizeY() : 0;
            int z = (corner & EngineSetting.BOX_CORNER_BIT_Z) != 0 ? itemShapeStruct.getSizeZ() : 0;

            rotateAboutCentre(
                    rotation,
                    (float) (itemShapeStruct.getOffsetX() + x) / subVoxelResolution,
                    (float) (itemShapeStruct.getOffsetY() + y) / subVoxelResolution,
                    (float) (itemShapeStruct.getOffsetZ() + z) / subVoxelResolution);

            lowest = Math.min(lowest, cornerScratch.y);
        }

        return lowest;
    }

    private void rotateAboutCentre(Matrix4 rotation, float x, float y, float z) {

        float offset = EngineSetting.CELL_CENTER_OFFSET;

        TransformUtility.transformDirection(rotation, x - offset, y - offset, z - offset, cornerScratch).add(offset);
    }

    // Utility \\

    private ChunkInstance resolveChunk(ProjectileInstance projectileInstance, int chunkOffsetX, int chunkOffsetZ) {

        WorldPositionStruct worldPositionStruct = projectileInstance.getWorldPositionStruct();
        WorldHandle worldHandle = projectileInstance.getWorldHandle();
        long chunkCoordinate = WorldWrapUtility.wrapAroundWorld(
                worldHandle,
                Coordinate2Long.add(worldPositionStruct.getChunkCoordinate(), chunkOffsetX, chunkOffsetZ));

        return worldStreamManager.getChunkInstance(chunkCoordinate);
    }
}
