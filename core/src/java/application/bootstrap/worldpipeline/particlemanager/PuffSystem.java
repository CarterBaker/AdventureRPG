package application.bootstrap.worldpipeline.particlemanager;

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
import application.bootstrap.weatherpipeline.precipitationmanager.PrecipitationSystem;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.grid.GridInstance;
import application.bootstrap.worldpipeline.gridmanager.WorldSystem;
import application.bootstrap.worldpipeline.liquidmanager.WaterSystem;
import application.bootstrap.worldpipeline.particle.ParticlePoolStruct;
import application.bootstrap.worldpipeline.particle.PuffRingStruct;
import application.bootstrap.worldpipeline.particle.PuffStyleStruct;
import application.bootstrap.worldpipeline.util.ParticleUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.graphics.color.Color;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import engine.util.mathematics.vectors.Vector3;

public class PuffSystem extends SystemPackage {

    /*
     * The flakes knocked up near this window's camera: snow by feet, shovels and snowballs, and sparks, sawdust, smoke
     * and steam by work at a station. Each is a small square of its puff's colour, thrown out and up, pulled or lifted
     * as its kind is, slowed by the air and gone where it lands; a kind nothing pulls is thrown out every way, as an
     * explosion is, and a kind of large flakes is seen from as much farther. Every puff PuffManager is told of since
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
    private PuffManager puffManager;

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
        this.instance = new float[WorldSetting.PUFF_INSTANCE_FLOATS];

        // Flakes
        this.flakeParticlePoolStruct =
                new ParticlePoolStruct(WorldSetting.PUFF_CAPACITY, WorldSetting.PUFF_FLOATS);
        this.random = new SplittableRandom(WorldSetting.PUFF_RANDOM_SEED);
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
        this.puffManager = get(PuffManager.class);
    }

    @Override
    protected void awake() {

        // Draw
        this.compositeBufferInstance = create(CompositeBufferInstance.class);
        compositeBufferManager.constructor(
                compositeBufferInstance,
                primitiveMeshBranch.resolveCard(WorldSetting.PARTICLE_QUAD_MESH, WorldSetting.PARTICLE_VAO),
                WorldSetting.PUFF_INSTANCE_ATTR_SIZES);
        this.materialInstance = materialManager.cloneMaterial(
                materialManager.getMaterialIDFromMaterialName(WorldSetting.PUFF_MATERIAL));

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
            read = puffManager.getPuffs().getWritten();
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

        PuffRingStruct puffRingStruct = puffManager.getPuffs();
        long written = puffRingStruct.getWritten();

        for (long puff = Math.max(read, written - WorldSetting.PUFF_RING); puff < written; puff++) {

            if (puffRingStruct.getWorldHandle(puff) != worldHandle)
                continue;

            float reach = WorldSetting.PUFF_REACH * Math.max(1f, puffRingStruct.getPuffStyle(puff).getSizeScale());
            float dx = ParticleUtility.toFrameX(worldHandle, puffRingStruct.getX(puff), originX) - camera.x;
            float dz = ParticleUtility.toFrameZ(worldHandle, puffRingStruct.getZ(puff), originZ) - camera.z;

            if (dx * dx + dz * dz > reach * reach)
                continue;

            for (int i = 0; i < puffRingStruct.getFlakes(puff); i++)
                spawnFlake(puffRingStruct, puff);
        }

        read = written;
    }

    private void spawnFlake(PuffRingStruct puffRingStruct, long puff) {

        double x = puffRingStruct.getX(puff);
        float y = puffRingStruct.getY(puff);
        double z = puffRingStruct.getZ(puff);
        int flake = flakeParticlePoolStruct.spawn(x, y, z);

        if (flake == EngineSetting.INDEX_NOT_FOUND)
            return;

        float speed = puffRingStruct.getSpeed(puff) * ParticleUtility.roll(random, EngineSetting.HALF, 1f);
        float turn = ParticleUtility.roll(random, 0f, WorldSetting.PARTICLE_FULL_TURN);
        PuffStyleStruct puffStyleStruct = puffRingStruct.getPuffStyle(puff);
        boolean adrift = puffStyleStruct.getGravity() == 0f;
        float up = ParticleUtility.roll(random, adrift ? -1f : WorldSetting.PUFF_UP_MIN, 1f);
        float outward = speed * (adrift
                ? (float) Math.sqrt(1f - up * up)
                : WorldSetting.PUFF_SPREAD * (float) random.nextDouble());
        Color color = puffStyleStruct.getColor();

        flakeParticlePoolStruct.setValue(flake, WorldSetting.PUFF_LIFE, ParticleUtility.roll(
                random, WorldSetting.PUFF_LIFE_MIN, WorldSetting.PUFF_LIFE_MAX) * puffStyleStruct.getLifeScale());
        flakeParticlePoolStruct.setValue(flake, WorldSetting.PUFF_SIZE, ParticleUtility.roll(
                random, WorldSetting.PUFF_SIZE_MIN, WorldSetting.PUFF_SIZE_MAX) * puffStyleStruct.getSizeScale());
        flakeParticlePoolStruct.setValue(flake, WorldSetting.PUFF_FLOOR,
                adrift ? -Float.MAX_VALUE : y - EngineSetting.SUB_VOXEL_SIZE);
        flakeParticlePoolStruct.setValue(
                flake, WorldSetting.PUFF_VELOCITY_X, (float) Math.cos(turn) * outward);
        flakeParticlePoolStruct.setValue(flake, WorldSetting.PUFF_VELOCITY_Y, speed * up);
        flakeParticlePoolStruct.setValue(
                flake, WorldSetting.PUFF_VELOCITY_Z, (float) Math.sin(turn) * outward);
        flakeParticlePoolStruct.setValue(flake, WorldSetting.PUFF_RED, color.r);
        flakeParticlePoolStruct.setValue(flake, WorldSetting.PUFF_GREEN, color.g);
        flakeParticlePoolStruct.setValue(flake, WorldSetting.PUFF_BLUE, color.b);
        flakeParticlePoolStruct.setValue(flake, WorldSetting.PUFF_GRAVITY, puffStyleStruct.getGravity());
        flakeParticlePoolStruct.setValue(flake, WorldSetting.PUFF_GLOW, puffStyleStruct.getGlow());
    }

    private void advance(float deltaTime) {

        float ease = 1f - Math.min(1f, WorldSetting.PUFF_DRAG * deltaTime);

        for (int flake = flakeParticlePoolStruct.getCount() - 1; flake >= 0; flake--) {

            float velocityX = flakeParticlePoolStruct.getValue(flake, WorldSetting.PUFF_VELOCITY_X) * ease;
            float velocityY = (flakeParticlePoolStruct.getValue(flake, WorldSetting.PUFF_VELOCITY_Y)
                    - flakeParticlePoolStruct.getValue(flake, WorldSetting.PUFF_GRAVITY) * deltaTime) * ease;
            float velocityZ = flakeParticlePoolStruct.getValue(flake, WorldSetting.PUFF_VELOCITY_Z) * ease;

            flakeParticlePoolStruct.addValue(flake, WorldSetting.PUFF_AGE, deltaTime);
            flakeParticlePoolStruct.setValue(flake, WorldSetting.PUFF_VELOCITY_X, velocityX);
            flakeParticlePoolStruct.setValue(flake, WorldSetting.PUFF_VELOCITY_Y, velocityY);
            flakeParticlePoolStruct.setValue(flake, WorldSetting.PUFF_VELOCITY_Z, velocityZ);
            flakeParticlePoolStruct.move(flake, velocityX * deltaTime, velocityY * deltaTime, velocityZ * deltaTime);

            if (flakeParticlePoolStruct.getValue(flake, WorldSetting.PUFF_AGE)
                    >= flakeParticlePoolStruct.getValue(flake, WorldSetting.PUFF_LIFE)
                    || flakeParticlePoolStruct.getY(flake)
                    < flakeParticlePoolStruct.getValue(flake, WorldSetting.PUFF_FLOOR))
                flakeParticlePoolStruct.retire(flake);
        }
    }

    // Draw \\

    private void lay(WorldHandle worldHandle, double originX, double originZ) {
        for (int flake = 0; flake < flakeParticlePoolStruct.getCount(); flake++) {

            float left = flakeParticlePoolStruct.getValue(flake, WorldSetting.PUFF_LIFE)
                    - flakeParticlePoolStruct.getValue(flake, WorldSetting.PUFF_AGE);
            int slot = 0;

            instance[slot++] = ParticleUtility.toFrameX(worldHandle, flakeParticlePoolStruct.getX(flake), originX);
            instance[slot++] = (float) flakeParticlePoolStruct.getY(flake);
            instance[slot++] = ParticleUtility.toFrameZ(worldHandle, flakeParticlePoolStruct.getZ(flake), originZ);
            instance[slot++] = flakeParticlePoolStruct.getValue(flake, WorldSetting.PUFF_SIZE)
                    * Math.min(1f, left / WorldSetting.PUFF_FADE_SECONDS);
            instance[slot++] = flakeParticlePoolStruct.getValue(flake, WorldSetting.PUFF_RED);
            instance[slot++] = flakeParticlePoolStruct.getValue(flake, WorldSetting.PUFF_GREEN);
            instance[slot++] = flakeParticlePoolStruct.getValue(flake, WorldSetting.PUFF_BLUE);
            instance[slot++] = flakeParticlePoolStruct.getValue(flake, WorldSetting.PUFF_GLOW);
            compositeBufferInstance.addInstance(instance);
        }
    }
}
