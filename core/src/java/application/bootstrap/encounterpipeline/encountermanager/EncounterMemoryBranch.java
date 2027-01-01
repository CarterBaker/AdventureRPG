package application.bootstrap.encounterpipeline.encountermanager;

import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.encounterpipeline.EncounterSetting;
import application.bootstrap.encounterpipeline.encounter.EncounterAnswerStruct;
import application.bootstrap.encounterpipeline.encounter.EncounterHandle;
import application.bootstrap.encounterpipeline.encounter.EncounterRecordStruct;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.savepipeline.savemanager.SaveManager;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class EncounterMemoryBranch extends BranchPackage {

    /*
     * What came up between whom before, for EncounterManager. keep() writes an encounter down in the world's saves as
     * it is settled, in place of the last of its kind between the same two, and drops whatever is remembered no longer.
     * The rest answer from what is kept: how long ago it was, whether it is still resting, and whether the player gave
     * it a certain answer. They are asked of every being in sight again and again, so the records of the world asked
     * about last are found by key, written anew whenever they have changed.
     */

    // Internal
    private EncounterManager encounterManager;
    private ClockManager clockManager;
    private SaveManager saveManager;

    // Index
    private Long2ObjectOpenHashMap<EncounterRecordStruct> key2EncounterRecord;
    private ObjectArrayList<EncounterRecordStruct> indexedRecords;

    // Internal \\

    @Override
    protected void create() {

        // Index
        this.key2EncounterRecord = new Long2ObjectOpenHashMap<>();
    }

    @Override
    protected void get() {

        // Internal
        this.encounterManager = get(EncounterManager.class);
        this.clockManager = get(ClockManager.class);
        this.saveManager = get(SaveManager.class);
    }

    // Keep \\

    void keep(
            WorldHandle worldHandle,
            EncounterHandle encounterHandle,
            long beingIdentity,
            long playerIdentity,
            String answerName) {

        ObjectArrayList<EncounterRecordStruct> records = saveManager.getEncounters(worldHandle);
        double day = clockManager.getCalendarDay();

        for (int i = records.size() - 1; i >= 0; i--)
            if (isSame(records.get(i), encounterHandle.getEncounterName(), beingIdentity, playerIdentity)
                    || isForgotten(records.get(i), day))
                records.remove(i);

        if (encounterHandle.getRememberedDays() > 0f)
            records.add(new EncounterRecordStruct(
                    encounterHandle.getEncounterName(), beingIdentity, playerIdentity, day, answerName));

        this.indexedRecords = null;
    }

    private boolean isForgotten(EncounterRecordStruct encounterRecordStruct, double day) {
        return !encounterManager.hasEncounter(encounterRecordStruct.getEncounterName())
                || day - encounterRecordStruct.getDay() > encounterManager.getEncounterHandleFromEncounterID(
                        encounterManager.getEncounterIDFromEncounterName(
                                encounterRecordStruct.getEncounterName())).getRememberedDays();
    }

    // Recall \\

    boolean isResting(EncounterHandle encounterHandle, EntityInstance beingEntityInstance, long playerIdentity) {

        EncounterRecordStruct encounterRecordStruct = find(
                encounterHandle, beingEntityInstance.getWorldHandle(),
                beingEntityInstance.getConductHandle().getIdentity(),
                playerIdentity);

        return encounterRecordStruct != null
                && clockManager.getCalendarDay() - encounterRecordStruct.getDay() < encounterHandle.getRestDays();
    }

    double getDaysSince(EntityInstance beingEntityInstance, long playerIdentity, short encounterID) {

        EncounterRecordStruct encounterRecordStruct = find(
                encounterManager.getEncounterHandleFromEncounterID(encounterID), beingEntityInstance.getWorldHandle(),
                beingEntityInstance.getConductHandle().getIdentity(), playerIdentity);

        return encounterRecordStruct != null
                ? clockManager.getCalendarDay() - encounterRecordStruct.getDay()
                : EncounterSetting.ENCOUNTER_NEVER_DAYS;
    }

    int getAnswerReference(String reference) {

        int cut = reference.lastIndexOf(EncounterSetting.ENCOUNTER_REPLY_SEPARATOR);

        if (cut == EngineSetting.INDEX_NOT_FOUND)
            throwException("[EncounterMemoryBranch] No answer is named by: " + reference
                    + " — an answer is named after its encounter and a slash");

        short encounterID = encounterManager.getEncounterIDFromEncounterName(reference.substring(0, cut));
        EncounterAnswerStruct[] answers =
                encounterManager.getEncounterHandleFromEncounterID(encounterID).getAnswers();

        for (int i = 0; i < answers.length; i++)
            if (answers[i].getAnswerName().equals(reference.substring(cut + 1)))
                return encounterID << EncounterSetting.ENCOUNTER_ANSWER_SHIFT | i;

        throwException("[EncounterMemoryBranch] No such answer: " + reference);

        return EngineSetting.REGISTRY_RESERVED_ID;
    }

    boolean isAnswered(WorldHandle worldHandle, long beingIdentity, long playerIdentity, int answerReference) {

        EncounterRecordStruct encounterRecordStruct =
                find(resolveEncounter(answerReference), worldHandle, beingIdentity, playerIdentity);

        return encounterRecordStruct != null
                && encounterRecordStruct.getAnswerName().equals(resolveAnswerName(answerReference));
    }

    int countAnswered(WorldHandle worldHandle, long playerIdentity, int answerReference) {

        ObjectArrayList<EncounterRecordStruct> records = saveManager.getEncounters(worldHandle);
        String encounterName = resolveEncounter(answerReference).getEncounterName();
        String answerName = resolveAnswerName(answerReference);
        int count = 0;

        for (int i = 0; i < records.size(); i++)
            if (records.get(i).getPlayerIdentity() == playerIdentity
                    && records.get(i).getEncounterName().equals(encounterName)
                    && records.get(i).getAnswerName().equals(answerName))
                count++;

        return count;
    }

    private EncounterHandle resolveEncounter(int answerReference) {
        return encounterManager.getEncounterHandleFromEncounterID(
                (short) (answerReference >>> EncounterSetting.ENCOUNTER_ANSWER_SHIFT));
    }

    private String resolveAnswerName(int answerReference) {
        return resolveEncounter(answerReference).getAnswers()[
                answerReference & EncounterSetting.ENCOUNTER_ANSWER_MASK].getAnswerName();
    }

    private EncounterRecordStruct find(
            EncounterHandle encounterHandle,
            WorldHandle worldHandle,
            long beingIdentity,
            long playerIdentity) {

        ObjectArrayList<EncounterRecordStruct> records = saveManager.getEncounters(worldHandle);

        if (records != indexedRecords)
            index(records);

        return key2EncounterRecord.get(resolveKey(encounterHandle.getSeed(), beingIdentity, playerIdentity));
    }

    private void index(ObjectArrayList<EncounterRecordStruct> records) {

        key2EncounterRecord.clear();

        for (int i = 0; i < records.size(); i++) {

            EncounterRecordStruct encounterRecordStruct = records.get(i);

            if (encounterManager.hasEncounter(encounterRecordStruct.getEncounterName()))
                key2EncounterRecord.put(
                        resolveKey(
                                encounterManager.getEncounterHandleFromEncounterID(
                                        encounterManager.getEncounterIDFromEncounterName(
                                                encounterRecordStruct.getEncounterName())).getSeed(),
                                encounterRecordStruct.getBeingIdentity(), encounterRecordStruct.getPlayerIdentity()),
                        encounterRecordStruct);
        }

        this.indexedRecords = records;
    }

    private static long resolveKey(long seed, long beingIdentity, long playerIdentity) {
        return ((seed ^ beingIdentity) * EngineSetting.FNV64_PRIME ^ playerIdentity) * EngineSetting.FNV64_PRIME;
    }

    private static boolean isSame(
            EncounterRecordStruct encounterRecordStruct,
            String encounterName,
            long beingIdentity,
            long playerIdentity) {
        return encounterRecordStruct.getBeingIdentity() == beingIdentity
                && encounterRecordStruct.getPlayerIdentity() == playerIdentity
                && encounterRecordStruct.getEncounterName().equals(encounterName);
    }
}
