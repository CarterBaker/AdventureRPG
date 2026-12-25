package application.bootstrap.weatherpipeline.snowmanager;

import application.bootstrap.weatherpipeline.WeatherSetting;
import application.bootstrap.weatherpipeline.snow.SnowHandle;
import application.bootstrap.weatherpipeline.snow.SnowInstance;
import application.bootstrap.weatherpipeline.snow.SnowPressStruct;
import application.bootstrap.weatherpipeline.snow.SnowPuffRingStruct;
import application.bootstrap.worldpipeline.blockmanager.BlockManager;
import application.bootstrap.worldpipeline.chunk.ChunkInstance;
import application.bootstrap.worldpipeline.grid.GridInstance;
import application.bootstrap.worldpipeline.util.ColumnHeightUtility;
import application.bootstrap.worldpipeline.util.ParticleUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.worldstreammanager.WorldStreamManager;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.mathematics.extras.Coordinate2Long;
import engine.util.registry.RegistryUtility;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class SnowManager extends ManagerPackage {

    /*
     * Owns the palette of snows, one named by every planet cold enough for
     * any, and keeps the snow lying around each grid current. SnowPackBranch
     * works out how deep it lies, SnowBufferSystem hands it to the shaders,
     * and getDepthAt() answers for a body, a tool or a sound standing in it.
     * press() leaves a foot, a body or a blade's mark, which SnowTrailBranch
     * keeps and SnowTrailBufferSystem shows, getStandingAt() answers for what
     * still stands in one, and bare() leaves none on a column just built up or
     * dug down. puff() throws up flakes, which every window near enough draws.
     */

    // Internal
    private WorldStreamManager worldStreamManager;
    private BlockManager blockManager;

    // Palette
    private Object2IntOpenHashMap<String> snowName2SnowID;
    private ObjectArrayList<SnowHandle> snowID2SnowHandle;

    // Branches
    private SnowPackBranch snowPackBranch;
    private SnowBufferSystem snowBufferSystem;
    private SnowTrailBranch snowTrailBranch;
    private SnowTrailBufferSystem snowTrailBufferSystem;

    // Puffs
    private SnowPuffRingStruct snowPuffRingStruct;

    // Internal \\

    @Override
    protected void create() {

        // Palette
        this.snowName2SnowID = RegistryUtility.createNameIndex();
        this.snowID2SnowHandle = RegistryUtility.createPalette();

        // Branches
        this.snowPackBranch = create(SnowPackBranch.class);
        this.snowBufferSystem = create(SnowBufferSystem.class);
        this.snowTrailBranch = create(SnowTrailBranch.class);
        this.snowTrailBufferSystem = create(SnowTrailBufferSystem.class);

        // Puffs
        this.snowPuffRingStruct = new SnowPuffRingStruct();

        create(SnowLoader.class);
    }

    @Override
    protected void get() {

        this.worldStreamManager = get(WorldStreamManager.class);
        this.blockManager = get(BlockManager.class);
    }

    // Management \\

    short registerSnowName(String snowName) {
        return (short) RegistryUtility.registerID(
                snowName2SnowID, snowID2SnowHandle, snowName, EngineSetting.REGISTRY_SHORT_ID_COUNT);
    }

    void addSnowHandle(SnowHandle snowHandle) {
        snowID2SnowHandle.set(snowHandle.getSnowID(), snowHandle);
    }

    // On-Demand \\

    public void request(String snowName) {
        ((SnowLoader) internalLoader).request(snowName);
    }

    // Update \\

    @Override
    protected void update() {

        ObjectArrayList<GridInstance> grids = worldStreamManager.getGrids();
        Object[] elements = grids.elements();
        int size = grids.size();

        for (int i = 0; i < size; i++)
            updateGrid((GridInstance) elements[i]);

        snowTrailBranch.getPressedTiles().clear();
    }

    private void updateGrid(GridInstance gridInstance) {

        SnowInstance snowInstance = gridInstance.getSnowInstance();
        String snowName = gridInstance.getWorldHandle().getSnowName();
        boolean pending = snowInstance.isPending();

        if (snowName.equals(WeatherSetting.SNOW_NONE))
            snowInstance.clear();
        else
            snowPackBranch.follow(gridInstance, snowInstance, getSnowHandleFromSnowName(snowName));

        boolean moved = snowBufferSystem.resolveWindow(gridInstance, snowInstance);

        if (snowInstance.isLying()) {
            snowTrailBranch.advanceFall(gridInstance, snowInstance.getSnowHandle());
            moved |= snowTrailBufferSystem.follow(
                    gridInstance, snowInstance, snowTrailBranch.getTrail(gridInstance.getWorldHandle()),
                    snowTrailBranch.getPressedTiles());
        }

        if (moved
                || (pending && !snowInstance.isPending())
                || snowInstance.hasBlendMoved())
            snowBufferSystem.pushData(gridInstance, snowInstance);
    }

    // Depth \\

    public float getDepthAt(WorldHandle worldHandle, long chunkCoordinate, float x, float y, float z) {

        GridInstance gridInstance = worldStreamManager.getGridForChunk(chunkCoordinate);

        if (gridInstance == null || gridInstance.getWorldHandle() != worldHandle
                || !gridInstance.getSnowInstance().isLying())
            return 0f;

        float depth = gridInstance.getSnowInstance().resolveDepth(
                Coordinate2Long.unpackX(chunkCoordinate), Coordinate2Long.unpackY(chunkCoordinate), x, y, z);

        return depth > 0f && isOpen(worldHandle, chunkCoordinate, x, y, z) ? depth : 0f;
    }

    private boolean isOpen(WorldHandle worldHandle, long chunkCoordinate, float x, float y, float z) {
        return ColumnHeightUtility.findColumnTop(
                worldStreamManager, blockManager, worldHandle,
                Coordinate2Long.unpackX(chunkCoordinate) * EngineSetting.CHUNK_SIZE + (int) Math.floor(x),
                Coordinate2Long.unpackY(chunkCoordinate) * EngineSetting.CHUNK_SIZE + (int) Math.floor(z))
                <= Math.ceil(y - WeatherSetting.SNOW_GROUND_EPSILON);
    }

    // Trail \\

    public void press(WorldHandle worldHandle, long chunkCoordinate, SnowPressStruct snowPressStruct) {
        snowTrailBranch.press(worldHandle, chunkCoordinate, snowPressStruct);
    }

    public float getStandingAt(WorldHandle worldHandle, long chunkCoordinate, float x, float y, float z) {
        return snowTrailBranch.resolveStandingAt(worldHandle, chunkCoordinate, x, y, z);
    }

    public void bare(ChunkInstance chunkInstance, int blockX, int blockZ) {

        WorldHandle worldHandle = chunkInstance.getWorldHandle();
        GridInstance gridInstance = worldStreamManager.getGridForChunk(chunkInstance.getCoordinate());

        if (gridInstance != null && gridInstance.getWorldHandle() == worldHandle
                && gridInstance.getSnowInstance().isLying())
            snowTrailBranch.bare(chunkInstance, blockX, blockZ);
    }

    // Puffs \\

    public void puff(
            WorldHandle worldHandle,
            SnowHandle snowHandle,
            long chunkCoordinate,
            float x,
            float y,
            float z,
            int flakeCount,
            float speed) {
        snowPuffRingStruct.add(
                worldHandle,
                snowHandle,
                ParticleUtility.resolveOriginX(chunkCoordinate) + x,
                y,
                ParticleUtility.resolveOriginZ(chunkCoordinate) + z,
                flakeCount,
                speed);
    }

    // Grid Factory \\

    public SnowInstance createSnowInstance() {

        SnowInstance snowInstance = create(SnowInstance.class);

        snowInstance.constructor();

        return snowInstance;
    }

    public void closeSnowInstance(SnowInstance snowInstance) {
        snowTrailBufferSystem.close(snowInstance);
    }

    // Accessible \\

    SnowPuffRingStruct getPuffs() {
        return snowPuffRingStruct;
    }

    public SnowHandle getSnowHandle(WorldHandle worldHandle) {
        return getSnowHandleFromSnowName(worldHandle.getSnowName());
    }

    public SnowHandle findSnowHandle(WorldHandle worldHandle) {
        return worldHandle.getSnowName().equals(WeatherSetting.SNOW_NONE) ? null : getSnowHandle(worldHandle);
    }

    public boolean hasSnow(String snowName) {
        return RegistryUtility.getHandle(snowName2SnowID, snowID2SnowHandle, snowName) != null;
    }

    public SnowHandle getSnowHandleFromSnowName(String snowName) {

        if (!hasSnow(snowName))
            request(snowName);

        return RegistryUtility.getHandle(snowName2SnowID, snowID2SnowHandle, snowName);
    }
}
