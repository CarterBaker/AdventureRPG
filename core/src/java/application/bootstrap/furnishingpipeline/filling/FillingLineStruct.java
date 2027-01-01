package application.bootstrap.furnishingpipeline.filling;

import engine.root.StructPackage;

public class FillingLineStruct extends StructPackage {

    /*
     * One line of a filling: the furnishing table its things are drawn from, the kind of surface it lays them on, every
     * kind when it names none, how it arranges them and in how many rows, the chance a surface gets any and the least
     * and most it gets, the gap left between them, whether each is turned at random, and the days after which others
     * lie there instead, none when the same ones lie there for good.
     */

    // Table
    private final short furnishingID;

    // Surface
    private final String surfaceKind;

    // Arrangement
    private final FillingArrangement arrangement;
    private final int rows;
    private final int gap;
    private final boolean turned;

    // Count
    private final float chance;
    private final int minCount;
    private final int maxCount;

    // Renewal
    private final float renewsDays;

    // Constructor \\

    public FillingLineStruct(
            short furnishingID,
            String surfaceKind,
            FillingArrangement arrangement,
            int rows,
            int gap,
            boolean turned,
            float chance,
            int minCount,
            int maxCount,
            float renewsDays) {

        // Table
        this.furnishingID = furnishingID;

        // Surface
        this.surfaceKind = surfaceKind;

        // Arrangement
        this.arrangement = arrangement;
        this.rows = rows;
        this.gap = gap;
        this.turned = turned;

        // Count
        this.chance = chance;
        this.minCount = minCount;
        this.maxCount = maxCount;

        // Renewal
        this.renewsDays = renewsDays;
    }

    // Accessible \\

    public short getFurnishingID() {
        return furnishingID;
    }

    public boolean goesOn(String kind) {
        return surfaceKind.isEmpty() || surfaceKind.equals(kind);
    }

    public FillingArrangement getArrangement() {
        return arrangement;
    }

    public int getRows() {
        return rows;
    }

    public int getGap() {
        return gap;
    }

    public boolean isTurned() {
        return turned;
    }

    public float getChance() {
        return chance;
    }

    public int getMinCount() {
        return minCount;
    }

    public int getMaxCount() {
        return maxCount;
    }

    public boolean renews() {
        return renewsDays > 0f;
    }

    public float getRenewsDays() {
        return renewsDays;
    }
}
