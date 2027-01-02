package application.bootstrap.menupipeline.menueventsmanager.menus.charactercreator;

import application.bootstrap.entitypipeline.entitymanager.EntityManager;
import application.bootstrap.entitypipeline.playermanager.PlayerManager;
import application.bootstrap.kingdompipeline.kingdom.KingdomStruct;
import application.bootstrap.kingdompipeline.kingdommanager.KingdomManager;
import application.bootstrap.menupipeline.MenuSetting;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.layout.LayoutPlanStruct;
import application.bootstrap.worldpipeline.settlementmanager.SettlementManager;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.kernel.windowpipeline.window.WindowInstance;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.extras.Coordinate2Long;

public class CreatorOriginBranch extends BranchPackage {

    /*
     * Fills the row that says where the character comes from: one of the kingdoms that stand on the
     * day of creation, to begin with any of them where the sun is up. Choosing only notes it in the session, so the preview stays where it
     * is; arrive() takes the created character to the seat of the kingdom's capital. A world without kingdoms lists
     * none, and the character begins where it was rolled.
     */

    // Internal
    private MenuManager menuManager;
    private EntityManager entityManager;
    private KingdomManager kingdomManager;
    private SettlementManager settlementManager;
    private PlayerManager playerManager;
    private CharacterCreatorBranch characterCreatorBranch;

    // Internal \\

    @Override
    protected void get() {

        this.menuManager = get(MenuManager.class);
        this.entityManager = get(EntityManager.class);
        this.kingdomManager = get(KingdomManager.class);
        this.settlementManager = get(SettlementManager.class);
        this.playerManager = get(PlayerManager.class);
        this.characterCreatorBranch = get(CharacterCreatorBranch.class);
    }

    // Origins \\

    void collectOrigins(CreatorSessionInstance creatorSessionInstance) {

        kingdomManager.collectKingdoms(
                creatorSessionInstance.getPlayer().getWorldHandle(), creatorSessionInstance.getKingdoms());

        int kingdomCount = creatorSessionInstance.getKingdoms().size();

        for (int i = 0; i < MenuSetting.CREATOR_ORIGIN_DAYLIGHT_TRIES && kingdomCount > 0; i++) {

            creatorSessionInstance.setOrigin((int) (Math.random() * kingdomCount));

            if (isCapitalDaylit(creatorSessionInstance))
                return;
        }
    }

    private boolean isCapitalDaylit(CreatorSessionInstance creatorSessionInstance) {

        LayoutPlanStruct layoutPlanStruct = resolveCapital(creatorSessionInstance);

        return layoutPlanStruct != null && entityManager.isDaylit(
                creatorSessionInstance.getPlayer().getWorldHandle(),
                Coordinate2Long.pack(
                        (int) Math.floor(layoutPlanStruct.getReferenceX() / EngineSetting.CHUNK_SIZE),
                        (int) Math.floor(layoutPlanStruct.getReferenceZ() / EngineSetting.CHUNK_SIZE)));
    }

    private LayoutPlanStruct resolveCapital(CreatorSessionInstance creatorSessionInstance) {

        KingdomStruct kingdomStruct = creatorSessionInstance.getOriginKingdom();

        if (kingdomStruct == null)
            return null;

        WorldHandle worldHandle = creatorSessionInstance.getPlayer().getWorldHandle();
        long seatCell = settlementManager.getSeatCell(worldHandle, kingdomStruct.getCapitalProvinceID());

        return seatCell != WorldSetting.SETTLEMENT_CELL_NONE
                ? settlementManager.getTown(worldHandle, seatCell)
                : null;
    }

    void populateOrigin(CreatorSessionInstance creatorSessionInstance) {

        KingdomStruct kingdomStruct = creatorSessionInstance.getOriginKingdom();

        if (kingdomStruct == null)
            return;

        characterCreatorBranch.injectSectionHeader(creatorSessionInstance, MenuSetting.CREATOR_SECTION_ORIGIN);
        menuManager.inject(
                creatorSessionInstance.getCreatorMenu(), MenuSetting.ENTRY_CREATOR_OPTIONS,
                MenuSetting.MENU_CREATOR_ORIGIN_ROW,
                row -> row.findChildById(MenuSetting.ELEMENT_CREATOR_ROW_VALUE).setFontText(
                        kingdomStruct.getKingdomName()));
        characterCreatorBranch.injectDetail(creatorSessionInstance, MenuSetting.CREATOR_ORIGIN_DETAIL);
    }

    public void previousOrigin(WindowInstance windowInstance) {
        cycleOrigin(windowInstance, -1);
    }

    public void nextOrigin(WindowInstance windowInstance) {
        cycleOrigin(windowInstance, 1);
    }

    private void cycleOrigin(WindowInstance windowInstance, int step) {

        CreatorSessionInstance creatorSessionInstance = characterCreatorBranch.getSession(windowInstance);

        if (creatorSessionInstance == null || creatorSessionInstance.getKingdoms().isEmpty())
            return;

        creatorSessionInstance.cycleOrigin(step);
        characterCreatorBranch.refreshOptions(creatorSessionInstance);
    }

    // Arrive \\

    void arrive(CreatorSessionInstance creatorSessionInstance) {

        LayoutPlanStruct layoutPlanStruct = resolveCapital(creatorSessionInstance);

        if (layoutPlanStruct == null)
            return;

        playerManager.teleportPlayerToColumn(
                creatorSessionInstance.getWindow().getWindowID(),
                (long) Math.floor(layoutPlanStruct.getReferenceX()),
                (long) Math.floor(layoutPlanStruct.getReferenceZ()));
    }
}
