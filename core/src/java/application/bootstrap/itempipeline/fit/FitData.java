package application.bootstrap.itempipeline.fit;

import engine.root.DataPackage;

public class FitData extends DataPackage {

    /*
     * Immutable fit loaded from ARPG: its name, the words an item's details
     * describe it by (empty for none), the ways a piece of equipment can be worn,
     * only one at a time, each the body slots it takes up together
     * (FitOptionStruct), and whether it bends with the body, drawn as a model
     * skinned to the wearer's rig, or is fixed to a point on it, as a sword in a
     * hand or a ring on a finger, and whether a piece worn by it is gear, with a
     * level, tier and condition of its own; a fit for carrying, as a log in both
     * arms, is not. Owned by FitHandle for the engine lifetime.
     */

    // Identity
    private final String fitName;
    private final String displayName;

    // Wear
    private final boolean worn;
    private final boolean gear;
    private final FitOptionStruct[] options;

    // Constructor \\

    public FitData(String fitName, String displayName, boolean worn, boolean gear, FitOptionStruct[] options) {

        // Identity
        this.fitName = fitName;
        this.displayName = displayName;

        // Wear
        this.worn = worn;
        this.gear = gear;
        this.options = options;
    }

    // Accessible \\

    public String getFitName() {
        return fitName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public boolean isWorn() {
        return worn;
    }

    public boolean isGear() {
        return gear;
    }

    public FitOptionStruct[] getOptions() {
        return options;
    }
}
