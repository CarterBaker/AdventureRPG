package application.bootstrap.lawpipeline.lawmanager;

import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.npcmanager.NpcManager;
import application.bootstrap.lawpipeline.LawSetting;
import application.bootstrap.lawpipeline.crime.CrimeHandle;
import application.bootstrap.lawpipeline.crime.CrimeRecordStruct;
import application.bootstrap.lawpipeline.crimemanager.CrimeManager;
import application.bootstrap.lawpipeline.util.LawNewsUtility;
import application.bootstrap.progressionpipeline.ProgressionSetting;
import application.bootstrap.progressionpipeline.deedmanager.DeedManager;
import application.bootstrap.progressionpipeline.progressionmanager.ProgressionManager;
import application.bootstrap.reputepipeline.reputemanager.ReputeManager;
import application.bootstrap.savepipeline.savemanager.SaveManager;
import application.bootstrap.worldpipeline.util.BiomeFieldUtility;
import application.bootstrap.worldpipeline.util.WorldPositionUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.BranchPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class LawNewsBranch extends BranchPackage {

    /*
     * What is known of whom, and where, for LawManager. charge() keeps a wrong in the world's saves with the place and
     * the day it came to light: at once when it was seen, a drawn day or so later when something is only missed.
     * report() keeps one told of afterwards, where it was done and from the day it is told, which may still be to come:
     * silence() takes back one nobody has told yet, and miss() keeps one nobody knows who did until solve() lets it go.
     * The place it happened in knows from that day on. Farther off word arrives later, at LAW_NEWS_BLOCKS_PER_DAY, is
     * forgotten sooner the farther it had to come, and beyond the crime's reach never arrives at all, so who has heard
     * is worked out from where they stand and the day and never kept (LawNewsUtility). A wrong done with the face
     * hidden is known by the outfit that hid it, and one done openly by the face, so hear() gathers what an observer
     * holds against a being as it looks now, and hearPosted() what is known of it at a place whatever it looks like; a
     * wrong forgotten even where it happened leaves the saves.
     */

    // Internal
    private ClockManager clockManager;
    private SaveManager saveManager;
    private NpcManager npcManager;
    private CrimeManager crimeManager;
    private DeedManager deedManager;
    private ProgressionManager progressionManager;
    private ReputeManager reputeManager;

    // Scratch
    private ObjectArrayList<CrimeRecordStruct> heard;
    private ObjectArrayList<CrimeRecordStruct> posted;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.heard = new ObjectArrayList<>();
        this.posted = new ObjectArrayList<>();
    }

    @Override
    protected void get() {

        // Internal
        this.clockManager = get(ClockManager.class);
        this.saveManager = get(SaveManager.class);
        this.npcManager = get(NpcManager.class);
        this.crimeManager = get(CrimeManager.class);
        this.deedManager = get(DeedManager.class);
        this.progressionManager = get(ProgressionManager.class);
        this.reputeManager = get(ReputeManager.class);
    }

    // Charge \\

    void charge(
            EntityInstance offenderEntityInstance,
            long wrongedIdentity,
            short crimeID,
            float worth,
            boolean certain) {

        double day = clockManager.getCalendarDay();

        report(
                offenderEntityInstance, wrongedIdentity, crimeID,
                WorldPositionUtility.resolveWorldX(offenderEntityInstance.getWorldPositionStruct()),
                WorldPositionUtility.resolveWorldZ(offenderEntityInstance.getWorldPositionStruct()),
                certain ? day : day + drawMissedDays(
                        offenderEntityInstance.getConductHandle().getIdentity() ^ wrongedIdentity, day),
                worth, certain, reputeManager.resolveOutfit(offenderEntityInstance));
    }

    void report(
            EntityInstance offenderEntityInstance,
            long wrongedIdentity,
            short crimeID,
            double worldX,
            double worldZ,
            double day,
            float worth,
            boolean certain,
            long outfit) {

        WorldHandle worldHandle = offenderEntityInstance.getWorldHandle();
        ObjectArrayList<CrimeRecordStruct> records = saveManager.getCrimes(worldHandle);
        CrimeRecordStruct crimeRecordStruct = record(
                records, offenderEntityInstance.getConductHandle().getIdentity(), wrongedIdentity, crimeID, worldX,
                worldZ, day, outfit);

        crimeRecordStruct.addWorth(worth);

        if (!certain)
            return;

        crimeRecordStruct.confirm();

        if (day > clockManager.getCalendarDay())
            return;

        progressionManager.perform(offenderEntityInstance, deedManager.getLawBrokenDeedID(), 1f);
        npcManager.witness(
                offenderEntityInstance, wrongedIdentity,
                crimeManager.getCrimeHandleFromCrimeID(crimeID).getRegard());

        if (crimeID == crimeManager.getMurderCrimeID()
                && countNear(records, crimeRecordStruct, worldHandle) == LawSetting.LAW_RAID_KILLINGS)
            progressionManager.perform(offenderEntityInstance, deedManager.getVillageRaidedDeedID(), 1f);
    }

    void miss(WorldHandle worldHandle, long wrongedIdentity, short crimeID, double worldX, double worldZ) {
        record(
                saveManager.getCrimes(worldHandle), ProgressionSetting.IDENTITY_NONE, wrongedIdentity, crimeID, worldX,
                worldZ, clockManager.getCalendarDay(), LawSetting.LAW_OUTFIT_NONE);
    }

    private CrimeRecordStruct record(
            ObjectArrayList<CrimeRecordStruct> records,
            long offenderIdentity,
            long wrongedIdentity,
            short crimeID,
            double worldX,
            double worldZ,
            double day,
            long outfit) {

        forget(records, clockManager.getCalendarDay());

        CrimeRecordStruct knownCrimeRecordStruct = find(records, offenderIdentity, wrongedIdentity, crimeID);

        if (knownCrimeRecordStruct != null && knownCrimeRecordStruct.getDay() <= Math.max(
                day, clockManager.getCalendarDay())) {
            knownCrimeRecordStruct.see(outfit);
            return knownCrimeRecordStruct;
        }

        CrimeRecordStruct crimeRecordStruct = new CrimeRecordStruct(
                offenderIdentity, wrongedIdentity, crimeID, worldX, worldZ, day,
                knownCrimeRecordStruct != null ? knownCrimeRecordStruct.getWorth() : 0f, false, false, outfit);

        records.remove(knownCrimeRecordStruct);
        records.add(crimeRecordStruct);

        return crimeRecordStruct;
    }

    void drop(EntityInstance offenderEntityInstance, long wrongedIdentity, short crimeID) {

        ObjectArrayList<CrimeRecordStruct> records = saveManager.getCrimes(offenderEntityInstance.getWorldHandle());

        records.remove(find(
                records, offenderEntityInstance.getConductHandle().getIdentity(), wrongedIdentity, crimeID));
    }

    void silence(EntityInstance offenderEntityInstance, long wrongedIdentity, short crimeID) {

        ObjectArrayList<CrimeRecordStruct> records = saveManager.getCrimes(offenderEntityInstance.getWorldHandle());
        CrimeRecordStruct crimeRecordStruct = find(
                records, offenderEntityInstance.getConductHandle().getIdentity(), wrongedIdentity, crimeID);

        if (crimeRecordStruct != null && crimeRecordStruct.getDay() > clockManager.getCalendarDay())
            records.remove(crimeRecordStruct);
    }

    private void forget(ObjectArrayList<CrimeRecordStruct> records, double day) {
        for (int i = records.size() - 1; i >= 0; i--)
            if (day - records.get(i).getDay() > crimeManager.getCrimeHandleFromCrimeID(
                    records.get(i).getCrimeID()).getRememberedDays())
                records.remove(i);
    }

    private static CrimeRecordStruct find(
            ObjectArrayList<CrimeRecordStruct> records,
            long offenderIdentity,
            long wrongedIdentity,
            short crimeID) {

        for (int i = 0; i < records.size(); i++)
            if (records.get(i).isOf(offenderIdentity, wrongedIdentity, crimeID))
                return records.get(i);

        return null;
    }

    private static double drawMissedDays(long seed, double day) {
        return LawSetting.LAW_MISSED_DAYS_MIN + LawSetting.LAW_MISSED_DAYS_SPAN * BiomeFieldUtility.hash01(
                BiomeFieldUtility.hashCell(seed ^ LawSetting.LAW_MISSED_SALT, (int) Math.floor(day), 0));
    }

    private int countNear(
            ObjectArrayList<CrimeRecordStruct> records,
            CrimeRecordStruct crimeRecordStruct,
            WorldHandle worldHandle) {

        int count = 0;

        for (int i = 0; i < records.size(); i++)
            if (records.get(i).getOffenderIdentity() == crimeRecordStruct.getOffenderIdentity()
                    && records.get(i).getCrimeID() == crimeRecordStruct.getCrimeID()
                    && LawNewsUtility.resolveDistance(
                            worldHandle, records.get(i).getWorldX(), records.get(i).getWorldZ(),
                            crimeRecordStruct.getWorldX(),
                            crimeRecordStruct.getWorldZ()) <= LawSetting.LAW_PLACE_BLOCKS)
                count++;

        return count;
    }

    // Hear \\

    ObjectArrayList<CrimeRecordStruct> hear(
            EntityInstance offenderEntityInstance,
            EntityInstance observerEntityInstance) {

        ObjectArrayList<CrimeRecordStruct> records = saveManager.getCrimes(observerEntityInstance.getWorldHandle());
        long offenderIdentity = offenderEntityInstance.getConductHandle().getIdentity();

        heard.clear();

        for (int i = 0; i < records.size(); i++)
            if (records.get(i).getOffenderIdentity() == offenderIdentity
                    && isHeard(records.get(i), observerEntityInstance)
                    && isTraced(records.get(i), offenderEntityInstance, observerEntityInstance))
                heard.add(records.get(i));

        return heard;
    }

    private boolean isTraced(
            CrimeRecordStruct crimeRecordStruct,
            EntityInstance offenderEntityInstance,
            EntityInstance observerEntityInstance) {
        return crimeRecordStruct.isCovered()
                ? crimeRecordStruct.getOutfit() == reputeManager.resolveOutfit(offenderEntityInstance)
                : reputeManager.isPlaced(offenderEntityInstance, observerEntityInstance);
    }

    ObjectArrayList<CrimeRecordStruct> hearPosted(
            EntityInstance offenderEntityInstance,
            WorldHandle worldHandle,
            double worldX,
            double worldZ,
            boolean covered) {

        ObjectArrayList<CrimeRecordStruct> records = saveManager.getCrimes(worldHandle);
        long offenderIdentity = offenderEntityInstance.getConductHandle().getIdentity();

        posted.clear();

        for (int i = 0; i < records.size(); i++)
            if (records.get(i).getOffenderIdentity() == offenderIdentity && records.get(i).isCertain()
                    && records.get(i).isCovered() == covered
                    && isHeardAt(records.get(i), worldHandle, worldX, worldZ))
                posted.add(records.get(i));

        return posted;
    }

    boolean isHeardOf(EntityInstance offenderEntityInstance, EntityInstance observerEntityInstance, short crimeID) {

        ObjectArrayList<CrimeRecordStruct> records = saveManager.getCrimes(observerEntityInstance.getWorldHandle());
        long offenderIdentity = offenderEntityInstance.getConductHandle().getIdentity();

        for (int i = 0; i < records.size(); i++)
            if (records.get(i).getOffenderIdentity() == offenderIdentity && records.get(i).getCrimeID() == crimeID
                    && isHeard(records.get(i), observerEntityInstance))
                return true;

        return false;
    }

    boolean isMissed(long wrongedIdentity, EntityInstance observerEntityInstance) {

        ObjectArrayList<CrimeRecordStruct> records = saveManager.getCrimes(observerEntityInstance.getWorldHandle());

        for (int i = 0; i < records.size(); i++)
            if (records.get(i).getWrongedIdentity() == wrongedIdentity
                    && isHeard(records.get(i), observerEntityInstance))
                return true;

        return false;
    }

    boolean isKnown(EntityInstance offenderEntityInstance, long wrongedIdentity, short crimeID) {

        CrimeRecordStruct crimeRecordStruct = find(
                saveManager.getCrimes(offenderEntityInstance.getWorldHandle()),
                offenderEntityInstance.getConductHandle().getIdentity(), wrongedIdentity, crimeID);

        return crimeRecordStruct != null && crimeRecordStruct.isCertain()
                && crimeRecordStruct.getDay() <= clockManager.getCalendarDay();
    }

    boolean isUnsolved(long wrongedIdentity, short crimeID, EntityInstance observerEntityInstance) {

        CrimeRecordStruct crimeRecordStruct = find(
                saveManager.getCrimes(observerEntityInstance.getWorldHandle()), ProgressionSetting.IDENTITY_NONE,
                wrongedIdentity, crimeID);

        return crimeRecordStruct != null && isHeard(crimeRecordStruct, observerEntityInstance);
    }

    void solve(WorldHandle worldHandle, long wrongedIdentity, short crimeID) {

        ObjectArrayList<CrimeRecordStruct> records = saveManager.getCrimes(worldHandle);

        records.remove(find(records, ProgressionSetting.IDENTITY_NONE, wrongedIdentity, crimeID));
    }

    private boolean isHeard(CrimeRecordStruct crimeRecordStruct, EntityInstance observerEntityInstance) {
        return isHeardAt(
                crimeRecordStruct,
                observerEntityInstance.getWorldHandle(),
                WorldPositionUtility.resolveWorldX(observerEntityInstance.getWorldPositionStruct()),
                WorldPositionUtility.resolveWorldZ(observerEntityInstance.getWorldPositionStruct()));
    }

    private boolean isHeardAt(
            CrimeRecordStruct crimeRecordStruct,
            WorldHandle worldHandle,
            double worldX,
            double worldZ) {

        CrimeHandle crimeHandle = crimeManager.getCrimeHandleFromCrimeID(crimeRecordStruct.getCrimeID());

        return LawNewsUtility.resolveNews(
                LawNewsUtility.resolveDistance(
                        worldHandle, crimeRecordStruct.getWorldX(), crimeRecordStruct.getWorldZ(), worldX, worldZ),
                clockManager.getCalendarDay() - crimeRecordStruct.getDay(),
                crimeHandle.getReachBlocks(), crimeHandle.getRememberedDays()) >= 0f;
    }
}
