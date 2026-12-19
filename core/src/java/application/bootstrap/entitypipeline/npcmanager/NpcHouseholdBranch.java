package application.bootstrap.entitypipeline.npcmanager;

import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.entitypipeline.living.LivingHandle;
import application.bootstrap.entitypipeline.livingmanager.LivingManager;
import application.bootstrap.entitypipeline.npc.NpcHandle;
import application.bootstrap.entitypipeline.npc.NpcHouseholdRole;
import application.bootstrap.entitypipeline.npc.NpcHouseholdStruct;
import application.bootstrap.entitypipeline.npc.NpcLineageStruct;
import application.bootstrap.entitypipeline.npc.NpcPlaceKind;
import application.bootstrap.entitypipeline.npc.NpcPlaceTableStruct;
import application.bootstrap.entitypipeline.npc.NpcStayStruct;
import application.bootstrap.entitypipeline.npc.NpcTenureStruct;
import application.bootstrap.entitypipeline.race.RaceData;
import application.bootstrap.progressionpipeline.util.IdentityUtility;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.longs.Long2ObjectLinkedOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class NpcHouseholdBranch extends BranchPackage {

    /*
     * Who lives at each place on any day, for NpcManager, worked out from the
     * place's identity, the world's seed and that day alone through
     * NpcLifeBranch's draws and never saved or walked from the world's start,
     * so a place holds the same people on every visit and a day centuries on
     * costs what tomorrow does. A home's history is cut into tenures, one
     * keeper to each, of age by a drawn span as it takes the home: the last
     * keeping couple's child when a draw says so and they had it in time and
     * while both lived, a newcomer from elsewhere otherwise, or no one by a
     * draw, the home then holding only those still living there from before.
     * Each keeper takes a mate by a draw, born near its own age and joining
     * it a drawn while after both are of age and the home is theirs; the two
     * have as many children as their draw gives, each some years after the
     * last while both live and neither is past bearing, and the heir among
     * them when the next tenure is an heir's. A child leaves home on a drawn
     * day once grown, save the heir, who keeps the home from its tenure on;
     * keepers and mates live out their days there, elders once the home has
     * passed on, and children not yet gone stay on as kin. A newcomer and
     * every mate come from elsewhere: their backstory, read only when asked,
     * is a home within reach drawn by their identity whose keeping couple was
     * alive, wed and bearing on their birthday, the two of them their
     * parents. One who left the home it was born in lives where its stay that
     * day takes it (NpcStayBranch), and gatherPlace() finds everyone at a
     * place on a day: its own tenures' people at home, and every one who left
     * a home within reach whose stay that day is there — lodging in a home, a
     * guest of an inn's rooms, sleeping rough at a commons, squatting in a
     * home standing empty — no more than the place takes. Every tenure worked
     * out is kept in a bounded cache, its dates at once and its people's
     * lineages once asked for, so nothing grows with the world's age.
     */

    // Internal
    private ClockManager clockManager;
    private LivingManager livingManager;
    private NpcManager npcManager;
    private NpcLifeBranch npcLifeBranch;
    private NpcPlaceBranch npcPlaceBranch;
    private NpcStayBranch npcStayBranch;
    private NpcPossessionBranch npcPossessionBranch;

    // Tenures — every one worked out, by home and index, the least recently asked for let go once full, its struct
    // taken up again
    private Long2ObjectLinkedOpenHashMap<NpcTenureStruct> key2Tenure;
    private ObjectArrayList<NpcTenureStruct> tenurePool;

    // Nearness — the places found within reach of each place, and the kinds among them, by place
    private Int2ObjectOpenHashMap<IntArrayList> place2Near;
    private Int2IntOpenHashMap place2NearKinds;
    private WorldHandle worldHandle;

    // Household
    private NpcHouseholdStruct household;

    // Scratch — the couple of the tenure before one asked about, and the stay a being is found on
    private NpcTenureStruct coupleScratch;
    private NpcStayStruct stayScratch;

    // Base \\

    @Override
    protected void create() {

        // Tenures
        this.key2Tenure = new Long2ObjectLinkedOpenHashMap<>();
        this.tenurePool = new ObjectArrayList<>();

        // Nearness
        this.place2Near = new Int2ObjectOpenHashMap<>();
        this.place2NearKinds = new Int2IntOpenHashMap();

        // Household
        this.household = new NpcHouseholdStruct();

        // Scratch
        this.coupleScratch = new NpcTenureStruct();
        this.stayScratch = new NpcStayStruct();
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

    // Tenures \\

    // Ready to work out the places of a world, every tenure let go when the world or how its settlements are planned
    // changed since
    void prepare(WorldHandle worldHandle) {

        this.worldHandle = worldHandle;
        npcLifeBranch.prepare(worldHandle);

        if (npcPlaceBranch.prepare(worldHandle))
            forget();
    }

    // Every tenure, nearness and ledger worked out let go, as a fall changes every tenure it touches
    void forget() {

        for (NpcTenureStruct tenure : key2Tenure.values())
            tenurePool.add(tenure);

        key2Tenure.clear();
        place2Near.clear();
        place2NearKinds.clear();
        npcPossessionBranch.forget();
    }

    // The index of the tenure of a home a day falls in
    int resolveTenureIndex(int place, double day) {
        return npcLifeBranch.resolveTenure(
                resolveHomeIdentity(place),
                day,
                npcLifeBranch.resolveTenureDays(resolveRace(place), resolveDaysPerYear()));
    }

    // How many tenures before a day's the people of a home may still be living there
    int resolveLookback(int place) {
        return npcLifeBranch.resolveLookback(resolveRace(place));
    }

    // A home's tenure of an index, its dates worked out
    NpcTenureStruct resolveTenure(int place, int index) {

        long homeIdentity = resolveHomeIdentity(place);
        long key = IdentityUtility.fromMember(homeIdentity, index, EngineSetting.NPC_HOUSEHOLD_FAMILY_KEEPER_SLOT);
        NpcTenureStruct tenure = key2Tenure.getAndMoveToLast(key);

        if (tenure != null && tenure.holds(homeIdentity, index))
            return tenure;

        if (tenure == null) {
            tenure = acquireTenure();
            key2Tenure.putAndMoveToLast(key, tenure);
        }

        sketch(place, index, tenure);

        return tenure;
    }

    // A home's tenure of an index, everyone it brings described
    NpcTenureStruct resolveDescribedTenure(int place, int index) {

        NpcTenureStruct tenure = resolveTenure(place, index);

        if (!tenure.isDescribed())
            describe(place, tenure);

        return tenure;
    }

    // A struct for one more tenure: one let go before, else the least recently asked for once the cache is full, else
    // a new one
    private NpcTenureStruct acquireTenure() {

        if (!tenurePool.isEmpty())
            return tenurePool.pop();

        if (key2Tenure.size() >= EngineSetting.NPC_TENURE_CACHE_MAX)
            return key2Tenure.removeFirst();

        return new NpcTenureStruct();
    }

    // Nearness \\

    // The places a plan stands within reach of a place, ordered by identity, found once
    IntArrayList resolveNear(int place) {

        IntArrayList near = place2Near.get(place);

        if (near != null)
            return near;

        NpcPlaceTableStruct places = npcPlaceBranch.getPlaces();
        int kinds = 0;

        near = new IntArrayList();
        npcPlaceBranch.collect(
                worldHandle,
                places.getAnchorX(place) + WorldSetting.BLOCK_CENTER_OFFSET,
                places.getAnchorZ(place) + WorldSetting.BLOCK_CENTER_OFFSET,
                EngineSetting.NPC_PLACE_REACH_BLOCKS,
                near);

        for (int i = 0; i < near.size(); i++)
            if (near.getInt(i) != place)
                kinds |= 1 << places.getKind(near.getInt(i)).ordinal();

        place2Near.put(place, near);
        place2NearKinds.put(place, kinds);

        return near;
    }

    // True when some place within reach of a place, other than itself, is of a kind
    boolean isNear(int place, NpcPlaceKind kind) {
        resolveNear(place);
        return (place2NearKinds.get(place) & (1 << kind.ordinal())) != 0;
    }

    // Sketch \\

    // A tenure's dates: its days, whether it stands empty or passes to an heir, its keeper, its mate, their children
    // and the heir among them when the next tenure is an heir's
    private void sketch(int place, int index, NpcTenureStruct tenure) {

        long homeIdentity = resolveHomeIdentity(place);
        RaceData raceData = resolveRace(place);
        int daysPerYear = resolveDaysPerYear();
        double spanDays = npcLifeBranch.resolveTenureDays(raceData, daysPerYear);
        double start = npcLifeBranch.resolveTenureStart(homeIdentity, index, spanDays);
        double end = npcLifeBranch.resolveTenureStart(homeIdentity, index + 1, spanDays);

        sketchCouple(homeIdentity, index - 1, raceData, daysPerYear, spanDays, coupleScratch);

        boolean heirHeld = isHeirHeld(homeIdentity, index, coupleScratch, raceData, daysPerYear, spanDays);
        boolean vacant = isVacantTenure(homeIdentity, index);

        tenure.begin(homeIdentity, index, start, end, heirHeld, vacant);

        if (vacant)
            return;

        keepCouple(homeIdentity, index, raceData, daysPerYear, start, tenure);
        bear(homeIdentity, index, raceData, daysPerYear, tenure);

        if (!isHeirHeld(homeIdentity, index + 1, tenure, raceData, daysPerYear, spanDays))
            return;

        long heirIdentity = resolveKeeperIdentity(homeIdentity, index + 1);
        double heirBirthDay = npcLifeBranch.drawKeeperBirthDay(heirIdentity, end, raceData, daysPerYear);

        tenure.setHeir(tenure.addChild(
                heirIdentity,
                heirBirthDay,
                npcLifeBranch.resolveLifeEnd(heirIdentity, heirBirthDay, end, raceData, daysPerYear),
                end));
    }

    // Only a tenure's keeping couple, and whether it stands empty, into a struct
    private void sketchCouple(
            long homeIdentity,
            int index,
            RaceData raceData,
            int daysPerYear,
            double spanDays,
            NpcTenureStruct out) {

        double start = npcLifeBranch.resolveTenureStart(homeIdentity, index, spanDays);
        boolean vacant = isVacantTenure(homeIdentity, index);

        out.begin(homeIdentity, index, start, npcLifeBranch.resolveTenureStart(homeIdentity, index + 1, spanDays),
                false, vacant);

        if (!vacant)
            keepCouple(homeIdentity, index, raceData, daysPerYear, start, out);
    }

    // A tenure's keeper, of age by a drawn span as its tenure starts, and its mate when its draw gives one: born near
    // the keeper's age, joining it a drawn while after both are of age and the home is theirs, both alive then
    private void keepCouple(
            long homeIdentity,
            int index,
            RaceData raceData,
            int daysPerYear,
            double start,
            NpcTenureStruct out) {

        long keeperIdentity = resolveKeeperIdentity(homeIdentity, index);
        double keeperBirthDay = npcLifeBranch.drawKeeperBirthDay(keeperIdentity, start, raceData, daysPerYear);
        double keeperDeathDay = npcLifeBranch.resolveLifeEnd(
                keeperIdentity, keeperBirthDay, start, raceData, daysPerYear);

        out.keep(keeperIdentity, keeperBirthDay, keeperDeathDay);

        if (npcLifeBranch.draw(keeperIdentity, EngineSetting.NPC_HOUSEHOLD_MATE_SALT)
                >= EngineSetting.NPC_HOUSEHOLD_MATE_CHANCE)
            return;

        long mateIdentity = IdentityUtility.fromMember(
                homeIdentity, index, EngineSetting.NPC_HOUSEHOLD_FAMILY_MATE_SLOT);
        float gap = npcLifeBranch.draw(keeperIdentity, EngineSetting.NPC_HOUSEHOLD_AGE_GAP_SALT) * 2f - 1f;
        double mateBirthDay = keeperBirthDay + gap * EngineSetting.NPC_HOUSEHOLD_AGE_GAP_YEARS * daysPerYear;
        double ofAge = Math.max(keeperBirthDay, mateBirthDay) + raceData.getAdultYears() * daysPerYear;
        double unionDay = Math.max(start, ofAge) + npcLifeBranch.draw(
                keeperIdentity, EngineSetting.NPC_HOUSEHOLD_UNION_SALT)
                * EngineSetting.NPC_HOUSEHOLD_UNION_SPAN_YEARS * daysPerYear;
        double mateDeathDay = npcLifeBranch.resolveLifeEnd(
                mateIdentity, mateBirthDay, unionDay, raceData, daysPerYear);

        if (unionDay < keeperDeathDay && unionDay < mateDeathDay)
            out.wed(mateIdentity, mateBirthDay, mateDeathDay, unionDay);
    }

    // The couple's children, as many as their draw gives, each born some years after the last while both live and
    // neither is past its bearing years, leaving home on a drawn day once grown
    private void bear(long homeIdentity, int index, RaceData raceData, int daysPerYear, NpcTenureStruct tenure) {

        if (!tenure.isWed())
            return;

        float adultYears = raceData.getAdultYears();
        double lastDay = resolveBearingEnd(tenure, raceData, daysPerYear);
        int wanted = drawChildCount(tenure.getKeeperIdentity());
        double birthDay = tenure.getUnionDay() + EngineSetting.NPC_HOUSEHOLD_FIRST_CHILD_YEARS * daysPerYear;

        for (int i = 0; i < wanted; i++) {

            long identity = IdentityUtility.fromMember(
                    homeIdentity, index, EngineSetting.NPC_HOUSEHOLD_FAMILY_CHILD_SLOT + i);

            birthDay += npcLifeBranch.draw(identity, EngineSetting.NPC_HOUSEHOLD_BIRTH_SALT)
                    * EngineSetting.NPC_HOUSEHOLD_CHILD_SPACING_YEARS * daysPerYear;

            if (birthDay >= lastDay)
                return;

            tenure.addChild(
                    identity,
                    birthDay,
                    npcLifeBranch.resolveLifeEnd(identity, birthDay, birthDay, raceData, daysPerYear),
                    birthDay + (adultYears + npcLifeBranch.draw(identity, EngineSetting.NPC_HOUSEHOLD_LEAVE_SALT)
                            * EngineSetting.NPC_HOUSEHOLD_LEAVE_SPAN_YEARS) * daysPerYear);

            birthDay += EngineSetting.NPC_HOUSEHOLD_CHILD_SPACING_YEARS * daysPerYear;
        }
    }

    // True when no one takes a home for a tenure, by a draw
    private boolean isVacantTenure(long homeIdentity, int index) {
        return npcLifeBranch.draw(resolveKeeperIdentity(homeIdentity, index), EngineSetting.NPC_HOME_VACANCY_SALT)
                < EngineSetting.NPC_HOME_VACANCY_CHANCE;
    }

    // True when a tenure passes to the child of the couple keeping the one before it: by a draw, neither tenure
    // standing empty, and that child born once they were wed, before either died or was past bearing, and alive to
    // take the home
    private boolean isHeirHeld(
            long homeIdentity,
            int index,
            NpcTenureStruct before,
            RaceData raceData,
            int daysPerYear,
            double spanDays) {

        long identity = resolveKeeperIdentity(homeIdentity, index);

        if (before.isVacant() || !before.isWed() || isVacantTenure(homeIdentity, index)
                || npcLifeBranch.draw(identity, EngineSetting.NPC_HOUSEHOLD_HEIR_SALT)
                        >= EngineSetting.NPC_HOUSEHOLD_HEIR_CHANCE)
            return false;

        double start = npcLifeBranch.resolveTenureStart(homeIdentity, index, spanDays);
        double birthDay = npcLifeBranch.drawKeeperBirthDay(identity, start, raceData, daysPerYear);

        return birthDay >= before.getUnionDay() + EngineSetting.NPC_HOUSEHOLD_FIRST_CHILD_YEARS * daysPerYear
                && birthDay < resolveBearingEnd(before, raceData, daysPerYear)
                && npcLifeBranch.resolveLifeEnd(identity, birthDay, start, raceData, daysPerYear) > start;
    }

    // Describe \\

    // Everyone a tenure brings described: its keeper taking after the couple before it when it is their heir and
    // within the tenures a family's looks pass down through, its mate from elsewhere, and their children after them
    private void describe(int place, NpcTenureStruct tenure) {

        NpcHandle npcHandle = resolveNpc(place);
        RaceData raceData = resolveRace(place);
        int index = tenure.getIndex();
        boolean inherits = tenure.isHeirHeld()
                && Math.floorMod(index, EngineSetting.NPC_INHERIT_ERA_TENURES) != 0;
        NpcTenureStruct before = tenure.isHeirHeld()
                ? inherits ? resolveDescribedTenure(place, index - 1) : resolveTenure(place, index - 1)
                : null;
        NpcLineageStruct keeper = tenure.getKeeper();
        NpcLineageStruct mate = tenure.getMate();

        npcLifeBranch.describe(
                keeper,
                tenure.getKeeperIdentity(),
                index,
                tenure.getKeeperBirthDay(),
                tenure.getKeeperDeathDay(),
                before != null ? before.getMateIdentity() : EngineSetting.IDENTITY_NONE,
                before != null ? before.getKeeperIdentity() : EngineSetting.IDENTITY_NONE,
                inherits ? before.getMate() : null,
                inherits ? before.getKeeper() : null,
                npcHandle,
                raceData);
        keeper.dwell(before != null ? tenure.getKeeperBirthDay() : tenure.getStart(), Double.POSITIVE_INFINITY);

        if (before == null)
            keeper.comeFromElsewhere();

        if (tenure.isWed()) {

            npcLifeBranch.describe(
                    mate,
                    tenure.getMateIdentity(),
                    index,
                    tenure.getMateBirthDay(),
                    tenure.getMateDeathDay(),
                    EngineSetting.IDENTITY_NONE,
                    EngineSetting.IDENTITY_NONE,
                    null,
                    null,
                    npcHandle,
                    raceData);

            if (raceData.getGenderCount() > 1)
                mate.setGenderIndex((keeper.getGenderIndex() + 1) % raceData.getGenderCount());

            mate.setMateIdentity(keeper.getIdentity());
            mate.dwell(tenure.getUnionDay(), Double.POSITIVE_INFINITY);
            mate.comeFromElsewhere();
            keeper.setMateIdentity(mate.getIdentity());
        }

        boolean childrenInherit = Math.floorMod(index + 1, EngineSetting.NPC_INHERIT_ERA_TENURES) != 0;

        for (int i = 0; i < tenure.getChildCount(); i++) {

            NpcLineageStruct child = tenure.getChild(i);

            npcLifeBranch.describe(
                    child,
                    tenure.getChildIdentity(i),
                    index + 1,
                    tenure.getChildBirthDay(i),
                    tenure.getChildDeathDay(i),
                    tenure.getMateIdentity(),
                    tenure.getKeeperIdentity(),
                    childrenInherit ? mate : null,
                    childrenInherit ? keeper : null,
                    npcHandle,
                    raceData);
            child.dwell(tenure.getChildBirthDay(i), tenure.getChildLeaveDay(i));
        }

        tenure.setDescribed(true);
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

    // True, the backstory read, when the couple of the home's tenure on the being's birthday, or of the one before,
    // was alive, wed and within bearing years then
    private boolean readParents(int origin, NpcLineageStruct being) {

        double birthDay = being.getBirthDay();
        RaceData raceData = resolveRace(origin);
        int daysPerYear = resolveDaysPerYear();
        int index = resolveTenureIndex(origin, birthDay);

        for (int tenureIndex = index; tenureIndex >= index - 1; tenureIndex--) {

            NpcTenureStruct tenure = resolveTenure(origin, tenureIndex);

            if (tenure.isVacant() || !tenure.isWed() || birthDay < tenure.getUnionDay()
                    || birthDay >= tenure.getKeeperDeathDay() || birthDay >= tenure.getMateDeathDay()
                    || birthDay >= resolveBearingEnd(tenure, raceData, daysPerYear))
                continue;

            being.readBackstory(resolveHomeIdentity(origin), tenure.getMateIdentity(), tenure.getKeeperIdentity());

            return true;
        }

        return false;
    }

    // Gather \\

    // Everyone at a place on a day, read before the next gather: its own tenures' people at home, then everyone who
    // left a home within reach whose stay that day is there, no more than the place takes
    NpcHouseholdStruct gatherPlace(int place, double day) {

        household.clear();

        NpcPlaceTableStruct places = npcPlaceBranch.getPlaces();
        NpcPlaceKind kind = places.getKind(place);

        if (kind == NpcPlaceKind.HOME)
            gatherHome(place, day, household, true);

        IntArrayList near = resolveNear(place);
        int capacity = resolveCapacity(kind, places.getRooms(place));

        for (int i = 0; i < near.size() && household.getCount() < capacity; i++) {

            int origin = near.getInt(i);

            if (places.getKind(origin) == NpcPlaceKind.HOME)
                gatherStaying(origin, place, day, capacity);
        }

        return household;
    }

    // Only the family of a home living in it on a day, into a household the caller holds, every backstory left unread
    // so asking never looks into another home
    void gatherFamily(int place, double day, NpcHouseholdStruct out) {
        out.clear();
        gatherHome(place, day, out, false);
    }

    // True while no one lives in a home on a day, by dates alone
    boolean isVacant(int place, double day) {

        int index = resolveTenureIndex(place, day);

        for (int tenureIndex = index - resolveLookback(place); tenureIndex <= index; tenureIndex++) {

            NpcTenureStruct tenure = resolveTenure(place, tenureIndex);

            if (tenure.isVacant())
                continue;

            if (tenure.getStart() <= day && day < tenure.getKeeperDeathDay())
                return false;

            if (tenure.isWed() && tenure.getUnionDay() <= day && day < tenure.getMateDeathDay())
                return false;

            for (int i = 0; i < tenure.getChildCount(); i++)
                if (isChildHome(tenure, i, day))
                    return false;
        }

        return true;
    }

    // Everyone of a home's tenures living in it on a day: each keeper from its tenure's start and each mate from
    // its union, until they die, the head and its mate in the tenure the day falls in and elders after it; each child
    // from its birth until it leaves, a child of the couple keeping the home and kin of those before them — each
    // one's backstory read as it is taken in when asked to
    private void gatherHome(int place, double day, NpcHouseholdStruct out, boolean reading) {

        int index = resolveTenureIndex(place, day);

        for (int tenureIndex = index - resolveLookback(place); tenureIndex <= index; tenureIndex++) {

            NpcTenureStruct tenure = resolveTenure(place, tenureIndex);

            if (tenure.isVacant())
                continue;

            boolean keeping = tenureIndex == index;

            if (tenure.getStart() <= day && day < tenure.getKeeperDeathDay())
                take(place, resolveDescribedTenure(place, tenureIndex).getKeeper(),
                        keeping ? NpcHouseholdRole.HEAD : NpcHouseholdRole.ELDER, out, reading);

            if (tenure.isWed() && tenure.getUnionDay() <= day && day < tenure.getMateDeathDay())
                take(place, resolveDescribedTenure(place, tenureIndex).getMate(),
                        keeping ? NpcHouseholdRole.MATE : NpcHouseholdRole.ELDER, out, reading);

            for (int i = 0; i < tenure.getChildCount(); i++)
                if (isChildHome(tenure, i, day))
                    take(place, resolveDescribedTenure(place, tenureIndex).getChild(i),
                            keeping ? NpcHouseholdRole.CHILD : NpcHouseholdRole.KIN, out, reading);
        }
    }

    private void take(
            int place,
            NpcLineageStruct lineage,
            NpcHouseholdRole role,
            NpcHouseholdStruct out,
            boolean reading) {

        if (reading)
            readBackstory(place, lineage);

        out.add(lineage, role);
    }

    // Every one who left a home whose stay on a day is at a place, while the place has room
    private void gatherStaying(int origin, int place, double day, int capacity) {

        int index = resolveTenureIndex(origin, day);

        for (int tenureIndex = index - resolveLookback(origin); tenureIndex <= index; tenureIndex++) {

            NpcTenureStruct tenure = resolveTenure(origin, tenureIndex);

            for (int i = 0; i < tenure.getChildCount() && household.getCount() < capacity; i++) {

                if (i == tenure.getHeir() || !isAway(tenure, i, day))
                    continue;

                NpcLineageStruct being = resolveDescribedTenure(origin, tenureIndex).getChild(i);

                npcStayBranch.resolveStay(origin, being, day, stayScratch);

                if (!stayScratch.isFound() || stayScratch.getPlace() != place)
                    continue;

                LivingHandle living = livingManager.getLivingHandleFromLivingID(stayScratch.getLivingID());

                household.add(being, living.getPlace().getRole());
            }
        }
    }

    // True while a tenure's child lives in the home on a day: born, not yet gone and alive
    private static boolean isChildHome(NpcTenureStruct tenure, int child, double day) {
        return tenure.getChildBirthDay(child) <= day && day < tenure.getChildLeaveDay(child)
                && day < tenure.getChildDeathDay(child);
    }

    // True when a tenure's child has left home and still lives on a day
    private static boolean isAway(NpcTenureStruct tenure, int child, double day) {
        return tenure.getChildLeaveDay(child) <= day && day < tenure.getChildDeathDay(child);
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

    private RaceData resolveRace(int place) {
        return npcManager.resolveRaceData(resolveNpc(place));
    }

    private int resolveDaysPerYear() {
        return clockManager.getDaysPerYear();
    }

    private long resolveHomeIdentity(int place) {
        return npcPlaceBranch.getPlaces().getIdentity(place);
    }

    private static long resolveKeeperIdentity(long homeIdentity, int index) {
        return IdentityUtility.fromMember(homeIdentity, index, EngineSetting.NPC_HOUSEHOLD_FAMILY_KEEPER_SLOT);
    }

    // The day a couple is past bearing: the first of them to die, or the younger past its bearing years
    private static double resolveBearingEnd(NpcTenureStruct tenure, RaceData raceData, int daysPerYear) {
        return Math.min(
                Math.min(tenure.getKeeperDeathDay(), tenure.getMateDeathDay()),
                Math.min(tenure.getKeeperBirthDay(), tenure.getMateBirthDay())
                        + (raceData.getAdultYears() + EngineSetting.NPC_HOUSEHOLD_BEARING_YEARS) * daysPerYear);
    }

    // How many children a keeper wants, drawn by the weight of each count
    private int drawChildCount(long keeperIdentity) {

        float[] weights = EngineSetting.NPC_HOUSEHOLD_CHILD_WEIGHTS;
        float total = 0f;

        for (int i = 0; i < weights.length; i++)
            total += weights[i];

        float roll = npcLifeBranch.draw(keeperIdentity, EngineSetting.NPC_HOUSEHOLD_CHILDREN_SALT) * total;

        for (int i = 0; i < weights.length; i++) {

            roll -= weights[i];

            if (roll < 0f)
                return i;
        }

        return weights.length - 1;
    }
}
