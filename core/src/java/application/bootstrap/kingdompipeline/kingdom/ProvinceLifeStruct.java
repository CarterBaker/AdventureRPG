package application.bootstrap.kingdompipeline.kingdom;

import application.bootstrap.kingdompipeline.KingdomSetting;
import application.bootstrap.kingdompipeline.economy.EconomyHandle;
import engine.root.StructPackage;

public class ProvinceLifeStruct extends StructPackage {

    /*
     * How the people of one province live in one turn of the year: what most of them live by, the share of everything
     * sold that goes in taxes, how well off they are from nothing to one, and for how many years the land has been held
     * by whoever holds it now, as far back as that is still felt. Immutable; another turn makes another.
     */

    // Identity
    private final long turn;

    // Living
    private final EconomyHandle economyHandle;
    private final float tax;
    private final float prosperity;
    private final float heldYears;

    // Constructor \\

    public ProvinceLifeStruct(
            long turn,
            EconomyHandle economyHandle,
            float tax,
            float prosperity,
            float heldYears) {

        // Identity
        this.turn = turn;

        // Living
        this.economyHandle = economyHandle;
        this.tax = tax;
        this.prosperity = prosperity;
        this.heldYears = heldYears;
    }

    // Accessible \\

    public long getTurn() {
        return turn;
    }

    public EconomyHandle getEconomy() {
        return economyHandle;
    }

    public float getTax() {
        return tax;
    }

    public float getProsperity() {
        return prosperity;
    }

    public boolean isTakenLately() {
        return heldYears < KingdomSetting.LIFE_TAKEN_YEARS;
    }
}
