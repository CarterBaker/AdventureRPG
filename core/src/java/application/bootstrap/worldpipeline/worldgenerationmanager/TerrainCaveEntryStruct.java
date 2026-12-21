package application.bootstrap.worldpipeline.worldgenerationmanager;

import engine.root.StructPackage;

class TerrainCaveEntryStruct extends StructPackage {

    /*
     * One cave biome a surface biome holds beneath it, resolved: the cave
     * biome's profile, the share of underground regions it claims, the band
     * of heights it lies in and how far below the ground it may reach.
     */

    // Blocks
    final TerrainCaveProfileStruct terrainCaveProfileStruct;
    final float chance;
    final int minHeightBlocks;
    final int maxHeightBlocks;
    final int maxDepthBlocks;

    TerrainCaveEntryStruct(
            TerrainCaveProfileStruct terrainCaveProfileStruct,
            float chance,
            int minHeightBlocks,
            int maxHeightBlocks,
            int maxDepthBlocks) {

        this.terrainCaveProfileStruct = terrainCaveProfileStruct;
        this.chance = chance;
        this.minHeightBlocks = minHeightBlocks;
        this.maxHeightBlocks = maxHeightBlocks;
        this.maxDepthBlocks = maxDepthBlocks;
    }

    // Accessible \\

    boolean reaches(int worldY, int groundHeight) {
        return worldY >= minHeightBlocks && worldY <= maxHeightBlocks && groundHeight - worldY <= maxDepthBlocks;
    }
}
