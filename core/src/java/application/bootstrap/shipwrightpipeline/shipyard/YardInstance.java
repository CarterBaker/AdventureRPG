package application.bootstrap.shipwrightpipeline.shipyard;

import application.bootstrap.craftingpipeline.build.BuildInstance;
import application.bootstrap.craftingpipeline.build.BuildKeeper;
import application.bootstrap.craftingpipeline.build.BuildStoreStruct;
import application.bootstrap.vehiclepipeline.vehicle.VehicleHandle;
import application.bootstrap.vehiclepipeline.vehicle.VehicleInstance;
import it.unimi.dsi.fastutil.ints.IntArrayList;

public class YardInstance extends BuildInstance {

    /*
     * One building yard standing in the world: the vehicle it will be, the half-built vehicle in it and the posts it
     * stands on.
     */

    // Yard
    private VehicleInstance vehicleInstance;
    private IntArrayList posts;

    // Constructor \\

    public void constructor(
            BuildKeeper buildKeeper,
            YardPlanStruct yardPlanStruct,
            BuildStoreStruct buildStoreStruct,
            VehicleInstance vehicleInstance,
            IntArrayList posts) {

        constructor(buildKeeper, yardPlanStruct, buildStoreStruct);

        // Yard
        this.vehicleInstance = vehicleInstance;
        this.posts = posts;
    }

    // Accessible \\

    public VehicleHandle getFinishedVehicle() {
        return vehicleInstance.getVehicleHandle().getFinishedVehicle();
    }

    public VehicleInstance getVehicle() {
        return vehicleInstance;
    }

    public IntArrayList getPosts() {
        return posts;
    }
}
