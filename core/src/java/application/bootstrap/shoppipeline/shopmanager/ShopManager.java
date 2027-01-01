package application.bootstrap.shoppipeline.shopmanager;

import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.dialoguepipeline.dialogue.DialogueMatterStruct;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.itempipeline.item.ItemInstance;
import application.bootstrap.kingdompipeline.kingdommanager.KingdomManager;
import application.bootstrap.shoppipeline.shop.ShopGoodStruct;
import application.bootstrap.shoppipeline.shop.ShopHandle;
import application.bootstrap.shoppipeline.shop.ShopInstance;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.chunk.ChunkInstance;
import application.bootstrap.worldpipeline.settlementmanager.SettlementManager;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.worlditem.WorldItemInstance;
import application.bootstrap.worldpipeline.worlditemmanager.WorldItemPlacementSystem;
import application.bootstrap.worldpipeline.worldspawn.WorldSpawnStruct;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.registry.RegistryUtility;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class ShopManager extends ManagerPackage {

    /*
     * Owns every kind of shop and every shop in the world. open() brings a peddler's pack into it and stand() a
     * building's shop, setting its goods out on its shelves and changing them whenever their days are over and nobody
     * sees; close() lets one go with the place or the peddler it belongs to. Goods on the shelves are the shop's own
     * until paid for: takeGood() hears every item picked up in the world and strikes a shop's good from its stock, and
     * setDown() hears every item set down, which in an open shop puts it before the keeper. What stands between a
     * customer and a keeper goes into a talk through brief(), and the talk settles it through pay(), accept(), refuse()
     * and haggle(); buy() sells a good off the keeper's list. Everything is kept by identity, so a shop is the same one
     * to everybody on every visit. Shop IDs are assigned in registration order.
     */

    // Internal
    private SettlementManager settlementManager;
    private WorldItemPlacementSystem worldItemPlacementSystem;
    private ClockManager clockManager;
    private KingdomManager kingdomManager;

    // Branches
    private ShopStockBranch shopStockBranch;
    private ShopDisplayBranch shopDisplayBranch;
    private ShopPriceBranch shopPriceBranch;
    private ShopPurseBranch shopPurseBranch;
    private ShopDealBranch shopDealBranch;

    // Palette
    private Object2IntOpenHashMap<String> shopName2ShopID;
    private ObjectArrayList<ShopHandle> shopID2ShopHandle;

    // Shops
    private Long2ObjectOpenHashMap<ShopInstance> identity2Shop;
    private ObjectArrayList<ShopInstance> shops;

    // Internal \\

    @Override
    protected void create() {

        // Palette
        this.shopName2ShopID = RegistryUtility.createNameIndex();
        this.shopID2ShopHandle = RegistryUtility.createPalette();
        create(ShopLoader.class);

        // Branches
        this.shopStockBranch = create(ShopStockBranch.class);
        this.shopDisplayBranch = create(ShopDisplayBranch.class);
        this.shopPriceBranch = create(ShopPriceBranch.class);
        this.shopPurseBranch = create(ShopPurseBranch.class);
        this.shopDealBranch = create(ShopDealBranch.class);

        // Shops
        this.identity2Shop = new Long2ObjectOpenHashMap<>();
        this.shops = new ObjectArrayList<>();
    }

    @Override
    protected void get() {

        // Internal
        this.settlementManager = get(SettlementManager.class);
        this.worldItemPlacementSystem = get(WorldItemPlacementSystem.class);
        this.clockManager = get(ClockManager.class);
        this.kingdomManager = get(KingdomManager.class);
    }

    @Override
    protected void awake() {

        internalLoader.requestAll();
        shopPurseBranch.collectCoins();
    }

    // Management \\

    short registerShopName(String shopName) {
        return (short) RegistryUtility.registerID(
                shopName2ShopID, shopID2ShopHandle, shopName,
                EngineSetting.REGISTRY_SHORT_ID_COUNT);
    }

    void addShopHandle(ShopHandle shopHandle) {

        short shopID = shopHandle.getShopID();

        if (shopID2ShopHandle.get(shopID) != null)
            throwException("Duplicate shop name: '" + shopHandle.getShopName() + "' was registered more than once");

        shopID2ShopHandle.set(shopID, shopHandle);
    }

    // On-Demand \\

    public void request(String shopName) {
        ((ShopLoader) internalLoader).request(shopName);
    }

    // Stand \\

    public void open(short shopID, long identity, EntityInstance keeperEntityInstance, long provinceID) {

        ShopInstance shopInstance = identity2Shop.get(identity);

        if (shopInstance == null)
            shopInstance = foundShop(shopID, identity, keeperEntityInstance.getWorldHandle(), provinceID);

        shopInstance.setKeeper(keeperEntityInstance);
    }

    public void stand(
            short shopID,
            long identity,
            ChunkInstance chunkInstance,
            WorldSpawnStruct worldSpawnStruct,
            boolean unseen) {

        ShopInstance shopInstance = identity2Shop.get(identity);

        if (shopInstance == null)
            shopInstance = foundShop(
                    shopID, identity, chunkInstance.getWorldHandle(), kingdomManager.locateProvince(chunkInstance));

        if (!shopInstance.isBuilding())
            shopInstance.setSite(worldSpawnStruct, chunkInstance.getCoordinate(),
                    resolveSettlement(shopInstance.getWorldHandle(), worldSpawnStruct, identity));

        if (shopInstance.isStood() && (!unseen || clockManager.getCalendarDay() < shopInstance.getChangeDay())) {
            shopDisplayBranch.standLost(shopInstance);
            return;
        }

        if (shopInstance.isStood()) {
            shopDisplayBranch.putAway(shopInstance);
            shopDisplayBranch.tidy(shopInstance);
            shopStockBranch.stock(shopInstance);
        }

        shopDisplayBranch.setOut(shopInstance);
        shopInstance.setStood(true);
    }

    private ShopInstance foundShop(short shopID, long identity, WorldHandle worldHandle, long provinceID) {

        ShopInstance shopInstance = create(ShopInstance.class);

        shopInstance.constructor(getShopHandleFromShopID(shopID), worldHandle, identity, provinceID);
        shopStockBranch.stock(shopInstance);
        identity2Shop.put(identity, shopInstance);
        shops.add(shopInstance);

        return shopInstance;
    }

    private long resolveSettlement(WorldHandle worldHandle, WorldSpawnStruct worldSpawnStruct, long identity) {

        long settlement = settlementManager.findSettlement(worldHandle, worldSpawnStruct.getAnchorX(),
                worldSpawnStruct.getAnchorY(), worldSpawnStruct.getAnchorZ());

        return settlement != WorldSetting.SETTLEMENT_NONE ? settlement : identity;
    }

    public void close(long identity) {

        ShopInstance shopInstance = identity2Shop.remove(identity);

        if (shopInstance == null)
            return;

        shopDisplayBranch.putAway(shopInstance);
        shops.remove(shopInstance);
    }

    // Goods \\

    public void takeGood(WorldItemInstance worldItemInstance) {
        for (int i = 0; i < shops.size(); i++) {

            ObjectArrayList<ShopGoodStruct> goods = shops.get(i).getGoods();

            shops.get(i).dropOffered(worldItemInstance);

            for (int j = 0; j < goods.size(); j++)
                if (goods.get(j).getWorldItemInstance() == worldItemInstance)
                    shopStockBranch.take(shops.get(i), goods.get(j));
        }
    }

    public void setDown(EntityInstance entityInstance, WorldItemInstance worldItemInstance) {

        if (worldItemPlacementSystem.resolveItemInstance(worldItemInstance).isUnpaid())
            return;

        for (int i = 0; i < shops.size(); i++)
            if (isMinded(shops.get(i)) && shopDisplayBranch.contains(shops.get(i), worldItemInstance)) {
                shops.get(i).addOffered(worldItemInstance, entityInstance);
                return;
            }
    }

    public boolean isGood(WorldItemInstance worldItemInstance) {

        ShopInstance shopInstance = worldItemInstance.hasItemInstance()
                ? identity2Shop.get(worldItemInstance.getItemInstance().getOwnerIdentity())
                : null;

        if (shopInstance == null)
            return false;

        ObjectArrayList<ShopGoodStruct> goods = shopInstance.getGoods();

        for (int i = 0; i < goods.size(); i++)
            if (goods.get(i).getWorldItemInstance() == worldItemInstance)
                return true;

        return false;
    }

    public boolean buy(ShopInstance shopInstance, int good, EntityInstance customerEntityInstance) {
        return shopDealBranch.buy(shopInstance, shopInstance.getGoods().get(good), customerEntityInstance);
    }

    // Deals \\

    public boolean isTrading(long identity) {

        ShopInstance shopInstance = identity2Shop.get(identity);

        return shopInstance != null && isMinded(shopInstance);
    }

    public boolean isMinded(ShopInstance shopInstance) {
        return shopInstance.getKeeper() != null && shopStockBranch.isOpen(shopInstance);
    }

    public boolean isLookDue(ShopInstance shopInstance) {

        while (shopInstance.getOffered() != null && (!worldItemPlacementSystem.isPlaced(shopInstance.getOffered())
                || !shopDisplayBranch.contains(shopInstance, shopInstance.getSeller())))
            shopInstance.dropOffered(shopInstance.getOffered());

        return shopInstance.getOffered() != null && isMinded(shopInstance);
    }

    public void look(ShopInstance shopInstance) {
        shopDealBranch.appraise(shopInstance);
    }

    public void brief(
            ShopInstance shopInstance,
            EntityInstance customerEntityInstance,
            CharSequence heard,
            DialogueMatterStruct dialogueMatterStruct) {
        shopDealBranch.brief(shopInstance, customerEntityInstance, heard, dialogueMatterStruct);
    }

    public boolean pay(ShopInstance shopInstance, EntityInstance customerEntityInstance) {
        return shopDealBranch.pay(shopInstance, customerEntityInstance);
    }

    public boolean accept(ShopInstance shopInstance, EntityInstance sellerEntityInstance) {
        return shopDealBranch.accept(shopInstance, sellerEntityInstance);
    }

    public void refuse(ShopInstance shopInstance) {
        if (shopInstance.getOffered() != null)
            shopInstance.dropOffered(shopInstance.getOffered());
    }

    public void haggle(ShopInstance shopInstance, EntityInstance customerEntityInstance, CharSequence heard) {
        shopDealBranch.haggle(shopInstance, customerEntityInstance, heard);
    }

    // Owned \\

    public void collectUnpaid(EntityInstance entityInstance, ObjectArrayList<ItemInstance> out) {
        shopPurseBranch.collectUnpaid(entityInstance, out);
    }

    public void collectCarried(EntityInstance entityInstance, ObjectArrayList<ItemInstance> out) {
        shopPurseBranch.collectCarried(entityInstance, out);
    }

    public void hand(EntityInstance entityInstance, ItemInstance itemInstance) {
        shopPurseBranch.hand(entityInstance, itemInstance);
    }

    public void takeCarried(EntityInstance entityInstance, ItemInstance itemInstance) {
        shopPurseBranch.take(entityInstance, itemInstance);
    }

    public float getWorth(ItemInstance itemInstance) {
        return shopPriceBranch.resolveWorth(itemInstance);
    }

    public float countOwnedWorth(EntityInstance entityInstance, long ownerIdentity) {
        return shopPurseBranch.countOwnedWorth(entityInstance, ownerIdentity);
    }

    public void takeBack(EntityInstance entityInstance, long ownerIdentity) {
        shopPurseBranch.takeBack(entityInstance, ownerIdentity);
    }

    public boolean isAtPeddler(long identity, EntityInstance entityInstance) {

        ShopInstance shopInstance = identity2Shop.get(identity);

        return shopInstance != null && !shopInstance.isBuilding() && shopInstance.getKeeper() != null
                && shopDisplayBranch.contains(shopInstance, entityInstance);
    }

    // Money \\

    public void payMoney(EntityInstance entityInstance, int silver) {
        shopPurseBranch.pay(entityInstance, silver);
    }

    public void giveMoney(EntityInstance entityInstance, int silver) {
        shopPurseBranch.give(entityInstance, silver);
    }

    public int countMoney(EntityInstance entityInstance) {
        return shopPurseBranch.count(entityInstance);
    }

    public void appendMoney(int silver, StringBuilder out) {
        shopPurseBranch.appendMoney(silver, out);
    }

    public int resolvePrice(
            ShopInstance shopInstance,
            ItemInstance itemInstance,
            EntityInstance customerEntityInstance) {
        return shopDealBranch.resolvePrice(shopInstance, itemInstance, customerEntityInstance);
    }

    // Accessible \\

    public ShopInstance findShop(long identity) {
        return identity2Shop.get(identity);
    }

    public boolean hasShop(String shopName) {
        return RegistryUtility.getHandle(shopName2ShopID, shopID2ShopHandle, shopName) != null;
    }

    public short getShopIDFromShopName(String shopName) {

        if (!hasShop(shopName))
            request(shopName);

        if (!hasShop(shopName))
            throwException("Shop \"" + shopName + "\" was not registered after its on-demand load completed — check "
                    + "for a resource-name/path mismatch in the shop directory.");

        return (short) shopName2ShopID.getInt(shopName);
    }

    public int getShopIDCount() {
        return shopID2ShopHandle.size();
    }

    public ShopHandle getShopHandleFromShopID(short shopID) {

        ShopHandle shopHandle = RegistryUtility.getHandle(shopID2ShopHandle, shopID);

        if (shopHandle == null)
            throwException("No handle registered for shop ID: " + shopID);

        return shopHandle;
    }
}
