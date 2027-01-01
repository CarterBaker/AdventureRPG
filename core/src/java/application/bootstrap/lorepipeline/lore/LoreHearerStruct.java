package application.bootstrap.lorepipeline.lore;

import engine.root.StructPackage;

public class LoreHearerStruct extends StructPackage {

    /*
     * The being asked about something, as far as what it knows and would tell depends on it: who it is, its profession,
     * and how well it likes the one asking. Written over for every line asked.
     */

    // Identity
    private long identity;
    private short professionID;

    // Regard
    private float affinity;

    // Management \\

    public void set(long identity, short professionID, float affinity) {

        // Identity
        this.identity = identity;
        this.professionID = professionID;

        // Regard
        this.affinity = affinity;
    }

    // Accessible \\

    public long getIdentity() {
        return identity;
    }

    public short getProfessionID() {
        return professionID;
    }

    public float getAffinity() {
        return affinity;
    }
}
