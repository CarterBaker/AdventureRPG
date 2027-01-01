package application.bootstrap.shoppipeline.shopmanager;

import java.io.File;

import application.bootstrap.furnishingpipeline.furnishing.FurnishingHandle;
import application.bootstrap.furnishingpipeline.furnishingmanager.FurnishingManager;
import application.bootstrap.itempipeline.itemcategorymanager.ItemCategoryManager;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import application.bootstrap.itempipeline.itemdefinitionmanager.ItemDefinitionManager;
import application.bootstrap.progressionpipeline.ProgressionSetting;
import application.bootstrap.shoppipeline.ShopSetting;
import application.bootstrap.shoppipeline.shop.ShopData;
import application.bootstrap.shoppipeline.shop.ShopHandle;
import application.bootstrap.shoppipeline.shop.ShopLineStruct;
import engine.root.BuilderPackage;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.registry.RegistryUtility;

class ShopBuilder extends BuilderPackage {

    /*
     * Parses one shop ARPG file into a ShopData and wraps it in a ShopHandle. "stock" lists the lines a shop sells,
     * each naming its "item", or the "furnishing" table one is drawn from every time a place is filled, from
     * "count_min" to "count_max" of it, the "chance" each past the least is there, the "stack" one of them is and the
     * "days" before a sold one is replaced. Gear is forged at a level from "level_min" to "level_max", its tier tilted
     * by "tier_bias". "buys" lists the item categories the keeper buys; "mark_up" is what it asks over an item's worth
     * and "buy_share" what share of that worth it gives, never as much as it asks. Its till holds from "till_min" to
     * "till_max" silver, filled again every "till_days", and it keeps shop from "opens" to "closes" in hours of the
     * day. "price" is what its keeper sells the whole of it for, nothing when it is not for sale. Bootstrap-only.
     */

    // Internal
    private ShopManager shopManager;
    private ItemDefinitionManager itemDefinitionManager;
    private ItemCategoryManager itemCategoryManager;
    private FurnishingManager furnishingManager;

    // Internal \\

    @Override
    protected void get() {

        this.shopManager = get(ShopManager.class);
        this.itemDefinitionManager = get(ItemDefinitionManager.class);
        this.itemCategoryManager = get(ItemCategoryManager.class);
        this.furnishingManager = get(FurnishingManager.class);
    }

    // Build \\

    ShopHandle build(File file, String shopName) {

        short shopID = shopManager.registerShopName(shopName);
        ArpgObjectStruct arpg = ArpgUtility.loadObject(file);

        int levelMin = ArpgUtility.getInt(arpg, ShopSetting.SHOP_KEY_LEVEL_MIN, ProgressionSetting.LEVEL_START);
        int levelMax = ArpgUtility.getInt(arpg, ShopSetting.SHOP_KEY_LEVEL_MAX, levelMin);
        float markUp = ArpgUtility.getFloat(arpg, ShopSetting.SHOP_KEY_MARK_UP, ShopSetting.SHOP_DEFAULT_MARK_UP);
        float buyShare = ArpgUtility.getFloat(arpg, ShopSetting.SHOP_KEY_BUY_SHARE,
                ShopSetting.SHOP_DEFAULT_BUY_SHARE);
        int tillMin = ArpgUtility.getInt(arpg, ShopSetting.SHOP_KEY_TILL_MIN, 0);
        int tillMax = ArpgUtility.getInt(arpg, ShopSetting.SHOP_KEY_TILL_MAX, tillMin);
        float tillDays = ArpgUtility.getFloat(arpg, ShopSetting.SHOP_KEY_TILL_DAYS, ShopSetting.SHOP_DEFAULT_DAYS);

        int price = ArpgUtility.getInt(arpg, ShopSetting.SHOP_KEY_PRICE, 0);

        if (levelMin < ProgressionSetting.LEVEL_START || levelMax < levelMin)
            throwException("Shop \"" + shopName + "\" levels gear from " + levelMin + " to " + levelMax
                    + " — levels must start at " + ProgressionSetting.LEVEL_START + " or more and never fall.");

        if (buyShare < 0f || markUp <= buyShare)
            throwException("Shop \"" + shopName + "\" asks " + markUp + " of an item's worth and gives " + buyShare
                    + " — a shop must ask more than it gives.");

        if (tillMin < 0 || tillMax < tillMin || tillDays <= 0f)
            throwException("Shop \"" + shopName + "\" holds " + tillMin + " to " + tillMax + " silver for " + tillDays
                    + " days — a till starts at 0 or more, never falls and lasts longer than no time.");

        if (price < 0)
            throwException("Shop \"" + shopName + "\" sells for " + price + " silver — a price starts at 0.");

        ShopHandle shopHandle = create(ShopHandle.class);

        shopHandle.constructor(new ShopData(
                shopName,
                shopID,
                ArpgUtility.validateString(arpg, ShopSetting.SHOP_KEY_DISPLAY_NAME),
                parseLines(arpg, shopName),
                levelMin,
                levelMax,
                ArpgUtility.getFloat(arpg, ShopSetting.SHOP_KEY_TIER_BIAS, 0f),
                parseCategories(arpg),
                markUp,
                buyShare,
                ArpgUtility.getBoolean(arpg, ShopSetting.SHOP_KEY_DISCREET, false),
                tillMin,
                tillMax,
                tillDays,
                ArpgUtility.getFloat(arpg, ShopSetting.SHOP_KEY_OPENS, ShopSetting.SHOP_DEFAULT_OPENS),
                ArpgUtility.getFloat(arpg, ShopSetting.SHOP_KEY_CLOSES, ShopSetting.SHOP_DEFAULT_CLOSES),
                price));

        return shopHandle;
    }

    // Parse \\

    private ShopLineStruct[] parseLines(ArpgObjectStruct arpg, String shopName) {

        ArpgArrayStruct stockArpg = ArpgUtility.validateArray(arpg, ShopSetting.SHOP_KEY_STOCK);
        ShopLineStruct[] lines = new ShopLineStruct[stockArpg.size()];

        for (int i = 0; i < lines.length; i++) {

            ArpgObjectStruct lineArpg = stockArpg.get(i).getAsObject();
            String goodName = ArpgUtility.hasString(lineArpg, ShopSetting.SHOP_KEY_FURNISHING)
                    ? ArpgUtility.validateString(lineArpg, ShopSetting.SHOP_KEY_FURNISHING)
                    : ArpgUtility.validateString(lineArpg, ShopSetting.SHOP_KEY_ITEM);

            lines[i] = parseLine(lineArpg, goodName, shopName);

            for (int j = 0; j < i; j++)
                if (lines[j].getNameSeed() == lines[i].getNameSeed())
                    throwException("Shop \"" + shopName + "\" stocks '" + goodName
                            + "' twice — one line to an item or a table.");
        }

        return lines;
    }

    private ShopLineStruct parseLine(ArpgObjectStruct lineArpg, String goodName, String shopName) {

        FurnishingHandle furnishingHandle = ArpgUtility.hasString(lineArpg, ShopSetting.SHOP_KEY_FURNISHING)
                ? furnishingManager.getFurnishingHandleFromFurnishingName(goodName)
                : null;
        ItemDefinitionHandle[] items = furnishingHandle != null
                ? furnishingHandle.getItems()
                : new ItemDefinitionHandle[] { itemDefinitionManager.getItemHandleFromItemName(goodName) };
        int countMin = ArpgUtility.getInt(lineArpg, ShopSetting.SHOP_KEY_COUNT_MIN, ShopSetting.SHOP_DEFAULT_COUNT);
        int countMax = ArpgUtility.getInt(lineArpg, ShopSetting.SHOP_KEY_COUNT_MAX, Math.max(countMin,
                ShopSetting.SHOP_DEFAULT_COUNT));
        int stack = ArpgUtility.getInt(lineArpg, ShopSetting.SHOP_KEY_STACK, ShopSetting.SHOP_DEFAULT_STACK);
        float days = ArpgUtility.getFloat(lineArpg, ShopSetting.SHOP_KEY_DAYS, ShopSetting.SHOP_DEFAULT_DAYS);

        if (countMin < 0 || countMax < countMin || countMax < 1)
            throwException("Shop \"" + shopName + "\" stocks '" + goodName + "' from " + countMin + " to " + countMax
                    + " — a count starts at 0 or more and never falls.");

        if (days <= 0f)
            throwException("Shop \"" + shopName + "\" replaces '" + goodName + "' in " + days
                    + " days — a good takes longer than no time to replace.");

        for (int i = 0; i < items.length; i++)
            validateGood(items[i], stack, shopName);

        return new ShopLineStruct(
                items,
                furnishingHandle != null ? furnishingHandle.getCumulativeWeights() : new float[] { 1f },
                RegistryUtility.toNameSeed(goodName),
                stack,
                countMin,
                countMax,
                ArpgUtility.getFloat(lineArpg, ShopSetting.SHOP_KEY_CHANCE, ShopSetting.SHOP_DEFAULT_CHANCE),
                days);
    }

    private void validateGood(ItemDefinitionHandle itemDefinitionHandle, int stack, String shopName) {

        String itemName = itemDefinitionHandle.getItemName();

        if (stack < 1 || stack > itemDefinitionHandle.getStackSize())
            throwException("Shop \"" + shopName + "\" stocks '" + itemName + "' in stacks of " + stack
                    + " — its stack holds 1 to " + itemDefinitionHandle.getStackSize() + ".");

        if (itemDefinitionHandle.getValue() <= 0f)
            throwException("Shop \"" + shopName + "\" stocks '" + itemName + "', which is worth nothing — give the "
                    + "item a \"value\".");
    }

    private boolean[] parseCategories(ArpgObjectStruct arpg) {

        boolean[] boughtCategories = new boolean[itemCategoryManager.getItemCategoryIDCount()];

        if (!ArpgUtility.hasArray(arpg, ShopSetting.SHOP_KEY_BUYS))
            return boughtCategories;

        ArpgArrayStruct buysArpg = arpg.getAsArray(ShopSetting.SHOP_KEY_BUYS);

        for (int i = 0; i < buysArpg.size(); i++)
            boughtCategories[itemCategoryManager.getItemCategoryIDFromItemCategoryName(
                    buysArpg.get(i).getAsString())] = true;

        return boughtCategories;
    }
}
