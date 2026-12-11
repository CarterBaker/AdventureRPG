package application.bootstrap.entitypipeline.npcmanager;

import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.entitypipeline.living.LivingHandle;
import application.bootstrap.entitypipeline.living.LivingPlace;
import application.bootstrap.entitypipeline.livingmanager.LivingManager;
import application.bootstrap.entitypipeline.npc.NpcLineageStruct;
import application.bootstrap.entitypipeline.npc.NpcPlaceKind;
import application.bootstrap.entitypipeline.npc.NpcPlaceTableStruct;
import application.bootstrap.entitypipeline.npc.NpcStayStruct;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;

class NpcStayBranch extends BranchPackage {

    /*
     * Where one who left the home it was born in lives, for NpcManager,
     * derived from its identity, the world's seed and the calendar and never
     * saved. From the day it leaves, its life is a run of stays: each opens
     * with a living drawn by its weight among those that admit the being as
     * it stands then (its age, its traits) and that some place within reach
     * of the home it was born in offers that day — another family's home to
     * lodge in, an inn with rooms, a commons, a home standing empty to squat
     * in, or the road, which is always open — the place itself drawn among
     * those that offer it, and lasts a drawn span of the living's years, a
     * squat no longer than the home stands empty, until it takes stock
     * again; the run ends with its life. Every draw is keyed by the being's
     * identity and the stay's number, so the same being lives in the same
     * places on the same days on every visit. A being's stays are walked
     * once and kept, further only as later days are asked about.
     */

    // Internal
    private ClockManager clockManager;
    private LivingManager livingManager;
    private NpcLifeBranch npcLifeBranch;
    private NpcPlaceBranch npcPlaceBranch;
    private NpcHouseholdBranch npcHouseholdBranch;

    // Stays — every being's walked so far, by identity
    private Long2ObjectOpenHashMap<NpcStayStruct> identity2Stays;

    // Scratch — the place each kind offers, as many as offer it
    private IntArrayList candidateScratch;

    // Base \\

    @Override
    protected void create() {

        // Stays
        this.identity2Stays = new Long2ObjectOpenHashMap<>();

        // Scratch
        this.candidateScratch = new IntArrayList();
    }

    @Override
    protected void get() {

        // Internal
        this.clockManager = get(ClockManager.class);
        this.livingManager = get(LivingManager.class);
        this.npcLifeBranch = get(NpcLifeBranch.class);
        this.npcPlaceBranch = get(NpcPlaceBranch.class);
        this.npcHouseholdBranch = get(NpcHouseholdBranch.class);
    }

    // Stays \\

    // Every stay walked let go
    void forget() {
        identity2Stays.clear();
    }

    // A being's stays walked at least as far as a day, from the home it was born in
    NpcStayStruct resolveStays(int origin, NpcLineageStruct being, double day) {

        NpcStayStruct stays = identity2Stays.get(being.getIdentity());

        if (stays == null) {
            stays = new NpcStayStruct();
            identity2Stays.put(being.getIdentity(), stays);
        }

        for (int i = 0; i < EngineSetting.NPC_STAY_MAX && !stays.isDone() && stays.getWalkedThrough() <= day; i++)
            walkNext(origin, being, stays);

        return stays;
    }

    // The stay a day falls in, INDEX_NOT_FOUND before the being left or once its life has run out
    static int findStay(NpcStayStruct stays, double day) {

        for (int i = stays.getCount() - 1; i >= 0; i--)
            if (stays.getStart(i) <= day && day < stays.getEnd(i))
                return i;

        return EngineSetting.INDEX_NOT_FOUND;
    }

    // The next stay: a living the being takes up where it stands, at a place that offers it, for a drawn span
    private void walkNext(int origin, NpcLineageStruct being, NpcStayStruct stays) {

        int number = stays.getCount();
        double start = number == 0 ? being.getLeaveDay() : stays.getEnd(number - 1);

        if (start >= being.getDeathDay()) {
            stays.finish();
            return;
        }

        long identity = being.getIdentity();
        LivingHandle living = drawLiving(origin, being, start, number);
        int place = drawPlace(origin, living.getPlace(), start, identity, number);
        int daysPerYear = clockManager.getDaysPerYear();
        double years = living.getStayMinYears() + npcLifeBranch.draw(
                identity ^ (number * EngineSetting.NPC_STAY_LENGTH_SALT), EngineSetting.NPC_STAY_LENGTH_SALT)
                * (living.getStayMaxYears() - living.getStayMinYears());
        double end = Math.min(being.getDeathDay(), start + years * daysPerYear);

        if (living.getPlace() == LivingPlace.SQUAT)
            end = Math.min(end, npcHouseholdBranch.resolveVacancyEnd(place, start));

        stays.add(start, Math.max(end, start + 1.0), living.getLivingID(), place);
    }

    // The living taken up, by weight among those admitting the being as it stands on a day and offered within reach
    // of the home it was born in
    private LivingHandle drawLiving(int origin, NpcLineageStruct being, double day, int number) {

        float ageYears = (float) ((day - being.getBirthDay()) / clockManager.getDaysPerYear());
        float total = 0f;

        for (short livingID = 1; livingID < livingManager.getLivingIDCount(); livingID++)
            total += resolveWeight(origin, being, livingManager.getLivingHandleFromLivingID(livingID), ageYears, day);

        float roll = npcLifeBranch.draw(
                being.getIdentity() ^ (number * EngineSetting.NPC_STAY_LIVING_SALT),
                EngineSetting.NPC_STAY_LIVING_SALT) * total;
        LivingHandle fallback = null;

        for (short livingID = 1; livingID < livingManager.getLivingIDCount(); livingID++) {

            LivingHandle living = livingManager.getLivingHandleFromLivingID(livingID);
            float weight = resolveWeight(origin, being, living, ageYears, day);

            if (living.getPlace() == LivingPlace.ROAD && fallback == null)
                fallback = living;

            if (weight <= 0f)
                continue;

            roll -= weight;

            if (roll < 0f)
                return living;
        }

        if (fallback == null)
            throwException("No living takes a being to the road — at least one living must, for one no other "
                    + "admits.");

        return fallback;
    }

    // How likely a living is for a being on a day: its weight when it admits the being and a place offers it, none
    // otherwise
    private float resolveWeight(int origin, NpcLineageStruct being, LivingHandle living, float ageYears, double day) {

        if (!living.admits(ageYears, being.getTraitIDs(), being.getTraitCount()))
            return 0f;

        return collectOffering(origin, living.getPlace(), day) > 0 ? living.getWeight() : 0f;
    }

    // The place a living takes the being to, drawn among those within reach that offer it on a day, none on the road
    private int drawPlace(int origin, LivingPlace livingPlace, double day, long identity, int number) {

        int count = collectOffering(origin, livingPlace, day);

        if (livingPlace == LivingPlace.ROAD || count == 0)
            return NpcPlaceTableStruct.NONE;

        float roll = npcLifeBranch.draw(
                identity ^ (number * EngineSetting.NPC_STAY_PLACE_SALT), EngineSetting.NPC_STAY_PLACE_SALT);

        return candidateScratch.getInt(Math.min(count - 1, (int) (roll * count)));
    }

    // Every place within reach of a home that offers a living on a day, gathered into the scratch, returned by count;
    // the road is offered everywhere
    private int collectOffering(int origin, LivingPlace livingPlace, double day) {

        candidateScratch.clear();

        if (livingPlace == LivingPlace.ROAD)
            return 1;

        NpcPlaceTableStruct places = npcPlaceBranch.getPlaces();
        IntArrayList near = npcHouseholdBranch.resolveNear(origin);

        for (int i = 0; i < near.size(); i++) {

            int place = near.getInt(i);

            if (place != origin && offers(place, places.getKind(place), livingPlace, day))
                candidateScratch.add(place);
        }

        return candidateScratch.size();
    }

    // True when a place offers a living on a day: a home lived in to lodge with, an inn, a commons, a home standing
    // empty to squat in
    private boolean offers(int place, NpcPlaceKind kind, LivingPlace livingPlace, double day) {
        return switch (livingPlace) {
            case LODGE -> kind == NpcPlaceKind.HOME && !npcHouseholdBranch.isVacant(place, day);
            case INN -> kind == NpcPlaceKind.INN;
            case COMMONS -> kind == NpcPlaceKind.COMMONS;
            case SQUAT -> kind == NpcPlaceKind.HOME && npcHouseholdBranch.isVacant(place, day);
            case ROAD -> false;
        };
    }
}
