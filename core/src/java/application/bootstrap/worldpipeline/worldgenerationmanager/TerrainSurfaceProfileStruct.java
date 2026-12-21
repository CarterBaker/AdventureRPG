package application.bootstrap.worldpipeline.worldgenerationmanager;

import application.bootstrap.worldpipeline.biome.BiomeHandle;
import application.bootstrap.worldpipeline.biome.BiomeVeinStruct;
import engine.root.StructPackage;

class TerrainSurfaceProfileStruct extends StructPackage {

    /*
     * One biome's dressing resolved against the block palette: the blocks it
     * lays on land, under water and on faces too steep to hold soil, the
     * slope those faces start at, the blocks its rivers lay on their bed,
     * their banks and the walls they cut, the coverage it lays over each of those
     * three with how many levels a column may fall short of it, its veins
     * with the IDs of the contents they set, the cave biomes it holds beneath
     * it, and the map colors distant terrain draws it with, its coverings
     * included. Built once per biome and revision by WorldGenerationManager
     * and shared by every thread.
     */

    // Block
    final BiomeHandle biomeHandle;
    final short surfaceBlockID;
    final short subsurfaceBlockID;
    final short underwaterBlockID;
    final short rockBlockID;
    final float rockSlope;
    final short riverBedBlockID;
    final short riverBankBlockID;
    final short riverWallBlockID;
    final short surfaceCoverage;
    final int surfaceCoverageVariance;
    final short underwaterCoverage;
    final int underwaterCoverageVariance;
    final short rockCoverage;
    final int rockCoverageVariance;
    final BiomeVeinStruct[] veins;
    final short[] veinContentIDs;
    final TerrainCaveEntryStruct[] caveEntries;
    final int surfaceTopColor;
    final int underwaterTopColor;
    final int underwaterSideColor;
    final int rockSideColor;

    TerrainSurfaceProfileStruct(
            BiomeHandle biomeHandle,
            short surfaceBlockID,
            short subsurfaceBlockID,
            short underwaterBlockID,
            short rockBlockID,
            float rockSlope,
            short riverBedBlockID,
            short riverBankBlockID,
            short riverWallBlockID,
            short surfaceCoverage,
            int surfaceCoverageVariance,
            short underwaterCoverage,
            int underwaterCoverageVariance,
            short rockCoverage,
            int rockCoverageVariance,
            BiomeVeinStruct[] veins,
            short[] veinContentIDs,
            TerrainCaveEntryStruct[] caveEntries,
            int surfaceTopColor,
            int underwaterTopColor,
            int underwaterSideColor,
            int rockSideColor) {

        this.biomeHandle = biomeHandle;
        this.surfaceBlockID = surfaceBlockID;
        this.subsurfaceBlockID = subsurfaceBlockID;
        this.underwaterBlockID = underwaterBlockID;
        this.rockBlockID = rockBlockID;
        this.rockSlope = rockSlope;
        this.riverBedBlockID = riverBedBlockID;
        this.riverBankBlockID = riverBankBlockID;
        this.riverWallBlockID = riverWallBlockID;
        this.surfaceCoverage = surfaceCoverage;
        this.surfaceCoverageVariance = surfaceCoverageVariance;
        this.underwaterCoverage = underwaterCoverage;
        this.underwaterCoverageVariance = underwaterCoverageVariance;
        this.rockCoverage = rockCoverage;
        this.rockCoverageVariance = rockCoverageVariance;
        this.veins = veins;
        this.veinContentIDs = veinContentIDs;
        this.caveEntries = caveEntries;
        this.surfaceTopColor = surfaceTopColor;
        this.underwaterTopColor = underwaterTopColor;
        this.underwaterSideColor = underwaterSideColor;
        this.rockSideColor = rockSideColor;
    }
}
