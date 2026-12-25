package application.bootstrap.entitypipeline.feature;

import application.bootstrap.geometrypipeline.mesh.MeshHandle;
import application.bootstrap.geometrypipeline.skinnedbuffer.SkinnedVariantStruct;
import application.bootstrap.shaderpipeline.material.MaterialInstance;
import engine.root.DataPackage;

public class FeatureData extends DataPackage {

    /*
     * Immutable definition of one selectable modelled part: the slot it is
     * worn in, the rigged mesh drawn for it and the material it is drawn
     * with, null to take the body's. One not offered is never listed as a
     * choice: a hair style flattened to fit beneath a hat, which only the hat
     * shows. Owned by FeatureHandle in
     * FeatureManager's palette for the engine lifetime.
     */

    // Identity
    private final String featureName;
    private final short featureID;
    private final FeatureSlot featureSlot;
    private final boolean offered;

    // Content
    private final MeshHandle meshHandle;
    private final MaterialInstance materialInstance;
    private final SkinnedVariantStruct variantsSkinnedVariantStruct;

    // Constructor \\

    public FeatureData(
            String featureName,
            short featureID,
            FeatureSlot featureSlot,
            boolean offered,
            MeshHandle meshHandle,
            MaterialInstance materialInstance,
            SkinnedVariantStruct variantsSkinnedVariantStruct) {

        // Identity
        this.featureName = featureName;
        this.featureID = featureID;
        this.featureSlot = featureSlot;
        this.offered = offered;

        // Content
        this.meshHandle = meshHandle;
        this.materialInstance = materialInstance;
        this.variantsSkinnedVariantStruct = variantsSkinnedVariantStruct;
    }

    // Accessible \\

    public String getFeatureName() {
        return featureName;
    }

    public short getFeatureID() {
        return featureID;
    }

    public FeatureSlot getFeatureSlot() {
        return featureSlot;
    }

    public boolean isOffered() {
        return offered;
    }

    public MeshHandle getMeshHandle() {
        return meshHandle;
    }

    public boolean hasMaterial() {
        return materialInstance != null;
    }

    public MaterialInstance getMaterial() {
        return materialInstance;
    }

    public boolean hasVariants() {
        return variantsSkinnedVariantStruct != null;
    }

    public SkinnedVariantStruct getVariants() {
        return variantsSkinnedVariantStruct;
    }
}
