package application.bootstrap.shoppipeline.shop;

import engine.root.DataPackage;

public class ShopData extends DataPackage {

    /*
     * Immutable kind of shop built from ARPG by ShopBuilder: the lines of its stock and the levels and luck its gear is
     * forged with, the categories of item it buys, by category ID, what it asks over an item's worth and what share of
     * that worth it gives, how much silver its till holds and how many days it takes to fill again, the hours it keeps,
     * and what its keeper would sell the whole of it for, nothing when it is not for sale.
     */

    // Identity
    private final String shopName;
    private final short shopID;
    private final String displayName;

    // Stock
    private final ShopLineStruct[] lines;
    private final int levelMin;
    private final int levelMax;
    private final float tierBias;

    // Prices
    private final boolean[] boughtCategories;
    private final float markUp;
    private final float buyShare;
    private final boolean discreet;

    // Till
    private final int tillMin;
    private final int tillMax;
    private final float tillDays;

    // Hours
    private final float opens;
    private final float closes;

    // Sale
    private final int price;

    // Constructor \\

    public ShopData(
            String shopName,
            short shopID,
            String displayName,
            ShopLineStruct[] lines,
            int levelMin,
            int levelMax,
            float tierBias,
            boolean[] boughtCategories,
            float markUp,
            float buyShare,
            boolean discreet,
            int tillMin,
            int tillMax,
            float tillDays,
            float opens,
            float closes,
            int price) {

        // Identity
        this.shopName = shopName;
        this.shopID = shopID;
        this.displayName = displayName;

        // Stock
        this.lines = lines;
        this.levelMin = levelMin;
        this.levelMax = levelMax;
        this.tierBias = tierBias;

        // Prices
        this.boughtCategories = boughtCategories;
        this.markUp = markUp;
        this.buyShare = buyShare;
        this.discreet = discreet;

        // Till
        this.tillMin = tillMin;
        this.tillMax = tillMax;
        this.tillDays = tillDays;

        // Hours
        this.opens = opens;
        this.closes = closes;

        // Sale
        this.price = price;
    }

    // Accessible \\

    public String getShopName() {
        return shopName;
    }

    public short getShopID() {
        return shopID;
    }

    public String getDisplayName() {
        return displayName;
    }

    public ShopLineStruct[] getLines() {
        return lines;
    }

    public int getLevelMin() {
        return levelMin;
    }

    public int getLevelMax() {
        return levelMax;
    }

    public float getTierBias() {
        return tierBias;
    }

    public boolean buys(short itemCategoryID) {
        return boughtCategories[itemCategoryID];
    }

    public float getMarkUp() {
        return markUp;
    }

    public float getBuyShare() {
        return buyShare;
    }

    public boolean isDiscreet() {
        return discreet;
    }

    public int getTillMin() {
        return tillMin;
    }

    public int getTillMax() {
        return tillMax;
    }

    public float getTillDays() {
        return tillDays;
    }

    public float getOpens() {
        return opens;
    }

    public float getCloses() {
        return closes;
    }

    public int getPrice() {
        return price;
    }
}
