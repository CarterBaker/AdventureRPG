package application.bootstrap.craftingpipeline.workshop;

import application.bootstrap.entitypipeline.inventory.EquipmentBoxStruct;
import application.bootstrap.itempipeline.container.ContainerInstance;
import application.bootstrap.itempipeline.item.ItemInstance;
import application.bootstrap.vehiclepipeline.vehicle.VehicleCargoInstance;
import application.bootstrap.vehiclepipeline.vehicle.VehicleInstance;
import application.bootstrap.worldpipeline.worlditem.WorldItemInstance;
import engine.root.StructPackage;

public class MaterialSourceStruct extends StructPackage {

    /*
     * An item within reach of a station that could be used there, and where it would be taken from: a container, the
     * chest that container is in when it stands in the world, a hand, the ground or a vehicle's deck. Filled in place
     * and reused.
     */

    // Item
    private ItemInstance itemInstance;

    // Place
    private ContainerInstance containerInstance;
    private EquipmentBoxStruct equipmentBoxStruct;
    private WorldItemInstance worldItemInstance;
    private VehicleInstance vehicleInstance;
    private VehicleCargoInstance vehicleCargoInstance;

    // Management \\

    public void setInContainer(
            ItemInstance itemInstance,
            ContainerInstance containerInstance,
            WorldItemInstance worldItemInstance) {

        clear();
        this.itemInstance = itemInstance;
        this.containerInstance = containerInstance;
        this.worldItemInstance = worldItemInstance;
    }

    public void setInHand(ItemInstance itemInstance, EquipmentBoxStruct equipmentBoxStruct) {

        clear();
        this.itemInstance = itemInstance;
        this.equipmentBoxStruct = equipmentBoxStruct;
    }

    public void setOnGround(ItemInstance itemInstance, WorldItemInstance worldItemInstance) {

        clear();
        this.itemInstance = itemInstance;
        this.worldItemInstance = worldItemInstance;
    }

    public void setAboard(VehicleInstance vehicleInstance, VehicleCargoInstance vehicleCargoInstance) {

        clear();
        this.itemInstance = vehicleCargoInstance.getItemInstance();
        this.vehicleInstance = vehicleInstance;
        this.vehicleCargoInstance = vehicleCargoInstance;
    }

    public void clear() {

        // Item
        this.itemInstance = null;

        // Place
        this.containerInstance = null;
        this.equipmentBoxStruct = null;
        this.worldItemInstance = null;
        this.vehicleInstance = null;
        this.vehicleCargoInstance = null;
    }

    // Accessible \\

    public ItemInstance getItemInstance() {
        return itemInstance;
    }

    public ContainerInstance getContainerInstance() {
        return containerInstance;
    }

    public EquipmentBoxStruct getEquipmentBox() {
        return equipmentBoxStruct;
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
}
