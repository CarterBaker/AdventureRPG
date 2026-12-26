package application.bootstrap.lawpipeline.lawmanager;

import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.npcmanager.NpcManager;
import application.bootstrap.lawpipeline.LawSetting;
import application.bootstrap.lawpipeline.crime.CrimeHandle;
import application.bootstrap.lawpipeline.crime.CrimeRecordStruct;
import application.bootstrap.lawpipeline.crimemanager.CrimeManager;
import application.bootstrap.progressionpipeline.deedmanager.DeedManager;
import application.bootstrap.progressionpipeline.progressionmanager.ProgressionManager;
import application.bootstrap.savepipeline.savemanager.SaveManager;
import application.bootstrap.worldpipeline.util.BiomeFieldUtility;
import application.bootstrap.worldpipeline.util.WorldWrapUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.world.WorldPositionStruct;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.extras.Coordinate2Long;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class LawNewsBranch extends BranchPackage {

    /*
     * What is known of whom, and where, for LawManager. charge() keeps a wrong in the world's saves with the place and
     * the day it came to light: at once when it was seen, a drawn day or so later when something is only missed. The
     * place it happened in knows from that day on. Farther off word arrives later, at LAW_NEWS_BLOCKS_PER_DAY, is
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

        WorldHandle worldHandle = offenderEntityInstance.getWorldHandle();
        ObjectArrayList<CrimeRecordStruct> records = saveManager.getCrimes(worldHandle);
        long offenderIdentity = offenderEntityInstance.getConductHandle().getIdentity();
        double day = clockManager.getCalendarDay();

        forget(records, day);

        CrimeRecordStruct crimeRecordStruct = find(records, offenderIdentity, wrongedIdentity, crimeID);

        if (crimeRecordStruct == null) {
            crimeRecordStruct = new CrimeRecordStruct(
                    offenderIdentity, wrongedIdentity, crimeID, resolveX(offenderEntityInstance),
                    resolveZ(offenderEntityInstance),
                    certain ? day : day + drawMissedDays(offenderIdentity ^ wrongedIdentity, day), 0f, certain, false);
            records.add(crimeRecordStruct);
        }

        crimeRecordStruct.addWorth(worth);

        if (!certain)
            return;

        crimeRecordStruct.confirm();
        progressionManager.perform(offenderEntityInstance, deedManager.getLawBrokenDeedID(), 1f);
        npcManager.witness(
                offenderEntityInstance, wrongedIdentity,
                crimeManager.getCrimeHandleFromCrimeID(crimeID).getRegard());

        if (crimeID == crimeManager.getMurderCrimeID()
                && countNear(records, crimeRecordStruct, worldHandle) == LawSetting.LAW_RAID_KILLINGS)
            progressionManager.perform(offenderEntityInstance, deedManager.getVillageRaidedDeedID(), 1f);
    }

    void drop(EntityInstance offenderEntityInstance, long wrongedIdentity, short crimeID) {

        ObjectArrayList<CrimeRecordStruct> records = saveManager.getCrimes(offenderEntityInstance.getWorldHandle());

        records.remove(find(
                records, offenderEntityInstance.getConductHandle().getIdentity(), wrongedIdentity, crimeID));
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
            if (records.get(i).getOffenderIdentity() == offenderIdentity
                    && records.get(i).getWrongedIdentity() == wrongedIdentity
                    && records.get(i).getCrimeID() == crimeID)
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

    private boolean isHeard(CrimeRecordStruct crimeRecordStruct, EntityInstance observerEntityInstance) {

        CrimeHandle crimeHandle = crimeManager.getCrimeHandleFromCrimeID(crimeRecordStruct.getCrimeID());
        double age = clockManager.getCalendarDay() - crimeRecordStruct.getDay();
        double beyond = Math.max(0.0, resolveDistance(
                crimeRecordStruct, observerEntityInstance.getWorldHandle(), resolveX(observerEntityInstance),
                resolveZ(observerEntityInstance)) - LawSetting.LAW_PLACE_BLOCKS);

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

    private static double resolveX(EntityInstance entityInstance) {

        WorldPositionStruct worldPositionStruct = entityInstance.getWorldPositionStruct();

        return (double) Coordinate2Long.unpackX(worldPositionStruct.getChunkCoordinate()) * EngineSetting.CHUNK_SIZE
                + worldPositionStruct.getPosition().x;
    }

    private static double resolveZ(EntityInstance entityInstance) {

        WorldPositionStruct worldPositionStruct = entityInstance.getWorldPositionStruct();

        return (double) Coordinate2Long.unpackY(worldPositionStruct.getChunkCoordinate()) * EngineSetting.CHUNK_SIZE
                + worldPositionStruct.getPosition().z;
    }
}
