package application.bootstrap.entitypipeline.npc;

import engine.root.StructPackage;

public class NpcGuestStruct extends StructPackage {

    /*
     * One who left the home it was born in, as NpcGuestBranch keeps them by the place they live at: that place, the
     * living that took them there and where to find them in their family, the home, its tenure and their number among
     * the children born in it.
     */

    // Stay
    private final int place;
    private final short livingID;

    // Family
    private final int home;
    private final int tenureIndex;
    private final int child;

    // Constructor \\

    public NpcGuestStruct(int place, short livingID, int home, int tenureIndex, int child) {

        // Stay
        this.place = place;
        this.livingID = livingID;

        // Family
        this.home = home;
        this.tenureIndex = tenureIndex;
        this.child = child;
    }

    // Accessible \\

    public int getPlace() {
        return place;
    }

    public short getLivingID() {
        return livingID;
    }

    public int getHome() {
        return home;
    }

    public int getTenureIndex() {
        return tenureIndex;
    }

    public int getChild() {
        return child;
    }
}
