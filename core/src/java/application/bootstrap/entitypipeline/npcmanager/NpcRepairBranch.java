package application.bootstrap.entitypipeline.npcmanager;

import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.npc.NpcMind;
import application.bootstrap.entitypipeline.npc.NpcTableStruct;
import application.bootstrap.savepipeline.savemanager.SaveManager;
import application.bootstrap.savepipeline.util.ChunkEditCellUtility;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.blockmanager.BlockPlacementSystem;
import application.bootstrap.worldpipeline.chunk.ChunkData;
import application.bootstrap.worldpipeline.chunk.ChunkInstance;
import application.bootstrap.worldpipeline.layout.LayoutKind;
import application.bootstrap.worldpipeline.layout.LayoutPlanStruct;
import application.bootstrap.worldpipeline.layout.LayoutVisitStruct;
import application.bootstrap.worldpipeline.settlementmanager.SettlementManager;
import application.bootstrap.worldpipeline.util.SurfacePointStruct;
import application.bootstrap.worldpipeline.world.GlobeFrameStruct;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.worldstreammanager.WorldStreamManager;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.extras.Coordinate2Long;
import engine.util.mathematics.extras.Coordinate3Int;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class NpcRepairBranch extends BranchPackage {

    /*
     * The mending mind of an NPC for NpcManager. Villagers know how their
     * village was built: every so often a calm resident whose home stands in a
     * building of a village looks over the loaded chunks within its reach of
     * home, each at its own time so a village never looks all at once, for
     * cells the world's saves keep changed since generation that lie in a
     * building of that same village, whatever broke them, a storm, a siege or
     * a player, and takes the first as its work. It walks there along the way
     * NpcSteerBranch finds, faces the cell once near enough, works at it a
     * while and gives it back as generation stood it through
     * BlockPlacementSystem, then looks again at once, so a village is mended
     * cell by cell for as long as damage is left in reach. A walk that runs
     * too long is given up. Structures players stood and the world's own
     * placements are never mended: only a village's buildings are its
     * villagers' to keep. Like every mind, it only writes what the NPC wants
     * into its input.
     */

    // Internal
    private NpcTableStruct residents;
    private WorldStreamManager worldStreamManager;
    private SettlementManager settlementManager;
    private SaveManager saveManager;
    private BlockPlacementSystem blockPlacementSystem;
    private NpcSteerBranch npcSteerBranch;
    private NpcLifeBranch npcLifeBranch;

    // Scratch — main thread only
    private SurfacePointStruct home;
    private LayoutVisitStruct visit;
    private ObjectArrayList<LayoutPlanStruct> layouts;
    private IntArrayList cells;

    // Base \\

    @Override
    protected void create() {

        // Scratch
        this.home = new SurfacePointStruct();
        this.visit = new LayoutVisitStruct();
        this.layouts = new ObjectArrayList<>();
        this.cells = new IntArrayList();
    }

    @Override
    protected void get() {
        this.residents = get(NpcManager.class).getResidents();
        this.worldStreamManager = get(WorldStreamManager.class);
        this.settlementManager = get(SettlementManager.class);
        this.saveManager = get(SaveManager.class);
        this.blockPlacementSystem = get(BlockPlacementSystem.class);
        this.npcSteerBranch = get(NpcSteerBranch.class);
        this.npcLifeBranch = get(NpcLifeBranch.class);
    }

    // Seek \\

    // A calm resident looking, once its time comes round, for a broken cell of its village to mend; true when it
    // found one and set its mind to mending it
    boolean seek(int resident, float deltaTime) {

        residents.advanceSeek(resident, deltaTime);

        if (residents.getSeekSeconds(resident) > 0f)
            return false;

        residents.setSeekSeconds(resident, EngineSetting.NPC_REPAIR_SEEK_SECONDS * (1f + npcLifeBranch.drawAt(
                residents.getEntityInstance(resident).getConductHandle().getIdentity(),
                EngineSetting.NPC_REPAIR_SEEK_SALT,
                npcLifeBranch.resolveWindow(EngineSetting.NPC_REPAIR_SEEK_SECONDS))));

        LayoutPlanStruct village = resolveVillage(resident);

        if (village == null)
            return false;

        long homeChunk = residents.getHomeChunkCoordinate(resident);
        int homeChunkX = Coordinate2Long.unpackX(homeChunk);
        int homeChunkZ = Coordinate2Long.unpackY(homeChunk);
        int reachChunks = (int) Math.ceil(EngineSetting.NPC_REPAIR_REACH_BLOCKS / EngineSetting.CHUNK_SIZE);

        for (int dz = -reachChunks; dz <= reachChunks; dz++)
            for (int dx = -reachChunks; dx <= reachChunks; dx++)
                if (seekChunk(resident, village, Coordinate2Long.pack(homeChunkX + dx, homeChunkZ + dz)))
                    return true;

        return false;
    }

    // The village whose building the resident's home stands in, its layouts about home collected for the search;
    // null when home stands in none or its chunk is not loaded
    private LayoutPlanStruct resolveVillage(int resident) {

        long homeChunk = residents.getHomeChunkCoordinate(resident);
        ChunkInstance chunk = worldStreamManager.getChunkInstance(homeChunk);

        if (chunk == null)
            return null;

        WorldHandle worldHandle = residents.getEntityInstance(resident).getWorldHandle();
        GlobeFrameStruct frame = chunk.getFrame();
        float reach = EngineSetting.NPC_REPAIR_REACH_BLOCKS;

        home.setHome(worldHandle, homeChunk, frame.getCanonicalCoordinate(), frame.getTurns());
        home.resolve(
                toChartX(homeChunk, residents.getHomeX(resident)), toChartZ(homeChunk, residents.getHomeZ(resident)));

        double homeX = home.getCanonicalX();
        double homeZ = home.getCanonicalZ();

        settlementManager.collectLayouts(
                worldHandle, homeX - reach, homeZ - reach, homeX + reach, homeZ + reach, layouts);
        settlementManager.findLot(worldHandle, layouts, homeX, residents.getHomeY(resident), homeZ, visit);

        return visit.isFound() && visit.getLayoutHandle().getKind() == LayoutKind.VILLAGE ? visit.getPlan() : null;
    }

    // The first restorable cell of a loaded chunk within reach of home that lies in a building of the village, taken
    // as the resident's work
    private boolean seekChunk(int resident, LayoutPlanStruct village, long chunkCoordinate) {

        ChunkInstance chunk = worldStreamManager.getChunkInstance(chunkCoordinate);

        if (chunk == null || !chunk.getChunkDataSyncContainer().hasData(ChunkData.GENERATION_DATA))
            return false;

        saveManager.collectRestorable(chunk, cells);

        WorldHandle worldHandle = residents.getEntityInstance(resident).getWorldHandle();
        long homeChunk = residents.getHomeChunkCoordinate(resident);
        double homeChartX = toChartX(homeChunk, residents.getHomeX(resident));
        double homeChartZ = toChartZ(homeChunk, residents.getHomeZ(resident));
        float reach = EngineSetting.NPC_REPAIR_REACH_BLOCKS;

        for (int i = 0; i < cells.size(); i++) {

            int cell = cells.getInt(i);
            double chartX = toChartX(
                    chunkCoordinate, ChunkEditCellUtility.getX(cell) + WorldSetting.BLOCK_CENTER_OFFSET);
            double chartZ = toChartZ(
                    chunkCoordinate, ChunkEditCellUtility.getZ(cell) + WorldSetting.BLOCK_CENTER_OFFSET);
            double offsetX = chartX - homeChartX;
            double offsetZ = chartZ - homeChartZ;

            if (offsetX * offsetX + offsetZ * offsetZ > reach * reach)
                continue;

            home.resolve(chartX, chartZ);
            settlementManager.findLot(
                    worldHandle,
                    layouts,
                    home.getCanonicalX(),
                    ChunkEditCellUtility.getY(cell) + WorldSetting.BLOCK_CENTER_OFFSET,
                    home.getCanonicalZ(),
                    visit);

            if (!visit.isFound() || visit.getPlan() != village)
                continue;

            residents.setMind(resident, NpcMind.REPAIR);
            residents.beginRepair(resident, chunkCoordinate, cell);

            return true;
        }

        return false;
    }

    // Repair \\

    // Walk to the cell, face it, work at it and give it back as it was built; a resident in talk attends instead
    void repair(int resident, float deltaTime) {

        EntityInstance entity = residents.getEntityInstance(resident);

        if (residents.isTalking(resident)) {
            npcSteerBranch.face(entity, residents.getTalker(resident));
            return;
        }

        long chunkCoordinate = residents.getRepairChunkCoordinate(resident);
        int cell = residents.getRepairCell(resident);
        float x = (float) (ChunkEditCellUtility.getX(cell) + WorldSetting.BLOCK_CENTER_OFFSET);
        float y = ChunkEditCellUtility.getY(cell);
        float z = (float) (ChunkEditCellUtility.getZ(cell) + WorldSetting.BLOCK_CENTER_OFFSET);

        if (residents.getRepairSeconds(resident) == 0f) {

            residents.advanceWalk(resident, deltaTime);

            if (residents.getWalkSeconds(resident) > EngineSetting.NPC_REPAIR_WALK_MAX_SECONDS) {
                finish(resident, EngineSetting.NPC_REPAIR_SEEK_SECONDS);
                return;
            }

            if (npcSteerBranch.steer(
                    resident, chunkCoordinate, x, y, z, EngineSetting.NPC_REPAIR_ARRIVE_BLOCKS, deltaTime)) {
                entity.getEntityInputHandle().setWalk(true);
                return;
            }
        }

        npcSteerBranch.face(entity, chunkCoordinate, x, y, z);
        residents.advanceRepair(resident, deltaTime);

        if (residents.getRepairSeconds(resident) < EngineSetting.NPC_REPAIR_WORK_SECONDS)
            return;

        ChunkInstance chunk = worldStreamManager.getChunkInstance(chunkCoordinate);

        if (chunk != null)
            blockPlacementSystem.restoreCell(
                    chunk,
                    ChunkEditCellUtility.getY(cell) / EngineSetting.CHUNK_SIZE,
                    Coordinate3Int.pack(
                            ChunkEditCellUtility.getX(cell),
                            ChunkEditCellUtility.getY(cell) % EngineSetting.CHUNK_SIZE,
                            ChunkEditCellUtility.getZ(cell)));

        finish(resident, 0f);
    }

    // The work ended, calm again and looking for more once the seconds given have passed
    private void finish(int resident, float seekSeconds) {
        residents.setMind(resident, NpcMind.CALM);
        residents.setSeekSeconds(resident, seekSeconds);
    }

    // Chart \\

    private static double toChartX(long chunkCoordinate, double localX) {
        return (double) Coordinate2Long.unpackX(chunkCoordinate) * EngineSetting.CHUNK_SIZE + localX;
    }

    private static double toChartZ(long chunkCoordinate, double localZ) {
        return (double) Coordinate2Long.unpackY(chunkCoordinate) * EngineSetting.CHUNK_SIZE + localZ;
    }
}
