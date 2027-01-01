package application.bootstrap.lorepipeline.lore;

import application.bootstrap.lawpipeline.crime.CrimeHandle;
import engine.root.HandlePackage;

public class LoreHandle extends HandlePackage {

    /*
     * Runtime reference to a loaded piece of lore, delegating to its LoreData.
     */

    // Internal
    private LoreData loreData;

    // Constructor \\

    public void constructor(LoreData loreData) {
        this.loreData = loreData;
    }

    // Accessible \\

    public String getLoreName() {
        return loreData.getLoreName();
    }

    public short getLoreID() {
        return loreData.getLoreID();
    }

    public String[] getRaisedBy() {
        return loreData.getRaisedBy();
    }

    public boolean isKnownBy(short professionID) {
        return loreData.isKnownBy(professionID);
    }

    public CrimeHandle getCrimeHandle() {
        return loreData.getCrimeHandle();
    }

    public int getFactCount() {
        return loreData.getFactCount();
    }

    public short getFactAspectID(int fact) {
        return loreData.getFactAspectID(fact);
    }

    public String getFact(int fact) {
        return loreData.getFact(fact);
    }
}
