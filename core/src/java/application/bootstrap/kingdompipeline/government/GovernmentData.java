package application.bootstrap.kingdompipeline.government;

import application.bootstrap.progressionpipeline.util.ValueMapStruct;
import engine.root.DataPackage;

public class GovernmentData extends DataPackage {

    /*
     * Immutable record of one form of government: how likely a house rules by it, whether it is how land no kingdom
     * holds looks after itself, the naming its kingdoms are called by, the NPC that sits on a throne in its capital and
     * the one that sits on every other, how somebody who lives under it tells who decides and how power passes on, the
     * span its taxes are drawn from as shares of what is sold, how much might it gives a kingdom's claims, how much
     * better or worse it leaves people off, how many times its usual fine each crime costs and which economies it leans
     * its land to. Owned by GovernmentHandle for the engine lifetime.
     */

    // Identity
    private final String governmentName;
    private final String displayName;

    // Draw
    private final float weight;
    private final boolean free;

    // Rule
    private final String namingName;
    private final String rulerNpcName;
    private final String vassalNpcName;
    private final String told;
    private final String succession;

    // Taxes
    private final float taxMin;
    private final float taxMax;

    // Land
    private final float might;
    private final float ease;
    private final ValueMapStruct leaningsValueMapStruct;

    // Laws
    private final ValueMapStruct finesValueMapStruct;

    // Constructor \\

    public GovernmentData(
            String governmentName,
            String displayName,
            float weight,
            boolean free,
            String namingName,
            String rulerNpcName,
            String vassalNpcName,
            String told,
            String succession,
            float taxMin,
            float taxMax,
            float might,
            float ease,
            ValueMapStruct leaningsValueMapStruct,
            ValueMapStruct finesValueMapStruct) {

        // Identity
        this.governmentName = governmentName;
        this.displayName = displayName;

        // Draw
        this.weight = weight;
        this.free = free;

        // Rule
        this.namingName = namingName;
        this.rulerNpcName = rulerNpcName;
        this.vassalNpcName = vassalNpcName;
        this.told = told;
        this.succession = succession;

        // Taxes
        this.taxMin = taxMin;
        this.taxMax = taxMax;

        // Land
        this.might = might;
        this.ease = ease;
        this.leaningsValueMapStruct = leaningsValueMapStruct;

        // Laws
        this.finesValueMapStruct = finesValueMapStruct;
    }

    // Accessible \\

    public String getGovernmentName() {
        return governmentName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public float getWeight() {
        return weight;
    }

    public boolean isFree() {
        return free;
    }

    public String getNamingName() {
        return namingName;
    }

    public String getRulerNpcName() {
        return rulerNpcName;
    }

    public String getVassalNpcName() {
        return vassalNpcName;
    }

    public String getTold() {
        return told;
    }

    public String getSuccession() {
        return succession;
    }

    public float getTaxMin() {
        return taxMin;
    }

    public float getTaxMax() {
        return taxMax;
    }

    public float getMight() {
        return might;
    }

    public float getEase() {
        return ease;
    }

    public ValueMapStruct getLeanings() {
        return leaningsValueMapStruct;
    }

    public ValueMapStruct getFines() {
        return finesValueMapStruct;
    }
}
