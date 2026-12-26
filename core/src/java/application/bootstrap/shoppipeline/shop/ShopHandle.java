package application.bootstrap.shoppipeline.shop;

import engine.root.HandlePackage;

public class ShopHandle extends HandlePackage {

    /*
     * Persistent kind of shop. Wraps ShopData and delegates all access through it.
     */

    // Internal
    private ShopData shopData;

    // Constructor \\

    public void constructor(ShopData shopData) {
        this.shopData = shopData;
    }

    // Accessible \\

    public String getShopName() {
        return shopData.getShopName();
    }

    public short getShopID() {
        return shopData.getShopID();
    }

    public String getDisplayName() {
        return shopData.getDisplayName();
    }

    public ShopLineStruct[] getLines() {
        return shopData.getLines();
    }

    public int getLevelMin() {
        return shopData.getLevelMin();
    }

    public int getLevelMax() {
        return shopData.getLevelMax();
    }

    public float getTierBias() {
        return shopData.getTierBias();
    }

    public boolean buys(short itemCategoryID) {
        return shopData.buys(itemCategoryID);
    }

    public float getMarkUp() {
        return shopData.getMarkUp();
    }

    public float getBuyShare() {
        return shopData.getBuyShare();
    }

    public boolean isDiscreet() {
        return shopData.isDiscreet();
    }

    public int getTillMin() {
        return shopData.getTillMin();
    }

    public int getTillMax() {
        return shopData.getTillMax();
    }

    public float getTillDays() {
        return shopData.getTillDays();
    }

    public float getOpens() {
        return shopData.getOpens();
    }

    public float getCloses() {
        return shopData.getCloses();
    }

    public int getPrice() {
        return shopData.getPrice();
    }
}
