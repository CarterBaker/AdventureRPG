package application.bootstrap.worldpipeline.liquidmanager;

import java.util.SplittableRandom;

import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.playermanager.PlayerManager;
import application.bootstrap.geometrypipeline.compositebuffer.CompositeBufferInstance;
import application.bootstrap.geometrypipeline.compositebuffermanager.CompositeBufferManager;
import application.bootstrap.geometrypipeline.meshmanager.PrimitiveMeshBranch;
import application.bootstrap.oceanpipeline.wave.WaveInstance;
import application.bootstrap.renderpipeline.rendermanager.RenderManager;
import application.bootstrap.shaderpipeline.material.MaterialInstance;
import application.bootstrap.shaderpipeline.materialmanager.MaterialManager;
import application.bootstrap.shaderpipeline.spritemanager.SpriteManager;
import application.bootstrap.weatherpipeline.precipitationmanager.PrecipitationSystem;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.grid.GridInstance;
import application.bootstrap.worldpipeline.gridmanager.WorldSystem;
import application.bootstrap.worldpipeline.particle.ParticlePoolStruct;
import application.bootstrap.worldpipeline.util.ParticleUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.assets.camera.CameraInstance;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import engine.util.mathematics.curves.CurveUtility;
import engine.util.mathematics.vectors.Vector3;

public class BubbleSystem extends SystemPackage {

    /*
     * The breath of whoever this window looks through, while its camera is under water. Now and then a puff of
     * bubbles is breathed out just beside and below the view, each bubble pushed out toward a side and rising, so the
     * puff comes up through the sides of the screen: seldom and only a bubble or two just under the surface, often
     * and many at a time deep down. Every bubble lives in the world, so swimming leaves it behind, rises faster the
     * bigger it is, and pops as it reaches the surface. All are drawn as cards facing the camera from the bubble's
     * picture, one instanced draw into the precipitation target, hidden behind the scene and the surface above by
     * their depth. Surfacing lets every bubble go.
     */

    // Internal
    private PlayerManager playerManager;
    private ClockManager clockManager;
    private RenderManager renderManager;
    private MaterialManager materialManager;
    private PrimitiveMeshBranch primitiveMeshBranch;
    private SpriteManager spriteManager;
    private CompositeBufferManager compositeBufferManager;
    private WorldSystem worldSystem;
    private WaterSystem waterSystem;
    private PrecipitationSystem precipitationSystem;

    // Draw
    private CompositeBufferInstance compositeBufferInstance;
    private MaterialInstance materialInstance;
    private float[] instance;

    // Breath
    private float breathSeconds;
    private int puffRemaining;
    private float puffSeconds;

    // Bubbles
    private ParticlePoolStruct bubblesParticlePoolStruct;
    private SplittableRandom random;

    // Internal \\

    @Override
    protected void create() {

        // Draw
        this.instance = new float[WorldSetting.BUBBLE_INSTANCE_FLOATS];

        // Bubbles
        this.bubblesParticlePoolStruct =
                new ParticlePoolStruct(WorldSetting.BUBBLE_CAPACITY, WorldSetting.BUBBLE_FLOATS);
        this.random = new SplittableRandom(WorldSetting.BUBBLE_RANDOM_SEED);
    }

    @Override
    protected void get() {

        this.playerManager = get(PlayerManager.class);
        this.clockManager = get(ClockManager.class);
        this.renderManager = get(RenderManager.class);
        this.materialManager = get(MaterialManager.class);
        this.primitiveMeshBranch = get(PrimitiveMeshBranch.class);
        this.spriteManager = get(SpriteManager.class);
        this.compositeBufferManager = get(CompositeBufferManager.class);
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
                primitiveMeshBranch.resolveCard(WorldSetting.PARTICLE_QUAD_MESH, WorldSetting.PARTICLE_VAO),
                WorldSetting.BUBBLE_INSTANCE_ATTR_SIZES);
        this.materialInstance = materialManager.cloneMaterial(
                materialManager.getMaterialIDFromMaterialName(WorldSetting.BUBBLE_MATERIAL));

        ParticleUtility.bindSceneDepth(
                materialInstance,
                worldSystem.getWorldFbo().getDepthTexture(),
                waterSystem.getWaterFbo().getDepthTexture());
        materialInstance.setUniform(
                WorldSetting.UNIFORM_BUBBLE_TEXTURE,
                spriteManager.getSpriteHandleFromSpriteName(WorldSetting.SPRITE_WATER_BUBBLE).getGpuHandle());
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

        if (gridInstance == null || !playerManager.hasPlayerForWindow(windowID) || !waterSystem.isCameraSubmerged()) {
            bubblesParticlePoolStruct.clear();
            puffRemaining = 0;
            breathSeconds = 0f;
            return;
        }

        EntityInstance playerEntityInstance = playerManager.getPlayerForWindow(windowID);
        WorldHandle worldHandle = playerEntityInstance.getWorldHandle();
        long chunkCoordinate = playerEntityInstance.getWorldPositionStruct().getChunkCoordinate();
        double originX = ParticleUtility.resolveOriginX(chunkCoordinate);
        double originZ = ParticleUtility.resolveOriginZ(chunkCoordinate);
        CameraInstance cameraInstance = context.getWindow().getActiveCamera();
        WaveInstance waveInstance = gridInstance.getWaveInstance();
        float surface = waveInstance.getCameraSurfaceHeightBlocks();
        float deltaTime = clockManager.isPaused() ? 0f : internal.getDeltaTime();

        advance(worldHandle, originX, originZ, cameraInstance.getPosition(), surface, deltaTime);
        breathe(originX, originZ, cameraInstance, waveInstance.getCameraDepthBlocks(), deltaTime);
        lay(worldHandle, originX, originZ, surface);

        materialInstance.setUBO(gridInstance.getSkyColorUBO());
        ParticleUtility.draw(
                renderManager, materialInstance, compositeBufferInstance, precipitationSystem.getPrecipitationFbo(),
                context.getWindow());
    }

    // Bubbles \\

    private void advance(
            WorldHandle worldHandle,
            double originX,
            double originZ,
            Vector3 camera,
            float surface,
            float deltaTime) {

        float ease = Math.min(1f, WorldSetting.BUBBLE_DRAG * deltaTime);
        float reach = WorldSetting.BUBBLE_RETIRE_REACH;

        for (int bubble = bubblesParticlePoolStruct.getCount() - 1; bubble >= 0; bubble--) {

            float rise = bubblesParticlePoolStruct.getValue(bubble, WorldSetting.BUBBLE_RISE)
                    + WorldSetting.BUBBLE_RISE_ACCELERATION * deltaTime;
            float velocityX =
                    bubblesParticlePoolStruct.getValue(bubble, WorldSetting.BUBBLE_VELOCITY_X) * (1f - ease);
            float velocityZ =
                    bubblesParticlePoolStruct.getValue(bubble, WorldSetting.BUBBLE_VELOCITY_Z) * (1f - ease);

            bubblesParticlePoolStruct.addValue(bubble, WorldSetting.BUBBLE_AGE, deltaTime);
            bubblesParticlePoolStruct.setValue(bubble, WorldSetting.BUBBLE_RISE, rise);
            bubblesParticlePoolStruct.setValue(bubble, WorldSetting.BUBBLE_VELOCITY_X, velocityX);
            bubblesParticlePoolStruct.setValue(bubble, WorldSetting.BUBBLE_VELOCITY_Z, velocityZ);
            bubblesParticlePoolStruct.move(bubble, velocityX * deltaTime, rise * deltaTime, velocityZ * deltaTime);

            float dx =
                    ParticleUtility.toFrameX(worldHandle, bubblesParticlePoolStruct.getX(bubble), originX) - camera.x;
            float dy = (float) bubblesParticlePoolStruct.getY(bubble) - camera.y;
            float dz =
                    ParticleUtility.toFrameZ(worldHandle, bubblesParticlePoolStruct.getZ(bubble), originZ) - camera.z;

            if (bubblesParticlePoolStruct.getY(bubble)
                    + bubblesParticlePoolStruct.getValue(bubble, WorldSetting.BUBBLE_RADIUS) >= surface
                    || bubblesParticlePoolStruct.getValue(
                            bubble, WorldSetting.BUBBLE_AGE) >= WorldSetting.BUBBLE_LIFE_MAX
                    || dx * dx + dy * dy + dz * dz > reach * reach)
                bubblesParticlePoolStruct.retire(bubble);
        }
    }

    private void breathe(double originX, double originZ, CameraInstance cameraInstance, float depth, float deltaTime) {

        if (depth < WorldSetting.BUBBLE_DEPTH_MIN)
            return;

        float deep = CurveUtility.smoothstep(
                WorldSetting.BUBBLE_DEPTH_SHALLOW, WorldSetting.BUBBLE_DEPTH_DEEP, depth);

        breathSeconds -= deltaTime;
        puffSeconds -= deltaTime;

        if (breathSeconds <= 0f) {
            breathSeconds = ParticleUtility.lerp(
                    WorldSetting.BUBBLE_BREATH_SHALLOW_SECONDS, WorldSetting.BUBBLE_BREATH_DEEP_SECONDS, deep)
                    * ParticleUtility.roll(
                            random, 1f - WorldSetting.BUBBLE_BREATH_JITTER, 1f + WorldSetting.BUBBLE_BREATH_JITTER);
            puffRemaining = Math.round(
                    ParticleUtility.lerp(WorldSetting.BUBBLE_PUFF_SHALLOW, WorldSetting.BUBBLE_PUFF_DEEP, deep)
                            + ParticleUtility.roll(random, 0f, ParticleUtility.lerp(
                                    WorldSetting.BUBBLE_PUFF_EXTRA_SHALLOW, WorldSetting.BUBBLE_PUFF_EXTRA_DEEP,
                                    deep)));
        }

        if (puffRemaining <= 0 || puffSeconds > 0f)
            return;

        puffRemaining--;
        puffSeconds = WorldSetting.BUBBLE_PUFF_GAP_SECONDS;
        spawnBubble(originX, originZ, cameraInstance);
    }

    private void spawnBubble(double originX, double originZ, CameraInstance cameraInstance) {

        Vector3 position = cameraInstance.getPosition();
        Vector3 forward = cameraInstance.getDirection();
        Vector3 up = cameraInstance.getUp();
        float rightX = forward.y * up.z - forward.z * up.y;
        float rightY = forward.z * up.x - forward.x * up.z;
        float rightZ = forward.x * up.y - forward.y * up.x;
        float side = random.nextBoolean() ? 1f : -1f;
        float ahead = ParticleUtility.roll(
                random, WorldSetting.BUBBLE_FORWARD_MIN, WorldSetting.BUBBLE_FORWARD_MAX);
        float aside = ParticleUtility.roll(random, WorldSetting.BUBBLE_SIDE_MIN, WorldSetting.BUBBLE_SIDE_MAX)
                * side;
        float drop = WorldSetting.BUBBLE_DROP;
        int bubble = bubblesParticlePoolStruct.spawn(
                originX + position.x + forward.x * ahead + rightX * aside - up.x * drop,
                position.y + forward.y * ahead + rightY * aside - up.y * drop,
                originZ + position.z + forward.z * ahead + rightZ * aside - up.z * drop);

        if (bubble == EngineSetting.INDEX_NOT_FOUND)
            return;

        float radius = ParticleUtility.roll(random, WorldSetting.BUBBLE_RADIUS_MIN, WorldSetting.BUBBLE_RADIUS_MAX);
        float push = WorldSetting.BUBBLE_SPREAD_SPEED * side;

        bubblesParticlePoolStruct.setValue(bubble, WorldSetting.BUBBLE_RADIUS, radius);
        bubblesParticlePoolStruct.setValue(bubble, WorldSetting.BUBBLE_SEED, (float) random.nextDouble());
        bubblesParticlePoolStruct.setValue(bubble, WorldSetting.BUBBLE_RISE,
                WorldSetting.BUBBLE_RISE_BASE + radius * WorldSetting.BUBBLE_RISE_PER_RADIUS);
        bubblesParticlePoolStruct.setValue(bubble, WorldSetting.BUBBLE_VELOCITY_X, rightX * push);
        bubblesParticlePoolStruct.setValue(bubble, WorldSetting.BUBBLE_VELOCITY_Z, rightZ * push);
    }

    // Draw \\

    private void lay(WorldHandle worldHandle, double originX, double originZ, float surface) {
        for (int bubble = 0; bubble < bubblesParticlePoolStruct.getCount(); bubble++) {

            float radius = bubblesParticlePoolStruct.getValue(bubble, WorldSetting.BUBBLE_RADIUS);
            float age = bubblesParticlePoolStruct.getValue(bubble, WorldSetting.BUBBLE_AGE);
            float below = surface - (float) bubblesParticlePoolStruct.getY(bubble) - radius;

            int slot = 0;

            instance[slot++] = ParticleUtility.toFrameX(worldHandle, bubblesParticlePoolStruct.getX(bubble), originX);
            instance[slot++] = (float) bubblesParticlePoolStruct.getY(bubble);
            instance[slot++] = ParticleUtility.toFrameZ(worldHandle, bubblesParticlePoolStruct.getZ(bubble), originZ);
            instance[slot++] = age;
            instance[slot++] = radius;
            instance[slot++] = bubblesParticlePoolStruct.getValue(bubble, WorldSetting.BUBBLE_SEED);
            instance[slot++] = Math.min(
                    Math.min(1f, age / WorldSetting.BUBBLE_FADE_IN_SECONDS),
                    Math.min(1f, below / WorldSetting.BUBBLE_POP_BLOCKS));
            instance[slot++] = 0f;
            compositeBufferInstance.addInstance(instance);
        }
    }
}
