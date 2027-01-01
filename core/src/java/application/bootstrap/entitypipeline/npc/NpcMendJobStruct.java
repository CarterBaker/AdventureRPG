package application.bootstrap.entitypipeline.npc;

import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.progressionpipeline.ProgressionSetting;
import application.bootstrap.worldpipeline.construct.ConstructDamageStruct;
import engine.root.StructPackage;

public class NpcMendJobStruct extends StructPackage {

    /*
     * One hand's day of mending one building, as NpcMendBranch works it out: the place that is mended, what the weather
     * and the years brought down of it and the entries of that this hand sets back, one after another, and what the
     * first of them is made of. Who does it and where they live is added once found, with whoever of the building goes
     * to ask them, when it takes a hand from elsewhere; a job nobody is found for keeps neither.
     */

    // Work
    private final int place;
    private final ConstructDamageStruct constructDamageStruct;
    private final int firstEntry;
    private final int lastEntry;
    private final short materialID;

    // Hands
    private long menderIdentity;
    private int menderHome;
    private long hirerIdentity;

    // Constructor \\

    public NpcMendJobStruct(
            int place,
            ConstructDamageStruct constructDamageStruct,
            int firstEntry,
            int lastEntry,
            short materialID) {

        // Work
        this.place = place;
        this.constructDamageStruct = constructDamageStruct;
        this.firstEntry = firstEntry;
        this.lastEntry = lastEntry;
        this.materialID = materialID;

        // Hands
        this.menderIdentity = ProgressionSetting.IDENTITY_NONE;
        this.menderHome = EntitySetting.NPC_PLACE_TABLE_INDEX_NONE;
        this.hirerIdentity = ProgressionSetting.IDENTITY_NONE;
    }

    // Management \\

    public void giveTo(long menderIdentity, int menderHome) {

        this.menderIdentity = menderIdentity;
        this.menderHome = menderHome;
    }

    public void setHirerIdentity(long hirerIdentity) {
        this.hirerIdentity = hirerIdentity;
    }

    // Accessible \\

    public int getPlace() {
        return place;
    }

    public short getMaterialID() {
        return materialID;
    }

    public int resolveBlockInHand(double day) {

        int entry = firstEntry;

        while (entry < lastEntry && constructDamageStruct.getMendedDay(entry) <= day)
            entry++;

        return constructDamageStruct.getBlock(entry);
    }

    public double getEndDay() {
        return constructDamageStruct.getMendedDay(lastEntry);
    }

    public boolean isGiven() {
        return menderIdentity != ProgressionSetting.IDENTITY_NONE;
    }

    public int getMenderHome() {
        return menderHome;
    }

    public long getHirerIdentity() {
        return hirerIdentity;
    }
}
