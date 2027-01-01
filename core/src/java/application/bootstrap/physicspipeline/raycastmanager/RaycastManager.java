package application.bootstrap.physicspipeline.raycastmanager;

import application.bootstrap.physicspipeline.util.BlockCastStruct;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.ManagerPackage;
import engine.util.mathematics.vectors.Vector3;

public class RaycastManager extends ManagerPackage {

    /*
     * Owns block raycasting. Screen-space mouse position is sourced directly
     * from InputSystem and WindowManager — no intermediate struct needed.
     * Click detection lives in ElementHitSystem.
     * BlockCastBranch handles all DDA world-space traversal. castSolidBlock()
     * passes through liquid, for anything that flies through water rather
     * than stopping on its surface. probeSolid() sends a small box instead of
     * a line, through BlockProbeBranch, and answers how far it goes before it
     * meets ground or a wall as they are drawn.
     */

    // Branches
    private BlockCastBranch blockCastBranch;
    private BlockProbeBranch blockProbeBranch;

    // Internal \\

    @Override
    protected void create() {

        // Branches
        this.blockCastBranch = create(BlockCastBranch.class);
        this.blockProbeBranch = create(BlockProbeBranch.class);
    }

    // Accessible \\

    public void castBlock(
            long chunkCoordinate,
            Vector3 rayOrigin,
            Vector3 direction,
            float maxDistance,
            BlockCastStruct blockCastStruct) {
        blockCastBranch.cast(chunkCoordinate, rayOrigin, direction, maxDistance, false, blockCastStruct);
    }

    public void castSolidBlock(
            long chunkCoordinate,
            Vector3 rayOrigin,
            Vector3 direction,
            float maxDistance,
            BlockCastStruct blockCastStruct) {
        blockCastBranch.cast(chunkCoordinate, rayOrigin, direction, maxDistance, true, blockCastStruct);
    }

    public float probeSolid(
            WorldHandle worldHandle,
            long chunkCoordinate,
            Vector3 origin,
            Vector3 direction,
            float radius,
            float maxDistance) {
        return blockProbeBranch.probe(worldHandle, chunkCoordinate, origin, direction, radius, maxDistance);
    }
}
