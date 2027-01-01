package application.bootstrap.shoppipeline.shopmanager;

import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.itempipeline.container.ContainerSlotStruct;
import application.bootstrap.itempipeline.item.ItemInstance;
import application.bootstrap.itempipeline.itemcategorymanager.ItemCategoryManager;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import application.bootstrap.kingdompipeline.kingdom.ProvinceLifeStruct;
import application.bootstrap.kingdompipeline.kingdommanager.KingdomManager;
import application.bootstrap.progressionpipeline.ProgressionSetting;
import application.bootstrap.progressionpipeline.progressionmanager.ProgressionManager;
import application.bootstrap.progressionpipeline.tiermanager.TierManager;
import application.bootstrap.progressionpipeline.trademanager.TradeManager;
import application.bootstrap.shoppipeline.ShopSetting;
import application.bootstrap.shoppipeline.shop.ShopInstance;
import application.bootstrap.worldpipeline.util.BiomeFieldUtility;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.curves.CurveUtility;
import engine.util.registry.RegistryUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class ShopPriceBranch extends BranchPackage {

    /*
     * What things are worth, for ShopManager. An item's worth is its definition's value for every one in its stack,
     * gear worth more by its tier and level and less as it wears, and a container worth what it holds besides. A shop
     * asks its mark-up over that and gives its share of it, both moved by how short its settlement is of that kind of
     * thing just now — a need that drifts smoothly from season to season, drawn for each settlement and category — by
     * what people there live by, which makes some things cheap and others dear, and by what its keeper thinks of the
     * customer and how practiced the customer is in commerce. Taxes, and hard times in the province, put prices up and
     * offers down. A price rounds up and is never nothing; an offer rounds down.
     */

    // Internal
    private ClockManager clockManager;
    private KingdomManager kingdomManager;
    private ItemCategoryManager itemCategoryManager;
    private TierManager tierManager;
    private TradeManager tradeManager;
    private ProgressionManager progressionManager;

    // Trades
    private short commerceTradeID;
    private short haggleTradeID;

    // Internal \\

    @Override
    protected void get() {

        // Internal
        this.clockManager = get(ClockManager.class);
        this.kingdomManager = get(KingdomManager.class);
        this.itemCategoryManager = get(ItemCategoryManager.class);
        this.tierManager = get(TierManager.class);
        this.tradeManager = get(TradeManager.class);
        this.progressionManager = get(ProgressionManager.class);
    }

    @Override
    protected void awake() {

        // Trades
        this.commerceTradeID = tradeManager.getTradeIDFromTradeName(ShopSetting.SHOP_TRADE);
        this.haggleTradeID = tradeManager.getTradeIDFromTradeName(ShopSetting.SHOP_HAGGLE_TRADE);
    }

    // Worth \\

    float resolveWorth(ItemInstance itemInstance) {

        ItemDefinitionHandle itemDefinitionHandle = itemInstance.getItemDefinitionHandle();
        float worth = itemDefinitionHandle.getValue() * itemInstance.getStackCount();

        if (itemInstance.getTierID() != ProgressionSetting.TIER_NONE)
            worth *= tierManager.getTierHandleFromTierID(itemInstance.getTierID()).getMultiplier();

        if (itemDefinitionHandle.isGear())
            worth *= (1f + (itemInstance.getLevel() - ProgressionSetting.LEVEL_START) * ShopSetting.SHOP_LEVEL_WORTH)
                    * (ShopSetting.SHOP_WORN_WORTH + (1f - ShopSetting.SHOP_WORN_WORTH) * itemInstance.getCondition()
                    / ProgressionSetting.CONDITION_NEW);

        if (!itemInstance.hasContainer())
            return worth;

        ObjectArrayList<ContainerSlotStruct> slots = itemInstance.getContainerInstance().getSlots();

        for (int i = 0; i < slots.size(); i++)
            worth += resolveWorth(slots.get(i).getItemInstance());

        return worth;
    }

    // Price \\

    float resolvePrice(ShopInstance shopInstance, ItemInstance itemInstance, EntityInstance customerEntityInstance) {
        return resolveWorth(itemInstance) * shopInstance.getShopHandle().getMarkUp()
                * resolveNeed(shopInstance, itemInstance.getItemDefinitionHandle())
                * resolveLivingScale(shopInstance, itemInstance, 1f)
                * (1f - resolveFavor(shopInstance, customerEntityInstance));
    }

    float resolveOffer(ShopInstance shopInstance, ItemInstance itemInstance, EntityInstance customerEntityInstance) {
        return resolveWorth(itemInstance) * shopInstance.getShopHandle().getBuyShare()
                * resolveNeed(shopInstance, itemInstance.getItemDefinitionHandle())
                * resolveLivingScale(shopInstance, itemInstance, -1f)
                * (1f + resolveFavor(shopInstance, customerEntityInstance));
    }

    private float resolveLivingScale(ShopInstance shopInstance, ItemInstance itemInstance, float side) {

        ProvinceLifeStruct provinceLifeStruct = kingdomManager.findLife(
                shopInstance.getWorldHandle(), shopInstance.getProvinceID());

        return provinceLifeStruct.getEconomy().resolvePriceScale(
                itemInstance.getItemDefinitionHandle().getItemCategoryID())
                * (1f + side * provinceLifeStruct.getTax())
                * (1f + side * (ShopSetting.SHOP_PROSPERITY_MEAN - provinceLifeStruct.getProsperity())
                        * ShopSetting.SHOP_PROSPERITY_PRICE_SHARE);
    }

    private float resolveFavor(ShopInstance shopInstance, EntityInstance customerEntityInstance) {

        EntityInstance keeperEntityInstance = shopInstance.getKeeper();
        float regard = keeperEntityInstance != null
                ? progressionManager.getOpinion(keeperEntityInstance, customerEntityInstance)
                        / ProgressionSetting.AFFINITY_MAX
                : 0f;

        return regard * ShopSetting.SHOP_REGARD_SHARE
                + resolveSkill(customerEntityInstance, commerceTradeID) * ShopSetting.SHOP_TRADE_SHARE;
    }

    float resolveHaggleSkill(EntityInstance entityInstance) {
        return resolveSkill(entityInstance, haggleTradeID);
    }

    private float resolveSkill(EntityInstance entityInstance, short tradeID) {
        return entityInstance.getProficiencyHandle().getTrade(tradeID).getValue()
                / tradeManager.getTradeHandleFromTradeID(tradeID).getMax();
    }

    // Need \\

    private float resolveNeed(ShopInstance shopInstance, ItemDefinitionHandle itemDefinitionHandle) {

        double season = clockManager.getCalendarDay() / ShopSetting.SHOP_NEED_DAYS;
        long span = (long) Math.floor(season);
        float smooth = CurveUtility.smoothstep((float) (season - span));
        float before = drawNeed(shopInstance.getSettlement(), itemDefinitionHandle.getItemCategoryID(), span);
        float after = drawNeed(shopInstance.getSettlement(), itemDefinitionHandle.getItemCategoryID(), span + 1);

        return 1f + (before + (after - before) * smooth) * ShopSetting.SHOP_NEED_SPREAD;
    }

    private float drawNeed(long settlement, short itemCategoryID, long span) {
        return BiomeFieldUtility.hash01(BiomeFieldUtility.hashCell(
                settlement ^ ShopSetting.SHOP_NEED_SALT,
                RegistryUtility.toNameSeed(itemCategoryManager.getItemCategoryHandleFromItemCategoryID(itemCategoryID)
                        .getItemCategoryName()),
                (int) span)) * EngineSetting.SIGNED_UNIT_SPAN - 1f;
    }
}
