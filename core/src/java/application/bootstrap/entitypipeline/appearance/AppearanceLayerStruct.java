package application.bootstrap.entitypipeline.appearance;

import application.bootstrap.geometrypipeline.skinnedbuffer.SkinnedLayerStruct;
import engine.root.StructPackage;

public class AppearanceLayerStruct extends StructPackage {

    /*
     * One painted layer of a race, as its "layers" list declares it: the name
     * the creator, saves and each gender's placement name it by, the race's
     * color it is painted in and the race's amount it shows as far as, both
     * by index, how it is drawn (SkinnedLayerStruct), and whether it is
     * hidden: a layer the race marks as adult is, unless
     * EntitySetting.APPEARANCE_ADULT_LAYERS_SHOWN says otherwise. Part of
     * AppearanceData.
     */

    // Identity
    private final String layerName;

    // Inputs
    private final int colorIndex;
    private final int detailIndex;

    // Drawing
    private final SkinnedLayerStruct skinnedLayerStruct;
    private final boolean hidden;

    // Constructor \\

    public AppearanceLayerStruct(
            String layerName,
            int colorIndex,
            int detailIndex,
            SkinnedLayerStruct skinnedLayerStruct,
            boolean hidden) {

        // Identity
        this.layerName = layerName;

        // Inputs
        this.colorIndex = colorIndex;
        this.detailIndex = detailIndex;

        // Drawing
        this.skinnedLayerStruct = skinnedLayerStruct;
        this.hidden = hidden;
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

    public boolean isHidden() {
        return hidden;
    }
}
