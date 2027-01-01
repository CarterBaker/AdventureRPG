package application.bootstrap.reputepipeline.repute;

import engine.root.StructPackage;

public class RenownRecordStruct extends StructPackage {

    /*
     * What people talk of a player's deeds done about one place, as the world's saves keep it: whose, where, how much
     * of it there is, and the day of the last. Who has heard of it by now is never kept, as it follows from the place,
     * the day and how far word travels.
     */

    // Identity
    private final long playerIdentity;

    // Place
    private final double worldX;
    private final double worldZ;

    // Renown
    private double day;
    private float renown;

    // Constructor \\

    public RenownRecordStruct(long playerIdentity, double worldX, double worldZ, double day, float renown) {

        // Identity
        this.playerIdentity = playerIdentity;

        // Place
        this.worldX = worldX;
        this.worldZ = worldZ;

        // Renown
        this.day = day;
        this.renown = renown;
    }

    // Management \\

    public void add(double day, float kept, float renown) {

        this.renown = this.renown * kept + renown;
        this.day = day;
    }

    // Accessible \\

    public long getPlayerIdentity() {
        return playerIdentity;
    }

    public double getWorldX() {
        return worldX;
    }

    public double getWorldZ() {
        return worldZ;
    }

    public double getDay() {
        return day;
    }

    public float getRenown() {
        return renown;
    }
}
