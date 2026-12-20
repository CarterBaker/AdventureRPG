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
import application.bootstrap.entitypipeline.npc.NpcPlaceKind;
import application.bootstrap.entitypipeline.npc.NpcPlaceTableStruct;
import application.bootstrap.entitypipeline.npc.NpcTableStruct;
import application.bootstrap.entitypipeline.progression.LifeHandle;
import application.bootstrap.entitypipeline.schedule.ScheduleBlockStruct;
import application.bootstrap.entitypipeline.schedule.ScheduleHandle;
import application.bootstrap.entitypipeline.schedulemanager.ScheduleManager;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import application.bootstrap.musicpipeline.instrumentmanager.InstrumentManager;
import application.bootstrap.progressionpipeline.ProgressionSetting;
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
    private NpcTableStruct npcTableStruct;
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

    // Scratch
    private Vector3 targetScratch;
    private Vector3 facingScratch;
    private boolean usingThing;
    private int usedEntry;
    private float usedReach;
    private Vector3 offsetScratch;

    // Internal \\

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
        this.npcTableStruct = get(NpcManager.class).getResidents();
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

    void keep(int resident, float deltaTime) {

        ActivityHandle activityHandle = resolveActivity(resident);

        if (activityHandle == null || !resolveTarget(resident, activityHandle, targetScratch)) {
            release(resident);
            npcWanderBranch.wander(resident, deltaTime);
            return;
        }

        if (activityHandle.getActivityID() != npcTableStruct.getActivityID(resident)) {
            npcTableStruct.setActivityID(resident, activityHandle.getActivityID());
            npcTableStruct.setWanderWindow(resident, Long.MIN_VALUE);
            npcTableStruct.endWalk(resident);
            release(resident);
        }

        if (activityHandle.isWandering() && !usingThing) {
            releaseStance(resident);
            npcWanderBranch.wanderAbout(
                    resident, targetScratch.x, targetScratch.y, targetScratch.z,
                    npcTableStruct.getNpcHandle(resident).getWanderBlocks(), deltaTime);
            return;
        }

        float reach = resolveReach();
        EntityInstance entityInstance = npcTableStruct.getEntityInstance(resident);
        long homeChunk = npcTableStruct.getHomeChunkCoordinate(resident);

        if (!isTargeted(resident, targetScratch) || (!npcTableStruct.isWalking(resident)
                && !isWithin(entityInstance, homeChunk, targetScratch, reach
                + EntitySetting.NPC_ACTIVITY_STRAY_BLOCKS)))
            approach(resident, targetScratch);

        if (npcTableStruct.isWalking(resident)) {
            npcWanderBranch.walkTo(resident, targetScratch.y, reach, deltaTime);
            return;
        }

        if (usingThing && !use(resident, entityInstance, homeChunk, activityHandle))
            return;

        hold(resident, resolveClip(resident, activityHandle));
    }

    private void approach(int resident, Vector3 target) {

        releaseStance(resident);
        npcTableStruct.beginWalk(resident, target.x, target.z);
    }

    private float resolveReach() {
        return usingThing ? usedReach : EntitySetting.NPC_ACTIVITY_ARRIVE_BLOCKS;
    }

    private boolean use(int resident, EntityInstance entityInstance, long homeChunk, ActivityHandle activityHandle) {
        return switch (activityHandle.getUse()) {
            case ON -> settle(resident, entityInstance, homeChunk);
            case BESIDE -> {
                npcSteerBranch.face(entityInstance, homeChunk, targetScratch.x, targetScratch.y, targetScratch.z);

                yield true;
            }
            case HAND -> {
                npcPossessionBranch.takeUp(resident, usedEntry);

                yield false;
            }
        };
    }

    private boolean settle(int resident, EntityInstance entityInstance, long homeChunk) {

        if (npcTableStruct.getHeldClip(resident) != null)
            return true;

        npcSteerBranch.resolveOffset(
                entityInstance, homeChunk, targetScratch.x, targetScratch.y, targetScratch.z, offsetScratch);

        if (offsetScratch.x * offsetScratch.x + offsetScratch.z * offsetScratch.z
                > EntitySetting.NPC_POSSESSION_REST_BLOCKS * EntitySetting.NPC_POSSESSION_REST_BLOCKS)
            standAt(resident, entityInstance, targetScratch, false);

        entityInstance.getEntityInputHandle().setFacingDirection(facingScratch.x, facingScratch.y, facingScratch.z);

        return true;
    }

    private boolean isWithin(EntityInstance entityInstance, long homeChunk, Vector3 point, float reach) {

        npcSteerBranch.resolveOffset(entityInstance, homeChunk, point.x, point.y, point.z, offsetScratch);

        return offsetScratch.x * offsetScratch.x + offsetScratch.z * offsetScratch.z <= reach * reach;
    }

    private AnimationClipHandle resolveClip(int resident, ActivityHandle activityHandle) {

        if (activityHandle.hasClip())
            return activityHandle.getClip();

        ItemDefinitionHandle itemDefinitionHandle = npcPossessionBranch.resolveHeldItem(resident);

        if (itemDefinitionHandle == null || !itemDefinitionHandle.hasInstrument())
            return null;

        return instrumentManager.getInstrumentHandleFromInstrumentID(
                itemDefinitionHandle.getInstrumentID()).getPlayClip(
                npcTableStruct.getEntityInstance(resident).getRaceData().getRigHandle());
    }

    // Arrive \\

    void arrive(int resident) {

        ActivityHandle activityHandle = resolveActivity(resident);

        if (activityHandle == null || !resolveTarget(resident, activityHandle, targetScratch))
            return;

        if (usingThing && activityHandle.getUse() != ActivityUse.ON
                && !resolvePlace(resident, activityHandle, targetScratch))
            return;

        boolean resting = usingThing && activityHandle.getUse() == ActivityUse.ON;

        if (!standAt(resident, npcTableStruct.getEntityInstance(resident), targetScratch, !resting))
            return;

        npcTableStruct.setActivityID(resident, activityHandle.getActivityID());
        npcTableStruct.beginWalk(resident, targetScratch.x, targetScratch.z);
        npcTableStruct.endWalk(resident);
    }

    void resync(int resident) {

        ActivityHandle activityHandle = resolveActivity(resident);

        if (activityHandle == null || !resolveTarget(resident, activityHandle, targetScratch))
            return;

        float reach = activityHandle.isWandering() && !usingThing
                ? npcTableStruct.getNpcHandle(resident).getWanderBlocks()
                : resolveReach();

        if (isWithin(npcTableStruct.getEntityInstance(resident), npcTableStruct.getHomeChunkCoordinate(resident),
                targetScratch, reach + EntitySetting.NPC_RESYNC_BLOCKS))
            return;

        release(resident);
        arrive(resident);
    }

    private boolean standAt(int resident, EntityInstance entityInstance, Vector3 point, boolean grounded) {

        long homeChunk = npcTableStruct.getHomeChunkCoordinate(resident);
        float y = point.y;

        if (grounded) {

            int ground = npcSteerBranch.findGround(entityInstance.getWorldHandle(), homeChunk, point.x, point.y,
                    point.z);

            if (ground == EngineSetting.INDEX_NOT_FOUND)
                return false;

            y = ground;
        }

        Vector3 size = entityInstance.getSize();

        entityInstance.setLocation(
                entityInstance.getWorldPositionStruct().getPosition().set(
                        point.x - size.x * EngineSetting.HALF, y, point.z - size.z * EngineSetting.HALF),
                homeChunk);
        WorldPositionUtility.settleChunk(entityInstance.getWorldHandle(), entityInstance.getWorldPositionStruct());

        return true;
    }

    void release(int resident) {

        npcPossessionBranch.putDown(resident);
        releaseStance(resident);
    }

    private void releaseStance(int resident) {

        if (npcTableStruct.getHeldClip(resident) == null)
            return;

        EntityActionHandle entityActionHandle = npcTableStruct.getEntityInstance(resident).getEntityActionHandle();

        if (entityActionHandle.getAction() == EntityAction.PERFORM)
            entityActionHandle.release();

        npcTableStruct.setHeldClip(resident, null);
    }

    private void hold(int resident, AnimationClipHandle animationClipHandle) {

        if (animationClipHandle == null) {
            releaseStance(resident);
            return;
        }

        EntityActionHandle entityActionHandle = npcTableStruct.getEntityInstance(resident).getEntityActionHandle();

        if (npcTableStruct.getHeldClip(resident) == animationClipHandle
                && entityActionHandle.getAction() == EntityAction.PERFORM)
            return;

        entityActionHandle.holdMove(
                EntityAction.PERFORM, CombatDirection.NEUTRAL, CombatSetting.WEAPON_NONE, animationClipHandle,
                animationClipHandle.getDuration());
        npcTableStruct.setHeldClip(resident, animationClipHandle);
    }

    private boolean isTargeted(int resident, Vector3 target) {
        return Math.abs(npcTableStruct.getTargetX(resident) - target.x) < EntitySetting.NPC_ACTIVITY_ARRIVE_BLOCKS
                && Math.abs(npcTableStruct.getTargetZ(resident) - target.z) < EntitySetting.NPC_ACTIVITY_ARRIVE_BLOCKS;
    }

    // Activity \\

    private ActivityHandle resolveActivity(int resident) {

        NpcHandle npcHandle = npcTableStruct.getNpcHandle(resident);

        if (!npcHandle.hasSchedule())
            return null;

        ScheduleHandle scheduleHandle = scheduleManager.getScheduleHandleFromScheduleID(npcHandle.getScheduleID());
        EntityInstance entityInstance = npcTableStruct.getEntityInstance(resident);
        LifeHandle lifeHandle = entityInstance.getLifeHandle();
        long identity = entityInstance.getConductHandle().getIdentity();
        double day = clockManager.getCalendarDay();
        float ageYears = (float) lifeHandle.resolveAgeYears(day, clockManager.getDaysPerYear());

        if (scheduleHandle.hasDeathbed() && lifeHandle.isKnown()
                && lifeHandle.getDeathDay() - day < scheduleHandle.getDeathbedDays())
            return activityManager.getActivityHandleFromActivityID(scheduleHandle.getDeathbedActivityID());

        int hoursPerDay = clockManager.getCalendarHandle().getHoursPerDay();
        float hour = (float) (clockManager.computeLocalTimeOfDay(
                entityInstance.getWorldHandle(), npcTableStruct.getHomeChunkCoordinate(resident)) * hoursPerDay);
        long slot = (long) Math.floor(day * hoursPerDay / EntitySetting.NPC_ACTIVITY_SLOT_HOURS);
        ScheduleBlockStruct[] blocks = scheduleHandle.getBlocks();

        for (int i = 0; i < blocks.length; i++) {

            ScheduleBlockStruct scheduleBlockStruct = blocks[i];

            if (!scheduleBlockStruct.admits(hour, npcTableStruct.getRole(resident), ageYears))
                continue;

            short activityID = drawActivity(
                    resident, scheduleBlockStruct,
                    npcLifeBranch.drawAt(identity, EntitySetting.NPC_ACTIVITY_SALT + i, slot));

            if (activityID == EngineSetting.REGISTRY_RESERVED_ID)
                return null;

            if (scheduleHandle.hasFear() && activityID == scheduleHandle.getFearReplacesActivityID()
                    && ageYears <= scheduleHandle.getFearAgeMaxYears()
                    && npcLifeBranch.drawAt(identity, EntitySetting.NPC_ACTIVITY_FEAR_SALT, (long) Math.floor(day))
                            < scheduleHandle.getFearChance())
                activityID = scheduleHandle.getFearActivityID();

            return activityManager.getActivityHandleFromActivityID(activityID);
        }

        return null;
    }

    private short drawActivity(int resident, ScheduleBlockStruct scheduleBlockStruct, float roll) {

        short[] activityIDs = scheduleBlockStruct.getActivityIDs();
        float[] cumulative = scheduleBlockStruct.getCumulativeWeights();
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

    private boolean canKeep(int resident, short activityID) {

        ActivityHandle activityHandle = activityManager.getActivityHandleFromActivityID(activityID);

        if (!activityHandle.usesPossession() || activityHandle.getUse() == ActivityUse.ON)
            return true;

        short tagID = activityHandle.getUsesTagID();
        long identity = npcTableStruct.getEntityInstance(resident).getConductHandle().getIdentity();
        long seeker = activityHandle.getPlace() == ActivityPlace.PARENTS_BED ? resolveParent(resident, identity)
                : identity;

        return npcPossessionBranch.isHolding(resident, tagID)
                || npcPossessionBranch.findUsed(resident, seeker, tagID) != EntitySetting.NPC_LEDGER_HOLDER_NONE;
    }

    private static float resolveWeight(float[] cumulative, int index) {
        return index == 0 ? cumulative[0] : cumulative[index] - cumulative[index - 1];
    }

    // Place \\

    private boolean resolveTarget(int resident, ActivityHandle activityHandle, Vector3 out) {

        this.usingThing = false;

        if (!activityHandle.usesPossession())
            return resolvePlace(resident, activityHandle, out);

        if (resolveThing(resident, activityHandle, out))
            return usingThing || resolvePlace(resident, activityHandle, out);

        return activityHandle.getUse() == ActivityUse.ON && resolvePlace(resident, activityHandle, out);
    }

    private boolean resolveThing(int resident, ActivityHandle activityHandle, Vector3 out) {

        short tagID = activityHandle.getUsesTagID();

        if (activityHandle.getUse() == ActivityUse.HAND && npcPossessionBranch.isHolding(resident, tagID))
            return true;

        long identity = npcTableStruct.getEntityInstance(resident).getConductHandle().getIdentity();
        long seeker = activityHandle.getPlace() == ActivityPlace.PARENTS_BED ? resolveParent(resident, identity)
                : identity;
        int entry = npcPossessionBranch.findUsed(resident, seeker, tagID);

        if (entry == EntitySetting.NPC_LEDGER_HOLDER_NONE)
            return false;

        this.usingThing = true;
        this.usedEntry = entry;
        this.usedReach = npcPossessionBranch.resolveUse(resident, entry, activityHandle.getUse(), out, facingScratch);

        return true;
    }

    private boolean resolvePlace(int resident, ActivityHandle activityHandle, Vector3 out) {

        ActivityPlace place = activityHandle.getPlace();
        long identity = npcTableStruct.getEntityInstance(resident).getConductHandle().getIdentity();

        return switch (place) {
            case HOME, ABOUT -> resolveHome(resident, out);
            case BED -> resolveBed(resident, identity, out);
            case PARENTS_BED -> resolveBed(resident, resolveParent(resident, identity), out);
            case WORK, INN, COMMONS -> resolveVisited(resident, place, identity, out);
        };
    }

    private long resolveParent(int resident, long identity) {

        long parent = npcTableStruct.getParentIdentity(resident);

        return parent != ProgressionSetting.IDENTITY_NONE ? parent : identity;
    }

    private boolean resolveHome(int resident, Vector3 out) {

        out.set(npcTableStruct.getHomeX(resident), npcTableStruct.getHomeY(resident),
                npcTableStruct.getHomeZ(resident));

        return true;
    }

    private boolean resolveBed(int resident, long sleeper, Vector3 out) {

        WorldSpawnStruct worldSpawnStruct = npcTableStruct.getWorldSpawnStruct(resident);
        ChunkInstance chunkInstance =
                worldStreamManager.getChunkInstance(npcTableStruct.getHomeChunkCoordinate(resident));

        if (!worldSpawnStruct.isHome() || chunkInstance == null)
            return resolveHome(resident, out);

        npcManager.resolveSpot(chunkInstance, worldSpawnStruct, sleeper, EntitySetting.NPC_BED_SALT, out);
        out.x += (float) WorldSetting.BLOCK_CENTER_OFFSET;
        out.z += (float) WorldSetting.BLOCK_CENTER_OFFSET;

        return true;
    }

    private boolean resolveVisited(int resident, ActivityPlace activityPlace, long identity, Vector3 out) {

        NpcPlaceTableStruct npcPlaceTableStruct = npcPlaceBranch.getPlaces();
        int home = npcPlaceTableStruct.find(npcTableStruct.getHomeIdentity(resident));

        if (home == EntitySetting.NPC_PLACE_TABLE_INDEX_NONE)
            return false;

        IntArrayList near = npcHouseholdBranch.resolveNear(home);
        NpcHandle npcHandle = npcTableStruct.getNpcHandle(resident);
        int count = 0;

        for (int i = 0; i < near.size(); i++)
            if (isVisited(npcPlaceTableStruct, near.getInt(i), activityPlace, npcHandle))
                count++;

        if (count == 0)
            return false;

        long salt = activityPlace == ActivityPlace.WORK
                ? EntitySetting.NPC_WORKPLACE_SALT
                : EntitySetting.NPC_HAUNT_SALT;
        int chosen = Math.min(count - 1, (int) (npcLifeBranch.draw(identity, salt + activityPlace.ordinal()) * count));

        for (int i = 0; i < near.size(); i++) {

            int place = near.getInt(i);

            if (!isVisited(npcPlaceTableStruct, place, activityPlace, npcHandle))
                continue;

            if (chosen-- == 0) {
                resolvePlaceSpot(resident, npcPlaceTableStruct, place, identity, out);
                return true;
            }
        }

        return false;
    }

    private static boolean isVisited(
            NpcPlaceTableStruct npcPlaceTableStruct,
            int place,
            ActivityPlace activityPlace,
            NpcHandle npcHandle) {
        return switch (activityPlace) {
            case WORK -> npcHandle.worksAt(npcPlaceTableStruct.getConstruct(place).getTags());
            case INN -> npcPlaceTableStruct.getKind(place) == NpcPlaceKind.INN;
            case COMMONS -> npcPlaceTableStruct.getKind(place) == NpcPlaceKind.COMMONS;
            default -> false;
        };
    }

    private void resolvePlaceSpot(
            int resident,
            NpcPlaceTableStruct npcPlaceTableStruct,
            int place,
            long identity,
            Vector3 out) {

        ConstructHandle constructHandle = npcPlaceTableStruct.getConstruct(place);
        int count = constructHandle.getFloorCellCount();
        int turns = npcPlaceTableStruct.getTurns(place);
        long blockX = npcPlaceTableStruct.getAnchorX(place);
        long blockZ = npcPlaceTableStruct.getAnchorZ(place);
        int blockY = npcPlaceTableStruct.getAnchorY(place);

        if (count > 0) {

            int cell = Math.min(count - 1, (int) (npcLifeBranch.drawBeing(
                    identity, EntitySetting.NPC_HOUSEHOLD_FLOOR_SALT) * count));
            int cellX = constructHandle.getFloorCellX(cell);
            int cellZ = constructHandle.getFloorCellZ(cell);

            blockX += ConstructPlacementUtility.rotateX(cellX, cellZ, turns);
            blockZ += ConstructPlacementUtility.rotateZ(cellX, cellZ, turns);
            blockY += constructHandle.getFloorCellY(cell);
        }

        long homeChunk = npcTableStruct.getHomeChunkCoordinate(resident);
        EntityInstance entityInstance = npcTableStruct.getEntityInstance(resident);

        out.set(
                (float) (WorldWrapUtility.wrappedBlockDeltaX(entityInstance.getWorldHandle(), blockX,
                        (long) Coordinate2Long.unpackX(homeChunk) * EngineSetting.CHUNK_SIZE)
                        + WorldSetting.BLOCK_CENTER_OFFSET),
                blockY,
                (float) (WorldWrapUtility.wrappedBlockDeltaZ(entityInstance.getWorldHandle(), blockZ,
                        (long) Coordinate2Long.unpackY(homeChunk) * EngineSetting.CHUNK_SIZE)
                        + WorldSetting.BLOCK_CENTER_OFFSET));
    }
}
