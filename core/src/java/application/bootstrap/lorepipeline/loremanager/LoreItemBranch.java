package application.bootstrap.lorepipeline.loremanager;

import application.bootstrap.craftingpipeline.recipe.RecipeHandle;
import application.bootstrap.craftingpipeline.recipe.RecipeMaterialStruct;
import application.bootstrap.craftingpipeline.recipemanager.RecipeManager;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import application.bootstrap.itempipeline.itemdefinitionmanager.ItemDefinitionManager;
import application.bootstrap.lorepipeline.LoreSetting;
import application.bootstrap.lorepipeline.aspectmanager.AspectManager;
import application.bootstrap.lorepipeline.lore.LoreHearerStruct;
import application.bootstrap.lorepipeline.lore.LoreTellingStruct;
import application.bootstrap.lorepipeline.util.LoreWordUtility;
import application.bootstrap.progressionpipeline.profession.ProfessionHandle;
import application.bootstrap.progressionpipeline.professionmanager.ProfessionManager;
import application.bootstrap.progressionpipeline.trademanager.TradeManager;
import application.bootstrap.shoppipeline.shop.ShopHandle;
import application.bootstrap.shoppipeline.shop.ShopLineStruct;
import application.bootstrap.shoppipeline.shopmanager.ShopManager;
import engine.root.EngineSetting;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class LoreItemBranch extends LoreSourceBranch {

    /*
     * Tells of every item in the game, for LoreManager: what it is by its own description, what it is made of and where
     * by its recipe, what it is worth, which shops sell it and what it is needed for. How a thing is made is known only
     * to those whose profession learns the trade it takes, and the rest name whoever would know. An item is spoken of
     * by its name, or by its name less the first word where it is worth anything and nothing else goes by that, but a
     * book only by its whole title. Each fact is worked out when it is asked for, once in a turn of talk.
     */

    // Internal
    private ItemDefinitionManager itemDefinitionManager;
    private RecipeManager recipeManager;
    private ShopManager shopManager;
    private TradeManager tradeManager;
    private ProfessionManager professionManager;
    private AspectManager aspectManager;

    // Aspects
    private short whatAspectID;
    private short makeAspectID;
    private short worthAspectID;
    private short findAspectID;
    private short useAspectID;

    // Trades
    private short[] tradeID2ProfessionID;

    // Scratch
    private ObjectArrayList<String> listedNames;

    // Internal \\

    @Override
    protected void create() {
        this.listedNames = new ObjectArrayList<>();
    }

    @Override
    protected void get() {

        // Internal
        this.itemDefinitionManager = get(ItemDefinitionManager.class);
        this.recipeManager = get(RecipeManager.class);
        this.shopManager = get(ShopManager.class);
        this.tradeManager = get(TradeManager.class);
        this.professionManager = get(ProfessionManager.class);
        this.aspectManager = get(AspectManager.class);
    }

    // Gather \\

    @Override
    void gather(LoreIndexBranch loreIndexBranch) {

        ObjectArrayList<ItemDefinitionHandle> itemHandles = itemDefinitionManager.getItemHandles();

        // Aspects
        this.whatAspectID = aspectManager.getAspectIDFromAspectName(LoreSetting.LORE_ASPECT_WHAT);
        this.makeAspectID = aspectManager.getAspectIDFromAspectName(LoreSetting.LORE_ASPECT_MAKE);
        this.worthAspectID = aspectManager.getAspectIDFromAspectName(LoreSetting.LORE_ASPECT_WORTH);
        this.findAspectID = aspectManager.getAspectIDFromAspectName(LoreSetting.LORE_ASPECT_FIND);
        this.useAspectID = aspectManager.getAspectIDFromAspectName(LoreSetting.LORE_ASPECT_USE);

        // Trades
        gatherTrades();

        for (int i = 0; i < itemHandles.size(); i++)
            loreIndexBranch.add(
                    itemHandles.get(i).getDisplayName(), LoreSetting.LORE_SOURCE_ITEMS, itemHandles.get(i).getItemID());

        for (int i = 0; i < itemHandles.size(); i++)
            if (itemHandles.get(i).getValue() > 0f && !itemHandles.get(i).isBook())
                loreIndexBranch.addShortened(
                        itemHandles.get(i).getDisplayName(), LoreSetting.LORE_SOURCE_ITEMS,
                        itemHandles.get(i).getItemID());
    }

    private void gatherTrades() {

        this.tradeID2ProfessionID = new short[tradeManager.getTradeIDCount()];

        for (short tradeID = 0; tradeID < tradeID2ProfessionID.length; tradeID++) {

            float strongest = 0f;

            for (short professionID = EngineSetting.REGISTRY_RESERVED_ID + 1;
                    professionID < professionManager.getProfessionIDCount(); professionID++) {

                float learning = professionManager.getProfessionHandleFromProfessionID(professionID)
                        .getTradeLearning().find(tradeID, 0f);

                if (learning <= strongest)
                    continue;

                strongest = learning;
                tradeID2ProfessionID[tradeID] = professionID;
            }
        }
    }

    // Tell \\

    @Override
    void tell(int subjectID, LoreHearerStruct loreHearerStruct, LoreTellingStruct loreTellingStruct) {

        ItemDefinitionHandle itemDefinitionHandle = itemDefinitionManager.getItemHandleFromItemID(subjectID);
        RecipeHandle recipeHandle = recipeManager.findRecipeMaking(subjectID);

        loreTellingStruct.requireAsked();

        if (!itemDefinitionHandle.getDescription().isEmpty())
            LoreWordUtility.appendDescribed(
                    loreTellingStruct.beginFact(whatAspectID),
                    itemDefinitionHandle.getDisplayName(), itemDefinitionHandle.getDescription());

        if (recipeHandle != null)
            if (isLearned(loreHearerStruct.getProfessionID(), recipeHandle.getTradeID()))
                tellMaking(itemDefinitionHandle, recipeHandle, loreTellingStruct);
            else
                tellTrade(recipeHandle.getTradeID(), loreTellingStruct);

        if (itemDefinitionHandle.getValue() > 0f)
            loreTellingStruct.beginFact(worthAspectID)
                    .append(LoreSetting.LORE_ITEM_WORTH)
                    .append(Math.max(1, Math.round(itemDefinitionHandle.getValue())))
                    .append(LoreSetting.LORE_ITEM_WORTH_COIN);

        tellShops(itemDefinitionHandle, loreTellingStruct);
        tellUses(itemDefinitionHandle, loreTellingStruct);
    }

    private boolean isLearned(short professionID, short tradeID) {

        if (tradeID == EngineSetting.REGISTRY_RESERVED_ID)
            return true;

        if (professionID == EngineSetting.REGISTRY_RESERVED_ID)
            return false;

        ProfessionHandle professionHandle = professionManager.getProfessionHandleFromProfessionID(professionID);

        return professionHandle.getTradeLearning().find(tradeID, 0f) > 0f
                || professionHandle.getStartingTrades().find(tradeID, 0f) > 0f;
    }

    // Making \\

    private void tellMaking(
            ItemDefinitionHandle itemDefinitionHandle,
            RecipeHandle recipeHandle,
            LoreTellingStruct loreTellingStruct) {

        RecipeMaterialStruct[] recipeMaterialStructs = recipeHandle.getMaterials();
        StringBuilder stringBuilder = loreTellingStruct.beginFact(makeAspectID);
        int start = stringBuilder.length();

        LoreWordUtility.appendCount(stringBuilder, itemDefinitionHandle.getDisplayName(), 1);
        LoreWordUtility.capitalise(stringBuilder, start);
        stringBuilder.append(LoreSetting.LORE_ITEM_MADE_OF);

        for (int i = 0; i < recipeMaterialStructs.length; i++) {
            LoreWordUtility.appendSeparator(stringBuilder, i, recipeMaterialStructs.length);
            LoreWordUtility.appendCount(
                    stringBuilder, recipeMaterialStructs[i].getLabel(),
                    recipeMaterialStructs[i].isWeighed() ? 1 : Math.round(recipeMaterialStructs[i].getAmount()));
        }

        listStations(recipeHandle);

        for (int i = 0; i < listedNames.size(); i++) {

            if (i == 0)
                stringBuilder.append(LoreSetting.LORE_ITEM_MADE_AT);

            LoreWordUtility.appendSeparator(stringBuilder, i, listedNames.size());
            LoreWordUtility.appendName(stringBuilder, listedNames.get(i));
        }

        stringBuilder.append(LoreSetting.LORE_FACT_CLOSE);
    }

    private void listStations(RecipeHandle recipeHandle) {

        listedNames.clear();

        for (int i = 0; i < recipeHandle.getStepCount(); i++) {

            String[] stationNames = recipeHandle.getStep(i).getWorkTypeHandle().getStationNames();

            if (stationNames.length > 0)
                list(itemDefinitionManager.getItemHandleFromItemName(stationNames[0]).getDisplayName());
        }
    }

    private void list(String name) {
        if (!listedNames.contains(name))
            listedNames.add(name);
    }

    private void tellTrade(short tradeID, LoreTellingStruct loreTellingStruct) {

        StringBuilder stringBuilder = loreTellingStruct.beginFact(makeAspectID).append(LoreSetting.LORE_ITEM_TRADE);
        short professionID = tradeID2ProfessionID[tradeID];

        LoreWordUtility.appendName(
                stringBuilder, tradeManager.getTradeHandleFromTradeID(tradeID).getDisplayName());

        if (professionID == EngineSetting.REGISTRY_RESERVED_ID) {
            stringBuilder.append(LoreSetting.LORE_ITEM_TRADE_ALONE);
            return;
        }

        stringBuilder.append(LoreSetting.LORE_ITEM_TRADE_KNOWN_BY);
        LoreWordUtility.appendCount(
                stringBuilder,
                professionManager.getProfessionHandleFromProfessionID(professionID).getDisplayName(), 1);
        stringBuilder.append(LoreSetting.LORE_ITEM_TRADE_KNOWS);
    }

    // Shops \\

    private void tellShops(ItemDefinitionHandle itemDefinitionHandle, LoreTellingStruct loreTellingStruct) {

        listedNames.clear();

        for (short shopID = EngineSetting.REGISTRY_RESERVED_ID + 1;
                shopID < shopManager.getShopIDCount() && listedNames.size() < LoreSetting.LORE_ITEM_LISTED_MAX;
                shopID++) {

            ShopHandle shopHandle = shopManager.getShopHandleFromShopID(shopID);

            if (shopHandle.getPrice() > 0 && isStocked(shopHandle, itemDefinitionHandle))
                list(shopHandle.getDisplayName());
        }

        if (listedNames.isEmpty())
            return;

        StringBuilder stringBuilder = loreTellingStruct.beginFact(findAspectID).append(LoreSetting.LORE_ITEM_SOLD_AT);

        for (int i = 0; i < listedNames.size(); i++) {
            LoreWordUtility.appendSeparator(stringBuilder, i, listedNames.size());
            LoreWordUtility.appendName(stringBuilder, listedNames.get(i));
        }

        stringBuilder.append(LoreSetting.LORE_FACT_CLOSE);
    }

    private boolean isStocked(ShopHandle shopHandle, ItemDefinitionHandle itemDefinitionHandle) {

        ShopLineStruct[] shopLineStructs = shopHandle.getLines();

        for (int i = 0; i < shopLineStructs.length; i++)
            if (shopLineStructs[i].sells(itemDefinitionHandle))
                return true;

        return false;
    }

    // Uses \\

    private void tellUses(ItemDefinitionHandle itemDefinitionHandle, LoreTellingStruct loreTellingStruct) {

        listedNames.clear();

        for (int recipeID = EngineSetting.REGISTRY_RESERVED_ID + 1;
                recipeID < recipeManager.getRecipeIDCount() && listedNames.size() < LoreSetting.LORE_ITEM_LISTED_MAX;
                recipeID++) {

            RecipeHandle recipeHandle = recipeManager.getRecipeHandleFromRecipeID(recipeID);

            if (recipeHandle.hasProduct() && isNeeded(recipeHandle, itemDefinitionHandle))
                list(recipeHandle.getProduct().getDisplayName());
        }

        if (listedNames.isEmpty())
            return;

        StringBuilder stringBuilder = loreTellingStruct.beginFact(useAspectID).append(LoreSetting.LORE_ITEM_USED_FOR);

        for (int i = 0; i < listedNames.size(); i++) {
            LoreWordUtility.appendSeparator(stringBuilder, i, listedNames.size());
            LoreWordUtility.appendPlural(stringBuilder, listedNames.get(i));
        }

        stringBuilder.append(LoreSetting.LORE_FACT_CLOSE);
    }

    private boolean isNeeded(RecipeHandle recipeHandle, ItemDefinitionHandle itemDefinitionHandle) {

        RecipeMaterialStruct[] recipeMaterialStructs = recipeHandle.getMaterials();

        for (int i = 0; i < recipeMaterialStructs.length; i++)
            if (recipeMaterialStructs[i].names(itemDefinitionHandle))
                return true;

        return false;
    }
}
