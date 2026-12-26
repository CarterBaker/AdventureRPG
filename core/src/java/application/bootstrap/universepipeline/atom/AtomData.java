package application.bootstrap.universepipeline.atom;

import engine.root.DataPackage;

public class AtomData extends DataPackage {

    /*
     * Immutable definition of one element: its name, the symbol it is written
     * by in a formula and how heavy its atoms are, in grams per mole. Owned by AtomHandle for the engine lifetime.
     */

    // Identity
    private final String atomName;
    private final short atomID;
    private final String symbol;

    // Matter
    private final float mass;

    // Constructor \\

    public AtomData(String atomName, short atomID, String symbol, float mass) {

        // Identity
        this.atomName = atomName;
        this.atomID = atomID;
        this.symbol = symbol;

        // Matter
        this.mass = mass;
    }

    // Accessible \\

    public String getAtomName() {
        return atomName;
    }

    public short getAtomID() {
        return atomID;
    }

    public String getSymbol() {
        return symbol;
    }

    public float getMass() {
        return mass;
    }
}
