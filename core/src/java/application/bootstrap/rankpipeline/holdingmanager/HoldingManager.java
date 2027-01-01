package application.bootstrap.rankpipeline.holdingmanager;

import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.dialoguepipeline.dialogue.DialogueMatter;
import application.bootstrap.dialoguepipeline.dialogue.DialogueMatterStruct;
import application.bootstrap.dialoguepipeline.dialogue.DialogueValue;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.kingdompipeline.kingdom.ProvinceLifeStruct;
import application.bootstrap.kingdompipeline.kingdommanager.KingdomManager;
import application.bootstrap.progressionpipeline.deedmanager.DeedManager;
import application.bootstrap.progressionpipeline.progressionmanager.ProgressionManager;
import application.bootstrap.rankpipeline.RankSetting;
import application.bootstrap.rankpipeline.holding.HoldingRecordStruct;
import application.bootstrap.savepipeline.savemanager.SaveManager;
import application.bootstrap.shoppipeline.shop.ShopInstance;
import application.bootstrap.shoppipeline.shopmanager.ShopManager;
import application.bootstrap.worldpipeline.util.WorldWrapUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.ManagerPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class HoldingManager extends ManagerPackage {

    /*
     * What players own of the world: shops bought from whoever keeps them and land bought from whoever rules it, each
     * kept in the world's saves. A shop is sold by a keeper who thinks well enough of whoever asks, who goes on keeping
     * it for its new owner; land is taken with a deed on ground nobody has. Both bring in a share of what was paid for
     * them each day, more where people are well off and less whatever goes in taxes, kept by the keeper or the ruler
     * until the owner comes for it, and no more than some days' worth is ever put by. briefShop() and briefLand() write
     * how a player stands toward a keeper's shop or a ruler's land into a talk.
     */

    // Internal
    private SaveManager saveManager;
    private ClockManager clockManager;
    private ShopManager shopManager;
    private DeedManager deedManager;
    private ProgressionManager progressionManager;
    private KingdomManager kingdomManager;

    // Claimed
    private boolean claimed;

    // Internal \\

    @Override
    protected void get() {

        // Internal
        this.saveManager = get(SaveManager.class);
        this.clockManager = get(ClockManager.class);
        this.shopManager = get(ShopManager.class);
        this.deedManager = get(DeedManager.class);
        this.progressionManager = get(ProgressionManager.class);
        this.kingdomManager = get(KingdomManager.class);
    }

    // Shops \\

    public void briefShop(
            ShopInstance shopInstance,
            EntityInstance entityInstance,
            float regard,
            DialogueMatterStruct dialogueMatterStruct) {

        if (isOwner(shopInstance, entityInstance)) {
            briefTakings(entityInstance, shopInstance.getIdentity(), dialogueMatterStruct);
            return;
        }

        int price = shopInstance.getShopHandle().getPrice();

        if (!isForSale(shopInstance, regard))
            return;

        dialogueMatterStruct.add(DialogueMatter.FOR_SALE);
        shopManager.appendMoney(price, dialogueMatterStruct.beginWords(DialogueValue.ASKING));

        if (shopManager.countMoney(entityInstance) < price)
            dialogueMatterStruct.add(DialogueMatter.DEAR);
    }

    private boolean isForSale(ShopInstance shopInstance, float regard) {
        return shopInstance.isBuilding() && shopInstance.getShopHandle().getPrice() > 0
                && regard >= RankSetting.HOLDING_REGARD_MIN
                && !saveManager.isPlaceOwned(shopInstance.getWorldHandle(), shopInstance.getIdentity());
    }

    public void buyShop(ShopInstance shopInstance, EntityInstance entityInstance, float regard) {

        int price = shopInstance.getShopHandle().getPrice();

        if (!isForSale(shopInstance, regard) || shopManager.countMoney(entityInstance) < price)
            return;

        shopManager.payMoney(entityInstance, price);
        saveManager.addHolding(shopInstance.getWorldHandle(), new HoldingRecordStruct(
                entityInstance.getConductHandle().getIdentity(), shopInstance.getIdentity(), false,
                shopInstance.getSite().getAnchorX(), shopInstance.getSite().getAnchorZ(), 0.0, price,
                clockManager.getCalendarDay()));
        progressionManager.perform(entityInstance, deedManager.getShopBoughtDeedID(), 1f);
    }

    public boolean isOwner(ShopInstance shopInstance, EntityInstance entityInstance) {

        ObjectArrayList<HoldingRecordStruct> holdings = saveManager.getHoldings(shopInstance.getWorldHandle());

        for (int i = 0; i < holdings.size(); i++)
            if (!holdings.get(i).isLand() && isHolding(
                    holdings.get(i), entityInstance.getConductHandle().getIdentity(), shopInstance.getIdentity()))
                return true;

        return false;
    }

    // Land \\

    public void briefLand(
            EntityInstance entityInstance,
            long seatIdentity,
            DialogueMatterStruct dialogueMatterStruct) {

        ObjectArrayList<HoldingRecordStruct> holdings = saveManager.getHoldings(entityInstance.getWorldHandle());

        for (int i = 0; i < holdings.size(); i++)
            if (isHolding(holdings.get(i), entityInstance.getConductHandle().getIdentity(), seatIdentity)) {
                briefTakings(entityInstance, seatIdentity, dialogueMatterStruct);
                return;
            }
    }

    public boolean isLandHeld(WorldHandle worldHandle, double worldX, double worldZ, double reachBlocks) {

        ObjectArrayList<HoldingRecordStruct> holdings = saveManager.getHoldings(worldHandle);

        for (int i = 0; i < holdings.size(); i++) {

            HoldingRecordStruct holdingRecordStruct = holdings.get(i);
            double apart = reachBlocks + holdingRecordStruct.getReachBlocks();

            if (Math.abs(WorldWrapUtility.wrappedBlockDeltaX(worldHandle, holdingRecordStruct.getWorldX(), worldX))
                            < apart
                    && Math.abs(WorldWrapUtility.wrappedBlockDeltaZ(
                            worldHandle, holdingRecordStruct.getWorldZ(), worldZ)) < apart)
                return true;
        }

        return false;
    }

    public void claimLand(
            EntityInstance entityInstance,
            long seatIdentity,
            double worldX,
            double worldZ,
            double reachBlocks,
            int price) {

        saveManager.addHolding(entityInstance.getWorldHandle(), new HoldingRecordStruct(
                entityInstance.getConductHandle().getIdentity(), seatIdentity, true, worldX, worldZ, reachBlocks,
                price, clockManager.getCalendarDay()));
        progressionManager.perform(entityInstance, deedManager.getLandBoughtDeedID(), 1f);
        this.claimed = true;
    }

    public boolean takeClaimed() {

        boolean taken = claimed;

        this.claimed = false;

        return taken;
    }

    // Takings \\

    private void briefTakings(
            EntityInstance entityInstance,
            long placeIdentity,
            DialogueMatterStruct dialogueMatterStruct) {

        int takings = countTakings(entityInstance, placeIdentity);

        dialogueMatterStruct.add(DialogueMatter.OWNED);

        if (takings == 0)
            return;

        dialogueMatterStruct.add(DialogueMatter.TAKINGS);
        shopManager.appendMoney(takings, dialogueMatterStruct.beginWords(DialogueValue.TAKINGS));
    }

    private int countTakings(EntityInstance entityInstance, long placeIdentity) {

        ObjectArrayList<HoldingRecordStruct> holdings = saveManager.getHoldings(entityInstance.getWorldHandle());
        double day = clockManager.getCalendarDay();
        double takings = 0.0;

        for (int i = 0; i < holdings.size(); i++)
            if (isHolding(holdings.get(i), entityInstance.getConductHandle().getIdentity(), placeIdentity))
                takings += Math.clamp(
                        day - holdings.get(i).getCollectedDay(), 0.0, RankSetting.HOLDING_YIELD_DAYS_MAX)
                        * holdings.get(i).getPrice() * RankSetting.HOLDING_YIELD_SHARE
                        * resolvePlenty(entityInstance.getWorldHandle(), holdings.get(i));

        return (int) takings;
    }

    private double resolvePlenty(WorldHandle worldHandle, HoldingRecordStruct holdingRecordStruct) {

        ProvinceLifeStruct provinceLifeStruct = kingdomManager.findLife(worldHandle, kingdomManager.locateProvince(
                worldHandle, holdingRecordStruct.getWorldX(), holdingRecordStruct.getWorldZ()));

        return (RankSetting.HOLDING_PLENTY_BASE + provinceLifeStruct.getProsperity())
                * (1f - provinceLifeStruct.getTax());
    }

    public void handTakings(EntityInstance entityInstance, long placeIdentity) {

        int takings = countTakings(entityInstance, placeIdentity);

        if (takings == 0)
            return;

        ObjectArrayList<HoldingRecordStruct> holdings = saveManager.getHoldings(entityInstance.getWorldHandle());

        for (int i = 0; i < holdings.size(); i++)
            if (isHolding(holdings.get(i), entityInstance.getConductHandle().getIdentity(), placeIdentity))
                holdings.get(i).setCollectedDay(clockManager.getCalendarDay());

        shopManager.giveMoney(entityInstance, takings);
    }

    // Utility \\

    private static boolean isHolding(
            HoldingRecordStruct holdingRecordStruct,
            long ownerIdentity,
            long placeIdentity) {
        return holdingRecordStruct.getOwnerIdentity() == ownerIdentity
                && holdingRecordStruct.getPlaceIdentity() == placeIdentity;
    }
}
