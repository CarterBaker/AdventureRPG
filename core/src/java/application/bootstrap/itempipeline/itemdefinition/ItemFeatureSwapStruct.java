package application.bootstrap.itempipeline.itemdefinition;

import application.bootstrap.entitypipeline.feature.FeatureHandle;
import application.bootstrap.entitypipeline.feature.FeatureSlot;
import engine.root.StructPackage;
import it.unimi.dsi.fastutil.objects.Reference2ReferenceOpenHashMap;

public class ItemFeatureSwapStruct extends StructPackage {

    /*
     * What becomes of one slot's feature while an item is worn, as a helmet turns each hair style into the one that
     * fits beneath it: the feature every listed one becomes, none leaving it off, and the one any other becomes, so a
     * style the item has never heard of still fits; without one, any other stays as it is. The character's own
     * feature is never changed, only what is shown for it.
     */

    // Identity
    private final FeatureSlot featureSlot;

    // Swaps
    private final Reference2ReferenceOpenHashMap<FeatureHandle, FeatureHandle> featureHandle2ShownFeatureHandle;
    private final FeatureHandle otherwiseFeatureHandle;

    // Constructor \\

    public ItemFeatureSwapStruct(
            FeatureSlot featureSlot,
            Reference2ReferenceOpenHashMap<FeatureHandle, FeatureHandle> featureHandle2ShownFeatureHandle,
            FeatureHandle otherwiseFeatureHandle) {

        // Identity
        this.featureSlot = featureSlot;

        // Swaps
        this.featureHandle2ShownFeatureHandle = featureHandle2ShownFeatureHandle;
        this.otherwiseFeatureHandle = otherwiseFeatureHandle;
    }

    // Accessible \\

    public FeatureSlot getFeatureSlot() {
        return featureSlot;
    }

    public FeatureHandle getShownFeature(FeatureHandle featureHandle) {
        return featureHandle2ShownFeatureHandle.getOrDefault(
                featureHandle, otherwiseFeatureHandle != null ? otherwiseFeatureHandle : featureHandle);
    }
}
