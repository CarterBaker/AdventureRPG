package application.bootstrap.worldpipeline.biome;

import application.bootstrap.worldpipeline.WorldSetting;
import engine.root.StructPackage;

public class BiomeRidgeStruct extends StructPackage {

    /*
     * The ridged layer a biome raises along its high ground: how many blocks
     * its sharp, branching spines and gullies add, and how far apart they run.
     * NONE adds nothing.
     */

    // Defaults
    public static final BiomeRidgeStruct NONE = new BiomeRidgeStruct(
            0f, WorldSetting.DEFAULT_BIOME_RIDGE_WAVELENGTH_BLOCKS);

    // Blocks
    private final float amplitudeBlocks;
    private final float wavelengthBlocks;

    public BiomeRidgeStruct(float amplitudeBlocks, float wavelengthBlocks) {

        this.amplitudeBlocks = amplitudeBlocks;
        this.wavelengthBlocks = wavelengthBlocks;
    }

    // Accessible \\

    public float getAmplitudeBlocks() {
        return amplitudeBlocks;
    }

    public float getWavelengthBlocks() {
        return wavelengthBlocks;
    }
}
