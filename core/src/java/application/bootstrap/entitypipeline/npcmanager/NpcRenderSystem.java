package application.bootstrap.entitypipeline.npcmanager;

import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.entitymanager.EntityRenderSystem;
import application.bootstrap.entitypipeline.npc.NpcTableStruct;
import application.bootstrap.renderpipeline.fbo.FBOInstance;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.kernel.windowpipeline.window.WindowInstance;
import engine.root.SystemPackage;

public class NpcRenderSystem extends SystemPackage {

    /*
     * Draws every NPC a viewer can see into a window's world target. Each resident NpcSightBranch passes for the
     * window's camera is handed to EntityRenderSystem.pushCharacter() and placed relative to the viewer's chunk, so
     * NPCs are drawn exactly as the player is, and marked as seen so that NpcManager goes on animating it. Held
     * residents are not drawn, nor is one whose day has not stood it in the world yet.
     */

    // Internal
    private NpcManager npcManager;
    private NpcSightBranch npcSightBranch;
    private EntityRenderSystem entityRenderSystem;

    // Internal \\

    @Override
    protected void get() {

        this.npcManager = get(NpcManager.class);
        this.npcSightBranch = get(NpcSightBranch.class);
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

        npcSightBranch.look(windowInstance.getActiveCamera());

        for (int i = 0; i < npcTableStruct.getCount(); i++) {

            int resident = npcTableStruct.get(i);
            EntityInstance entityInstance = npcTableStruct.getEntityInstance(resident);

            if (!npcTableStruct.isPlaced(resident) || entityInstance.getWorldHandle() != worldHandle
                    || !npcSightBranch.isSeen(resident, viewerChunkCoordinate))
                continue;

            npcTableStruct.see(resident);
            entityRenderSystem.pushCharacter(entityInstance, false, viewerChunkCoordinate, fboInstance, windowInstance);
        }
    }
}
