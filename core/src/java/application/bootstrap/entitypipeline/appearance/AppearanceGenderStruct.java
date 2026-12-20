package application.bootstrap.entitypipeline.appearance;

import application.bootstrap.entitypipeline.feature.FeatureHandle;
import engine.root.StructPackage;

public class AppearanceGenderStruct extends StructPackage {

    /*
     * The look one gender starts with: the body it wears, by its index
     * among the race's body meshes, a value per shape slider (NaN keeps the
     * race's default), the range the player may slide each across (NaN
     * ends keep the slider's own, a gender's within it) and, for each slot
     * it names, the feature it wears there (null for none, so a gender can
     * go bald) and the variant of each worn feature it starts in; a slot it
     * does not name keeps the race's. Each gender may be its own mesh, so a
     * man and a woman are modelled apart and share the rig, the sliders and
     * the features.
     */

    // Body
    private final int bodyIndex;

    // Shapes
    private final float[] shapeValues;
    private final float[] shapeMins;
    private final float[] shapeMaxes;

    // Features
    private final FeatureHandle[] features;
    private final boolean[] namedFeatures;
    private final int[] featureVariants;

    // Constructor \\

    public AppearanceGenderStruct(
            int bodyIndex,
            float[] shapeValues,
            float[] shapeMins,
            float[] shapeMaxes,
            FeatureHandle[] features,
            boolean[] namedFeatures,
            int[] featureVariants) {

        // Body
        this.bodyIndex = bodyIndex;

        // Shapes
        this.shapeValues = shapeValues;
        this.shapeMins = shapeMins;
        this.shapeMaxes = shapeMaxes;

        // Features
        this.features = features;
        this.namedFeatures = namedFeatures;
        this.featureVariants = featureVariants;
    }

    // Accessible \\

    public int getBodyIndex() {
        return bodyIndex;
    }

    public float getShapeValue(int shapeIndex) {
        return shapeValues[shapeIndex];
    }

    public float getShapeMin(int shapeIndex) {
        return shapeMins[shapeIndex];
    }

    public float getShapeMax(int shapeIndex) {
        return shapeMaxes[shapeIndex];
    }

    public FeatureHandle getFeature(int slotIndex) {
        return features[slotIndex];
    }

    public boolean namesFeature(int slotIndex) {
        return namedFeatures[slotIndex];
    }

    public int getFeatureVariant(int slotIndex) {
        return featureVariants[slotIndex];
    }
}
