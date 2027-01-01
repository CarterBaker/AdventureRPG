package application.bootstrap.entitypipeline.npcmanager;

import application.bootstrap.dialoguepipeline.dialogue.DialogueAction;
import application.bootstrap.dialoguepipeline.dialogue.DialogueMatterStruct;
import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.npc.NpcTableStruct;
import application.bootstrap.entitypipeline.playermanager.PlayerManager;
import application.bootstrap.itempipeline.item.ItemInstance;
import application.bootstrap.rankpipeline.holding.LandVerdict;
import application.bootstrap.rankpipeline.holdingmanager.HoldingManager;
import application.bootstrap.shoppipeline.shop.ShopInstance;
import application.bootstrap.shoppipeline.shopmanager.ShopManager;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.settlementmanager.SettlementManager;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.BranchPackage;
import engine.root.EngineSetting;

class NpcHoldingBranch extends BranchPackage {

    /*
     * What players own in the hands of the people who keep it, for NpcManager. brief() writes into a talk with a player
     * whether a keeper would sell its shop, or has its takings waiting when the shop is the player's already, and
     * whether a ruler keeps rent of the player's land; settle() sells the shop or hands the takings over. survey() says
     * whether a player may take the square of ground about where it stands, asked again only as it moves to another
     * block, and claim() takes it with a deed, which is used up.
     */

    // Internal
    private NpcTableStruct npcTableStruct;
    private PlayerManager playerManager;
    private HoldingManager holdingManager;
    private ShopManager shopManager;
    private SettlementManager settlementManager;
    private NpcKeeperBranch npcKeeperBranch;
    private NpcFrameBranch npcFrameBranch;
    private NpcSeatBranch npcSeatBranch;

    // Survey
    private LandVerdict surveyedLandVerdict;
    private WorldHandle surveyedWorldHandle;
    private double surveyedX;
    private double surveyedZ;
    private int surveyedBlocks;

    // Internal \\

    @Override
    protected void get() {

        // Internal
        this.npcTableStruct = get(NpcManager.class).getResidents();
        this.playerManager = get(PlayerManager.class);
        this.holdingManager = get(HoldingManager.class);
        this.shopManager = get(ShopManager.class);
        this.settlementManager = get(SettlementManager.class);
        this.npcKeeperBranch = get(NpcKeeperBranch.class);
        this.npcFrameBranch = get(NpcFrameBranch.class);
        this.npcSeatBranch = get(NpcSeatBranch.class);
    }

    // Talk \\

    void brief(int resident, EntityInstance entityInstance, DialogueMatterStruct dialogueMatterStruct) {

        if (!playerManager.isPlayer(entityInstance) || npcTableStruct.isYoung(resident))
            return;

        ShopInstance shopInstance = npcKeeperBranch.findShop(resident);

        if (npcTableStruct.getNpcHandle(resident).isRuler())
            holdingManager.briefLand(entityInstance, npcSeatBranch.findOwn(resident), dialogueMatterStruct);
        else if (shopInstance != null)
            holdingManager.briefShop(
                    shopInstance, entityInstance, resolveRegard(resident, entityInstance), dialogueMatterStruct);
    }

    void settle(int resident, EntityInstance entityInstance, DialogueAction dialogueAction) {

        ShopInstance shopInstance = npcKeeperBranch.findShop(resident);

        if (npcTableStruct.getNpcHandle(resident).isRuler())
            holdingManager.handTakings(entityInstance, npcSeatBranch.findOwn(resident));
        else if (shopInstance != null && dialogueAction == DialogueAction.SELL_SHOP)
            holdingManager.buyShop(shopInstance, entityInstance, resolveRegard(resident, entityInstance));
        else if (shopInstance != null)
            holdingManager.handTakings(entityInstance, shopInstance.getIdentity());
    }

    private float resolveRegard(int resident, EntityInstance entityInstance) {
        return npcTableStruct.getEntityInstance(resident).getConductHandle().getAffinity(
                entityInstance.getConductHandle().getIdentity());
    }

    // Land \\

    LandVerdict survey(EntityInstance entityInstance, int claimBlocks) {

        npcFrameBranch.locate(entityInstance);

        double x = resolveMiddle(npcFrameBranch.getLocatedX());
        double z = resolveMiddle(npcFrameBranch.getLocatedZ());

        if (surveyedLandVerdict != null && entityInstance.getWorldHandle() == surveyedWorldHandle && x == surveyedX
                && z == surveyedZ && claimBlocks == surveyedBlocks)
            return surveyedLandVerdict;

        this.surveyedWorldHandle = entityInstance.getWorldHandle();
        this.surveyedX = x;
        this.surveyedZ = z;
        this.surveyedBlocks = claimBlocks;
        this.surveyedLandVerdict = resolveVerdict(entityInstance, x, z, claimBlocks * EngineSetting.HALF_DOUBLE);

        return surveyedLandVerdict;
    }

    private LandVerdict resolveVerdict(EntityInstance entityInstance, double x, double z, double reachBlocks) {

        WorldHandle worldHandle = entityInstance.getWorldHandle();

        if (holdingManager.isLandHeld(worldHandle, x, z, reachBlocks))
            return LandVerdict.HELD;

        if (settlementManager.isClaimed(worldHandle, x, z, reachBlocks + EntitySetting.NPC_LAND_CLEAR_BLOCKS))
            return LandVerdict.BUILT;

        return npcSeatBranch.find(entityInstance) ? LandVerdict.FREE : LandVerdict.UNRULED;
    }

    private static double resolveMiddle(double block) {
        return Math.floor(block) + WorldSetting.BLOCK_CENTER_OFFSET;
    }

    boolean claim(EntityInstance entityInstance, ItemInstance itemInstance) {

        int claimBlocks = itemInstance.getItemDefinitionHandle().getClaimBlocks();

        if (survey(entityInstance, claimBlocks) != LandVerdict.FREE || !npcSeatBranch.find(entityInstance))
            return false;

        shopManager.takeCarried(entityInstance, itemInstance);
        holdingManager.claimLand(
                entityInstance, npcSeatBranch.getSeatIdentity(), surveyedX, surveyedZ,
                claimBlocks * EngineSetting.HALF_DOUBLE, (int) itemInstance.getItemDefinitionHandle().getValue());
        this.surveyedLandVerdict = null;

        return true;
    }
}
