package application.bootstrap.vehiclepipeline.vehiclemanager;

import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.species.SpeciesTraceStruct;
import application.bootstrap.vehiclepipeline.VehicleSetting;
import application.bootstrap.vehiclepipeline.vehicle.VehicleAirStruct;
import application.bootstrap.vehiclepipeline.vehicle.VehicleCargoInstance;
import application.bootstrap.vehiclepipeline.vehicle.VehicleFlightInstance;
import application.bootstrap.vehiclepipeline.vehicle.VehicleFlightStruct;
import application.bootstrap.vehiclepipeline.vehicle.VehicleInstance;
import application.bootstrap.vehiclepipeline.vehicle.VehiclePartControl;
import application.bootstrap.vehiclepipeline.vehicle.VehiclePartStruct;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class VehicleAirBranch extends BranchPackage {

    /*
     * Keeps the air in. A vehicle type's boxes are laid into cells half a metre across as it is assembled, and a box
     * that spans a cell in two directions walls it off; doors, hatches, lids and ramps are walls while they stand shut,
     * and so is any solid cargo, a cabin door among it. Air outside runs in from every side through whatever is open,
     * and what it cannot reach is sealed. That is worked out again only after something aboard opened, shut or moved. A
     * vehicle holds its air when its shield is up and life support fills it, or when the place it is steered from is
     * sealed, and a door that would let the air out is known before it opens. The drafting table asks the same of a
     * design with everything aboard shut.
     */

    // Scratch
    private IntArrayList reachedCells;
    private long[] barriers;
    private long[] surveyOpenAir;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.reachedCells = new IntArrayList();
        this.barriers = new long[0];
        this.surveyOpenAir = new long[0];
    }

    // Build \\

    VehicleAirStruct build(ObjectArrayList<VehiclePartStruct> parts, int[] bounds) {

        int originX = toCell(bounds[EngineSetting.BOX_MIN_X]) - 1;
        int originY = toCell(bounds[EngineSetting.BOX_MIN_Y]) - 1;
        int originZ = toCell(bounds[EngineSetting.BOX_MIN_Z]) - 1;
        VehicleAirStruct vehicleAirStruct = new VehicleAirStruct(
                originX, originY, originZ,
                toCell(bounds[EngineSetting.BOX_MAX_X] - 1) + 1 - originX + 1,
                toCell(bounds[EngineSetting.BOX_MAX_Y] - 1) + 1 - originY + 1,
                toCell(bounds[EngineSetting.BOX_MAX_Z] - 1) + 1 - originZ + 1);

        for (int partIndex = 0; partIndex < parts.size(); partIndex++) {

            VehiclePartStruct vehiclePartStruct = parts.get(partIndex);

            if (!vehiclePartStruct.getRole().isSolid())
                continue;

            for (int box = 0; box < vehiclePartStruct.getBoxCount(); box++)
                wall(vehicleAirStruct, vehiclePartStruct, box);
        }

        return vehicleAirStruct;
    }

    private void wall(VehicleAirStruct vehicleAirStruct, VehiclePartStruct vehiclePartStruct, int box) {

        boolean door = vehiclePartStruct.getRole().getControl() == VehiclePartControl.OPEN;

        fill(vehicleAirStruct, vehicleAirStruct.getWalls(),
                door ? vehiclePartStruct.getDoorIndex() : EngineSetting.INDEX_NOT_FOUND,
                vehiclePartStruct.getBoxBound(box, EngineSetting.BOX_MIN_X),
                vehiclePartStruct.getBoxBound(box, EngineSetting.BOX_MIN_Y),
                vehiclePartStruct.getBoxBound(box, EngineSetting.BOX_MIN_Z),
                vehiclePartStruct.getBoxBound(box, EngineSetting.BOX_MAX_X),
                vehiclePartStruct.getBoxBound(box, EngineSetting.BOX_MAX_Y),
                vehiclePartStruct.getBoxBound(box, EngineSetting.BOX_MAX_Z));
    }

    private void fill(
            VehicleAirStruct vehicleAirStruct,
            long[] walls,
            int doorIndex,
            int minX,
            int minY,
            int minZ,
            int maxX,
            int maxY,
            int maxZ) {
        for (int y = toCell(minY); y <= toCell(maxY - 1); y++)
            for (int z = toCell(minZ); z <= toCell(maxZ - 1); z++)
                for (int x = toCell(minX); x <= toCell(maxX - 1); x++) {

                    if (!vehicleAirStruct.contains(x, y, z)
                            || span(x, minX, maxX) + span(y, minY, maxY) + span(z, minZ, maxZ)
                                    < VehicleSetting.AIR_WALL_SPANS)
                        continue;

                    int cell = vehicleAirStruct.toCell(x, y, z);

                    if (doorIndex == EngineSetting.INDEX_NOT_FOUND)
                        mark(walls, cell);
                    else
                        vehicleAirStruct.setDoor(cell, doorIndex);
                }
    }

    private static int span(int cell, int min, int max) {

        int from = Math.max(min, cell * VehicleSetting.AIR_CELL_SUB_VOXELS);
        int to = Math.min(max, (cell + 1) * VehicleSetting.AIR_CELL_SUB_VOXELS);

        return to - from >= VehicleSetting.AIR_SPAN_SUB_VOXELS ? 1 : 0;
    }

    // Survey \\

    boolean isAirtight(ObjectArrayList<VehiclePartStruct> parts, int[] bounds, IntArrayList cargoBoxes) {

        VehiclePartStruct steeringVehiclePartStruct = findSteeringPart(parts);

        if (steeringVehiclePartStruct == null)
            return false;

        VehicleAirStruct vehicleAirStruct = build(parts, bounds);

        this.surveyOpenAir = reserve(surveyOpenAir, vehicleAirStruct.getWordCount());
        clearBarriers(vehicleAirStruct);

        for (int box = 0; box < cargoBoxes.size(); box += EngineSetting.BOX_INT_STRIDE)
            fill(vehicleAirStruct, barriers, EngineSetting.INDEX_NOT_FOUND,
                    cargoBoxes.getInt(box + EngineSetting.BOX_MIN_X),
                    cargoBoxes.getInt(box + EngineSetting.BOX_MIN_Y),
                    cargoBoxes.getInt(box + EngineSetting.BOX_MIN_Z),
                    cargoBoxes.getInt(box + EngineSetting.BOX_MAX_X),
                    cargoBoxes.getInt(box + EngineSetting.BOX_MAX_Y),
                    cargoBoxes.getInt(box + EngineSetting.BOX_MAX_Z));

        flood(vehicleAirStruct, null, surveyOpenAir);

        return !isReached(vehicleAirStruct, surveyOpenAir, steeringVehiclePartStruct);
    }

    private static VehiclePartStruct findSteeringPart(ObjectArrayList<VehiclePartStruct> parts) {

        for (int i = 0; i < parts.size(); i++)
            if (parts.get(i).getRole().getControl() == VehiclePartControl.STEER)
                return parts.get(i);

        return null;
    }

    // Update \\

    void step(VehicleInstance vehicleInstance) {

        VehicleFlightInstance vehicleFlightInstance = vehicleInstance.getFlight();

        if (vehicleFlightInstance.isAirStale())
            refresh(vehicleInstance, vehicleFlightInstance);

        if (vehicleInstance.getVoyage().isUnderway())
            vehicleFlightInstance.setOutsideBreathable(false);
        else if (vehicleInstance.getHelmsman() != null)
            vehicleFlightInstance.setOutsideBreathable(isBreathable(
                    vehicleInstance.getHelmsman(), vehicleInstance.getWorldHandle(),
                    vehicleInstance.getWorldPositionStruct().getPosition().y - WorldSetting.TERRAIN_SEA_LEVEL_BLOCKS));
    }

    private void refresh(VehicleInstance vehicleInstance, VehicleFlightInstance vehicleFlightInstance) {

        VehicleAirStruct vehicleAirStruct = vehicleInstance.getVehicleHandle().getFlight().getAir();
        ObjectArrayList<VehicleCargoInstance> cargo = vehicleInstance.getCargo();

        clearBarriers(vehicleAirStruct);

        for (int i = 0; i < cargo.size(); i++) {

            VehicleCargoInstance vehicleCargoInstance = cargo.get(i);

            if (vehicleCargoInstance.getItemInstance().getItemDefinitionHandle().isSolid())
                fill(vehicleAirStruct, barriers, EngineSetting.INDEX_NOT_FOUND,
                        vehicleCargoInstance.getMinX(), vehicleCargoInstance.getMinY(), vehicleCargoInstance.getMinZ(),
                        vehicleCargoInstance.getMaxX(), vehicleCargoInstance.getMaxY(), vehicleCargoInstance.getMaxZ());
        }

        flood(vehicleAirStruct, vehicleInstance, vehicleFlightInstance.getOpenAir());
        vehicleFlightInstance.setAirStale(false);
    }

    static boolean isBreathable(EntityInstance entityInstance, WorldHandle worldHandle, float altitude) {

        SpeciesTraceStruct breathSpeciesTraceStruct = entityInstance.getSpeciesHandle().getBreathSpeciesTraceStruct();

        return breathSpeciesTraceStruct == null || worldHandle.getAtmosphere().resolvePartialPressure(
                breathSpeciesTraceStruct.getParticleID(), altitude) >= breathSpeciesTraceStruct.getPartialPressure();
    }

    // Flood \\

    private void flood(VehicleAirStruct vehicleAirStruct, VehicleInstance vehicleInstance, long[] openAir) {

        int sizeX = vehicleAirStruct.getSizeX();
        int layer = sizeX * vehicleAirStruct.getSizeZ();
        int cells = vehicleAirStruct.getCellCount();

        for (int i = 0; i < vehicleAirStruct.getWordCount(); i++)
            openAir[i] = 0L;

        reachedCells.clear();
        reach(vehicleAirStruct, vehicleInstance, openAir, 0);

        while (!reachedCells.isEmpty()) {

            int cell = reachedCells.popInt();
            int x = cell % sizeX;
            int z = cell % layer / sizeX;

            if (x > 0)
                reach(vehicleAirStruct, vehicleInstance, openAir, cell - 1);

            if (x + 1 < sizeX)
                reach(vehicleAirStruct, vehicleInstance, openAir, cell + 1);

            if (z > 0)
                reach(vehicleAirStruct, vehicleInstance, openAir, cell - sizeX);

            if (z + 1 < vehicleAirStruct.getSizeZ())
                reach(vehicleAirStruct, vehicleInstance, openAir, cell + sizeX);

            if (cell >= layer)
                reach(vehicleAirStruct, vehicleInstance, openAir, cell - layer);

            if (cell + layer < cells)
                reach(vehicleAirStruct, vehicleInstance, openAir, cell + layer);
        }
    }

    private void reach(VehicleAirStruct vehicleAirStruct, VehicleInstance vehicleInstance, long[] openAir, int cell) {

        if (isMarked(openAir, cell) || isShut(vehicleAirStruct, vehicleInstance, cell))
            return;

        mark(openAir, cell);
        reachedCells.push(cell);
    }

    private boolean isShut(VehicleAirStruct vehicleAirStruct, VehicleInstance vehicleInstance, int cell) {

        if (isMarked(vehicleAirStruct.getWalls(), cell) || isMarked(barriers, cell))
            return true;

        int doorIndex = vehicleAirStruct.getDoorIndex(cell);

        return doorIndex != EngineSetting.INDEX_NOT_FOUND
                && (vehicleInstance == null || !vehicleInstance.isDoorOpen(doorIndex));
    }

    // Query \\

    boolean isShielded(VehicleInstance vehicleInstance) {
        return vehicleInstance.getVehicleHandle().getFlight().hasLifeSupport()
                && vehicleInstance.getFlight().isShielded();
    }

    boolean holdsAir(VehicleInstance vehicleInstance) {

        VehicleFlightStruct vehicleFlightStruct = vehicleInstance.getVehicleHandle().getFlight();

        return vehicleFlightStruct.hasLifeSupport() && vehicleFlightStruct.hasShield()
                && vehicleInstance.getFlight().getShieldCharge() > 0f
                || vehicleInstance.getVehicleHandle().hasHelm() && !isReached(vehicleFlightStruct.getAir(),
                        vehicleInstance.getFlight().getOpenAir(), vehicleInstance.getVehicleHandle().getHelm());
    }

    boolean isSealed(VehicleInstance vehicleInstance, Vector3 feet, float height) {

        VehicleAirStruct vehicleAirStruct = vehicleInstance.getVehicleHandle().getFlight().getAir();
        int x = toCell((int) Math.floor(feet.x * EngineSetting.SUB_VOXEL_RESOLUTION));
        int y = toCell((int) Math.floor((feet.y + height) * EngineSetting.SUB_VOXEL_RESOLUTION));
        int z = toCell((int) Math.floor(feet.z * EngineSetting.SUB_VOXEL_RESOLUTION));

        return vehicleAirStruct.contains(x, y, z)
                && !isMarked(vehicleInstance.getFlight().getOpenAir(), vehicleAirStruct.toCell(x, y, z));
    }

    boolean wouldVent(VehicleInstance vehicleInstance, VehiclePartStruct doorVehiclePartStruct) {
        return wouldVent(vehicleInstance,
                doorVehiclePartStruct.getMinX(), doorVehiclePartStruct.getMinY(), doorVehiclePartStruct.getMinZ(),
                doorVehiclePartStruct.getMaxX(), doorVehiclePartStruct.getMaxY(), doorVehiclePartStruct.getMaxZ());
    }

    boolean wouldVent(
            VehicleInstance vehicleInstance,
            int minX,
            int minY,
            int minZ,
            int maxX,
            int maxY,
            int maxZ) {

        if (isShielded(vehicleInstance))
            return false;

        VehicleAirStruct vehicleAirStruct = vehicleInstance.getVehicleHandle().getFlight().getAir();
        long[] openAir = vehicleInstance.getFlight().getOpenAir();

        for (int y = toCell(minY) - 1; y <= toCell(maxY - 1) + 1; y++)
            for (int z = toCell(minZ) - 1; z <= toCell(maxZ - 1) + 1; z++)
                for (int x = toCell(minX) - 1; x <= toCell(maxX - 1) + 1; x++)
                    if (vehicleAirStruct.contains(x, y, z) && isMarked(openAir, vehicleAirStruct.toCell(x, y, z)))
                        return true;

        return false;
    }

    private boolean isReached(
            VehicleAirStruct vehicleAirStruct,
            long[] openAir,
            VehiclePartStruct steeringVehiclePartStruct) {

        int top = toCell(steeringVehiclePartStruct.getMaxY() + VehicleSetting.AIR_CELL_SUB_VOXELS - 1);

        for (int z = toCell(steeringVehiclePartStruct.getMinZ()); z <= toCell(steeringVehiclePartStruct.getMaxZ()
                - 1); z++)
            for (int x = toCell(steeringVehiclePartStruct.getMinX()); x <= toCell(steeringVehiclePartStruct.getMaxX()
                    - 1); x++)
                if (isMarked(openAir, vehicleAirStruct.toCell(x, top, z)))
                    return true;

        return false;
    }

    // Utility \\

    private static int toCell(int subVoxel) {
        return Math.floorDiv(subVoxel, VehicleSetting.AIR_CELL_SUB_VOXELS);
    }

    private static boolean isMarked(long[] words, int cell) {
        return (words[cell / Long.SIZE] & 1L << cell) != 0L;
    }

    private static void mark(long[] words, int cell) {
        words[cell / Long.SIZE] |= 1L << cell;
    }

    private void clearBarriers(VehicleAirStruct vehicleAirStruct) {

        this.barriers = reserve(barriers, vehicleAirStruct.getWordCount());

        for (int i = 0; i < vehicleAirStruct.getWordCount(); i++)
            barriers[i] = 0L;
    }

    private static long[] reserve(long[] words, int count) {
        return words.length >= count ? words : new long[count];
    }
}
