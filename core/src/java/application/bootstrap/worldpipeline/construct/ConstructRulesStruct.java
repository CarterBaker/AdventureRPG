package application.bootstrap.worldpipeline.construct;

import engine.root.StructPackage;
import it.unimi.dsi.fastutil.shorts.ShortOpenHashSet;

public class ConstructRulesStruct extends StructPackage {

    /*
     * Where a construct is appropriate, evaluated at its anchor column:
     * allowed biomes (empty allows all), dry or flooded ground or a cave
     * floor, the height range the ground or cave floor must lie in, and the
     * most it may vary across the footprint.
     */

    // Blocks
    private final ShortOpenHashSet biomeIDs;
    private final ConstructSurfaceType surfaceType;
    private final int minGroundHeightBlocks;
    private final int maxGroundHeightBlocks;
    private final int maxSlopeBlocks;
    private final boolean slopeLimited;

    // Constructor \\

    public ConstructRulesStruct(
            ShortOpenHashSet biomeIDs,
            ConstructSurfaceType surfaceType,
            int minGroundHeightBlocks,
            int maxGroundHeightBlocks,
            int maxSlopeBlocks,
            boolean slopeLimited) {

        this.biomeIDs = biomeIDs;
        this.surfaceType = surfaceType;
        this.minGroundHeightBlocks = minGroundHeightBlocks;
        this.maxGroundHeightBlocks = maxGroundHeightBlocks;
        this.maxSlopeBlocks = maxSlopeBlocks;
        this.slopeLimited = slopeLimited;
    }

    // Accessible \\

    public ShortOpenHashSet getBiomeIDs() {
        return biomeIDs;
    }

    public boolean hasBiomeRule() {
        return !biomeIDs.isEmpty();
    }

    public ConstructSurfaceType getSurfaceType() {
        return surfaceType;
    }

    public int getMinGroundHeightBlocks() {
        return minGroundHeightBlocks;
    }

    public int getMaxGroundHeightBlocks() {
        return maxGroundHeightBlocks;
    }

    public int getMaxSlopeBlocks() {
        return maxSlopeBlocks;
    }

    public boolean isSlopeLimited() {
        return slopeLimited;
    }
}
