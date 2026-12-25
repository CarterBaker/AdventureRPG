package application.bootstrap.lightingpipeline.naturallightmanager;

import application.bootstrap.lightingpipeline.LightingSetting;
import application.bootstrap.physicspipeline.raycastmanager.RaycastManager;
import application.bootstrap.physicspipeline.util.BlockCastStruct;
import application.bootstrap.worldpipeline.grid.GridInstance;
import application.bootstrap.worldpipeline.tree.TreeCastStruct;
import application.bootstrap.worldpipeline.treemanager.TreeManager;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.SystemPackage;
import engine.util.mathematics.vectors.Vector3;

public class SunWarmthSystem extends SystemPackage {

    /*
     * Answers how much sun reaches a point and how much that sun warms what stands there, so shade is cooler for
     * everything alike: a body, a block of snow, anything else that asks. Sunlight grows with the sun's height,
     * dims under cloud and is cut off by any block, wood or leaves between the point and the sun. A full sun warms
     * by a set number of degrees at the distance the home planet keeps from its star, and by the square of the
     * distance more or less nearer in or further out.
     */

    // Internal
    private RaycastManager raycastManager;
    private TreeManager treeManager;

    // Scratch
    private BlockCastStruct blockCastStruct;
    private TreeCastStruct treeCastStruct;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.blockCastStruct = new BlockCastStruct();
        this.treeCastStruct = new TreeCastStruct();
    }

    @Override
    protected void get() {

        // Internal
        this.raycastManager = get(RaycastManager.class);
        this.treeManager = get(TreeManager.class);
    }

    // Warmth \\

    public float resolveOpenWarmth(GridInstance gridInstance) {

        float clear = 1f - gridInstance.getWeatherInstance().getBlendedCloudCoverage()
                * LightingSetting.SUN_WARMTH_CLOUD_SHARE;

        return Math.max(0f, gridInstance.getClockInstance().getSunDirection().y)
                * clear * gridInstance.getWorldHandle().getOrbit().getSunlight() * LightingSetting.SUN_WARMTH_DEGREES;
    }

    public float resolveWarmth(GridInstance gridInstance, long chunkCoordinate, Vector3 origin) {

        float openWarmth = resolveOpenWarmth(gridInstance);

        if (openWarmth <= 0f || isShaded(gridInstance, chunkCoordinate, origin))
            return 0f;

        return openWarmth;
    }

    public float resolveMeanWarmth(WorldHandle worldHandle) {
        return worldHandle.getOrbit().getSunlight() * LightingSetting.SUN_WARMTH_DEGREES
                * LightingSetting.SUN_WARMTH_DAY_SHARE;
    }

    // Shade \\

    private boolean isShaded(GridInstance gridInstance, long chunkCoordinate, Vector3 origin) {

        Vector3 sunDirection = gridInstance.getClockInstance().getSunDirection();

        raycastManager.castSolidBlock(
                chunkCoordinate, origin, sunDirection, LightingSetting.SUN_WARMTH_CAST_BLOCKS, blockCastStruct);

        if (blockCastStruct.isHit())
            return true;

        treeManager.castTree(
                gridInstance.getWorldHandle(),
                chunkCoordinate,
                origin,
                sunDirection,
                LightingSetting.SUN_WARMTH_CAST_BLOCKS,
                treeCastStruct);

        return treeCastStruct.isHit();
    }
}
