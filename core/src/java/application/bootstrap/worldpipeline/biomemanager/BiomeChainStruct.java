package application.bootstrap.worldpipeline.biomemanager;

import application.bootstrap.worldpipeline.biome.BiomeHandle;
import application.bootstrap.worldpipeline.biome.ProbablePatchStruct;
import engine.root.StructPackage;

class BiomeChainStruct extends StructPackage {

    /*
     * One step down a probable biome chain at one position: the patch the
     * biome at this depth fills, the absolute biome whose ground it stands on,
     * and the lake it belongs to when it or a biome above it holds still
     * water relative to its host. A lake is fixed by the outermost still-water
     * patch of the chain, so every still-water biome nested inside it joins
     * the same body at the same level. BiomeManager keeps one per depth in
     * its field scratch and reuses them, so walking a chain never allocates.
     */

    // Patch
    final ProbablePatchStruct probablePatchStruct = new ProbablePatchStruct();

    // Ground
    BiomeHandle baseBiomeHandle;

    // Lake
    boolean lake;
    long lakeHash;
    double lakeCenterX;
    double lakeCenterZ;
    int lakeOffsetBlocks;

    // Management \\

    void resetRoot(BiomeHandle mapBiomeHandle) {

        probablePatchStruct.reset();
        baseBiomeHandle = mapBiomeHandle;
        lake = false;
    }

    void linkBeneath(BiomeChainStruct parentBiomeChainStruct, BiomeHandle biomeHandle) {

        baseBiomeHandle = biomeHandle.isRelative() ? parentBiomeChainStruct.baseBiomeHandle : biomeHandle;

        if (parentBiomeChainStruct.lake) {
            lake = true;
            lakeHash = parentBiomeChainStruct.lakeHash;
            lakeCenterX = parentBiomeChainStruct.lakeCenterX;
            lakeCenterZ = parentBiomeChainStruct.lakeCenterZ;
            lakeOffsetBlocks = parentBiomeChainStruct.lakeOffsetBlocks;
            return;
        }

        lake = biomeHandle.hasRelativeStillWater();

        if (!lake)
            return;

        lakeHash = probablePatchStruct.getPatchHash();
        lakeCenterX = probablePatchStruct.getCenterX();
        lakeCenterZ = probablePatchStruct.getCenterZ();
        lakeOffsetBlocks = biomeHandle.getWaterLevelOffsetBlocks();
    }
}
