package application.bootstrap.entitypipeline.npcmanager;

import application.bootstrap.animationpipeline.animation.AnimationClipHandle;
import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.entitypipeline.activity.ActivityHandle;
import application.bootstrap.entitypipeline.activity.ActivityPlace;
import application.bootstrap.entitypipeline.activity.ActivityUse;
import application.bootstrap.entitypipeline.activitymanager.ActivityManager;
import application.bootstrap.entitypipeline.entity.CombatDirection;
import application.bootstrap.entitypipeline.entity.EntityAction;
import application.bootstrap.entitypipeline.entity.EntityActionHandle;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.npc.NpcHandle;
import application.bootstrap.entitypipeline.npc.NpcLedgerStruct;
import application.bootstrap.entitypipeline.npc.NpcPlaceKind;
import application.bootstrap.entitypipeline.npc.NpcPlaceTableStruct;
import application.bootstrap.entitypipeline.npc.NpcTableStruct;
import application.bootstrap.entitypipeline.progression.LifeHandle;
import application.bootstrap.entitypipeline.schedule.ScheduleBlockStruct;
import application.bootstrap.entitypipeline.schedule.ScheduleHandle;
import application.bootstrap.entitypipeline.schedulemanager.ScheduleManager;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import application.bootstrap.musicpipeline.instrumentmanager.InstrumentManager;
import application.bootstrap.worldpipeline.WorldSetting;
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
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.ints.IntArrayList;

class NpcRoutineBranch extends BranchPackage {

    /*
     * The day a calm resident keeps, for NpcManager: what it does and where
     * at any moment is a function of its identity, the world's seed and the
     * clock alone — its schedule, the same whenever it is asked. Its NPC's
     * schedule decides it: in its last days the schedule's deathbed;
     * otherwise the first block that admits it at the hour of its place's
     * day, its place in its household and its age, whose activities draw
     * one for every NPC_ACTIVITY_SLOT_HOURS by its identity and the hours
     * gone, weighed only among those it can keep now — a young child afraid
     * in the night keeping the schedule's night fear in place of the
     * activity it replaces, on the nights its draw says. The activity's
     * place decides where: a spot of where it lives, its bed or a parent's,
     * a point about where it lives, or the workplace, inn or commons its
     * identity draws among those within reach. An activity that asks for a
     * possession by a tag uses the thing of it its household keeps that
     * serves the being, or the one its place names the being for, else one
     * serving no one in particular, as the activity says: resting on it,
     * standing by it, or taking it up into the hand and carrying it to
     * where the activity is kept, a held thing's own clip (an instrument's
     * playing) kept with when the activity names none. Without one, an
     * activity kept on a thing is kept bare where its place stands, and any
     * other is not kept. While loaded the resident lives its schedule as
     * any game's NPC does, never placed by it: it walks there on its own
     * feet, takes the activity up only once it has arrived — settled once
     * onto what it rests on — and walks back whenever it finds itself away,
     * so whatever is watched moves smoothly. arrive() stands a resident
     * coming into the world where its day has it now, on the ground the
     * world generated there, and resync() stands one no player sees there
     * again once it has strayed, so what was held up while watched meets
     * its formula unseen. A resident whose NPC keeps no schedule wanders
     * about its spot.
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
    private NpcPossessionBranch npcPossessionBranch;
    private NpcSteerBranch npcSteerBranch;
    private InstrumentManager instrumentManager;

    // Scratch — the target resolved last, and whether it is a thing used, which, how near it is reached and the way
    // its length runs
    private Vector3 targetScratch;
    private Vector3 facingScratch;
    private boolean usingThing;
    private int usedEntry;
    private float usedReach;
    private Vector3 offsetScratch;

    // Base \\

    @Override
    protected void create() {

        // Scratch
        this.targetScratch = new Vector3();
        this.facingScratch = new Vector3();
        this.offsetScratch = new Vector3();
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
        this.npcPossessionBranch = get(NpcPossessionBranch.class);
        this.npcSteerBranch = get(NpcSteerBranch.class);
        this.instrumentManager = get(InstrumentManager.class);
    }

    // Keep \\

    // The resident keeps its day this frame as any game's NPC keeps a schedule: it walks to where its activity is
    // kept, never in the activity's stance, and only once there takes it up — resting on its thing, turning to it or
    // taking it into the hand — and holds the activity's stance; whenever it finds itself away from there it lets the
    // stance go and walks back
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

        if (activity.isWandering() && !usingThing) {
            releaseStance(resident);
            npcWanderBranch.wanderAbout(
                    resident, targetScratch.x, targetScratch.y, targetScratch.z,
                    residents.getNpcHandle(resident).getWanderBlocks(), deltaTime);
            return;
        }

        float reach = resolveReach();
        EntityInstance entity = residents.getEntityInstance(resident);
        long homeChunk = residents.getHomeChunkCoordinate(resident);

        if (!isTargeted(resident, targetScratch) || (!residents.isWalking(resident)
                && !isWithin(entity, homeChunk, targetScratch, reach + EngineSetting.NPC_ACTIVITY_STRAY_BLOCKS)))
            approach(resident, targetScratch);

        if (residents.isWalking(resident)) {
            npcWanderBranch.walkTo(resident, targetScratch.y, reach, deltaTime);
            return;
        }

        if (usingThing && !use(resident, entity, homeChunk, activity))
            return;

        hold(resident, resolveClip(resident, activity));
    }

    // The resident sets out for a target, its stance let go so it walks on its own feet
    private void approach(int resident, Vector3 target) {
        releaseStance(resident);
        residents.beginWalk(resident, target.x, target.z);
    }

    // How near the target the resident must come: the thing's reach while it walks to a thing, else arrival
    private float resolveReach() {
        return usingThing ? usedReach : EngineSetting.NPC_ACTIVITY_ARRIVE_BLOCKS;
    }

    // The thing an activity uses, once reached: rested on and lain along, turned to, or taken up into the hand —
    // false while it is only being taken up
    private boolean use(int resident, EntityInstance entity, long homeChunk, ActivityHandle activity) {
        return switch (activity.getUse()) {
            case ON -> settle(resident, entity, homeChunk);
            case BESIDE -> {
                npcSteerBranch.face(entity, homeChunk, targetScratch.x, targetScratch.y, targetScratch.z);
                yield true;
            }
            case HAND -> {
                npcPossessionBranch.takeUp(resident, usedEntry);
                yield false;
            }
        };
    }

    // The being set on the thing it rests on once, as it sits or lies down, and turned along its length — never again
    // while it holds the stance, so nothing pulls it back each frame
    private boolean settle(int resident, EntityInstance entity, long homeChunk) {

        if (residents.getHeldClip(resident) != null)
            return true;

        npcSteerBranch.resolveOffset(
                entity, homeChunk, targetScratch.x, targetScratch.y, targetScratch.z, offsetScratch);

        if (offsetScratch.x * offsetScratch.x + offsetScratch.z * offsetScratch.z
                > EngineSetting.NPC_POSSESSION_REST_BLOCKS * EngineSetting.NPC_POSSESSION_REST_BLOCKS)
            standAt(resident, entity, targetScratch, false);

        entity.getEntityInputHandle().setFacingDirection(facingScratch.x, facingScratch.y, facingScratch.z);

        return true;
    }

    // True when the being stands within a reach of a point in its home chunk's frame, along the ground
    private boolean isWithin(EntityInstance entity, long homeChunk, Vector3 point, float reach) {

        npcSteerBranch.resolveOffset(entity, homeChunk, point.x, point.y, point.z, offsetScratch);

        return offsetScratch.x * offsetScratch.x + offsetScratch.z * offsetScratch.z <= reach * reach;
    }

    // The clip the activity is kept with: its own, else the play of the instrument held for it on the being's rig,
    // else none
    private AnimationClipHandle resolveClip(int resident, ActivityHandle activity) {

        if (activity.hasClip())
            return activity.getClip();

        ItemDefinitionHandle held = npcPossessionBranch.resolveHeldItem(resident);

        if (held == null || !held.hasInstrument())
            return null;

        return instrumentManager.getInstrumentHandleFromInstrumentID(held.getInstrumentID()).getPlayClip(
                residents.getEntityInstance(resident).getRaceData().getRigHandle());
    }

    // Arrive \\

    // A resident coming into the world stood where its day has it now, its activity taken up there
    void arrive(int resident) {

        ActivityHandle activity = resolveActivity(resident);

        if (activity == null || !resolveTarget(resident, activity, targetScratch))
            return;

        if (usingThing && activity.getUse() != ActivityUse.ON && !resolvePlace(resident, activity, targetScratch))
            return;

        boolean resting = usingThing && activity.getUse() == ActivityUse.ON;

        if (!standAt(resident, residents.getEntityInstance(resident), targetScratch, !resting))
            return;

        residents.setActivityID(resident, activity.getActivityID());
        residents.beginWalk(resident, targetScratch.x, targetScratch.z);
        residents.endWalk(resident);
    }

    // A resident no player sees, strayed further from where its day has it now than NPC_RESYNC_BLOCKS — held up on
    // the way while it was watched — stood there, as it would come into the world now, its thing set back and its
    // stance let go first
    void resync(int resident) {

        ActivityHandle activity = resolveActivity(resident);

        if (activity == null || !resolveTarget(resident, activity, targetScratch))
            return;

        float reach = activity.isWandering() && !usingThing
                ? residents.getNpcHandle(resident).getWanderBlocks()
                : resolveReach();

        if (isWithin(residents.getEntityInstance(resident), residents.getHomeChunkCoordinate(resident),
                targetScratch, reach + EngineSetting.NPC_RESYNC_BLOCKS))
            return;

        release(resident);
        arrive(resident);
    }

    // The being stood with its feet at a point in its home chunk's frame — on the ground the world generated nearest
    // it when grounded, so it never stands in the air or in a wall — false, leaving it where it is, when no ground is
    // known there yet
    private boolean standAt(int resident, EntityInstance entity, Vector3 point, boolean grounded) {

        long homeChunk = residents.getHomeChunkCoordinate(resident);
        float y = point.y;

        if (grounded) {

            int ground = npcSteerBranch.findGround(entity.getWorldHandle(), homeChunk, point.x, point.y, point.z);

            if (ground == EngineSetting.INDEX_NOT_FOUND)
                return false;

            y = ground;
        }

        Vector3 size = entity.getSize();

        entity.setLocation(
                entity.getWorldPositionStruct().getPosition().set(
                        point.x - size.x * 0.5f, y, point.z - size.z * 0.5f),
                homeChunk);
        WorldPositionUtility.settleChunk(entity.getWorldHandle(), entity.getWorldPositionStruct());

        return true;
    }

    // The activity let go: what of its household's the being holds set back where it stood, and its stance let go
    void release(int resident) {
        npcPossessionBranch.putDown(resident);
        releaseStance(resident);
    }

    // The activity's stance let go, so the being stands free
    private void releaseStance(int resident) {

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
            releaseStance(resident);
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

            short activityID = drawActivity(
                    resident, block, npcLifeBranch.drawAt(identity, EngineSetting.NPC_ACTIVITY_SALT + i, slot));

            if (activityID == EngineSetting.REGISTRY_RESERVED_ID)
                return null;

            if (schedule.hasFear() && activityID == schedule.getFearReplacesActivityID()
                    && ageYears <= schedule.getFearAgeMaxYears()
                    && npcLifeBranch.drawAt(identity, EngineSetting.NPC_ACTIVITY_FEAR_SALT, (long) Math.floor(day))
                            < schedule.getFearChance())
                activityID = schedule.getFearActivityID();

            return activityManager.getActivityHandleFromActivityID(activityID);
        }

        return null;
    }

    // One of a block's activities drawn by its weight among those the resident can keep now, so a thing its
    // household lacks, or another holds, turns its day to the rest — the reserved ID when it can keep none
    private short drawActivity(int resident, ScheduleBlockStruct block, float roll) {

        short[] activityIDs = block.getActivityIDs();
        float[] cumulative = block.getCumulativeWeights();
        float total = 0f;

        for (int i = 0; i < activityIDs.length; i++)
            if (canKeep(resident, activityIDs[i]))
                total += resolveWeight(cumulative, i);

        float left = roll * total;

        for (int i = 0; i < activityIDs.length; i++) {

            if (!canKeep(resident, activityIDs[i]))
                continue;

            left -= resolveWeight(cumulative, i);

            if (left < 0f)
                return activityIDs[i];
        }

        return EngineSetting.REGISTRY_RESERVED_ID;
    }

    // True when the resident can keep an activity now: it asks for no thing, keeps it bare without one, holds the
    // thing already or its household has one standing free for it
    private boolean canKeep(int resident, short activityID) {

        ActivityHandle activity = activityManager.getActivityHandleFromActivityID(activityID);

        if (!activity.usesPossession() || activity.getUse() == ActivityUse.ON)
            return true;

        short tagID = activity.getUsesTagID();
        long identity = residents.getEntityInstance(resident).getConductHandle().getIdentity();
        long seeker = activity.getPlace() == ActivityPlace.PARENTS_BED ? resolveParent(resident, identity) : identity;

        return npcPossessionBranch.isHolding(resident, tagID)
                || npcPossessionBranch.findUsed(resident, seeker, tagID) != NpcLedgerStruct.NONE;
    }

    private static float resolveWeight(float[] cumulative, int index) {
        return index == 0 ? cumulative[0] : cumulative[index] - cumulative[index - 1];
    }

    // Place \\

    // Where an activity is kept now, in the frame of the resident's home chunk, written to out: the thing it uses
    // while that is still to be reached, else its place — false when it can be kept nowhere
    private boolean resolveTarget(int resident, ActivityHandle activity, Vector3 out) {

        this.usingThing = false;

        if (!activity.usesPossession())
            return resolvePlace(resident, activity, out);

        if (resolveThing(resident, activity, out))
            return usingThing || resolvePlace(resident, activity, out);

        return activity.getUse() == ActivityUse.ON && resolvePlace(resident, activity, out);
    }

    // The thing an activity asks for: true when the being holds it already, or when one is found, written to out as
    // where it is used — the one serving the being its place names, else one serving no one in particular
    private boolean resolveThing(int resident, ActivityHandle activity, Vector3 out) {

        short tagID = activity.getUsesTagID();

        if (activity.getUse() == ActivityUse.HAND && npcPossessionBranch.isHolding(resident, tagID))
            return true;

        long identity = residents.getEntityInstance(resident).getConductHandle().getIdentity();
        long seeker = activity.getPlace() == ActivityPlace.PARENTS_BED ? resolveParent(resident, identity) : identity;
        int entry = npcPossessionBranch.findUsed(resident, seeker, tagID);

        if (entry == NpcLedgerStruct.NONE)
            return false;

        this.usingThing = true;
        this.usedEntry = entry;
        this.usedReach = npcPossessionBranch.resolveUse(resident, entry, activity.getUse(), out, facingScratch);

        return true;
    }

    // Where an activity's place stands, in the frame of the resident's home chunk, written to out; false when no such
    // place stands within reach
    private boolean resolvePlace(int resident, ActivityHandle activity, Vector3 out) {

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
        out.x += (float) WorldSetting.BLOCK_CENTER_OFFSET;
        out.z += (float) WorldSetting.BLOCK_CENTER_OFFSET;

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
                        + WorldSetting.BLOCK_CENTER_OFFSET),
                blockY,
                (float) (WorldWrapUtility.wrappedBlockDeltaZ(entity.getWorldHandle(), blockZ,
                        (long) Coordinate2Long.unpackY(homeChunk) * EngineSetting.CHUNK_SIZE)
                        + WorldSetting.BLOCK_CENTER_OFFSET));
    }
}
