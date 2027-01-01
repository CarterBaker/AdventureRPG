package application.bootstrap.entitypipeline.npcmanager;

import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.entitypipeline.EntitySetting;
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
import application.bootstrap.progressionpipeline.ProgressionSetting;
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
     * identity of the place's line and that day alone through NpcLifeBranch's
     * draws and never saved or walked from the world's start, so a place holds
     * the same people on every visit and a day centuries on costs what
     * tomorrow does. A home's history is cut into tenures, one keeper to each,
     * of age by a drawn span as it takes the home: the last keeping couple's
     * child when a draw says so and they had it in time and while both lived,
     * a newcomer from elsewhere otherwise, or no one by a draw, the home then
     * holding only those still living there from before. Each keeper takes a
     * mate by a draw, born near its own age and joining it a drawn while after
     * both are of age and the home is theirs; the two have as many children as
     * their draw gives, each some years after the last while both live and
     * neither is past bearing, and the heir among them when the next tenure is
     * an heir's. A child leaves home on a drawn day once grown, save the heir,
     * who keeps the home from its tenure on; keepers and mates live out their
     * days there, elders once the home has passed on, and children not yet
     * gone stay on as kin. A newcomer and every mate come from elsewhere:
     * their backstory, read only when asked, is the first home within reach,
     * in an order drawn by their identity and each home's line, whose keeping
     * couple was alive, wed and bearing on their birthday, the two of them
     * their parents. One who left the home it was born in lives where its stay
     * that day takes it (NpcStayBranch), and gatherPlace() finds everyone at a
     * place on a day: its own tenures' people at home, and every one who left
     * a home within reach whose stay that day is there — lodging in a home, a
     * guest of an inn's rooms, sleeping rough at a commons, squatting in a
     * home standing empty — no more than the place takes, less whoever is away
     * on a trip and with whoever is visiting (NpcTripBranch). Every tenure
     * worked out is kept in a bounded cache, its dates at once and its people's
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
    private NpcSpotBranch npcSpotBranch;
    private NpcTripBranch npcTripBranch;
    private NpcMendBranch npcMendBranch;

    // Tenures
    private Long2ObjectLinkedOpenHashMap<NpcTenureStruct> key2Tenure;
    private ObjectArrayList<NpcTenureStruct> tenurePool;

    // Nearness
    private Int2ObjectOpenHashMap<IntArrayList> place2Near;
    private Int2IntOpenHashMap place2NearKinds;
    private WorldHandle worldHandle;

    // Household
    private NpcHouseholdStruct npcHouseholdStruct;

    // Scratch
    private NpcTenureStruct coupleScratchNpcTenureStruct;
    private NpcStayStruct npcStayStruct;

    // Internal \\

    @Override
    protected void create() {

        // Tenures
        this.key2Tenure = new Long2ObjectLinkedOpenHashMap<>();
        this.tenurePool = new ObjectArrayList<>();

        // Nearness
        this.place2Near = new Int2ObjectOpenHashMap<>();
        this.place2NearKinds = new Int2IntOpenHashMap();

        // Household
        this.npcHouseholdStruct = new NpcHouseholdStruct();

        // Scratch
        this.coupleScratchNpcTenureStruct = new NpcTenureStruct();
        this.npcStayStruct = new NpcStayStruct();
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
        this.npcSpotBranch = get(NpcSpotBranch.class);
        this.npcTripBranch = get(NpcTripBranch.class);
        this.npcMendBranch = get(NpcMendBranch.class);
    }

    // Tenures \\

    void prepare(WorldHandle worldHandle) {

        this.worldHandle = worldHandle;
        npcLifeBranch.prepare(worldHandle);

        if (npcPlaceBranch.prepare(worldHandle)) {
            forget();
            npcTripBranch.begin(worldHandle);
            npcMendBranch.begin(worldHandle);
            npcSpotBranch.forget();
        }
    }

    void forget() {

        for (NpcTenureStruct tenure : key2Tenure.values())
            tenurePool.add(tenure);

        key2Tenure.clear();
        place2Near.clear();
        place2NearKinds.clear();
        npcPossessionBranch.forget();
    }

    int resolveTenureIndex(int place, double day) {
        return npcLifeBranch.resolveTenure(
                resolveLineIdentity(place),
                day,
                npcLifeBranch.resolveTenureDays(resolveRace(place), resolveDaysPerYear()));
    }

    int resolveLookback(int place) {
        return npcLifeBranch.resolveLookback(resolveRace(place));
    }

    NpcTenureStruct resolveTenure(int place, int index) {

        long lineIdentity = resolveLineIdentity(place);
        long key = IdentityUtility.fromMember(lineIdentity, index, EntitySetting.NPC_HOUSEHOLD_FAMILY_KEEPER_SLOT);
        NpcTenureStruct npcTenureStruct = key2Tenure.getAndMoveToLast(key);

        if (npcTenureStruct != null && npcTenureStruct.holds(lineIdentity, index))
            return npcTenureStruct;

        if (npcTenureStruct == null) {
            npcTenureStruct = acquireTenure();
            key2Tenure.putAndMoveToLast(key, npcTenureStruct);
        }

        sketch(place, index, npcTenureStruct);

        return npcTenureStruct;
    }

    NpcTenureStruct resolveDescribedTenure(int place, int index) {

        NpcTenureStruct npcTenureStruct = resolveTenure(place, index);

        if (!npcTenureStruct.isDescribed())
            describe(place, npcTenureStruct);

        return npcTenureStruct;
    }

    private NpcTenureStruct acquireTenure() {

        if (!tenurePool.isEmpty())
            return tenurePool.pop();

        if (key2Tenure.size() >= EntitySetting.NPC_TENURE_CACHE_MAX)
            return key2Tenure.removeFirst();

        return new NpcTenureStruct();
    }

    // Nearness \\

    IntArrayList resolveNear(int place) {

        IntArrayList near = place2Near.get(place);

        if (near != null)
            return near;

        NpcPlaceTableStruct npcPlaceTableStruct = npcPlaceBranch.getPlaces();
        int kinds = 0;

        near = new IntArrayList();
        npcPlaceBranch.collect(
                worldHandle,
                npcPlaceTableStruct.getAnchorX(place) + WorldSetting.BLOCK_CENTER_OFFSET,
                npcPlaceTableStruct.getAnchorZ(place) + WorldSetting.BLOCK_CENTER_OFFSET,
                EntitySetting.NPC_PLACE_REACH_BLOCKS,
                near);

        for (int i = 0; i < near.size(); i++)
            if (near.getInt(i) != place)
                kinds |= 1 << npcPlaceTableStruct.getKind(near.getInt(i)).ordinal();

        place2Near.put(place, near);
        place2NearKinds.put(place, kinds);

        return near;
    }

    boolean isNear(int place, NpcPlaceKind kind) {

        resolveNear(place);

        return (place2NearKinds.get(place) & (1 << kind.ordinal())) != 0;
    }

    // Sketch \\

    private void sketch(int place, int index, NpcTenureStruct npcTenureStruct) {

        long lineIdentity = resolveLineIdentity(place);
        RaceData raceData = resolveRace(place);
        int daysPerYear = resolveDaysPerYear();
        double spanDays = npcLifeBranch.resolveTenureDays(raceData, daysPerYear);
        double start = npcLifeBranch.resolveTenureStart(lineIdentity, index, spanDays);
        double end = npcLifeBranch.resolveTenureStart(lineIdentity, index + 1, spanDays);

        sketchCouple(lineIdentity, index - 1, raceData, daysPerYear, spanDays, coupleScratchNpcTenureStruct);

        boolean heirHeld = isHeirHeld(lineIdentity, index, coupleScratchNpcTenureStruct, raceData, daysPerYear,
                spanDays);
        boolean vacant = isVacantTenure(lineIdentity, index);

        npcTenureStruct.begin(lineIdentity, index, start, end, heirHeld, vacant);

        if (vacant)
            return;

        keepCouple(lineIdentity, index, raceData, daysPerYear, start, npcTenureStruct);
        bear(lineIdentity, index, raceData, daysPerYear, npcTenureStruct);

        if (!isHeirHeld(lineIdentity, index + 1, npcTenureStruct, raceData, daysPerYear, spanDays))
            return;

        long heirIdentity = resolveKeeperIdentity(lineIdentity, index + 1);
        double heirBirthDay = npcLifeBranch.drawKeeperBirthDay(heirIdentity, end, raceData, daysPerYear);

        npcTenureStruct.setHeir(npcTenureStruct.addChild(
                heirIdentity,
                heirBirthDay,
                npcLifeBranch.resolveLifeEnd(heirIdentity, heirBirthDay, end, raceData, daysPerYear),
                end));
    }

    private void sketchCouple(
            long lineIdentity,
            int index,
            RaceData raceData,
            int daysPerYear,
            double spanDays,
            NpcTenureStruct npcTenureStruct) {

        double start = npcLifeBranch.resolveTenureStart(lineIdentity, index, spanDays);
        boolean vacant = isVacantTenure(lineIdentity, index);

        npcTenureStruct.begin(lineIdentity, index, start,
                npcLifeBranch.resolveTenureStart(lineIdentity, index + 1, spanDays),
                false, vacant);

        if (!vacant)
            keepCouple(lineIdentity, index, raceData, daysPerYear, start, npcTenureStruct);
    }

    private void keepCouple(
            long lineIdentity,
            int index,
            RaceData raceData,
            int daysPerYear,
            double start,
            NpcTenureStruct npcTenureStruct) {

        long keeperIdentity = resolveKeeperIdentity(lineIdentity, index);
        double keeperBirthDay = npcLifeBranch.drawKeeperBirthDay(keeperIdentity, start, raceData, daysPerYear);
        double keeperDeathDay = npcLifeBranch.resolveLifeEnd(
                keeperIdentity, keeperBirthDay, start, raceData, daysPerYear);

        npcTenureStruct.keep(keeperIdentity, keeperBirthDay, keeperDeathDay);

        if (npcLifeBranch.drawBeing(keeperIdentity, EntitySetting.NPC_HOUSEHOLD_MATE_SALT)
                >= EntitySetting.NPC_HOUSEHOLD_MATE_CHANCE)
            return;

        long mateIdentity = IdentityUtility.fromMember(
                lineIdentity, index, EntitySetting.NPC_HOUSEHOLD_FAMILY_MATE_SLOT);
        float gap = npcLifeBranch.drawBeing(keeperIdentity, EntitySetting.NPC_HOUSEHOLD_AGE_GAP_SALT)
                * EngineSetting.SIGNED_UNIT_SPAN - 1f;
        double mateBirthDay = keeperBirthDay + gap * EntitySetting.NPC_HOUSEHOLD_AGE_GAP_YEARS * daysPerYear;
        double ofAge = Math.max(keeperBirthDay, mateBirthDay) + raceData.getAdultYears() * daysPerYear;
        double unionDay = Math.max(start, ofAge) + npcLifeBranch.drawBeing(
                keeperIdentity, EntitySetting.NPC_HOUSEHOLD_UNION_SALT)
                * EntitySetting.NPC_HOUSEHOLD_UNION_SPAN_YEARS * daysPerYear;
        double mateDeathDay = npcLifeBranch.resolveLifeEnd(
                mateIdentity, mateBirthDay, unionDay, raceData, daysPerYear);

        if (unionDay < keeperDeathDay && unionDay < mateDeathDay)
            npcTenureStruct.wed(mateIdentity, mateBirthDay, mateDeathDay, unionDay);
    }

    private void bear(
            long lineIdentity,
            int index,
            RaceData raceData,
            int daysPerYear,
            NpcTenureStruct npcTenureStruct) {

        if (!npcTenureStruct.isWed())
            return;

        float adultYears = raceData.getAdultYears();
        double lastDay = resolveBearingEnd(npcTenureStruct, raceData, daysPerYear);
        int wanted = drawChildCount(npcTenureStruct.getKeeperIdentity());
        double birthDay = npcTenureStruct.getUnionDay() + EntitySetting.NPC_HOUSEHOLD_FIRST_CHILD_YEARS * daysPerYear;

        for (int i = 0; i < wanted; i++) {

            long identity = IdentityUtility.fromMember(
                    lineIdentity, index, EntitySetting.NPC_HOUSEHOLD_FAMILY_CHILD_SLOT + i);

            birthDay += npcLifeBranch.drawBeing(identity, EntitySetting.NPC_HOUSEHOLD_BIRTH_SALT)
                    * EntitySetting.NPC_HOUSEHOLD_CHILD_SPACING_YEARS * daysPerYear;

            if (birthDay >= lastDay)
                return;

            npcTenureStruct.addChild(
                    identity,
                    birthDay,
                    npcLifeBranch.resolveLifeEnd(identity, birthDay, birthDay, raceData, daysPerYear),
                    birthDay + (adultYears + npcLifeBranch.drawBeing(identity, EntitySetting.NPC_HOUSEHOLD_LEAVE_SALT)
                            * EntitySetting.NPC_HOUSEHOLD_LEAVE_SPAN_YEARS) * daysPerYear);

            birthDay += EntitySetting.NPC_HOUSEHOLD_CHILD_SPACING_YEARS * daysPerYear;
        }
    }

    private boolean isVacantTenure(long lineIdentity, int index) {
        return npcLifeBranch.drawBeing(resolveKeeperIdentity(lineIdentity, index), EntitySetting.NPC_HOME_VACANCY_SALT)
                < EntitySetting.NPC_HOME_VACANCY_CHANCE;
    }

    private boolean isHeirHeld(
            long lineIdentity,
            int index,
            NpcTenureStruct npcTenureStruct,
            RaceData raceData,
            int daysPerYear,
            double spanDays) {

        long identity = resolveKeeperIdentity(lineIdentity, index);

        if (npcTenureStruct.isVacant() || !npcTenureStruct.isWed() || isVacantTenure(lineIdentity, index)
                || npcLifeBranch.drawBeing(identity, EntitySetting.NPC_HOUSEHOLD_HEIR_SALT)
                        >= EntitySetting.NPC_HOUSEHOLD_HEIR_CHANCE)
            return false;

        double start = npcLifeBranch.resolveTenureStart(lineIdentity, index, spanDays);
        double birthDay = npcLifeBranch.drawKeeperBirthDay(identity, start, raceData, daysPerYear);

        return birthDay >= npcTenureStruct.getUnionDay() + EntitySetting.NPC_HOUSEHOLD_FIRST_CHILD_YEARS * daysPerYear
                && birthDay < resolveBearingEnd(npcTenureStruct, raceData, daysPerYear)
                && npcLifeBranch.resolveLifeEnd(identity, birthDay, start, raceData, daysPerYear) > start;
    }

    // Describe \\

    private void describe(int place, NpcTenureStruct npcTenureStruct) {

        NpcHandle npcHandle = resolveNpc(place);
        RaceData raceData = resolveRace(place);
        int index = npcTenureStruct.getIndex();
        boolean inherits = npcTenureStruct.isHeirHeld()
                && Math.floorMod(index, EntitySetting.NPC_INHERIT_ERA_TENURES) != 0;
        NpcTenureStruct beforeNpcTenureStruct = npcTenureStruct.isHeirHeld()
                ? inherits ? resolveDescribedTenure(place, index - 1) : resolveTenure(place, index - 1)
                : null;
        NpcLineageStruct keeperNpcLineageStruct = npcTenureStruct.getKeeper();
        NpcLineageStruct mateNpcLineageStruct = npcTenureStruct.getMate();

        npcLifeBranch.describe(
                keeperNpcLineageStruct,
                npcTenureStruct.getKeeperIdentity(),
                index,
                npcTenureStruct.getKeeperBirthDay(),
                npcTenureStruct.getKeeperDeathDay(),
                beforeNpcTenureStruct != null ? beforeNpcTenureStruct.getMateIdentity()
                : ProgressionSetting.IDENTITY_NONE,
                beforeNpcTenureStruct != null ? beforeNpcTenureStruct.getKeeperIdentity()
                : ProgressionSetting.IDENTITY_NONE,
                inherits ? beforeNpcTenureStruct.getMate() : null,
                inherits ? beforeNpcTenureStruct.getKeeper() : null,
                npcHandle,
                raceData);
        keeperNpcLineageStruct.dwell(beforeNpcTenureStruct != null ? npcTenureStruct.getKeeperBirthDay()
                : npcTenureStruct.getStart(), Double.POSITIVE_INFINITY);

        if (beforeNpcTenureStruct == null)
            keeperNpcLineageStruct.comeFromElsewhere();

        if (npcTenureStruct.isWed()) {

            npcLifeBranch.describe(
                    mateNpcLineageStruct,
                    npcTenureStruct.getMateIdentity(),
                    index,
                    npcTenureStruct.getMateBirthDay(),
                    npcTenureStruct.getMateDeathDay(),
                    ProgressionSetting.IDENTITY_NONE,
                    ProgressionSetting.IDENTITY_NONE,
                    null,
                    null,
                    npcHandle,
                    raceData);

            if (raceData.getGenderCount() > 1)
                mateNpcLineageStruct.setGenderIndex((keeperNpcLineageStruct.getGenderIndex()
                        + 1) % raceData.getGenderCount());

            mateNpcLineageStruct.setMateIdentity(keeperNpcLineageStruct.getIdentity());
            mateNpcLineageStruct.dwell(npcTenureStruct.getUnionDay(), Double.POSITIVE_INFINITY);
            mateNpcLineageStruct.comeFromElsewhere();
            keeperNpcLineageStruct.setMateIdentity(mateNpcLineageStruct.getIdentity());
        }

        boolean childrenInherit = Math.floorMod(index + 1, EntitySetting.NPC_INHERIT_ERA_TENURES) != 0;

        for (int i = 0; i < npcTenureStruct.getChildCount(); i++) {

            NpcLineageStruct childNpcLineageStruct = npcTenureStruct.getChild(i);

            npcLifeBranch.describe(
                    childNpcLineageStruct,
                    npcTenureStruct.getChildIdentity(i),
                    index + 1,
                    npcTenureStruct.getChildBirthDay(i),
                    npcTenureStruct.getChildDeathDay(i),
                    npcTenureStruct.getMateIdentity(),
                    npcTenureStruct.getKeeperIdentity(),
                    childrenInherit ? mateNpcLineageStruct : null,
                    childrenInherit ? keeperNpcLineageStruct : null,
                    npcHandle,
                    raceData);
            childNpcLineageStruct.dwell(npcTenureStruct.getChildBirthDay(i), npcTenureStruct.getChildLeaveDay(i));
        }

        npcTenureStruct.setDescribed(true);
    }

    // Backstory \\

    void readBackstory(int place, NpcLineageStruct npcLineageStruct) {

        if (npcLineageStruct.isBackstoryRead())
            return;

        long identity = npcLineageStruct.getIdentity();
        int origin = findOrigin(place, identity, EntitySetting.NPC_BACKSTORY_FIRST_DRAW);

        for (int i = 0; i < EntitySetting.NPC_BACKSTORY_TRIES
                && origin != EntitySetting.NPC_PLACE_TABLE_INDEX_NONE; i++) {

            if (readParents(origin, npcLineageStruct))
                return;

            origin = findOrigin(place, identity, drawOrigin(identity, origin));
        }

        npcLineageStruct.readBackstory(ProgressionSetting.IDENTITY_NONE, ProgressionSetting.IDENTITY_NONE,
                ProgressionSetting.IDENTITY_NONE);
    }

    private int findOrigin(int place, long identity, float past) {

        NpcPlaceTableStruct npcPlaceTableStruct = npcPlaceBranch.getPlaces();
        IntArrayList near = resolveNear(place);
        int found = EntitySetting.NPC_PLACE_TABLE_INDEX_NONE;
        float least = 1f;

        for (int i = 0; i < near.size(); i++) {

            int origin = near.getInt(i);

            if (origin == place || npcPlaceTableStruct.getKind(origin) != NpcPlaceKind.HOME)
                continue;

            float drawn = drawOrigin(identity, origin);

            if (drawn <= past || drawn >= least)
                continue;

            found = origin;
            least = drawn;
        }

        return found;
    }

    private float drawOrigin(long identity, int origin) {
        return npcLifeBranch.drawBeing(identity ^ resolveLineIdentity(origin), EntitySetting.NPC_BACKSTORY_SALT);
    }

    private boolean readParents(int origin, NpcLineageStruct npcLineageStruct) {

        double birthDay = npcLineageStruct.getBirthDay();
        RaceData raceData = resolveRace(origin);
        int daysPerYear = resolveDaysPerYear();
        int index = resolveTenureIndex(origin, birthDay);

        for (int tenureIndex = index; tenureIndex >= index - 1; tenureIndex--) {

            NpcTenureStruct npcTenureStruct = resolveTenure(origin, tenureIndex);

            if (npcTenureStruct.isVacant() || !npcTenureStruct.isWed() || birthDay < npcTenureStruct.getUnionDay()
                    || birthDay >= npcTenureStruct.getKeeperDeathDay() || birthDay >= npcTenureStruct.getMateDeathDay()
                    || birthDay >= resolveBearingEnd(npcTenureStruct, raceData, daysPerYear))
                continue;

            npcLineageStruct.readBackstory(
                    npcPlaceBranch.getPlaces().getIdentity(origin), npcTenureStruct.getMateIdentity(),
                    npcTenureStruct.getKeeperIdentity());
            return true;
        }

        return false;
    }

    // Gather \\

    NpcHouseholdStruct gatherPlace(int place, double day) {

        npcHouseholdStruct.clear();

        NpcPlaceTableStruct npcPlaceTableStruct = npcPlaceBranch.getPlaces();
        NpcPlaceKind kind = npcPlaceTableStruct.getKind(place);

        if (kind == NpcPlaceKind.HOME)
            gatherHome(place, day, npcHouseholdStruct, true);

        IntArrayList near = resolveNear(place);
        int capacity = resolveCapacity(kind, npcPlaceTableStruct.getRooms(place));

        for (int i = 0; i < near.size() && npcHouseholdStruct.getCount() < capacity; i++) {

            int origin = near.getInt(i);

            if (npcPlaceTableStruct.getKind(origin) == NpcPlaceKind.HOME)
                gatherStaying(origin, place, day, capacity);
        }

        npcTripBranch.visit(place, day, npcHouseholdStruct);

        return npcHouseholdStruct;
    }

    void gatherFamily(int place, double day, NpcHouseholdStruct npcHouseholdStruct) {

        npcHouseholdStruct.clear();
        gatherHome(place, day, npcHouseholdStruct, false);
    }

    boolean isHeld(int place, double day) {
        return npcPlaceBranch.getPlaces().getKind(place) == NpcPlaceKind.HOME && !isVacant(place, day);
    }

    boolean isVacant(int place, double day) {

        int index = resolveTenureIndex(place, day);

        for (int tenureIndex = index - resolveLookback(place); tenureIndex <= index; tenureIndex++) {

            NpcTenureStruct npcTenureStruct = resolveTenure(place, tenureIndex);

            if (npcTenureStruct.isVacant())
                continue;

            if (npcTenureStruct.getStart() <= day && day < npcTenureStruct.getKeeperDeathDay())
                return false;

            if (npcTenureStruct.isWed() && npcTenureStruct.getUnionDay() <= day
                    && day < npcTenureStruct.getMateDeathDay())
                return false;

            for (int i = 0; i < npcTenureStruct.getChildCount(); i++)
                if (isChildHome(npcTenureStruct, i, day))
                    return false;
        }

        return true;
    }

    private void gatherHome(int place, double day, NpcHouseholdStruct npcHouseholdStruct, boolean reading) {

        int index = resolveTenureIndex(place, day);

        for (int tenureIndex = index - resolveLookback(place); tenureIndex <= index; tenureIndex++) {

            NpcTenureStruct npcTenureStruct = resolveTenure(place, tenureIndex);

            if (npcTenureStruct.isVacant())
                continue;

            boolean keeping = tenureIndex == index;

            if (npcTenureStruct.getStart() <= day && day < npcTenureStruct.getKeeperDeathDay())
                take(place, resolveDescribedTenure(place, tenureIndex).getKeeper(),
                        keeping ? NpcHouseholdRole.HEAD : NpcHouseholdRole.ELDER, npcHouseholdStruct, reading);

            if (npcTenureStruct.isWed() && npcTenureStruct.getUnionDay() <= day
                    && day < npcTenureStruct.getMateDeathDay())
                take(place, resolveDescribedTenure(place, tenureIndex).getMate(),
                        keeping ? NpcHouseholdRole.MATE : NpcHouseholdRole.ELDER, npcHouseholdStruct, reading);

            for (int i = 0; i < npcTenureStruct.getChildCount(); i++)
                if (isChildHome(npcTenureStruct, i, day))
                    take(place, resolveDescribedTenure(place, tenureIndex).getChild(i),
                            keeping ? NpcHouseholdRole.CHILD : NpcHouseholdRole.KIN, npcHouseholdStruct, reading);
        }
    }

    private void take(
            int place,
            NpcLineageStruct npcLineageStruct,
            NpcHouseholdRole role,
            NpcHouseholdStruct npcHouseholdStruct,
            boolean reading) {

        if (reading)
            readBackstory(place, npcLineageStruct);

        npcHouseholdStruct.add(npcLineageStruct, role);
    }

    private void gatherStaying(int origin, int place, double day, int capacity) {

        int index = resolveTenureIndex(origin, day);

        for (int tenureIndex = index - resolveLookback(origin); tenureIndex <= index; tenureIndex++) {

            NpcTenureStruct npcTenureStruct = resolveTenure(origin, tenureIndex);

            for (int i = 0; i < npcTenureStruct.getChildCount() && npcHouseholdStruct.getCount() < capacity; i++) {

                if (i == npcTenureStruct.getHeir() || !isAway(npcTenureStruct, i, day))
                    continue;

                NpcLineageStruct npcLineageStruct = resolveDescribedTenure(origin, tenureIndex).getChild(i);

                npcStayBranch.resolveStay(origin, npcLineageStruct, day, npcStayStruct);

                if (!npcStayStruct.isFound() || npcStayStruct.getPlace() != place)
                    continue;

                LivingHandle livingHandle = livingManager.getLivingHandleFromLivingID(npcStayStruct.getLivingID());

                npcHouseholdStruct.add(npcLineageStruct, livingHandle.getPlace().getRole());
            }
        }
    }

    private static boolean isChildHome(NpcTenureStruct npcTenureStruct, int child, double day) {
        return npcTenureStruct.getChildBirthDay(child) <= day && day < npcTenureStruct.getChildLeaveDay(child)
                && day < npcTenureStruct.getChildDeathDay(child);
    }

    private static boolean isAway(NpcTenureStruct npcTenureStruct, int child, double day) {
        return npcTenureStruct.getChildLeaveDay(child) <= day && day < npcTenureStruct.getChildDeathDay(child);
    }

    private static int resolveCapacity(NpcPlaceKind kind, int rooms) {
        return switch (kind) {
            case HOME -> EntitySetting.NPC_HOUSEHOLD_MAX;
            case INN -> rooms;
            case COMMONS -> EntitySetting.NPC_COMMONS_MAX;
            case SITE -> 0;
        };
    }

    // Utility \\

    private NpcHandle resolveNpc(int place) {
        return npcManager.getNpcHandleFromNpcID(npcPlaceBranch.getPlaces().getNpcID(place));
    }

    RaceData resolveRace(int place) {
        return npcManager.resolveRaceData(resolveNpc(place));
    }

    private int resolveDaysPerYear() {
        return clockManager.getDaysPerYear();
    }

    private long resolveLineIdentity(int place) {
        return npcPlaceBranch.getPlaces().getLineIdentity(place);
    }

    private static long resolveKeeperIdentity(long lineIdentity, int index) {
        return IdentityUtility.fromMember(lineIdentity, index, EntitySetting.NPC_HOUSEHOLD_FAMILY_KEEPER_SLOT);
    }

    private static double resolveBearingEnd(NpcTenureStruct npcTenureStruct, RaceData raceData, int daysPerYear) {
        return Math.min(
                Math.min(npcTenureStruct.getKeeperDeathDay(), npcTenureStruct.getMateDeathDay()),
                Math.min(npcTenureStruct.getKeeperBirthDay(), npcTenureStruct.getMateBirthDay())
                        + (raceData.getAdultYears() + EntitySetting.NPC_HOUSEHOLD_BEARING_YEARS) * daysPerYear);
    }

    private int drawChildCount(long keeperIdentity) {

        float[] weights = EntitySetting.NPC_HOUSEHOLD_CHILD_WEIGHTS;
        float total = 0f;

        for (int i = 0; i < weights.length; i++)
            total += weights[i];

        float roll = npcLifeBranch.drawBeing(keeperIdentity, EntitySetting.NPC_HOUSEHOLD_CHILDREN_SALT) * total;

        for (int i = 0; i < weights.length; i++) {

            roll -= weights[i];

            if (roll < 0f)
                return i;
        }

        return weights.length - 1;
    }
}
