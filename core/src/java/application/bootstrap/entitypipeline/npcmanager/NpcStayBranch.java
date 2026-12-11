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

class NpcStayBranch extends BranchPackage {

    /*
     * Where one who left the home it was born in lives on a day, for
     * NpcManager, worked out from its identity, the world's seed and that day
     * alone and never saved or walked. From the day it leaves, its life is cut
     * into stays of about NPC_STAY_YEARS, each but the first starting a drawn
     * share later than its place on that grid, so the stay a day falls in is
     * found at once. Each stay opens with a living drawn by its weight among
     * those that admit the being as it stands then (its age, its traits) and
     * whose kind of place stands within reach of the home it was born in —
     * another family's home to lodge in, an inn with rooms, a commons, a home
     * standing empty to squat in, or the road, which is always open — the
     * place itself the first of that kind within reach, counting round from a
     * drawn one, that takes it then: a lodging home lived in, a squat
     * standing empty. A living no place takes within NPC_STAY_PLACE_TRIES
     * sends the being to the road, as does a squat once its home is lived in
     * again. A stay is drawn once and kept on the being's lineage until a day
     * past it is asked about. Every draw is keyed by the being's identity and the stay's
     * number, so the same being lives in the same places on the same days on
     * every visit.
     */

    // Internal
    private ClockManager clockManager;
    private LivingManager livingManager;
    private NpcLifeBranch npcLifeBranch;
    private NpcPlaceBranch npcPlaceBranch;
    private NpcHouseholdBranch npcHouseholdBranch;

    // Road — the first living taking a being to the road, the one no other leaves it short of
    private LivingHandle roadLiving;

    // Base \\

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

        for (short livingID = 1; livingID < livingManager.getLivingIDCount() && roadLiving == null; livingID++)
            if (livingManager.getLivingHandleFromLivingID(livingID).getPlace() == LivingPlace.ROAD)
                roadLiving = livingManager.getLivingHandleFromLivingID(livingID);

        if (roadLiving == null)
            throwException("No living takes a being to the road — at least one living must, for one no other "
                    + "admits.");
    }

    // Stays \\

    // The stay of a being born in a home that a day falls in, written to out: none before it left or once its life
    // has run out — the stay drawn once and kept on the being until a day past it is asked about, a squat sending it
    // to the road once its home is lived in again
    void resolveStay(int origin, NpcLineageStruct being, double day, NpcStayStruct out) {

        out.clear();

        if (day < being.getLeaveDay() || day >= being.getDeathDay())
            return;

        NpcStayStruct known = being.getStay();

        if (!known.holds(day))
            drawStay(origin, being, day, known);

        out.copyFrom(known);

        if (out.getPlace() != NpcPlaceTableStruct.NONE
                && livingManager.getLivingHandleFromLivingID(out.getLivingID()).getPlace() == LivingPlace.SQUAT
                && !npcHouseholdBranch.isVacant(out.getPlace(), day))
            out.set(out.getStart(), out.getEnd(), roadLiving.getLivingID(), NpcPlaceTableStruct.NONE);
    }

    // The stay a day falls in, drawn afresh: its days on the being's grid, the living it takes up then and the place
    // that takes it, the road when none does
    private void drawStay(int origin, NpcLineageStruct being, double day, NpcStayStruct out) {

        long identity = being.getIdentity();
        double leaveDay = being.getLeaveDay();
        double periodDays = EngineSetting.NPC_STAY_YEARS * clockManager.getDaysPerYear();
        int number = (int) Math.floor((day - leaveDay) / periodDays);

        if (day < resolveStayStart(identity, leaveDay, number, periodDays))
            number--;

        double start = resolveStayStart(identity, leaveDay, number, periodDays);
        double end = Math.min(being.getDeathDay(), resolveStayStart(identity, leaveDay, number + 1, periodDays));
        LivingHandle living = drawLiving(origin, being, start, number);
        int place = drawPlace(origin, living.getPlace(), start, identity, number);

        if (place == NpcPlaceTableStruct.NONE)
            living = roadLiving;

        out.set(start, end, living.getLivingID(), place);
    }

    // The day a stay starts: the day the being left for the first, else its place on the grid, strayed later by a
    // drawn share
    private double resolveStayStart(long identity, double leaveDay, int number, double periodDays) {

        if (number <= 0)
            return leaveDay;

        return leaveDay + (number + npcLifeBranch.drawAt(identity, EngineSetting.NPC_STAY_JITTER_SALT, number)
                * EngineSetting.NPC_STAY_JITTER_SHARE) * periodDays;
    }

    // The living taken up, by weight among those admitting the being as it stands on a day and whose kind of place
    // stands within reach of the home it was born in
    private LivingHandle drawLiving(int origin, NpcLineageStruct being, double day, int number) {

        float ageYears = (float) ((day - being.getBirthDay()) / clockManager.getDaysPerYear());
        float total = 0f;

        for (short livingID = 1; livingID < livingManager.getLivingIDCount(); livingID++)
            total += resolveWeight(origin, being, livingManager.getLivingHandleFromLivingID(livingID), ageYears);

        float roll = npcLifeBranch.drawAt(being.getIdentity(), EngineSetting.NPC_STAY_LIVING_SALT, number) * total;

        for (short livingID = 1; livingID < livingManager.getLivingIDCount(); livingID++) {

            LivingHandle living = livingManager.getLivingHandleFromLivingID(livingID);
            float weight = resolveWeight(origin, being, living, ageYears);

            if (weight <= 0f)
                continue;

            roll -= weight;

            if (roll < 0f)
                return living;
        }

        return roadLiving;
    }

    // How likely a living is for a being: its weight when it admits the being and its kind of place stands within
    // reach, none otherwise
    private float resolveWeight(int origin, NpcLineageStruct being, LivingHandle living, float ageYears) {

        if (!living.admits(ageYears, being.getTraitIDs(), being.getTraitCount()))
            return 0f;

        LivingPlace livingPlace = living.getPlace();

        return livingPlace == LivingPlace.ROAD || npcHouseholdBranch.isNear(origin, livingPlace.getKind())
                ? living.getWeight()
                : 0f;
    }

    // The place a living takes the being to on a day: the first of its kind within reach, counting round from a drawn
    // one, that takes it then, none on the road or when none within the tries does
    private int drawPlace(int origin, LivingPlace livingPlace, double day, long identity, int number) {

        if (livingPlace == LivingPlace.ROAD)
            return NpcPlaceTableStruct.NONE;

        NpcPlaceTableStruct places = npcPlaceBranch.getPlaces();
        NpcPlaceKind kind = livingPlace.getKind();
        IntArrayList near = npcHouseholdBranch.resolveNear(origin);
        int count = near.size();
        int first = Math.min(count - 1, (int) (npcLifeBranch.drawAt(
                identity, EngineSetting.NPC_STAY_PLACE_SALT, number) * count));
        int tries = 0;

        for (int i = 0; i < count && tries < EngineSetting.NPC_STAY_PLACE_TRIES; i++) {

            int place = near.getInt((first + i) % count);

            if (place == origin || places.getKind(place) != kind)
                continue;

            tries++;

            if (takes(place, livingPlace, day))
                return place;
        }

        return NpcPlaceTableStruct.NONE;
    }

    // True when a place takes one living there on a day: a lodging home while lived in, a squat while empty, any inn
    // or commons
    private boolean takes(int place, LivingPlace livingPlace, double day) {
        return switch (livingPlace) {
            case LODGE -> !npcHouseholdBranch.isVacant(place, day);
            case SQUAT -> npcHouseholdBranch.isVacant(place, day);
            case INN, COMMONS, ROAD -> true;
        };
    }
}
