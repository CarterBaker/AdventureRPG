package application.bootstrap.lorepipeline.lore;

import application.bootstrap.lawpipeline.crime.CrimeHandle;
import engine.root.DataPackage;

public class LoreData extends DataPackage {

    /*
     * Immutable lore loaded from ARPG: something people know of how the world works, told as facts, each answering one
     * aspect of it, and raised by the words a line speaks of it by. Only those of its professions know it, everybody
     * when it names none, and one about a crime carries the crime, whose own law is told with it.
     */

    // Identity
    private final String loreName;
    private final short loreID;
    private final String[] raisedBy;

    // Known By
    private final short[] professionIDs;

    // Facts
    private final CrimeHandle crimeHandle;
    private final short[] factAspectIDs;
    private final String[] facts;

    // Constructor \\

    public LoreData(
            String loreName,
            short loreID,
            String[] raisedBy,
            short[] professionIDs,
            CrimeHandle crimeHandle,
            short[] factAspectIDs,
            String[] facts) {

        // Identity
        this.loreName = loreName;
        this.loreID = loreID;
        this.raisedBy = raisedBy;

        // Known By
        this.professionIDs = professionIDs;

        // Facts
        this.crimeHandle = crimeHandle;
        this.factAspectIDs = factAspectIDs;
        this.facts = facts;
    }

    // Accessible \\

    public String getLoreName() {
        return loreName;
    }

    public short getLoreID() {
        return loreID;
    }

    public String[] getRaisedBy() {
        return raisedBy;
    }

    public boolean isKnownBy(short professionID) {

        for (int i = 0; i < professionIDs.length; i++)
            if (professionIDs[i] == professionID)
                return true;

        return professionIDs.length == 0;
    }

    public CrimeHandle getCrimeHandle() {
        return crimeHandle;
    }

    public int getFactCount() {
        return facts.length;
    }

    public short getFactAspectID(int fact) {
        return factAspectIDs[fact];
    }

    public String getFact(int fact) {
        return facts[fact];
    }
}
