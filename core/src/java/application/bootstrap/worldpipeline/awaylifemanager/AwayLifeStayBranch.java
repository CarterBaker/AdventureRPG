package application.bootstrap.worldpipeline.awaylifemanager;

import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.inventory.EquipmentSlot;
import application.bootstrap.entitypipeline.inventory.InventoryHandle;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.awaylife.AwayLifeHandle;
import application.bootstrap.worldpipeline.awaylife.AwayLifeRecordStruct;
import application.bootstrap.worldpipeline.awaylife.AwayLifeStageStruct;
import application.bootstrap.worldpipeline.construct.ConstructHandle;
import application.bootstrap.worldpipeline.constructdraftmanager.ConstructDraftManager;
import application.bootstrap.worldpipeline.constructmanager.ConstructManager;
import application.bootstrap.worldpipeline.util.BiomeFieldUtility;
import application.bootstrap.worldpipeline.util.ConstructPlacementUtility;
import application.bootstrap.worldpipeline.util.WorldWrapUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.world.WorldPlacementStruct;
import application.bootstrap.worldpipeline.worldgenerationmanager.WorldGenerationManager;
import application.bootstrap.worldpipeline.worldmanager.WorldManager;
import application.bootstrap.worldpipeline.worldstreammanager.WorldStreamManager;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.extras.Coordinate2Long;
import engine.util.mathematics.extras.WeightedTableUtility;
import engine.util.mathematics.vectors.Vector3;

class AwayLifeStayBranch extends BranchPackage {

    /*
     * The time a character spent away from the game, lived out as it comes
     * back, for AwayLifeManager. Nothing is made of a stay shorter than
     * AWAY_LIFE_MIN_DAYS. Otherwise the away life of the land the character
     * last stood in decides it: every game day there is a chance of not living
     * through it, drawn once for the stay by the character's identity and the
     * day it was last seen, and a character that does not live through it
     * makes nothing. One that does lives on the life it made there before,
     * while it last stood within AWAY_LIFE_HOME_REACH_BLOCKS of that life's
     * first structure, or begins a new one where it stood. Every stage of its
     * race the days lived there reach stands one of its constructs, drawn by
     * the identity, the day the life began and the stage: in the place of the
     * structure stood last, when the stage replaces it, else beside the first,
     * or where it stood when nothing stands yet, each as a player's structure
     * kept in the world's saves and streamed in. The character is then found
     * at the structure stood last: on its first floor cell when it has a
     * floor, else beside it. A character that stood near a home of its own
     * builds nothing and is found there instead. Away long enough, it sets
     * down what it carries in the away life's set-down slots where it is
     * found, to stand there as the structure comes into the world.
     */

    // Internal
    private ClockManager clockManager;
    private WorldManager worldManager;
    private WorldGenerationManager worldGenerationManager;
    private WorldStreamManager worldStreamManager;
    private ConstructManager constructManager;
    private ConstructDraftManager constructDraftManager;
    private AwayLifeManager awayLifeManager;
    private AwayLifeSiteBranch awayLifeSiteBranch;

    // Scratch
    private Vector3 positionScratch;

    // Base \\

    @Override
    protected void create() {

        // Scratch
        this.positionScratch = new Vector3();
    }

    @Override
    protected void get() {
        this.clockManager = get(ClockManager.class);
        this.worldManager = get(WorldManager.class);
        this.worldGenerationManager = get(WorldGenerationManager.class);
        this.worldStreamManager = get(WorldStreamManager.class);
        this.constructManager = get(ConstructManager.class);
        this.constructDraftManager = get(ConstructDraftManager.class);
        this.awayLifeManager = get(AwayLifeManager.class);
        this.awayLifeSiteBranch = get(AwayLifeSiteBranch.class);
    }

    // Stay \\

    // The time since the character was last seen lived out: false when it did not live through it
    boolean resume(EntityInstance player, AwayLifeRecordStruct record) {

        double today = clockManager.getCalendarDay();

        if (!record.isSeen()) {
            record.see(today);
            return true;
        }

        double lastSeen = record.getSeenDay();
        double daysAway = today - lastSeen;

        record.see(today);

        if (daysAway < WorldSetting.AWAY_LIFE_MIN_DAYS)
            return true;

        WorldHandle worldHandle = player.getWorldHandle();
        long chunkCoordinate = player.getWorldPositionStruct().getChunkCoordinate();
        Vector3 local = player.getWorldPositionStruct().getPosition();
        double worldX = (double) Coordinate2Long.unpackX(chunkCoordinate) * EngineSetting.CHUNK_SIZE + local.x;
        double worldZ = (double) Coordinate2Long.unpackY(chunkCoordinate) * EngineSetting.CHUNK_SIZE + local.z;
        AwayLifeHandle awayLife = awayLifeManager.getAwayLifeAt(worldHandle, worldX, worldZ);
        long identity = player.getConductHandle().getIdentity();

        if (perishes(awayLife, identity, lastSeen, daysAway))
            return false;

        WorldPlacementStruct home = findHome(worldHandle, record, worldX, worldZ);

        if (home != null) {
            arrive(player, home);
            setDown(player, awayLife, record, home, daysAway);
            return true;
        }

        WorldPlacementStruct first = record.getFirstStructure();

        if (!record.hasLife() || first == null || awayLifeSiteBranch.distance(
                worldHandle, worldX, worldZ, first.getWorldX(), first.getWorldZ())
                > WorldSetting.AWAY_LIFE_HOME_REACH_BLOCKS)
            record.beginLife(lastSeen);

        record.live(daysAway);
        build(worldHandle, awayLife.getStages(player.getRaceData().getRaceName()), record, identity, worldX, worldZ);

        WorldPlacementStruct last = record.getLastStructure();

        if (last != null) {
            arrive(player, last);
            setDown(player, awayLife, record, last, daysAway);
        }

        return true;
    }

    // Home \\

    // The nearest structure of the player's own that is a home to live in — one with a floor, not one its away life
    // stood — within AWAY_LIFE_OWNED_HOME_REACH_BLOCKS of where it stood, none when there is none
    private WorldPlacementStruct findHome(
            WorldHandle worldHandle,
            AwayLifeRecordStruct record,
            double worldX,
            double worldZ) {

        WorldPlacementStruct[] placements = worldManager.getStructurePlacements(worldHandle);
        WorldPlacementStruct home = null;
        double nearest = WorldSetting.AWAY_LIFE_OWNED_HOME_REACH_BLOCKS;

        for (int i = 0; i < placements.length; i++) {

            WorldPlacementStruct placement = placements[i];

            if (isAwayStructure(record, placement) || constructManager.getConstructHandleFromConstructName(
                    placement.getName()).getFloorCellCount() == 0)
                continue;

            double distance = awayLifeSiteBranch.distance(
                    worldHandle, worldX, worldZ, placement.getWorldX(), placement.getWorldZ());

            if (distance > nearest)
                continue;

            home = placement;
            nearest = distance;
        }

        return home;
    }

    private static boolean isAwayStructure(AwayLifeRecordStruct record, WorldPlacementStruct placement) {

        for (int i = 0; i < record.getStructureCount(); i++)
            if (AwayLifeRecordStruct.isSamePlacement(record.getStructure(i), placement))
                return true;

        return false;
    }

    // Set Down \\

    // What the character carries in the away life's set-down slots set down at the structure it is found at, once it
    // has been away long enough, to stand there as the structure comes into the world
    private void setDown(
            EntityInstance player,
            AwayLifeHandle awayLife,
            AwayLifeRecordStruct record,
            WorldPlacementStruct at,
            double daysAway) {

        if (daysAway < awayLife.getSetDownDays())
            return;

        InventoryHandle inventory = player.getInventoryHandle();
        EquipmentSlot[] slots = awayLife.getSetDownSlots();

        for (int i = 0; i < slots.length; i++)
            if (inventory.hasItem(slots[i]))
                record.setDown(at, inventory.unequip(slots[i]));
    }

    // True when the stay's single draw falls past the chance of living through every day of it
    private static boolean perishes(AwayLifeHandle awayLife, long identity, double lastSeen, double daysAway) {

        if (!awayLife.isPerilous())
            return false;

        double survival = Math.pow(1.0 - awayLife.getPerilPerDay(), daysAway);
        float roll = BiomeFieldUtility.hash01(
                identity ^ WorldSetting.AWAY_LIFE_PERIL_SALT ^ Double.doubleToLongBits(lastSeen));

        return roll >= survival;
    }

    // Build \\

    // Every stage the days lived reach, not yet reached, stood in turn
    private void build(
            WorldHandle worldHandle,
            AwayLifeStageStruct[] stages,
            AwayLifeRecordStruct record,
            long identity,
            double worldX,
            double worldZ) {

        for (int stage = record.getNextStage();
                stage < stages.length && stages[stage].getDays() <= record.getDaysLived();
                stage++) {

            long seed = identity ^ WorldSetting.AWAY_LIFE_BUILD_SALT
                    ^ Double.doubleToLongBits(record.getBeganDay())
                    ^ ((stage + 1) * WorldSetting.AWAY_LIFE_STAGE_SALT);
            AwayLifeStageStruct stageStruct = stages[stage];
            ConstructHandle constructHandle = constructManager.getConstructHandleFromConstructName(
                    stageStruct.getConstructNames()[WeightedTableUtility.pick(
                            stageStruct.getCumulativeWeights(), BiomeFieldUtility.hash01(seed))]);

            stand(worldHandle, stageStruct, constructHandle, record, seed, worldX, worldZ);
            record.reachStage();
        }
    }

    // A stage's construct stood in the place of the last structure when it replaces it, beside the first otherwise,
    // or where the character stood when nothing stands yet; a replaced structure that leaves no room stays
    private void stand(
            WorldHandle worldHandle,
            AwayLifeStageStruct stage,
            ConstructHandle constructHandle,
            AwayLifeRecordStruct record,
            long seed,
            double worldX,
            double worldZ) {

        WorldPlacementStruct replaced = stage.isReplacing() ? takeDown(worldHandle, record) : null;
        WorldPlacementStruct about = replaced != null ? replaced : record.getFirstStructure();
        double centerX = about != null ? about.getWorldX() + WorldSetting.BLOCK_CENTER_OFFSET : worldX;
        double centerZ = about != null ? about.getWorldZ() + WorldSetting.BLOCK_CENTER_OFFSET : worldZ;
        WorldPlacementStruct placement = awayLifeSiteBranch.find(
                worldHandle, centerX, centerZ, constructHandle, seed);

        if (placement == null)
            placement = replaced;

        if (placement == null)
            return;

        worldManager.addStructurePlacement(worldHandle, placement);
        constructDraftManager.restreamPlacement(worldHandle, placement);
        record.addStructure(placement);
    }

    // The structure stood last taken out of the world and off the record, none when nothing stands
    private WorldPlacementStruct takeDown(WorldHandle worldHandle, AwayLifeRecordStruct record) {

        WorldPlacementStruct last = record.takeLastStructure();

        if (last == null)
            return null;

        WorldPlacementStruct[] placements = worldManager.getStructurePlacements(worldHandle);

        for (int i = 0; i < placements.length; i++) {

            if (!AwayLifeRecordStruct.isSamePlacement(placements[i], last))
                continue;

            worldManager.removeStructurePlacement(worldHandle, placements[i]);
            constructDraftManager.restreamPlacement(worldHandle, placements[i]);
            break;
        }

        return last;
    }

    // Arrive \\

    // The character found at a structure: on its first floor cell when it has a floor, else just past its footprint
    private void arrive(EntityInstance player, WorldPlacementStruct placement) {

        WorldHandle worldHandle = player.getWorldHandle();
        ConstructHandle constructHandle = constructManager.getConstructHandleFromConstructName(placement.getName());
        int quarterTurns = placement.getQuarterTurns();
        long blockX;
        long blockZ;
        int blockY;

        if (constructHandle.getFloorCellCount() > 0) {

            int cellX = constructHandle.getFloorCellX(0);
            int cellZ = constructHandle.getFloorCellZ(0);

            blockX = placement.getWorldX() + ConstructPlacementUtility.rotateX(cellX, cellZ, quarterTurns);
            blockZ = placement.getWorldZ() + ConstructPlacementUtility.rotateZ(cellX, cellZ, quarterTurns);
            blockY = placement.getAnchorY() + constructHandle.getFloorCellY(0);
        } else {

            blockX = placement.getWorldX()
                    + ConstructPlacementUtility.resolveTurnedMinX(constructHandle, quarterTurns) - 1;
            blockZ = placement.getWorldZ();
            blockY = worldGenerationManager.probeGroundHeight(worldHandle, blockX, blockZ) + 1;
        }

        long chunkX = Math.floorDiv(blockX, EngineSetting.CHUNK_SIZE);
        long chunkZ = Math.floorDiv(blockZ, EngineSetting.CHUNK_SIZE);

        positionScratch.set(
                (float) (blockX - chunkX * EngineSetting.CHUNK_SIZE + WorldSetting.BLOCK_CENTER_OFFSET),
                blockY,
                (float) (blockZ - chunkZ * EngineSetting.CHUNK_SIZE + WorldSetting.BLOCK_CENTER_OFFSET));
        player.setLocation(
                positionScratch,
                WorldWrapUtility.wrapAroundWorld(worldHandle, Coordinate2Long.pack((int) chunkX, (int) chunkZ)));
        worldStreamManager.restartChartFor(player);
    }
}
