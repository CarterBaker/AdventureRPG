package application.bootstrap.physicspipeline.ragdollmanager;

import application.bootstrap.physicspipeline.ragdoll.RagdollStruct;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.ManagerPackage;
import engine.util.mathematics.vectors.Vector3;

public class RagdollManager extends ManagerPackage {

    /*
     * Owns how the dead fall and lie. step() moves one body by one fixed step, cast() finds the part of it a ray meets
     * first, whose distance getCastDistance() then gives, and isSupported() says whether the ground a sleeping body
     * lies on is still there. A body is always given in the frame of the chunk it lies in.
     */

    // Branches
    private RagdollStepBranch ragdollStepBranch;
    private RagdollCastBranch ragdollCastBranch;

    // Internal \\

    @Override
    protected void create() {

        this.ragdollStepBranch = create(RagdollStepBranch.class);
        this.ragdollCastBranch = create(RagdollCastBranch.class);
    }

    // Accessible \\

    public void step(
            RagdollStruct ragdollStruct,
            WorldHandle worldHandle,
            long chunkCoordinate,
            float deltaTime) {
        ragdollStepBranch.step(ragdollStruct, worldHandle, chunkCoordinate, deltaTime);
    }

    public boolean isSupported(RagdollStruct ragdollStruct, WorldHandle worldHandle, long chunkCoordinate) {
        return ragdollStepBranch.isSupported(ragdollStruct, worldHandle, chunkCoordinate);
    }

    public int cast(RagdollStruct ragdollStruct, Vector3 origin, Vector3 direction, float reach, float margin) {
        return ragdollCastBranch.cast(ragdollStruct, origin, direction, reach, margin);
    }

    public float getCastDistance() {
        return ragdollCastBranch.getDistance();
    }
}
