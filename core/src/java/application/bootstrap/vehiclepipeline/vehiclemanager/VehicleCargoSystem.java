package application.bootstrap.vehiclepipeline.vehiclemanager;

import java.util.concurrent.ThreadLocalRandom;

import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.inventory.InventoryHandle;
import application.bootstrap.furnishingpipeline.furnishing.FurnishingSlotStruct;
import application.bootstrap.furnishingpipeline.furnishingmanager.FurnishingManager;
import application.bootstrap.itempipeline.ItemSetting;
import application.bootstrap.itempipeline.item.ItemInstance;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import application.bootstrap.itempipeline.itemdefinition.ItemShapeStruct;
import application.bootstrap.itempipeline.itemdefinition.ItemSurfaceStruct;
import application.bootstrap.itempipeline.itemdefinition.LidClearanceStruct;
import application.bootstrap.itempipeline.itemmanager.ItemManager;
import application.bootstrap.itempipeline.itemrotationmanager.ItemRotationBufferSystem;
import application.bootstrap.lootpipeline.loottablemanager.LootTableManager;
import application.bootstrap.soundpipeline.SoundSetting;
import application.bootstrap.soundpipeline.soundcuemanager.SoundCueManager;
import application.bootstrap.vehiclepipeline.VehicleSetting;
import application.bootstrap.vehiclepipeline.util.VehicleSpaceUtility;
import application.bootstrap.vehiclepipeline.vehicle.VehicleCargoInstance;
import application.bootstrap.vehiclepipeline.vehicle.VehicleCastStruct;
import application.bootstrap.vehiclepipeline.vehicle.VehicleHandle;
import application.bootstrap.vehiclepipeline.vehicle.VehicleInstance;
import application.bootstrap.vehiclepipeline.vehicle.VehiclePartStruct;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import engine.util.mathematics.extras.Direction3Vector;
import engine.util.mathematics.matrices.Matrix4;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class VehicleCargoSystem extends SystemPackage {

    /*
     * Items aboard a vehicle, held to every rule a world item keeps. cast() finds the vehicle surface or cargo an
     * entity aims at, nearer than anything in the world; place() sets one item from the main hand against the face the
     * ray met, turned and pushed out along that face exactly as a world item is, on the vehicle's own sub-voxel grid,
     * where its turned shape claims no solid sub-voxel, no other cargo and no open lid's clearance; land() rests a
     * thrown item on the vehicle the same way, from a corner, pushed up until it fits; pickUp() hands the real item
     * back, contents and all, once it fits and nothing stands on it. A thing with a spine stands on end on a board, as
     * it does ashore. A container aboard opens where it lies once nothing rests in its lid's way,
     * and claims that clearance while it stands open. A door stops cargo only while it is shut, and cannot shut on
     * cargo standing in its way. Cargo lives in the vehicle's frame, so all of this holds while the vehicle sails and
     * rolls, and wherever the vehicle goes the cargo stays exactly where it was set down. replaceCargo() turns cargo
     * into another item in its place, as a door swings open or a cannon is loaded, once the other fits there. stow()
     * furnishes a vehicle as it enters the world: every place it comes furnished at draws one item from its shared
     * furnishing table through FurnishingManager, which must fit there, and a container drawn for a place with loot is
     * filled from its table through LootTableManager.
     */

    // Internal
    private VehicleManager vehicleManager;
    private VehicleCastSystem vehicleCastSystem;
    private ItemRotationBufferSystem itemRotationBufferSystem;
    private ItemManager itemManager;
    private FurnishingManager furnishingManager;
    private LootTableManager lootTableManager;
    private SoundCueManager soundCueManager;

    // Cues
    private int pickUpCueID;
    private int setDownCueID;

    // Cast
    private VehicleCastStruct vehicleCastStruct;

    // Scratch
    private Vector3 directionScratch;
    private Matrix4 cargoMatrix;
    private int[] cornerScratch;
    private int[] anchorScratch;
    private int[] faceScratch;
    private int[] boardMin;
    private int[] boardSize;

    // Internal \\

    @Override
    protected void create() {

        // Cast
        this.vehicleCastStruct = new VehicleCastStruct();

        // Scratch
        this.directionScratch = new Vector3();
        this.cargoMatrix = new Matrix4();
        this.cornerScratch = new int[EngineSetting.AXIS_COUNT];
        this.anchorScratch = new int[EngineSetting.AXIS_COUNT];
        this.faceScratch = new int[EngineSetting.AXIS_COUNT];
        this.boardMin = new int[EngineSetting.AXIS_COUNT];
        this.boardSize = new int[EngineSetting.AXIS_COUNT];
    }

    @Override
    protected void get() {

        this.vehicleManager = get(VehicleManager.class);
        this.vehicleCastSystem = get(VehicleCastSystem.class);
        this.itemRotationBufferSystem = get(ItemRotationBufferSystem.class);
        this.itemManager = get(ItemManager.class);
        this.furnishingManager = get(FurnishingManager.class);
        this.lootTableManager = get(LootTableManager.class);
        this.soundCueManager = get(SoundCueManager.class);
    }

    @Override
    protected void awake() {

        // Cues
        this.pickUpCueID = soundCueManager.getCueIDFromCueName(SoundSetting.SOUND_CUE_PICK_UP);
        this.setDownCueID = soundCueManager.getCueIDFromCueName(SoundSetting.SOUND_CUE_SET_DOWN);
    }

    // Cast \\

    public boolean cast(EntityInstance entityInstance, Vector3 origin, Vector3 direction, float maxDistance) {

        vehicleCastSystem.cast(
                entityInstance.getWorldHandle(),
                entityInstance.getWorldPositionStruct().getChunkCoordinate(),
                origin,
                direction,
                maxDistance,
                vehicleCastStruct);

        return vehicleCastStruct.isHit();
    }

    public boolean castStrike(
            WorldHandle worldHandle,
            long chunkCoordinate,
            Vector3 origin,
            Vector3 direction,
            float maxDistance,
            VehicleCastStruct outVehicleCastStruct) {

        vehicleCastSystem.castStrike(worldHandle, chunkCoordinate, origin, direction, maxDistance,
                outVehicleCastStruct);

        return outVehicleCastStruct.isHit();
    }

    public boolean isCargoHit() {
        return vehicleCastStruct.isCargoHit();
    }

    public VehicleInstance getCastVehicle() {
        return vehicleCastStruct.getVehicleInstance();
    }

    public VehicleCargoInstance getCastCargo() {
        return vehicleCastStruct.getCargoInstance();
    }

    public int getCastGridCell(int axis) {

        VehicleCargoInstance vehicleCargoInstance = vehicleCastStruct.getCargoInstance();
        Direction3Vector face = vehicleCastStruct.getHitFace();

        return itemRotationBufferSystem.unrotateCell(
                vehicleCargoInstance.getOrientation(),
                axis,
                vehicleCastStruct.getAnchorX() - face.x - vehicleCargoInstance.getCornerX(),
                vehicleCastStruct.getAnchorY() - face.y - vehicleCargoInstance.getCornerY(),
                vehicleCastStruct.getAnchorZ() - face.z - vehicleCargoInstance.getCornerZ());
    }

    // Pick Up \\

    public boolean pickUp(EntityInstance entityInstance) {

        if (!vehicleCastStruct.isCargoHit() || !isBare(
                vehicleCastStruct.getVehicleInstance(), vehicleCastStruct.getCargoInstance()))
            return false;

        VehicleCargoInstance vehicleCargoInstance = vehicleCastStruct.getCargoInstance();

        if (!entityInstance.getInventoryHandle().give(itemManager.toCarried(vehicleCargoInstance.getItemInstance())))
            return false;

        vehicleCastStruct.getVehicleInstance().getCargo().remove(vehicleCargoInstance);
        vehicleCastStruct.getVehicleInstance().getFlight().setAirStale(true);
        soundCueManager.playCueAt(pickUpCueID, entityInstance.getWorldHandle(),
                entityInstance.getWorldPositionStruct());

        return true;
    }

    // Place \\

    public boolean place(EntityInstance entityInstance, Vector3 direction) {

        InventoryHandle inventoryHandle = entityInstance.getInventoryHandle();

        if (!vehicleCastStruct.isFaceHit() || !inventoryHandle.hasMainHand())
            return false;

        ItemDefinitionHandle itemDefinitionHandle = inventoryHandle.getMainHand().getItemDefinitionHandle();

        if (itemDefinitionHandle.isBlockPiece())
            return false;

        VehicleInstance vehicleInstance = vehicleCastStruct.getVehicleInstance();
        Direction3Vector face = vehicleCastStruct.getHitFace();

        VehicleSpaceUtility.toModelDirection(vehicleInstance, direction.x, direction.y, direction.z, directionScratch);

        boolean onBoard = itemDefinitionHandle.isSpined() && resolveBoard(vehicleInstance, itemDefinitionHandle);
        int orientation = onBoard
                ? itemRotationBufferSystem.getSpineOrientation(vehicleCastStruct.getCargoInstance().getOrientation())
                : resolveOrientation(itemDefinitionHandle, face);

        if (!onBoard && !resolvePlacement(vehicleInstance, itemDefinitionHandle.getShape(), orientation, face))
            return false;

        addCargo(vehicleInstance, inventoryHandle.takeOneFromMainHand(), orientation);
        soundCueManager.playCueAt(setDownCueID, entityInstance.getWorldHandle(),
                entityInstance.getWorldPositionStruct());

        return true;
    }

    private int resolveOrientation(ItemDefinitionHandle itemDefinitionHandle, Direction3Vector face) {

        VehicleCargoInstance vehicleCargoInstance = vehicleCastStruct.getCargoInstance();

        return itemDefinitionHandle.isSpined() && vehicleCargoInstance != null && face != Direction3Vector.UP
                && vehicleCargoInstance.getItemInstance().getItemDefinitionHandle().isSpined()
                && !itemRotationBufferSystem.isUpright(vehicleCargoInstance.getOrientation())
                ? vehicleCargoInstance.getOrientation()
                : itemRotationBufferSystem.resolvePlacementOrientation(face, directionScratch);
    }

    private boolean resolveBoard(VehicleInstance vehicleInstance, ItemDefinitionHandle itemDefinitionHandle) {

        VehicleCargoInstance vehicleCargoInstance = vehicleCastStruct.getCargoInstance();

        if (vehicleCargoInstance == null)
            return false;

        writeCorner(vehicleCargoInstance);
        anchorScratch[EngineSetting.AXIS_X] = vehicleCastStruct.getAnchorX();
        anchorScratch[EngineSetting.AXIS_Y] = vehicleCastStruct.getAnchorY();
        anchorScratch[EngineSetting.AXIS_Z] = vehicleCastStruct.getAnchorZ();

        if (!itemRotationBufferSystem.findBoard(
                vehicleCargoInstance.getItemInstance().getItemDefinitionHandle(),
                vehicleCargoInstance.getOrientation(), cornerScratch, anchorScratch, boardMin, boardSize))
            return false;

        int orientation = itemRotationBufferSystem.getSpineOrientation(vehicleCargoInstance.getOrientation());
        int steps = boardSize[itemRotationBufferSystem.getSurfaceLengthAxis(boardSize)]
                * EngineSetting.HALVES_PER_WHOLE;

        for (int step = 0; step < steps; step++)
            if (itemRotationBufferSystem.resolveBoardCorner(
                    itemDefinitionHandle.getShape(), orientation, boardMin, boardSize, anchorScratch, step,
                    cornerScratch)
                    && fits(vehicleInstance, itemDefinitionHandle.getShape(), orientation, null))
                return true;

        return false;
    }

    private boolean isBare(VehicleInstance vehicleInstance, VehicleCargoInstance vehicleCargoInstance) {

        ObjectArrayList<ItemSurfaceStruct> surfaces =
                vehicleCargoInstance.getItemInstance().getItemDefinitionHandle().getSurfaces();

        for (int i = 0; i < surfaces.size(); i++) {

            writeCorner(vehicleCargoInstance);
            itemRotationBufferSystem.resolveSurface(
                    surfaces.get(i), vehicleCargoInstance.getOrientation(), cornerScratch, boardMin, boardSize);

            for (int z = 0; z < boardSize[EngineSetting.AXIS_Z]; z++)
                for (int x = 0; x < boardSize[EngineSetting.AXIS_X]; x++)
                    if (isCellTaken(
                            vehicleInstance, boardMin[EngineSetting.AXIS_X] + x, boardMin[EngineSetting.AXIS_Y],
                            boardMin[EngineSetting.AXIS_Z] + z, vehicleCargoInstance))
                        return false;
        }

        return true;
    }

    private void writeCorner(VehicleCargoInstance vehicleCargoInstance) {

        cornerScratch[EngineSetting.AXIS_X] = vehicleCargoInstance.getCornerX();
        cornerScratch[EngineSetting.AXIS_Y] = vehicleCargoInstance.getCornerY();
        cornerScratch[EngineSetting.AXIS_Z] = vehicleCargoInstance.getCornerZ();
    }

    private boolean resolvePlacement(
            VehicleInstance vehicleInstance,
            ItemShapeStruct itemShapeStruct,
            int orientation,
            Direction3Vector face) {

        anchorScratch[EngineSetting.AXIS_X] = vehicleCastStruct.getAnchorX();
        anchorScratch[EngineSetting.AXIS_Y] = vehicleCastStruct.getAnchorY();
        anchorScratch[EngineSetting.AXIS_Z] = vehicleCastStruct.getAnchorZ();
        faceScratch[EngineSetting.AXIS_X] = face.x;
        faceScratch[EngineSetting.AXIS_Y] = face.y;
        faceScratch[EngineSetting.AXIS_Z] = face.z;

        for (int axis = 0; axis < EngineSetting.AXIS_COUNT; axis++)
            cornerScratch[axis] = itemRotationBufferSystem.resolveFlushCorner(
                    itemShapeStruct, orientation, axis, anchorScratch[axis], faceScratch[axis]);

        return pushUntilFits(vehicleInstance, itemShapeStruct, orientation);
    }

    // Land \\

    public boolean land(
            VehicleInstance vehicleInstance,
            ItemInstance itemInstance,
            int orientation,
            int cornerX,
            int cornerY,
            int cornerZ) {

        cornerScratch[EngineSetting.AXIS_X] = cornerX;
        cornerScratch[EngineSetting.AXIS_Y] = cornerY;
        cornerScratch[EngineSetting.AXIS_Z] = cornerZ;
        faceScratch[EngineSetting.AXIS_X] = Direction3Vector.UP.x;
        faceScratch[EngineSetting.AXIS_Y] = Direction3Vector.UP.y;
        faceScratch[EngineSetting.AXIS_Z] = Direction3Vector.UP.z;

        if (!pushUntilFits(vehicleInstance, itemInstance.getItemDefinitionHandle().getShape(), orientation))
            return false;

        addCargo(vehicleInstance, itemInstance, orientation);

        return true;
    }

    private boolean pushUntilFits(VehicleInstance vehicleInstance, ItemShapeStruct itemShapeStruct, int orientation) {

        for (int push = 0; push <= ItemSetting.ITEM_PLACEMENT_PUSH_LIMIT; push++) {

            if (fits(vehicleInstance, itemShapeStruct, orientation, null))
                return true;

            for (int axis = 0; axis < EngineSetting.AXIS_COUNT; axis++)
                cornerScratch[axis] += faceScratch[axis];
        }

        return false;
    }

    // Stow \\

    void stow(VehicleInstance vehicleInstance) {

        VehicleHandle vehicleHandle = vehicleInstance.getVehicleHandle();

        for (int slotIndex = 0; slotIndex < vehicleHandle.getCargoSlotCount(); slotIndex++) {

            FurnishingSlotStruct furnishingSlotStruct = vehicleHandle.getCargoSlot(slotIndex);

            if (Math.random() >= furnishingSlotStruct.getChance())
                continue;

            ItemDefinitionHandle itemDefinitionHandle =
                    furnishingManager.drawItem(furnishingSlotStruct.getFurnishingID(), (float) Math.random());

            cornerScratch[EngineSetting.AXIS_X] = furnishingSlotStruct.getCornerX();
            cornerScratch[EngineSetting.AXIS_Y] = furnishingSlotStruct.getCornerY();
            cornerScratch[EngineSetting.AXIS_Z] = furnishingSlotStruct.getCornerZ();

            if (!fits(vehicleInstance, itemDefinitionHandle.getShape(), furnishingSlotStruct.getOrientation(), null))
                throwException("Vehicle '" + vehicleHandle.getVehicleName() + "' stows '"
                        + itemDefinitionHandle.getItemName()
                        + "' from furnishing '" + furnishingSlotStruct.getFurnishingName() + "' at ("
                                + furnishingSlotStruct.getCornerX() + ", "
                        + furnishingSlotStruct.getCornerY() + ", " + furnishingSlotStruct.getCornerZ()
                                + "), where it does not fit.");

            ItemInstance itemInstance = itemManager.createItem(itemDefinitionHandle);

            if (furnishingSlotStruct.hasLoot())
                lootTableManager.fillContainer(
                        itemInstance, furnishingSlotStruct.getLootTableID(), ThreadLocalRandom.current().nextLong());

            addCargo(vehicleInstance, itemInstance, furnishingSlotStruct.getOrientation());
        }
    }

    private VehicleCargoInstance addCargo(VehicleInstance vehicleInstance, ItemInstance itemInstance, int orientation) {

        VehicleCargoInstance vehicleCargoInstance = create(VehicleCargoInstance.class);

        vehicleCargoInstance.constructor(
                itemInstance,
                cornerScratch[EngineSetting.AXIS_X],
                cornerScratch[EngineSetting.AXIS_Y],
                cornerScratch[EngineSetting.AXIS_Z],
                orientation);
        resolveBounds(vehicleCargoInstance);

        vehicleInstance.getCargo().add(vehicleCargoInstance);
        vehicleInstance.getFlight().setAirStale(true);

        return vehicleCargoInstance;
    }

    // Launch \\

    public boolean furnish(VehicleInstance vehicleInstance, int slotIndex, ItemInstance itemInstance) {

        FurnishingSlotStruct furnishingSlotStruct = vehicleInstance.getVehicleHandle().getCargoSlot(slotIndex);

        cornerScratch[EngineSetting.AXIS_X] = furnishingSlotStruct.getCornerX();
        cornerScratch[EngineSetting.AXIS_Y] = furnishingSlotStruct.getCornerY();
        cornerScratch[EngineSetting.AXIS_Z] = furnishingSlotStruct.getCornerZ();

        if (!fits(vehicleInstance, itemInstance.getItemDefinitionHandle().getShape(),
                furnishingSlotStruct.getOrientation(), null))
            return false;

        addCargo(vehicleInstance, itemInstance, furnishingSlotStruct.getOrientation());

        return true;
    }

    public VehicleCargoInstance stand(
            VehicleInstance vehicleInstance,
            ItemInstance itemInstance,
            int cornerX,
            int cornerY,
            int cornerZ,
            int orientation) {

        cornerScratch[EngineSetting.AXIS_X] = cornerX;
        cornerScratch[EngineSetting.AXIS_Y] = cornerY;
        cornerScratch[EngineSetting.AXIS_Z] = cornerZ;

        return addCargo(vehicleInstance, itemInstance, orientation);
    }

    // Replace \\

    public VehicleCargoInstance replaceCargo(
            VehicleInstance vehicleInstance,
            VehicleCargoInstance vehicleCargoInstance,
            ItemDefinitionHandle replacementItemDefinitionHandle) {

        cornerScratch[EngineSetting.AXIS_X] = vehicleCargoInstance.getCornerX();
        cornerScratch[EngineSetting.AXIS_Y] = vehicleCargoInstance.getCornerY();
        cornerScratch[EngineSetting.AXIS_Z] = vehicleCargoInstance.getCornerZ();

        if (!fits(vehicleInstance, replacementItemDefinitionHandle.getShape(), vehicleCargoInstance.getOrientation(),
                vehicleCargoInstance) || !vehicleManager.mayUnseal(vehicleInstance, vehicleCargoInstance))
            return null;

        vehicleInstance.getCargo().remove(vehicleCargoInstance);

        return addCargo(vehicleInstance, itemManager.createItem(replacementItemDefinitionHandle),
                vehicleCargoInstance.getOrientation());
    }

    // Open \\

    public boolean canOpenCastCargo() {
        return vehicleCastStruct.isCargoHit()
                && canOpen(vehicleCastStruct.getVehicleInstance(), vehicleCastStruct.getCargoInstance());
    }

    public boolean castCargoOpensInRuntime() {
        return canOpenCastCargo()
                || vehicleCastStruct.isCargoHit()
                        && vehicleCastStruct.getCargoInstance().getItemInstance().getItemDefinitionHandle().isStation();
    }

    public boolean canOpen(VehicleInstance vehicleInstance, VehicleCargoInstance vehicleCargoInstance) {
        return vehicleCargoInstance.getItemInstance().getItemDefinitionHandle().isContainer()
                && isLidClear(vehicleInstance, vehicleCargoInstance);
    }

    private boolean isLidClear(VehicleInstance vehicleInstance, VehicleCargoInstance containerVehicleCargoInstance) {

        LidClearanceStruct lidClearanceStruct =
                containerVehicleCargoInstance.getItemInstance().getItemDefinitionHandle()
                .getContainerSpace().getLidClearance();
        int orientation = containerVehicleCargoInstance.getOrientation();

        for (int i = 0; i < lidClearanceStruct.getCellCount(); i++) {

            int gridX = lidClearanceStruct.getCellX(i);
            int gridY = lidClearanceStruct.getCellY(i);
            int gridZ = lidClearanceStruct.getCellZ(i);

            int x = containerVehicleCargoInstance.getCornerX()
                    + itemRotationBufferSystem.rotateCell(orientation, EngineSetting.AXIS_X, gridX, gridY, gridZ);
            int y = containerVehicleCargoInstance.getCornerY()
                    + itemRotationBufferSystem.rotateCell(orientation, EngineSetting.AXIS_Y, gridX, gridY, gridZ);
            int z = containerVehicleCargoInstance.getCornerZ()
                    + itemRotationBufferSystem.rotateCell(orientation, EngineSetting.AXIS_Z, gridX, gridY, gridZ);

            if (VehicleSpaceUtility.isSolid(vehicleInstance, x, y, z)
                    || isCellTaken(vehicleInstance, x, y, z, containerVehicleCargoInstance))
                return false;
        }

        return true;
    }

    public void setOpen(VehicleCargoInstance vehicleCargoInstance, boolean open) {
        vehicleCargoInstance.setOpen(open);
    }

    public boolean isAboard(VehicleInstance vehicleInstance, VehicleCargoInstance vehicleCargoInstance) {
        return vehicleManager.getVehicles().contains(vehicleInstance)
                && vehicleInstance.getCargo().contains(vehicleCargoInstance);
    }

    // Fit \\

    private boolean fits(
            VehicleInstance vehicleInstance,
            ItemShapeStruct itemShapeStruct,
            int orientation,
            VehicleCargoInstance replacedVehicleCargoInstance) {

        for (int i = 0; i < itemShapeStruct.getCellCount(); i++) {

            int gridX = itemShapeStruct.getOffsetX() + itemShapeStruct.getCellX(i);
            int gridY = itemShapeStruct.getOffsetY() + itemShapeStruct.getCellY(i);
            int gridZ = itemShapeStruct.getOffsetZ() + itemShapeStruct.getCellZ(i);

            int x = cornerScratch[EngineSetting.AXIS_X]
                    + itemRotationBufferSystem.rotateCell(orientation, EngineSetting.AXIS_X, gridX, gridY, gridZ);
            int y = cornerScratch[EngineSetting.AXIS_Y]
                    + itemRotationBufferSystem.rotateCell(orientation, EngineSetting.AXIS_Y, gridX, gridY, gridZ);
            int z = cornerScratch[EngineSetting.AXIS_Z]
                    + itemRotationBufferSystem.rotateCell(orientation, EngineSetting.AXIS_Z, gridX, gridY, gridZ);

            if (VehicleSpaceUtility.isSolid(vehicleInstance, x, y, z)
                    || isCellTaken(vehicleInstance, x, y, z, replacedVehicleCargoInstance))
                return false;
        }

        return true;
    }

    public boolean isPartClear(VehicleInstance vehicleInstance, VehiclePartStruct vehiclePartStruct) {

        for (int box = 0; box < vehiclePartStruct.getBoxCount(); box++) {

            int maxX = vehiclePartStruct.getBoxBound(box, EngineSetting.BOX_MAX_X);
            int maxY = vehiclePartStruct.getBoxBound(box, EngineSetting.BOX_MAX_Y);
            int maxZ = vehiclePartStruct.getBoxBound(box, EngineSetting.BOX_MAX_Z);

            for (int z = vehiclePartStruct.getBoxBound(box, EngineSetting.BOX_MIN_Z); z < maxZ; z++)
                for (int y = vehiclePartStruct.getBoxBound(box, EngineSetting.BOX_MIN_Y); y < maxY; y++)
                    for (int x = vehiclePartStruct.getBoxBound(box, EngineSetting.BOX_MIN_X); x < maxX; x++)
                        if (isCellTaken(vehicleInstance, x, y, z, null))
                            return false;
        }

        return true;
    }

    private boolean isCellTaken(
            VehicleInstance vehicleInstance,
            int x,
            int y,
            int z,
            VehicleCargoInstance ignoredVehicleCargoInstance) {

        ObjectArrayList<VehicleCargoInstance> cargo = vehicleInstance.getCargo();

        for (int i = 0; i < cargo.size(); i++) {

            VehicleCargoInstance itemVehicleCargoInstance = cargo.get(i);

            if (itemVehicleCargoInstance == ignoredVehicleCargoInstance)
                continue;

            if (claimsCell(itemVehicleCargoInstance, x, y, z)
                    || itemVehicleCargoInstance.isOpen() && holdsClearanceCell(itemVehicleCargoInstance, x, y, z))
                return true;
        }

        return false;
    }

    boolean claimsCell(VehicleCargoInstance vehicleCargoInstance, int x, int y, int z) {

        if (x < vehicleCargoInstance.getMinX() || y < vehicleCargoInstance.getMinY()
                || z < vehicleCargoInstance.getMinZ()
                || x >= vehicleCargoInstance.getMaxX() || y >= vehicleCargoInstance.getMaxY()
                        || z >= vehicleCargoInstance.getMaxZ())
            return false;

        int orientation = vehicleCargoInstance.getOrientation();
        int gridX = x - vehicleCargoInstance.getCornerX();
        int gridY = y - vehicleCargoInstance.getCornerY();
        int gridZ = z - vehicleCargoInstance.getCornerZ();

        return vehicleCargoInstance.getItemInstance().getItemDefinitionHandle().getShape().claimsGridCell(
                itemRotationBufferSystem.unrotateCell(orientation, EngineSetting.AXIS_X, gridX, gridY, gridZ),
                itemRotationBufferSystem.unrotateCell(orientation, EngineSetting.AXIS_Y, gridX, gridY, gridZ),
                itemRotationBufferSystem.unrotateCell(orientation, EngineSetting.AXIS_Z, gridX, gridY, gridZ));
    }

    private boolean holdsClearanceCell(VehicleCargoInstance containerVehicleCargoInstance, int x, int y, int z) {

        int orientation = containerVehicleCargoInstance.getOrientation();
        int gridX = x - containerVehicleCargoInstance.getCornerX();
        int gridY = y - containerVehicleCargoInstance.getCornerY();
        int gridZ = z - containerVehicleCargoInstance.getCornerZ();

        return containerVehicleCargoInstance.getItemInstance().getItemDefinitionHandle().getContainerSpace()
                .getLidClearance().holdsCell(
                itemRotationBufferSystem.unrotateCell(orientation, EngineSetting.AXIS_X, gridX, gridY, gridZ),
                itemRotationBufferSystem.unrotateCell(orientation, EngineSetting.AXIS_Y, gridX, gridY, gridZ),
                itemRotationBufferSystem.unrotateCell(orientation, EngineSetting.AXIS_Z, gridX, gridY, gridZ));
    }

    private void resolveBounds(VehicleCargoInstance vehicleCargoInstance) {

        ItemShapeStruct itemShapeStruct = vehicleCargoInstance.getItemInstance().getItemDefinitionHandle().getShape();
        int orientation = vehicleCargoInstance.getOrientation();

        vehicleCargoInstance.setBounds(
                vehicleCargoInstance.getCornerX()
                + itemRotationBufferSystem.getShapeMin(itemShapeStruct, orientation, EngineSetting.AXIS_X),
                vehicleCargoInstance.getCornerY()
                + itemRotationBufferSystem.getShapeMin(itemShapeStruct, orientation, EngineSetting.AXIS_Y),
                vehicleCargoInstance.getCornerZ()
                + itemRotationBufferSystem.getShapeMin(itemShapeStruct, orientation, EngineSetting.AXIS_Z),
                vehicleCargoInstance.getCornerX()
                + itemRotationBufferSystem.getShapeMax(itemShapeStruct, orientation, EngineSetting.AXIS_X)
                        + 1,
                vehicleCargoInstance.getCornerY()
                + itemRotationBufferSystem.getShapeMax(itemShapeStruct, orientation, EngineSetting.AXIS_Y)
                        + 1,
                vehicleCargoInstance.getCornerZ()
                + itemRotationBufferSystem.getShapeMax(itemShapeStruct, orientation, EngineSetting.AXIS_Z)
                        + 1);
    }

    // Transform \\

    public Matrix4 composeCargoMatrix(VehicleCargoInstance vehicleCargoInstance, Matrix4 out) {

        float resolution = EngineSetting.SUB_VOXEL_RESOLUTION;

        return itemRotationBufferSystem.composeTransform(
                vehicleCargoInstance.getCornerX() / resolution,
                vehicleCargoInstance.getCornerY() / resolution,
                vehicleCargoInstance.getCornerZ() / resolution,
                vehicleCargoInstance.getOrientation(),
                out);
    }

    public boolean composeTransform(
            VehicleInstance vehicleInstance,
            VehicleCargoInstance vehicleCargoInstance,
            long viewerChunkCoordinate,
            Matrix4 out) {

        if (!VehicleSpaceUtility.composeModelMatrix(
                vehicleInstance, viewerChunkCoordinate, VehicleSetting.VEHICLE_RENDER_CHUNK_RADIUS, out))
            return false;

        out.multiply(composeCargoMatrix(vehicleCargoInstance, cargoMatrix));

        return true;
    }
}
