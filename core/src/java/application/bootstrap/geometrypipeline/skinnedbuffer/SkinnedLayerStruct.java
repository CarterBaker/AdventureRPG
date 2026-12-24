package application.bootstrap.geometrypipeline.skinnedbuffer;

import engine.root.StructPackage;

public class SkinnedLayerStruct extends StructPackage {

    /*
     * How one painted layer of a skinned character is drawn, whatever it is
     * called: where its pattern comes from, how it meets the skin, the
     * channel of the body's mask texture that limits it (none for a layer
     * shown everywhere its pattern reaches), and for spots their cells per
     * unit of the bind-pose surface, how many of them hold a spot at full
     * amount and how strongly a spot shows. Immutable once built.
     */

    // Pattern
    private final SkinnedLayerSource skinnedLayerSource;
    private final SkinnedLayerBlend skinnedLayerBlend;
    private final int maskChannel;

    // Spots
    private final float cells;
    private final float density;
    private final float strength;

    // Constructor \\

    public SkinnedLayerStruct(
            SkinnedLayerSource skinnedLayerSource,
            SkinnedLayerBlend skinnedLayerBlend,
            int maskChannel,
            float cells,
            float density,
            float strength) {

        // Pattern
        this.skinnedLayerSource = skinnedLayerSource;
        this.skinnedLayerBlend = skinnedLayerBlend;
        this.maskChannel = maskChannel;

        // Spots
        this.cells = cells;
        this.density = density;
        this.strength = strength;
    }

    // Accessible \\

    public SkinnedLayerSource getSkinnedLayerSource() {
        return skinnedLayerSource;
    }

    public SkinnedLayerBlend getSkinnedLayerBlend() {
        return skinnedLayerBlend;
    }

    public int getMaskChannel() {
        return maskChannel;
    }

    public float getCells() {
        return cells;
    }

    public float getDensity() {
        return density;
    }

    public float getStrength() {
        return strength;
    }
}
