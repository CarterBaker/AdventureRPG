package application.bootstrap.entitypipeline.remainsmanager;

import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.entitypipeline.entitymanager.EntityRenderSystem;
import application.bootstrap.entitypipeline.remains.RemainsInstance;
import application.bootstrap.renderpipeline.fbo.FBOInstance;
import application.bootstrap.worldpipeline.util.WorldWrapUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.kernel.windowpipeline.window.WindowInstance;
import engine.root.SystemPackage;
import engine.util.mathematics.extras.Coordinate2Long;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class RemainsRenderSystem extends SystemPackage {

    /*
     * Draws the dead of the viewer's world that lie within reach of the chunk it stands in, each through
     * EntityRenderSystem.pushRemains(), so a body is drawn as the being it was.
     */

    // Internal
    private RemainsManager remainsManager;
    private EntityRenderSystem entityRenderSystem;

    // Internal \\

    @Override
    protected void get() {

        // Internal
        this.remainsManager = get(RemainsManager.class);
        this.entityRenderSystem = get(EntityRenderSystem.class);
    }

    // Render \\

    public void pushRemains(
            WorldHandle worldHandle,
            long viewerChunkCoordinate,
            FBOInstance fboInstance,
            WindowInstance windowInstance) {

        ObjectArrayList<RemainsInstance> remains = remainsManager.getRemains();

        for (int i = 0; i < remains.size(); i++) {

            RemainsInstance remainsInstance = remains.get(i);

            if (remainsInstance.getFigure().getWorldHandle() == worldHandle
                    && isWithinReach(remainsInstance, viewerChunkCoordinate))
                entityRenderSystem.pushRemains(remainsInstance, viewerChunkCoordinate, fboInstance, windowInstance);
        }
    }

    private boolean isWithinReach(RemainsInstance remainsInstance, long viewerChunkCoordinate) {

        long delta = WorldWrapUtility.unwrapToGridCoordinate(
                remainsInstance.getFigure().getWorldHandle(),
                viewerChunkCoordinate,
                remainsInstance.getChunkCoordinate());

        return Math.abs(Coordinate2Long.unpackX(delta)) <= EntitySetting.REMAINS_RENDER_CHUNK_RADIUS
                && Math.abs(Coordinate2Long.unpackY(delta)) <= EntitySetting.REMAINS_RENDER_CHUNK_RADIUS;
    }
}
