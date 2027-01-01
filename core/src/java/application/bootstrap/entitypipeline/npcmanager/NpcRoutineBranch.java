package application.bootstrap.entitypipeline.npcmanager;

import application.bootstrap.animationpipeline.animation.AnimationClipHandle;
import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.combatpipeline.CombatSetting;
import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.entitypipeline.activity.ActivityHandle;
import application.bootstrap.entitypipeline.activity.ActivityPlace;
import application.bootstrap.entitypipeline.activity.ActivityUse;
import application.bootstrap.entitypipeline.activitymanager.ActivityManager;
import application.bootstrap.entitypipeline.entity.CombatDirection;
import application.bootstrap.entitypipeline.entity.EntityAction;
import application.bootstrap.entitypipeline.entity.EntityActionHandle;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.npc.NpcHandle;
import application.bootstrap.entitypipeline.npc.NpcHouseholdRole;
import application.bootstrap.entitypipeline.npc.NpcJourneyStruct;
import application.bootstrap.entitypipeline.npc.NpcPlaceKind;
import application.bootstrap.entitypipeline.npc.NpcPlaceTableStruct;
import application.bootstrap.entitypipeline.npc.NpcStationStruct;
import application.bootstrap.entitypipeline.npc.NpcTableStruct;
import application.bootstrap.entitypipeline.npc.NpcTripStruct;
import application.bootstrap.entitypipeline.progression.LifeHandle;
import application.bootstrap.entitypipeline.schedule.ScheduleBlockStruct;
import application.bootstrap.entitypipeline.schedule.ScheduleHandle;
import application.bootstrap.entitypipeline.schedulemanager.ScheduleManager;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import application.bootstrap.musicpipeline.instrumentmanager.InstrumentManager;
import application.bootstrap.progressionpipeline.ProgressionSetting;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.chunk.ChunkInstance;
import application.bootstrap.worldpipeline.construct.ConstructDwellingStruct;
import application.bootstrap.worldpipeline.util.WorldWrapUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.worldspawn.WorldSpawnStruct;
import application.bootstrap.worldpipeline.worldstreammanager.WorldStreamManager;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.vectors.Vector3;
import engine.util.mathematics.vectors.Vector3Double;
import it.unimi.dsi.fastutil.ints.IntArrayList;

class NpcRoutineBranch extends BranchPackage {

    /*
     * The day a resident keeps, for NpcManager: what it does and where at any moment is a function of its identity, the
     * personality seed and the clock alone, the same whenever and from wherever it is asked, so nobody's day is ever
     * run. Its day is cut into windows, NPC_WINDOWS_PER_HOUR to a calendar hour, counted by the hour of its home's
     * place in the world and held back by its home's own lag, so a town does not turn out on the stroke of the hour.
     * resolveStation() answers for any window, past or to come: the stretch of windows it lies in, bounded by the
     * activity slots and the hours of the schedule's blocks, and what is kept through it. In its last days that is the
     * schedule's deathbed; otherwise the first block that admits it at that hour, by its place in its household and its
     * age, whose activities draw one for the slot by its identity, weighed only among those it can keep: one whose
     * workplace, inn or commons lies within NPC_VISIT_REACH_BLOCKS of home, and whose thing its household has, a thing
     * carried in the hand going to one of those it serves for each slot. A young child afraid in the night keeps the
     * schedule's night fear in place of the activity it replaces, on the nights its draw says. One who has a part in
     * mending a building that day keeps to NpcMendBranch's hours first, and to its own day around them. The activity's
     * place decides where: a spot of where it lives, its bed or a parent's, a point about where it lives, or the place
     * its identity draws among those near; the spot it makes for there is only where it would be, and NpcSpotBranch
     * gives it one nobody else has. An activity kept on or by a thing is kept there, one that carries a thing fetches
     * it first, and one whose thing cannot be found standing is kept bare where its place stands. A resident whose NPC
     * keeps no schedule idles about its spot. One on a trip keeps the trip's schedule while it is away, and on the way
     * out of a place or into one makes for the road or for where it stays. One who roams the world keeps its living's
     * schedule in the hours it does not walk (aimRoam()). What a being is seen doing is held through hold() and let go
     * through release(), which NpcJourneyBranch walks it between.
     */

    // Internal
    private NpcTableStruct npcTableStruct;
    private ClockManager clockManager;
    private WorldStreamManager worldStreamManager;
    private ActivityManager activityManager;
    private ScheduleManager scheduleManager;
    private NpcManager npcManager;
    private NpcLifeBranch npcLifeBranch;
    private NpcPlaceBranch npcPlaceBranch;
    private NpcHouseholdBranch npcHouseholdBranch;
    private NpcPossessionBranch npcPossessionBranch;
    private NpcFrameBranch npcFrameBranch;
    private NpcRoamBranch npcRoamBranch;
    private NpcTripBranch npcTripBranch;
    private NpcMendBranch npcMendBranch;
    private InstrumentManager instrumentManager;

    // Scratch
    private Vector3Double directionScratch;
    private Vector3 teacherScratch;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.directionScratch = new Vector3Double();
        this.teacherScratch = new Vector3();
    }

    @Override
    protected void get() {

        // Internal
        this.npcTableStruct = get(NpcManager.class).getResidents();
        this.clockManager = get(ClockManager.class);
        this.worldStreamManager = get(WorldStreamManager.class);
        this.activityManager = get(ActivityManager.class);
        this.scheduleManager = get(ScheduleManager.class);
        this.npcManager = get(NpcManager.class);
        this.npcLifeBranch = get(NpcLifeBranch.class);
        this.npcPlaceBranch = get(NpcPlaceBranch.class);
        this.npcHouseholdBranch = get(NpcHouseholdBranch.class);
        this.npcPossessionBranch = get(NpcPossessionBranch.class);
        this.npcFrameBranch = get(NpcFrameBranch.class);
        this.npcRoamBranch = get(NpcRoamBranch.class);
        this.npcTripBranch = get(NpcTripBranch.class);
        this.npcMendBranch = get(NpcMendBranch.class);
        this.instrumentManager = get(InstrumentManager.class);
    }

    // Clock \\

    void clock(int resident) {

        NpcJourneyStruct npcJourneyStruct = npcTableStruct.getJourney(resident);

        if (!npcJourneyStruct.isClocked())
            npcJourneyStruct.setClock(resolveLeadSeconds(resident));
    }

    private double resolveLeadSeconds(int resident) {

        if (npcTableStruct.getTrip(resident) != null)
            return npcTableStruct.getTrip(resident).getLeadSeconds();

        if (npcTableStruct.isRoaming(resident))
            return 0.0;

        WorldHandle worldHandle = npcTableStruct.getEntityInstance(resident).getWorldHandle();
        int home = resolveHomePlace(resident);

        if (home != EntitySetting.NPC_PLACE_TABLE_INDEX_NONE)
            return resolveLeadSeconds(
                    worldHandle, npcTableStruct.getHomeIdentity(resident), npcPlaceBranch.getPlaces().getAnchorX(home),
                    npcPlaceBranch.getPlaces().getAnchorZ(home));

        npcFrameBranch.locate(worldHandle, npcTableStruct.getHomeChunkCoordinate(resident),
                npcTableStruct.getHomeX(resident), npcTableStruct.getHomeZ(resident));

        return resolveLeadSeconds(
                worldHandle, npcTableStruct.getEntityInstance(resident).getConductHandle().getIdentity(),
                npcFrameBranch.getLocatedX(), npcFrameBranch.getLocatedZ());
    }

    double resolveLeadSeconds(WorldHandle worldHandle, long identity, double x, double z) {

        double lag = npcLifeBranch.draw(identity, EntitySetting.NPC_ACTIVITY_LAG_SALT)
                * EntitySetting.NPC_ACTIVITY_LAG_SECONDS;

        return resolveAheadDays(worldHandle, x, z) * npcLifeBranch.resolveSecondsPerDay() - lag;
    }

    double resolveAheadDays(WorldHandle worldHandle, double x, double z) {
        return WorldWrapUtility.wrappedDaysAhead(worldHandle, x, z, directionScratch);
    }

    double resolveWindowSeconds() {
        return npcLifeBranch.resolveSecondsPerDay() / resolveWindowsPerDay();
    }

    int resolveWindowsPerDay() {
        return clockManager.getCalendarHandle().getHoursPerDay() * EntitySetting.NPC_WINDOWS_PER_HOUR;
    }

    static int resolveWindowsPerSlot() {
        return EntitySetting.NPC_ACTIVITY_SLOT_HOURS * EntitySetting.NPC_WINDOWS_PER_HOUR;
    }

    long resolveSlot(long window) {
        return Math.floorDiv(window, resolveWindowsPerSlot());
    }

    long resolveSlotStart(long window) {
        return window - (window - resolveDayStart(window)) % resolveWindowsPerSlot();
    }

    long resolveSlotEnd(long window) {
        return Math.min(resolveSlotStart(window) + resolveWindowsPerSlot(),
                resolveDayStart(window) + resolveWindowsPerDay());
    }

    private long resolveDayStart(long window) {
        return window - Math.floorMod(window, resolveWindowsPerDay());
    }

    // Station \\

    boolean resolveStation(int resident, long window, NpcStationStruct npcStationStruct) {

        if (!isHomeReady(resident))
            return false;

        clock(resident);

        if (npcTableStruct.isWalkingOut(resident, window)) {
            aimWay(resident, npcTableStruct.getTrip(resident), window, npcStationStruct);
            return true;
        }

        long slotStart = resolveSlotStart(window);
        long slotEnd = resolveSlotEnd(window);

        if (!npcMendBranch.isReady(resident, slotStart, slotEnd))
            return false;

        ScheduleHandle scheduleHandle = resolveSchedule(resident, window);
        long dayStart = resolveDayStart(window);
        int at = (int) (window - dayStart);
        int start = (int) (slotStart - dayStart);
        int end = (int) (slotEnd - dayStart);

        if (scheduleHandle != null)
            for (ScheduleBlockStruct scheduleBlockStruct : scheduleHandle.getBlocks()) {

                int from = Math.round(scheduleBlockStruct.getFromHour() * EntitySetting.NPC_WINDOWS_PER_HOUR);
                int to = Math.round(scheduleBlockStruct.getToHour() * EntitySetting.NPC_WINDOWS_PER_HOUR);

                start = Math.max(Math.max(start, from <= at ? from : 0), to <= at ? to : 0);
                end = Math.min(Math.min(end, from > at ? from : end), to > at ? to : end);
            }

        ActivityHandle activityHandle = npcMendBranch.resolveWork(resident, window, slotStart, slotEnd);

        if (activityHandle != null) {
            npcStationStruct.begin(npcMendBranch.getWorkStart(), npcMendBranch.getWorkEnd(), activityHandle);
            aim(resident, resolveDay(resident, slotStart), npcStationStruct);
            return true;
        }

        double day = resolveDay(resident, dayStart + start);

        npcStationStruct.begin(
                Math.max(dayStart + start, npcMendBranch.getWorkStart()),
                Math.min(dayStart + end, npcMendBranch.getWorkEnd()),
                scheduleHandle != null ? resolveActivity(resident, scheduleHandle, dayStart, start, day) : null);
        aim(resident, day, npcStationStruct);

        return true;
    }

    void aimRoam(int resident, long window, NpcStationStruct npcStationStruct) {

        ActivityHandle activityHandle = !npcTableStruct.isTravelling(resident)
                && npcRoamBranch.isResting(resident, resolveDay(resident, window + 1))
                && npcRoamBranch.isResting(resident, resolveDay(resident, window))
                ? resolveRest(resident, window) : null;

        if (activityHandle != npcStationStruct.getActivityHandle())
            releaseStance(resident);

        npcStationStruct.begin(window, window + 1, activityHandle);
        npcTableStruct.setActivityID(resident, activityHandle != null
                ? activityHandle.getActivityID() : EngineSetting.REGISTRY_RESERVED_ID);
    }

    private ActivityHandle resolveRest(int resident, long window) {

        long localWindow = window + Math.round(resolveWindowsPerDay() * resolveAheadDays(
                npcTableStruct.getEntityInstance(resident).getWorldHandle(), npcRoamBranch.getPositionX(),
                npcRoamBranch.getPositionZ()));
        long dayStart = resolveDayStart(localWindow);

        return resolveActivity(
                resident, scheduleManager.getScheduleHandleFromScheduleID(npcRoamBranch.resolveScheduleID(resident)),
                dayStart, (int) (localWindow - dayStart), resolveDay(resident, window));
    }

    private void aimWay(int resident, NpcTripStruct npcTripStruct, long window, NpcStationStruct npcStationStruct) {

        int leg = npcTripStruct.findLeg(window);
        long depart = npcTripStruct.getDepartWindow(leg);
        long arrive = npcTripStruct.getArriveWindow(leg);
        boolean arriving = resolveHomePlace(resident) == npcTripStruct.getStop(leg);

        npcStationStruct.begin(
                window < depart ? npcTripStruct.getSetOutWindow(leg) : window < arrive ? depart : arrive,
                window < depart ? depart : window < arrive ? arrive : npcTripStruct.getSettleWindow(leg), null);

        if (arriving && window >= arrive)
            resolveHome(resident, npcStationStruct.getOrigin());
        else if (npcTripStruct.getRoute() != null)
            npcTripBranch.resolveGate(
                    npcTableStruct.getHomeChunkCoordinate(resident), npcTripStruct, leg, arriving,
                    npcStationStruct.getOrigin());
        else
            resolvePlaceSpot(
                    resident, npcTripStruct.getStop(leg), npcTripStruct.getIdentity(), npcStationStruct.getOrigin());

        npcStationStruct.getAim().set(npcStationStruct.getOrigin());
    }

    private ScheduleHandle resolveSchedule(int resident, long window) {

        NpcTripStruct npcTripStruct = npcTableStruct.getTrip(resident);
        NpcHandle npcHandle = npcTableStruct.getNpcHandle(resident);

        if (npcTripStruct != null && npcTripStruct.isAway(window))
            return scheduleManager.getScheduleHandleFromScheduleID(npcTripStruct.getTripHandle().getScheduleID());

        return npcHandle.hasSchedule()
                ? scheduleManager.getScheduleHandleFromScheduleID(npcHandle.getScheduleID()) : null;
    }

    private boolean isHomeReady(int resident) {

        if (npcTableStruct.getHomeIdentity(resident) == ProgressionSetting.IDENTITY_NONE)
            return true;

        int home = npcPlaceBranch.getPlaces().find(npcTableStruct.getHomeIdentity(resident));

        return home != EntitySetting.NPC_PLACE_TABLE_INDEX_NONE && npcPossessionBranch.isStood(home);
    }

    long resolveWindow(int resident, double day) {
        return (long) Math.floor((day * npcLifeBranch.resolveSecondsPerDay()
                + npcTableStruct.getJourney(resident).getLeadSeconds()) / resolveWindowSeconds());
    }

    double resolveDay(int resident, long window) {
        return (window * resolveWindowSeconds() - npcTableStruct.getJourney(resident).getLeadSeconds())
                / npcLifeBranch.resolveSecondsPerDay();
    }

    // Activity \\

    private ActivityHandle resolveActivity(
            int resident,
            ScheduleHandle scheduleHandle,
            long dayStart,
            int start,
            double day) {

        EntityInstance entityInstance = npcTableStruct.getEntityInstance(resident);
        LifeHandle lifeHandle = entityInstance.getLifeHandle();
        long identity = entityInstance.getConductHandle().getIdentity();
        float ageYears = (float) lifeHandle.resolveAgeYears(day, clockManager.getDaysPerYear());

        if (scheduleHandle.hasDeathbed() && lifeHandle.isKnown()
                && lifeHandle.getDeathDay() - day < scheduleHandle.getDeathbedDays())
            return activityManager.getActivityHandleFromActivityID(scheduleHandle.getDeathbedActivityID());

        int windowsPerDay = resolveWindowsPerDay();
        float hour = (start + EngineSetting.HALF) / EntitySetting.NPC_WINDOWS_PER_HOUR;
        long slot = resolveSlot(dayStart + start);
        long night = Math.floorDiv(dayStart + start + (windowsPerDay >> 1), windowsPerDay);
        ScheduleBlockStruct[] blocks = scheduleHandle.getBlocks();

        for (int i = 0; i < blocks.length; i++) {

            ScheduleBlockStruct scheduleBlockStruct = blocks[i];

            if (!scheduleBlockStruct.admits(hour, npcTableStruct.getRole(resident), ageYears))
                continue;

            short activityID = drawActivity(
                    resident, scheduleBlockStruct, slot, day,
                    npcLifeBranch.drawAt(identity, EntitySetting.NPC_ACTIVITY_SALT + i, slot));

            if (activityID == EngineSetting.REGISTRY_RESERVED_ID)
                return null;

            if (scheduleHandle.hasFear() && activityID == scheduleHandle.getFearReplacesActivityID()
                    && ageYears <= scheduleHandle.getFearAgeMaxYears()
                    && npcLifeBranch.drawAt(identity, EntitySetting.NPC_ACTIVITY_FEAR_SALT, night)
                            < scheduleHandle.getFearChance())
                activityID = scheduleHandle.getFearActivityID();

            return activityManager.getActivityHandleFromActivityID(activityID);
        }

        return null;
    }

    private short drawActivity(
            int resident,
            ScheduleBlockStruct scheduleBlockStruct,
            long slot,
            double day,
            float roll) {

        short[] activityIDs = scheduleBlockStruct.getActivityIDs();
        float[] cumulative = scheduleBlockStruct.getCumulativeWeights();
        float total = 0f;

        for (int i = 0; i < activityIDs.length; i++)
            if (canKeep(resident, activityIDs[i], slot, day))
                total += resolveWeight(cumulative, i);

        float left = roll * total;

        for (int i = 0; i < activityIDs.length; i++) {

            if (!canKeep(resident, activityIDs[i], slot, day))
                continue;

            left -= resolveWeight(cumulative, i);

            if (left < 0f)
                return activityIDs[i];
        }

        return EngineSetting.REGISTRY_RESERVED_ID;
    }

    private boolean canKeep(int resident, short activityID, long slot, double day) {

        ActivityHandle activityHandle = activityManager.getActivityHandleFromActivityID(activityID);

        if (isAway(activityHandle.getPlace())
                && findVisited(resident, activityHandle.getPlace()) == EntitySetting.NPC_PLACE_TABLE_INDEX_NONE)
            return false;

        if (!activityHandle.usesPossession() || activityHandle.getUse() == ActivityUse.ON)
            return true;

        int entry = findThing(resident, activityHandle, day);

        return entry != EntitySetting.NPC_LEDGER_HOLDER_NONE
                && (activityHandle.getUse() != ActivityUse.HAND
                        || npcPossessionBranch.isBearer(resident, entry, slot, day)
                                && !npcMendBranch.isLent(
                                        resident, activityHandle.getUsesTagID(), slot * resolveWindowsPerSlot(),
                                        (slot + 1) * resolveWindowsPerSlot()));
    }

    private static float resolveWeight(float[] cumulative, int index) {
        return index == 0 ? cumulative[0] : cumulative[index] - cumulative[index - 1];
    }

    // Aim \\

    private void aim(int resident, double day, NpcStationStruct npcStationStruct) {

        ActivityHandle activityHandle = npcStationStruct.getActivityHandle();

        resolveHome(resident, npcStationStruct.getOrigin());
        npcStationStruct.getAim().set(npcStationStruct.getOrigin());
        npcStationStruct.setPlace(resolveHomePlace(resident));

        if (activityHandle == null) {
            npcStationStruct.wander(resolveWanderBlocks(resident));
            return;
        }

        int entry = activityHandle.usesPossession() ? findThing(resident, activityHandle, day)
                : EntitySetting.NPC_LEDGER_HOLDER_NONE;

        if (entry != EntitySetting.NPC_LEDGER_HOLDER_NONE
                && npcPossessionBranch.resolveUse(resident, entry, npcStationStruct.getThing(),
                        npcStationStruct.getLie()))
            npcStationStruct.useThing(entry, activityHandle.getUse());

        if (npcStationStruct.usesThing(ActivityUse.ON) || npcStationStruct.usesThing(ActivityUse.BESIDE)) {
            npcStationStruct.getAim().set(npcStationStruct.getThing());
            return;
        }

        resolvePlace(resident, activityHandle.getPlace(), npcStationStruct);

        if (activityHandle.isWandering())
            npcStationStruct.wander(resolveWanderBlocks(resident));
    }

    private int resolveWanderBlocks(int resident) {
        return Math.round(npcTableStruct.getNpcHandle(resident).getWanderBlocks());
    }

    private int findThing(int resident, ActivityHandle activityHandle, double day) {

        long identity = npcTableStruct.getEntityInstance(resident).getConductHandle().getIdentity();

        return npcPossessionBranch.findUsed(
                resident,
                activityHandle.getPlace() == ActivityPlace.PARENTS_BED ? resolveParent(resident, identity) : identity,
                activityHandle.getUsesTagID(),
                day);
    }

    // Place \\

    private void resolvePlace(int resident, ActivityPlace activityPlace, NpcStationStruct npcStationStruct) {

        long identity = npcTableStruct.getEntityInstance(resident).getConductHandle().getIdentity();

        switch (activityPlace) {
            case HOME, ABOUT -> {
            }
            case REPAIR -> npcMendBranch.aim(resident, npcStationStruct);
            case BED -> resolveBed(resident, identity, npcStationStruct.getAim());
            case PARENTS_BED -> resolveBed(
                    resident, resolveParent(resident, identity), npcStationStruct.getAim());
            case WORK, INN, COMMONS -> {

                int place = findVisited(resident, activityPlace);

                if (place == EntitySetting.NPC_PLACE_TABLE_INDEX_NONE)
                    return;

                resolvePlaceSpot(resident, place, identity, npcStationStruct.getAim());
                npcStationStruct.getOrigin().set(npcStationStruct.getAim());
                npcStationStruct.setPlace(place);
            }
            case CLASS -> resolveClass(resident, identity, npcStationStruct);
        }
    }

    private void resolveClass(int resident, long identity, NpcStationStruct npcStationStruct) {

        int place = findVisited(resident, ActivityPlace.CLASS);

        if (place == EntitySetting.NPC_PLACE_TABLE_INDEX_NONE)
            return;

        long classIdentity = npcPlaceBranch.getPlaces().getIdentity(place);
        boolean learning = npcTableStruct.getRole(resident) == NpcHouseholdRole.STUDENT;

        resolvePlaceSpot(resident, place, learning ? identity : classIdentity, npcStationStruct.getAim());
        npcStationStruct.getOrigin().set(npcStationStruct.getAim());
        npcStationStruct.setPlace(place);

        if (!learning)
            return;

        resolvePlaceSpot(resident, place, classIdentity, teacherScratch);
        npcStationStruct.face(teacherScratch);
    }

    private static boolean isAway(ActivityPlace activityPlace) {
        return activityPlace == ActivityPlace.WORK || activityPlace == ActivityPlace.INN
                || activityPlace == ActivityPlace.COMMONS || activityPlace == ActivityPlace.CLASS;
    }

    private long resolveParent(int resident, long identity) {

        long parent = npcTableStruct.getParentIdentity(resident);

        return parent != ProgressionSetting.IDENTITY_NONE ? parent : identity;
    }

    int resolveHomePlace(int resident) {

        long homeIdentity = npcTableStruct.getHomeIdentity(resident);

        return homeIdentity == ProgressionSetting.IDENTITY_NONE ? EntitySetting.NPC_PLACE_TABLE_INDEX_NONE
                : npcPlaceBranch.getPlaces().find(homeIdentity);
    }

    boolean isKeptAt(int resident, int place, long slotStart) {

        if (resolveHomePlace(resident) == place
                || npcMendBranch.isBusyAt(resident, place, slotStart, resolveSlotEnd(slotStart)))
            return true;

        for (ActivityPlace activityPlace : ActivityPlace.VALUES)
            if (isAway(activityPlace) && findVisited(resident, activityPlace) == place)
                return true;

        return false;
    }

    private void resolveHome(int resident, Vector3 out) {
        out.set(npcTableStruct.getHomeX(resident), npcTableStruct.getHomeY(resident),
                npcTableStruct.getHomeZ(resident));
    }

    private void resolveBed(int resident, long sleeper, Vector3 out) {

        WorldSpawnStruct worldSpawnStruct = npcTableStruct.getWorldSpawnStruct(resident);
        ChunkInstance chunkInstance =
                worldStreamManager.getChunkInstance(npcTableStruct.getHomeChunkCoordinate(resident));

        if (!worldSpawnStruct.isHome() || chunkInstance == null)
            return;

        npcManager.resolveSpot(chunkInstance, worldSpawnStruct, sleeper, EntitySetting.NPC_BED_SALT, out);
        out.x += (float) WorldSetting.BLOCK_CENTER_OFFSET;
        out.z += (float) WorldSetting.BLOCK_CENTER_OFFSET;
    }

    private int findVisited(int resident, ActivityPlace activityPlace) {

        NpcJourneyStruct npcJourneyStruct = npcTableStruct.getJourney(resident);

        if (npcJourneyStruct.getVisited(activityPlace) == EntitySetting.NPC_PLACE_TABLE_INDEX_UNRESOLVED)
            npcJourneyStruct.setVisited(activityPlace, drawVisited(resident, activityPlace));

        return npcJourneyStruct.getVisited(activityPlace);
    }

    private int drawVisited(int resident, ActivityPlace activityPlace) {

        NpcPlaceTableStruct npcPlaceTableStruct = npcPlaceBranch.getPlaces();
        int home = resolveHomePlace(resident);

        if (home == EntitySetting.NPC_PLACE_TABLE_INDEX_NONE)
            return EntitySetting.NPC_PLACE_TABLE_INDEX_NONE;

        WorldHandle worldHandle = npcTableStruct.getEntityInstance(resident).getWorldHandle();
        NpcHandle npcHandle = npcTableStruct.getNpcHandle(resident);
        IntArrayList near = npcHouseholdBranch.resolveNear(home);
        int count = 0;

        for (int i = 0; i < near.size(); i++)
            if (isVisited(npcPlaceTableStruct, worldHandle, home, near.getInt(i), activityPlace, npcHandle))
                count++;

        if (count == 0)
            return EntitySetting.NPC_PLACE_TABLE_INDEX_NONE;

        long identity = npcTableStruct.getEntityInstance(resident).getConductHandle().getIdentity();
        long salt = activityPlace == ActivityPlace.WORK
                ? EntitySetting.NPC_WORKPLACE_SALT
                : EntitySetting.NPC_HAUNT_SALT;
        int chosen = Math.min(count - 1, (int) (npcLifeBranch.draw(identity, salt + activityPlace.ordinal()) * count));

        for (int i = 0; i < near.size(); i++)
            if (isVisited(npcPlaceTableStruct, worldHandle, home, near.getInt(i), activityPlace, npcHandle)
                    && chosen-- == 0)
                return near.getInt(i);

        return EntitySetting.NPC_PLACE_TABLE_INDEX_NONE;
    }

    private boolean isVisited(
            NpcPlaceTableStruct npcPlaceTableStruct,
            WorldHandle worldHandle,
            int home,
            int place,
            ActivityPlace activityPlace,
            NpcHandle npcHandle) {

        boolean kept = switch (activityPlace) {
            case WORK -> npcPlaceTableStruct.getDwelling(place).isMain()
                    && (npcPlaceTableStruct.getKind(home) == NpcPlaceKind.HALL
                            ? npcPlaceBranch.resolveSchool(home) == npcPlaceTableStruct.getIdentity(place)
                            : npcHandle.worksAt(npcPlaceTableStruct.getConstruct(place).getTags()));
            case INN -> npcPlaceTableStruct.getKind(place) == NpcPlaceKind.INN;
            case COMMONS -> npcPlaceTableStruct.getKind(place) == NpcPlaceKind.COMMONS;
            case CLASS -> npcPlaceBranch.isClassOf(home, place) && npcHouseholdBranch.isKept(
                    npcPlaceBranch.resolveTeacherPlace(place), clockManager.getCalendarDay());
            default -> false;
        };

        return kept && isWithinVisit(worldHandle, home, place);
    }

    boolean isWithinVisit(WorldHandle worldHandle, int home, int place) {

        NpcPlaceTableStruct npcPlaceTableStruct = npcPlaceBranch.getPlaces();

        return npcPlaceBranch.measureBlocks(
                worldHandle, place, npcPlaceTableStruct.getAnchorX(home), npcPlaceTableStruct.getAnchorZ(home))
                <= EntitySetting.NPC_VISIT_REACH_BLOCKS;
    }

    void resolvePlaceSpot(int resident, int place, long identity, Vector3 out) {

        ConstructDwellingStruct constructDwellingStruct = npcPlaceBranch.getPlaces().getDwelling(place);
        int count = constructDwellingStruct.getFloorCellCount();

        npcPlaceBranch.resolveCell(
                npcTableStruct.getEntityInstance(resident).getWorldHandle(),
                npcTableStruct.getHomeChunkCoordinate(resident), place,
                count == 0 ? EngineSetting.INDEX_NOT_FOUND : constructDwellingStruct.getFirstFloorCell()
                        + Math.min(count - 1, (int) (npcLifeBranch.drawBeing(
                                identity, EntitySetting.NPC_HOUSEHOLD_FLOOR_SALT) * count)),
                out);
    }

    // Hold \\

    void hold(int resident) {

        EntityInstance entityInstance = npcTableStruct.getEntityInstance(resident);
        EntityActionHandle entityActionHandle = entityInstance.getEntityActionHandle();

        if (npcTableStruct.getHeldClip(resident) != null && entityActionHandle.getAction() == EntityAction.PERFORM)
            return;

        AnimationClipHandle animationClipHandle = resolveClip(resident, entityInstance);

        npcTableStruct.setHeldClip(resident, animationClipHandle);

        if (animationClipHandle != null)
            entityActionHandle.holdMove(
                    EntityAction.PERFORM, CombatDirection.NEUTRAL, CombatSetting.WEAPON_NONE, animationClipHandle,
                    animationClipHandle.getDuration());
    }

    private AnimationClipHandle resolveClip(int resident, EntityInstance entityInstance) {

        ActivityHandle activityHandle = npcTableStruct.getJourney(resident).getStation().getActivityHandle();

        if (activityHandle != null && activityHandle.hasClip())
            return activityHandle.getClip();

        ItemDefinitionHandle itemDefinitionHandle = npcPossessionBranch.resolveHeldItem(resident);

        return itemDefinitionHandle != null && itemDefinitionHandle.hasInstrument()
                ? instrumentManager.getInstrumentHandleFromInstrumentID(itemDefinitionHandle.getInstrumentID())
                        .getPlayClip(entityInstance.getRaceData().getRigHandle())
                : null;
    }

    void release(int resident) {

        npcTableStruct.getJourney(resident).setFollowed(false);
        npcPossessionBranch.putDown(resident);
        releaseStance(resident);
    }

    void pause(int resident) {

        npcTableStruct.getJourney(resident).setFollowed(false);
        releaseStance(resident);
    }

    void releaseStance(int resident) {

        if (npcTableStruct.getHeldClip(resident) == null)
            return;

        EntityActionHandle entityActionHandle = npcTableStruct.getEntityInstance(resident).getEntityActionHandle();

        if (entityActionHandle.getAction() == EntityAction.PERFORM)
            entityActionHandle.release();

        npcTableStruct.setHeldClip(resident, null);
    }
}
