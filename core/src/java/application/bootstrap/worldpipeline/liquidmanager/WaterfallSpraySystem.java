package application.bootstrap.worldpipeline.liquidmanager;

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
import application.bootstrap.worldpipeline.chunk.ChunkInstance;
import application.bootstrap.worldpipeline.grid.GridInstance;
import application.bootstrap.worldpipeline.gridmanager.WorldSystem;
import application.bootstrap.worldpipeline.particle.ParticlePoolStruct;
import application.bootstrap.worldpipeline.subchunk.LiquidFallStruct;
import application.bootstrap.worldpipeline.subchunk.SubChunkInstance;
import application.bootstrap.worldpipeline.util.ColumnHeightUtility;
import application.bootstrap.worldpipeline.util.LiquidFlowUtility;
import application.bootstrap.worldpipeline.util.ParticleUtility;
import application.bootstrap.worldpipeline.util.WorldWrapUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.worldstreammanager.WorldStreamManager;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import engine.util.mathematics.curves.CurveUtility;
import engine.util.mathematics.extras.Coordinate2Long;
import engine.util.mathematics.extras.Direction3Vector;
import engine.util.mathematics.vectors.Vector3;

public class WaterfallSpraySystem extends SystemPackage {

    /*
     * The spray thrown up at the foot of every fall near this window's camera, a river stepping down its channel and
     * a torrent off a cliff alike. The feet the geometry build keeps per subchunk are gathered again every second, and
     * each throws up three kinds of particle across the pool face it churns, more and bigger the further the water
     * drops: splashes leaping up and falling back into the pool, foam riding off on the pool away from the fall and
     * spreading as it fades, and, once the drop is tall enough, mist rising and swelling over it. Every kind moves by
     * the same rules read from its row of the settings tables, so none needs a path of its own. All are drawn as
     * cards from one procedural shader, foam lying flat on the water and the rest facing the camera, one instanced
     * draw into the precipitation target, hidden behind the scene by its depth; none are drawn while the camera is
     * under water.
     */

    // Internal
    private PlayerManager playerManager;
    private ClockManager clockManager;
    private RenderManager renderManager;
    private MaterialManager materialManager;
    private PrimitiveMeshBranch primitiveMeshBranch;
    private CompositeBufferManager compositeBufferManager;
    private WorldStreamManager worldStreamManager;
    private WorldSystem worldSystem;
    private WaterSystem waterSystem;
    private PrecipitationSystem precipitationSystem;

    // Draw
    private CompositeBufferInstance compositeBufferInstance;
    private MaterialInstance materialInstance;
    private float[] instance;

    // Sources
    private int sourceCount;
    private double[] sourceX;
    private double[] sourceY;
    private double[] sourceZ;
    private float[] sourceSizeX;
    private float[] sourceSizeZ;
    private float[] sourceDrop;
    private float[] sourceAwayX;
    private float[] sourceAwayZ;
    private float[] sourceDebts;
    private float sourceSeconds;

    // Spray
    private ParticlePoolStruct sprayParticlePoolStruct;
    private SplittableRandom random;

    // Internal \\

    @Override
    protected void create() {

        // Draw
        this.instance = new float[WorldSetting.SPRAY_INSTANCE_FLOATS];

        // Sources
        int capacity = WorldSetting.SPRAY_SOURCE_CAPACITY;

        this.sourceX = new double[capacity];
        this.sourceY = new double[capacity];
        this.sourceZ = new double[capacity];
        this.sourceSizeX = new float[capacity];
        this.sourceSizeZ = new float[capacity];
        this.sourceDrop = new float[capacity];
        this.sourceAwayX = new float[capacity];
        this.sourceAwayZ = new float[capacity];
        this.sourceDebts = new float[capacity * WorldSetting.SPRAY_KINDS];

        // Spray
        this.sprayParticlePoolStruct =
                new ParticlePoolStruct(WorldSetting.SPRAY_CAPACITY, WorldSetting.SPRAY_FLOATS);
        this.random = new SplittableRandom(WorldSetting.SPRAY_RANDOM_SEED);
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
                WorldSetting.SPRAY_INSTANCE_ATTR_SIZES);
        this.materialInstance = materialManager.cloneMaterial(
                materialManager.getMaterialIDFromMaterialName(WorldSetting.SPRAY_MATERIAL));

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

        if (gridInstance == null || !playerManager.hasPlayerForWindow(windowID)) {
            sprayParticlePoolStruct.clear();
            sourceCount = 0;
            return;
        }

        EntityInstance playerEntityInstance = playerManager.getPlayerForWindow(windowID);
        WorldHandle worldHandle = playerEntityInstance.getWorldHandle();
        long chunkCoordinate = playerEntityInstance.getWorldPositionStruct().getChunkCoordinate();
        double originX = ParticleUtility.resolveOriginX(chunkCoordinate);
        double originZ = ParticleUtility.resolveOriginZ(chunkCoordinate);
        Vector3 camera = context.getWindow().getActiveCamera().getPosition();
        float deltaTime = clockManager.isPaused() ? 0f : internal.getDeltaTime();

        advance(worldHandle, originX, originZ, camera, deltaTime);
        spawn(worldHandle, originX + camera.x, camera.y, originZ + camera.z, deltaTime);

        if (waterSystem.isCameraSubmerged())
            return;

        lay(worldHandle, originX, originZ);

        materialInstance.setUBO(gridInstance.getSkyColorUBO());
        ParticleUtility.draw(
                renderManager, materialInstance, compositeBufferInstance, precipitationSystem.getPrecipitationFbo(),
                context.getWindow());
    }

    // Spray \\

    private void advance(WorldHandle worldHandle, double originX, double originZ, Vector3 camera, float deltaTime) {

        float reach = WorldSetting.SPRAY_RETIRE_REACH;

        for (int particle = sprayParticlePoolStruct.getCount() - 1; particle >= 0; particle--) {

            int kind = (int) sprayParticlePoolStruct.getValue(particle, WorldSetting.SPRAY_KIND);
            float ease = 1f - Math.min(1f, WorldSetting.SPRAY_DRAG[kind] * deltaTime);
            float velocityX = sprayParticlePoolStruct.getValue(particle, WorldSetting.SPRAY_VELOCITY_X) * ease;
            float velocityY = (sprayParticlePoolStruct.getValue(particle, WorldSetting.SPRAY_VELOCITY_Y)
                    - WorldSetting.SPRAY_GRAVITY[kind] * deltaTime) * ease;
            float velocityZ = sprayParticlePoolStruct.getValue(particle, WorldSetting.SPRAY_VELOCITY_Z) * ease;

            sprayParticlePoolStruct.addValue(particle, WorldSetting.SPRAY_AGE, deltaTime);
            sprayParticlePoolStruct.setValue(particle, WorldSetting.SPRAY_VELOCITY_X, velocityX);
            sprayParticlePoolStruct.setValue(particle, WorldSetting.SPRAY_VELOCITY_Y, velocityY);
            sprayParticlePoolStruct.setValue(particle, WorldSetting.SPRAY_VELOCITY_Z, velocityZ);
            sprayParticlePoolStruct.move(particle, velocityX * deltaTime, velocityY * deltaTime, velocityZ * deltaTime);

            float dx =
                    ParticleUtility.toFrameX(worldHandle, sprayParticlePoolStruct.getX(particle), originX) - camera.x;
            float dz = ParticleUtility.toFrameZ(worldHandle, sprayParticlePoolStruct.getZ(particle), originZ)
                    - camera.z;
            float age = sprayParticlePoolStruct.getValue(particle, WorldSetting.SPRAY_AGE);
            boolean landed = velocityY < 0f && sprayParticlePoolStruct.getY(particle)
                    < sprayParticlePoolStruct.getValue(particle, WorldSetting.SPRAY_FLOOR);

            if (age >= sprayParticlePoolStruct.getValue(particle, WorldSetting.SPRAY_LIFE)
                    || landed
                    || dx * dx + dz * dz > reach * reach)
                sprayParticlePoolStruct.retire(particle);
        }
    }

    private void spawn(WorldHandle worldHandle, double cameraX, float cameraY, double cameraZ, float deltaTime) {

        sourceSeconds -= deltaTime;

        if (sourceSeconds <= 0f) {
            sourceSeconds = WorldSetting.SPRAY_SOURCE_SECONDS;
            gatherSources(worldHandle, cameraX, cameraY, cameraZ);
        }

        for (int source = 0; source < sourceCount; source++) {

            float drop = sourceDrop[source];
            float area = sourceSizeX[source] * sourceSizeZ[source];

            for (int kind = 0; kind < WorldSetting.SPRAY_KINDS; kind++) {

                int debt = source * WorldSetting.SPRAY_KINDS + kind;
                float perBlock = WorldSetting.SPRAY_RATE_PER_BLOCK[kind]
                        * (1f + drop * WorldSetting.SPRAY_RATE_PER_DROP[kind]);
                float rate = Math.min(perBlock, WorldSetting.SPRAY_RATE_MAX_PER_BLOCK[kind])
                        * area
                        * CurveUtility.smoothstep(
                                WorldSetting.SPRAY_DROP_MIN[kind], WorldSetting.SPRAY_DROP_FULL[kind], drop);

                sourceDebts[debt] += rate * deltaTime;

                while (sourceDebts[debt] >= 1f) {

                    sourceDebts[debt] -= 1f;

                    if (!spawnParticle(source, kind)) {
                        sourceDebts[debt] = 0f;
                        break;
                    }
                }
            }
        }
    }

    private void gatherSources(WorldHandle worldHandle, double cameraX, float cameraY, double cameraZ) {

        long center = ColumnHeightUtility.resolveColumnChunk(
                worldHandle, (int) Math.floor(cameraX), (int) Math.floor(cameraZ));
        int centerX = Coordinate2Long.unpackX(center);
        int centerZ = Coordinate2Long.unpackY(center);
        int chunks = WorldSetting.SPRAY_SOURCE_CHUNKS;
        float reach = WorldSetting.SPRAY_SOURCE_REACH;
        int lowest = Math.max(0, (int) Math.floor((cameraY - reach) / EngineSetting.CHUNK_SIZE));
        int highest = Math.min(EngineSetting.WORLD_HEIGHT - 1,
                (int) Math.floor((cameraY + reach) / EngineSetting.CHUNK_SIZE));

        sourceCount = 0;

        for (int offsetZ = -chunks; offsetZ <= chunks; offsetZ++)
            for (int offsetX = -chunks; offsetX <= chunks; offsetX++) {

                ChunkInstance chunkInstance = worldStreamManager.getChunkInstance(WorldWrapUtility.wrapAroundWorld(
                        worldHandle, Coordinate2Long.pack(centerX + offsetX, centerZ + offsetZ)));

                if (chunkInstance == null || chunkInstance.getWorldHandle() != worldHandle)
                    continue;

                for (int subChunkIndex = lowest; subChunkIndex <= highest; subChunkIndex++) {

                    SubChunkInstance subChunkInstance = chunkInstance.getSubChunk(subChunkIndex);

                    if (subChunkInstance != null)
                        gatherFeet(worldHandle, chunkInstance, subChunkIndex, subChunkInstance.getLiquidFalls(),
                                cameraX, cameraY, cameraZ);
                }
            }
    }

    private void gatherFeet(
            WorldHandle worldHandle,
            ChunkInstance chunkInstance,
            int subChunkIndex,
            LiquidFallStruct liquidFallStruct,
            double cameraX,
            float cameraY,
            double cameraZ) {

        int count = liquidFallStruct.getCount();
        double chunkX = ParticleUtility.resolveOriginX(chunkInstance.getCoordinate());
        double chunkZ = ParticleUtility.resolveOriginZ(chunkInstance.getCoordinate());
        float reach = WorldSetting.SPRAY_SOURCE_REACH;

        for (int i = 0; i < count && sourceCount < WorldSetting.SPRAY_SOURCE_CAPACITY; i++) {

            int foot = liquidFallStruct.getFoot(i);

            if (foot == WorldSetting.LIQUID_FALL_FOOT_NONE)
                continue;

            int sizeX = LiquidFlowUtility.getFootSizeX(foot);
            int sizeZ = LiquidFlowUtility.getFootSizeZ(foot);
            double x = chunkX + LiquidFlowUtility.getFootX(foot) + sizeX * EngineSetting.HALF_DOUBLE;
            double y = subChunkIndex * EngineSetting.CHUNK_SIZE + LiquidFlowUtility.getFootY(foot) + 1.0;
            double z = chunkZ + LiquidFlowUtility.getFootZ(foot) + sizeZ * EngineSetting.HALF_DOUBLE;
            float dx = (float) WorldWrapUtility.wrappedBlockDeltaX(worldHandle, x, cameraX);
            float dy = (float) (y - cameraY);
            float dz = (float) WorldWrapUtility.wrappedBlockDeltaZ(worldHandle, z, cameraZ);

            if (dx * dx + dy * dy + dz * dz > reach * reach)
                continue;

            Direction3Vector side = Direction3Vector.VALUES[LiquidFlowUtility.getFootSide(foot)];
            int source = sourceCount++;

            sourceX[source] = x;
            sourceY[source] = y;
            sourceZ[source] = z;
            sourceSizeX[source] = sizeX;
            sourceSizeZ[source] = sizeZ;
            sourceDrop[source] = LiquidFlowUtility.getFootDrop(foot);
            sourceAwayX[source] = -side.x;
            sourceAwayZ[source] = -side.z;

            for (int kind = 0; kind < WorldSetting.SPRAY_KINDS; kind++)
                sourceDebts[source * WorldSetting.SPRAY_KINDS + kind] = 0f;
        }
    }

    private boolean spawnParticle(int source, int kind) {

        float drop = sourceDrop[source];
        double floor = sourceY[source];
        int particle = sprayParticlePoolStruct.spawn(
                sourceX[source] + (random.nextDouble() - EngineSetting.HALF_DOUBLE) * sourceSizeX[source],
                floor + WorldSetting.SPRAY_LIFT[kind],
                sourceZ[source] + (random.nextDouble() - EngineSetting.HALF_DOUBLE) * sourceSizeZ[source]);

        if (particle == EngineSetting.INDEX_NOT_FOUND)
            return false;

        float root = (float) Math.sqrt(drop);
        float speed = Math.min(
                WorldSetting.SPRAY_SPEED_BASE[kind] + root * WorldSetting.SPRAY_SPEED_PER_ROOT_DROP[kind],
                WorldSetting.SPRAY_SPEED_LIMIT[kind])
                * ParticleUtility.roll(random, WorldSetting.SPRAY_SPEED_JITTER_MIN, 1f);
        float turn = ParticleUtility.roll(random, 0f, WorldSetting.PARTICLE_FULL_TURN);
        float scatter = speed * WorldSetting.SPRAY_SCATTER[kind] * (float) random.nextDouble();
        float away = speed * WorldSetting.SPRAY_AWAY[kind];
        float size = Math.min(
                ParticleUtility.roll(random, WorldSetting.SPRAY_SIZE_MIN[kind], WorldSetting.SPRAY_SIZE_MAX[kind])
                        + drop * WorldSetting.SPRAY_SIZE_PER_DROP[kind],
                WorldSetting.SPRAY_SIZE_LIMIT[kind]);

        sprayParticlePoolStruct.setValue(particle, WorldSetting.SPRAY_LIFE, ParticleUtility.roll(
                random, WorldSetting.SPRAY_LIFE_MIN[kind], WorldSetting.SPRAY_LIFE_MAX[kind]));
        sprayParticlePoolStruct.setValue(particle, WorldSetting.SPRAY_KIND, kind);
        sprayParticlePoolStruct.setValue(particle, WorldSetting.SPRAY_SIZE, size);
        sprayParticlePoolStruct.setValue(particle, WorldSetting.SPRAY_SEED, (float) random.nextDouble());
        sprayParticlePoolStruct.setValue(particle, WorldSetting.SPRAY_FLOOR, (float) floor);
        sprayParticlePoolStruct.setValue(particle, WorldSetting.SPRAY_VELOCITY_X,
                sourceAwayX[source] * away + (float) Math.cos(turn) * scatter);
        sprayParticlePoolStruct.setValue(
                particle, WorldSetting.SPRAY_VELOCITY_Y, speed * WorldSetting.SPRAY_UPWARD[kind]);
        sprayParticlePoolStruct.setValue(particle, WorldSetting.SPRAY_VELOCITY_Z,
                sourceAwayZ[source] * away + (float) Math.sin(turn) * scatter);

        return true;
    }

    // Draw \\

    private void lay(WorldHandle worldHandle, double originX, double originZ) {
        for (int particle = 0; particle < sprayParticlePoolStruct.getCount(); particle++) {

            int kind = (int) sprayParticlePoolStruct.getValue(particle, WorldSetting.SPRAY_KIND);
            float age = sprayParticlePoolStruct.getValue(particle, WorldSetting.SPRAY_AGE);
            float life = sprayParticlePoolStruct.getValue(particle, WorldSetting.SPRAY_LIFE);

            int slot = 0;

            instance[slot++] = ParticleUtility.toFrameX(worldHandle, sprayParticlePoolStruct.getX(particle), originX);
            instance[slot++] = (float) sprayParticlePoolStruct.getY(particle);
            instance[slot++] = ParticleUtility.toFrameZ(worldHandle, sprayParticlePoolStruct.getZ(particle), originZ);
            instance[slot++] = Math.min(1f, age / life);
            instance[slot++] = sprayParticlePoolStruct.getValue(particle, WorldSetting.SPRAY_SIZE);
            instance[slot++] = kind;
            instance[slot++] = sprayParticlePoolStruct.getValue(particle, WorldSetting.SPRAY_SEED);
            instance[slot++] = Math.max(0f, Math.min(
                    Math.min(1f, age / WorldSetting.SPRAY_FADE_IN_SECONDS[kind]),
                    (life - age) / WorldSetting.SPRAY_FADE_OUT_SECONDS[kind]));
            compositeBufferInstance.addInstance(instance);
        }
    }
}
