package application.bootstrap.entitypipeline.npcmanager;

import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.entitypipeline.living.LivingHandle;
import application.bootstrap.entitypipeline.livingmanager.LivingManager;
import application.bootstrap.entitypipeline.npc.NpcHandle;
import application.bootstrap.entitypipeline.npc.NpcRoamStruct;
import application.bootstrap.entitypipeline.npc.NpcTableStruct;
import application.bootstrap.entitypipeline.race.RaceData;
import application.bootstrap.progressionpipeline.util.IdentityUtility;
import application.bootstrap.worldpipeline.biome.BiomeBlendStruct;
import application.bootstrap.worldpipeline.biomemanager.BiomeManager;
import application.bootstrap.worldpipeline.util.WorldWrapUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.extras.Coordinate2Long;
import engine.util.mathematics.vectors.Vector3;
import engine.util.registry.RegistryUtility;
import it.unimi.dsi.fastutil.shorts.ShortArrayList;

class NpcRoamBranch extends BranchPackage {

    /*
     * Who roams the world where and when, for NpcManager, answered from a
     * place, a moment and the world's seed alone, as a chunk's ground is:
     * nothing is stored, walked or simulated, and any place on any day costs
     * the same. Every living that roams is spread over the whole world in
     * NPC_ROAM_STREAMS streams, each an even spread of points, one being to a
     * point for each span of NPC_ROAM_TENURE_YEARS, known by the point and the
     * span. Time carries every point of a stream along one smooth way: the
     * whole stream drifts at the living's pace along a heading that turns
     * full circle every NPC_ROAM_TURN_YEARS, and sways across and back in two
     * waves of the living's sway, one along each axis, so a being's way
     * wanders the whole world over the years yet never faster than a walker.
     * Each sway leans no more than NPC_ROAM_SLOPE, so the way can be run
     * backwards exactly: collect() runs a place back to where its points
     * started, finds the few points of the spread there, and carries each
     * forward again to see whether it stands at the place now — every point
     * the same being wherever its way takes it. A being stands where its way
     * puts it only while the land there is as habitable as it is hardy (the
     * biomes' blended habitability against a draw of its own), so deserts are
     * thinly peopled and the sea not at all, and only while it lives: its age
     * drawn within its living's as its span starts, its life ended as any
     * other's, by its years or the day it fell. Once in the world, roam()
     * walks it after its way, a little ahead of now, as any walker walks;
     * isAstray() says when, held up while watched, it has fallen behind its
     * way, to be stood on it again unseen, and isGone() when it may leave.
     * Where it was at any earlier day, and so where it came from, is the same
     * way read at that day (resolvePosition()).
     */

    // Internal
    private NpcTableStruct residents;
    private ClockManager clockManager;
    private LivingManager livingManager;
    private BiomeManager biomeManager;
    private NpcManager npcManager;
    private NpcLifeBranch npcLifeBranch;
    private NpcSteerBranch npcSteerBranch;
    private NpcWanderBranch npcWanderBranch;
    private NpcPerceptionBranch npcPerceptionBranch;

    // Roaming — every living roamed, and by living ID the NPC each makes a being and the seed of its name
    private ShortArrayList roamingIDs;
    private short[] livingID2NpcID;
    private int[] livingID2Seed;

    // Flow — one stream's way laid out for a world, set by prepareFlow() and read by the way's every step
    private WorldHandle flowWorld;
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

    // Way — the place a way was last read at, main thread only
    private double positionX;
    private double positionZ;

    // Scratch
    private BiomeBlendStruct blendScratch;
    private Vector3 offsetScratch;
    private Vector3 wayScratch;

    // Base \\

    @Override
    protected void create() {

        // Roaming
        this.roamingIDs = new ShortArrayList();

        // Scratch
        this.blendScratch = new BiomeBlendStruct();
        this.offsetScratch = new Vector3();
        this.wayScratch = new Vector3();
    }

    @Override
    protected void get() {

        // Internal
        this.residents = get(NpcManager.class).getResidents();
        this.clockManager = get(ClockManager.class);
        this.livingManager = get(LivingManager.class);
        this.biomeManager = get(BiomeManager.class);
        this.npcManager = get(NpcManager.class);
        this.npcLifeBranch = get(NpcLifeBranch.class);
        this.npcSteerBranch = get(NpcSteerBranch.class);
        this.npcWanderBranch = get(NpcWanderBranch.class);
        this.npcPerceptionBranch = get(NpcPerceptionBranch.class);
    }

    @Override
    protected void awake() {

        int count = livingManager.getLivingIDCount();

        this.livingID2NpcID = new short[count];
        this.livingID2Seed = new int[count];

        for (short livingID = 1; livingID < count; livingID++) {

            LivingHandle living = livingManager.getLivingHandleFromLivingID(livingID);

            if (!living.isRoaming())
                continue;

            if (!npcManager.hasNpc(living.getRoamNpcName()))
                throwException("Living \"" + living.getLivingName() + "\" roams as NPC \"" + living.getRoamNpcName()
                        + "\", but no NPC file defines it.");

            roamingIDs.add(livingID);
            livingID2NpcID[livingID] = npcManager.getNpcIDFromNpcName(living.getRoamNpcName());
            livingID2Seed[livingID] = RegistryUtility.toNameSeed(living.getLivingName());
        }
    }

    // Found \\

    // Every being roaming the world whose way puts it within a reach of a world block on a day, into a list the
    // caller holds
    void collect(WorldHandle worldHandle, double x, double z, double reach, double day, NpcRoamStruct out) {

        out.clear();
        npcLifeBranch.prepare(worldHandle);

        for (int i = 0; i < roamingIDs.size(); i++)
            for (int stream = 0; stream < EngineSetting.NPC_ROAM_STREAMS; stream++)
                collectStream(worldHandle, roamingIDs.getShort(i), stream, x, z, reach, day, out);
    }

    // One stream's beings within a reach of a world block on a day: the place run back to where its points started,
    // every point near enough there carried forward, and those that stand within the reach, live and find the land
    // habitable enough taken
    private void collectStream(
            WorldHandle worldHandle,
            short livingID,
            int stream,
            double x,
            double z,
            double reach,
            double day,
            NpcRoamStruct out) {

        prepareFlow(worldHandle, livingID, stream);
        unwind(x, z, day);

        double startX = positionX;
        double startZ = positionZ;
        double startReach = reach * stretch;
        long minX = (long) Math.floor((startX - startReach) / spacingX);
        long maxX = (long) Math.floor((startX + startReach) / spacingX);
        long minZ = (long) Math.floor((startZ - startReach) / spacingZ);
        long maxZ = (long) Math.floor((startZ + startReach) / spacingZ);

        for (long cellZ = minZ; cellZ <= maxZ; cellZ++)
            for (long cellX = minX; cellX <= maxX; cellX++)
                findPoint(worldHandle, livingID, stream, cellX, cellZ, x, z, reach, day, out);
    }

    // One point of the spread: carried forward to the day, taken when it stands within the reach and its being lives
    // and finds the land habitable enough there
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
            NpcRoamStruct out) {

        long wrappedX = pointsX > 0 ? Math.floorMod(cellX, pointsX) : cellX;
        long wrappedZ = pointsZ > 0 ? Math.floorMod(cellZ, pointsZ) : cellZ;
        long pointIdentity = IdentityUtility.fromRoam(streamSeed, wrappedX, wrappedZ);
        double startX = (cellX + npcLifeBranch.draw(pointIdentity, EngineSetting.NPC_ROAM_JITTER_SALT)) * spacingX;
        double startZ = (cellZ + npcLifeBranch.draw(pointIdentity, EngineSetting.NPC_ROAM_JITTER_SALT + 1))
                * spacingZ;

        carry(startX, startZ, day);

        double deltaX = WorldWrapUtility.wrappedBlockDeltaX(worldHandle, positionX, x);
        double deltaZ = WorldWrapUtility.wrappedBlockDeltaZ(worldHandle, positionZ, z);

        if (deltaX * deltaX + deltaZ * deltaZ > reach * reach)
            return;

        double atX = positionX;
        double atZ = positionZ;
        LivingHandle living = livingManager.getLivingHandleFromLivingID(livingID);
        RaceData raceData = npcManager.resolveRaceData(npcManager.getNpcHandleFromNpcID(livingID2NpcID[livingID]));
        int daysPerYear = clockManager.getDaysPerYear();
        double tenureDays = EngineSetting.NPC_ROAM_TENURE_YEARS * daysPerYear;
        int tenure = npcLifeBranch.resolveTenure(pointIdentity, day, tenureDays);
        double start = npcLifeBranch.resolveTenureStart(pointIdentity, tenure, tenureDays);
        double end = npcLifeBranch.resolveTenureStart(pointIdentity, tenure + 1, tenureDays);
        long identity = IdentityUtility.fromLineage(pointIdentity, tenure);
        float ageMax = Math.min(living.getAgeMaxYears(), raceData.getLifespanYears());
        float ageMin = Math.min(living.getAgeMinYears(), ageMax);
        double birthDay = start - (ageMin + npcLifeBranch.draw(identity, EngineSetting.NPC_ROAM_AGE_SALT)
                * (ageMax - ageMin)) * daysPerYear;
        double deathDay = npcLifeBranch.resolveLifeEnd(identity, birthDay, start, raceData, daysPerYear);

        if (day >= deathDay || !isHabitable(worldHandle, identity, atX, atZ))
            return;

        out.add(livingID, stream, startX, startZ, identity, tenure, birthDay, deathDay, end, atX, atZ);
    }

    // True when the land a being stands on is at least as habitable as the being is hardy
    private boolean isHabitable(WorldHandle worldHandle, long identity, double x, double z) {

        biomeManager.sampleBiomeField(worldHandle, x, z, blendScratch);

        float habitability = 0f;

        for (int i = 0; i < blendScratch.getCount(); i++)
            habitability += blendScratch.getBiome(i).getHabitability() * blendScratch.getWeight(i);

        return npcLifeBranch.drawBeing(identity, EngineSetting.NPC_ROAM_HARDINESS_SALT) < habitability;
    }

    // Way \\

    // Where a being who roams stands on a day, the world block written to positionX and positionZ, read through
    // getPositionX() and getPositionZ() before the next read
    void resolvePosition(
            WorldHandle worldHandle,
            short livingID,
            int stream,
            double startX,
            double startZ,
            double day) {

        npcLifeBranch.prepare(worldHandle);
        prepareFlow(worldHandle, livingID, stream);
        carry(startX, startZ, day);
    }

    double getPositionX() {
        return positionX;
    }

    double getPositionZ() {
        return positionZ;
    }

    // One stream's way laid out for a world: its spread fitted to the world's wrap, its drift and heading, its sways
    // and their waves fitted to the wrap too, their phases, and how far a reach stretches when run back
    private void prepareFlow(WorldHandle worldHandle, short livingID, int stream) {

        LivingHandle living = livingManager.getLivingHandleFromLivingID(livingID);
        double spacing = living.getRoamSpacingBlocks() * Math.sqrt(EngineSetting.NPC_ROAM_STREAMS);
        double weights = EngineSetting.NPC_ROAM_FIRST_WEIGHT
                + EngineSetting.NPC_ROAM_SECOND_WEIGHT * EngineSetting.NPC_ROAM_SECOND_WAVE;
        double along = EngineSetting.NPC_ROAM_SLOPE / (living.getRoamSwayBlocks() * weights);
        double fastest = EngineSetting.DEFAULT_WALK_SPEED * EngineSetting.NPC_ROAM_PACE_SHARE
                * npcLifeBranch.resolveSecondsPerDay()
                / ((1.0 + EngineSetting.NPC_ROAM_SLOPE) * (1.0 + EngineSetting.NPC_ROAM_SLOPE));
        double swayPace = living.getRoamSwayBlocks() * weights * Math.PI * 2.0 / living.getRoamSwayDays();
        double pace = living.getRoamDriftBlocks() + swayPace;
        double slow = pace > fastest ? fastest / pace : 1.0;

        this.flowWorld = worldHandle;
        this.streamSeed = ((long) livingID2Seed[livingID] << Integer.SIZE) ^ stream;
        this.spanX = WorldWrapUtility.spanX(worldHandle);
        this.spanZ = WorldWrapUtility.spanZ(worldHandle);
        this.pointsX = spanX > 0.0 ? Math.max(1L, Math.round(spanX / spacing)) : 0L;
        this.pointsZ = spanZ > 0.0 ? Math.max(1L, Math.round(spanZ / spacing)) : 0L;
        this.spacingX = pointsX > 0 ? spanX / pointsX : spacing;
        this.spacingZ = pointsZ > 0 ? spanZ / pointsZ : spacing;
        this.drift = living.getRoamDriftBlocks() * slow;
        this.heading = npcLifeBranch.draw(streamSeed, EngineSetting.NPC_ROAM_DRIFT_SALT) * Math.PI * 2.0;
        this.turnRate = Math.PI * 2.0 / (EngineSetting.NPC_ROAM_TURN_YEARS * clockManager.getDaysPerYear());
        this.sway = living.getRoamSwayBlocks();
        this.swayRate = Math.PI * 2.0 / living.getRoamSwayDays() * slow;
        this.alongZ = fitWave(along, spanZ);
        this.secondAlongZ = fitWave(along * EngineSetting.NPC_ROAM_SECOND_WAVE, spanZ);
        this.alongX = fitWave(along, spanX);
        this.secondAlongX = fitWave(along * EngineSetting.NPC_ROAM_SECOND_WAVE, spanX);
        this.phaseOne = drawPhase(0);
        this.phaseTwo = drawPhase(1);
        this.phaseThree = drawPhase(2);
        this.phaseFour = drawPhase(3);
        this.stretch = (1.0 + resolveLean(alongZ, secondAlongZ)) * (1.0 + resolveLean(alongX, secondAlongX));
    }

    // A wave's number fitted to whole waves around a wrap, so the way meets itself across it; unchanged on a world
    // without one
    private static double fitWave(double along, double span) {

        if (span <= 0.0)
            return along;

        return Math.PI * 2.0 * Math.max(1L, Math.round(along * span / (Math.PI * 2.0))) / span;
    }

    private double drawPhase(int wave) {
        return npcLifeBranch.draw(streamSeed, EngineSetting.NPC_ROAM_PHASE_SALT + wave) * Math.PI * 2.0;
    }

    // How steeply a sway of two waves leans at most, blocks across per block along
    private double resolveLean(double first, double second) {
        return sway * (EngineSetting.NPC_ROAM_FIRST_WEIGHT * first + EngineSetting.NPC_ROAM_SECOND_WEIGHT * second);
    }

    // A point of the spread carried forward to a day: drifted, swayed across by where it stands along, then swayed
    // along by where it stands across, written to positionX and positionZ
    private void carry(double startX, double startZ, double day) {

        double x = startX + resolveDriftX(day);
        double z = startZ + resolveDriftZ(day);

        x += sway * resolveWave(z, day, alongZ, secondAlongZ, phaseOne, phaseTwo);
        z += sway * resolveWave(x, day, alongX, secondAlongX, phaseThree, phaseFour);

        this.positionX = WorldWrapUtility.wrapBlockX(flowWorld, x);
        this.positionZ = WorldWrapUtility.wrapBlockZ(flowWorld, z);
    }

    // A world block run back to where the point standing there on a day started, each step of carry() undone in
    // turn, written to positionX and positionZ
    private void unwind(double x, double z, double day) {

        double unswayedZ = z - sway * resolveWave(x, day, alongX, secondAlongX, phaseThree, phaseFour);
        double unswayedX = x - sway * resolveWave(unswayedZ, day, alongZ, secondAlongZ, phaseOne, phaseTwo);

        this.positionX = unswayedX - resolveDriftX(day);
        this.positionZ = unswayedZ - resolveDriftZ(day);
    }

    // How far the stream has drifted by a day: its pace along a heading turning at its rate, summed in closed form
    private double resolveDriftX(double day) {
        return drift / turnRate * (Math.sin(heading + turnRate * day) - Math.sin(heading));
    }

    private double resolveDriftZ(double day) {
        return drift / turnRate * (Math.cos(heading) - Math.cos(heading + turnRate * day));
    }

    // A sway's two waves at a place along and a day, the second faster along and running back against the first
    private double resolveWave(
            double along,
            double day,
            double first,
            double second,
            double firstPhase,
            double secondPhase) {

        return EngineSetting.NPC_ROAM_FIRST_WEIGHT * Math.sin(first * along + firstPhase + swayRate * day)
                + EngineSetting.NPC_ROAM_SECOND_WEIGHT * Math.sin(
                        second * along + secondPhase - swayRate * EngineSetting.NPC_ROAM_SECOND_WAVE * day);
    }

    // Walk \\

    // A being who roams walks after its way, toward where the way puts it a little ahead of now, turning toward it
    // again only once the way has moved on, and stands where it is while it is there
    void roam(int resident, float deltaTime) {

        Vector3 way = resolveWay(resident,
                EngineSetting.NPC_ROAM_LOOKAHEAD_SECONDS / npcLifeBranch.resolveSecondsPerDay());
        float targetX = way.x;
        float targetZ = way.z;
        float y = way.y;
        float retarget = EngineSetting.NPC_ROAM_RETARGET_BLOCKS;
        float movedX = targetX - residents.getTargetX(resident);
        float movedZ = targetZ - residents.getTargetZ(resident);

        if (!isWithin(resident, way, retarget)
                && (!residents.isWalking(resident) || movedX * movedX + movedZ * movedZ > retarget * retarget))
            residents.beginWalk(resident, targetX, targetZ);

        npcWanderBranch.walkTo(resident, y, EngineSetting.NPC_ARRIVE_DISTANCE_BLOCKS, deltaTime);
    }

    // True when a being who roams has strayed further from where its way puts it now than NPC_RESYNC_BLOCKS, held up
    // on the way while it was watched
    boolean isAstray(int resident) {
        return !isWithin(resident, resolveWay(resident, 0.0), EngineSetting.NPC_RESYNC_BLOCKS);
    }

    // Where a being's way puts it a while from now, in its home chunk's frame, at the height it was last homed at
    private Vector3 resolveWay(int resident, double daysAhead) {

        WorldHandle worldHandle = residents.getEntityInstance(resident).getWorldHandle();
        long chunk = residents.getHomeChunkCoordinate(resident);

        resolvePosition(worldHandle, residents.getRoamLivingID(resident), residents.getRoamStream(resident),
                residents.getRoamPointX(resident), residents.getRoamPointZ(resident),
                clockManager.getCalendarDay() + daysAhead);

        return wayScratch.set(
                (float) WorldWrapUtility.wrappedBlockDeltaX(
                        worldHandle, positionX, (double) Coordinate2Long.unpackX(chunk) * EngineSetting.CHUNK_SIZE),
                residents.getHomeY(resident),
                (float) WorldWrapUtility.wrappedBlockDeltaZ(
                        worldHandle, positionZ, (double) Coordinate2Long.unpackY(chunk) * EngineSetting.CHUNK_SIZE));
    }

    // True when the being stands within a reach of a point of its home chunk's frame, along the ground
    private boolean isWithin(int resident, Vector3 point, float reach) {

        Vector3 offset = npcSteerBranch.resolveOffset(
                residents.getEntityInstance(resident), residents.getHomeChunkCoordinate(resident),
                point.x, point.y, point.z, offsetScratch);

        return offset.x * offset.x + offset.z * offset.z <= reach * reach;
    }

    // True when a being who roams may leave the world: its span over, its life ended, or no player near enough to
    // see it
    boolean isGone(int resident, double day) {
        return day >= residents.getRoamEnd(resident)
                || residents.getEntityInstance(resident).getLifeHandle().getDeathDay() <= day
                || !npcPerceptionBranch.isPlayerWithin(resident, EngineSetting.NPC_ROAM_LEAVE_BLOCKS);
    }

    // Accessible \\

    // The NPC those roaming a living are made as
    NpcHandle resolveNpc(short livingID) {
        return npcManager.getNpcHandleFromNpcID(livingID2NpcID[livingID]);
    }
}
