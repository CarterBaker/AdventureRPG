package application.bootstrap.shipwrightpipeline.shipyard;

import application.bootstrap.vehiclepipeline.vehicle.VehicleCategory;
import application.bootstrap.vehiclepipeline.vehicle.VehiclePartRole;
import engine.root.DataPackage;
import engine.root.EngineSetting;

public class ShipyardData extends DataPackage {

    /*
     * Immutable order one category of vehicle is built in, read from its file: its stages, first to last. Which stage
     * a part goes on in, and which puts up the hull's spine and ribs, is worked out once here, by role and by bone.
     * Owned by ShipyardHandle.
     */

    // Identity
    private final VehicleCategory category;

    // Stages
    private final ShipyardStageStruct[] stages;
    private final String[] stageTitles;
    private final int[] role2Stage;
    private final int[] frame2Stage;

    // Constructor \\

    public ShipyardData(VehicleCategory category, ShipyardStageStruct[] stages) {

        // Identity
        this.category = category;

        // Stages
        this.stages = stages;
        this.stageTitles = new String[stages.length];
        this.role2Stage = new int[VehiclePartRole.VALUES.length];
        this.frame2Stage = new int[ShipyardFrame.values().length];

        for (VehiclePartRole role : VehiclePartRole.VALUES)
            role2Stage[role.ordinal()] = findStage(role);

        for (int i = 0; i < stages.length; i++) {
            stageTitles[i] = stages[i].getTitle();
            frame2Stage[stages[i].getFrame().ordinal()] = i;
        }
    }

    private int findStage(VehiclePartRole role) {

        for (int i = 0; i < stages.length; i++)
            if (stages[i].takes(role))
                return i;

        return EngineSetting.INDEX_NOT_FOUND;
    }

    // Accessible \\

    public String[] getStageTitles() {
        return stageTitles;
    }

    public VehicleCategory getCategory() {
        return category;
    }

    public int getStageCount() {
        return stages.length;
    }

    public ShipyardStageStruct getStage(int stageIndex) {
        return stages[stageIndex];
    }

    public int getStageIndex(VehiclePartRole role) {
        return role2Stage[role.ordinal()];
    }

    public int getStageIndex(ShipyardFrame frame) {
        return frame2Stage[frame.ordinal()];
    }
}
