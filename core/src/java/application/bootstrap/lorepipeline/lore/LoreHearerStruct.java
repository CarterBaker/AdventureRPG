package application.bootstrap.lorepipeline.lore;

import application.bootstrap.kingdompipeline.government.GovernmentHandle;
import engine.root.StructPackage;

public class LoreHearerStruct extends StructPackage {

    /*
     * The being asked about something, as far as what it knows and would tell depends on it: who it is, its profession,
     * how well it likes the one asking, and how the land it lives on is governed, nothing for one that lives nowhere.
     * Written over for every line asked.
     */

    // Identity
    private long identity;
    private short professionID;

    // Regard
    private float affinity;

    // Land
    private GovernmentHandle governmentHandle;

    // Management \\

    public void set(long identity, short professionID, float affinity, GovernmentHandle governmentHandle) {

        // Identity
        this.identity = identity;
        this.professionID = professionID;

        // Regard
        this.affinity = affinity;

        // Land
        this.governmentHandle = governmentHandle;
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

    public GovernmentHandle getGovernment() {
        return governmentHandle;
    }
}
