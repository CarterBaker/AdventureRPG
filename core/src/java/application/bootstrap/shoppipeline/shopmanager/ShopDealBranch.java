package application.bootstrap.shoppipeline.shopmanager;

import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.dialoguepipeline.dialogue.DialogueMatter;
import application.bootstrap.dialoguepipeline.dialogue.DialogueMatterStruct;
import application.bootstrap.dialoguepipeline.dialogue.DialogueValue;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.itempipeline.item.ItemInstance;
import application.bootstrap.lawpipeline.lawmanager.LawManager;
import application.bootstrap.progressionpipeline.ProgressionSetting;
import application.bootstrap.progressionpipeline.deedmanager.DeedManager;
import application.bootstrap.progressionpipeline.progressionmanager.ProgressionManager;
import application.bootstrap.rankpipeline.holdingmanager.HoldingManager;
import application.bootstrap.savepipeline.savemanager.SaveManager;
import application.bootstrap.shoppipeline.ShopSetting;
import application.bootstrap.shoppipeline.shop.ShopGoodStruct;
import application.bootstrap.shoppipeline.shop.ShopInstance;
import application.bootstrap.worldpipeline.util.BiomeFieldUtility;
import application.bootstrap.worldpipeline.worlditem.WorldItemInstance;
import application.bootstrap.worldpipeline.worlditemmanager.WorldItemPlacementSystem;
import engine.root.BranchPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class ShopDealBranch extends BranchPackage {

    /*
     * The deals made in a shop, for ShopManager. A customer's bill is every good of the shop it carries, priced as it
     * stands, less when the shop is its own, and a good is its own once the bill is paid; one bought off the keeper's
     * list is paid for on the spot. A thing of the customer's own set down in the shop is offered for sale: the keeper
     * looks it over and names what it gives, never more than its till holds, and once that is taken the thing is the
     * shop's and stands for sale where it lies. Either price may be haggled: the keeper has a limit drawn for the
     * customer and the day, further off the better the customer's diplomacy and the more the keeper likes it, and comes
     * part of the way to it each time — or all the way to a price the customer names, when that lies within the limit.
     * Every deal is a deed, and selling a thing of one's own making one of its own.
     */

    // Internal
    private ClockManager clockManager;
    private SaveManager saveManager;
    private DeedManager deedManager;
    private ProgressionManager progressionManager;
    private WorldItemPlacementSystem worldItemPlacementSystem;
    private LawManager lawManager;
    private HoldingManager holdingManager;
    private ShopStockBranch shopStockBranch;
    private ShopDisplayBranch shopDisplayBranch;
    private ShopPriceBranch shopPriceBranch;
    private ShopPurseBranch shopPurseBranch;

    // Scratch
    private ObjectArrayList<ItemInstance> itemScratch;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.itemScratch = new ObjectArrayList<>();
    }

    @Override
    protected void get() {

        // Internal
        this.clockManager = get(ClockManager.class);
        this.saveManager = get(SaveManager.class);
        this.deedManager = get(DeedManager.class);
        this.progressionManager = get(ProgressionManager.class);
        this.worldItemPlacementSystem = get(WorldItemPlacementSystem.class);
        this.lawManager = get(LawManager.class);
        this.holdingManager = get(HoldingManager.class);
        this.shopStockBranch = get(ShopStockBranch.class);
        this.shopDisplayBranch = get(ShopDisplayBranch.class);
        this.shopPriceBranch = get(ShopPriceBranch.class);
        this.shopPurseBranch = get(ShopPurseBranch.class);
    }

    // Brief \\

    void brief(
            ShopInstance shopInstance,
            EntityInstance customerEntityInstance,
            CharSequence heard,
            DialogueMatterStruct dialogueMatterStruct) {

        dialogueMatterStruct.add(shopStockBranch.isOpen(shopInstance) ? DialogueMatter.TRADE : DialogueMatter.CLOSED);

        int named = shopPurseBranch.readMoney(heard);
        int bill = resolveBill(shopInstance, customerEntityInstance);

        if (bill > 0) {

            dialogueMatterStruct.add(DialogueMatter.BILL);
            shopPurseBranch.appendMoney(bill, dialogueMatterStruct.beginWords(DialogueValue.BILL));

            if (shopPurseBranch.count(customerEntityInstance) < bill)
                dialogueMatterStruct.add(DialogueMatter.SHORT);
        }

        if (shopInstance.getOffered() != null && shopInstance.getSeller() == customerEntityInstance)
            briefOffer(shopInstance, customerEntityInstance, named, dialogueMatterStruct);
        else if (bill > 0)
            briefCounter(resolveBillCounter(shopInstance, customerEntityInstance, named), bill, dialogueMatterStruct);
    }

    private void briefOffer(
            ShopInstance shopInstance,
            EntityInstance customerEntityInstance,
            int named,
            DialogueMatterStruct dialogueMatterStruct) {

        if (!shopInstance.isLooked())
            appraise(shopInstance);

        dialogueMatterStruct.beginWords(DialogueValue.WARE).append(
                shopInstance.getOffered().getItemDefinitionHandle().getDisplayName());

        if (shopInstance.getOffer() == 0) {
            dialogueMatterStruct.add(isKnownStolen(shopInstance, worldItemPlacementSystem.resolveItemInstance(
                    shopInstance.getOffered())) ? DialogueMatter.STOLEN : DialogueMatter.UNWANTED);
            return;
        }

        dialogueMatterStruct.add(DialogueMatter.OFFER);
        shopPurseBranch.appendMoney(shopInstance.getOffer(), dialogueMatterStruct.beginWords(DialogueValue.OFFER));
        briefCounter(resolveOfferCounter(shopInstance, named), shopInstance.getOffer(), dialogueMatterStruct);
    }

    private void briefCounter(int counter, int price, DialogueMatterStruct dialogueMatterStruct) {

        if (counter == price)
            return;

        dialogueMatterStruct.add(DialogueMatter.YIELDS);
        shopPurseBranch.appendMoney(counter, dialogueMatterStruct.beginWords(DialogueValue.COUNTER));
    }

    // Bill \\

    int resolvePrice(ShopInstance shopInstance, ItemInstance itemInstance, EntityInstance customerEntityInstance) {

        float share = holdingManager.isOwner(shopInstance, customerEntityInstance)
                ? ShopSetting.SHOP_OWNER_PRICE_SHARE : 1f;

        return Math.max(ShopSetting.SHOP_PRICE_MIN, (int) Math.ceil(
                share * shopPriceBranch.resolvePrice(shopInstance, itemInstance, customerEntityInstance)));
    }

    int resolveBill(ShopInstance shopInstance, EntityInstance customerEntityInstance) {

        int bill = 0;

        shopPurseBranch.collectOwned(customerEntityInstance, shopInstance.getIdentity(), itemScratch);

        for (int i = 0; i < itemScratch.size(); i++)
            bill += resolvePrice(shopInstance, itemScratch.get(i), customerEntityInstance);

        if (bill != shopInstance.getBillBase())
            shopInstance.setBill(bill, bill);

        return shopInstance.getBillPrice();
    }

    boolean pay(ShopInstance shopInstance, EntityInstance customerEntityInstance) {

        int bill = resolveBill(shopInstance, customerEntityInstance);

        if (bill == 0 || shopPurseBranch.count(customerEntityInstance) < bill)
            return false;

        int bought = itemScratch.size();

        shopPurseBranch.settleOwned(customerEntityInstance, shopInstance.getIdentity());
        shopPurseBranch.pay(customerEntityInstance, bill);
        shopStockBranch.changeTill(shopInstance, bill);
        shopInstance.setBill(0, 0);
        progressionManager.perform(customerEntityInstance, deedManager.getItemBoughtDeedID(), bought);

        return true;
    }

    boolean buy(ShopInstance shopInstance, ShopGoodStruct shopGoodStruct, EntityInstance customerEntityInstance) {

        if (shopGoodStruct.isSold())
            return false;

        ItemInstance itemInstance = shopGoodStruct.getItemInstance();
        int price = resolvePrice(shopInstance, itemInstance, customerEntityInstance);

        if (shopPurseBranch.count(customerEntityInstance) < price)
            return false;

        shopDisplayBranch.putAwayGood(shopGoodStruct);
        shopStockBranch.take(shopInstance, shopGoodStruct);
        itemInstance.setOwnerIdentity(ProgressionSetting.IDENTITY_NONE);
        shopPurseBranch.pay(customerEntityInstance, price);
        shopPurseBranch.hand(customerEntityInstance, itemInstance);
        shopStockBranch.changeTill(shopInstance, price);
        progressionManager.perform(customerEntityInstance, deedManager.getItemBoughtDeedID(), 1f);

        return true;
    }

    // Offer \\

    void appraise(ShopInstance shopInstance) {

        ItemInstance itemInstance = worldItemPlacementSystem.resolveItemInstance(shopInstance.getOffered());
        EntityInstance sellerEntityInstance = shopInstance.getSeller();
        int till = shopStockBranch.getTill(shopInstance);
        boolean wanted = shopInstance.getShopHandle().buys(itemInstance.getItemDefinitionHandle().getItemCategoryID())
                && !itemInstance.getItemDefinitionHandle().isCoin() && !isKnownStolen(shopInstance, itemInstance);
        float offer = wanted ? shopPriceBranch.resolveOffer(shopInstance, itemInstance, sellerEntityInstance) : 0f;

        shopInstance.appraise(
                Math.min(till, (int) offer),
                Math.min(till, (int) (offer * (1f + resolveRoom(shopInstance, sellerEntityInstance)))),
                ShopSetting.SHOP_WAIT_SECONDS);
    }

    private boolean isKnownStolen(ShopInstance shopInstance, ItemInstance itemInstance) {
        return itemInstance.getOwnerIdentity() == shopInstance.getIdentity()
                || (!shopInstance.getShopHandle().isDiscreet()
                        && lawManager.isMissed(itemInstance, shopInstance.getKeeper()));
    }

    boolean accept(ShopInstance shopInstance, EntityInstance sellerEntityInstance) {

        WorldItemInstance worldItemInstance = shopInstance.getOffered();

        if (worldItemInstance == null || shopInstance.getOffer() == 0)
            return false;

        int offer = shopInstance.getOffer();
        ItemInstance itemInstance = worldItemPlacementSystem.resolveItemInstance(worldItemInstance);
        short soldDeedID = resolveSoldDeed(itemInstance);

        itemInstance.setCrafted(false);
        itemInstance.setOwnerIdentity(shopInstance.getIdentity());
        saveManager.recordItemOpened(worldItemInstance);
        shopInstance.dropOffered(worldItemInstance);
        shopPurseBranch.give(sellerEntityInstance, offer);
        shopStockBranch.changeTill(shopInstance, -offer);
        progressionManager.perform(sellerEntityInstance, soldDeedID, 1f);

        return true;
    }

    private short resolveSoldDeed(ItemInstance itemInstance) {

        if (itemInstance.isStolen())
            return deedManager.getContrabandSoldDeedID();

        return itemInstance.isCrafted() ? deedManager.getCraftedItemSoldDeedID() : deedManager.getItemSoldDeedID();
    }

    // Haggle \\

    void haggle(ShopInstance shopInstance, EntityInstance customerEntityInstance, CharSequence heard) {

        int named = shopPurseBranch.readMoney(heard);

        if (shopInstance.getOffered() != null && shopInstance.getSeller() == customerEntityInstance)
            shopInstance.setOffer(resolveOfferCounter(shopInstance, named));
        else
            shopInstance.setBill(shopInstance.getBillBase(),
                    resolveBillCounter(shopInstance, customerEntityInstance, named));

        progressionManager.perform(customerEntityInstance, deedManager.getHaggledDeedID(), 1f);
    }

    private int resolveOfferCounter(ShopInstance shopInstance, int named) {

        int offer = shopInstance.getOffer();
        int limit = shopInstance.getOfferLimit();

        if (named != ShopSetting.SHOP_NUMBER_NONE && named <= limit)
            return Math.max(named, offer);

        return offer + (int) Math.ceil((limit - offer) * ShopSetting.SHOP_HAGGLE_STEP);
    }

    private int resolveBillCounter(ShopInstance shopInstance, EntityInstance customerEntityInstance, int named) {

        int bill = shopInstance.getBillPrice();
        int limit = Math.min(bill, (int) Math.ceil(
                shopInstance.getBillBase() * (1f - resolveRoom(shopInstance, customerEntityInstance))));

        if (named >= limit)
            return Math.min(named, bill);

        return bill - (int) Math.ceil((bill - limit) * ShopSetting.SHOP_HAGGLE_STEP);
    }

    private float resolveRoom(ShopInstance shopInstance, EntityInstance customerEntityInstance) {

        long day = (long) Math.floor(clockManager.getCalendarDay());
        long identity = customerEntityInstance.getConductHandle().getIdentity();

        return ShopSetting.SHOP_HAGGLE_MIN
                + BiomeFieldUtility.hash01(BiomeFieldUtility.hashCell(
                        shopInstance.getIdentity() ^ identity ^ ShopSetting.SHOP_HAGGLE_SALT, (int) day, 0))
                        * ShopSetting.SHOP_HAGGLE_SPAN
                + shopPriceBranch.resolveHaggleSkill(customerEntityInstance) * ShopSetting.SHOP_HAGGLE_TRADE_SHARE;
    }
}
