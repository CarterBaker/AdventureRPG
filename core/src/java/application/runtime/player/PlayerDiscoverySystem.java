package application.runtime.player;

import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.playermanager.PlayerManager;
import application.bootstrap.progressionpipeline.progressionmanager.ProgressionManager;
import application.bootstrap.worldpipeline.layout.LayoutVisitStruct;
import application.bootstrap.worldpipeline.settlementmanager.SettlementManager;
import application.runtime.RuntimeSetting;
import engine.root.SystemPackage;

public class PlayerDiscoverySystem extends SystemPackage {

    /*
     * Discovers what this window's player walks into. A few times a second
     * SettlementManager says which construct of which layout the player
     * stands in, and ProgressionManager records it, the construct and the
     * construct within its layout, as every discovery is recorded. What a
     * discovery unlocks is decided by the requirements that read it, never
     * here.
     */

    // Internal
    private PlayerManager playerManager;
    private SettlementManager settlementManager;
    private ProgressionManager progressionManager;

    // Visit
    private LayoutVisitStruct visit;
    private float checkSeconds;

    // Base \\

    @Override
    protected void create() {

        // Visit
        this.visit = new LayoutVisitStruct();
    }

    @Override
    protected void get() {
        this.playerManager = get(PlayerManager.class);
        this.settlementManager = get(SettlementManager.class);
        this.progressionManager = get(ProgressionManager.class);
    }

    // Update \\

    @Override
    protected void update() {

        checkSeconds -= internal.getDeltaTime();

        if (checkSeconds > 0f)
            return;

        checkSeconds = RuntimeSetting.DISCOVERY_CHECK_SECONDS;

        int windowID = context.getWindow().getWindowID();

        if (!playerManager.hasPlayerForWindow(windowID))
            return;

        EntityInstance player = playerManager.getPlayerForWindow(windowID);

        settlementManager.findVisit(player, visit);

        if (visit.isFound())
            progressionManager.discoverSite(player, visit.getLayoutHandle(), visit.getConstructHandle());
    }
}
