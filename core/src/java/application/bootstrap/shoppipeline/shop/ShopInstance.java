package application.bootstrap.shoppipeline.shop;

import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.shoppipeline.ShopSetting;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.worlditem.WorldItemInstance;
import application.bootstrap.worldpipeline.worldspawn.WorldSpawnStruct;
import engine.root.InstancePackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class ShopInstance extends InstancePackage {

    /*
     * One shop in the world: a building with its goods on the shelves, or a peddler with a pack. It holds the goods the
     * shop has now, who keeps it, and the deals under way in it — the things a customer has set down for the keeper to
     * look at, what the keeper offers for the first of them and how far it may be haggled, and what a customer's
     * unpaid goods were last haggled down to. Nothing here is saved: a shop is drawn again from its identity and the
     * day whenever it comes into the world.
     */

    // Identity
    private ShopHandle shopHandle;
    private WorldHandle worldHandle;
    private long identity;
    private long provinceID;
    private EntityInstance keeperEntityInstance;

    // Site
    private WorldSpawnStruct worldSpawnStruct;
    private long frameChunk;
    private long settlement;

    // Goods
    private ObjectArrayList<ShopGoodStruct> goods;
    private double changeDay;
    private boolean stood;

    // Offers
    private ObjectArrayList<WorldItemInstance> offeredItems;
    private EntityInstance sellerEntityInstance;
    private boolean looked;
    private int offer;
    private int offerLimit;
    private float waitSeconds;

    // Bill
    private int billBase;
    private int billPrice;

    // Constructor \\

    public void constructor(ShopHandle shopHandle, WorldHandle worldHandle, long identity, long provinceID) {

        // Identity
        this.shopHandle = shopHandle;
        this.worldHandle = worldHandle;
        this.identity = identity;
        this.provinceID = provinceID;

        // Site
        this.settlement = identity;

        // Goods
        this.goods = new ObjectArrayList<>();
        this.changeDay = Double.NEGATIVE_INFINITY;

        // Offers
        this.offeredItems = new ObjectArrayList<>();
    }

    // Management \\

    public void setKeeper(EntityInstance keeperEntityInstance) {
        this.keeperEntityInstance = keeperEntityInstance;
    }

    public void setSite(WorldSpawnStruct worldSpawnStruct, long frameChunk, long settlement) {

        this.worldSpawnStruct = worldSpawnStruct;
        this.frameChunk = frameChunk;
        this.settlement = settlement;
    }

    public void setChangeDay(double changeDay) {
        this.changeDay = changeDay;
    }

    public void setStood(boolean stood) {
        this.stood = stood;
    }

    // Offers \\

    public void addOffered(WorldItemInstance worldItemInstance, EntityInstance sellerEntityInstance) {

        if (offeredItems.isEmpty())
            beginLook();

        offeredItems.add(worldItemInstance);
        this.sellerEntityInstance = sellerEntityInstance;
    }

    public void dropOffered(WorldItemInstance worldItemInstance) {

        if (getOffered() == worldItemInstance)
            beginLook();

        offeredItems.remove(worldItemInstance);
    }

    private void beginLook() {

        this.looked = false;
        this.waitSeconds = ShopSetting.SHOP_LOOK_SECONDS;
    }

    public void appraise(int offer, int offerLimit, float waitSeconds) {

        this.offer = offer;
        this.offerLimit = offerLimit;
        this.waitSeconds = waitSeconds;
        this.looked = true;
    }

    public void setOffer(int offer) {
        this.offer = offer;
    }

    public void advanceWait(float deltaTime) {
        this.waitSeconds -= deltaTime;
    }

    // Bill \\

    public void setBill(int billBase, int billPrice) {

        this.billBase = billBase;
        this.billPrice = billPrice;
    }

    // Accessible \\

    public ShopHandle getShopHandle() {
        return shopHandle;
    }

    public WorldHandle getWorldHandle() {
        return worldHandle;
    }

    public long getIdentity() {
        return identity;
    }

    public long getProvinceID() {
        return provinceID;
    }

    public EntityInstance getKeeper() {
        return keeperEntityInstance;
    }

    public boolean isBuilding() {
        return worldSpawnStruct != null;
    }

    public WorldSpawnStruct getSite() {
        return worldSpawnStruct;
    }

    public long getFrameChunk() {
        return frameChunk;
    }

    public long getSettlement() {
        return settlement;
    }

    public ObjectArrayList<ShopGoodStruct> getGoods() {
        return goods;
    }

    public double getChangeDay() {
        return changeDay;
    }

    public boolean isStood() {
        return stood;
    }

    public WorldItemInstance getOffered() {
        return offeredItems.isEmpty() ? null : offeredItems.get(0);
    }

    public EntityInstance getSeller() {
        return sellerEntityInstance;
    }

    public boolean isLooked() {
        return looked;
    }

    public int getOffer() {
        return offer;
    }

    public int getOfferLimit() {
        return offerLimit;
    }

    public boolean isWaiting() {
        return waitSeconds > 0f;
    }

    public int getBillBase() {
        return billBase;
    }

    public int getBillPrice() {
        return billPrice;
    }
}
