package application.bootstrap.entitypipeline.npcmanager;

import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.entitymanager.EntityRenderSystem;
import application.bootstrap.entitypipeline.npc.NpcTableStruct;
import application.bootstrap.renderpipeline.fbo.FBOInstance;
import application.bootstrap.worldpipeline.util.WorldWrapUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.kernel.windowpipeline.window.WindowInstance;
import engine.root.SystemPackage;
import engine.util.mathematics.extras.Coordinate2Long;

public class NpcRenderSystem extends SystemPackage {

    /*
     * Draws every NPC near a viewer into a window's world target. Each
     * resident within NPC_RENDER_CHUNK_RADIUS chunks of the viewer's chunk,
     * measured across the world's wrap, is handed to
     * EntityRenderSystem.pushCharacter() and placed relative to that chunk,
     * so NPCs are drawn exactly as the player is. Held residents are not
     * drawn, nor is one whose day has not stood it in the world yet.
     */

    // Internal
    private NpcManager npcManager;
    private EntityRenderSystem entityRenderSystem;

    // Internal \\

    @Override
    protected void get() {

        this.npcManager = get(NpcManager.class);
        this.entityRenderSystem = get(EntityRenderSystem.class);
    }

    // Render \\

    public void pushResidents(
            WorldHandle worldHandle,
            long viewerChunkCoordinate,
            FBOInstance fboInstance,
            WindowInstance windowInstance) {

        if (npcManager.isHeld())
            return;

        NpcTableStruct npcTableStruct = npcManager.getResidents();

        for (int i = 0; i < npcTableStruct.getCount(); i++) {

            EntityInstance entityInstance = npcTableStruct.getEntityInstance(npcTableStruct.get(i));

            if (!npcTableStruct.isPlaced(npcTableStruct.get(i)) || entityInstance.getWorldHandle() != worldHandle
                    || !isWithinReach(entityInstance, viewerChunkCoordinate))
                continue;

            entityRenderSystem.pushCharacter(entityInstance, false, viewerChunkCoordinate, fboInstance, windowInstance);
        }
    }

    private boolean isWithinReach(EntityInstance entityInstance, long viewerChunkCoordinate) {

        long delta = WorldWrapUtility.unwrapToGridCoordinate(
                entityInstance.getWorldHandle(),
                viewerChunkCoordinate,
                entityInstance.getWorldPositionStruct().getChunkCoordinate());

        return Math.abs(Coordinate2Long.unpackX(delta)) <= EntitySetting.NPC_RENDER_CHUNK_RADIUS
                && Math.abs(Coordinate2Long.unpackY(delta)) <= EntitySetting.NPC_RENDER_CHUNK_RADIUS;
    }
}
