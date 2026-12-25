package application.bootstrap.weatherpipeline.snowmanager;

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
import application.bootstrap.weatherpipeline.snow.SnowPuffRingStruct;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.grid.GridInstance;
import application.bootstrap.worldpipeline.gridmanager.WorldSystem;
import application.bootstrap.worldpipeline.liquidmanager.WaterSystem;
import application.bootstrap.worldpipeline.particle.ParticlePoolStruct;
import application.bootstrap.worldpipeline.util.ParticleUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import engine.graphics.color.Color;
import engine.util.mathematics.vectors.Vector3;

public class SnowPuffSystem extends SystemPackage {

    /*
     * The flakes knocked up near this window's camera by feet, shovels and snowballs: small squares of the snow they
     * came from, thrown out and up, slowed by the air and gone where they land. Every puff SnowManager is told of since
     * the last frame spawns its flakes here, and all are drawn as one instanced draw into the precipitation target,
     * hidden behind the scene by its depth; none are drawn while the camera is under water.
     */

    // Internal
    private PlayerManager playerManager;
    private ClockManager clockManager;
    private RenderManager renderManager;
    private MaterialManager materialManager;
    private PrimitiveMeshBranch primitiveMeshBranch;
    private CompositeBufferManager compositeBufferManager;
    private WorldSystem worldSystem;
    private WaterSystem waterSystem;
    private PrecipitationSystem precipitationSystem;
    private SnowManager snowManager;

    // Draw
    private CompositeBufferInstance compositeBufferInstance;
    private MaterialInstance materialInstance;
    private float[] instance;

    // Flakes
    private ParticlePoolStruct flakeParticlePoolStruct;
    private SplittableRandom random;
    private long read;

    // Internal \\

    @Override
    protected void create() {

        // Draw
        this.instance = new float[WeatherSetting.SNOW_PUFF_INSTANCE_FLOATS];

        // Flakes
        this.flakeParticlePoolStruct =
                new ParticlePoolStruct(WeatherSetting.SNOW_PUFF_CAPACITY, WeatherSetting.SNOW_PUFF_FLOATS);
        this.random = new SplittableRandom(WeatherSetting.SNOW_PUFF_RANDOM_SEED);
    }

    @Override
    protected void get() {

        // Internal
        this.playerManager = get(PlayerManager.class);
        this.clockManager = get(ClockManager.class);
        this.renderManager = get(RenderManager.class);
        this.materialManager = get(MaterialManager.class);
        this.primitiveMeshBranch = get(PrimitiveMeshBranch.class);
        this.compositeBufferManager = get(CompositeBufferManager.class);
        this.worldSystem = get(WorldSystem.class);
        this.waterSystem = get(WaterSystem.class);
        this.precipitationSystem = get(PrecipitationSystem.class);
        this.snowManager = get(SnowManager.class);
    }

    @Override
    protected void awake() {

        // Draw
        this.compositeBufferInstance = create(CompositeBufferInstance.class);
        compositeBufferManager.constructor(
                compositeBufferInstance,
                primitiveMeshBranch.resolveCard(WorldSetting.PARTICLE_QUAD_MESH, WorldSetting.PARTICLE_VAO),
                WeatherSetting.SNOW_PUFF_INSTANCE_ATTR_SIZES);
        this.materialInstance = materialManager.cloneMaterial(
                materialManager.getMaterialIDFromMaterialName(WeatherSetting.SNOW_PUFF_MATERIAL));

        ParticleUtility.bindSceneDepth(
                materialInstance,
                worldSystem.getWorldFbo().getDepthTexture(),
                waterSystem.getWaterFbo().getDepthTexture());
    }

    @Override
    protected void lateUpdate() {

        int windowID = context.getWindow().getWindowID();
        GridInstance gridInstance = worldSystem.getGridInstance();

        compositeBufferInstance.clear();

        if (gridInstance == null || !playerManager.hasPlayerForWindow(windowID)) {
            flakeParticlePoolStruct.clear();
            read = snowManager.getPuffs().getWritten();
            return;
        }

        EntityInstance playerEntityInstance = playerManager.getPlayerForWindow(windowID);
        WorldHandle worldHandle = playerEntityInstance.getWorldHandle();
        long chunkCoordinate = playerEntityInstance.getWorldPositionStruct().getChunkCoordinate();
        double originX = ParticleUtility.resolveOriginX(chunkCoordinate);
        double originZ = ParticleUtility.resolveOriginZ(chunkCoordinate);
        Vector3 camera = context.getWindow().getActiveCamera().getPosition();

        spawn(worldHandle, originX, originZ, camera);
        advance(clockManager.isPaused() ? 0f : internal.getDeltaTime());

        if (waterSystem.isCameraSubmerged())
            return;

        lay(worldHandle, originX, originZ);

        materialInstance.setUBO(gridInstance.getSkyColorUBO());
        ParticleUtility.draw(
                renderManager, materialInstance, compositeBufferInstance, precipitationSystem.getPrecipitationFbo(),
                context.getWindow());
    }

    @Override
    protected void dispose() {
        compositeBufferManager.dispose(compositeBufferInstance);
    }

    // Flakes \\

    private void spawn(WorldHandle worldHandle, double originX, double originZ, Vector3 camera) {

        SnowPuffRingStruct snowPuffRingStruct = snowManager.getPuffs();
        long written = snowPuffRingStruct.getWritten();
        float reach = WeatherSetting.SNOW_PUFF_REACH;

        for (long puff = Math.max(read, written - WeatherSetting.SNOW_PUFF_RING); puff < written; puff++) {

            if (snowPuffRingStruct.getWorldHandle(puff) != worldHandle)
                continue;

            float dx = ParticleUtility.toFrameX(worldHandle, snowPuffRingStruct.getX(puff), originX) - camera.x;
            float dz = ParticleUtility.toFrameZ(worldHandle, snowPuffRingStruct.getZ(puff), originZ) - camera.z;

            if (dx * dx + dz * dz > reach * reach)
                continue;

            for (int i = 0; i < snowPuffRingStruct.getFlakes(puff); i++)
                spawnFlake(snowPuffRingStruct, puff);
        }

        read = written;
    }

    private void spawnFlake(SnowPuffRingStruct snowPuffRingStruct, long puff) {

        double x = snowPuffRingStruct.getX(puff);
        float y = snowPuffRingStruct.getY(puff);
        double z = snowPuffRingStruct.getZ(puff);
        int flake = flakeParticlePoolStruct.spawn(x, y, z);

        if (flake == EngineSetting.INDEX_NOT_FOUND)
            return;

        float speed = snowPuffRingStruct.getSpeed(puff) * ParticleUtility.roll(random, EngineSetting.HALF, 1f);
        float turn = ParticleUtility.roll(random, 0f, WorldSetting.PARTICLE_FULL_TURN);
        float outward = speed * WeatherSetting.SNOW_PUFF_SPREAD * (float) random.nextDouble();
        Color color = snowPuffRingStruct.getSnowHandle(puff).getColor();

        flakeParticlePoolStruct.setValue(flake, WeatherSetting.SNOW_PUFF_LIFE, ParticleUtility.roll(
                random, WeatherSetting.SNOW_PUFF_LIFE_MIN, WeatherSetting.SNOW_PUFF_LIFE_MAX));
        flakeParticlePoolStruct.setValue(flake, WeatherSetting.SNOW_PUFF_SIZE, ParticleUtility.roll(
                random, WeatherSetting.SNOW_PUFF_SIZE_MIN, WeatherSetting.SNOW_PUFF_SIZE_MAX));
        flakeParticlePoolStruct.setValue(flake, WeatherSetting.SNOW_PUFF_FLOOR, y - EngineSetting.SUB_VOXEL_SIZE);
        flakeParticlePoolStruct.setValue(
                flake, WeatherSetting.SNOW_PUFF_VELOCITY_X, (float) Math.cos(turn) * outward);
        flakeParticlePoolStruct.setValue(flake, WeatherSetting.SNOW_PUFF_VELOCITY_Y,
                speed * ParticleUtility.roll(random, WeatherSetting.SNOW_PUFF_UP_MIN, 1f));
        flakeParticlePoolStruct.setValue(
                flake, WeatherSetting.SNOW_PUFF_VELOCITY_Z, (float) Math.sin(turn) * outward);
        flakeParticlePoolStruct.setValue(flake, WeatherSetting.SNOW_PUFF_RED, color.r);
        flakeParticlePoolStruct.setValue(flake, WeatherSetting.SNOW_PUFF_GREEN, color.g);
        flakeParticlePoolStruct.setValue(flake, WeatherSetting.SNOW_PUFF_BLUE, color.b);
    }

    private void advance(float deltaTime) {

        float ease = 1f - Math.min(1f, WeatherSetting.SNOW_PUFF_DRAG * deltaTime);

        for (int flake = flakeParticlePoolStruct.getCount() - 1; flake >= 0; flake--) {

            float velocityX = flakeParticlePoolStruct.getValue(flake, WeatherSetting.SNOW_PUFF_VELOCITY_X) * ease;
            float velocityY = (flakeParticlePoolStruct.getValue(flake, WeatherSetting.SNOW_PUFF_VELOCITY_Y)
                    - WeatherSetting.SNOW_PUFF_GRAVITY * deltaTime) * ease;
            float velocityZ = flakeParticlePoolStruct.getValue(flake, WeatherSetting.SNOW_PUFF_VELOCITY_Z) * ease;

            flakeParticlePoolStruct.addValue(flake, WeatherSetting.SNOW_PUFF_AGE, deltaTime);
            flakeParticlePoolStruct.setValue(flake, WeatherSetting.SNOW_PUFF_VELOCITY_X, velocityX);
            flakeParticlePoolStruct.setValue(flake, WeatherSetting.SNOW_PUFF_VELOCITY_Y, velocityY);
            flakeParticlePoolStruct.setValue(flake, WeatherSetting.SNOW_PUFF_VELOCITY_Z, velocityZ);
            flakeParticlePoolStruct.move(flake, velocityX * deltaTime, velocityY * deltaTime, velocityZ * deltaTime);

            if (flakeParticlePoolStruct.getValue(flake, WeatherSetting.SNOW_PUFF_AGE)
                    >= flakeParticlePoolStruct.getValue(flake, WeatherSetting.SNOW_PUFF_LIFE)
                    || flakeParticlePoolStruct.getY(flake)
                    < flakeParticlePoolStruct.getValue(flake, WeatherSetting.SNOW_PUFF_FLOOR))
                flakeParticlePoolStruct.retire(flake);
        }
    }

    // Draw \\

    private void lay(WorldHandle worldHandle, double originX, double originZ) {
        for (int flake = 0; flake < flakeParticlePoolStruct.getCount(); flake++) {

            float left = flakeParticlePoolStruct.getValue(flake, WeatherSetting.SNOW_PUFF_LIFE)
                    - flakeParticlePoolStruct.getValue(flake, WeatherSetting.SNOW_PUFF_AGE);
            int slot = 0;

            instance[slot++] = ParticleUtility.toFrameX(worldHandle, flakeParticlePoolStruct.getX(flake), originX);
            instance[slot++] = (float) flakeParticlePoolStruct.getY(flake);
            instance[slot++] = ParticleUtility.toFrameZ(worldHandle, flakeParticlePoolStruct.getZ(flake), originZ);
            instance[slot++] = flakeParticlePoolStruct.getValue(flake, WeatherSetting.SNOW_PUFF_SIZE)
                    * Math.min(1f, left / WeatherSetting.SNOW_PUFF_FADE_SECONDS);
            instance[slot++] = flakeParticlePoolStruct.getValue(flake, WeatherSetting.SNOW_PUFF_RED);
            instance[slot++] = flakeParticlePoolStruct.getValue(flake, WeatherSetting.SNOW_PUFF_GREEN);
            instance[slot++] = flakeParticlePoolStruct.getValue(flake, WeatherSetting.SNOW_PUFF_BLUE);
            instance[slot++] = 0f;
            compositeBufferInstance.addInstance(instance);
        }
    }
}
