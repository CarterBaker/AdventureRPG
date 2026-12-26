package application.bootstrap.vehiclepipeline.vehiclemanager;

import application.bootstrap.oceanpipeline.OceanSetting;
import application.bootstrap.vehiclepipeline.VehicleSetting;
import application.bootstrap.vehiclepipeline.vehicle.VehicleHullStruct;
import application.bootstrap.vehiclepipeline.vehicle.VehicleInstance;
import application.bootstrap.worldpipeline.grid.GridInstance;
import application.bootstrap.worldpipeline.util.WorldWrapUtility;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import engine.util.mathematics.extras.Coordinate2Long;
import engine.util.mathematics.matrices.Matrix4;
import engine.util.mathematics.vectors.Vector3;
import engine.util.mathematics.vectors.Vector4;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class VehicleHullMaskSystem extends SystemPackage {

    /*
     * Keeps the sea surface out of hulls. For each grid it writes one mask per vehicle the grid streams, up to
     * OCEAN_HULL_MAX_ENTRIES, into the vectors WaveBufferSystem mirrors into that grid's OceanData: three rows that
     * take a position relative to the grid's reference chunk into the hull's mask space, where x runs along the hull
     * from its first mask station, y is the model's height and z is the offset from the hull's centre line; then the
     * hull's length, floor and top; then its half-beam at every station. A hull taking on water past
     * VEHICLE_DRY_FLOOD_LIMIT lets the sea in.
     */

    // Internal
    private VehicleManager vehicleManager;

    // Internal \\

    @Override
    protected void get() {
        this.vehicleManager = get(VehicleManager.class);
    }

    // Write \\

    public int writeHullMasks(GridInstance gridInstance, Vector4[] out) {

        ObjectArrayList<VehicleInstance> vehicles = vehicleManager.getVehicles();
        int count = 0;

        for (int i = 0; i < vehicles.size() && count < OceanSetting.OCEAN_HULL_MAX_ENTRIES; i++) {

            VehicleInstance vehicleInstance = vehicles.get(i);

            if (vehicleInstance.isBuilding() || vehicleInstance.getWorldHandle() != gridInstance.getWorldHandle()
                    || vehicleInstance.getFlood() >= VehicleSetting.VEHICLE_DRY_FLOOD_LIMIT
                    || gridInstance
                            .getGridSlotForChunk(vehicleInstance.getWorldPositionStruct().getChunkCoordinate()) == null)
                continue;

            writeHullMask(gridInstance, vehicleInstance, out, count * OceanSetting.OCEAN_HULL_VECTORS_PER_ENTRY);
            count++;
        }

        return count;
    }

    private void writeHullMask(GridInstance gridInstance, VehicleInstance vehicleInstance, Vector4[] out, int base) {

        VehicleHullStruct vehicleHullStruct = vehicleInstance.getVehicleHandle().getHull();
        Vector3 centerOfMass = vehicleHullStruct.getCenterOfMass();
        Vector3 position = vehicleInstance.getWorldPositionStruct().getPosition();
        Matrix4 matrix4 = vehicleInstance.getRotation();
        float[] halfBeams = vehicleHullStruct.getMaskHalfBeams();

        long delta = WorldWrapUtility.unwrapToGridCoordinate(
                gridInstance.getWorldHandle(),
                gridInstance.getActiveChunkCoordinate(),
                vehicleInstance.getWorldPositionStruct().getChunkCoordinate());
        float gridX = Coordinate2Long.unpackX(delta) * EngineSetting.CHUNK_SIZE + position.x;
        float gridY = position.y;
        float gridZ = Coordinate2Long.unpackY(delta) * EngineSetting.CHUNK_SIZE + position.z;

        out[base].set(matrix4.getM00(), matrix4.getM10(), matrix4.getM20(),
                centerOfMass.x - vehicleHullStruct.getMaskMinX()
                - (matrix4.getM00() * gridX + matrix4.getM10() * gridY + matrix4.getM20() * gridZ));
        out[base + 1].set(matrix4.getM01(), matrix4.getM11(), matrix4.getM21(),
                centerOfMass.y - (matrix4.getM01() * gridX + matrix4.getM11() * gridY + matrix4.getM21() * gridZ));
        out[base + VehicleSetting.VEHICLE_HULL_MASK_ROW_Z].set(matrix4.getM02(), matrix4.getM12(), matrix4.getM22(),
                centerOfMass.z - vehicleHullStruct.getMaskCenterZ()
                - (matrix4.getM02() * gridX + matrix4.getM12() * gridY + matrix4.getM22() * gridZ));
        out[base + VehicleSetting.VEHICLE_HULL_MASK_ROW_SHAPE].set(vehicleHullStruct.getMaskLength(),
                vehicleHullStruct.getMaskBottom(), vehicleHullStruct.getMaskTop(), 0f);

        int stationBase = base + OceanSetting.OCEAN_HULL_HEADER_VECTORS;

        for (int station = 0; station < halfBeams.length; station++)
            setComponent(
                    out[stationBase + station / EngineSetting.VECTOR4_COMPONENT_COUNT],
                    station % EngineSetting.VECTOR4_COMPONENT_COUNT,
                    halfBeams[station]);
    }

    private void setComponent(Vector4 vector, int component, float value) {
        switch (component) {
            case EngineSetting.AXIS_X -> vector.x = value;
            case EngineSetting.AXIS_Y -> vector.y = value;
            case EngineSetting.AXIS_Z -> vector.z = value;
            default -> vector.w = value;
        }
    }
}
