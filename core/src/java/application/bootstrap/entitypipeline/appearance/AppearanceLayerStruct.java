package application.bootstrap.entitypipeline.appearance;

import application.bootstrap.geometrypipeline.skinnedbuffer.SkinnedLayerStruct;
import engine.root.StructPackage;

public class AppearanceLayerStruct extends StructPackage {

    /*
     * One painted layer of a race, as its "layers" list declares it: the name
     * the creator, saves and each gender's placement name it by, the race's
     * color it is painted in and the race's amount it shows as far as, both
     * by index, and how it is drawn (SkinnedLayerStruct). Part of
     * AppearanceData.
     */

    // Identity
    private final String layerName;

    // Inputs
    private final int colorIndex;
    private final int detailIndex;

    // Drawing
    private final SkinnedLayerStruct skinnedLayerStruct;

    // Constructor \\

    public AppearanceLayerStruct(
            String layerName,
            int colorIndex,
            int detailIndex,
            SkinnedLayerStruct skinnedLayerStruct) {

        // Identity
        this.layerName = layerName;

        // Inputs
        this.colorIndex = colorIndex;
        this.detailIndex = detailIndex;

        // Drawing
        this.skinnedLayerStruct = skinnedLayerStruct;
    }

    // Accessible \\

    public String getLayerName() {
        return layerName;
    }

    public int getColorIndex() {
        return colorIndex;
    }

    public int getDetailIndex() {
        return detailIndex;
    }

    public SkinnedLayerStruct getSkinnedLayerStruct() {
        return skinnedLayerStruct;
    }
}
