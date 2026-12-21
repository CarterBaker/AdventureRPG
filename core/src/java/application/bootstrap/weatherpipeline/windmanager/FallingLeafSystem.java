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
import application.bootstrap.shaderpipeline.spritemanager.SpriteManager;
import application.bootstrap.weatherpipeline.WeatherSetting;
import application.bootstrap.weatherpipeline.precipitationmanager.PrecipitationSystem;
import application.bootstrap.weatherpipeline.wind.WindInstance;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.blockmanager.BlockManager;
import application.bootstrap.worldpipeline.chunk.ChunkInstance;
import application.bootstrap.worldpipeline.grid.GridInstance;
import application.bootstrap.worldpipeline.gridmanager.WorldSystem;
import application.bootstrap.worldpipeline.liquidmanager.WaterSystem;
import application.bootstrap.worldpipeline.particle.ParticlePoolStruct;
import application.bootstrap.worldpipeline.tree.TreeInstance;
import application.bootstrap.worldpipeline.tree.TreeShapeStruct;
import application.bootstrap.worldpipeline.util.ColumnHeightUtility;
import application.bootstrap.worldpipeline.util.ParticleUtility;
import application.bootstrap.worldpipeline.util.WorldWrapUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.worldstreammanager.WorldStreamManager;
import engine.graphics.color.PackedColorUtility;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import engine.util.mathematics.extras.Coordinate2Long;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class FallingLeafSystem extends SystemPackage {

    /*
     * Leaves falling from the trees around this window's camera. The trees standing near it whose shape is already
     * grown are gathered again every second, and leaves are torn from them, a few in calm air and many in a gust, each
     * from a point inside one of its tree's own leaf clusters and in that cluster's color, now and then a dry one. A
     * leaf lives in the world: it drifts with the wind as it falls, rocking and spinning in the vertex shader, comes to
     * rest on the top of the column beneath it, lies there a while and fades. All are drawn as cards from the leaf's
     * picture, one instanced draw into the precipitation target, hidden behind the scene by its depth; none are drawn
     * while the camera is under water.
     */

    // Internal
    private PlayerManager playerManager;
    private ClockManager clockManager;
    private RenderManager renderManager;
    private MaterialManager materialManager;
    private PrimitiveMeshBranch primitiveMeshBranch;
    private SpriteManager spriteManager;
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

    // Sources
    private ObjectArrayList<TreeInstance> sources;
    private float sourceSeconds;

    // Leaves
    private ParticlePoolStruct leavesParticlePoolStruct;
    private SplittableRandom random;
    private float spawnDebt;

    // Internal \\

    @Override
    protected void create() {

        // Draw
        this.instance = new float[WeatherSetting.LEAF_INSTANCE_FLOATS];

        // Sources
        this.sources = new ObjectArrayList<>();

        // Leaves
        this.leavesParticlePoolStruct =
                new ParticlePoolStruct(WeatherSetting.LEAF_CAPACITY, WeatherSetting.LEAF_FLOATS);
        this.random = new SplittableRandom(WeatherSetting.LEAF_RANDOM_SEED);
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
                primitiveMeshBranch.resolveCard(WorldSetting.PARTICLE_QUAD_MESH, WorldSetting.PARTICLE_VAO),
                WeatherSetting.LEAF_INSTANCE_ATTR_SIZES);
        this.materialInstance = materialManager.cloneMaterial(
                materialManager.getMaterialIDFromMaterialName(WeatherSetting.LEAF_MATERIAL));

        ParticleUtility.bindSceneDepth(
                materialInstance,
                worldSystem.getWorldFbo().getDepthTexture(),
                waterSystem.getWaterFbo().getDepthTexture());
        materialInstance.setUniform(
                WeatherSetting.UNIFORM_LEAF_TEXTURE,
                spriteManager.getSpriteHandleFromSpriteName(WeatherSetting.SPRITE_WEATHER_LEAF).getGpuHandle());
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
            leavesParticlePoolStruct.clear();
            sources.clear();
            return;
        }

        EntityInstance playerEntityInstance = playerManager.getPlayerForWindow(windowID);
        WorldHandle worldHandle = playerEntityInstance.getWorldHandle();
        long chunkCoordinate = playerEntityInstance.getWorldPositionStruct().getChunkCoordinate();
        double originX = ParticleUtility.resolveOriginX(chunkCoordinate);
        double originZ = ParticleUtility.resolveOriginZ(chunkCoordinate);
        Vector3 camera = context.getWindow().getActiveCamera().getPosition();
        WindInstance windInstance = gridInstance.getWindInstance();
        float gust = ParticleUtility.resolveGust(windInstance.getLocalWindSpeed());
        float deltaTime = clockManager.isPaused() ? 0f : internal.getDeltaTime();

        advance(worldHandle, originX, originZ, camera, windInstance, gust, deltaTime);
        spawn(worldHandle, originX + camera.x, camera.y, originZ + camera.z, gust, deltaTime);

        if (waterSystem.isCameraSubmerged())
            return;

        lay(worldHandle, originX, originZ);

        materialInstance.setUBO(gridInstance.getSkyColorUBO());
        ParticleUtility.draw(
                renderManager, materialInstance, compositeBufferInstance, precipitationSystem.getPrecipitationFbo(),
                context.getWindow());
    }

    // Leaves \\

    private void advance(
            WorldHandle worldHandle,
            double originX,
            double originZ,
            Vector3 camera,
            WindInstance windInstance,
            float gust,
            float deltaTime) {

        Vector3 direction = windInstance.getLocalWindDirection();
        float driftX = direction.x * windInstance.getLocalWindSpeed() * WeatherSetting.LEAF_DRIFT_SHARE;
        float driftZ = direction.z * windInstance.getLocalWindSpeed() * WeatherSetting.LEAF_DRIFT_SHARE;
        float ease = Math.min(1f, WeatherSetting.LEAF_DRAG * deltaTime);
        float drop = WeatherSetting.LEAF_FALL_SPEED * (1f - WeatherSetting.LEAF_GUST_FALL_SHARE * gust) * deltaTime;
        float reach = WeatherSetting.LEAF_RETIRE_REACH;

        for (int leaf = leavesParticlePoolStruct.getCount() - 1; leaf >= 0; leaf--) {

            leavesParticlePoolStruct.addValue(leaf, WeatherSetting.LEAF_AGE, deltaTime);

            float dx = ParticleUtility.toFrameX(worldHandle, leavesParticlePoolStruct.getX(leaf), originX) - camera.x;
            float dz = ParticleUtility.toFrameZ(worldHandle, leavesParticlePoolStruct.getZ(leaf), originZ) - camera.z;

            if (leavesParticlePoolStruct.getValue(leaf, WeatherSetting.LEAF_AGE) >= WeatherSetting.LEAF_LIFE_MAX
                    || dx * dx + dz * dz > reach * reach) {
                leavesParticlePoolStruct.retire(leaf);
                continue;
            }

            float rest = leavesParticlePoolStruct.getValue(leaf, WeatherSetting.LEAF_REST);

            if (rest >= 0f) {

                if (rest + deltaTime >= WeatherSetting.LEAF_REST_SECONDS)
                    leavesParticlePoolStruct.retire(leaf);
                else
                    leavesParticlePoolStruct.setValue(leaf, WeatherSetting.LEAF_REST, rest + deltaTime);

                continue;
            }

            float velocityX = leavesParticlePoolStruct.getValue(leaf, WeatherSetting.LEAF_VELOCITY_X);
            float velocityZ = leavesParticlePoolStruct.getValue(leaf, WeatherSetting.LEAF_VELOCITY_Z);

            velocityX += (driftX - velocityX) * ease;
            velocityZ += (driftZ - velocityZ) * ease;
            leavesParticlePoolStruct.setValue(leaf, WeatherSetting.LEAF_VELOCITY_X, velocityX);
            leavesParticlePoolStruct.setValue(leaf, WeatherSetting.LEAF_VELOCITY_Z, velocityZ);
            leavesParticlePoolStruct.move(leaf, velocityX * deltaTime, -drop, velocityZ * deltaTime);

            if (!land(worldHandle, leaf))
                leavesParticlePoolStruct.retire(leaf);
        }
    }

    private boolean land(WorldHandle worldHandle, int leaf) {

        int columnX = (int) Math.floor(leavesParticlePoolStruct.getX(leaf));
        int columnZ = (int) Math.floor(leavesParticlePoolStruct.getZ(leaf));

        if (columnX != Float.floatToRawIntBits(leavesParticlePoolStruct.getValue(leaf, WeatherSetting.LEAF_COLUMN_X))
                || columnZ != Float.floatToRawIntBits(
                        leavesParticlePoolStruct.getValue(leaf, WeatherSetting.LEAF_COLUMN_Z))) {

            int top =
                    ColumnHeightUtility.findColumnTop(worldStreamManager, blockManager, worldHandle, columnX, columnZ);

            if (top == EngineSetting.INDEX_NOT_FOUND)
                return false;

            leavesParticlePoolStruct.setValue(leaf, WeatherSetting.LEAF_GROUND, top);
            leavesParticlePoolStruct.setValue(leaf, WeatherSetting.LEAF_COLUMN_X, Float.intBitsToFloat(columnX));
            leavesParticlePoolStruct.setValue(leaf, WeatherSetting.LEAF_COLUMN_Z, Float.intBitsToFloat(columnZ));
        }

        double rest =
                leavesParticlePoolStruct.getValue(leaf, WeatherSetting.LEAF_GROUND) + WeatherSetting.LEAF_REST_LIFT;

        if (leavesParticlePoolStruct.getY(leaf) > rest)
            return true;

        if (leavesParticlePoolStruct.getY(leaf) > rest
                - WeatherSetting.LEAF_REST_LIFT * WeatherSetting.LEAF_REST_SNAP_LIFTS)
            leavesParticlePoolStruct.setY(leaf, rest);

        leavesParticlePoolStruct.setValue(leaf, WeatherSetting.LEAF_REST, 0f);

        return true;
    }

    // Spawn \\

    private void spawn(
            WorldHandle worldHandle,
            double cameraX,
            float cameraY,
            double cameraZ,
            float gust,
            float deltaTime) {

        sourceSeconds -= deltaTime;

        if (sourceSeconds <= 0f) {
            sourceSeconds = WeatherSetting.LEAF_SOURCE_SECONDS;
            gatherSources(worldHandle, cameraX, cameraZ);
        }

        if (sources.isEmpty())
            return;

        float rate = (WeatherSetting.LEAF_RATE_CALM + WeatherSetting.LEAF_RATE_GUST * gust)
                * Math.min(1f, sources.size() / (float) WeatherSetting.LEAF_SOURCE_FULL);

        spawnDebt = Math.min(spawnDebt + rate * deltaTime, 1f);

        if (spawnDebt < 1f)
            return;

        spawnDebt -= 1f;
        spawnLeaf(worldHandle, cameraX, cameraY, cameraZ, sources.get(random.nextInt(sources.size())));
    }

    private void gatherSources(WorldHandle worldHandle, double cameraX, double cameraZ) {

        long center = ColumnHeightUtility.resolveColumnChunk(
                worldHandle, (int) Math.floor(cameraX), (int) Math.floor(cameraZ));
        int centerX = Coordinate2Long.unpackX(center);
        int centerZ = Coordinate2Long.unpackY(center);
        int chunks = WeatherSetting.LEAF_SOURCE_CHUNKS;
        float reach = WeatherSetting.LEAF_SOURCE_REACH;

        sources.clear();

        for (int offsetZ = -chunks; offsetZ <= chunks; offsetZ++)
            for (int offsetX = -chunks; offsetX <= chunks; offsetX++) {

                ChunkInstance chunkInstance = worldStreamManager.getChunkInstance(WorldWrapUtility.wrapAroundWorld(
                        worldHandle, Coordinate2Long.pack(centerX + offsetX, centerZ + offsetZ)));

                if (chunkInstance == null || chunkInstance.getWorldHandle() != worldHandle)
                    continue;

                TreeInstance[] trees = chunkInstance.getTreePaletteHandle().getTrees();

                for (int i = 0; i < trees.length; i++) {

                    TreeInstance treeInstance = trees[i];
                    float dx = (float) WorldWrapUtility.wrappedBlockDeltaX(
                            worldHandle, treeInstance.getAnchorX() + WorldSetting.TREE_ROOT_CENTER_BLOCKS, cameraX);
                    float dz = (float) WorldWrapUtility.wrappedBlockDeltaZ(
                            worldHandle, treeInstance.getAnchorZ() + WorldSetting.TREE_ROOT_CENTER_BLOCKS, cameraZ);

                    if (treeInstance.isRealized() && dx * dx + dz * dz <= reach * reach)
                        sources.add(treeInstance);
                }
            }
    }

    private void spawnLeaf(
            WorldHandle worldHandle,
            double cameraX,
            float cameraY,
            double cameraZ,
            TreeInstance treeInstance) {

        if (!treeInstance.isRealized())
            return;

        TreeShapeStruct treeShapeStruct = treeInstance.getShape();

        if (treeShapeStruct.getLeafCount() == 0)
            return;

        int cluster = random.nextInt(treeShapeStruct.getLeafCount());
        float rise = ParticleUtility.roll(random, -1f, 1f);
        float turn = ParticleUtility.roll(random, 0f, WorldSetting.PARTICLE_FULL_TURN);
        float spread = (float) Math.sqrt(1f - rise * rise);
        float shell = ParticleUtility.roll(random, WeatherSetting.LEAF_SHELL_MIN, 1f);
        double x = treeInstance.getAnchorX() + WorldSetting.TREE_ROOT_CENTER_BLOCKS + treeShapeStruct.getLeafX(cluster)
                + Math.cos(turn) * spread * treeShapeStruct.getLeafRadiusH(cluster) * shell;
        double y =
                treeInstance.getBaseY() + treeShapeStruct.getLeafY(cluster)
                        + rise * treeShapeStruct.getLeafRadiusV(cluster) * shell;
        double z = treeInstance.getAnchorZ() + WorldSetting.TREE_ROOT_CENTER_BLOCKS + treeShapeStruct.getLeafZ(cluster)
                + Math.sin(turn) * spread * treeShapeStruct.getLeafRadiusH(cluster) * shell;
        float dx = (float) WorldWrapUtility.wrappedBlockDeltaX(worldHandle, x, cameraX);
        float dy = (float) (y - cameraY);
        float dz = (float) WorldWrapUtility.wrappedBlockDeltaZ(worldHandle, z, cameraZ);
        float reach = WeatherSetting.LEAF_SOURCE_REACH;

        if (dx * dx + dy * dy + dz * dz > reach * reach)
            return;

        int leaf = leavesParticlePoolStruct.spawn(x, y, z);

        if (leaf == EngineSetting.INDEX_NOT_FOUND)
            return;

        leavesParticlePoolStruct.setValue(leaf, WeatherSetting.LEAF_SEED, (float) random.nextDouble());
        leavesParticlePoolStruct.setValue(leaf, WeatherSetting.LEAF_REST, WeatherSetting.LEAF_AIRBORNE);
        leavesParticlePoolStruct.setValue(
                leaf, WeatherSetting.LEAF_COLUMN_X, Float.intBitsToFloat(EngineSetting.INDEX_NOT_FOUND));
        leavesParticlePoolStruct.setValue(
                leaf, WeatherSetting.LEAF_COLUMN_Z, Float.intBitsToFloat(EngineSetting.INDEX_NOT_FOUND));
        leavesParticlePoolStruct.setValue(leaf, WeatherSetting.LEAF_SIZE, ParticleUtility.roll(
                random, WeatherSetting.LEAF_SIZE_MIN, WeatherSetting.LEAF_SIZE_MAX));
        leavesParticlePoolStruct.setValue(leaf, WeatherSetting.LEAF_SPIN, ParticleUtility.roll(
                random, WeatherSetting.LEAF_SPIN_MIN, WeatherSetting.LEAF_SPIN_MAX));
        colorLeaf(leaf, treeInstance, treeShapeStruct.isLeafAccent(cluster));
    }

    private void colorLeaf(int leaf, TreeInstance treeInstance, boolean accent) {

        int albedo = treeInstance.getTreeHandle().getPartAlbedos()[
                accent ? WorldSetting.TREE_PART_ACCENT : WorldSetting.TREE_PART_LEAF];
        float shade = ParticleUtility.roll(random, WeatherSetting.LEAF_SHADE_MIN, WeatherSetting.LEAF_SHADE_MAX)
                * WeatherSetting.LEAF_COLOR_SCALE;
        float dry = random.nextDouble() < WeatherSetting.LEAF_DRY_SHARE ? WeatherSetting.LEAF_DRY_MIX : 0f;

        leavesParticlePoolStruct.setValue(leaf, WeatherSetting.LEAF_RED,
                PackedColorUtility.red(albedo) * shade * (1f - dry) + WeatherSetting.LEAF_DRY_RED * dry);
        leavesParticlePoolStruct.setValue(leaf, WeatherSetting.LEAF_GREEN,
                PackedColorUtility.green(albedo) * shade * (1f - dry) + WeatherSetting.LEAF_DRY_GREEN * dry);
        leavesParticlePoolStruct.setValue(leaf, WeatherSetting.LEAF_BLUE,
                PackedColorUtility.blue(albedo) * shade * (1f - dry) + WeatherSetting.LEAF_DRY_BLUE * dry);
    }

    // Draw \\

    private void lay(WorldHandle worldHandle, double originX, double originZ) {
        for (int leaf = 0; leaf < leavesParticlePoolStruct.getCount(); leaf++) {

            float age = leavesParticlePoolStruct.getValue(leaf, WeatherSetting.LEAF_AGE);
            float rest = leavesParticlePoolStruct.getValue(leaf, WeatherSetting.LEAF_REST);
            boolean resting = rest >= 0f;

            int slot = 0;

            instance[slot++] = ParticleUtility.toFrameX(worldHandle, leavesParticlePoolStruct.getX(leaf), originX);
            instance[slot++] = (float) leavesParticlePoolStruct.getY(leaf);
            instance[slot++] = ParticleUtility.toFrameZ(worldHandle, leavesParticlePoolStruct.getZ(leaf), originZ);
            instance[slot++] = age;
            instance[slot++] = leavesParticlePoolStruct.getValue(leaf, WeatherSetting.LEAF_RED);
            instance[slot++] = leavesParticlePoolStruct.getValue(leaf, WeatherSetting.LEAF_GREEN);
            instance[slot++] = leavesParticlePoolStruct.getValue(leaf, WeatherSetting.LEAF_BLUE);
            instance[slot++] = leavesParticlePoolStruct.getValue(leaf, WeatherSetting.LEAF_SEED);
            instance[slot++] = resting ? Math.min(1f, rest / WeatherSetting.LEAF_SETTLE_SECONDS) : 0f;
            instance[slot++] = Math.min(
                    Math.min(1f, age / WeatherSetting.LEAF_FADE_IN_SECONDS),
                    resting
                            ? Math.min(1f, (WeatherSetting.LEAF_REST_SECONDS - rest)
                                    / WeatherSetting.LEAF_FADE_OUT_SECONDS)
                            : 1f);
            instance[slot++] = leavesParticlePoolStruct.getValue(leaf, WeatherSetting.LEAF_SIZE);
            instance[slot++] = leavesParticlePoolStruct.getValue(leaf, WeatherSetting.LEAF_SPIN);
            compositeBufferInstance.addInstance(instance);
        }
    }
}
