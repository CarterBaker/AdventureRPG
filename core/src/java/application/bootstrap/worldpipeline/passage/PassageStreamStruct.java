package application.bootstrap.worldpipeline.passage;

import engine.root.StructPackage;

public class PassageStreamStruct extends StructPackage {

    /*
     * The water a passage open to the sky carries down its floor, from its "stream": the liquid, how wide and deep
     * it runs, how wide the pool it ends in is, and how far off it may be led from a river or lake.
     */

    // Stream
    private final short liquidBlockID;
    private final int widthBlocks;
    private final int depthBlocks;

    // Ends
    private final int poolRadiusBlocks;
    private final int sourceReachBlocks;

    // Constructor \\

    public PassageStreamStruct(
            short liquidBlockID,
            int widthBlocks,
            int depthBlocks,
            int poolRadiusBlocks,
            int sourceReachBlocks) {

        // Stream
        this.liquidBlockID = liquidBlockID;
        this.widthBlocks = widthBlocks;
        this.depthBlocks = depthBlocks;

        // Ends
        this.poolRadiusBlocks = poolRadiusBlocks;
        this.sourceReachBlocks = sourceReachBlocks;
    }

    // Accessible \\

    public short getLiquidBlockID() {
        return liquidBlockID;
    }

    public int getWidthBlocks() {
        return widthBlocks;
    }

    public int getDepthBlocks() {
        return depthBlocks;
    }

    public int getPoolRadiusBlocks() {
        return poolRadiusBlocks;
    }

    public int getSourceReachBlocks() {
        return sourceReachBlocks;
    }
}
