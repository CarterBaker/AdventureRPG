package application.bootstrap.encounterpipeline.encountermanager;

import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.encounterpipeline.EncounterSetting;
import application.bootstrap.encounterpipeline.encounter.EncounterBegin;
import application.bootstrap.encounterpipeline.encounter.EncounterHandle;
import application.bootstrap.encounterpipeline.encounter.EncounterMeetingInstance;
import application.bootstrap.encounterpipeline.encounter.EncounterTurnStruct;
import application.bootstrap.encounterpipeline.factmanager.FactManager;
import application.bootstrap.entitypipeline.progression.DispositionHandle;
import application.bootstrap.entitypipeline.npc.NpcHandle;
import application.bootstrap.entitypipeline.npcmanager.NpcManager;
import application.bootstrap.progressionpipeline.professionmanager.ProfessionManager;
import application.bootstrap.progressionpipeline.util.ValueMapStruct;
import application.bootstrap.worldpipeline.util.BiomeFieldUtility;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import it.unimi.dsi.fastutil.shorts.Short2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.shorts.ShortArrayList;

class EncounterDrawBranch extends BranchPackage {

    /*
     * Says which encounter a being is minded to just now, for EncounterManager. What a being is settles once which
     * encounters may ever come of it. Of those, each is a draw by the being's identity, the encounter's seed and the
     * stretch of days it is, so the same being is minded to the same things all that while whoever asks, and its traits
     * make some likelier; only one drawn, and not resting between the two, has its facts asked about. Of several that
     * hold, the one of most rank comes first.
     */

    // Internal
    private EncounterManager encounterManager;
    private FactManager factManager;
    private ClockManager clockManager;
    private NpcManager npcManager;
    private ProfessionManager professionManager;
    private EncounterMemoryBranch encounterMemoryBranch;

    // Kinds
    private Short2ObjectOpenHashMap<ShortArrayList> npcID2EncounterIDs;

    // Internal \\

    @Override
    protected void create() {

        // Kinds
        this.npcID2EncounterIDs = new Short2ObjectOpenHashMap<>();
    }

    @Override
    protected void get() {

        // Internal
        this.encounterManager = get(EncounterManager.class);
        this.factManager = get(FactManager.class);
        this.clockManager = get(ClockManager.class);
        this.npcManager = get(NpcManager.class);
        this.professionManager = get(ProfessionManager.class);
        this.encounterMemoryBranch = get(EncounterMemoryBranch.class);
    }

    // Find \\

    boolean isMinded(
            EncounterTurnStruct encounterTurnStruct,
            EncounterBegin encounterBegin,
            float distance,
            boolean urgentOnly) {

        ShortArrayList encounterIDs = resolveKind(encounterTurnStruct.getResident());

        for (int i = 0; i < encounterIDs.size(); i++) {

            EncounterHandle encounterHandle =
                    encounterManager.getEncounterHandleFromEncounterID(encounterIDs.getShort(i));

            if (isOffered(encounterHandle, encounterBegin, distance, urgentOnly)
                    && isMinded(encounterHandle, encounterTurnStruct))
                return true;
        }

        return false;
    }

    short find(
            EncounterTurnStruct encounterTurnStruct,
            EncounterBegin encounterBegin,
            float distance,
            boolean urgentOnly) {

        ShortArrayList encounterIDs = resolveKind(encounterTurnStruct.getResident());
        short foundEncounterID = EngineSetting.REGISTRY_RESERVED_ID;
        float rank = Float.NEGATIVE_INFINITY;

        for (int i = 0; i < encounterIDs.size(); i++) {

            EncounterHandle encounterHandle =
                    encounterManager.getEncounterHandleFromEncounterID(encounterIDs.getShort(i));

            if (encounterHandle.getRank() <= rank
                    || !isOffered(encounterHandle, encounterBegin, distance, urgentOnly)
                    || !isMinded(encounterHandle, encounterTurnStruct)
                    || !factManager.isMet(encounterHandle.getFacts(), encounterTurnStruct))
                continue;

            foundEncounterID = encounterHandle.getEncounterID();
            rank = encounterHandle.getRank();
        }

        return foundEncounterID;
    }

    void stand(EncounterTurnStruct encounterTurnStruct, EncounterMeetingInstance encounterMeetingInstance) {

        ShortArrayList encounterIDs = resolveKind(encounterTurnStruct.getResident());

        for (int i = 0; i < encounterIDs.size(); i++) {

            EncounterHandle encounterHandle =
                    encounterManager.getEncounterHandleFromEncounterID(encounterIDs.getShort(i));

            if (encounterHandle.getBegin() == EncounterBegin.TALK && !encounterHandle.isOpening()
                    && isMinded(encounterHandle, encounterTurnStruct)
                    && factManager.isMet(encounterHandle.getFacts(), encounterTurnStruct))
                encounterMeetingInstance.stand(encounterHandle.getEncounterID());
        }
    }

    // Kind \\

    private ShortArrayList resolveKind(int resident) {

        NpcHandle npcHandle = npcManager.getResidents().getNpcHandle(resident);
        ShortArrayList encounterIDs = npcID2EncounterIDs.get(npcHandle.getNpcID());

        if (encounterIDs != null)
            return encounterIDs;

        String professionName = npcHandle.getProfessionID() == EngineSetting.REGISTRY_RESERVED_ID
                ? EncounterSetting.ENCOUNTER_NONE
                : professionManager.getProfessionHandleFromProfessionID(npcHandle.getProfessionID())
                        .getProfessionName();

        encounterIDs = new ShortArrayList();

        for (short encounterID = EngineSetting.REGISTRY_RESERVED_ID + 1;
                encounterID < encounterManager.getEncounterIDCount(); encounterID++)
            if (encounterManager.getEncounterHandleFromEncounterID(encounterID).getWho()
                    .admits(npcHandle, professionName))
                encounterIDs.add(encounterID);

        npcID2EncounterIDs.put(npcHandle.getNpcID(), encounterIDs);

        return encounterIDs;
    }

    // Draw \\

    private static boolean isOffered(
            EncounterHandle encounterHandle,
            EncounterBegin encounterBegin,
            float distance,
            boolean urgentOnly) {
        return encounterHandle.getBegin() == encounterBegin && encounterHandle.isOpening()
                && encounterHandle.getReachBlocks() >= distance && (!urgentOnly || encounterHandle.isUrgent());
    }

    private boolean isMinded(EncounterHandle encounterHandle, EncounterTurnStruct encounterTurnStruct) {
        return encounterHandle.getWho().admits(
                npcManager.getResidents().isYoung(encounterTurnStruct.getResident()))
                && isDrawn(encounterHandle, encounterTurnStruct)
                && !encounterMemoryBranch.isResting(
                        encounterHandle, encounterTurnStruct.getBeing(), encounterTurnStruct.getPlayerIdentity());
    }

    private boolean isDrawn(EncounterHandle encounterHandle, EncounterTurnStruct encounterTurnStruct) {

        float chance = encounterHandle.getChance() * resolveLean(
                encounterHandle.getLeans(), encounterTurnStruct.getBeing().getDispositionHandle());

        if (chance >= 1f)
            return true;

        long seed = encounterTurnStruct.getBeingIdentity() ^ encounterHandle.getSeed();
        double phase = BiomeFieldUtility.hash01(seed ^ EncounterSetting.ENCOUNTER_PHASE_SALT);
        long window = (long) Math.floor(clockManager.getCalendarDay() / encounterHandle.getDays() + phase);

        return BiomeFieldUtility.hash01(
                (seed ^ EncounterSetting.ENCOUNTER_DRAW_SALT) + window * EncounterSetting.ENCOUNTER_WINDOW_MIX)
                < chance;
    }

    private static float resolveLean(ValueMapStruct leansValueMapStruct, DispositionHandle dispositionHandle) {

        float lean = 1f;

        for (int i = 0; i < dispositionHandle.getTraitCount(); i++)
            lean *= leansValueMapStruct.find(dispositionHandle.getTraitID(i), 1f);

        return lean;
    }
}
