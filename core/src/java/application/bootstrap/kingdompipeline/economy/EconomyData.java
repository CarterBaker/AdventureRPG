package application.bootstrap.kingdompipeline.economy;

import application.bootstrap.progressionpipeline.util.ValueMapStruct;
import engine.root.DataPackage;

public class EconomyData extends DataPackage {

    /*
     * Immutable record of one way the people of a province live: what it is called, how somebody who lives there tells
     * of it, how well it suits any ground and how much more or less each measure of the land adds, how hard good and
     * bad years are felt and by how much it makes each category of item dearer or cheaper. Owned by EconomyHandle for
     * the engine lifetime.
     */

    // Identity
    private final String economyName;
    private final short economyID;

    // Presentation
    private final String displayName;
    private final String told;

    // Land
    private final float suits;
    private final float[] landShares;

    // Years
    private final float swing;

    // Prices
    private final ValueMapStruct pricesValueMapStruct;

    // Constructor \\

    public EconomyData(
            String economyName,
            short economyID,
            String displayName,
            String told,
            float suits,
            float[] landShares,
            float swing,
            ValueMapStruct pricesValueMapStruct) {

        // Identity
        this.economyName = economyName;
        this.economyID = economyID;

        // Presentation
        this.displayName = displayName;
        this.told = told;

        // Land
        this.suits = suits;
        this.landShares = landShares;

        // Years
        this.swing = swing;

        // Prices
        this.pricesValueMapStruct = pricesValueMapStruct;
    }

    // Accessible \\

    public String getEconomyName() {
        return economyName;
    }

    public short getEconomyID() {
        return economyID;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getTold() {
        return told;
    }

    public float getSuits() {
        return suits;
    }

    public float getLandShare(int measure) {
        return landShares[measure];
    }

    public float getSwing() {
        return swing;
    }

    public ValueMapStruct getPrices() {
        return pricesValueMapStruct;
    }
}
