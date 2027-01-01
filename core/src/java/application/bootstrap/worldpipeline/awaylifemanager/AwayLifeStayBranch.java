package application.bootstrap.worldpipeline.awaylifemanager;

import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.inventory.EquipmentBoxStruct;
import application.bootstrap.entitypipeline.inventory.InventoryHandle;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.awaylife.AwayLifeHandle;
import application.bootstrap.worldpipeline.awaylife.AwayLifeRecordInstance;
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
     * down what it carries in the away life's set-down boxes where it is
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

    // Internal \\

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

    boolean resume(EntityInstance entityInstance, AwayLifeRecordInstance awayLifeRecordInstance) {

        double today = clockManager.getCalendarDay();

        if (!awayLifeRecordInstance.isSeen()) {
            awayLifeRecordInstance.see(today);
            return true;
        }

        double lastSeen = awayLifeRecordInstance.getSeenDay();
        double daysAway = today - lastSeen;

        awayLifeRecordInstance.see(today);

        if (daysAway < WorldSetting.AWAY_LIFE_MIN_DAYS)
            return true;

        WorldHandle worldHandle = entityInstance.getWorldHandle();
        long chunkCoordinate = entityInstance.getWorldPositionStruct().getChunkCoordinate();
        Vector3 local = entityInstance.getWorldPositionStruct().getPosition();
        double worldX = (double) Coordinate2Long.unpackX(chunkCoordinate) * EngineSetting.CHUNK_SIZE + local.x;
        double worldZ = (double) Coordinate2Long.unpackY(chunkCoordinate) * EngineSetting.CHUNK_SIZE + local.z;
        AwayLifeHandle awayLifeHandle = awayLifeManager.getAwayLifeAt(worldHandle, worldX, worldZ);
        long identity = entityInstance.getConductHandle().getIdentity();

        if (perishes(awayLifeHandle, identity, lastSeen, daysAway))
            return false;

        WorldPlacementStruct homeWorldPlacementStruct = findHome(worldHandle, awayLifeRecordInstance, worldX, worldZ);

        if (homeWorldPlacementStruct != null) {
            arrive(entityInstance, homeWorldPlacementStruct);
            setDown(entityInstance, awayLifeHandle, awayLifeRecordInstance, homeWorldPlacementStruct, daysAway);
            return true;
        }

        WorldPlacementStruct firstWorldPlacementStruct = awayLifeRecordInstance.getFirstStructure();

        if (!awayLifeRecordInstance.hasLife() || firstWorldPlacementStruct == null || awayLifeSiteBranch.distance(
                worldHandle, worldX, worldZ, firstWorldPlacementStruct.getWorldX(),
                firstWorldPlacementStruct.getWorldZ())
                > WorldSetting.AWAY_LIFE_HOME_REACH_BLOCKS)
            awayLifeRecordInstance.beginLife(lastSeen);

        awayLifeRecordInstance.live(daysAway);
        build(worldHandle, awayLifeHandle.getStages(entityInstance.getRaceData().getRaceName()), awayLifeRecordInstance,
                identity, worldX, worldZ);

        WorldPlacementStruct lastWorldPlacementStruct = awayLifeRecordInstance.getLastStructure();

        if (lastWorldPlacementStruct != null) {
            arrive(entityInstance, lastWorldPlacementStruct);
            setDown(entityInstance, awayLifeHandle, awayLifeRecordInstance, lastWorldPlacementStruct, daysAway);
        }

        return true;
    }

    // Home \\

    private WorldPlacementStruct findHome(
            WorldHandle worldHandle,
            AwayLifeRecordInstance awayLifeRecordInstance,
            double worldX,
            double worldZ) {

        WorldPlacementStruct[] placements = worldManager.getStructurePlacements(worldHandle);
        WorldPlacementStruct homeWorldPlacementStruct = null;
        double nearest = WorldSetting.AWAY_LIFE_OWNED_HOME_REACH_BLOCKS;

        for (int i = 0; i < placements.length; i++) {

            WorldPlacementStruct worldPlacementStruct = placements[i];

            if (worldPlacementStruct.isBuilding() || isAwayStructure(awayLifeRecordInstance, worldPlacementStruct)
                    || constructManager.getConstructHandleFromConstructName(
                    worldPlacementStruct.getName()).getFloorCellCount() == 0)
                continue;

            double distance = awayLifeSiteBranch.distance(
                    worldHandle, worldX, worldZ, worldPlacementStruct.getWorldX(), worldPlacementStruct.getWorldZ());

            if (distance > nearest)
                continue;

            homeWorldPlacementStruct = worldPlacementStruct;
            nearest = distance;
        }

        return homeWorldPlacementStruct;
    }

    private static boolean isAwayStructure(
            AwayLifeRecordInstance awayLifeRecordInstance,
            WorldPlacementStruct worldPlacementStruct) {

        for (int i = 0; i < awayLifeRecordInstance.getStructureCount(); i++)
            if (AwayLifeRecordInstance.isSamePlacement(awayLifeRecordInstance.getStructure(i), worldPlacementStruct))
                return true;

        return false;
    }

    // Set Down \\

    private void setDown(
            EntityInstance entityInstance,
            AwayLifeHandle awayLifeHandle,
            AwayLifeRecordInstance awayLifeRecordInstance,
            WorldPlacementStruct worldPlacementStruct,
            double daysAway) {

        if (daysAway < awayLifeHandle.getSetDownDays())
            return;

        InventoryHandle inventoryHandle = entityInstance.getInventoryHandle();
        String[] boxes = awayLifeHandle.getSetDownBoxes();

        for (int i = 0; i < boxes.length; i++) {

            EquipmentBoxStruct equipmentBoxStruct = inventoryHandle.findBox(boxes[i]);

            if (inventoryHandle.hasItem(equipmentBoxStruct))
                awayLifeRecordInstance.setDown(worldPlacementStruct, inventoryHandle.unequip(equipmentBoxStruct));
        }
    }

    private static boolean perishes(AwayLifeHandle awayLifeHandle, long identity, double lastSeen, double daysAway) {

        if (!awayLifeHandle.isPerilous())
            return false;

        double survival = Math.pow(1.0 - awayLifeHandle.getPerilPerDay(), daysAway);
        float roll = BiomeFieldUtility.hash01(
                identity ^ WorldSetting.AWAY_LIFE_PERIL_SALT ^ Double.doubleToLongBits(lastSeen));

        return roll >= survival;
    }

    // Stages \\

    private void build(
            WorldHandle worldHandle,
            AwayLifeStageStruct[] stages,
            AwayLifeRecordInstance awayLifeRecordInstance,
            long identity,
            double worldX,
            double worldZ) {
        for (int stage = awayLifeRecordInstance.getNextStage();
                stage < stages.length && stages[stage].getDays() <= awayLifeRecordInstance.getDaysLived();
                stage++) {

            long seed = identity ^ WorldSetting.AWAY_LIFE_BUILD_SALT
                    ^ Double.doubleToLongBits(awayLifeRecordInstance.getBeganDay())
                    ^ ((stage + 1) * WorldSetting.AWAY_LIFE_STAGE_SALT);
            AwayLifeStageStruct awayLifeStageStruct = stages[stage];
            ConstructHandle constructHandle = constructManager.getConstructHandleFromConstructName(
                    awayLifeStageStruct.getConstructNames()[WeightedTableUtility.pick(
                            awayLifeStageStruct.getCumulativeWeights(), BiomeFieldUtility.hash01(seed))]);

            stand(worldHandle, awayLifeStageStruct, constructHandle, awayLifeRecordInstance, seed, worldX, worldZ);
            awayLifeRecordInstance.reachStage();
        }
    }

    private void stand(
            WorldHandle worldHandle,
            AwayLifeStageStruct awayLifeStageStruct,
            ConstructHandle constructHandle,
            AwayLifeRecordInstance awayLifeRecordInstance,
            long seed,
            double worldX,
            double worldZ) {

        WorldPlacementStruct replacedWorldPlacementStruct = awayLifeStageStruct.isReplacing()
                ? takeDown(worldHandle, awayLifeRecordInstance) : null;
        WorldPlacementStruct aboutWorldPlacementStruct = replacedWorldPlacementStruct != null
                ? replacedWorldPlacementStruct : awayLifeRecordInstance.getFirstStructure();
        double centerX = aboutWorldPlacementStruct != null ? aboutWorldPlacementStruct.getWorldX()
                + WorldSetting.BLOCK_CENTER_OFFSET : worldX;
        double centerZ = aboutWorldPlacementStruct != null ? aboutWorldPlacementStruct.getWorldZ()
                + WorldSetting.BLOCK_CENTER_OFFSET : worldZ;
        WorldPlacementStruct worldPlacementStruct = awayLifeSiteBranch.find(
                worldHandle, centerX, centerZ, constructHandle, seed);

        if (worldPlacementStruct == null)
            worldPlacementStruct = replacedWorldPlacementStruct;

        if (worldPlacementStruct == null)
            return;

        worldManager.addStructurePlacement(worldHandle, worldPlacementStruct);
        constructDraftManager.restreamPlacement(worldHandle, worldPlacementStruct);
        awayLifeRecordInstance.addStructure(worldPlacementStruct);
    }

    private WorldPlacementStruct takeDown(WorldHandle worldHandle, AwayLifeRecordInstance awayLifeRecordInstance) {

        WorldPlacementStruct worldPlacementStruct = awayLifeRecordInstance.takeLastStructure();

        if (worldPlacementStruct == null)
            return null;

        WorldPlacementStruct[] placements = worldManager.getStructurePlacements(worldHandle);

        for (int i = 0; i < placements.length; i++) {

            if (!AwayLifeRecordInstance.isSamePlacement(placements[i], worldPlacementStruct))
                continue;

            worldManager.removeStructurePlacement(worldHandle, placements[i]);
            constructDraftManager.restreamPlacement(worldHandle, placements[i]);
            break;
        }

        return worldPlacementStruct;
    }

    // Arrive \\

    private void arrive(EntityInstance entityInstance, WorldPlacementStruct worldPlacementStruct) {

        WorldHandle worldHandle = entityInstance.getWorldHandle();
        ConstructHandle constructHandle =
                constructManager.getConstructHandleFromConstructName(worldPlacementStruct.getName());
        int quarterTurns = worldPlacementStruct.getQuarterTurns();
        long blockX;
        long blockZ;
        int blockY;

        if (constructHandle.getFloorCellCount() > 0) {

            int cellX = constructHandle.getFloorCellX(0);
            int cellZ = constructHandle.getFloorCellZ(0);

            blockX = worldPlacementStruct.getWorldX() + ConstructPlacementUtility.rotateX(cellX, cellZ, quarterTurns);
            blockZ = worldPlacementStruct.getWorldZ() + ConstructPlacementUtility.rotateZ(cellX, cellZ, quarterTurns);
            blockY = worldPlacementStruct.getAnchorY() + constructHandle.getFloorCellY(0);
        } else {

            blockX = worldPlacementStruct.getWorldX()
                    + ConstructPlacementUtility.resolveTurnedMinX(constructHandle, quarterTurns) - 1;
            blockZ = worldPlacementStruct.getWorldZ();
            blockY = worldGenerationManager.probeGroundHeight(worldHandle, blockX, blockZ) + 1;
        }

        long chunkX = Math.floorDiv(blockX, EngineSetting.CHUNK_SIZE);
        long chunkZ = Math.floorDiv(blockZ, EngineSetting.CHUNK_SIZE);

        positionScratch.set(
                (float) (blockX - chunkX * EngineSetting.CHUNK_SIZE + WorldSetting.BLOCK_CENTER_OFFSET),
                blockY,
                (float) (blockZ - chunkZ * EngineSetting.CHUNK_SIZE + WorldSetting.BLOCK_CENTER_OFFSET));
        entityInstance.setLocation(
                positionScratch,
                WorldWrapUtility.wrapAroundWorld(worldHandle, Coordinate2Long.pack((int) chunkX, (int) chunkZ)));
        worldStreamManager.restartChartFor(entityInstance);
    }
}
