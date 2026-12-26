package application.bootstrap.rankpipeline.holding;

import engine.root.StructPackage;

public class HoldingRecordStruct extends StructPackage {

    /*
     * One thing of the world a player owns, as the world's saves keep it: who owns it, the place it goes by, which is
     * the building of a shop and the seat a piece of land answers to, whether it is land, the middle of it in world
     * blocks and how far it runs from there each way, what was paid for it, and the day its takings were last handed
     * over.
     */

    // Identity
    private final long ownerIdentity;
    private final long placeIdentity;
    private final boolean land;

    // Ground
    private final double worldX;
    private final double worldZ;
    private final double reachBlocks;

    // Takings
    private final int price;
    private double collectedDay;

    // Constructor \\

    public HoldingRecordStruct(
            long ownerIdentity,
            long placeIdentity,
            boolean land,
            double worldX,
            double worldZ,
            double reachBlocks,
            int price,
            double collectedDay) {

        // Identity
        this.ownerIdentity = ownerIdentity;
        this.placeIdentity = placeIdentity;
        this.land = land;

        // Ground
        this.worldX = worldX;
        this.worldZ = worldZ;
        this.reachBlocks = reachBlocks;

        // Takings
        this.price = price;
        this.collectedDay = collectedDay;
    }

    // Accessible \\

    public long getOwnerIdentity() {
        return ownerIdentity;
    }

    public long getPlaceIdentity() {
        return placeIdentity;
    }

    public boolean isLand() {
        return land;
    }

    public double getWorldX() {
        return worldX;
    }

    public double getWorldZ() {
        return worldZ;
    }

    public double getReachBlocks() {
        return reachBlocks;
    }

    public int getPrice() {
        return price;
    }

    public double getCollectedDay() {
        return collectedDay;
    }

    public void setCollectedDay(double collectedDay) {
        this.collectedDay = collectedDay;
    }
}
