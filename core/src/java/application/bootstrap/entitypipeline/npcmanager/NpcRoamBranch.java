package application.bootstrap.entitypipeline.npcmanager;

import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.entitypipeline.living.LivingHandle;
import application.bootstrap.entitypipeline.livingmanager.LivingManager;
import application.bootstrap.entitypipeline.npc.NpcHandle;
import application.bootstrap.entitypipeline.npc.NpcRoamStruct;
import application.bootstrap.entitypipeline.npc.NpcTableStruct;
import application.bootstrap.entitypipeline.race.RaceData;
import application.bootstrap.progressionpipeline.util.IdentityUtility;
import application.bootstrap.worldpipeline.biome.BiomeBlendStruct;
import application.bootstrap.worldpipeline.biomemanager.BiomeManager;
import application.bootstrap.worldpipeline.block.BlockHandle;
import application.bootstrap.worldpipeline.blockmanager.BlockManager;
import application.bootstrap.worldpipeline.chunk.ChunkData;
import application.bootstrap.worldpipeline.chunk.ChunkInstance;
import application.bootstrap.worldpipeline.util.LiquidColumnUtility;
import application.bootstrap.worldpipeline.util.WorldPositionUtility;
import application.bootstrap.worldpipeline.util.WorldWrapUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.worldstreammanager.WorldStreamManager;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.vectors.Vector3;
import engine.util.registry.RegistryUtility;
import it.unimi.dsi.fastutil.shorts.ShortArrayList;

class NpcRoamBranch extends BranchPackage {

    /*
     * Who roams the world where and when, for NpcManager, answered from a place, a moment and the planet's seeds alone,
     * as a chunk's ground is: nothing is stored, walked or simulated, and any place on any day costs the same. Every
     * living that roams is spread over the whole world in NPC_ROAM_STREAMS streams, each an even spread of points, one
     * being to a point for each span of NPC_ROAM_TENURE_YEARS, known by the point and the span. Time carries every
     * point of a stream along one smooth way: the whole stream drifts at the living's pace along a heading that turns
     * full circle every NPC_ROAM_TURN_YEARS, and sways across and back in two waves of the living's sway, one along
     * each axis, so a being's way wanders the whole world over the years yet no day of it is longer than a walker's. It
     * is walked between the living's hours by the sun where the being is, and in the others it rests where the day left
     * it, as the living's schedule has it (settle(), isResting()). Each sway leans no more than NPC_ROAM_SLOPE, so the
     * way can be run backwards exactly: collect() runs a place back to where its points started, finds the few points
     * of the spread there, and carries each forward again to see whether it stands at the place now — every point the
     * same being wherever its way takes it. A being stands where its way puts it only while the land there is as
     * habitable as it is hardy (the biomes' blended habitability against a draw of its own), so deserts are thinly
     * peopled and the sea not at all, and only while it lives: its age drawn within its living's as its span starts,
     * its life ended as any other's, by its years or the day it fell. resolvePost() answers where on dry open ground
     * one in the world stands at any moment, the spot of natural ground nearest its way then, which NpcJourneyBranch
     * walks it between, and isGone() when it may leave. Where it was at any earlier day, and so where it came from, is
     * the same way read at that day (resolvePosition()).
     */

    // Internal
    private NpcTableStruct npcTableStruct;
    private ClockManager clockManager;
    private LivingManager livingManager;
    private BiomeManager biomeManager;
    private NpcManager npcManager;
    private NpcLifeBranch npcLifeBranch;
    private WorldStreamManager worldStreamManager;
    private BlockManager blockManager;
    private NpcPerceptionBranch npcPerceptionBranch;
    private NpcFrameBranch npcFrameBranch;
    private NpcRoutineBranch npcRoutineBranch;

    // Roaming
    private ShortArrayList roamingIDs;
    private short[] livingID2NpcID;
    private int[] livingID2Seed;

    // Flow
    private WorldHandle flowWorldHandle;
    private double walkFrom;
    private double walkSpan;
    private long streamSeed;
    private double spanX;
    private double spanZ;
    private double spacingX;
    private double spacingZ;
    private long pointsX;
    private long pointsZ;
    private double drift;
    private double heading;
    private double turnRate;
    private double sway;
    private double swayRate;
    private double alongX;
    private double secondAlongX;
    private double alongZ;
    private double secondAlongZ;
    private double phaseOne;
    private double phaseTwo;
    private double phaseThree;
    private double phaseFour;
    private double stretch;

    // Way
    private double positionX;
    private double positionZ;

    // Scratch
    private BiomeBlendStruct biomeBlendStruct;
    private Vector3 groundScratch;

    // Internal \\

    @Override
    protected void create() {

        // Roaming
        this.roamingIDs = new ShortArrayList();

        // Scratch
        this.biomeBlendStruct = new BiomeBlendStruct();
        this.groundScratch = new Vector3();
    }

    @Override
    protected void get() {

        // Internal
        this.npcTableStruct = get(NpcManager.class).getResidents();
        this.clockManager = get(ClockManager.class);
        this.livingManager = get(LivingManager.class);
        this.biomeManager = get(BiomeManager.class);
        this.npcManager = get(NpcManager.class);
        this.npcLifeBranch = get(NpcLifeBranch.class);
        this.worldStreamManager = get(WorldStreamManager.class);
        this.blockManager = get(BlockManager.class);
        this.npcPerceptionBranch = get(NpcPerceptionBranch.class);
        this.npcFrameBranch = get(NpcFrameBranch.class);
        this.npcRoutineBranch = get(NpcRoutineBranch.class);
    }

    @Override
    protected void awake() {

        int count = livingManager.getLivingIDCount();

        this.livingID2NpcID = new short[count];
        this.livingID2Seed = new int[count];

        for (short livingID = 1; livingID < count; livingID++) {

            LivingHandle livingHandle = livingManager.getLivingHandleFromLivingID(livingID);

            if (!livingHandle.isRoaming())
                continue;

            if (!npcManager.hasNpc(livingHandle.getRoamNpcName()))
                throwException("Living \"" + livingHandle.getLivingName() + "\" roams as NPC \""
                        + livingHandle.getRoamNpcName() + "\", but no NPC file defines it.");

            roamingIDs.add(livingID);
            livingID2NpcID[livingID] = npcManager.getNpcIDFromNpcName(livingHandle.getRoamNpcName());
            livingID2Seed[livingID] = RegistryUtility.toNameSeed(livingHandle.getLivingName());
        }
    }

    // Found \\

    void collect(WorldHandle worldHandle, double x, double z, double reach, double day, NpcRoamStruct npcRoamStruct) {

        npcRoamStruct.clear();
        npcLifeBranch.prepare(worldHandle);

        for (int i = 0; i < roamingIDs.size(); i++)
            for (int stream = 0; stream < EntitySetting.NPC_ROAM_STREAMS; stream++)
                collectStream(worldHandle, roamingIDs.getShort(i), stream, x, z, reach, day, npcRoamStruct);
    }

    private void collectStream(
            WorldHandle worldHandle,
            short livingID,
            int stream,
            double x,
            double z,
            double reach,
            double day,
            NpcRoamStruct npcRoamStruct) {

        prepareFlow(worldHandle, livingID, stream);
        unwind(x, z, resolveWalkDay(x, z, day));

        double startX = positionX;
        double startZ = positionZ;
        double startReach = reach * stretch * EntitySetting.NPC_ROAM_CLOCK_SCALE;
        long minX = (long) Math.floor((startX - startReach) / spacingX);
        long maxX = (long) Math.floor((startX + startReach) / spacingX);
        long minZ = (long) Math.floor((startZ - startReach) / spacingZ);
        long maxZ = (long) Math.floor((startZ + startReach) / spacingZ);

        for (long cellZ = minZ; cellZ <= maxZ; cellZ++)
            for (long cellX = minX; cellX <= maxX; cellX++)
                findPoint(worldHandle, livingID, stream, cellX, cellZ, x, z, reach, day, npcRoamStruct);
    }

    private void findPoint(
            WorldHandle worldHandle,
            short livingID,
            int stream,
            long cellX,
            long cellZ,
            double x,
            double z,
            double reach,
            double day,
            NpcRoamStruct npcRoamStruct) {

        long wrappedX = pointsX > 0 ? Math.floorMod(cellX, pointsX) : cellX;
        long wrappedZ = pointsZ > 0 ? Math.floorMod(cellZ, pointsZ) : cellZ;
        long pointIdentity = IdentityUtility.fromRoam(streamSeed, wrappedX, wrappedZ);
        double startX = (cellX + npcLifeBranch.draw(pointIdentity, EntitySetting.NPC_ROAM_JITTER_SALT)) * spacingX;
        double startZ = (cellZ + npcLifeBranch.draw(pointIdentity, EntitySetting.NPC_ROAM_JITTER_SALT + 1))
                * spacingZ;

        settle(startX, startZ, day);

        if (npcFrameBranch.measureBlocks(worldHandle, x, z, positionX, positionZ) > reach)
            return;

        double atX = positionX;
        double atZ = positionZ;
        LivingHandle livingHandle = livingManager.getLivingHandleFromLivingID(livingID);
        RaceData raceData = npcManager.resolveRaceData(npcManager.getNpcHandleFromNpcID(livingID2NpcID[livingID]));
        int daysPerYear = clockManager.getDaysPerYear();
        double tenureDays = EntitySetting.NPC_ROAM_TENURE_YEARS * daysPerYear;
        int tenure = npcLifeBranch.resolveTenure(pointIdentity, day, tenureDays);
        double start = npcLifeBranch.resolveTenureStart(pointIdentity, tenure, tenureDays);
        double end = npcLifeBranch.resolveTenureStart(pointIdentity, tenure + 1, tenureDays);
        long identity = IdentityUtility.fromLineage(pointIdentity, tenure);
        float ageMax = Math.min(livingHandle.getAgeMaxYears(), raceData.getLifespanYears());
        float ageMin = Math.min(livingHandle.getAgeMinYears(), ageMax);
        double birthDay = start - (ageMin + npcLifeBranch.drawBeing(identity, EntitySetting.NPC_ROAM_AGE_SALT)
                * (ageMax - ageMin)) * daysPerYear;
        double deathDay = npcLifeBranch.resolveLifeEnd(identity, birthDay, start, raceData, daysPerYear);

        if (day >= deathDay || !isHabitable(worldHandle, identity, atX, atZ))
            return;

        npcRoamStruct.add(livingID, stream, startX, startZ, identity, tenure, birthDay, deathDay, end, atX, atZ);
    }

    private boolean isHabitable(WorldHandle worldHandle, long identity, double x, double z) {

        biomeManager.sampleBiomeField(worldHandle, x, z, biomeBlendStruct);

        float habitability = 0f;

        for (int i = 0; i < biomeBlendStruct.getCount(); i++)
            habitability += biomeBlendStruct.getBiome(i).getHabitability() * biomeBlendStruct.getWeight(i);

        return npcLifeBranch.drawBeing(identity, EntitySetting.NPC_ROAM_HARDINESS_SALT) < habitability;
    }

    // Way \\

    void resolvePosition(
            WorldHandle worldHandle,
            short livingID,
            int stream,
            double startX,
            double startZ,
            double day) {

        npcLifeBranch.prepare(worldHandle);
        prepareFlow(worldHandle, livingID, stream);
        settle(startX, startZ, day);
    }

    private void resolvePosition(int resident, double day) {
        resolvePosition(
                npcTableStruct.getEntityInstance(resident).getWorldHandle(), npcTableStruct.getRoamLivingID(resident),
                npcTableStruct.getRoamStream(resident), npcTableStruct.getRoamPointX(resident),
                npcTableStruct.getRoamPointZ(resident), day);
    }

    double getPositionX() {
        return positionX;
    }

    double getPositionZ() {
        return positionZ;
    }

    private void prepareFlow(WorldHandle worldHandle, short livingID, int stream) {

        LivingHandle livingHandle = livingManager.getLivingHandleFromLivingID(livingID);
        double hoursPerDay = clockManager.getCalendarHandle().getHoursPerDay();
        double spacing = livingHandle.getRoamSpacingBlocks() * Math.sqrt(EntitySetting.NPC_ROAM_STREAMS);
        double weights = EntitySetting.NPC_ROAM_FIRST_WEIGHT
                + EntitySetting.NPC_ROAM_SECOND_WEIGHT * EntitySetting.NPC_ROAM_SECOND_WAVE;
        double along = EntitySetting.NPC_ROAM_SLOPE / (livingHandle.getRoamSwayBlocks() * weights);
        double fastest = EntitySetting.DEFAULT_WALK_SPEED * EntitySetting.NPC_ROAM_PACE_SHARE
                * npcLifeBranch.resolveSecondsPerDay()
                / ((1.0 + EntitySetting.NPC_ROAM_SLOPE) * (1.0 + EntitySetting.NPC_ROAM_SLOPE));
        double swayPace = livingHandle.getRoamSwayBlocks() * weights
                * EngineSetting.FULL_TURN_RADIANS_DOUBLE / livingHandle.getRoamSwayDays();
        double pace = livingHandle.getRoamDriftBlocks() + swayPace;
        double slow = pace > fastest ? fastest / pace : 1.0;

        this.flowWorldHandle = worldHandle;
        this.walkFrom = livingHandle.getRoamFromHour() / hoursPerDay;
        this.walkSpan = (livingHandle.getRoamToHour() / hoursPerDay - walkFrom + 1.0) % 1.0;
        this.streamSeed = worldHandle.getBloodlineSeed() ^ ((long) livingID2Seed[livingID] << Integer.SIZE) ^ stream;
        this.spanX = WorldWrapUtility.spanX(worldHandle);
        this.spanZ = WorldWrapUtility.spanZ(worldHandle);
        this.pointsX = spanX > 0.0 ? Math.max(1L, Math.round(spanX / spacing)) : 0L;
        this.pointsZ = spanZ > 0.0 ? Math.max(1L, Math.round(spanZ / spacing)) : 0L;
        this.spacingX = pointsX > 0 ? spanX / pointsX : spacing;
        this.spacingZ = pointsZ > 0 ? spanZ / pointsZ : spacing;
        this.drift = livingHandle.getRoamDriftBlocks() * slow;
        this.heading = npcLifeBranch.draw(streamSeed, EntitySetting.NPC_ROAM_DRIFT_SALT)
                * EngineSetting.FULL_TURN_RADIANS_DOUBLE;
        this.turnRate = EngineSetting.FULL_TURN_RADIANS_DOUBLE / (EntitySetting.NPC_ROAM_TURN_YEARS
                * clockManager.getDaysPerYear());
        this.sway = livingHandle.getRoamSwayBlocks();
        this.swayRate = EngineSetting.FULL_TURN_RADIANS_DOUBLE / livingHandle.getRoamSwayDays() * slow;
        this.alongZ = fitWave(along, spanZ);
        this.secondAlongZ = fitWave(along * EntitySetting.NPC_ROAM_SECOND_WAVE, spanZ);
        this.alongX = fitWave(along, spanX);
        this.secondAlongX = fitWave(along * EntitySetting.NPC_ROAM_SECOND_WAVE, spanX);
        this.phaseOne = drawPhase(EntitySetting.NPC_ROAM_WAVE_FIRST);
        this.phaseTwo = drawPhase(EntitySetting.NPC_ROAM_WAVE_SECOND);
        this.phaseThree = drawPhase(EntitySetting.NPC_ROAM_WAVE_THIRD);
        this.phaseFour = drawPhase(EntitySetting.NPC_ROAM_WAVE_FOURTH);
        this.stretch = (1.0 + resolveLean(alongZ, secondAlongZ)) * (1.0 + resolveLean(alongX, secondAlongX));
    }

    private static double fitWave(double along, double span) {

        if (span <= 0.0)
            return along;

        return EngineSetting.FULL_TURN_RADIANS_DOUBLE
                * Math.max(1L, Math.round(along * span / (EngineSetting.FULL_TURN_RADIANS_DOUBLE))) / span;
    }

    private double drawPhase(int wave) {
        return npcLifeBranch.draw(streamSeed, EntitySetting.NPC_ROAM_PHASE_SALT + wave)
                * EngineSetting.FULL_TURN_RADIANS_DOUBLE;
    }

    private double resolveLean(double first, double second) {
        return sway * (EntitySetting.NPC_ROAM_FIRST_WEIGHT * first + EntitySetting.NPC_ROAM_SECOND_WEIGHT * second);
    }

    private void settle(double startX, double startZ, double day) {

        carry(startX, startZ, day);

        for (int pass = 0; pass < EntitySetting.NPC_ROAM_CLOCK_PASSES; pass++)
            carry(startX, startZ, resolveWalkDay(positionX, positionZ, day));
    }

    private double resolveWalkDay(double x, double z, double day) {

        double passed = resolvePassed(x, z, day);

        return day - passed + Math.min(1.0, passed / walkSpan);
    }

    private double resolvePassed(double x, double z, double day) {

        double local = day + npcRoutineBranch.resolveAheadDays(flowWorldHandle, x, z) - walkFrom;

        return local - Math.floor(local);
    }

    private void carry(double startX, double startZ, double day) {

        double x = startX + resolveDriftX(day);
        double z = startZ + resolveDriftZ(day);

        x += sway * resolveWave(z, day, alongZ, secondAlongZ, phaseOne, phaseTwo);
        z += sway * resolveWave(x, day, alongX, secondAlongX, phaseThree, phaseFour);

        this.positionX = WorldWrapUtility.wrapBlockX(flowWorldHandle, x);
        this.positionZ = WorldWrapUtility.wrapBlockZ(flowWorldHandle, z);
    }

    private void unwind(double x, double z, double day) {

        double unswayedZ = z - sway * resolveWave(x, day, alongX, secondAlongX, phaseThree, phaseFour);
        double unswayedX = x - sway * resolveWave(unswayedZ, day, alongZ, secondAlongZ, phaseOne, phaseTwo);

        this.positionX = unswayedX - resolveDriftX(day);
        this.positionZ = unswayedZ - resolveDriftZ(day);
    }

    private double resolveDriftX(double day) {
        return drift / turnRate * (Math.sin(heading + turnRate * day) - Math.sin(heading));
    }

    private double resolveDriftZ(double day) {
        return drift / turnRate * (Math.cos(heading) - Math.cos(heading + turnRate * day));
    }

    private double resolveWave(
            double along,
            double day,
            double first,
            double second,
            double firstPhase,
            double secondPhase) {
        return EntitySetting.NPC_ROAM_FIRST_WEIGHT * Math.sin(first * along + firstPhase + swayRate * day)
                + EntitySetting.NPC_ROAM_SECOND_WEIGHT * Math.sin(
                        second * along + secondPhase - swayRate * EntitySetting.NPC_ROAM_SECOND_WAVE * day);
    }

    // Post \\

    boolean resolvePost(int resident, double day, Vector3 out) {

        WorldHandle worldHandle = npcTableStruct.getEntityInstance(resident).getWorldHandle();
        long chunk = npcTableStruct.getHomeChunkCoordinate(resident);

        resolvePosition(resident, day);
        npcFrameBranch.toFrame(worldHandle, chunk, positionX, 0f, positionZ, out);

        int blockX = (int) Math.floor(out.x);
        int blockZ = (int) Math.floor(out.z);
        int foundX = blockX;
        int foundZ = blockZ;
        int foundY = findGround(worldHandle, chunk, blockX, blockZ);

        for (int ring = 1; ring <= EntitySetting.NPC_ROAM_GROUND_BLOCKS && foundY < 0; ring++)
            for (int side = -ring; side <= ring && foundY < 0; side++)
                for (int edge = 0; edge < EntitySetting.NPC_ROAM_RING_SIDES && foundY < 0; edge++) {

                    int across = (edge & 1) == 0 ? ring : -ring;

                    foundX = blockX + (edge < EntitySetting.NPC_ROAM_RING_SIDES >> 1 ? side : across);
                    foundZ = blockZ + (edge < EntitySetting.NPC_ROAM_RING_SIDES >> 1 ? across : side);
                    foundY = findGround(worldHandle, chunk, foundX, foundZ);
                }

        if (foundY < 0)
            return false;

        out.set(foundX + EngineSetting.HALF, foundY, foundZ + EngineSetting.HALF);

        return true;
    }

    private int findGround(WorldHandle worldHandle, long chunkCoordinate, int offsetX, int offsetZ) {

        ChunkInstance chunkInstance = worldStreamManager.getChunkInstance(npcFrameBranch.settleChunk(
                worldHandle, chunkCoordinate, groundScratch.set(offsetX, 0f, offsetZ)));

        if (chunkInstance == null || !chunkInstance.getChunkDataSyncContainer().hasData(ChunkData.GENERATION_DATA))
            return EngineSetting.INDEX_NOT_FOUND;

        int blockX = (int) groundScratch.x;
        int blockZ = (int) groundScratch.z;
        int blockY = WorldPositionUtility.findSafeSpawnHeight(
                chunkInstance, blockManager, blockX, EngineSetting.WORLD_HEIGHT * EngineSetting.CHUNK_SIZE, blockZ);
        BlockHandle blockHandle = LiquidColumnUtility.getBlockAt(
                chunkInstance, blockManager, blockX, blockY - 1, blockZ);

        return blockHandle != null && blockHandle.isNatural() && !LiquidColumnUtility.isLiquid(blockHandle)
                ? blockY : EngineSetting.INDEX_NOT_FOUND;
    }

    // Rest \\

    boolean isResting(int resident, double day) {

        resolvePosition(resident, day);

        return resolvePassed(positionX, positionZ, day) >= walkSpan;
    }

    short resolveScheduleID(int resident) {
        return livingManager.getLivingHandleFromLivingID(npcTableStruct.getRoamLivingID(resident)).getRoamScheduleID();
    }

    // Leave \\

    boolean isGone(int resident, double day) {
        return day >= npcTableStruct.getRoamEnd(resident)
                || npcTableStruct.getEntityInstance(resident).getLifeHandle().getDeathDay() <= day
                || !npcPerceptionBranch.isPlayerWithin(resident, EntitySetting.NPC_ROAM_LEAVE_BLOCKS);
    }

    // Accessible \\

    NpcHandle resolveNpc(short livingID) {
        return npcManager.getNpcHandleFromNpcID(livingID2NpcID[livingID]);
    }
}
