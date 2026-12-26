package application.bootstrap.worldpipeline.particlemanager;

import application.bootstrap.worldpipeline.particle.PuffRingStruct;
import application.bootstrap.worldpipeline.particle.PuffStyleStruct;
import application.bootstrap.worldpipeline.util.ParticleUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.ManagerPackage;

public class PuffManager extends ManagerPackage {

    /*
     * The one way small flakes are thrown up in the world: snow underfoot, sparks off an anvil, sawdust, smoke and
     * steam. puff() writes one down with how its flakes look and fly, and every window near enough draws it through
     * PuffSystem.
     */

    // Puffs
    private PuffRingStruct puffRingStruct;

    // Internal \\

    @Override
    protected void create() {

        // Puffs
        this.puffRingStruct = new PuffRingStruct();
    }

    // Puffs \\

    public void puff(
            WorldHandle worldHandle,
            PuffStyleStruct puffStyleStruct,
            long chunkCoordinate,
            float x,
            float y,
            float z,
            int flakeCount,
            float speed) {
        puffRingStruct.add(
                worldHandle,
                puffStyleStruct,
                ParticleUtility.resolveOriginX(chunkCoordinate) + x,
                y,
                ParticleUtility.resolveOriginZ(chunkCoordinate) + z,
                flakeCount,
                speed);
    }

    // Accessible \\

    PuffRingStruct getPuffs() {
        return puffRingStruct;
    }
}
