package application.bootstrap.entitypipeline.npcmanager;

import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.entitypipeline.npc.NpcHandle;
import application.bootstrap.entitypipeline.npc.NpcHouseholdRole;
import application.bootstrap.entitypipeline.npc.NpcHouseholdStruct;
import application.bootstrap.entitypipeline.npc.NpcLineageStruct;
import application.bootstrap.entitypipeline.race.RaceData;
import application.bootstrap.progressionpipeline.util.IdentityUtility;
import engine.root.BranchPackage;
import engine.root.EngineSetting;

class NpcHouseholdBranch extends BranchPackage {

    /*
     * The families living in homes for NpcManager, walked from a home's
     * identity, the world's seed and the calendar through NpcLifeBranch's
     * draws and never saved, so a home holds the same family on every visit
     * and is found as time has left it however long it went unvisited.
     * A home's first keeper is of age somewhere within its life as the world
     * starts. Each keeper takes a mate by a draw, the mate born near its own
     * age and joining it on a drawn day once both are of age, unless the
     * keeper dies first; the two then have as many children as their draw
     * gives, each born some years after the last, while both still live and
     * neither is past its bearing years, each taking after both. A child
     * leaves home on a drawn day once grown, save the heir: the first child,
     * counting round from a drawn one, who outlives both parents, and who
     * never leaves. The heir keeps the home from the day it takes a mate, or
     * from its last parent's death if that comes first, so a home may hold
     * three generations, an orphan may keep it with its brothers and sisters
     * about it, and a keeper's parents live out their days there as elders.
     * When a keeping couple dies with no heir the home passes to a newcomer of
     * age on the day the last of them dies, who may come with a mate and the
     * children they had before. trace() walks the generations up to today and
     * gives every member living there now with the place it holds.
     */

    // Internal
    private ClockManager clockManager;
    private NpcLifeBranch npcLifeBranch;

    // Generations — the family walked and the one after it, traded at every generation
    private NpcLineageStruct[] current;
    private NpcLineageStruct[] next;
    private int childCount;

    // Household
    private NpcHouseholdStruct household;

    // Base \\

    @Override
    protected void create() {

        // Generations
        this.current = createFamily();
        this.next = createFamily();

        // Household
        this.household = new NpcHouseholdStruct();
    }

    @Override
    protected void get() {

        // Internal
        this.clockManager = get(ClockManager.class);
        this.npcLifeBranch = get(NpcLifeBranch.class);
    }

    // A keeper, its mate and room for every child a couple may have
    private static NpcLineageStruct[] createFamily() {

        NpcLineageStruct[] family = new NpcLineageStruct[EngineSetting.NPC_HOUSEHOLD_FAMILY_CHILD_SLOT
                + EngineSetting.NPC_HOUSEHOLD_CHILD_WEIGHTS.length - 1];

        for (int i = 0; i < family.length; i++)
            family[i] = new NpcLineageStruct();

        return family;
    }

    // Trace \\

    // Everyone living in the home of an identity in a world of a seed today, read before the next trace
    NpcHouseholdStruct trace(long homeIdentity, long worldSeed, NpcHandle npcHandle, RaceData raceData) {

        npcLifeBranch.prepare(worldSeed);
        household.clear();

        double today = clockManager.getCalendarDay();
        int daysPerYear = clockManager.getDaysPerYear();
        int generation = 0;

        found(homeIdentity, npcHandle, raceData, daysPerYear);

        while (true) {

            NpcLineageStruct keeper = current[EngineSetting.NPC_HOUSEHOLD_FAMILY_KEEPER_SLOT];

            wed(homeIdentity, generation, npcHandle, raceData, daysPerYear);
            bear(homeIdentity, generation, npcHandle, raceData, daysPerYear);

            double lineEnd = resolveLineEnd();
            int heir = chooseHeir(lineEnd);
            double handedOn = heir == EngineSetting.INDEX_NOT_FOUND
                    ? lineEnd
                    : Math.min(lineEnd, resolveUnionDay(
                            current[EngineSetting.NPC_HOUSEHOLD_FAMILY_CHILD_SLOT + heir], raceData, daysPerYear));

            gather(today, handedOn, heir);

            if (handedOn > today || generation >= EngineSetting.NPC_GENERATION_MAX)
                return household;

            if (heir != EngineSetting.INDEX_NOT_FOUND)
                inherit(heir);
            else
                arrive(homeIdentity, generation + 1, keeper, lineEnd, npcHandle, raceData, daysPerYear);

            generation++;
        }
    }

    // The home's first keeper, of age somewhere within its life as the world starts, there as long as it lives
    private void found(long homeIdentity, NpcHandle npcHandle, RaceData raceData, int daysPerYear) {

        NpcLineageStruct keeper = current[EngineSetting.NPC_HOUSEHOLD_FAMILY_KEEPER_SLOT];
        long identity = IdentityUtility.fromMember(homeIdentity, 0, EngineSetting.NPC_HOUSEHOLD_FAMILY_KEEPER_SLOT);
        float adultYears = raceData.getAdultYears();
        float lifespanYears = npcLifeBranch.drawLifespan(identity, raceData);
        float ageYears = adultYears
                + npcLifeBranch.draw(identity, EngineSetting.NPC_AGE_SALT) * (lifespanYears - adultYears);
        double birthDay = clockManager.getStartCalendarDay() - ageYears * daysPerYear;

        npcLifeBranch.describe(
                keeper, identity, 0, birthDay, birthDay + lifespanYears * daysPerYear, null, null, npcHandle, raceData);
    }

    // The heir keeps the home after its parents, its brothers and sisters set aside
    private void inherit(int heir) {

        NpcLineageStruct[] before = current;

        next[EngineSetting.NPC_HOUSEHOLD_FAMILY_KEEPER_SLOT].copyFrom(
                before[EngineSetting.NPC_HOUSEHOLD_FAMILY_CHILD_SLOT + heir]);
        current = next;
        next = before;
    }

    // A newcomer of age takes the home on the day its last keeper died, the keeper of the generation it begins
    private void arrive(
            long homeIdentity,
            int generation,
            NpcLineageStruct lastKeeper,
            double arriveDay,
            NpcHandle npcHandle,
            RaceData raceData,
            int daysPerYear) {

        NpcLineageStruct keeper = next[EngineSetting.NPC_HOUSEHOLD_FAMILY_KEEPER_SLOT];
        long identity = IdentityUtility.fromMember(
                homeIdentity, generation, EngineSetting.NPC_HOUSEHOLD_FAMILY_KEEPER_SLOT);
        double birthDay = npcLifeBranch.drawNewcomerBirthDay(identity, arriveDay, raceData, daysPerYear);

        npcLifeBranch.describe(
                keeper,
                identity,
                lastKeeper.getGeneration() + 1,
                birthDay,
                npcLifeBranch.resolveDeathDay(identity, birthDay, arriveDay, raceData, daysPerYear),
                null,
                null,
                npcHandle,
                raceData);
        keeper.dwell(arriveDay, Double.POSITIVE_INFINITY);

        NpcLineageStruct[] before = current;

        current = next;
        next = before;
    }

    // The keeper takes a mate by a draw, born near its age, joining it on a drawn day once both are of age — none
    // when the draw falls short or the keeper dies first
    private void wed(long homeIdentity, int generation, NpcHandle npcHandle, RaceData raceData, int daysPerYear) {

        NpcLineageStruct keeper = current[EngineSetting.NPC_HOUSEHOLD_FAMILY_KEEPER_SLOT];
        NpcLineageStruct mate = current[EngineSetting.NPC_HOUSEHOLD_FAMILY_MATE_SLOT];
        double unionDay = resolveUnionDay(keeper, raceData, daysPerYear);

        keeper.setMateIdentity(EngineSetting.IDENTITY_NONE);
        mate.live(EngineSetting.IDENTITY_NONE, generation, unionDay, unionDay, EngineSetting.IDENTITY_NONE);

        if (unionDay >= keeper.getDeathDay())
            return;

        long identity = IdentityUtility.fromMember(
                homeIdentity, generation, EngineSetting.NPC_HOUSEHOLD_FAMILY_MATE_SLOT);
        double birthDay = resolveMateBirthDay(keeper, daysPerYear);

        npcLifeBranch.describe(
                mate,
                identity,
                keeper.getGeneration(),
                birthDay,
                npcLifeBranch.resolveDeathDay(identity, birthDay, unionDay, raceData, daysPerYear),
                null,
                null,
                npcHandle,
                raceData);

        if (raceData.getGenderCount() > 1)
            mate.setGenderIndex((keeper.getGenderIndex() + 1) % raceData.getGenderCount());

        mate.setMateIdentity(keeper.getIdentity());
        mate.dwell(Math.max(unionDay, keeper.getArriveDay()), Double.POSITIVE_INFINITY);
        keeper.setMateIdentity(identity);
    }

    // The couple's children, as many as their draw gives, each born some years after the last while both live and
    // neither is past its bearing years, leaving home on a drawn day once grown
    private void bear(long homeIdentity, int generation, NpcHandle npcHandle, RaceData raceData, int daysPerYear) {

        NpcLineageStruct keeper = current[EngineSetting.NPC_HOUSEHOLD_FAMILY_KEEPER_SLOT];
        NpcLineageStruct mate = current[EngineSetting.NPC_HOUSEHOLD_FAMILY_MATE_SLOT];

        childCount = 0;

        if (!hasMate())
            return;

        float adultYears = raceData.getAdultYears();
        double unionDay = resolveUnionDay(keeper, raceData, daysPerYear);
        double bearingYears = (adultYears + EngineSetting.NPC_HOUSEHOLD_BEARING_YEARS) * daysPerYear;
        double lastDay = Math.min(
                Math.min(keeper.getDeathDay(), mate.getDeathDay()),
                Math.min(keeper.getBirthDay(), mate.getBirthDay()) + bearingYears);
        int wanted = drawChildCount(keeper);
        double birthDay = unionDay + EngineSetting.NPC_HOUSEHOLD_FIRST_CHILD_YEARS * daysPerYear;

        for (int i = 0; i < wanted; i++) {

            NpcLineageStruct child = current[EngineSetting.NPC_HOUSEHOLD_FAMILY_CHILD_SLOT + i];
            long identity = IdentityUtility.fromMember(
                    homeIdentity, generation, EngineSetting.NPC_HOUSEHOLD_FAMILY_CHILD_SLOT + i);

            birthDay += npcLifeBranch.draw(identity, EngineSetting.NPC_HOUSEHOLD_BIRTH_SALT)
                    * EngineSetting.NPC_HOUSEHOLD_CHILD_SPACING_YEARS * daysPerYear;

            if (birthDay >= lastDay)
                return;

            npcLifeBranch.describe(
                    child,
                    identity,
                    keeper.getGeneration() + 1,
                    birthDay,
                    npcLifeBranch.resolveDeathDay(identity, birthDay, birthDay, raceData, daysPerYear),
                    mate,
                    keeper,
                    npcHandle,
                    raceData);
            child.dwell(
                    Math.max(birthDay, keeper.getArriveDay()),
                    birthDay + (adultYears + npcLifeBranch.draw(identity, EngineSetting.NPC_HOUSEHOLD_LEAVE_SALT)
                            * EngineSetting.NPC_HOUSEHOLD_LEAVE_SPAN_YEARS) * daysPerYear);

            childCount++;
            birthDay += EngineSetting.NPC_HOUSEHOLD_CHILD_SPACING_YEARS * daysPerYear;
        }
    }

    // The first child, counting round from a drawn one, who outlives both its parents, kept home for good — none
    // when no child does
    private int chooseHeir(double lineEnd) {

        if (childCount == 0)
            return EngineSetting.INDEX_NOT_FOUND;

        NpcLineageStruct keeper = current[EngineSetting.NPC_HOUSEHOLD_FAMILY_KEEPER_SLOT];
        int first = Math.min(
                childCount - 1,
                (int) (npcLifeBranch.draw(keeper.getIdentity(), EngineSetting.NPC_HOUSEHOLD_HEIR_SALT) * childCount));

        for (int i = 0; i < childCount; i++) {

            int index = (first + i) % childCount;
            NpcLineageStruct child = current[EngineSetting.NPC_HOUSEHOLD_FAMILY_CHILD_SLOT + index];

            if (child.getDeathDay() <= lineEnd)
                continue;

            child.dwell(child.getArriveDay(), Double.POSITIVE_INFINITY);

            return index;
        }

        return EngineSetting.INDEX_NOT_FOUND;
    }

    // Gather \\

    // Every member of the family walked who lives in the home today, the keeping couple's place theirs until the
    // day the home is handed on, elders once it has been
    private void gather(double today, double handedOn, int heir) {

        boolean keeping = today < handedOn;

        take(current[EngineSetting.NPC_HOUSEHOLD_FAMILY_KEEPER_SLOT], today,
                keeping ? NpcHouseholdRole.HEAD : NpcHouseholdRole.ELDER);

        if (hasMate())
            take(current[EngineSetting.NPC_HOUSEHOLD_FAMILY_MATE_SLOT], today,
                    keeping ? NpcHouseholdRole.MATE : NpcHouseholdRole.ELDER);

        for (int i = 0; i < childCount; i++)
            if (i != heir || keeping)
                take(current[EngineSetting.NPC_HOUSEHOLD_FAMILY_CHILD_SLOT + i], today,
                        keeping ? NpcHouseholdRole.CHILD : NpcHouseholdRole.KIN);
    }

    private void take(NpcLineageStruct lineage, double today, NpcHouseholdRole role) {

        if (lineage.isHomeOn(today))
            household.add(lineage, role);
    }

    // Utility \\

    private boolean hasMate() {
        return current[EngineSetting.NPC_HOUSEHOLD_FAMILY_KEEPER_SLOT].getMateIdentity()
                != EngineSetting.IDENTITY_NONE;
    }

    // The day the last of the keeping couple dies
    private double resolveLineEnd() {

        double lineEnd = current[EngineSetting.NPC_HOUSEHOLD_FAMILY_KEEPER_SLOT].getDeathDay();

        return hasMate()
                ? Math.max(lineEnd, current[EngineSetting.NPC_HOUSEHOLD_FAMILY_MATE_SLOT].getDeathDay())
                : lineEnd;
    }

    // The day a keeper takes its mate, once both are of age and a drawn while after — never when its draw finds it
    // none
    private double resolveUnionDay(NpcLineageStruct keeper, RaceData raceData, int daysPerYear) {

        long identity = keeper.getIdentity();

        if (npcLifeBranch.draw(identity, EngineSetting.NPC_HOUSEHOLD_MATE_SALT)
                >= EngineSetting.NPC_HOUSEHOLD_MATE_CHANCE)
            return Double.POSITIVE_INFINITY;

        double adultDays = raceData.getAdultYears() * daysPerYear;
        double ofAge = Math.max(keeper.getBirthDay(), resolveMateBirthDay(keeper, daysPerYear)) + adultDays;

        return ofAge + npcLifeBranch.draw(identity, EngineSetting.NPC_HOUSEHOLD_UNION_SALT)
                * EngineSetting.NPC_HOUSEHOLD_UNION_SPAN_YEARS * daysPerYear;
    }

    // The day a keeper's mate was born, near the keeper's own either way
    private double resolveMateBirthDay(NpcLineageStruct keeper, int daysPerYear) {
        float gap = npcLifeBranch.draw(keeper.getIdentity(), EngineSetting.NPC_HOUSEHOLD_AGE_GAP_SALT) * 2f - 1f;

        return keeper.getBirthDay() + gap * EngineSetting.NPC_HOUSEHOLD_AGE_GAP_YEARS * daysPerYear;
    }

    // How many children a keeper wants, drawn by the weight of each count
    private int drawChildCount(NpcLineageStruct keeper) {

        float[] weights = EngineSetting.NPC_HOUSEHOLD_CHILD_WEIGHTS;
        float total = 0f;

        for (int i = 0; i < weights.length; i++)
            total += weights[i];

        float roll = npcLifeBranch.draw(keeper.getIdentity(), EngineSetting.NPC_HOUSEHOLD_CHILDREN_SALT) * total;

        for (int i = 0; i < weights.length; i++) {

            roll -= weights[i];

            if (roll < 0f)
                return i;
        }

        return weights.length - 1;
    }
}
