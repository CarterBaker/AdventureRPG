package application.bootstrap.oceanpipeline.wavemanager;

import application.bootstrap.oceanpipeline.OceanSetting;
import application.bootstrap.oceanpipeline.tidemanager.TideManager;
import application.bootstrap.oceanpipeline.turbulencemanager.TurbulenceManager;
import application.bootstrap.oceanpipeline.util.OceanWaveUtility;
import application.bootstrap.oceanpipeline.wave.WaveInstance;
import application.bootstrap.physicspipeline.PhysicsSetting;
import application.bootstrap.shaderpipeline.texturemanager.TextureManager;
import application.bootstrap.vehiclepipeline.vehiclemanager.VehicleManager;
import application.bootstrap.weatherpipeline.windmanager.WindManager;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.blockmanager.BlockManager;
import application.bootstrap.worldpipeline.chunk.ChunkInstance;
import application.bootstrap.worldpipeline.grid.GridInstance;
import application.bootstrap.worldpipeline.util.LiquidColumnUtility;
import application.bootstrap.worldpipeline.util.WorldWrapUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.worldmanager.WorldManager;
import application.bootstrap.worldpipeline.worldstreammanager.WorldStreamManager;
import application.kernel.windowpipeline.window.WindowInstance;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.mathematics.extras.Coordinate2Long;
import engine.util.mathematics.vectors.Vector2;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class WaveManager extends ManagerPackage {

    /*
     * Owns the sea surface. The wave set follows the prevailing wind, long
     * swell and short chop each snapped to the world's wrap period, and every
     * grid gets its phases, its sea-state noise offset and its camera's
     * submersion each frame. The surface at any point is the live tide plus
     * the wave sum, scaled by a sea state built from weather turbulence, the
     * drifting sea noise and the exposure of the water there. The sea noise
     * is baked once into a tiling map, kept here for the CPU samples and
     * uploaded once as the texture the shaders read, and each world's noise
     * period is a whole number of its tiles so it closes up across the wrap.
     * The sample
     * methods are the CPU copy of exactly what OceanSurface.glsl tessellates,
     * for physics and gameplay: sampleWaterSurface() is the surface a swimmer
     * floats on, and sampleSurfaceMotion() how fast that surface rises and how
     * the water under it moves, the orbit every wave drives through the water
     * fading with depth. Resolves in LATE_UPDATE, after turbulence and
     * exposure, once every grid's reference chunk is final. A camera inside
     * the dry hull of a vehicle is never under the sea.
     */

    // Internal
    private TurbulenceManager turbulenceManager;
    private TideManager tideManager;
    private WindManager windManager;
    private WorldManager worldManager;
    private WorldStreamManager worldStreamManager;
    private BlockManager blockManager;
    private VehicleManager vehicleManager;
    private TextureManager textureManager;

    // Waves
    private WorldHandle waveWorldHandle;
    private double[] waveVectorX;
    private double[] waveVectorZ;
    private double[] waveAngularSpeed;
    private double[] waveNumber;
    private float[] waveShare;
    private float shapeMean;

    // Sea Noise
    private float[] seaNoiseMap;
    private int seaNoiseTexture;
    private int noisePeriodX;
    private int noisePeriodZ;
    private double noiseCellsPerBlockX;
    private double noiseCellsPerBlockZ;
    private double driftDirectionX;
    private double driftDirectionZ;

    // Internal \\

    @Override
    protected void create() {

        // Waves
        this.waveVectorX = new double[OceanSetting.OCEAN_WAVE_COUNT];
        this.waveVectorZ = new double[OceanSetting.OCEAN_WAVE_COUNT];
        this.waveAngularSpeed = new double[OceanSetting.OCEAN_WAVE_COUNT];
        this.waveNumber = new double[OceanSetting.OCEAN_WAVE_COUNT];
        this.waveShare = new float[OceanSetting.OCEAN_WAVE_COUNT];
        this.shapeMean = OceanWaveUtility.computeShapeMean(OceanSetting.OCEAN_WAVE_SHARPNESS);

        // Sea Noise
        this.seaNoiseMap = OceanWaveUtility.bakeSeaNoise();

        create(WaveBufferSystem.class);
    }

    @Override
    protected void get() {

        // Internal
        this.turbulenceManager = get(TurbulenceManager.class);
        this.tideManager = get(TideManager.class);
        this.windManager = get(WindManager.class);
        this.worldManager = get(WorldManager.class);
        this.worldStreamManager = get(WorldStreamManager.class);
        this.blockManager = get(BlockManager.class);
        this.vehicleManager = get(VehicleManager.class);
        this.textureManager = get(TextureManager.class);
    }

    @Override
    protected void awake() {
        this.seaNoiseTexture = textureManager.createFloatTexture2D(
                seaNoiseMap,
                OceanSetting.OCEAN_SEA_NOISE_MAP_SIZE,
                OceanSetting.OCEAN_SEA_NOISE_MAP_SIZE,
                OceanSetting.OCEAN_SEA_NOISE_CHANNELS,
                EngineSetting.GL_REPEAT,
                EngineSetting.GL_NEAREST);
    }

    @Override
    protected void lateUpdate() {

        WorldHandle activeWorldHandle = worldManager.getActiveWorld();

        if (activeWorldHandle == null)
            return;

        if (activeWorldHandle != waveWorldHandle)
            resolveWaveSet(activeWorldHandle);

        ObjectArrayList<GridInstance> grids = worldStreamManager.getGrids();
        Object[] elements = grids.elements();
        int size = grids.size();

        for (int i = 0; i < size; i++)
            resolveGrid((GridInstance) elements[i]);
    }

    @Override
    protected void dispose() {
        textureManager.deleteTexture2D(seaNoiseTexture);
    }

    // On-Demand \\

    public float sampleWaterSurface(
            ChunkInstance chunkInstance,
            long chunkCoordinate,
            int blockX,
            int waterY,
            int blockZ,
            float localX,
            float localZ) {

        GridInstance gridInstance = worldStreamManager.getGridForChunk(chunkCoordinate);
        float oceanSurfaceHeight = gridInstance == null
                ? tideManager.getSurfaceHeightBlocks()
                : sampleSurfaceHeightBlocks(
                        gridInstance,
                        toWorldBlockX(chunkCoordinate, localX),
                        toWorldBlockZ(chunkCoordinate, localZ));

        return resolveWaterSurface(chunkInstance, blockX, waterY, blockZ, oceanSurfaceHeight);
    }

    public void sampleSurfaceMotion(
            long chunkCoordinate,
            float localX,
            float localZ,
            float depthBlocks,
            Vector3 outMotion) {

        GridInstance gridInstance = worldStreamManager.getGridForChunk(chunkCoordinate);

        if (gridInstance == null) {
            outMotion.set(0f, 0f, 0f);
            return;
        }

        float relativeX = turbulenceManager.toRelativeX(gridInstance, toWorldBlockX(chunkCoordinate, localX));
        float relativeZ = turbulenceManager.toRelativeZ(gridInstance, toWorldBlockZ(chunkCoordinate, localZ));

        sampleMotion(
                gridInstance.getWaveInstance(),
                relativeX,
                relativeZ,
                sampleSeaStateRelative(gridInstance, relativeX, relativeZ),
                Math.max(0f, depthBlocks),
                outMotion);
    }

    public float sampleSurfaceHeightBlocks(GridInstance gridInstance, double worldBlockX, double worldBlockZ) {
        return sampleSurfaceHeightRelative(
                gridInstance,
                turbulenceManager.toRelativeX(gridInstance, worldBlockX),
                turbulenceManager.toRelativeZ(gridInstance, worldBlockZ));
    }

    public void sampleSurfaceSlope(
            GridInstance gridInstance,
            double worldBlockX,
            double worldBlockZ,
            Vector2 outSlope) {

        float relativeX = turbulenceManager.toRelativeX(gridInstance, worldBlockX);
        float relativeZ = turbulenceManager.toRelativeZ(gridInstance, worldBlockZ);

        sampleSlope(
                gridInstance.getWaveInstance(),
                relativeX,
                relativeZ,
                sampleSeaStateRelative(gridInstance, relativeX, relativeZ),
                outSlope);
    }

    public float sampleSeaState(GridInstance gridInstance, double worldBlockX, double worldBlockZ) {
        return sampleSeaStateRelative(
                gridInstance,
                turbulenceManager.toRelativeX(gridInstance, worldBlockX),
                turbulenceManager.toRelativeZ(gridInstance, worldBlockZ));
    }

    public float sampleWhitecap(GridInstance gridInstance, double worldBlockX, double worldBlockZ) {

        float relativeX = turbulenceManager.toRelativeX(gridInstance, worldBlockX);
        float relativeZ = turbulenceManager.toRelativeZ(gridInstance, worldBlockZ);
        float seaState = sampleSeaStateRelative(gridInstance, relativeX, relativeZ);
        float totalAmplitude = OceanWaveUtility.resolveChopAmplitudeBlocks(seaState)
                + OceanWaveUtility.resolveSwellAmplitudeBlocks(seaState);
        float crest = sampleDisplacement(gridInstance.getWaveInstance(), relativeX, relativeZ, seaState)
                / Math.max(totalAmplitude, OceanSetting.OCEAN_WAVE_AMPLITUDE_EPSILON);

        return OceanWaveUtility.resolveWhitecap(seaState, crest);
    }

    // Update \\

    private void resolveGrid(GridInstance gridInstance) {

        WaveInstance waveInstance = gridInstance.getWaveInstance();
        long reference = gridInstance.getActiveChunkCoordinate();
        double originX = (double) Coordinate2Long.unpackX(reference) * EngineSetting.CHUNK_SIZE;
        double originZ = (double) Coordinate2Long.unpackY(reference) * EngineSetting.CHUNK_SIZE;

        resolveWavePhases(waveInstance, originX, originZ);
        resolveNoiseOffset(waveInstance, originX, originZ);
        resolveCamera(gridInstance, waveInstance);
    }

    // Waves \\

    private void resolveWaveSet(WorldHandle activeWorldHandle) {

        Vector3 windDirection = windManager.getWindHandle().getGlobalWindDirection();

        double baseAngle = Math.atan2(windDirection.z, windDirection.x);
        double worldWidthBlocks = activeWorldHandle.getWorldScale().x;
        double worldHeightBlocks = activeWorldHandle.getWorldScale().y;
        float swellShareSum = 0f;
        float chopShareSum = 0f;

        for (int i = 0; i < OceanSetting.OCEAN_WAVE_COUNT; i++) {

            double angle = baseAngle + Math.toRadians(OceanSetting.OCEAN_WAVE_ANGLES_DEGREES[i]);
            double targetWaveNumber = EngineSetting.FULL_TURN_RADIANS_DOUBLE
                    / OceanSetting.OCEAN_WAVE_WAVELENGTHS_BLOCKS[i];

            waveVectorX[i] = snapToWrapPeriod(Math.cos(angle) * targetWaveNumber, worldWidthBlocks);
            waveVectorZ[i] = snapToWrapPeriod(Math.sin(angle) * targetWaveNumber, worldHeightBlocks);

            waveNumber[i] = Math.sqrt(waveVectorX[i] * waveVectorX[i] + waveVectorZ[i] * waveVectorZ[i]);
            waveAngularSpeed[i] = Math.sqrt(PhysicsSetting.GRAVITY_FORCE * waveNumber[i])
                    * OceanSetting.OCEAN_WAVE_SPEED_SCALE;
            waveShare[i] = OceanSetting.OCEAN_WAVE_AMPLITUDE_RATIOS[i];

            if (isSwell(i))
                swellShareSum += waveShare[i];
            else
                chopShareSum += waveShare[i];
        }

        for (int i = 0; i < OceanSetting.OCEAN_WAVE_COUNT; i++)
            waveShare[i] /= isSwell(i) ? swellShareSum : chopShareSum;

        resolveSeaNoise(windDirection, worldWidthBlocks, worldHeightBlocks);

        waveWorldHandle = activeWorldHandle;
    }

    private void resolveSeaNoise(Vector3 windDirection, double worldWidthBlocks, double worldHeightBlocks) {

        double horizontalLength = Math.sqrt(windDirection.x * windDirection.x + windDirection.z * windDirection.z);

        driftDirectionX = horizontalLength > 0.0 ? windDirection.x / horizontalLength : 1.0;
        driftDirectionZ = horizontalLength > 0.0 ? windDirection.z / horizontalLength : 0.0;

        double tileBlocks = OceanSetting.OCEAN_SEA_NOISE_CELL_BLOCKS * OceanSetting.OCEAN_SEA_NOISE_TILE_CELLS;

        noisePeriodX = Math.max(1, (int) Math.round(worldWidthBlocks / tileBlocks))
                * OceanSetting.OCEAN_SEA_NOISE_TILE_CELLS;
        noisePeriodZ = Math.max(1, (int) Math.round(worldHeightBlocks / tileBlocks))
                * OceanSetting.OCEAN_SEA_NOISE_TILE_CELLS;
        noiseCellsPerBlockX = noisePeriodX / worldWidthBlocks;
        noiseCellsPerBlockZ = noisePeriodZ / worldHeightBlocks;
    }

    private double snapToWrapPeriod(double waveVectorComponent, double periodBlocks) {

        double cyclesPerPeriod = EngineSetting.FULL_TURN_RADIANS_DOUBLE / periodBlocks;

        return Math.round(waveVectorComponent / cyclesPerPeriod) * cyclesPerPeriod;
    }

    private void resolveWavePhases(WaveInstance waveInstance, double originX, double originZ) {

        double elapsedSeconds = turbulenceManager.getElapsedSeconds();

        for (int i = 0; i < OceanSetting.OCEAN_WAVE_COUNT; i++) {

            double phase = waveVectorX[i] * originX + waveVectorZ[i] * originZ
                    - waveAngularSpeed[i] * elapsedSeconds;

            waveInstance.setWavePhase(i,
                    (float) (phase - Math.floor(phase / EngineSetting.FULL_TURN_RADIANS_DOUBLE)
                            * EngineSetting.FULL_TURN_RADIANS_DOUBLE));
        }
    }

    private void resolveNoiseOffset(WaveInstance waveInstance, double originX, double originZ) {

        double driftBlocks = turbulenceManager.getElapsedSeconds()
                * OceanSetting.OCEAN_SEA_NOISE_DRIFT_BLOCKS_PER_SECOND;
        double latticeX = (originX - driftDirectionX * driftBlocks) * noiseCellsPerBlockX;
        double latticeZ = (originZ - driftDirectionZ * driftBlocks) * noiseCellsPerBlockZ;

        waveInstance.setNoiseOffset(
                (float) (latticeX - Math.floor(latticeX / noisePeriodX) * noisePeriodX),
                (float) (latticeZ - Math.floor(latticeZ / noisePeriodZ) * noisePeriodZ));
    }

    private boolean isSwell(int waveIndex) {
        return waveIndex < OceanSetting.OCEAN_WAVE_SWELL_COUNT;
    }

    // Camera \\

    private void resolveCamera(GridInstance gridInstance, WaveInstance waveInstance) {

        WindowInstance windowInstance = gridInstance.getWindowInstance();
        float tideSurfaceHeight = tideManager.getSurfaceHeightBlocks();

        if (windowInstance == null || windowInstance.getActiveCamera() == null) {
            waveInstance.setCamera(false, tideSurfaceHeight, 0f);
            return;
        }

        Vector3 cameraPosition = windowInstance.getActiveCamera().getPosition();
        float oceanSurfaceHeight = sampleSurfaceHeightRelative(gridInstance, cameraPosition.x, cameraPosition.z);
        float submergedSurfaceHeight = resolveSubmergedSurface(gridInstance, cameraPosition, oceanSurfaceHeight);

        if (Float.isNaN(submergedSurfaceHeight)) {
            waveInstance.setCamera(false, oceanSurfaceHeight, 0f);
            return;
        }

        waveInstance.setCamera(true, submergedSurfaceHeight, Math.max(0f, submergedSurfaceHeight - cameraPosition.y));
    }

    private float resolveSubmergedSurface(GridInstance gridInstance, Vector3 position, float oceanSurfaceHeight) {

        int blockX = (int) Math.floor(position.x);
        int blockZ = (int) Math.floor(position.z);
        int totalY = (int) Math.floor(position.y);

        long chunkCoordinate = WorldWrapUtility.wrapAroundWorld(
                gridInstance.getWorldHandle(),
                Coordinate2Long.add(
                        gridInstance.getActiveChunkCoordinate(),
                        Math.floorDiv(blockX, EngineSetting.CHUNK_SIZE),
                        Math.floorDiv(blockZ, EngineSetting.CHUNK_SIZE)));
        ChunkInstance chunkInstance = gridInstance.getActiveChunks().get(chunkCoordinate);

        if (chunkInstance == null)
            return WorldSetting.LIQUID_NO_SURFACE;

        float chunkLocalX = position.x - Math.floorDiv(blockX, EngineSetting.CHUNK_SIZE) * EngineSetting.CHUNK_SIZE;
        float chunkLocalZ = position.z - Math.floorDiv(blockZ, EngineSetting.CHUNK_SIZE) * EngineSetting.CHUNK_SIZE;

        if (vehicleManager.isInsideHull(gridInstance.getWorldHandle(), chunkCoordinate, chunkLocalX, position.y,
                chunkLocalZ))
            return WorldSetting.LIQUID_NO_SURFACE;

        int localX = Math.floorMod(blockX, EngineSetting.CHUNK_SIZE);
        int localZ = Math.floorMod(blockZ, EngineSetting.CHUNK_SIZE);
        int waterY = LiquidColumnUtility.findWaterY(
                chunkInstance, blockManager, localX, totalY, localZ, tideManager.getSurfaceHeightBlocks());

        if (waterY == EngineSetting.INDEX_NOT_FOUND)
            return WorldSetting.LIQUID_NO_SURFACE;

        float surfaceHeight = resolveWaterSurface(chunkInstance, localX, waterY, localZ, oceanSurfaceHeight);

        return position.y < surfaceHeight ? surfaceHeight : WorldSetting.LIQUID_NO_SURFACE;
    }

    private float resolveWaterSurface(
            ChunkInstance chunkInstance,
            int blockX,
            int waterY,
            int blockZ,
            float oceanSurfaceHeight) {

        if (LiquidColumnUtility.isTidal(chunkInstance, blockX, waterY, blockZ))
            return oceanSurfaceHeight;

        return LiquidColumnUtility.findSurfaceHeight(chunkInstance, blockManager, blockX, waterY, blockZ);
    }

    // Sample \\

    private float sampleSeaStateRelative(GridInstance gridInstance, float relativeX, float relativeZ) {

        WaveInstance waveInstance = gridInstance.getWaveInstance();

        float turbulence = gridInstance.getTurbulenceInstance().sampleStrength(relativeX, relativeZ);
        float exposure = gridInstance.getExposureInstance().sample(relativeX, relativeZ);
        float noiseMultiplier = OceanWaveUtility.sampleSeaNoiseMultiplier(
                seaNoiseMap,
                relativeX * (float) noiseCellsPerBlockX + waveInstance.getNoiseOffsetX(),
                relativeZ * (float) noiseCellsPerBlockZ + waveInstance.getNoiseOffsetZ());

        return OceanWaveUtility.resolveSeaState(turbulence, noiseMultiplier, exposure);
    }

    private float sampleDisplacement(WaveInstance waveInstance, float relativeX, float relativeZ, float seaState) {

        float chopAmplitude = OceanWaveUtility.resolveChopAmplitudeBlocks(seaState);
        float swellAmplitude = OceanWaveUtility.resolveSwellAmplitudeBlocks(seaState);
        float displacement = 0f;

        for (int i = 0; i < OceanSetting.OCEAN_WAVE_COUNT; i++) {

            float amplitude = (isSwell(i) ? swellAmplitude : chopAmplitude) * waveShare[i];

            displacement += amplitude * OceanWaveUtility.shape(
                    resolveTheta(waveInstance, i, relativeX, relativeZ),
                    OceanSetting.OCEAN_WAVE_SHARPNESS,
                    shapeMean);
        }

        return displacement;
    }

    private void sampleSlope(
            WaveInstance waveInstance,
            float relativeX,
            float relativeZ,
            float seaState,
            Vector2 outSlope) {

        float chopAmplitude = OceanWaveUtility.resolveChopAmplitudeBlocks(seaState);
        float swellAmplitude = OceanWaveUtility.resolveSwellAmplitudeBlocks(seaState);
        float slopeX = 0f;
        float slopeZ = 0f;

        for (int i = 0; i < OceanSetting.OCEAN_WAVE_COUNT; i++) {

            float amplitude = (isSwell(i) ? swellAmplitude : chopAmplitude) * waveShare[i];
            float derivative = amplitude * OceanWaveUtility.shapeSlope(
                    resolveTheta(waveInstance, i, relativeX, relativeZ),
                    OceanSetting.OCEAN_WAVE_SHARPNESS,
                    shapeMean);

            slopeX += derivative * (float) waveVectorX[i];
            slopeZ += derivative * (float) waveVectorZ[i];
        }

        outSlope.set(slopeX, slopeZ);
    }

    private void sampleMotion(
            WaveInstance waveInstance,
            float relativeX,
            float relativeZ,
            float seaState,
            float depthBlocks,
            Vector3 outMotion) {

        float chopAmplitude = OceanWaveUtility.resolveChopAmplitudeBlocks(seaState);
        float swellAmplitude = OceanWaveUtility.resolveSwellAmplitudeBlocks(seaState);
        float rise = 0f;
        float currentX = 0f;
        float currentZ = 0f;

        for (int i = 0; i < OceanSetting.OCEAN_WAVE_COUNT; i++) {

            float amplitude = (isSwell(i) ? swellAmplitude : chopAmplitude) * waveShare[i];
            float theta = resolveTheta(waveInstance, i, relativeX, relativeZ);
            float angularSpeed = (float) waveAngularSpeed[i];

            rise -= amplitude * angularSpeed
                    * OceanWaveUtility.shapeSlope(theta, OceanSetting.OCEAN_WAVE_SHARPNESS, shapeMean);

            if (waveNumber[i] <= 0.0)
                continue;

            float orbital = amplitude * angularSpeed
                    * OceanWaveUtility.shape(theta, OceanSetting.OCEAN_WAVE_SHARPNESS, shapeMean)
                    * (float) (Math.exp(-waveNumber[i] * depthBlocks) / waveNumber[i]);

            currentX += orbital * (float) waveVectorX[i];
            currentZ += orbital * (float) waveVectorZ[i];
        }

        outMotion.set(currentX, rise, currentZ);
    }

    private float resolveTheta(WaveInstance waveInstance, int waveIndex, float relativeX, float relativeZ) {
        return (float) waveVectorX[waveIndex] * relativeX + (float) waveVectorZ[waveIndex] * relativeZ
                + waveInstance.getWavePhase(waveIndex);
    }

    private float sampleSurfaceHeightRelative(GridInstance gridInstance, float relativeX, float relativeZ) {

        float seaState = sampleSeaStateRelative(gridInstance, relativeX, relativeZ);

        return tideManager.getSurfaceHeightBlocks()
                + sampleDisplacement(gridInstance.getWaveInstance(), relativeX, relativeZ, seaState);
    }

    // Grid \\

    private double toWorldBlockX(long chunkCoordinate, float localX) {
        return (double) Coordinate2Long.unpackX(chunkCoordinate) * EngineSetting.CHUNK_SIZE + localX;
    }

    private double toWorldBlockZ(long chunkCoordinate, float localZ) {
        return (double) Coordinate2Long.unpackY(chunkCoordinate) * EngineSetting.CHUNK_SIZE + localZ;
    }

    // Grid Factory \\

    public WaveInstance createWaveInstance() {

        WaveInstance waveInstance = create(WaveInstance.class);

        waveInstance.constructor();

        return waveInstance;
    }

    // Accessible \\

    public float getWaveVectorX(int waveIndex) {
        return (float) waveVectorX[waveIndex];
    }

    public float getWaveVectorZ(int waveIndex) {
        return (float) waveVectorZ[waveIndex];
    }

    public float getWaveShare(int waveIndex) {
        return waveShare[waveIndex];
    }

    public float getShapeMean() {
        return shapeMean;
    }

    public int getSeaNoiseTexture() {
        return seaNoiseTexture;
    }

    public int getNoisePeriodX() {
        return noisePeriodX;
    }

    public int getNoisePeriodZ() {
        return noisePeriodZ;
    }

    public float getNoiseCellsPerBlockX() {
        return (float) noiseCellsPerBlockX;
    }

    public float getNoiseCellsPerBlockZ() {
        return (float) noiseCellsPerBlockZ;
    }
}
