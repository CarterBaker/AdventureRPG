package application.bootstrap.worldpipeline.biome;

import engine.root.StructPackage;

public class BiomeSpotStruct extends StructPackage {

    /*
     * What one spot of the ground belongs to, without the blending: the biome painted there, the map pixel that paints
     * it, and the probable biome patch the spot lies inside, the innermost one whose biome names its places, when it
     * lies inside any. A patch is known by its hash, the same on every visit.
     */

    // Map
    private BiomeHandle mapBiomeHandle;
    private int mapPixelX;
    private int mapPixelZ;

    // Patch
    private BiomeHandle patchBiomeHandle;
    private long patchHash;

    // Management \\

    public void setMap(BiomeHandle mapBiomeHandle, int mapPixelX, int mapPixelZ) {

        this.mapBiomeHandle = mapBiomeHandle;
        this.mapPixelX = mapPixelX;
        this.mapPixelZ = mapPixelZ;
        this.patchBiomeHandle = null;
    }

    public void setPatch(BiomeHandle patchBiomeHandle, long patchHash) {

        this.patchBiomeHandle = patchBiomeHandle;
        this.patchHash = patchHash;
    }

    // Accessible \\

    public BiomeHandle getMapBiome() {
        return mapBiomeHandle;
    }

    public int getMapPixelX() {
        return mapPixelX;
    }

    public int getMapPixelZ() {
        return mapPixelZ;
    }

    public boolean hasPatch() {
        return patchBiomeHandle != null;
    }

    public BiomeHandle getPatchBiome() {
        return patchBiomeHandle;
    }

    public long getPatchHash() {
        return patchHash;
    }
}
