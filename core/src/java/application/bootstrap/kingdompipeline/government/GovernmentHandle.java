package application.bootstrap.kingdompipeline.government;

import application.bootstrap.kingdompipeline.KingdomSetting;
import application.bootstrap.worldpipeline.util.BiomeFieldUtility;
import engine.root.HandlePackage;

public class GovernmentHandle extends HandlePackage {

    /*
     * Persistent reference to one loaded form of government, owned by GovernmentManager. drawTax() draws what a house
     * that rules by it takes of everything sold, resolveFineScale() how many times its usual fine a crime costs under
     * it and resolveLeaning() how much it leans its land to an economy.
     */

    // Internal
    private GovernmentData governmentData;

    // Constructor \\

    public void constructor(GovernmentData governmentData) {

        // Internal
        this.governmentData = governmentData;
    }

    // Taxes \\

    public float drawTax(long seed) {
        return governmentData.getTaxMin() + (governmentData.getTaxMax() - governmentData.getTaxMin())
                * BiomeFieldUtility.hash01(seed ^ KingdomSetting.GOVERNMENT_TAX_SALT);
    }

    // Accessible \\

    public String getGovernmentName() {
        return governmentData.getGovernmentName();
    }

    public String getDisplayName() {
        return governmentData.getDisplayName();
    }

    public float getWeight() {
        return governmentData.getWeight();
    }

    public boolean isFree() {
        return governmentData.isFree();
    }

    public String getNamingName() {
        return governmentData.getNamingName();
    }

    public String getRulerNpcName() {
        return governmentData.getRulerNpcName();
    }

    public String getVassalNpcName() {
        return governmentData.getVassalNpcName();
    }

    public String getTold() {
        return governmentData.getTold();
    }

    public String getSuccession() {
        return governmentData.getSuccession();
    }

    public float getMight() {
        return governmentData.getMight();
    }

    public float getEase() {
        return governmentData.getEase();
    }

    public float resolveLeaning(short economyID) {
        return governmentData.getLeanings().find(economyID, 0f);
    }

    public float resolveFineScale(short crimeID) {
        return governmentData.getFines().find(crimeID, 1f);
    }
}
