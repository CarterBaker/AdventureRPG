package application.bootstrap.craftingpipeline.workshop;

import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import application.bootstrap.vehiclepipeline.vehicle.VehicleCargoInstance;
import application.bootstrap.vehiclepipeline.vehicle.VehicleInstance;
import application.bootstrap.worldpipeline.worlditem.WorldItemInstance;
import engine.root.StructPackage;
import engine.util.mathematics.matrices.Matrix4;
import engine.util.mathematics.vectors.Vector3;

public class StationStruct extends StructPackage {

    /*
     * A workshop station where it stands, in the world or aboard a vehicle, seen from the chunk of whoever is by it:
     * the transform it is drawn with, the middle of its top, where sparks fly from, and how far away it is. Filled in
     * place and reused.
     */

    // Station
    private WorldItemInstance worldItemInstance;
    private VehicleInstance vehicleInstance;
    private VehicleCargoInstance vehicleCargoInstance;

    // Place
    private final Matrix4 transform;
    private final Vector3 top;
    private float distance;

    // Constructor \\

    public StationStruct() {

        // Place
        this.transform = new Matrix4();
        this.top = new Vector3();
    }

    // Management \\

    public void setWorldItem(WorldItemInstance worldItemInstance) {

        this.worldItemInstance = worldItemInstance;
        this.vehicleInstance = null;
        this.vehicleCargoInstance = null;
    }

    public void setCargo(VehicleInstance vehicleInstance, VehicleCargoInstance vehicleCargoInstance) {

        this.worldItemInstance = null;
        this.vehicleInstance = vehicleInstance;
        this.vehicleCargoInstance = vehicleCargoInstance;
    }

    public void set(StationStruct stationStruct) {

        this.worldItemInstance = stationStruct.worldItemInstance;
        this.vehicleInstance = stationStruct.vehicleInstance;
        this.vehicleCargoInstance = stationStruct.vehicleCargoInstance;
        transform.set(stationStruct.transform);
        top.set(stationStruct.top);
        this.distance = stationStruct.distance;
    }

    public void setDistance(float distance) {
        this.distance = distance;
    }

    // Accessible \\

    public boolean isAboard() {
        return vehicleCargoInstance != null;
    }

    public WorldItemInstance getWorldItem() {
        return worldItemInstance;
    }

    public VehicleInstance getVehicle() {
        return vehicleInstance;
    }

    public VehicleCargoInstance getCargo() {
        return vehicleCargoInstance;
    }

    public ItemDefinitionHandle getItemDefinitionHandle() {
        return isAboard()
                ? vehicleCargoInstance.getItemInstance().getItemDefinitionHandle()
                : worldItemInstance.getItemDefinitionHandle();
    }

    public Matrix4 getTransform() {
        return transform;
    }

    public Vector3 getTop() {
        return top;
    }

    public float getDistance() {
        return distance;
    }
}
