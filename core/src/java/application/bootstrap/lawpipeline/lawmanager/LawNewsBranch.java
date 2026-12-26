package application.bootstrap.lawpipeline.lawmanager;

import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.npcmanager.NpcManager;
import application.bootstrap.lawpipeline.LawSetting;
import application.bootstrap.lawpipeline.crime.CrimeHandle;
import application.bootstrap.lawpipeline.crime.CrimeRecordStruct;
import application.bootstrap.lawpipeline.crimemanager.CrimeManager;
import application.bootstrap.progressionpipeline.ProgressionSetting;
import application.bootstrap.progressionpipeline.deedmanager.DeedManager;
import application.bootstrap.progressionpipeline.progressionmanager.ProgressionManager;
import application.bootstrap.savepipeline.savemanager.SaveManager;
import application.bootstrap.worldpipeline.util.BiomeFieldUtility;
import application.bootstrap.worldpipeline.util.WorldPositionUtility;
import application.bootstrap.worldpipeline.util.WorldWrapUtility;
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
     * is worked out from where they stand and the day and never kept. hear() gathers everything an observer holds
     * against a being; a wrong forgotten even where it happened leaves the saves.
     */

    // Internal
    private ClockManager clockManager;
    private SaveManager saveManager;
    private NpcManager npcManager;
    private CrimeManager crimeManager;
    private DeedManager deedManager;
    private ProgressionManager progressionManager;

    // Scratch
    private ObjectArrayList<CrimeRecordStruct> heard;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.heard = new ObjectArrayList<>();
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
                worth, certain);
    }

    void report(
            EntityInstance offenderEntityInstance,
            long wrongedIdentity,
            short crimeID,
            double worldX,
            double worldZ,
            double day,
            float worth,
            boolean certain) {

        WorldHandle worldHandle = offenderEntityInstance.getWorldHandle();
        ObjectArrayList<CrimeRecordStruct> records = saveManager.getCrimes(worldHandle);
        CrimeRecordStruct crimeRecordStruct = record(
                records, offenderEntityInstance.getConductHandle().getIdentity(), wrongedIdentity, crimeID, worldX,
                worldZ, day);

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
                worldZ, clockManager.getCalendarDay());
    }

    private CrimeRecordStruct record(
            ObjectArrayList<CrimeRecordStruct> records,
            long offenderIdentity,
            long wrongedIdentity,
            short crimeID,
            double worldX,
            double worldZ,
            double day) {

        forget(records, clockManager.getCalendarDay());

        CrimeRecordStruct knownCrimeRecordStruct = find(records, offenderIdentity, wrongedIdentity, crimeID);

        if (knownCrimeRecordStruct != null && knownCrimeRecordStruct.getDay() <= Math.max(
                day, clockManager.getCalendarDay()))
            return knownCrimeRecordStruct;

        CrimeRecordStruct crimeRecordStruct = new CrimeRecordStruct(
                offenderIdentity, wrongedIdentity, crimeID, worldX, worldZ, day,
                knownCrimeRecordStruct != null ? knownCrimeRecordStruct.getWorth() : 0f, false, false);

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
                    && resolveDistance(records.get(i), worldHandle, crimeRecordStruct.getWorldX(),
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
                    && isHeard(records.get(i), observerEntityInstance))
                heard.add(records.get(i));

        return heard;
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

        CrimeHandle crimeHandle = crimeManager.getCrimeHandleFromCrimeID(crimeRecordStruct.getCrimeID());
        double age = clockManager.getCalendarDay() - crimeRecordStruct.getDay();
        double distance = resolveDistance(
                crimeRecordStruct,
                observerEntityInstance.getWorldHandle(),
                WorldPositionUtility.resolveWorldX(observerEntityInstance.getWorldPositionStruct()),
                WorldPositionUtility.resolveWorldZ(observerEntityInstance.getWorldPositionStruct()));
        double beyond = Math.max(0.0, distance - LawSetting.LAW_PLACE_BLOCKS);

        return beyond < crimeHandle.getReachBlocks()
                && age >= beyond / LawSetting.LAW_NEWS_BLOCKS_PER_DAY
                && age <= crimeHandle.getRememberedDays() * (1.0 - beyond / crimeHandle.getReachBlocks());
    }

    // Utility \\

    private static double resolveDistance(
            CrimeRecordStruct crimeRecordStruct,
            WorldHandle worldHandle,
            double worldX,
            double worldZ) {
        return Math.hypot(
                WorldWrapUtility.wrappedBlockDeltaX(worldHandle, crimeRecordStruct.getWorldX(), worldX),
                WorldWrapUtility.wrappedBlockDeltaZ(worldHandle, crimeRecordStruct.getWorldZ(), worldZ));
    }
}
