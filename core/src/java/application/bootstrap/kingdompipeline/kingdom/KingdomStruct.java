package application.bootstrap.kingdompipeline.kingdom;

import application.bootstrap.kingdompipeline.heraldry.ArmsStruct;
import engine.root.StructPackage;

public class KingdomStruct extends StructPackage {

    /*
     * One kingdom as it stands under the house that rules it: the province its crown sits in, which tells it from every
     * other on its globe, what it is called, the coat of arms its house bears and which of its houses that is.
     * Immutable; a new house makes a new one.
     */

    // Identity
    private final long capitalProvinceID;
    private final String kingdomName;

    // House
    private final ArmsStruct armsStruct;
    private final int house;

    // Constructor \\

    public KingdomStruct(long capitalProvinceID, String kingdomName, ArmsStruct armsStruct, int house) {

        // Identity
        this.capitalProvinceID = capitalProvinceID;
        this.kingdomName = kingdomName;

        // House
        this.armsStruct = armsStruct;
        this.house = house;
    }

    // Accessible \\

    public long getCapitalProvinceID() {
        return capitalProvinceID;
    }

    public String getKingdomName() {
        return kingdomName;
    }

    public ArmsStruct getArms() {
        return armsStruct;
    }

    public int getHouse() {
        return house;
    }
}
