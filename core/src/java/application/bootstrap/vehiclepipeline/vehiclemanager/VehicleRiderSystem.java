package application.bootstrap.vehiclepipeline.vehiclemanager;

import application.bootstrap.entitypipeline.entity.EntityInputHandle;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.entity.EntityState;
import application.bootstrap.entitypipeline.entity.EntityStateHandle;
import application.bootstrap.entitypipeline.playermanager.PlayerManager;
import application.bootstrap.physicspipeline.PhysicsSetting;
import application.bootstrap.vehiclepipeline.VehicleSetting;
import application.bootstrap.vehiclepipeline.util.VehicleSpaceUtility;
import application.bootstrap.vehiclepipeline.vehicle.VehicleCargoInstance;
import application.bootstrap.vehiclepipeline.vehicle.VehicleFlightStruct;
import application.bootstrap.vehiclepipeline.vehicle.VehicleHandle;
import application.bootstrap.vehiclepipeline.vehicle.VehicleInstance;
import application.bootstrap.vehiclepipeline.vehicle.VehicleRiderInstance;
import application.bootstrap.worldpipeline.util.WorldPositionUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.world.WorldPositionStruct;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import engine.util.mathematics.matrices.Matrix4;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.objects.Object2ObjectMap;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.ObjectIterator;

public class VehicleRiderSystem extends SystemPackage {

    /*
     * Everything an entity does aboard a vehicle. A rider's feet are kept in its vehicle's model blocks, and once the
     * vehicles have stepped each rider is carried to where its feet now stand on the deck, the turn the deck made under
     * it gathered for its view. MovementManager asks here whether an entity holds a ladder, climbs it in place of
     * falling, and sweeps every move against nearby vehicles in their own frames: the entity's box and move are turned
     * into the vehicle's model axes, swept through its solid sub-voxels and the rough boxes of solid cargo one axis at
     * a time with the same skin and stair step the world uses, and turned back. A deck that has moved into an entity's
     * feet, as a hull heaving or rolling in a storm does between two moves, lifts it clear before the move is swept, so
     * nothing ever sinks through a deck, and feet on a deck that is not too steep hold where they stand. A climber
     * cresting the top of a ladder may step off it onto the deck. An entity that lands on a deck, or climbs, boards
     * that vehicle; a rider in the air, or washed off its feet by a sea coming aboard, stays aboard while it stays over
     * the vehicle, so a jump on a moving deck comes down where it left, and one that swims clear of the hull or leaves
     * its reach goes ashore. Out between the planets there is nowhere to go, so one that falls off is set back where it
     * last stood on the deck. A ramp let down is walked by its treads. Aboard a vehicle that flies, whoever stands
     * under its filled shield or where its hull is sealed does not feel the planet around them. A gravity drive gives
     * its riders their weight while it flies; without one they float once the vehicle is out among the planets, and
     * push off up and down. Riders cross to another planet with their vehicle.
     */

    // Internal
    private PlayerManager playerManager;
    private VehicleManager vehicleManager;
    private VehicleAirBranch vehicleAirBranch;

    // Riders
    private Object2ObjectOpenHashMap<EntityInstance, VehicleRiderInstance> entity2VehicleRider;
    private ObjectArrayList<VehicleRiderInstance> vehicleRiderInstances;

    // Vehicles
    private VehicleInstance groundVehicleInstance;
    private VehicleInstance climbVehicleInstance;

    // Climb
    private float climbHeight;
    private float climbTop;

    // Settings
    private float resolution;
    private float skin;
    private float stepHeight;

    // Bounds
    private float[] boxMin;
    private float[] boxMax;

    // Cargo
    private FloatArrayList cargoBoxes;

    // Scratch
    private Vector3 offsetScratch;
    private Vector3 modelScratch;
    private Vector3 moveScratch;
    private int[] cellScratch;

    // Internal \\

    @Override
    protected void create() {

        // Riders
        this.entity2VehicleRider = new Object2ObjectOpenHashMap<>();
        this.vehicleRiderInstances = new ObjectArrayList<>();

        // Settings
        this.resolution = EngineSetting.SUB_VOXEL_RESOLUTION;
        this.skin = PhysicsSetting.COLLISION_SKIN_BLOCKS;
        this.stepHeight = PhysicsSetting.STEP_UP_HEIGHT_BLOCKS;

        // Box
        this.boxMin = new float[EngineSetting.AXIS_COUNT];
        this.boxMax = new float[EngineSetting.AXIS_COUNT];

        // Cargo Boxes
        this.cargoBoxes = new FloatArrayList();

        // Scratch
        this.offsetScratch = new Vector3();
        this.modelScratch = new Vector3();
        this.moveScratch = new Vector3();
        this.cellScratch = new int[EngineSetting.AXIS_COUNT];
    }

    @Override
    protected void get() {

        this.playerManager = get(PlayerManager.class);
        this.vehicleManager = get(VehicleManager.class);
        this.vehicleAirBranch = get(VehicleAirBranch.class);
    }

    // Carry \\

    void carryRiders() {

        ObjectIterator<Object2ObjectMap.Entry<EntityInstance, VehicleRiderInstance>> iterator = entity2VehicleRider
                .object2ObjectEntrySet()
                .fastIterator();

        while (iterator.hasNext()) {

            Object2ObjectMap.Entry<EntityInstance, VehicleRiderInstance> entry = iterator.next();
            VehicleRiderInstance vehicleRiderInstance = entry.getValue();
            VehicleInstance vehicleInstance = vehicleRiderInstance.getVehicleInstance();

            if (!vehicleManager.getVehicles().contains(vehicleInstance)) {
                iterator.remove();
                releaseRider(vehicleRiderInstance);
                continue;
            }

            placeOnDeck(entry.getKey(), vehicleRiderInstance, vehicleInstance);
        }
    }

    private void placeOnDeck(
            EntityInstance entityInstance,
            VehicleRiderInstance vehicleRiderInstance,
            VehicleInstance vehicleInstance) {

        Vector3 feet = vehicleRiderInstance.getFeet();
        Vector3 size = entityInstance.getSize();
        WorldPositionStruct worldPositionStruct = entityInstance.getWorldPositionStruct();
        WorldPositionStruct vehicleWorldPositionStruct = vehicleInstance.getWorldPositionStruct();

        VehicleSpaceUtility.modelToOffset(vehicleInstance, feet.x, feet.y, feet.z, offsetScratch);

        worldPositionStruct.getPosition().set(
                vehicleWorldPositionStruct.getPosition().x + offsetScratch.x - size.x * EngineSetting.HALF,
                vehicleWorldPositionStruct.getPosition().y + offsetScratch.y,
                vehicleWorldPositionStruct.getPosition().z + offsetScratch.z - size.z * EngineSetting.HALF);
        worldPositionStruct.setChunkCoordinate(vehicleWorldPositionStruct.getChunkCoordinate());
        WorldPositionUtility.settleChunk(vehicleInstance.getWorldHandle(), worldPositionStruct);

        float heading = VehicleSpaceUtility.resolveHeading(vehicleInstance);

        vehicleRiderInstance.addTurn(wrapAngle(heading - vehicleRiderInstance.getHeading()));
        vehicleRiderInstance.setHeading(heading);
    }

    // Climb \\

    public boolean refreshClimb(EntityInstance entityInstance, boolean touchingLiquid) {

        this.climbVehicleInstance = null;
        this.groundVehicleInstance = null;

        EntityInputHandle entityInputHandle = entityInstance.getEntityInputHandle();
        boolean climbing = entityInputHandle.isForward() || entityInputHandle.isBack() || entityInputHandle.isJump();

        if (!climbing && (touchingLiquid || entityInstance.getEntityStateHandle().isGrounded()))
            return false;

        WorldPositionStruct worldPositionStruct = entityInstance.getWorldPositionStruct();
        Vector3 position = worldPositionStruct.getPosition();
        Vector3 size = entityInstance.getSize();
        ObjectArrayList<VehicleInstance> vehicles = vehicleManager.getVehicles();

        for (int i = 0; i < vehicles.size(); i++) {

            VehicleInstance vehicleInstance = vehicles.get(i);

            if (!isNear(vehicleInstance, entityInstance, 0f))
                continue;

            VehicleSpaceUtility.toModel(
                    vehicleInstance,
                    worldPositionStruct.getChunkCoordinate(),
                    position.x + size.x * EngineSetting.HALF,
                    position.y + size.y * EngineSetting.HALF,
                    position.z + size.z * EngineSetting.HALF,
                    modelScratch);

            float top = resolveClimbTop(vehicleInstance, modelScratch);

            if (top != VehicleSetting.VEHICLE_CLIMB_NONE) {
                this.climbVehicleInstance = vehicleInstance;
                this.climbHeight = modelScratch.y;
                this.climbTop = top;
                return true;
            }
        }

        return false;
    }

    private float resolveClimbTop(VehicleInstance vehicleInstance, Vector3 model) {

        VehicleHandle vehicleHandle = vehicleInstance.getVehicleHandle();
        float x = model.x * resolution;
        float y = model.y * resolution;
        float z = model.z * resolution;
        float top = VehicleSetting.VEHICLE_CLIMB_NONE;

        for (int zone = 0; zone < vehicleHandle.getClimbZoneCount(); zone++)
            if (vehicleInstance.isFitted(vehicleHandle.getClimbZonePart(zone))
                    && x >= vehicleHandle.getClimbZoneBound(zone, EngineSetting.BOX_MIN_X)
                    && y >= vehicleHandle.getClimbZoneBound(zone, EngineSetting.BOX_MIN_Y)
                    && z >= vehicleHandle.getClimbZoneBound(zone, EngineSetting.BOX_MIN_Z)
                    && x < vehicleHandle.getClimbZoneBound(zone, EngineSetting.BOX_MAX_X)
                    && y < vehicleHandle.getClimbZoneBound(zone, EngineSetting.BOX_MAX_Y)
                    && z < vehicleHandle.getClimbZoneBound(zone, EngineSetting.BOX_MAX_Z))
                top = Math.max(top, vehicleHandle.getClimbZoneBound(zone, EngineSetting.BOX_MAX_Y) / resolution);

        return top;
    }

    public void climb(Vector3 movement, EntityInstance entityInstance) {

        EntityInputHandle entityInputHandle = entityInstance.getEntityInputHandle();
        EntityStateHandle entityStateHandle = entityInstance.getEntityStateHandle();
        int direction = entityInputHandle.isForward() || entityInputHandle.isJump() ? 1
                : (entityInputHandle.isBack() ? -1 : 0);
        boolean cresting = direction > 0 && climbHeight >= climbTop - VehicleSetting.VEHICLE_CLIMB_CREST_HEIGHT;
        float share = direction == 0 ? VehicleSetting.VEHICLE_CLIMB_SIDESTEP_SHARE : cresting ? 1f : 0f;
        float rise = direction * VehicleSetting.VEHICLE_CLIMB_SPEED * internal.getDeltaTime();

        entityStateHandle.getGravityVelocity().set(0f, 0f, 0f);
        entityStateHandle.getHorizontalVelocity().multiply(share);
        entityStateHandle.setMovementState(EntityState.IDLE);

        VehicleSpaceUtility.toWorldDirection(climbVehicleInstance, 0f, 1f, 0f, moveScratch);
        movement.set(
                movement.x * share + moveScratch.x * rise,
                moveScratch.y * rise,
                movement.z * share + moveScratch.z * rise);
    }

    // Collide \\

    public boolean collide(Vector3 movement, EntityInstance entityInstance) {

        ObjectArrayList<VehicleInstance> vehicles = vehicleManager.getVehicles();
        float reach = movement.length();

        for (int i = 0; i < vehicles.size(); i++) {

            VehicleInstance vehicleInstance = vehicles.get(i);

            if (isNear(vehicleInstance, entityInstance, reach)
                    && collideWith(vehicleInstance, movement, entityInstance))
                this.groundVehicleInstance = vehicleInstance;
        }

        return groundVehicleInstance != null;
    }

    private boolean collideWith(VehicleInstance vehicleInstance, Vector3 movement, EntityInstance entityInstance) {

        WorldPositionStruct worldPositionStruct = entityInstance.getWorldPositionStruct();
        Vector3 position = worldPositionStruct.getPosition();
        Vector3 size = entityInstance.getSize();

        VehicleSpaceUtility.toModel(
                vehicleInstance,
                worldPositionStruct.getChunkCoordinate(),
                position.x + size.x * EngineSetting.HALF,
                position.y + size.y * EngineSetting.HALF,
                position.z + size.z * EngineSetting.HALF,
                modelScratch);
        VehicleSpaceUtility.toModelDirection(vehicleInstance, movement.x, movement.y, movement.z, moveScratch);

        setBox(modelScratch, size);

        float lift = resolveUnstick(vehicleInstance);

        translate(EngineSetting.AXIS_Y, lift);
        gatherCargoBoxes(vehicleInstance, moveScratch);
        gatherTreads(vehicleInstance);

        float requestedY = moveScratch.y;
        float moveY = sweep(vehicleInstance, EngineSetting.AXIS_Y, requestedY);

        translate(EngineSetting.AXIS_Y, moveY);

        if (movement.y < 0f && moveY > requestedY)
            grip(vehicleInstance, movement.y);

        float requestedX = moveScratch.x;
        float requestedZ = moveScratch.z;
        float moveX = sweep(vehicleInstance, EngineSetting.AXIS_X, requestedX);

        translate(EngineSetting.AXIS_X, moveX);

        float moveZ = sweep(vehicleInstance, EngineSetting.AXIS_Z, requestedZ);

        translate(EngineSetting.AXIS_Z, moveZ);

        boolean landed = lift > 0f || requestedY < 0f && moveY > requestedY + skin;
        boolean blocked = moveX != requestedX || moveZ != requestedZ;

        if (blocked && entityInstance.getEntityStateHandle().isGrounded())
            stepUp(vehicleInstance, moveX, moveY, moveZ, entityInstance);
        else
            moveScratch.set(moveX, moveY, moveZ);

        if (lift == 0f && moveScratch.x == requestedX && moveScratch.y == requestedY && moveScratch.z == requestedZ)
            return false;

        moveScratch.y += lift;

        VehicleSpaceUtility.toWorldDirection(vehicleInstance, moveScratch.x, moveScratch.y, moveScratch.z, movement);

        return landed;
    }

    private void grip(VehicleInstance vehicleInstance, float fall) {

        Matrix4 rotation = vehicleInstance.getRotation();

        if (rotation.getM11() < VehicleSetting.VEHICLE_RIDER_GRIP_UP)
            return;

        moveScratch.x -= rotation.getM10() * fall;
        moveScratch.z -= rotation.getM12() * fall;
    }

    // Unstick \\

    private float resolveUnstick(VehicleInstance vehicleInstance) {

        int firstZ = toSubVoxel(boxMin[EngineSetting.AXIS_Z] + skin);
        int lastZ = toSubVoxel(boxMax[EngineSetting.AXIS_Z] - skin);
        int firstX = toSubVoxel(boxMin[EngineSetting.AXIS_X] + skin);
        int lastX = toSubVoxel(boxMax[EngineSetting.AXIS_X] - skin);
        int bottom = toSubVoxel(boxMin[EngineSetting.AXIS_Y] + skin);
        int band = toSubVoxel(boxMin[EngineSetting.AXIS_Y] + VehicleSetting.VEHICLE_RIDER_UNSTICK_LIMIT);
        int highest = EngineSetting.INDEX_NOT_FOUND;

        for (int layer = bottom; layer <= band; layer++)
            if (isLayerSolid(vehicleInstance, EngineSetting.AXIS_Y, layer,
                    EngineSetting.AXIS_Z, firstZ, lastZ, EngineSetting.AXIS_X, firstX, lastX))
                highest = layer;

        if (highest == EngineSetting.INDEX_NOT_FOUND)
            return 0f;

        float lift = (highest + 1) / resolution - boxMin[EngineSetting.AXIS_Y] + skin;
        int top = toSubVoxel(boxMax[EngineSetting.AXIS_Y] + lift - skin);

        for (int layer = highest + 1; layer <= top; layer++)
            if (isLayerSolid(vehicleInstance, EngineSetting.AXIS_Y, layer,
                    EngineSetting.AXIS_Z, firstZ, lastZ, EngineSetting.AXIS_X, firstX, lastX))
                return 0f;

        return lift;
    }

    // Step Up \\

    private void stepUp(
            VehicleInstance vehicleInstance,
            float moveX,
            float moveY,
            float moveZ,
            EntityInstance entityInstance) {

        float intendedX = moveScratch.x;
        float intendedZ = moveScratch.z;

        translate(EngineSetting.AXIS_X, -moveX);
        translate(EngineSetting.AXIS_Z, -moveZ);

        float rise = sweep(vehicleInstance, EngineSetting.AXIS_Y, stepHeight);

        translate(EngineSetting.AXIS_Y, rise);

        float stepX = sweep(vehicleInstance, EngineSetting.AXIS_X, intendedX);

        translate(EngineSetting.AXIS_X, stepX);

        float stepZ = sweep(vehicleInstance, EngineSetting.AXIS_Z, intendedZ);

        translate(EngineSetting.AXIS_Z, stepZ);

        float settle = sweep(vehicleInstance, EngineSetting.AXIS_Y, -rise);
        float lift = rise + settle;

        boolean climbed = lift > skin
                && horizontalDistance(stepX, stepZ) > horizontalDistance(moveX, moveZ) + skin;

        if (!climbed) {
            moveScratch.set(moveX, moveY, moveZ);
            return;
        }

        moveScratch.set(stepX, moveY + lift, stepZ);

        EntityStateHandle entityStateHandle = entityInstance.getEntityStateHandle();

        entityStateHandle.setGroundOffset(entityStateHandle.getGroundOffset() - lift);
    }

    private float horizontalDistance(float x, float z) {
        return (float) Math.sqrt(x * x + z * z);
    }

    // Cargo Boxes \\

    private void gatherCargoBoxes(VehicleInstance vehicleInstance, Vector3 move) {

        cargoBoxes.clear();

        ObjectArrayList<VehicleCargoInstance> cargo = vehicleInstance.getCargo();

        for (int i = 0; i < cargo.size(); i++) {

            VehicleCargoInstance itemVehicleCargoInstance = cargo.get(i);

            if (!itemVehicleCargoInstance.getItemInstance().getItemDefinitionHandle().isSolid())
                continue;

            float minX = itemVehicleCargoInstance.getMinX() / resolution;
            float minY = itemVehicleCargoInstance.getMinY() / resolution;
            float minZ = itemVehicleCargoInstance.getMinZ() / resolution;
            float maxX = itemVehicleCargoInstance.getMaxX() / resolution;
            float maxY = itemVehicleCargoInstance.getMaxY() / resolution;
            float maxZ = itemVehicleCargoInstance.getMaxZ() / resolution;

            if (maxX <= boxMin[EngineSetting.AXIS_X] + Math.min(move.x, 0f) - skin
                    || minX >= boxMax[EngineSetting.AXIS_X] + Math.max(move.x, 0f) + skin
                    || maxY <= boxMin[EngineSetting.AXIS_Y] + Math.min(move.y, 0f) - skin
                    || minY >= boxMax[EngineSetting.AXIS_Y] + Math.max(move.y, 0f) + stepHeight + skin
                    || maxZ <= boxMin[EngineSetting.AXIS_Z] + Math.min(move.z, 0f) - skin
                    || minZ >= boxMax[EngineSetting.AXIS_Z] + Math.max(move.z, 0f) + skin)
                continue;

            cargoBoxes.add(minX);
            cargoBoxes.add(minY);
            cargoBoxes.add(minZ);
            cargoBoxes.add(maxX);
            cargoBoxes.add(maxY);
            cargoBoxes.add(maxZ);
        }
    }

    private void gatherTreads(VehicleInstance vehicleInstance) {

        VehicleFlightStruct vehicleFlightStruct = vehicleInstance.getVehicleHandle().getFlight();
        IntArrayList rampDoors = vehicleFlightStruct.getRampDoors();
        int treadFloats = VehicleSetting.VEHICLE_RAMP_TREADS * EngineSetting.BOX_INT_STRIDE;

        for (int ramp = 0; ramp < rampDoors.size(); ramp++)
            if (vehicleInstance.getDoorOpening(rampDoors.getInt(ramp)) >= 1f)
                cargoBoxes.addElements(cargoBoxes.size(), vehicleFlightStruct.getTreads().elements(),
                        ramp * treadFloats, treadFloats);
    }

    private float sweepCargo(int axis, float distance) {

        if (distance == 0f || cargoBoxes.isEmpty())
            return distance;

        int tangentA = (axis + 1) % EngineSetting.AXIS_COUNT;
        int tangentB = (axis + EngineSetting.AXIS_SECOND_TANGENT_STEP) % EngineSetting.AXIS_COUNT;
        float[] boxes = cargoBoxes.elements();

        for (int box = 0; box < cargoBoxes.size(); box += EngineSetting.BOX_INT_STRIDE) {

            int min = box;
            int max = box + EngineSetting.AXIS_COUNT;

            if (boxes[max + tangentA] <= boxMin[tangentA] + skin || boxes[min + tangentA] >= boxMax[tangentA] - skin)
                continue;

            if (boxes[max + tangentB] <= boxMin[tangentB] + skin || boxes[min + tangentB] >= boxMax[tangentB] - skin)
                continue;

            if (distance > 0f) {

                float face = boxes[min + axis];
                float lead = boxMax[axis];

                if (face >= lead - skin)
                    distance = Math.min(distance, Math.max(face - lead - skin, 0f));

                continue;
            }

            float face = boxes[max + axis];
            float lead = boxMin[axis];

            if (face <= lead + skin)
                distance = Math.max(distance, -Math.max(lead - face - skin, 0f));
        }

        return distance;
    }

    // Sweep \\

    private float sweep(VehicleInstance vehicleInstance, int axis, float distance) {
        return sweepCargo(axis, sweepGrid(vehicleInstance, axis, distance));
    }

    private float sweepGrid(VehicleInstance vehicleInstance, int axis, float distance) {

        if (distance == 0f)
            return 0f;

        int tangentA = (axis + 1) % EngineSetting.AXIS_COUNT;
        int tangentB = (axis + EngineSetting.AXIS_SECOND_TANGENT_STEP) % EngineSetting.AXIS_COUNT;

        int firstA = toSubVoxel(boxMin[tangentA] + skin);
        int lastA = toSubVoxel(boxMax[tangentA] - skin);
        int firstB = toSubVoxel(boxMin[tangentB] + skin);
        int lastB = toSubVoxel(boxMax[tangentB] - skin);

        if (distance > 0f) {

            float lead = boxMax[axis];
            int lastLayer = toSubVoxel(lead + distance);

            for (int layer = toSubVoxel(lead - skin); layer <= lastLayer; layer++) {

                float face = layer / resolution;

                if (face < lead - skin)
                    continue;

                if (isLayerSolid(vehicleInstance, axis, layer, tangentA, firstA, lastA, tangentB, firstB, lastB))
                    return Math.min(distance, Math.max(face - lead - skin, 0f));
            }

            return distance;
        }

        float lead = boxMin[axis];
        int lastLayer = toSubVoxel(lead + distance);

        for (int layer = toSubVoxel(lead + skin); layer >= lastLayer; layer--) {

            float face = (layer + 1) / resolution;

            if (face > lead + skin)
                continue;

            if (isLayerSolid(vehicleInstance, axis, layer, tangentA, firstA, lastA, tangentB, firstB, lastB))
                return Math.max(distance, -Math.max(lead - face - skin, 0f));
        }

        return distance;
    }

    private boolean isLayerSolid(
            VehicleInstance vehicleInstance,
            int axis, int layer,
            int tangentA, int firstA, int lastA,
            int tangentB, int firstB, int lastB) {

        cellScratch[axis] = layer;

        for (int a = firstA; a <= lastA; a++)
            for (int b = firstB; b <= lastB; b++) {

                cellScratch[tangentA] = a;
                cellScratch[tangentB] = b;

                if (VehicleSpaceUtility.isSolid(
                        vehicleInstance,
                        cellScratch[EngineSetting.AXIS_X],
                        cellScratch[EngineSetting.AXIS_Y],
                        cellScratch[EngineSetting.AXIS_Z]))
                    return true;
            }

        return false;
    }

    // Box \\

    private void setBox(Vector3 center, Vector3 size) {

        boxMin[EngineSetting.AXIS_X] = center.x - size.x * EngineSetting.HALF;
        boxMin[EngineSetting.AXIS_Y] = center.y - size.y * EngineSetting.HALF;
        boxMin[EngineSetting.AXIS_Z] = center.z - size.z * EngineSetting.HALF;

        boxMax[EngineSetting.AXIS_X] = center.x + size.x * EngineSetting.HALF;
        boxMax[EngineSetting.AXIS_Y] = center.y + size.y * EngineSetting.HALF;
        boxMax[EngineSetting.AXIS_Z] = center.z + size.z * EngineSetting.HALF;
    }

    private void translate(int axis, float distance) {

        boxMin[axis] += distance;
        boxMax[axis] += distance;
    }

    // Record \\

    public void record(EntityInstance entityInstance, boolean swimming) {

        VehicleInstance vehicleInstance = climbVehicleInstance != null ? climbVehicleInstance : groundVehicleInstance;
        VehicleRiderInstance vehicleRiderInstance = entity2VehicleRider.get(entityInstance);

        if (vehicleInstance == null && vehicleRiderInstance != null
                && isNear(vehicleRiderInstance.getVehicleInstance(), entityInstance, VehicleSetting.VEHICLE_RIDER_REACH)
                && (!swimming || isOverDeck(vehicleRiderInstance.getVehicleInstance(), entityInstance)))
            vehicleInstance = vehicleRiderInstance.getVehicleInstance();

        if (vehicleInstance == null) {

            if (vehicleRiderInstance != null && vehicleRiderInstance.getVehicleInstance().getVoyage().isUnderway())
                returnToDeck(entityInstance, vehicleRiderInstance);
            else
                releaseEntity(entityInstance);

            return;
        }

        if (vehicleRiderInstance == null) {
            vehicleRiderInstance = obtainRider();
            entity2VehicleRider.put(entityInstance, vehicleRiderInstance);
        }

        WorldPositionStruct worldPositionStruct = entityInstance.getWorldPositionStruct();
        Vector3 position = worldPositionStruct.getPosition();
        Vector3 size = entityInstance.getSize();

        vehicleRiderInstance.board(vehicleInstance);
        vehicleRiderInstance.setHeading(VehicleSpaceUtility.resolveHeading(vehicleInstance));
        VehicleSpaceUtility.toModel(
                vehicleInstance,
                worldPositionStruct.getChunkCoordinate(),
                position.x + size.x * EngineSetting.HALF,
                position.y,
                position.z + size.z * EngineSetting.HALF,
                vehicleRiderInstance.getFeet());

        if (groundVehicleInstance == vehicleInstance)
            vehicleRiderInstance.standOnDeck();
    }

    private void returnToDeck(EntityInstance entityInstance, VehicleRiderInstance vehicleRiderInstance) {

        vehicleRiderInstance.returnToDeck();
        entityInstance.getEntityStateHandle().getGravityVelocity().set(0f, 0f, 0f);
        placeOnDeck(entityInstance, vehicleRiderInstance, vehicleRiderInstance.getVehicleInstance());
    }

    // Voyage \\

    void crossTo(VehicleInstance vehicleInstance, WorldHandle worldHandle) {

        ObjectIterator<Object2ObjectMap.Entry<EntityInstance, VehicleRiderInstance>> iterator = entity2VehicleRider
                .object2ObjectEntrySet()
                .fastIterator();

        while (iterator.hasNext()) {

            Object2ObjectMap.Entry<EntityInstance, VehicleRiderInstance> entry = iterator.next();

            if (entry.getValue().getVehicleInstance() != vehicleInstance)
                continue;

            placeOnDeck(entry.getKey(), entry.getValue(), vehicleInstance);
            playerManager.crossTo(entry.getKey(), worldHandle);
        }
    }

    public boolean isSheltered(EntityInstance entityInstance) {

        VehicleRiderInstance vehicleRiderInstance = entity2VehicleRider.get(entityInstance);

        if (vehicleRiderInstance == null || !vehicleRiderInstance.getVehicleInstance().getVehicleHandle().isFlying())
            return false;

        return vehicleAirBranch.isShielded(vehicleRiderInstance.getVehicleInstance())
                || vehicleAirBranch.isSealed(vehicleRiderInstance.getVehicleInstance(), vehicleRiderInstance.getFeet(),
                        entityInstance.getEyeHeight());
    }

    // Weight \\

    public float resolveShelterReach(EntityInstance entityInstance) {
        return isSheltered(entityInstance)
                ? entity2VehicleRider.get(entityInstance).getVehicleInstance().getVehicleHandle().getBoundingRadius()
                : 0f;
    }

    public float resolveGravityMultiplier(EntityInstance entityInstance) {

        VehicleInstance vehicleInstance = findVehicle(entityInstance);

        return vehicleInstance == null || vehicleInstance.getFlight().isLanded()
                || !vehicleInstance.getVehicleHandle().getFlight().hasGravityDrive()
                        ? entityInstance.getWorldHandle().getGravityMultiplier()
                        : 1f;
    }

    public boolean isWeightless(EntityInstance entityInstance) {

        VehicleInstance vehicleInstance = findVehicle(entityInstance);

        return vehicleInstance != null && vehicleInstance.getVoyage().isUnderway()
                && !vehicleInstance.getVehicleHandle().getFlight().hasGravityDrive();
    }

    public void drift(Vector3 movement, EntityInstance entityInstance) {

        EntityInputHandle entityInputHandle = entityInstance.getEntityInputHandle();
        int direction = (entityInputHandle.isJump() ? 1 : 0) - (entityInputHandle.isSprint() ? 1 : 0);

        entityInstance.getEntityStateHandle().getGravityVelocity().set(0f, 0f, 0f);
        entityInstance.getEntityStateHandle().setMovementState(EntityState.IDLE);
        movement.y += direction * VehicleSetting.VEHICLE_DRIFT_SPEED * internal.getDeltaTime();
    }

    boolean hasRider(VehicleInstance vehicleInstance) {

        ObjectIterator<Object2ObjectMap.Entry<EntityInstance, VehicleRiderInstance>> iterator = entity2VehicleRider
                .object2ObjectEntrySet()
                .fastIterator();

        while (iterator.hasNext())
            if (iterator.next().getValue().getVehicleInstance() == vehicleInstance)
                return true;

        return false;
    }

    // Riders \\

    VehicleInstance findVehicle(EntityInstance entityInstance) {

        VehicleRiderInstance vehicleRiderInstance = entity2VehicleRider.get(entityInstance);

        return vehicleRiderInstance == null ? null : vehicleRiderInstance.getVehicleInstance();
    }

    public float takeTurn(EntityInstance entityInstance) {

        VehicleRiderInstance vehicleRiderInstance = entity2VehicleRider.get(entityInstance);

        return vehicleRiderInstance == null ? 0f : vehicleRiderInstance.takeTurn();
    }

    void releaseVehicle(VehicleInstance vehicleInstance) {

        ObjectIterator<Object2ObjectMap.Entry<EntityInstance, VehicleRiderInstance>> iterator = entity2VehicleRider
                .object2ObjectEntrySet()
                .fastIterator();

        while (iterator.hasNext()) {

            VehicleRiderInstance vehicleRiderInstance = iterator.next().getValue();

            if (vehicleRiderInstance.getVehicleInstance() != vehicleInstance)
                continue;

            iterator.remove();
            releaseRider(vehicleRiderInstance);
        }
    }

    void releaseEntity(EntityInstance entityInstance) {

        VehicleRiderInstance vehicleRiderInstance = entity2VehicleRider.remove(entityInstance);

        if (vehicleRiderInstance != null)
            releaseRider(vehicleRiderInstance);
    }

    private VehicleRiderInstance obtainRider() {

        if (!vehicleRiderInstances.isEmpty())
            return vehicleRiderInstances.pop();

        VehicleRiderInstance vehicleRiderInstance = create(VehicleRiderInstance.class);

        vehicleRiderInstance.constructor();

        return vehicleRiderInstance;
    }

    private void releaseRider(VehicleRiderInstance vehicleRiderInstance) {

        vehicleRiderInstance.leave();
        vehicleRiderInstances.push(vehicleRiderInstance);
    }

    // Utility \\

    private boolean isNear(VehicleInstance vehicleInstance, EntityInstance entityInstance, float margin) {

        WorldPositionStruct worldPositionStruct = entityInstance.getWorldPositionStruct();
        Vector3 position = worldPositionStruct.getPosition();
        Vector3 size = entityInstance.getSize();

        if (vehicleInstance.getWorldHandle() != entityInstance.getWorldHandle())
            return false;

        VehicleSpaceUtility.toOffset(
                vehicleInstance,
                worldPositionStruct.getChunkCoordinate(),
                position.x + size.x * EngineSetting.HALF,
                position.y + size.y * EngineSetting.HALF,
                position.z + size.z * EngineSetting.HALF,
                offsetScratch);

        float reach = vehicleInstance.getVehicleHandle().getBoundingRadius() + size.length() + margin;

        return offsetScratch.lengthSquared() <= reach * reach;
    }

    private boolean isOverDeck(VehicleInstance vehicleInstance, EntityInstance entityInstance) {

        WorldPositionStruct worldPositionStruct = entityInstance.getWorldPositionStruct();
        Vector3 position = worldPositionStruct.getPosition();
        Vector3 size = entityInstance.getSize();
        VehicleHandle vehicleHandle = vehicleInstance.getVehicleHandle();

        VehicleSpaceUtility.toModel(
                vehicleInstance,
                worldPositionStruct.getChunkCoordinate(),
                position.x + size.x * EngineSetting.HALF,
                position.y + size.y * EngineSetting.HALF,
                position.z + size.z * EngineSetting.HALF,
                modelScratch);

        float x = modelScratch.x * resolution;
        float z = modelScratch.z * resolution;

        return x >= vehicleHandle.getMinX() && x < vehicleHandle.getMaxX()
                && z >= vehicleHandle.getMinZ() && z < vehicleHandle.getMaxZ()
                && modelScratch.y * resolution >= vehicleHandle.getMinY();
    }

    private int toSubVoxel(float blocks) {
        return (int) Math.floor(blocks * resolution);
    }

    private float wrapAngle(float angle) {

        float turn = EngineSetting.FULL_TURN_RADIANS;

        return angle - turn * (float) Math.floor((angle + Math.PI) / turn);
    }
}
