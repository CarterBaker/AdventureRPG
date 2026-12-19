package application.bootstrap.oceanpipeline.wavemanager;

import application.bootstrap.oceanpipeline.OceanSetting;
import application.bootstrap.oceanpipeline.exposure.ExposureInstance;
import application.bootstrap.oceanpipeline.tidemanager.TideManager;
import application.bootstrap.oceanpipeline.turbulence.TurbulenceInstance;
import application.bootstrap.oceanpipeline.turbulencemanager.TurbulenceManager;
import application.bootstrap.oceanpipeline.wave.WaveInstance;
import application.bootstrap.shaderpipeline.ubo.UBOInstance;
import application.bootstrap.shaderpipeline.ubomanager.UBOManager;
import application.bootstrap.vehiclepipeline.vehiclemanager.VehicleHullMaskSystem;
import application.bootstrap.worldpipeline.grid.GridInstance;
import application.bootstrap.worldpipeline.worldstreammanager.WorldStreamManager;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import engine.util.mathematics.vectors.Vector2;
import engine.util.mathematics.vectors.Vector4;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class WaveBufferSystem extends SystemPackage {

    /*
     * Mirrors everything the water shaders need into each grid's own OceanData
     * UBO every frame: the wave set with this grid's phases, the turbulence
     * cells with their strengths packed four to a vector, the exposure window
     * packed the same way, the sea-state noise lattice, the surface, the
     * camera's submersion and the masks VehicleHullMaskSystem writes to keep
     * the sea out of hulls. Every tuning value the CPU sampler also reads is
     * sent from OceanSetting here, so the shader never carries its own copy.
     * Runs in LATE_UPDATE after WaveManager, for the same reason
     * WeatherMapBufferSystem does: every position is relative to a reference
     * chunk that is only final once FIXED_UPDATE has moved the player.
     */

    // Internal
    private WaveManager waveManager;
    private TurbulenceManager turbulenceManager;
    private TideManager tideManager;
    private UBOManager uboManager;
    private WorldStreamManager worldStreamManager;
    private VehicleHullMaskSystem vehicleHullMaskSystem;

    // Buffer
    private Vector4[] waves;
    private Vector4[] cells;
    private Vector4[] strengths;
    private Vector4[] exposure;
    private Vector4 surface;
    private Vector4 waveScale;
    private Vector4 seaState;
    private Vector4 whitecap;
    private Vector4 noise;
    private Vector4 noiseShape;
    private Vector2 noisePeriod;
    private Vector4 exposureGrid;
    private Vector4 camera;
    private Vector4 tessellation;
    private Vector4[] hulls;

    // Internal \\

    @Override
    protected void create() {

        // Buffer
        this.waves = allocate(OceanSetting.OCEAN_WAVE_COUNT);
        this.cells = allocate(OceanSetting.OCEAN_TURBULENCE_UBO_MAX_ENTRIES);
        this.strengths = allocate(OceanSetting.OCEAN_TURBULENCE_STRENGTH_VECTORS);
        this.exposure = allocate(OceanSetting.OCEAN_EXPOSURE_VECTOR_COUNT);
        this.surface = new Vector4();
        this.waveScale = new Vector4(
                OceanSetting.OCEAN_WAVE_CHOP_AMPLITUDE_PER_SEA_STATE,
                OceanSetting.OCEAN_WAVE_CHOP_MAX_AMPLITUDE_BLOCKS,
                OceanSetting.OCEAN_WAVE_SWELL_AMPLITUDE_PER_SEA_STATE,
                OceanSetting.OCEAN_WAVE_SWELL_MAX_AMPLITUDE_BLOCKS);
        this.seaState = new Vector4();
        this.whitecap = new Vector4(
                OceanSetting.OCEAN_WHITECAP_SEA_STATE_START,
                OceanSetting.OCEAN_WHITECAP_SEA_STATE_FULL,
                OceanSetting.OCEAN_WHITECAP_CREST_START,
                OceanSetting.OCEAN_WAVE_AMPLITUDE_EPSILON);
        this.noise = new Vector4();
        this.noiseShape = new Vector4(
                OceanSetting.OCEAN_SEA_NOISE_MIN,
                OceanSetting.OCEAN_SEA_NOISE_MAX,
                OceanSetting.OCEAN_SEA_NOISE_CONTRAST,
                OceanSetting.OCEAN_SEA_NOISE_DETAIL_WEIGHT);
        this.noisePeriod = new Vector2();
        this.exposureGrid = new Vector4();
        this.camera = new Vector4();
        this.tessellation = new Vector4(
                OceanSetting.OCEAN_TESSELLATION_NEAR_RADIUS_CHUNKS,
                OceanSetting.OCEAN_TESSELLATION_MID_RADIUS_CHUNKS,
                OceanSetting.OCEAN_TESSELLATION_FAR_RADIUS_CHUNKS,
                OceanSetting.OCEAN_TESSELLATION_FADE_CHUNKS);
        this.hulls = allocate(OceanSetting.OCEAN_HULL_VECTOR_COUNT);
    }

    @Override
    protected void get() {

        // Internal
        this.waveManager = get(WaveManager.class);
        this.turbulenceManager = get(TurbulenceManager.class);
        this.tideManager = get(TideManager.class);
        this.uboManager = get(UBOManager.class);
        this.worldStreamManager = get(WorldStreamManager.class);
        this.vehicleHullMaskSystem = get(VehicleHullMaskSystem.class);
    }

    // Update \\

    @Override
    protected void lateUpdate() {

        ObjectArrayList<GridInstance> grids = worldStreamManager.getGrids();
        Object[] elements = grids.elements();
        int size = grids.size();

        for (int i = 0; i < size; i++)
            pushGrid((GridInstance) elements[i]);
    }

    private void pushGrid(GridInstance gridInstance) {

        TurbulenceInstance turbulenceInstance = gridInstance.getTurbulenceInstance();
        WaveInstance waveInstance = gridInstance.getWaveInstance();

        writeWaves(waveInstance);
        writeExposure(gridInstance.getExposureInstance());

        int cellCount = writeCells(turbulenceInstance);
        int hullCount = vehicleHullMaskSystem.writeHullMasks(gridInstance, hulls);

        surface.set(
                tideManager.getSurfaceHeightBlocks(),
                tideManager.getTideOffsetBlocks(),
                turbulenceInstance.getAmbientStrength(),
                (float) (turbulenceManager.getElapsedSeconds() % OceanSetting.OCEAN_WAVE_TIME_WRAP_SECONDS));
        seaState.set(
                OceanSetting.OCEAN_SEA_STATE_CALM,
                OceanSetting.OCEAN_WAVE_SWELL_SEA_STATE_START,
                OceanSetting.OCEAN_WAVE_SHARPNESS,
                waveManager.getShapeMean());
        noise.set(
                waveInstance.getNoiseOffsetX(),
                waveInstance.getNoiseOffsetZ(),
                waveManager.getNoiseCellsPerBlockX(),
                waveManager.getNoiseCellsPerBlockZ());
        noisePeriod.set(waveManager.getNoisePeriodX(), waveManager.getNoisePeriodZ());
        camera.set(
                waveInstance.isCameraSubmerged() ? 1f : 0f,
                waveInstance.getCameraSurfaceHeightBlocks(),
                waveInstance.getCameraDepthBlocks(),
                0f);

        UBOInstance oceanUBOInstance = gridInstance.getOceanDataUBO();

        oceanUBOInstance.updateUniform(OceanSetting.UNIFORM_OCEAN_WAVES, waves);
        oceanUBOInstance.updateUniform(OceanSetting.UNIFORM_OCEAN_TURBULENCE_CELLS, cells);
        oceanUBOInstance.updateUniform(OceanSetting.UNIFORM_OCEAN_TURBULENCE_STRENGTHS, strengths);
        oceanUBOInstance.updateUniform(OceanSetting.UNIFORM_OCEAN_EXPOSURE, exposure);
        oceanUBOInstance.updateUniform(OceanSetting.UNIFORM_OCEAN_SURFACE, surface);
        oceanUBOInstance.updateUniform(OceanSetting.UNIFORM_OCEAN_WAVE_SCALE, waveScale);
        oceanUBOInstance.updateUniform(OceanSetting.UNIFORM_OCEAN_SEA_STATE, seaState);
        oceanUBOInstance.updateUniform(OceanSetting.UNIFORM_OCEAN_WHITECAP, whitecap);
        oceanUBOInstance.updateUniform(OceanSetting.UNIFORM_OCEAN_NOISE, noise);
        oceanUBOInstance.updateUniform(OceanSetting.UNIFORM_OCEAN_NOISE_SHAPE, noiseShape);
        oceanUBOInstance.updateUniform(OceanSetting.UNIFORM_OCEAN_EXPOSURE_GRID, exposureGrid);
        oceanUBOInstance.updateUniform(OceanSetting.UNIFORM_OCEAN_CAMERA, camera);
        oceanUBOInstance.updateUniform(OceanSetting.UNIFORM_OCEAN_TESSELLATION, tessellation);
        oceanUBOInstance.updateUniform(OceanSetting.UNIFORM_OCEAN_NOISE_PERIOD, noisePeriod);
        oceanUBOInstance.updateUniform(OceanSetting.UNIFORM_OCEAN_TURBULENCE_COUNT, cellCount);
        oceanUBOInstance.updateUniform(OceanSetting.UNIFORM_OCEAN_HULLS, hulls);
        oceanUBOInstance.updateUniform(OceanSetting.UNIFORM_OCEAN_HULL_COUNT, hullCount);

        uboManager.push(oceanUBOInstance);
    }

    private void writeWaves(WaveInstance waveInstance) {
        for (int i = 0; i < OceanSetting.OCEAN_WAVE_COUNT; i++)
            waves[i].set(
                    waveManager.getWaveVectorX(i),
                    waveManager.getWaveVectorZ(i),
                    waveInstance.getWavePhase(i),
                    waveManager.getWaveShare(i));
    }

    private void writeExposure(ExposureInstance exposureInstance) {

        int valueCount = OceanSetting.OCEAN_EXPOSURE_GRID_SIZE * OceanSetting.OCEAN_EXPOSURE_GRID_SIZE;

        for (int i = 0; i < valueCount; i++)
            setPacked(exposure, i, OceanSetting.OCEAN_EXPOSURE_VALUES_PER_VECTOR, exposureInstance.getExposure(i));

        exposureGrid.set(
                exposureInstance.getOriginXBlocks(),
                exposureInstance.getOriginZBlocks(),
                OceanSetting.OCEAN_EXPOSURE_CELL_BLOCKS,
                OceanSetting.OCEAN_EXPOSURE_GRID_SIZE);
    }

    private int writeCells(TurbulenceInstance turbulenceInstance) {

        int cellCount = turbulenceInstance.getCellCount();

        for (int i = 0; i < cellCount; i++) {

            cells[i].set(
                    turbulenceInstance.getCellCenterX(i),
                    turbulenceInstance.getCellCenterZ(i),
                    turbulenceInstance.getCellRadius(i),
                    turbulenceInstance.getCellWeight(i));

            setPacked(strengths, i, OceanSetting.OCEAN_TURBULENCE_STRENGTHS_PER_VECTOR,
                    turbulenceInstance.getCellStrength(i));
        }

        return cellCount;
    }

    private void setPacked(Vector4[] packedArray, int valueIndex, int valuesPerVector, float value) {

        Vector4 packed = packedArray[valueIndex / valuesPerVector];

        switch (valueIndex % valuesPerVector) {
            case EngineSetting.AXIS_X -> packed.x = value;
            case EngineSetting.AXIS_Y -> packed.y = value;
            case EngineSetting.AXIS_Z -> packed.z = value;
            default -> packed.w = value;
        }
    }

    // Utility \\

    private static Vector4[] allocate(int size) {

        Vector4[] array = new Vector4[size];

        for (int i = 0; i < size; i++)
            array[i] = new Vector4();

        return array;
    }
}
