package application.bootstrap.kingdompipeline.economy;

import application.bootstrap.kingdompipeline.kingdom.KingdomAtlasStruct;
import engine.root.HandlePackage;

public class EconomyHandle extends HandlePackage {

    /*
     * Persistent reference to one loaded economy, owned by EconomyManager. weigh() says how well it suits a piece of
     * ground from what the ground measures, and resolvePriceScale() how many times its usual price a category of item
     * goes for where people live this way.
     */

    // Internal
    private EconomyData economyData;

    // Constructor \\

    public void constructor(EconomyData economyData) {

        // Internal
        this.economyData = economyData;
    }

    // Land \\

    public float weigh(KingdomAtlasStruct kingdomAtlasStruct, int province) {

        float suits = economyData.getSuits();

        for (int measure = 0; measure < LandMeasure.VALUES.length; measure++)
            suits += economyData.getLandShare(measure) * kingdomAtlasStruct.getMeasure(province, measure);

        return suits;
    }

    // Accessible \\

    public String getEconomyName() {
        return economyData.getEconomyName();
    }

    public short getEconomyID() {
        return economyData.getEconomyID();
    }

    public String getDisplayName() {
        return economyData.getDisplayName();
    }

    public String getTold() {
        return economyData.getTold();
    }

    public float getSwing() {
        return economyData.getSwing();
    }

    public float resolvePriceScale(short itemCategoryID) {
        return economyData.getPrices().find(itemCategoryID, 1f);
    }
}
