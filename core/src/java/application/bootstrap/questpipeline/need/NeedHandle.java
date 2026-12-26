package application.bootstrap.questpipeline.need;

import engine.root.HandlePackage;

public class NeedHandle extends HandlePackage {

    /*
     * Runtime reference to a loaded kind of need, delegating to its NeedData.
     */

    // Internal
    private NeedData needData;

    // Constructor \\

    public void constructor(NeedData needData) {
        this.needData = needData;
    }

    // Accessible \\

    public String getNeedName() {
        return needData.getNeedName();
    }

    public short getNeedID() {
        return needData.getNeedID();
    }

    public int getSeed() {
        return needData.getSeed();
    }

    public NeedSource getSource() {
        return needData.getSource();
    }

    public float getChance() {
        return needData.getChance();
    }

    public float getDays() {
        return needData.getDays();
    }

    public double getReachBlocks() {
        return needData.getReachBlocks();
    }

    public float getRegardMin() {
        return needData.getRegardMin();
    }

    public String getSubjectCalled() {
        return needData.getSubjectCalled();
    }

    public NeedThingStruct[] getThings() {
        return needData.getThings();
    }

    public int getPay() {
        return needData.getPay();
    }

    public float getWorthShare() {
        return needData.getWorthShare();
    }

    public float getRegard() {
        return needData.getRegard();
    }
}
