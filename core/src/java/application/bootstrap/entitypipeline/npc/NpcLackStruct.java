package application.bootstrap.entitypipeline.npc;

import application.bootstrap.entitypipeline.possession.PossessionHandle;
import engine.root.StructPackage;

public class NpcLackStruct extends StructPackage {

    /*
     * A thing a household wants and does not have, as NpcManager works it out from the home's ledger: the kind of
     * thing, the identity the household's one of it is known by, and the day the household comes by it on its own,
     * never when it stays without. Scratch, refilled for every household asked about.
     */

    // Lack
    private PossessionHandle possessionHandle;
    private long identity;
    private double comeDay;

    // Management \\

    public void set(PossessionHandle possessionHandle, long identity, double comeDay) {

        this.possessionHandle = possessionHandle;
        this.identity = identity;
        this.comeDay = comeDay;
    }

    // Accessible \\

    public PossessionHandle getPossessionHandle() {
        return possessionHandle;
    }

    public long getIdentity() {
        return identity;
    }

    public double getComeDay() {
        return comeDay;
    }
}
