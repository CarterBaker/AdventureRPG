package application.bootstrap.reputepipeline.repute;

import engine.root.StructPackage;

public class BountyRecordStruct extends StructPackage {

    /*
     * The reward a player has earned for an outlaw it felled and nobody has paid yet, as the world's saves keep it:
     * whose, for whom, and how much silver.
     */

    // Identity
    private final long playerIdentity;
    private final long outlawIdentity;

    // Reward
    private final int silver;

    // Constructor \\

    public BountyRecordStruct(long playerIdentity, long outlawIdentity, int silver) {

        // Identity
        this.playerIdentity = playerIdentity;
        this.outlawIdentity = outlawIdentity;

        // Reward
        this.silver = silver;
    }

    // Accessible \\

    public long getPlayerIdentity() {
        return playerIdentity;
    }

    public long getOutlawIdentity() {
        return outlawIdentity;
    }

    public int getSilver() {
        return silver;
    }
}
