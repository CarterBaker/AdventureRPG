package application.bootstrap.entitypipeline.npc;

import application.bootstrap.progressionpipeline.ProgressionSetting;
import application.bootstrap.worldpipeline.layout.LayoutPlanStruct;
import engine.root.StructPackage;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class NpcMendLedgerStruct extends StructPackage {

    /*
     * Everybody of one town who mends or sees to the mending of a building on one day of its own calendar, as
     * NpcMendBranch works it out a few buildings a frame: the plan and its places in the order it lays them, how far
     * through them it is, every job found, and by its identity the job each mender and each hirer has a part in. The
     * buildings are gone through first, those who live there taking up what they can, and the jobs left over after
     * that, given to hands from elsewhere.
     */

    // Identity
    private final long cell;
    private final long day;
    private final LayoutPlanStruct layoutPlanStruct;
    private final IntArrayList places;

    // Progress
    private int nextPlace;
    private int nextJob;

    // Jobs
    private final ObjectArrayList<NpcMendJobStruct> jobs;
    private final Long2ObjectOpenHashMap<NpcMendJobStruct> identity2Job;

    // Constructor \\

    public NpcMendLedgerStruct(long cell, long day, LayoutPlanStruct layoutPlanStruct, IntArrayList places) {

        // Identity
        this.cell = cell;
        this.day = day;
        this.layoutPlanStruct = layoutPlanStruct;
        this.places = places;

        // Jobs
        this.jobs = new ObjectArrayList<>();
        this.identity2Job = new Long2ObjectOpenHashMap<>();
    }

    // Progress \\

    public boolean hasPlace() {
        return nextPlace < layoutPlanStruct.getLots().length;
    }

    public int takePlace() {
        return nextPlace++;
    }

    public NpcMendJobStruct takeJob() {
        return jobs.get(nextJob++);
    }

    public boolean isGathered() {
        return nextPlace >= layoutPlanStruct.getLots().length && nextJob >= jobs.size();
    }

    // Jobs \\

    public void add(NpcMendJobStruct npcMendJobStruct) {
        jobs.add(npcMendJobStruct);
    }

    public void give(NpcMendJobStruct npcMendJobStruct, long menderIdentity, int menderHome) {

        npcMendJobStruct.giveTo(menderIdentity, menderHome);
        identity2Job.put(menderIdentity, npcMendJobStruct);
    }

    public void sendToHire(NpcMendJobStruct npcMendJobStruct, long hirerIdentity) {

        npcMendJobStruct.setHirerIdentity(hirerIdentity);
        identity2Job.put(hirerIdentity, npcMendJobStruct);
    }

    public NpcMendJobStruct findJob(long identity) {
        return identity2Job.get(identity);
    }

    public NpcMendJobStruct findJobFrom(int home) {

        for (int i = 0; i < jobs.size(); i++)
            if (jobs.get(i).getMenderHome() == home)
                return jobs.get(i);

        return null;
    }

    public boolean isAskedFor(int place) {

        for (int i = 0; i < jobs.size(); i++)
            if (jobs.get(i).getPlace() == place && jobs.get(i).getHirerIdentity() != ProgressionSetting.IDENTITY_NONE)
                return true;

        return false;
    }

    // Accessible \\

    public long getCell() {
        return cell;
    }

    public long getDay() {
        return day;
    }

    public LayoutPlanStruct getPlan() {
        return layoutPlanStruct;
    }

    public int getPlace(int lot) {
        return places.getInt(lot);
    }
}
