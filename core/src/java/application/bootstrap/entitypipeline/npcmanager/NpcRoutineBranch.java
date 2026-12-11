package application.bootstrap.entitypipeline.npcmanager;

import application.bootstrap.animationpipeline.animation.AnimationClipHandle;
import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.entitypipeline.activity.ActivityHandle;
import application.bootstrap.entitypipeline.activity.ActivityPlace;
import application.bootstrap.entitypipeline.activitymanager.ActivityManager;
import application.bootstrap.entitypipeline.entity.CombatDirection;
import application.bootstrap.entitypipeline.entity.EntityAction;
import application.bootstrap.entitypipeline.entity.EntityActionHandle;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.npc.NpcHandle;
import application.bootstrap.entitypipeline.npc.NpcPlaceKind;
import application.bootstrap.entitypipeline.npc.NpcPlaceTableStruct;
import application.bootstrap.entitypipeline.npc.NpcTableStruct;
import application.bootstrap.entitypipeline.progression.LifeHandle;
import application.bootstrap.entitypipeline.schedule.ScheduleBlockStruct;
import application.bootstrap.entitypipeline.schedule.ScheduleHandle;
import application.bootstrap.entitypipeline.schedulemanager.ScheduleManager;
import application.bootstrap.worldpipeline.chunk.ChunkInstance;
import application.bootstrap.worldpipeline.construct.ConstructHandle;
import application.bootstrap.worldpipeline.util.ConstructPlacementUtility;
import application.bootstrap.worldpipeline.util.WorldPositionUtility;
import application.bootstrap.worldpipeline.util.WorldWrapUtility;
import application.bootstrap.worldpipeline.worldspawn.WorldSpawnStruct;
import application.bootstrap.worldpipeline.worldstreammanager.WorldStreamManager;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.extras.Coordinate2Long;
import engine.util.mathematics.extras.WeightedTableUtility;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.ints.IntArrayList;

class NpcRoutineBranch extends BranchPackage {

    /*
     * The day a calm resident keeps, for NpcManager, a function of its
     * identity, the world's seed and the clock alone, so the same being does
     * the same thing in the same place at the same time whenever it is
     * watched. Its NPC's schedule decides it: in its last days the schedule's
     * deathbed; otherwise the first block that admits it at the hour of its
     * place's day, its place in its household and its age, whose activities
     * draw one for every NPC_ACTIVITY_SLOT_HOURS by its identity and the
     * hours gone — a young child afraid in the night keeping the schedule's
     * night fear in place of the activity it replaces, on the nights its
     * draw says. The activity's place decides where: a spot of where it
     * lives, its bed or a parent's, a point about where it lives, or the
     * workplace, inn or commons its identity draws among those within reach.
     * The resident walks there, then keeps the activity: walking between
     * points about it, or standing in the activity's stance with its clip
     * for as long as the activity lasts. A resident whose NPC keeps no
     * schedule wanders about its spot. arrive() stands a resident coming
     * into the world where its day has it now.
     */

    // Internal
    private NpcTableStruct residents;
    private ClockManager clockManager;
    private WorldStreamManager worldStreamManager;
    private ActivityManager activityManager;
    private ScheduleManager scheduleManager;
    private NpcManager npcManager;
    private NpcLifeBranch npcLifeBranch;
    private NpcWanderBranch npcWanderBranch;
    private NpcPlaceBranch npcPlaceBranch;
    private NpcHouseholdBranch npcHouseholdBranch;

    // Scratch
    private Vector3 targetScratch;

    // Base \\

    @Override
    protected void create() {

        // Scratch
        this.targetScratch = new Vector3();
    }

    @Override
    protected void get() {

        // Internal
        this.residents = get(NpcManager.class).getResidents();
        this.clockManager = get(ClockManager.class);
        this.worldStreamManager = get(WorldStreamManager.class);
        this.activityManager = get(ActivityManager.class);
        this.scheduleManager = get(ScheduleManager.class);
        this.npcManager = get(NpcManager.class);
        this.npcLifeBranch = get(NpcLifeBranch.class);
        this.npcWanderBranch = get(NpcWanderBranch.class);
        this.npcPlaceBranch = get(NpcPlaceBranch.class);
        this.npcHouseholdBranch = get(NpcHouseholdBranch.class);
    }

    // Keep \\

    // The resident keeps its day this frame: walking to where its activity is kept, then keeping it there
    void keep(int resident, float deltaTime) {

        ActivityHandle activity = resolveActivity(resident);

        if (activity == null || !resolveTarget(resident, activity, targetScratch)) {
            release(resident);
            npcWanderBranch.wander(resident, deltaTime);
            return;
        }

        if (activity.getActivityID() != residents.getActivityID(resident)) {
            residents.setActivityID(resident, activity.getActivityID());
            residents.setWanderWindow(resident, Long.MIN_VALUE);
            residents.endWalk(resident);
            release(resident);
        }

        if (activity.isWandering()) {
            release(resident);
            npcWanderBranch.wanderAbout(
                    resident, targetScratch.x, targetScratch.y, targetScratch.z,
                    residents.getNpcHandle(resident).getWanderBlocks(), deltaTime);
            return;
        }

        if (!isTargeted(resident, targetScratch)) {
            release(resident);
            residents.beginWalk(resident, targetScratch.x, targetScratch.z);
        }

        if (residents.isWalking(resident)) {
            npcWanderBranch.walkTo(resident, targetScratch.y, EngineSetting.NPC_ACTIVITY_ARRIVE_BLOCKS, deltaTime);
            return;
        }

        hold(resident, activity.getClip());
    }

    // A resident coming into the world stood where its day has it now, its activity taken up there
    void arrive(int resident) {

        ActivityHandle activity = resolveActivity(resident);

        if (activity == null || !resolveTarget(resident, activity, targetScratch))
            return;

        EntityInstance entity = residents.getEntityInstance(resident);
        Vector3 size = entity.getSize();

        residents.setActivityID(resident, activity.getActivityID());
        residents.beginWalk(resident, targetScratch.x, targetScratch.z);
        residents.endWalk(resident);
        entity.setLocation(
                entity.getWorldPositionStruct().getPosition().set(
                        targetScratch.x - size.x * 0.5f, targetScratch.y, targetScratch.z - size.z * 0.5f),
                residents.getHomeChunkCoordinate(resident));
        WorldPositionUtility.settleChunk(entity.getWorldHandle(), entity.getWorldPositionStruct());
    }

    // The activity's stance let go, so the being stands free
    void release(int resident) {

        if (residents.getHeldClip(resident) == null)
            return;

        EntityActionHandle actionHandle = residents.getEntityInstance(resident).getEntityActionHandle();

        if (actionHandle.getAction() == EntityAction.PERFORM)
            actionHandle.release();

        residents.setHeldClip(resident, null);
    }

    // The activity's stance held with its clip, raised again whenever something else took the hands
    private void hold(int resident, AnimationClipHandle clip) {

        if (clip == null) {
            release(resident);
            return;
        }

        EntityActionHandle actionHandle = residents.getEntityInstance(resident).getEntityActionHandle();

        if (residents.getHeldClip(resident) == clip && actionHandle.getAction() == EntityAction.PERFORM)
            return;

        actionHandle.holdMove(
                EntityAction.PERFORM, CombatDirection.NEUTRAL, EngineSetting.WEAPON_NONE, clip, clip.getDuration());
        residents.setHeldClip(resident, clip);
    }

    // True when the resident already walks to, or stands at, a target
    private boolean isTargeted(int resident, Vector3 target) {
        return Math.abs(residents.getTargetX(resident) - target.x) < EngineSetting.NPC_ACTIVITY_ARRIVE_BLOCKS
                && Math.abs(residents.getTargetZ(resident) - target.z) < EngineSetting.NPC_ACTIVITY_ARRIVE_BLOCKS;
    }

    // Activity \\

    // The activity the resident keeps now, none when its NPC keeps no schedule or no block of it admits the resident
    private ActivityHandle resolveActivity(int resident) {

        NpcHandle npcHandle = residents.getNpcHandle(resident);

        if (!npcHandle.hasSchedule())
            return null;

        ScheduleHandle schedule = scheduleManager.getScheduleHandleFromScheduleID(npcHandle.getScheduleID());
        EntityInstance entity = residents.getEntityInstance(resident);
        LifeHandle lifeHandle = entity.getLifeHandle();
        long identity = entity.getConductHandle().getIdentity();
        double day = clockManager.getCalendarDay();
        float ageYears = (float) lifeHandle.resolveAgeYears(day, clockManager.getDaysPerYear());

        if (schedule.hasDeathbed() && lifeHandle.isKnown()
                && lifeHandle.getDeathDay() - day < schedule.getDeathbedDays())
            return activityManager.getActivityHandleFromActivityID(schedule.getDeathbedActivityID());

        int hoursPerDay = clockManager.getCalendarHandle().getHoursPerDay();
        float hour = (float) (clockManager.computeLocalTimeOfDay(
                entity.getWorldHandle(), residents.getHomeChunkCoordinate(resident)) * hoursPerDay);
        long slot = (long) Math.floor(day * hoursPerDay / EngineSetting.NPC_ACTIVITY_SLOT_HOURS);
        ScheduleBlockStruct[] blocks = schedule.getBlocks();

        for (int i = 0; i < blocks.length; i++) {

            ScheduleBlockStruct block = blocks[i];

            if (!block.admits(hour, residents.getRole(resident), ageYears))
                continue;

            short activityID = block.getActivityIDs()[WeightedTableUtility.pick(
                    block.getCumulativeWeights(),
                    npcLifeBranch.drawAt(identity, EngineSetting.NPC_ACTIVITY_SALT + i, slot))];

            if (schedule.hasFear() && activityID == schedule.getFearReplacesActivityID()
                    && ageYears <= schedule.getFearAgeMaxYears()
                    && npcLifeBranch.drawAt(identity, EngineSetting.NPC_ACTIVITY_FEAR_SALT, (long) Math.floor(day))
                            < schedule.getFearChance())
                activityID = schedule.getFearActivityID();

            return activityManager.getActivityHandleFromActivityID(activityID);
        }

        return null;
    }

    // Place \\

    // Where an activity is kept, in the frame of the resident's home chunk, written to out; false when no such place
    // stands within reach
    private boolean resolveTarget(int resident, ActivityHandle activity, Vector3 out) {

        ActivityPlace place = activity.getPlace();
        long identity = residents.getEntityInstance(resident).getConductHandle().getIdentity();

        return switch (place) {
            case HOME, ABOUT -> resolveHome(resident, out);
            case BED -> resolveBed(resident, identity, out);
            case PARENTS_BED -> resolveBed(resident, resolveParent(resident, identity), out);
            case WORK, INN, COMMONS -> resolveVisited(resident, place, identity, out);
        };
    }

    // One of the two who bore the resident, the resident itself when it knows neither
    private long resolveParent(int resident, long identity) {

        long parent = residents.getParentIdentity(resident);

        return parent != EngineSetting.IDENTITY_NONE ? parent : identity;
    }

    private boolean resolveHome(int resident, Vector3 out) {
        out.set(residents.getHomeX(resident), residents.getHomeY(resident), residents.getHomeZ(resident));
        return true;
    }

    // The spot an identity sleeps at in the place the resident lives at, or its own spot where it lives at none
    private boolean resolveBed(int resident, long sleeper, Vector3 out) {

        WorldSpawnStruct spawn = residents.getWorldSpawnStruct(resident);
        ChunkInstance chunk = worldStreamManager.getChunkInstance(residents.getHomeChunkCoordinate(resident));

        if (!spawn.isHome() || chunk == null)
            return resolveHome(resident, out);

        npcManager.resolveSpot(chunk, spawn, sleeper, EngineSetting.NPC_BED_SALT, out);
        out.x += (float) EngineSetting.BLOCK_CENTER_OFFSET;
        out.z += (float) EngineSetting.BLOCK_CENTER_OFFSET;

        return true;
    }

    // The workplace, inn or commons the resident's identity draws among those within reach of where it lives
    private boolean resolveVisited(int resident, ActivityPlace activityPlace, long identity, Vector3 out) {

        NpcPlaceTableStruct places = npcPlaceBranch.getPlaces();
        int home = places.find(residents.getHomeIdentity(resident));

        if (home == NpcPlaceTableStruct.NONE)
            return false;

        IntArrayList near = npcHouseholdBranch.resolveNear(home);
        NpcHandle npcHandle = residents.getNpcHandle(resident);
        int count = 0;

        for (int i = 0; i < near.size(); i++)
            if (isVisited(places, near.getInt(i), activityPlace, npcHandle))
                count++;

        if (count == 0)
            return false;

        long salt = activityPlace == ActivityPlace.WORK
                ? EngineSetting.NPC_WORKPLACE_SALT
                : EngineSetting.NPC_HAUNT_SALT;
        int chosen = Math.min(count - 1, (int) (npcLifeBranch.draw(identity, salt + activityPlace.ordinal()) * count));

        for (int i = 0; i < near.size(); i++) {

            int place = near.getInt(i);

            if (!isVisited(places, place, activityPlace, npcHandle))
                continue;

            if (chosen-- == 0) {
                resolvePlaceSpot(resident, places, place, identity, out);
                return true;
            }
        }

        return false;
    }

    // True when a place is the kind an activity is kept at: one the resident's NPC works at, an inn, a commons
    private static boolean isVisited(
            NpcPlaceTableStruct places,
            int place,
            ActivityPlace activityPlace,
            NpcHandle npcHandle) {
        return switch (activityPlace) {
            case WORK -> npcHandle.worksAt(places.getConstruct(place).getTags());
            case INN -> places.getKind(place) == NpcPlaceKind.INN;
            case COMMONS -> places.getKind(place) == NpcPlaceKind.COMMONS;
            default -> false;
        };
    }

    // A floor cell of a place the identity draws, or its anchor when it has none, in the resident's home chunk frame
    private void resolvePlaceSpot(int resident, NpcPlaceTableStruct places, int place, long identity, Vector3 out) {

        ConstructHandle construct = places.getConstruct(place);
        int count = construct.getFloorCellCount();
        int turns = places.getTurns(place);
        long blockX = places.getAnchorX(place);
        long blockZ = places.getAnchorZ(place);
        int blockY = places.getAnchorY(place);

        if (count > 0) {

            int cell = Math.min(count - 1, (int) (npcLifeBranch.drawBeing(
                    identity, EngineSetting.NPC_HOUSEHOLD_FLOOR_SALT) * count));
            int cellX = construct.getFloorCellX(cell);
            int cellZ = construct.getFloorCellZ(cell);

            blockX += ConstructPlacementUtility.rotateX(cellX, cellZ, turns);
            blockZ += ConstructPlacementUtility.rotateZ(cellX, cellZ, turns);
            blockY += construct.getFloorCellY(cell);
        }

        long homeChunk = residents.getHomeChunkCoordinate(resident);
        EntityInstance entity = residents.getEntityInstance(resident);

        out.set(
                (float) (WorldWrapUtility.wrappedBlockDeltaX(entity.getWorldHandle(), blockX,
                        (long) Coordinate2Long.unpackX(homeChunk) * EngineSetting.CHUNK_SIZE)
                        + EngineSetting.BLOCK_CENTER_OFFSET),
                blockY,
                (float) (WorldWrapUtility.wrappedBlockDeltaZ(entity.getWorldHandle(), blockZ,
                        (long) Coordinate2Long.unpackY(homeChunk) * EngineSetting.CHUNK_SIZE)
                        + EngineSetting.BLOCK_CENTER_OFFSET));
    }
}
