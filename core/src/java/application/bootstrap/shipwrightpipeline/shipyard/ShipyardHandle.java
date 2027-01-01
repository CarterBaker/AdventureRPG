package application.bootstrap.shipwrightpipeline.shipyard;

import application.bootstrap.vehiclepipeline.vehicle.VehicleCategory;
import application.bootstrap.vehiclepipeline.vehicle.VehiclePartRole;
import engine.root.HandlePackage;

public class ShipyardHandle extends HandlePackage {

    /*
     * Persistent order one category of vehicle is built in. Wraps ShipyardData and delegates all access through it.
     */

    // Internal
    private ShipyardData shipyardData;

    // Constructor \\

    public void constructor(ShipyardData shipyardData) {
        this.shipyardData = shipyardData;
    }

    // Accessible \\

    public VehicleCategory getCategory() {
        return shipyardData.getCategory();
    }

    public String[] getStageTitles() {
        return shipyardData.getStageTitles();
    }

    public int getStageCount() {
        return shipyardData.getStageCount();
    }

    public ShipyardStageStruct getStage(int stageIndex) {
        return shipyardData.getStage(stageIndex);
    }

    public int getStageIndex(VehiclePartRole role) {
        return shipyardData.getStageIndex(role);
    }

    public int getStageIndex(ShipyardFrame frame) {
        return shipyardData.getStageIndex(frame);
    }
}
