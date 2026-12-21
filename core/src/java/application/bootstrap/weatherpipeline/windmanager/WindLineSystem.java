package application.bootstrap.weatherpipeline.windmanager;

import java.util.SplittableRandom;

import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.playermanager.PlayerManager;
import application.bootstrap.geometrypipeline.compositebuffer.CompositeBufferInstance;
import application.bootstrap.geometrypipeline.compositebuffermanager.CompositeBufferManager;
import application.bootstrap.geometrypipeline.meshmanager.PrimitiveMeshBranch;
import application.bootstrap.renderpipeline.rendermanager.RenderManager;
import application.bootstrap.shaderpipeline.material.MaterialInstance;
import application.bootstrap.shaderpipeline.materialmanager.MaterialManager;
import application.bootstrap.weatherpipeline.WeatherSetting;
import application.bootstrap.weatherpipeline.precipitationmanager.PrecipitationSystem;
import application.bootstrap.weatherpipeline.wind.WindInstance;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.blockmanager.BlockManager;
import application.bootstrap.worldpipeline.grid.GridInstance;
import application.bootstrap.worldpipeline.gridmanager.WorldSystem;
import application.bootstrap.worldpipeline.liquidmanager.WaterSystem;
import application.bootstrap.worldpipeline.particle.ParticlePoolStruct;
import application.bootstrap.worldpipeline.util.ColumnHeightUtility;
import application.bootstrap.worldpipeline.util.ParticleUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.worldstreammanager.WorldStreamManager;
import engine.assets.camera.CameraInstance;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import engine.util.mathematics.vectors.Vector3;

public class WindLineSystem extends SystemPackage {

    /*
     * Cartoon wind for this window. On a gust, white lines are drawn through the air the way a cartoon draws the
     * wind: each is inked in from its tail, runs mostly straight downwind with a gentle wave, curls once up and over
     * through a loop, and is then erased from its tail the way it came in. Every line stands in the world, spawned in
     * the open air ahead of the camera, clear of the ground beneath it, and carried downwind while it lives, so it
     * keeps its place as the camera turns and slides past with true parallax as it moves. All are drawn as ribbons
     * bent along their paths by the vertex shader, one instanced draw into the precipitation target, hidden behind
     * the scene by its depth. They come more often the harder the wind blows past a breeze, and none come under
     * water or while the camera stands under a roof or in a cave.
     */

    // Internal
    private PlayerManager playerManager;
    private ClockManager clockManager;
    private RenderManager renderManager;
    private MaterialManager materialManager;
    private PrimitiveMeshBranch primitiveMeshBranch;
    private CompositeBufferManager compositeBufferManager;
    private WorldStreamManager worldStreamManager;
    private BlockManager blockManager;
    private WorldSystem worldSystem;
    private WaterSystem waterSystem;
    private PrecipitationSystem precipitationSystem;

    // Draw
    private CompositeBufferInstance compositeBufferInstance;
    private MaterialInstance materialInstance;
    private float[] instance;

    // Lines
    private ParticlePoolStruct linesParticlePoolStruct;
    private SplittableRandom random;
    private float spawnDebt;

    // Internal \\

    @Override
    protected void create() {

        // Draw
        this.instance = new float[WeatherSetting.WIND_LINE_INSTANCE_FLOATS];

        // Lines
        this.linesParticlePoolStruct =
                new ParticlePoolStruct(WeatherSetting.WIND_LINE_CAPACITY, WeatherSetting.WIND_LINE_FLOATS);
        this.random = new SplittableRandom(WeatherSetting.WIND_LINE_RANDOM_SEED);
    }

    @Override
    protected void get() {

        this.playerManager = get(PlayerManager.class);
        this.clockManager = get(ClockManager.class);
        this.renderManager = get(RenderManager.class);
        this.materialManager = get(MaterialManager.class);
        this.primitiveMeshBranch = get(PrimitiveMeshBranch.class);
        this.compositeBufferManager = get(CompositeBufferManager.class);
        this.worldStreamManager = get(WorldStreamManager.class);
        this.blockManager = get(BlockManager.class);
        this.worldSystem = get(WorldSystem.class);
        this.waterSystem = get(WaterSystem.class);
        this.precipitationSystem = get(PrecipitationSystem.class);
    }

    @Override
    protected void awake() {

        // Draw
        this.compositeBufferInstance = create(CompositeBufferInstance.class);
        compositeBufferManager.constructor(
                compositeBufferInstance,
                primitiveMeshBranch.resolveRibbon(
                        WorldSetting.PARTICLE_RIBBON_MESH, WorldSetting.PARTICLE_VAO,
                        WorldSetting.PARTICLE_RIBBON_SEGMENTS),
                WeatherSetting.WIND_LINE_INSTANCE_ATTR_SIZES);
        this.materialInstance = materialManager.cloneMaterial(
                materialManager.getMaterialIDFromMaterialName(WeatherSetting.WIND_LINE_MATERIAL));

        ParticleUtility.bindSceneDepth(
                materialInstance,
                worldSystem.getWorldFbo().getDepthTexture(),
                waterSystem.getWaterFbo().getDepthTexture());
    }

    @Override
    protected void dispose() {
        compositeBufferManager.dispose(compositeBufferInstance);
    }

    // Update \\

    @Override
    protected void lateUpdate() {

        int windowID = context.getWindow().getWindowID();
        GridInstance gridInstance = worldSystem.getGridInstance();

        compositeBufferInstance.clear();

        if (gridInstance == null || !playerManager.hasPlayerForWindow(windowID) || waterSystem.isCameraSubmerged()) {
            linesParticlePoolStruct.clear();
            return;
        }

        EntityInstance playerEntityInstance = playerManager.getPlayerForWindow(windowID);
        WorldHandle worldHandle = playerEntityInstance.getWorldHandle();
        long chunkCoordinate = playerEntityInstance.getWorldPositionStruct().getChunkCoordinate();
        double originX = ParticleUtility.resolveOriginX(chunkCoordinate);
        double originZ = ParticleUtility.resolveOriginZ(chunkCoordinate);
        CameraInstance cameraInstance = context.getWindow().getActiveCamera();
        WindInstance windInstance = gridInstance.getWindInstance();
        float deltaTime = clockManager.isPaused() ? 0f : internal.getDeltaTime();

        advance(worldHandle, originX, originZ, cameraInstance.getPosition(), windInstance, deltaTime);
        spawn(worldHandle, originX, originZ, cameraInstance, windInstance, deltaTime);
        lay(worldHandle, originX, originZ);

        materialInstance.setUBO(gridInstance.getSkyColorUBO());
        ParticleUtility.draw(
                renderManager, materialInstance, compositeBufferInstance, precipitationSystem.getPrecipitationFbo(),
                context.getWindow());
    }

    // Lines \\

    private void advance(
            WorldHandle worldHandle,
            double originX,
            double originZ,
            Vector3 cameraPosition,
            WindInstance windInstance,
            float deltaTime) {

        Vector3 direction = windInstance.getLocalWindDirection();
        float drift = windInstance.getLocalWindSpeed() * WeatherSetting.WIND_LINE_DRIFT_SHARE * deltaTime;
        float reach = WeatherSetting.WIND_LINE_RETIRE_REACH;

        for (int line = linesParticlePoolStruct.getCount() - 1; line >= 0; line--) {

            linesParticlePoolStruct.addValue(line, WeatherSetting.WIND_LINE_AGE, deltaTime);
            linesParticlePoolStruct.move(line, direction.x * drift, 0.0, direction.z * drift);

            float dx =
                    ParticleUtility.toFrameX(worldHandle, linesParticlePoolStruct.getX(line), originX)
                            - cameraPosition.x;
            float dz =
                    ParticleUtility.toFrameZ(worldHandle, linesParticlePoolStruct.getZ(line), originZ)
                            - cameraPosition.z;

            float age = linesParticlePoolStruct.getValue(line, WeatherSetting.WIND_LINE_AGE);

            if (age >= linesParticlePoolStruct.getValue(line, WeatherSetting.WIND_LINE_LIFE)
                    || dx * dx + dz * dz > reach * reach)
                linesParticlePoolStruct.retire(line);
        }
    }

    private void spawn(
            WorldHandle worldHandle,
            double originX,
            double originZ,
            CameraInstance cameraInstance,
            WindInstance windInstance,
            float deltaTime) {

        Vector3 position = cameraInstance.getPosition();
        double cameraX = originX + position.x;
        double cameraZ = originZ + position.z;
        float gust = ParticleUtility.resolveGust(windInstance.getLocalWindSpeed());

        spawnDebt = Math.min(spawnDebt + gust * WeatherSetting.WIND_LINE_RATE * deltaTime, 1f);

        if (spawnDebt < 1f || isSheltered(worldHandle, cameraX, position.y, cameraZ))
            return;

        spawnDebt -= 1f;
        spawnLine(
                worldHandle, cameraX, position.y, cameraZ, cameraInstance.getDirection(),
                windInstance.getLocalWindDirection(), gust);
    }

    private boolean isSheltered(WorldHandle worldHandle, double cameraX, float cameraY, double cameraZ) {

        int top = ColumnHeightUtility.findColumnTop(
                worldStreamManager, blockManager, worldHandle, (int) Math.floor(cameraX), (int) Math.floor(cameraZ));

        return top == EngineSetting.INDEX_NOT_FOUND || top > cameraY + WeatherSetting.WIND_LINE_SHELTER;
    }

    private void spawnLine(
            WorldHandle worldHandle,
            double cameraX,
            float cameraY,
            double cameraZ,
            Vector3 forward,
            Vector3 windDirection,
            float gust) {

        float headingLength = (float) Math.sqrt(windDirection.x * windDirection.x + windDirection.z * windDirection.z);

        if (headingLength < WeatherSetting.WIND_LINE_MIN_HEADING)
            return;

        float headingX = windDirection.x / headingLength;
        float headingZ = windDirection.z / headingLength;
        float yaw = (float) Math.atan2(forward.z, forward.x) + ParticleUtility.roll(
                random, -WeatherSetting.WIND_LINE_SPREAD_RADIANS, WeatherSetting.WIND_LINE_SPREAD_RADIANS);
        float reach = ParticleUtility.roll(
                random, WeatherSetting.WIND_LINE_REACH_MIN, WeatherSetting.WIND_LINE_REACH_MAX);
        double x = cameraX + Math.cos(yaw) * reach;
        double z = cameraZ + Math.sin(yaw) * reach;
        int top = ColumnHeightUtility.findColumnTop(
                worldStreamManager, blockManager, worldHandle, (int) Math.floor(x), (int) Math.floor(z));

        if (top == EngineSetting.INDEX_NOT_FOUND)
            return;

        float straight = ParticleUtility.roll(
                random, WeatherSetting.WIND_LINE_STRAIGHT_MIN, WeatherSetting.WIND_LINE_STRAIGHT_MAX);
        double y = Math.max(
                cameraY + ParticleUtility.roll(
                        random, WeatherSetting.WIND_LINE_HEIGHT_MIN, WeatherSetting.WIND_LINE_HEIGHT_MAX),
                top + WeatherSetting.WIND_LINE_CLEARANCE
                        + ParticleUtility.roll(random, 0f, WeatherSetting.WIND_LINE_CLEARANCE_SPREAD));
        int line = linesParticlePoolStruct.spawn(
                x - headingX * straight * EngineSetting.HALF_DOUBLE, y,
                z - headingZ * straight * EngineSetting.HALF_DOUBLE);

        if (line == EngineSetting.INDEX_NOT_FOUND)
            return;

        linesParticlePoolStruct.setValue(line, WeatherSetting.WIND_LINE_LIFE, ParticleUtility.roll(
                random, WeatherSetting.WIND_LINE_LIFE_MIN, WeatherSetting.WIND_LINE_LIFE_MAX));
        linesParticlePoolStruct.setValue(line, WeatherSetting.WIND_LINE_HEADING_X, headingX);
        linesParticlePoolStruct.setValue(line, WeatherSetting.WIND_LINE_HEADING_Z, headingZ);
        linesParticlePoolStruct.setValue(line, WeatherSetting.WIND_LINE_STRAIGHT, straight);
        linesParticlePoolStruct.setValue(line, WeatherSetting.WIND_LINE_RADIUS, ParticleUtility.roll(
                random, WeatherSetting.WIND_LINE_RADIUS_MIN, WeatherSetting.WIND_LINE_RADIUS_MAX));
        linesParticlePoolStruct.setValue(line, WeatherSetting.WIND_LINE_LOOP_AT, ParticleUtility.roll(
                random, WeatherSetting.WIND_LINE_LOOP_AT_MIN, WeatherSetting.WIND_LINE_LOOP_AT_MAX));
        linesParticlePoolStruct.setValue(line, WeatherSetting.WIND_LINE_WAVE, ParticleUtility.roll(
                random, WeatherSetting.WIND_LINE_WAVE_MIN, WeatherSetting.WIND_LINE_WAVE_MAX));
        linesParticlePoolStruct.setValue(line, WeatherSetting.WIND_LINE_SEED, (float) random.nextDouble());
        linesParticlePoolStruct.setValue(
                line, WeatherSetting.WIND_LINE_OPACITY_SHARE,
                WeatherSetting.WIND_LINE_OPACITY * gust * ParticleUtility.roll(
                        random, WeatherSetting.WIND_LINE_OPACITY_MIN_SHARE, 1f));
    }

    // Draw \\

    private void lay(WorldHandle worldHandle, double originX, double originZ) {
        for (int line = 0; line < linesParticlePoolStruct.getCount(); line++) {

            int slot = 0;

            instance[slot++] = ParticleUtility.toFrameX(worldHandle, linesParticlePoolStruct.getX(line), originX);
            instance[slot++] = (float) linesParticlePoolStruct.getY(line);
            instance[slot++] = ParticleUtility.toFrameZ(worldHandle, linesParticlePoolStruct.getZ(line), originZ);
            instance[slot++] = linesParticlePoolStruct.getValue(line, WeatherSetting.WIND_LINE_AGE)
                    / linesParticlePoolStruct.getValue(line, WeatherSetting.WIND_LINE_LIFE);
            instance[slot++] = linesParticlePoolStruct.getValue(line, WeatherSetting.WIND_LINE_HEADING_X);
            instance[slot++] = linesParticlePoolStruct.getValue(line, WeatherSetting.WIND_LINE_HEADING_Z);
            instance[slot++] = linesParticlePoolStruct.getValue(line, WeatherSetting.WIND_LINE_STRAIGHT);
            instance[slot++] = linesParticlePoolStruct.getValue(line, WeatherSetting.WIND_LINE_RADIUS);
            instance[slot++] = linesParticlePoolStruct.getValue(line, WeatherSetting.WIND_LINE_LOOP_AT);
            instance[slot++] = linesParticlePoolStruct.getValue(line, WeatherSetting.WIND_LINE_WAVE);
            instance[slot++] = linesParticlePoolStruct.getValue(line, WeatherSetting.WIND_LINE_SEED);
            instance[slot++] = linesParticlePoolStruct.getValue(line, WeatherSetting.WIND_LINE_OPACITY_SHARE);
            compositeBufferInstance.addInstance(instance);
        }
    }
}
