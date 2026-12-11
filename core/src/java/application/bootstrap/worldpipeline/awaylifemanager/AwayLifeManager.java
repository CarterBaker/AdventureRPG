package application.bootstrap.worldpipeline.awaylifemanager;

import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.worldpipeline.awaylife.AwayLifeHandle;
import application.bootstrap.worldpipeline.awaylife.AwayLifeRecordStruct;
import application.bootstrap.worldpipeline.biome.BiomeHandle;
import application.bootstrap.worldpipeline.grid.GridInstance;
import application.bootstrap.worldpipeline.util.WorldPositionStruct;
import application.bootstrap.worldpipeline.util.WorldPositionUtility;
import application.bootstrap.worldpipeline.world.GlobeFrameStruct;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.worldgenerationmanager.TerrainSurfaceSampleStruct;
import application.bootstrap.worldpipeline.worldgenerationmanager.WorldGenerationManager;
import application.bootstrap.worldpipeline.worldstreammanager.WorldStreamManager;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.mathematics.extras.Coordinate2Long;
import engine.util.mathematics.vectors.Vector3;
import engine.util.registry.RegistryUtility;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class AwayLifeManager extends ManagerPackage {

    /*
     * Owns the away life palette: what a player who stays away from the game
     * makes of the time in each land, and how likely it is to live through it.
     * A biome names the away life lived on it, and every biome naming none
     * takes the one its world names. resume() is the one way a character
     * coming back to the world lives out the time it was away, through
     * AwayLifeStayBranch: it may not have lived through it, or it is found
     * at the structures its life there stood, each stage it reached stood
     * near where it last stood or about the first, by AwayLifeSiteBranch, or
     * at a home of its own it stood near; what it set down there while away
     * stands there once the structure is in the world, through
     * AwayLifeSetDownBranch.
     * Every away life is resolved in awake(), after every construct and race
     * it names. Away life IDs are assigned in registration order.
     */

    // Internal
    private WorldGenerationManager worldGenerationManager;
    private WorldStreamManager worldStreamManager;
    private AwayLifeStayBranch awayLifeStayBranch;
    private AwayLifeSetDownBranch awayLifeSetDownBranch;

    // Palette
    private Object2IntOpenHashMap<String> awayLifeName2AwayLifeID;
    private ObjectArrayList<AwayLifeHandle> awayLifeID2AwayLifeHandle;

    // Scratch — main thread
    private TerrainSurfaceSampleStruct sampleScratch;
    private GlobeFrameStruct frameScratch;
    private WorldPositionStruct canonicalScratch;

    // Base \\

    @Override
    protected void create() {

        // Palette
        this.awayLifeName2AwayLifeID = RegistryUtility.createNameIndex();
        this.awayLifeID2AwayLifeHandle = RegistryUtility.createPalette();

        create(AwayLifeLoader.class);
        create(AwayLifeSiteBranch.class);
        this.awayLifeStayBranch = create(AwayLifeStayBranch.class);
        this.awayLifeSetDownBranch = create(AwayLifeSetDownBranch.class);

        // Scratch
        this.sampleScratch = new TerrainSurfaceSampleStruct();
        this.frameScratch = new GlobeFrameStruct();
        this.canonicalScratch = new WorldPositionStruct();
    }

    @Override
    protected void get() {
        this.worldGenerationManager = get(WorldGenerationManager.class);
        this.worldStreamManager = get(WorldStreamManager.class);
    }

    @Override
    protected void awake() {
        internalLoader.requestAll();
    }

    // Update \\

    @Override
    protected void update() {
        awayLifeSetDownBranch.stand();
    }

    // Management \\

    short registerAwayLifeName(String awayLifeName) {
        return (short) RegistryUtility.registerID(
                awayLifeName2AwayLifeID, awayLifeID2AwayLifeHandle, awayLifeName,
                EngineSetting.REGISTRY_SHORT_ID_COUNT);
    }

    void addAwayLifeHandle(AwayLifeHandle awayLifeHandle) {

        short awayLifeID = awayLifeHandle.getAwayLifeID();

        if (awayLifeID2AwayLifeHandle.get(awayLifeID) != null)
            throwException("Duplicate away life name: '" + awayLifeHandle.getAwayLifeName()
                    + "' was registered more than once");

        awayLifeID2AwayLifeHandle.set(awayLifeID, awayLifeHandle);
    }

    // On-Demand \\

    public void request(String awayLifeName) {
        ((AwayLifeLoader) internalLoader).request(awayLifeName);
    }

    // Stay \\

    // A character coming back to the world lives out the time since it was last seen: false when it did not live
    // through it, otherwise found where the life it made there stands
    public boolean resume(EntityInstance player, AwayLifeRecordStruct record) {
        return awayLifeStayBranch.resume(player, record);
    }

    // Land \\

    // The away life lived where a being stands now
    public AwayLifeHandle getAwayLifeAt(EntityInstance entity) {

        GridInstance grid = worldStreamManager.getGridForFocal(entity);
        WorldPositionStruct position = entity.getWorldPositionStruct();

        if (grid != null) {
            WorldPositionUtility.toCanonical(grid, position, frameScratch, canonicalScratch);
            position = canonicalScratch;
        }

        long chunkCoordinate = position.getChunkCoordinate();
        Vector3 local = position.getPosition();

        return getAwayLifeAt(
                entity.getWorldHandle(),
                (double) Coordinate2Long.unpackX(chunkCoordinate) * EngineSetting.CHUNK_SIZE + local.x,
                (double) Coordinate2Long.unpackY(chunkCoordinate) * EngineSetting.CHUNK_SIZE + local.z);
    }

    // The away life lived at a world block: the one the biome most of the ground there is names, an ocean counted
    // only where open water stands, or its world's
    public AwayLifeHandle getAwayLifeAt(WorldHandle worldHandle, double worldX, double worldZ) {

        worldGenerationManager.sampleSurface(worldHandle, worldX, worldZ, sampleScratch);

        BiomeHandle biome = resolveDominantBiome(sampleScratch, sampleScratch.isOpenWater());
        String awayLifeName = biome != null && biome.hasAwayLife()
                ? biome.getAwayLifeName()
                : worldHandle.getAwayLifeName();

        return getAwayLifeHandleFromAwayLifeName(awayLifeName);
    }

    // The biome that holds the most of a sampled point, oceans passed over unless counted, none when the sample holds
    // none
    private static BiomeHandle resolveDominantBiome(TerrainSurfaceSampleStruct sample, boolean countOceans) {

        BiomeHandle dominant = null;
        float weight = 0f;

        for (int i = 0; i < sample.getBlend().getCount(); i++) {

            if (sample.getBlend().getWeight(i) <= weight
                    || !countOceans && sample.getBlend().getBiome(i).hasOceanWater())
                continue;

            dominant = sample.getBlend().getBiome(i);
            weight = sample.getBlend().getWeight(i);
        }

        return dominant;
    }

    // Accessible \\

    public boolean hasAwayLife(String awayLifeName) {
        return RegistryUtility.getHandle(awayLifeName2AwayLifeID, awayLifeID2AwayLifeHandle, awayLifeName) != null;
    }

    public AwayLifeHandle getAwayLifeHandleFromAwayLifeName(String awayLifeName) {

        AwayLifeHandle handle = RegistryUtility.getHandle(
                awayLifeName2AwayLifeID, awayLifeID2AwayLifeHandle, awayLifeName);

        if (handle == null) {
            request(awayLifeName);
            handle = RegistryUtility.getHandle(awayLifeName2AwayLifeID, awayLifeID2AwayLifeHandle, awayLifeName);
        }

        if (handle == null)
            throwException("Away life \"" + awayLifeName + "\" was not registered after its on-demand load "
                    + "completed — check for a resource-name/path mismatch in the away life directory.");

        return handle;
    }

    public short getAwayLifeIDFromAwayLifeName(String awayLifeName) {
        return getAwayLifeHandleFromAwayLifeName(awayLifeName).getAwayLifeID();
    }

    public AwayLifeHandle getAwayLifeHandleFromAwayLifeID(short awayLifeID) {

        AwayLifeHandle handle = RegistryUtility.getHandle(awayLifeID2AwayLifeHandle, awayLifeID);

        if (handle == null)
            throwException("No handle registered for away life ID: " + awayLifeID);

        return handle;
    }
}
