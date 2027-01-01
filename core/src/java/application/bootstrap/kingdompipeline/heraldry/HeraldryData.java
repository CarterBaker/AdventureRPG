package application.bootstrap.kingdompipeline.heraldry;

import engine.root.DataPackage;

public class HeraldryData extends DataPackage {

    /*
     * Immutable heraldry loaded from ARPG: the metals and the colors a coat of arms is painted in, the shapes its
     * ground is divided by and the figures it bears. Owned by HeraldryHandle for the engine lifetime.
     */

    // Identity
    private final String heraldryName;

    // Lists
    private final HeraldryListStruct metalHeraldryListStruct;
    private final HeraldryListStruct colorHeraldryListStruct;
    private final HeraldryListStruct divisionHeraldryListStruct;
    private final HeraldryListStruct chargeHeraldryListStruct;

    // Constructor \\

    public HeraldryData(
            String heraldryName,
            HeraldryListStruct metalHeraldryListStruct,
            HeraldryListStruct colorHeraldryListStruct,
            HeraldryListStruct divisionHeraldryListStruct,
            HeraldryListStruct chargeHeraldryListStruct) {

        // Identity
        this.heraldryName = heraldryName;

        // Lists
        this.metalHeraldryListStruct = metalHeraldryListStruct;
        this.colorHeraldryListStruct = colorHeraldryListStruct;
        this.divisionHeraldryListStruct = divisionHeraldryListStruct;
        this.chargeHeraldryListStruct = chargeHeraldryListStruct;
    }

    // Accessible \\

    public String getHeraldryName() {
        return heraldryName;
    }

    public HeraldryListStruct getMetals() {
        return metalHeraldryListStruct;
    }

    public HeraldryListStruct getColors() {
        return colorHeraldryListStruct;
    }

    public HeraldryListStruct getDivisions() {
        return divisionHeraldryListStruct;
    }

    public HeraldryListStruct getCharges() {
        return chargeHeraldryListStruct;
    }
}
