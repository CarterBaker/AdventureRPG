package application.bootstrap.entitypipeline.npcmanager;

import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.entitypipeline.living.LivingHandle;
import application.bootstrap.entitypipeline.living.LivingPlace;
import application.bootstrap.entitypipeline.livingmanager.LivingManager;
import application.bootstrap.entitypipeline.npc.NpcLineageStruct;
import application.bootstrap.entitypipeline.npc.NpcPlaceKind;
import application.bootstrap.entitypipeline.npc.NpcStayStruct;
import engine.root.BranchPackage;
import it.unimi.dsi.fastutil.ints.IntArrayList;

class NpcStayBranch extends BranchPackage {

    /*
     * Where one who left the home it was born in lives on a day, for NpcManager, worked out from its identity, the
     * personality seed and that day alone and never saved or walked. From the day it leaves, its life is cut into
     * stays of about NPC_STAY_YEARS, each but the first starting a drawn share later than its place on that grid, so
     * the stay a day falls in is found at once. Each stay opens with a living drawn by its weight among those that
     * admit the being as it stands then (its age, its traits) and whose kind of place stands within reach of the home
     * it was born in — another family's home to lodge in, an inn with rooms, a commons, a school's hall, a home
     * standing empty to squat in, or the road, which is always open — the place itself the first of that kind within
     * reach, counting round from a drawn one, that takes it then: a lodging home lived in, a squat standing empty. A
     * living no place takes within NPC_STAY_PLACE_TRIES sends the being to the road. A stay is drawn once and kept on
     * the being's lineage until a day past it is asked about. Every draw is keyed by the being's identity and the
     * stay's number, so the same being lives in the same places on the same days on every visit.
     */

    // Internal
    private ClockManager clockManager;
    private LivingManager livingManager;
    private NpcLifeBranch npcLifeBranch;
    private NpcPlaceBranch npcPlaceBranch;
    private NpcHouseholdBranch npcHouseholdBranch;

    // Road
    private LivingHandle roadLivingHandle;

    // Internal \\

    @Override
    protected void get() {

        // Internal
        this.clockManager = get(ClockManager.class);
        this.livingManager = get(LivingManager.class);
        this.npcLifeBranch = get(NpcLifeBranch.class);
        this.npcPlaceBranch = get(NpcPlaceBranch.class);
        this.npcHouseholdBranch = get(NpcHouseholdBranch.class);
    }

    @Override
    protected void awake() {

        for (short livingID = 1; livingID < livingManager.getLivingIDCount() && roadLivingHandle == null; livingID++)
            if (livingManager.getLivingHandleFromLivingID(livingID).getPlace() == LivingPlace.ROAD)
                roadLivingHandle = livingManager.getLivingHandleFromLivingID(livingID);

        if (roadLivingHandle == null)
            throwException("No living takes a being to the road — at least one living must, for one no other "
                    + "admits.");
    }

    // Stays \\

    NpcStayStruct resolveStay(int origin, NpcLineageStruct npcLineageStruct, double day) {

        NpcStayStruct npcStayStruct = npcLineageStruct.getStay();

        if (!npcStayStruct.holds(day))
            drawStay(origin, npcLineageStruct, day, npcStayStruct);

        return npcStayStruct;
    }

    private void drawStay(int origin, NpcLineageStruct npcLineageStruct, double day, NpcStayStruct npcStayStruct) {

        long identity = npcLineageStruct.getIdentity();
        double leaveDay = npcLineageStruct.getLeaveDay();
        double periodDays = EntitySetting.NPC_STAY_YEARS * clockManager.getDaysPerYear();
        int number = (int) Math.floor((day - leaveDay) / periodDays);

        if (day < resolveStayStart(identity, leaveDay, number, periodDays))
            number--;

        double start = resolveStayStart(identity, leaveDay, number, periodDays);
        double end = Math.min(npcLineageStruct.getDeathDay(),
                resolveStayStart(identity, leaveDay, number + 1, periodDays));
        LivingHandle livingHandle = drawLiving(origin, npcLineageStruct, start, number);
        int place = drawPlace(origin, livingHandle.getPlace(), start, identity, number);

        if (place == EntitySetting.NPC_PLACE_TABLE_INDEX_NONE)
            livingHandle = roadLivingHandle;

        npcStayStruct.set(start, end, livingHandle.getLivingID(), place);
    }

    private double resolveStayStart(long identity, double leaveDay, int number, double periodDays) {

        if (number <= 0)
            return leaveDay;

        return leaveDay + (number + npcLifeBranch.drawAt(identity, EntitySetting.NPC_STAY_JITTER_SALT, number)
                * EntitySetting.NPC_STAY_JITTER_SHARE) * periodDays;
    }

    private LivingHandle drawLiving(int origin, NpcLineageStruct npcLineageStruct, double day, int number) {

        float ageYears = (float) ((day - npcLineageStruct.getBirthDay()) / clockManager.getDaysPerYear());
        float total = 0f;

        for (short livingID = 1; livingID < livingManager.getLivingIDCount(); livingID++)
            total += resolveWeight(origin, npcLineageStruct, livingManager.getLivingHandleFromLivingID(livingID),
                    ageYears);

        float roll = npcLifeBranch.drawAt(npcLineageStruct.getIdentity(), EntitySetting.NPC_STAY_LIVING_SALT, number)
                * total;

        for (short livingID = 1; livingID < livingManager.getLivingIDCount(); livingID++) {

            LivingHandle livingHandle = livingManager.getLivingHandleFromLivingID(livingID);
            float weight = resolveWeight(origin, npcLineageStruct, livingHandle, ageYears);

            if (weight <= 0f)
                continue;

            roll -= weight;

            if (roll < 0f)
                return livingHandle;
        }

        return roadLivingHandle;
    }

    private float resolveWeight(
            int origin,
            NpcLineageStruct npcLineageStruct,
            LivingHandle livingHandle,
            float ageYears) {

        if (!livingHandle.admits(ageYears, npcLineageStruct.getTraitIDs(), npcLineageStruct.getTraitCount()))
            return 0f;

        LivingPlace livingPlace = livingHandle.getPlace();

        return livingPlace == LivingPlace.ROAD || npcHouseholdBranch.isNear(origin, livingPlace.getKind())
                ? livingHandle.getWeight()
                : 0f;
    }

    private int drawPlace(int origin, LivingPlace livingPlace, double day, long identity, int number) {

        if (livingPlace == LivingPlace.ROAD)
            return EntitySetting.NPC_PLACE_TABLE_INDEX_NONE;

        NpcPlaceKind kind = livingPlace.getKind();
        IntArrayList near = npcHouseholdBranch.resolveNear(origin);
        int count = countOfKind(near, origin, kind);
        int skipped = (int) (npcLifeBranch.drawAt(identity, EntitySetting.NPC_STAY_PLACE_SALT, number) * count);
        int tries = Math.min(count, EntitySetting.NPC_STAY_PLACE_TRIES);

        for (int i = 0; tries > 0; i = (i + 1) % near.size()) {

            int place = near.getInt(i);

            if (!isOfKind(place, origin, kind) || skipped-- > 0)
                continue;

            tries--;

            if (takes(place, livingPlace, day))
                return place;
        }

        return EntitySetting.NPC_PLACE_TABLE_INDEX_NONE;
    }

    private int countOfKind(IntArrayList near, int origin, NpcPlaceKind kind) {

        int count = 0;

        for (int i = 0; i < near.size(); i++)
            if (isOfKind(near.getInt(i), origin, kind))
                count++;

        return count;
    }

    private boolean isOfKind(int place, int origin, NpcPlaceKind kind) {
        return place != origin && npcPlaceBranch.getPlaces().getKind(place) == kind;
    }

    private boolean takes(int place, LivingPlace livingPlace, double day) {
        return switch (livingPlace) {
            case LODGE -> !npcHouseholdBranch.isVacant(place, day);
            case SQUAT -> npcHouseholdBranch.isVacant(place, day);
            case INN, COMMONS, HALL, ROAD -> true;
        };
    }
}
