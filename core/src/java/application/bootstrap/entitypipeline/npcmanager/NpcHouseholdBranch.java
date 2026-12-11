package application.bootstrap.entitypipeline.npcmanager;

import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.entitypipeline.living.LivingHandle;
import application.bootstrap.entitypipeline.livingmanager.LivingManager;
import application.bootstrap.entitypipeline.npc.NpcHandle;
import application.bootstrap.entitypipeline.npc.NpcHomeLineStruct;
import application.bootstrap.entitypipeline.npc.NpcHouseholdRole;
import application.bootstrap.entitypipeline.npc.NpcHouseholdStruct;
import application.bootstrap.entitypipeline.npc.NpcLineageStruct;
import application.bootstrap.entitypipeline.npc.NpcPlaceKind;
import application.bootstrap.entitypipeline.npc.NpcPlaceTableStruct;
import application.bootstrap.entitypipeline.npc.NpcStayStruct;
import application.bootstrap.entitypipeline.race.RaceData;
import application.bootstrap.progressionpipeline.util.IdentityUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntArrayList;

class NpcHouseholdBranch extends BranchPackage {

    /*
     * Who lives at each place on any day, for NpcManager, derived from the
     * place's identity, the world's seed and the calendar through
     * NpcLifeBranch's draws and never saved, so a place holds the same people
     * on every visit, at any day asked about, however long it went unvisited.
     * A home's line is walked once from the world's start and kept, a
     * generation at a time as later days are asked about. Its first keeper
     * is of age somewhere within its life as the world starts. Each keeper
     * takes a mate by a draw, born near its own age and joining it on a
     * drawn day once both are of age, unless the keeper dies first; the two
     * have as many children as their draw gives, each some years after the
     * last, while both live and neither is past its bearing years. A child
     * leaves home on a drawn day once grown, save the heir: the first child,
     * counting round from a drawn one, who outlives both parents, and who
     * keeps the home from the day it takes a mate, or its last parent's death
     * if that comes first, its parents living out their days there as elders
     * and its unmarried brothers and sisters as kin until they leave. A line
     * that ends with no heir leaves the home standing empty a drawn while, or
     * none, before a newcomer of age takes it. A newcomer and every mate come
     * from elsewhere: their backstory, read only when asked, is a home within
     * reach drawn by their identity whose keeping couple was alive and
     * bearing when they were born, the two of them their parents, or a land
     * further off when no home within reach fits. One who left the home it
     * was born in lives where NpcStayBranch's walk of its stays takes it, and
     * gatherPlace() finds everyone at a place on a day: its own line's
     * members at home, and every one who left a home within reach whose stay
     * that day is there — lodging in a home, a guest of an inn's rooms,
     * sleeping rough at a commons, squatting in a home standing empty — no
     * more than the place takes.
     */

    // Internal
    private ClockManager clockManager;
    private LivingManager livingManager;
    private NpcManager npcManager;
    private NpcLifeBranch npcLifeBranch;
    private NpcPlaceBranch npcPlaceBranch;
    private NpcStayBranch npcStayBranch;
    private NpcPossessionBranch npcPossessionBranch;

    // Lines — every home walked so far, by place, and the places found within reach of each, by place
    private Int2ObjectOpenHashMap<NpcHomeLineStruct> place2Line;
    private Int2ObjectOpenHashMap<IntArrayList> place2Near;
    private WorldHandle worldHandle;

    // Household
    private NpcHouseholdStruct household;

    // Base \\

    @Override
    protected void create() {

        // Lines
        this.place2Line = new Int2ObjectOpenHashMap<>();
        this.place2Near = new Int2ObjectOpenHashMap<>();

        // Household
        this.household = new NpcHouseholdStruct();
    }

    @Override
    protected void get() {

        // Internal
        this.clockManager = get(ClockManager.class);
        this.livingManager = get(LivingManager.class);
        this.npcManager = get(NpcManager.class);
        this.npcLifeBranch = get(NpcLifeBranch.class);
        this.npcPlaceBranch = get(NpcPlaceBranch.class);
        this.npcStayBranch = get(NpcStayBranch.class);
        this.npcPossessionBranch = get(NpcPossessionBranch.class);
    }

    // Lines \\

    // Ready to walk the places of a world, every line let go when the world or how its settlements are planned
    // changed since
    void prepare(WorldHandle worldHandle) {

        this.worldHandle = worldHandle;
        npcLifeBranch.prepare(worldHandle);

        if (npcPlaceBranch.prepare(worldHandle))
            forget();
    }

    // Every line, nearness, stay and ledger walked let go, as a fall no line held changes every one after it
    void forget() {
        place2Line.clear();
        place2Near.clear();
        npcStayBranch.forget();
        npcPossessionBranch.forget();
    }

    // A home's line walked at least as far as a day
    NpcHomeLineStruct resolveLine(int place, double day) {

        NpcHomeLineStruct line = place2Line.get(place);

        if (line == null) {
            line = found(place);
            place2Line.put(place, line);
        }

        while (!line.isEnded() && line.getWalkedThrough() <= day)
            walkNext(place, line);

        return line;
    }

    // The places a plan stands within reach of a place, ordered by identity, found once
    IntArrayList resolveNear(int place) {

        IntArrayList near = place2Near.get(place);

        if (near != null)
            return near;

        NpcPlaceTableStruct places = npcPlaceBranch.getPlaces();
        near = new IntArrayList();

        npcPlaceBranch.collect(
                worldHandle,
                places.getAnchorX(place) + EngineSetting.BLOCK_CENTER_OFFSET,
                places.getAnchorZ(place) + EngineSetting.BLOCK_CENTER_OFFSET,
                EngineSetting.NPC_PLACE_REACH_BLOCKS,
                near);
        place2Near.put(place, near);

        return near;
    }

    // Walk \\

    // The home's first keeper, of age somewhere within its life as the world starts, there as long as it lives
    private NpcHomeLineStruct found(int place) {

        NpcHomeLineStruct line = new NpcHomeLineStruct();
        NpcHandle npcHandle = resolveNpc(place);
        RaceData raceData = npcManager.resolveRaceData(npcHandle);
        int daysPerYear = clockManager.getDaysPerYear();
        long identity = IdentityUtility.fromMember(
                resolveHomeIdentity(place), 0, EngineSetting.NPC_HOUSEHOLD_FAMILY_KEEPER_SLOT);
        float adultYears = raceData.getAdultYears();
        float lifespanYears = npcLifeBranch.drawLifespan(identity, raceData);
        float ageYears = adultYears
                + npcLifeBranch.draw(identity, EngineSetting.NPC_AGE_SALT) * (lifespanYears - adultYears);
        double birthDay = clockManager.getStartCalendarDay() - ageYears * daysPerYear;
        int keeper = line.addMember();

        npcLifeBranch.describe(
                line.getMember(keeper), identity, 0, birthDay, birthDay + lifespanYears * daysPerYear, null, null,
                npcHandle, raceData);
        walkGeneration(place, line, keeper, npcHandle, raceData, daysPerYear);

        return line;
    }

    // The next generation: the heir keeping the home, or a newcomer of age taking it once it has stood empty
    private void walkNext(int place, NpcHomeLineStruct line) {

        int last = line.getGenerationCount() - 1;
        int generation = last + 1;

        if (generation >= EngineSetting.NPC_GENERATION_MAX) {
            line.end();
            return;
        }

        NpcHandle npcHandle = resolveNpc(place);
        RaceData raceData = npcManager.resolveRaceData(npcHandle);
        int daysPerYear = clockManager.getDaysPerYear();
        int keeper = line.hasHeir(last)
                ? line.getHeir(last)
                : arrive(place, line, generation, line.getNextArriveDay(last), npcHandle, raceData, daysPerYear);

        walkGeneration(place, line, keeper, npcHandle, raceData, daysPerYear);
    }

    // A newcomer of age takes the home on the day it stops standing empty, from elsewhere
    private int arrive(
            int place,
            NpcHomeLineStruct line,
            int generation,
            double arriveDay,
            NpcHandle npcHandle,
            RaceData raceData,
            int daysPerYear) {

        NpcLineageStruct lastKeeper = line.getMember(line.getKeeper(generation - 1));
        long identity = IdentityUtility.fromMember(
                resolveHomeIdentity(place), generation, EngineSetting.NPC_HOUSEHOLD_FAMILY_KEEPER_SLOT);
        double birthDay = npcLifeBranch.drawNewcomerBirthDay(identity, arriveDay, raceData, daysPerYear);
        int keeper = line.addMember();
        NpcLineageStruct newcomer = line.getMember(keeper);

        npcLifeBranch.describe(
                newcomer,
                identity,
                lastKeeper.getGeneration() + 1,
                birthDay,
                npcLifeBranch.resolveDeathDay(identity, birthDay, arriveDay, raceData, daysPerYear),
                null,
                null,
                npcHandle,
                raceData);
        newcomer.dwell(arriveDay, Double.POSITIVE_INFINITY);
        newcomer.comeFromElsewhere();

        return keeper;
    }

    // A keeper's whole generation: its mate, their children and the heir among them, and the days the home passes
    // on, the couple's line ends and the next keeper comes
    private void walkGeneration(
            int place,
            NpcHomeLineStruct line,
            int keeper,
            NpcHandle npcHandle,
            RaceData raceData,
            int daysPerYear) {

        int generation = line.getGenerationCount();
        int mate = wed(place, line, keeper, generation, npcHandle, raceData, daysPerYear);
        int childStart = line.getMemberCount();
        int childCount = bear(place, line, keeper, mate, generation, npcHandle, raceData, daysPerYear);
        double lineEnd = resolveLineEnd(line, keeper, mate);
        int heir = chooseHeir(line, keeper, childStart, childCount, lineEnd);
        double handedOn = heir == EngineSetting.INDEX_NOT_FOUND
                ? lineEnd
                : Math.min(lineEnd, resolveUnionDay(line.getMember(heir), raceData, daysPerYear));
        double nextArrive = heir == EngineSetting.INDEX_NOT_FOUND
                ? lineEnd + drawVacancyDays(place, generation, daysPerYear)
                : handedOn;

        line.addGeneration(keeper, mate, childStart, childCount, heir, handedOn, lineEnd, nextArrive);
    }

    // The keeper takes a mate by a draw, born near its age, joining it on a drawn day once both are of age, from
    // elsewhere — INDEX_NOT_FOUND when the draw falls short or the keeper dies first
    private int wed(
            int place,
            NpcHomeLineStruct line,
            int keeperIndex,
            int generation,
            NpcHandle npcHandle,
            RaceData raceData,
            int daysPerYear) {

        NpcLineageStruct keeper = line.getMember(keeperIndex);
        double unionDay = resolveUnionDay(keeper, raceData, daysPerYear);

        keeper.setMateIdentity(EngineSetting.IDENTITY_NONE);

        if (unionDay >= keeper.getDeathDay())
            return EngineSetting.INDEX_NOT_FOUND;

        long identity = IdentityUtility.fromMember(
                resolveHomeIdentity(place), generation, EngineSetting.NPC_HOUSEHOLD_FAMILY_MATE_SLOT);
        double birthDay = resolveMateBirthDay(keeper, daysPerYear);
        int mateIndex = line.addMember();
        NpcLineageStruct mate = line.getMember(mateIndex);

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
        mate.comeFromElsewhere();
        keeper.setMateIdentity(identity);

        return mateIndex;
    }

    // The couple's children, as many as their draw gives, each born some years after the last while both live and
    // neither is past its bearing years, leaving home on a drawn day once grown — returned by count
    private int bear(
            int place,
            NpcHomeLineStruct line,
            int keeperIndex,
            int mateIndex,
            int generation,
            NpcHandle npcHandle,
            RaceData raceData,
            int daysPerYear) {

        if (mateIndex == EngineSetting.INDEX_NOT_FOUND)
            return 0;

        NpcLineageStruct keeper = line.getMember(keeperIndex);
        NpcLineageStruct mate = line.getMember(mateIndex);
        float adultYears = raceData.getAdultYears();
        double unionDay = resolveUnionDay(keeper, raceData, daysPerYear);
        double bearingYears = (adultYears + EngineSetting.NPC_HOUSEHOLD_BEARING_YEARS) * daysPerYear;
        double lastDay = Math.min(
                Math.min(keeper.getDeathDay(), mate.getDeathDay()),
                Math.min(keeper.getBirthDay(), mate.getBirthDay()) + bearingYears);
        int wanted = drawChildCount(keeper);
        double birthDay = unionDay + EngineSetting.NPC_HOUSEHOLD_FIRST_CHILD_YEARS * daysPerYear;
        int count = 0;

        for (int i = 0; i < wanted; i++) {

            long identity = IdentityUtility.fromMember(
                    resolveHomeIdentity(place), generation, EngineSetting.NPC_HOUSEHOLD_FAMILY_CHILD_SLOT + i);

            birthDay += npcLifeBranch.draw(identity, EngineSetting.NPC_HOUSEHOLD_BIRTH_SALT)
                    * EngineSetting.NPC_HOUSEHOLD_CHILD_SPACING_YEARS * daysPerYear;

            if (birthDay >= lastDay)
                return count;

            NpcLineageStruct child = line.getMember(line.addMember());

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

            count++;
            birthDay += EngineSetting.NPC_HOUSEHOLD_CHILD_SPACING_YEARS * daysPerYear;
        }

        return count;
    }

    // The first child, counting round from a drawn one, who outlives both its parents, kept home for good — none
    // when no child does
    private int chooseHeir(NpcHomeLineStruct line, int keeperIndex, int childStart, int childCount, double lineEnd) {

        if (childCount == 0)
            return EngineSetting.INDEX_NOT_FOUND;

        NpcLineageStruct keeper = line.getMember(keeperIndex);
        int first = Math.min(
                childCount - 1,
                (int) (npcLifeBranch.draw(keeper.getIdentity(), EngineSetting.NPC_HOUSEHOLD_HEIR_SALT) * childCount));

        for (int i = 0; i < childCount; i++) {

            int index = childStart + (first + i) % childCount;
            NpcLineageStruct child = line.getMember(index);

            if (child.getDeathDay() <= lineEnd)
                continue;

            child.dwell(child.getArriveDay(), Double.POSITIVE_INFINITY);

            return index;
        }

        return EngineSetting.INDEX_NOT_FOUND;
    }

    // How long a home whose line ended with no heir stands empty, in days: none by a draw, else a drawn span of years
    private double drawVacancyDays(int place, int generation, int daysPerYear) {

        long identity = IdentityUtility.fromMember(
                resolveHomeIdentity(place), generation, EngineSetting.NPC_HOUSEHOLD_FAMILY_KEEPER_SLOT);

        if (npcLifeBranch.draw(identity, EngineSetting.NPC_HOME_VACANCY_SALT) >= EngineSetting.NPC_HOME_VACANCY_CHANCE)
            return 0.0;

        return (EngineSetting.NPC_HOME_VACANCY_MIN_YEARS
                + npcLifeBranch.draw(identity, EngineSetting.NPC_HOME_VACANCY_YEARS_SALT)
                        * (EngineSetting.NPC_HOME_VACANCY_MAX_YEARS - EngineSetting.NPC_HOME_VACANCY_MIN_YEARS))
                * daysPerYear;
    }

    // Vacancy \\

    // True while a home stands empty on a day, its line ended with no heir and no newcomer come yet
    boolean isVacant(int place, double day) {
        return resolveVacancyEnd(place, day) > day;
    }

    // The day a home standing empty on a day is taken again, the day itself when it is not standing empty
    double resolveVacancyEnd(int place, double day) {

        NpcHomeLineStruct line = resolveLine(place, day);

        for (int generation = 0; generation < line.getGenerationCount(); generation++)
            if (!line.hasHeir(generation)
                    && line.getLineEndDay(generation) <= day && day < line.getNextArriveDay(generation))
                return line.getNextArriveDay(generation);

        return day;
    }

    // Backstory \\

    // Where one who came from elsewhere was born and the two who bore it there, read once: the first home within
    // reach, counting round from a drawn one, whose keeping couple was alive, wed and bearing on its birthday
    void readBackstory(int place, NpcLineageStruct being) {

        if (being.isBackstoryRead())
            return;

        IntArrayList near = resolveNear(place);
        NpcPlaceTableStruct places = npcPlaceBranch.getPlaces();
        int count = near.size();
        int first = count == 0 ? 0 : Math.min(count - 1, (int) (npcLifeBranch.draw(
                being.getIdentity(), EngineSetting.NPC_BACKSTORY_SALT) * count));

        for (int i = 0; i < Math.min(count, EngineSetting.NPC_BACKSTORY_TRIES); i++) {

            int origin = near.getInt((first + i) % count);

            if (origin == place || places.getKind(origin) != NpcPlaceKind.HOME)
                continue;

            if (readParents(origin, being))
                return;
        }

        being.readBackstory(EngineSetting.IDENTITY_NONE, EngineSetting.IDENTITY_NONE, EngineSetting.IDENTITY_NONE);
    }

    // True, the backstory read, when the home's keeping couple was alive, wed and within bearing years on the being's
    // birthday
    private boolean readParents(int origin, NpcLineageStruct being) {

        double birthDay = being.getBirthDay();
        NpcHomeLineStruct line = resolveLine(origin, birthDay);
        RaceData raceData = npcManager.resolveRaceData(resolveNpc(origin));
        double adultDays = raceData.getAdultYears() * clockManager.getDaysPerYear();
        double bearingDays = (raceData.getAdultYears() + EngineSetting.NPC_HOUSEHOLD_BEARING_YEARS)
                * clockManager.getDaysPerYear();

        for (int generation = 0; generation < line.getGenerationCount(); generation++) {

            if (line.getMate(generation) == EngineSetting.INDEX_NOT_FOUND)
                continue;

            NpcLineageStruct keeper = line.getMember(line.getKeeper(generation));
            NpcLineageStruct mate = line.getMember(line.getMate(generation));

            if (birthDay < mate.getArriveDay() || birthDay >= line.getHandedOnDay(generation)
                    || birthDay >= keeper.getDeathDay() || birthDay >= mate.getDeathDay()
                    || birthDay < Math.max(keeper.getBirthDay(), mate.getBirthDay()) + adultDays
                    || birthDay >= Math.min(keeper.getBirthDay(), mate.getBirthDay()) + bearingDays)
                continue;

            being.readBackstory(resolveHomeIdentity(origin), mate.getIdentity(), keeper.getIdentity());

            return true;
        }

        return false;
    }

    // Gather \\

    // Everyone at a place on a day, read before the next gather: its own line's members at home, then everyone who
    // left a home within reach whose stay that day is there, no more than the place takes
    NpcHouseholdStruct gatherPlace(int place, double day) {

        household.clear();

        NpcPlaceTableStruct places = npcPlaceBranch.getPlaces();
        NpcPlaceKind kind = places.getKind(place);

        if (kind == NpcPlaceKind.HOME)
            gatherLine(place, resolveLine(place, day), day, household, true);

        IntArrayList near = resolveNear(place);

        for (int i = 0; i < near.size(); i++) {

            int origin = near.getInt(i);

            if (places.getKind(origin) == NpcPlaceKind.HOME)
                gatherStaying(origin, place, day, resolveCapacity(kind, places.getRooms(place)));
        }

        return household;
    }

    // Only the family of a home living in it on a day, walked at least as far as the day, into a household the
    // caller holds, every backstory left unread so asking never looks into another home
    void gatherFamily(int place, double day, NpcHouseholdStruct out) {
        out.clear();
        gatherLine(place, resolveLine(place, day), day, out, false);
    }

    // Every member of a line living in its home on a day, the keeping couple's place theirs until the home is handed
    // on and elders once it has been, the children's theirs until they leave, the heir's brothers and sisters kin
    // once the heir keeps it — each one's backstory read as it is taken in when asked to
    private void gatherLine(
            int place,
            NpcHomeLineStruct line,
            double day,
            NpcHouseholdStruct out,
            boolean reading) {

        for (int generation = 0; generation < line.getGenerationCount(); generation++) {

            if (generation > 0 && day < line.getNextArriveDay(generation - 1))
                return;

            boolean keeping = day < line.getHandedOnDay(generation);
            int heir = line.getHeir(generation);

            take(place, line.getMember(line.getKeeper(generation)), day,
                    keeping ? NpcHouseholdRole.HEAD : NpcHouseholdRole.ELDER, out, reading);

            if (line.getMate(generation) != EngineSetting.INDEX_NOT_FOUND)
                take(place, line.getMember(line.getMate(generation)), day,
                        keeping ? NpcHouseholdRole.MATE : NpcHouseholdRole.ELDER, out, reading);

            for (int i = 0; i < line.getChildCount(generation); i++) {

                int child = line.getChildStart(generation) + i;

                if (child != heir || keeping)
                    take(place, line.getMember(child), day,
                            keeping ? NpcHouseholdRole.CHILD : NpcHouseholdRole.KIN, out, reading);
            }
        }
    }

    private void take(
            int place,
            NpcLineageStruct lineage,
            double day,
            NpcHouseholdRole role,
            NpcHouseholdStruct out,
            boolean reading) {

        if (!lineage.isHomeOn(day))
            return;

        if (reading)
            readBackstory(place, lineage);

        out.add(lineage, role);
    }

    // Every one who left a home whose stay on a day is at a place, while the place has room
    private void gatherStaying(int origin, int place, double day, int capacity) {

        NpcHomeLineStruct line = resolveLine(origin, day);

        for (int i = 0; i < line.getMemberCount() && household.getCount() < capacity; i++) {

            NpcLineageStruct being = line.getMember(i);

            if (!isAway(being, day))
                continue;

            NpcStayStruct stays = npcStayBranch.resolveStays(origin, being, day);
            int stay = NpcStayBranch.findStay(stays, day);

            if (stay == EngineSetting.INDEX_NOT_FOUND || stays.getPlace(stay) != place)
                continue;

            LivingHandle living = livingManager.getLivingHandleFromLivingID(stays.getLivingID(stay));

            household.add(being, living.getPlace().getRole());
        }
    }

    // True when a being has left the home it was born in and still lives on a day
    static boolean isAway(NpcLineageStruct being, double day) {
        return being.getLeaveDay() <= day && day < being.getDeathDay();
    }

    // The most a place takes in: a home its household's most, an inn its rooms, a commons its most
    private static int resolveCapacity(NpcPlaceKind kind, int rooms) {
        return switch (kind) {
            case HOME -> EngineSetting.NPC_HOUSEHOLD_MAX;
            case INN -> rooms;
            case COMMONS -> EngineSetting.NPC_COMMONS_MAX;
            case SITE -> 0;
        };
    }

    // Utility \\

    private NpcHandle resolveNpc(int place) {
        return npcManager.getNpcHandleFromNpcID(npcPlaceBranch.getPlaces().getNpcID(place));
    }

    private long resolveHomeIdentity(int place) {
        return npcPlaceBranch.getPlaces().getIdentity(place);
    }

    // The day the last of a keeping couple dies
    private static double resolveLineEnd(NpcHomeLineStruct line, int keeper, int mate) {

        double lineEnd = line.getMember(keeper).getDeathDay();

        return mate != EngineSetting.INDEX_NOT_FOUND
                ? Math.max(lineEnd, line.getMember(mate).getDeathDay())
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
