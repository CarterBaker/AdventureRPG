package application.bootstrap.entitypipeline.player;

import application.bootstrap.entitypipeline.remains.RemainsInstance;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import application.bootstrap.vehiclepipeline.vehicle.VehicleCargoInstance;
import application.bootstrap.vehiclepipeline.vehicle.VehicleInstance;
import application.bootstrap.worldpipeline.worlditem.WorldItemInstance;
import engine.root.StructPackage;

public class UseTargetStruct extends StructPackage {

    /*
     * What an entity would use with the activate binding: a world item, cargo
     * aboard a vehicle with the vehicle it is aboard, or one of the dead with
     * all that is on it, whichever lies nearer. Filled by PlayerManager and
     * read by everything the activate binding opens — a chest's container or a
     * drafting table — so each asks the same question the same way. Reused in
     * place by its owner.
     */

    // Target
    private WorldItemInstance worldItemInstance;
    private VehicleCargoInstance vehicleCargoInstance;
    private VehicleInstance vehicleInstance;
    private RemainsInstance remainsInstance;

    // Management \\

    public void clear() {

        this.worldItemInstance = null;
        this.vehicleCargoInstance = null;
        this.vehicleInstance = null;
        this.remainsInstance = null;
    }

    public void setWorldItem(WorldItemInstance worldItemInstance) {

        clear();
        this.worldItemInstance = worldItemInstance;
    }

    public void setCargo(VehicleInstance vehicleInstance, VehicleCargoInstance vehicleCargoInstance) {

        clear();
        this.vehicleInstance = vehicleInstance;
        this.vehicleCargoInstance = vehicleCargoInstance;
    }

    public void setRemains(RemainsInstance remainsInstance) {

        clear();
        this.remainsInstance = remainsInstance;
    }

    // Accessible \\

    public boolean hasTarget() {
        return worldItemInstance != null || vehicleCargoInstance != null || remainsInstance != null;
    }

    public boolean isRemains() {
        return remainsInstance != null;
    }

    public boolean isAboard() {
        return vehicleCargoInstance != null;
    }

    public RemainsInstance getRemains() {
        return remainsInstance;
    }

    public ItemDefinitionHandle getItemDefinitionHandle() {

        if (isRemains())
            return remainsInstance.getVessel().getItemDefinitionHandle();

        return isAboard()
                ? vehicleCargoInstance.getItemInstance().getItemDefinitionHandle()
                : worldItemInstance.getItemDefinitionHandle();
    }

    public WorldItemInstance getWorldItem() {
        return worldItemInstance;
    }

    public VehicleCargoInstance getCargo() {
        return vehicleCargoInstance;
    }

    public VehicleInstance getVehicle() {
        return vehicleInstance;
    }
}
