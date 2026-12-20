package application.bootstrap.worldpipeline.awaylifemanager;

import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.worldpipeline.awaylife.AwayLifeHandle;
import application.bootstrap.worldpipeline.awaylife.AwayLifeRecordInstance;
import application.bootstrap.worldpipeline.biome.BiomeHandle;
import application.bootstrap.worldpipeline.grid.GridInstance;
import application.bootstrap.worldpipeline.util.WorldPositionUtility;
import application.bootstrap.worldpipeline.world.GlobeFrameStruct;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.world.WorldPositionStruct;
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

    // Scratch
    private TerrainSurfaceSampleStruct scratchTerrainSurfaceSampleStruct;
    private GlobeFrameStruct globeFrameStruct;
    private WorldPositionStruct canonicalScratchWorldPositionStruct;

    // Internal \\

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
        this.scratchTerrainSurfaceSampleStruct = new TerrainSurfaceSampleStruct();
        this.globeFrameStruct = new GlobeFrameStruct();
        this.canonicalScratchWorldPositionStruct = new WorldPositionStruct();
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

    // Update \\

    @Override
    protected void update() {
        awayLifeSetDownBranch.stand();
    }

    // Stay \\

    public boolean resume(EntityInstance entityInstance, AwayLifeRecordInstance awayLifeRecordInstance) {
        return awayLifeStayBranch.resume(entityInstance, awayLifeRecordInstance);
    }

    // Land \\

    public AwayLifeHandle getAwayLifeAt(EntityInstance entityInstance) {

        GridInstance gridInstance = worldStreamManager.getGridForFocal(entityInstance);
        WorldPositionStruct worldPositionStruct = entityInstance.getWorldPositionStruct();

        if (gridInstance != null) {
            WorldPositionUtility.toCanonical(gridInstance, worldPositionStruct, globeFrameStruct,
                    canonicalScratchWorldPositionStruct);
            worldPositionStruct = canonicalScratchWorldPositionStruct;
        }

        long chunkCoordinate = worldPositionStruct.getChunkCoordinate();
        Vector3 local = worldPositionStruct.getPosition();

        return getAwayLifeAt(
                entityInstance.getWorldHandle(),
                (double) Coordinate2Long.unpackX(chunkCoordinate) * EngineSetting.CHUNK_SIZE + local.x,
                (double) Coordinate2Long.unpackY(chunkCoordinate) * EngineSetting.CHUNK_SIZE + local.z);
    }

    public AwayLifeHandle getAwayLifeAt(WorldHandle worldHandle, double worldX, double worldZ) {

        worldGenerationManager.sampleSurface(worldHandle, worldX, worldZ, scratchTerrainSurfaceSampleStruct);

        BiomeHandle biomeHandle = resolveDominantBiome(scratchTerrainSurfaceSampleStruct,
                scratchTerrainSurfaceSampleStruct.isOpenWater());
        String awayLifeName = biomeHandle != null && biomeHandle.hasAwayLife()
                ? biomeHandle.getAwayLifeName()
                : worldHandle.getAwayLifeName();

        return getAwayLifeHandleFromAwayLifeName(awayLifeName);
    }

    private static BiomeHandle resolveDominantBiome(
            TerrainSurfaceSampleStruct terrainSurfaceSampleStruct,
            boolean countOceans) {

        BiomeHandle biomeHandle = null;
        float weight = 0f;

        for (int i = 0; i < terrainSurfaceSampleStruct.getBlend().getCount(); i++) {

            if (terrainSurfaceSampleStruct.getBlend().getWeight(i) <= weight
                    || !countOceans && terrainSurfaceSampleStruct.getBlend().getBiome(i).hasOceanWater())
                continue;

            biomeHandle = terrainSurfaceSampleStruct.getBlend().getBiome(i);
            weight = terrainSurfaceSampleStruct.getBlend().getWeight(i);
        }

        return biomeHandle;
    }

    // Accessible \\

    public boolean hasAwayLife(String awayLifeName) {
        return RegistryUtility.getHandle(awayLifeName2AwayLifeID, awayLifeID2AwayLifeHandle, awayLifeName) != null;
    }

    public AwayLifeHandle getAwayLifeHandleFromAwayLifeName(String awayLifeName) {

        AwayLifeHandle awayLifeHandle = RegistryUtility.getHandle(
                awayLifeName2AwayLifeID, awayLifeID2AwayLifeHandle, awayLifeName);

        if (awayLifeHandle == null) {
            request(awayLifeName);
            awayLifeHandle = RegistryUtility.getHandle(awayLifeName2AwayLifeID, awayLifeID2AwayLifeHandle,
                    awayLifeName);
        }

        if (awayLifeHandle == null)
            throwException("Away life \"" + awayLifeName + "\" was not registered after its on-demand load "
                    + "completed — check for a resource-name/path mismatch in the away life directory.");

        return awayLifeHandle;
    }

    public short getAwayLifeIDFromAwayLifeName(String awayLifeName) {
        return getAwayLifeHandleFromAwayLifeName(awayLifeName).getAwayLifeID();
    }

    public AwayLifeHandle getAwayLifeHandleFromAwayLifeID(short awayLifeID) {

        AwayLifeHandle awayLifeHandle = RegistryUtility.getHandle(awayLifeID2AwayLifeHandle, awayLifeID);

        if (awayLifeHandle == null)
            throwException("No handle registered for away life ID: " + awayLifeID);

        return awayLifeHandle;
    }
}
