package application.bootstrap.worldpipeline.construct;

import engine.root.StructPackage;

public class ConstructPartStruct extends StructPackage {

    /*
     * One part of a construct that only some of its placements lay, as a
     * modular piece varies its props: the chance a placement lays it, and
     * the run of the construct's blocks, furnishings and spawns that are the
     * part's own, each from its first to before its last.
     */

    // Chance
    private final float chance;

    // Runs
    private final int firstBlock;
    private final int endBlock;
    private final int firstFurnishing;
    private final int endFurnishing;
    private final int firstSpawn;
    private final int endSpawn;

    // Constructor \\

    public ConstructPartStruct(
            float chance,
            int firstBlock,
            int endBlock,
            int firstFurnishing,
            int endFurnishing,
            int firstSpawn,
            int endSpawn) {

        // Chance
        this.chance = chance;

        // Runs
        this.firstBlock = firstBlock;
        this.endBlock = endBlock;
        this.firstFurnishing = firstFurnishing;
        this.endFurnishing = endFurnishing;
        this.firstSpawn = firstSpawn;
        this.endSpawn = endSpawn;
    }

    // Accessible \\

    public float getChance() {
        return chance;
    }

    public int getFirstBlock() {
        return firstBlock;
    }

    public int getEndBlock() {
        return endBlock;
    }

    public int getFirstFurnishing() {
        return firstFurnishing;
    }

    public int getEndFurnishing() {
        return endFurnishing;
    }

    public int getFirstSpawn() {
        return firstSpawn;
    }

    public int getEndSpawn() {
        return endSpawn;
    }
}
