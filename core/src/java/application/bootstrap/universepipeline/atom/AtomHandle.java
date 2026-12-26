package application.bootstrap.universepipeline.atom;

import engine.root.HandlePackage;

public class AtomHandle extends HandlePackage {

    /*
     * Persistent reference to a loaded atom definition. Registered and owned
     * by AtomManager. Delegates all accessors through AtomData.
     */

    // Internal
    private AtomData atomData;

    // Constructor \\

    public void constructor(AtomData atomData) {

        // Internal
        this.atomData = atomData;
    }

    // Accessible \\

    public String getAtomName() {
        return atomData.getAtomName();
    }

    public short getAtomID() {
        return atomData.getAtomID();
    }

    public String getSymbol() {
        return atomData.getSymbol();
    }

    public float getMass() {
        return atomData.getMass();
    }
}
