package application.bootstrap.worldpipeline.treemanager;

import application.bootstrap.combatpipeline.projectilemanager.ProjectileManager;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.geometrypipeline.dynamicgeometrymanager.TreeShapeMeshBranch;
import application.bootstrap.itempipeline.itemmanager.ItemManager;
import application.bootstrap.physicspipeline.PhysicsSetting;
import application.bootstrap.soundpipeline.soundcuemanager.SoundCueManager;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.tree.TreeFallInstance;
import application.bootstrap.worldpipeline.tree.TreeFallState;
import application.bootstrap.worldpipeline.tree.TreeHandle;
import application.bootstrap.worldpipeline.tree.TreeInstance;
import application.bootstrap.worldpipeline.tree.TreeLogStruct;
import application.bootstrap.worldpipeline.tree.TreeShapeStruct;
import application.bootstrap.worldpipeline.util.BiomeFieldUtility;
import application.kernel.threadpipeline.thread.ThreadHandle;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.extras.Coordinate2Long;
import engine.util.mathematics.quaternions.Quaternion;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class TreeFallBranch extends BranchPackage {

    /*
     * Owns every piece of tree falling free. fell() takes the piece a cut
     * freed and builds its geometry on a worker, exactly as a chunk would
     * draw it, or as a model of itself when it is too great to grow sub-voxel
     * by sub-voxel; then the stream redraws the stump left behind. Until both
     * are done the tree still stands whole on screen, and only then is the
     * piece let fall, so the tree never blinks and no stroke stalls the frame
     * however great the tree. A piece standing upright topples about
     * its cut, away from whoever cut it, its swing gathering speed as a rod
     * hinged at its foot does under gravity, until it lies down; any other
     * piece drops straight down. It rests a moment where it landed, then
     * breaks into its drops: logs for its wood, each stretch of wood the
     * thickest log it is thick enough for, so a trunk gives great logs and a
     * limb small ones, and the odd seed for its leaves, every drop thrown out
     * from where it lay.
     */

    // Internal
    private TreeRebuildBranch treeRebuildBranch;
    private TreeShapeMeshBranch treeShapeMeshBranch;
    private ItemManager itemManager;
    private ProjectileManager projectileManager;
    private ThreadHandle threadHandle;
    private SoundCueManager soundCueManager;

    // Cues
    private int fallCueID;
    private int landCueID;

    // Falls
    private ObjectArrayList<TreeFallInstance> falls;

    // Settings
    private int chunkSize;
    private int resolution;

    // Scratch
    private float[] pointScratch;
    private float[] logLength;
    private Vector3 positionScratch;
    private Vector3 velocityScratch;
    private Vector3 spinScratch;
    private Quaternion orientationScratch;

    // Internal \\

    @Override
    protected void create() {

        // Falls
        this.falls = new ObjectArrayList<>();

        // Settings
        this.chunkSize = EngineSetting.CHUNK_SIZE;
        this.resolution = EngineSetting.SUB_VOXEL_RESOLUTION;

        // Scratch
        this.pointScratch = new float[EngineSetting.AXIS_COUNT];
        this.logLength = new float[WorldSetting.TREE_MAX_LOG_KINDS];
        this.positionScratch = new Vector3();
        this.velocityScratch = new Vector3();
        this.spinScratch = new Vector3();
        this.orientationScratch = new Quaternion();
    }

    @Override
    protected void get() {

        this.treeRebuildBranch = get(TreeRebuildBranch.class);
        this.treeShapeMeshBranch = get(TreeShapeMeshBranch.class);
        this.itemManager = get(ItemManager.class);
        this.projectileManager = get(ProjectileManager.class);
        this.threadHandle = getThreadHandleFromThreadName(EngineSetting.WORLD_STREAMING_THREAD_NAME);
        this.soundCueManager = get(SoundCueManager.class);
    }

    @Override
    protected void awake() {

        // Cues
        this.fallCueID = soundCueManager.getCueIDFromCueName(EngineSetting.SOUND_CUE_TREE_FALL);
        this.landCueID = soundCueManager.getCueIDFromCueName(EngineSetting.SOUND_CUE_TREE_LAND);
    }

    // Fell \\

    void fell(
            TreeInstance treeInstance,
            TreeShapeStruct pieceTreeShapeStruct,
            EntityInstance fellerEntityInstance,
            float pivotX,
            float pivotY,
            float pivotZ,
            float headingX,
            float headingZ,
            boolean toppling) {

        if (pieceTreeShapeStruct.isEmpty()) {
            treeRebuildBranch.rebuildTree(treeInstance, false);
            return;
        }

        TreeFallInstance treeFallInstance = create(TreeFallInstance.class);

        treeFallInstance.constructor(treeInstance, pieceTreeShapeStruct, fellerEntityInstance, pivotX, pivotY, pivotZ,
                headingX, headingZ, toppling);
        falls.add(treeFallInstance);

        executeAsync(threadHandle, () -> buildGeometry(treeFallInstance));
    }

    // Worker
    private void buildGeometry(TreeFallInstance treeFallInstance) {

        FloatArrayList bark = new FloatArrayList();
        FloatArrayList leaves = new FloatArrayList();

        treeShapeMeshBranch.buildShape(treeFallInstance.getPiece(), bark, leaves);
        treeFallInstance.publishGeometry(bark, leaves);
    }

    // Update \\

    void update(float deltaTime) {
        for (int i = falls.size() - 1; i >= 0; i--) {

            TreeFallInstance treeFallInstance = falls.get(i);

            switch (treeFallInstance.getState()) {
                case BUILDING:
                    awaitPiece(treeFallInstance);
                    break;
                case WAITING:
                    beginFall(treeFallInstance, deltaTime);
                    break;
                case FALLING:
                    advanceFall(treeFallInstance, deltaTime);
                    break;
                case RESTING:
                    rest(treeFallInstance, deltaTime);
                    break;
                case DONE:
                    falls.remove(i);
                    break;
            }
        }
    }

    private void awaitPiece(TreeFallInstance treeFallInstance) {

        if (!treeFallInstance.isBuilt())
            return;

        treeRebuildBranch.rebuildTree(treeFallInstance.getTree(), false);
        treeFallInstance.setState(TreeFallState.WAITING);
    }

    private void beginFall(TreeFallInstance treeFallInstance, float deltaTime) {

        treeFallInstance.setWaitSeconds(treeFallInstance.getWaitSeconds() + deltaTime);

        if (!treeRebuildBranch.isTreeRedrawn(treeFallInstance.getTree())
                && treeFallInstance.getWaitSeconds() < WorldSetting.TREE_FALL_STUMP_WAIT_SECONDS)
            return;

        treeShapeMeshBranch.uploadMeshes(treeFallInstance.getBuiltBark(), treeFallInstance.getBarkMeshes());
        treeShapeMeshBranch.uploadMeshes(treeFallInstance.getBuiltLeaves(), treeFallInstance.getLeafMeshes());

        treeFallInstance.setAngle(WorldSetting.TREE_FALL_START_RADIANS, 0f);
        treeFallInstance.setState(TreeFallState.FALLING);
        playAtRoot(fallCueID, treeFallInstance.getTree());
    }

    private void advanceFall(TreeFallInstance treeFallInstance, float deltaTime) {

        if (!treeFallInstance.isToppling()) {

            float dropSpeed = treeFallInstance.getDropSpeed() + PhysicsSetting.GRAVITY_FORCE * deltaTime;

            treeFallInstance.setDrop(treeFallInstance.getDrop() + dropSpeed * deltaTime, dropSpeed);

            if (treeFallInstance.getDrop() >= WorldSetting.TREE_FALL_DROP_BLOCKS)
                settle(treeFallInstance);

            return;
        }

        float length = Math.max(
                treeFallInstance.getPiece().getMaxY() - treeFallInstance.getPivotY(),
                WorldSetting.TREE_FALL_MIN_LENGTH_BLOCKS);
        float acceleration = WorldSetting.TREE_FALL_HINGE_ACCELERATION * PhysicsSetting.GRAVITY_FORCE / length
                * (float) Math.sin(treeFallInstance.getAngle());
        float angularSpeed = treeFallInstance.getAngularSpeed() + acceleration * deltaTime;
        float angle =
                Math.min(treeFallInstance.getAngle() + angularSpeed * deltaTime, WorldSetting.TREE_FALL_REST_RADIANS);

        treeFallInstance.setAngle(angle, angularSpeed);

        if (angle >= WorldSetting.TREE_FALL_REST_RADIANS)
            settle(treeFallInstance);
    }

    private void settle(TreeFallInstance treeFallInstance) {

        treeFallInstance.setRestSeconds(WorldSetting.TREE_FALL_REST_SECONDS);
        treeFallInstance.setState(TreeFallState.RESTING);
        playAtRoot(landCueID, treeFallInstance.getTree());
    }

    private void playAtRoot(int cueID, TreeInstance treeInstance) {
        soundCueManager.playCueAt(
                cueID,
                1f,
                treeInstance.getWorldHandle(),
                treeInstance.getRootChunkCoordinate(),
                Math.floorMod(treeInstance.getAnchorX(), EngineSetting.CHUNK_SIZE) + EngineSetting.CELL_CENTER_OFFSET,
                treeInstance.getBaseY(),
                Math.floorMod(treeInstance.getAnchorZ(), EngineSetting.CHUNK_SIZE) + EngineSetting.CELL_CENTER_OFFSET);
    }

    private void rest(TreeFallInstance treeFallInstance, float deltaTime) {

        treeFallInstance.setRestSeconds(treeFallInstance.getRestSeconds() - deltaTime);

        if (treeFallInstance.getRestSeconds() > 0f)
            return;

        shatter(treeFallInstance);
        treeShapeMeshBranch.disposeMeshes(treeFallInstance.getBarkMeshes());
        treeShapeMeshBranch.disposeMeshes(treeFallInstance.getLeafMeshes());
        treeFallInstance.setState(TreeFallState.DONE);
    }

    // Drops \\

    private void shatter(TreeFallInstance treeFallInstance) {

        TreeShapeStruct pieceTreeShapeStruct = treeFallInstance.getPiece();
        TreeHandle treeHandle = pieceTreeShapeStruct.getTreeHandle();
        ObjectArrayList<TreeLogStruct> logs = treeHandle.getWood().getLogs();
        int kinds = Math.min(logs.size(), WorldSetting.TREE_MAX_LOG_KINDS);
        int dropped = 0;

        for (int kind = 0; kind < kinds; kind++)
            logLength[kind] = 0f;

        for (int segment = 0;
                segment < pieceTreeShapeStruct.getSegmentCount() && dropped < WorldSetting.TREE_MAX_LOG_DROPS;
                segment++) {

            int kind = resolveLogKind(logs, kinds, pieceTreeShapeStruct, segment);

            if (kind == EngineSetting.INDEX_NOT_FOUND)
                continue;

            TreeLogStruct treeLogStruct = logs.get(kind);

            logLength[kind] += segmentLength(pieceTreeShapeStruct, segment);

            while (logLength[kind] >= treeLogStruct.getLengthBlocks() && dropped < WorldSetting.TREE_MAX_LOG_DROPS) {
                logLength[kind] -= treeLogStruct.getLengthBlocks();
                throwFromPiece(treeFallInstance, treeLogStruct.getItemName(),
                        segmentMiddle(pieceTreeShapeStruct, segment, EngineSetting.AXIS_X),
                        segmentMiddle(pieceTreeShapeStruct, segment, EngineSetting.AXIS_Y),
                        segmentMiddle(pieceTreeShapeStruct, segment, EngineSetting.AXIS_Z), dropped++);
            }
        }

        if (!treeHandle.getGrowth().hasSeed())
            return;

        int seeds = 0;

        for (int leaf = 0; leaf < pieceTreeShapeStruct.getLeafCount() && seeds < WorldSetting.TREE_MAX_SEED_DROPS;
                leaf++) {

            float roll = BiomeFieldUtility.hash01(BiomeFieldUtility.hashCell(
                    pieceTreeShapeStruct.getSeed() ^ WorldSetting.TREE_SEED_DROP_SALT,
                    pieceTreeShapeStruct.getLeafSource(leaf), 0));

            if (roll >= treeHandle.getGrowth().getSeedChance())
                continue;

            throwFromPiece(treeFallInstance, treeHandle.getGrowth().getSeedItemName(),
                    pieceTreeShapeStruct.getLeafX(leaf), pieceTreeShapeStruct.getLeafY(leaf),
                    pieceTreeShapeStruct.getLeafZ(leaf), dropped + seeds++);
        }
    }

    private int resolveLogKind(
            ObjectArrayList<TreeLogStruct> logs,
            int kinds,
            TreeShapeStruct pieceTreeShapeStruct,
            int segment) {

        float radius = (pieceTreeShapeStruct.getStartRadius(segment) + pieceTreeShapeStruct.getEndRadius(segment))
                * EngineSetting.HALF * resolution;

        for (int kind = 0; kind < kinds; kind++)
            if (radius >= logs.get(kind).getMinRadiusSubVoxels())
                return kind;

        return EngineSetting.INDEX_NOT_FOUND;
    }

    private float segmentLength(TreeShapeStruct pieceTreeShapeStruct, int segment) {

        float dx = pieceTreeShapeStruct.getEndX(segment) - pieceTreeShapeStruct.getStartX(segment);
        float dy = pieceTreeShapeStruct.getEndY(segment) - pieceTreeShapeStruct.getStartY(segment);
        float dz = pieceTreeShapeStruct.getEndZ(segment) - pieceTreeShapeStruct.getStartZ(segment);

        return (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    private float segmentMiddle(TreeShapeStruct pieceTreeShapeStruct, int segment, int axis) {

        if (axis == EngineSetting.AXIS_X)
            return (pieceTreeShapeStruct.getStartX(segment) + pieceTreeShapeStruct.getEndX(segment))
                    * EngineSetting.HALF;

        if (axis == EngineSetting.AXIS_Y)
            return (pieceTreeShapeStruct.getStartY(segment) + pieceTreeShapeStruct.getEndY(segment))
                    * EngineSetting.HALF;

        return (pieceTreeShapeStruct.getStartZ(segment) + pieceTreeShapeStruct.getEndZ(segment)) * EngineSetting.HALF;
    }

    private void throwFromPiece(
            TreeFallInstance treeFallInstance,
            String itemName,
            float x,
            float y,
            float z,
            int index) {

        treeFallInstance.transformPoint(x, y, z, 0f, 0f, 0f, pointScratch);
        throwDrop(treeFallInstance.getTree(), treeFallInstance.getFeller(), itemName,
                pointScratch[EngineSetting.AXIS_X], pointScratch[EngineSetting.AXIS_Y],
                pointScratch[EngineSetting.AXIS_Z], index);
    }

    void throwDrop(
            TreeInstance treeInstance,
            EntityInstance throwerEntityInstance,
            String itemName,
            float x,
            float y,
            float z,
            int index) {

        if (throwerEntityInstance == null)
            return;

        int chunkX = (int) Math.floorDiv(treeInstance.getAnchorX(), chunkSize);
        int chunkZ = (int) Math.floorDiv(treeInstance.getAnchorZ(), chunkSize);
        float rootX = treeInstance.getAnchorX() - (long) chunkX * chunkSize + WorldSetting.TREE_ROOT_CENTER_BLOCKS;
        float rootZ = treeInstance.getAnchorZ() - (long) chunkZ * chunkSize + WorldSetting.TREE_ROOT_CENTER_BLOCKS;
        float angle = BiomeFieldUtility.hash01(BiomeFieldUtility.hashCell(
                treeInstance.getSeed() ^ WorldSetting.TREE_DROP_ANGLE_SALT, index, 0))
                * (float) (Math.PI * EngineSetting.HALVES_PER_WHOLE_DOUBLE);

        positionScratch.set(rootX + x, treeInstance.getBaseY() + y + WorldSetting.TREE_DROP_LIFT_BLOCKS, rootZ + z);
        velocityScratch.set(
                (float) Math.cos(angle) * WorldSetting.TREE_DROP_SPREAD_SPEED,
                WorldSetting.TREE_DROP_LIFT_SPEED,
                (float) Math.sin(angle) * WorldSetting.TREE_DROP_SPREAD_SPEED);
        spinScratch.set((float) Math.sin(angle), 0f, (float) Math.cos(angle));
        orientationScratch.set(1f, 0f, 0f, 0f);

        projectileManager.drop(
                throwerEntityInstance,
                itemManager.createItem(itemName),
                Coordinate2Long.pack(chunkX, chunkZ),
                positionScratch,
                velocityScratch,
                spinScratch,
                WorldSetting.TREE_DROP_SPIN_RATE,
                orientationScratch);
    }

    // Accessible \\

    ObjectArrayList<TreeFallInstance> getFalls() {
        return falls;
    }
}
