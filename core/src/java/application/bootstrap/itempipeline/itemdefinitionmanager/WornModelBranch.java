package application.bootstrap.itempipeline.itemdefinitionmanager;

import application.bootstrap.entitypipeline.feature.FeatureHandle;
import application.bootstrap.entitypipeline.feature.FeatureSlot;
import application.bootstrap.entitypipeline.featuremanager.FeatureManager;
import application.bootstrap.geometrypipeline.mesh.MeshHandle;
import application.bootstrap.geometrypipeline.meshmanager.MeshManager;
import application.bootstrap.geometrypipeline.rig.RigHandle;
import application.bootstrap.geometrypipeline.skinnedbuffer.SkinnedBoneMaskStruct;
import application.bootstrap.geometrypipeline.skinnedbuffer.SkinnedMaskMode;
import application.bootstrap.itempipeline.ItemSetting;
import application.bootstrap.itempipeline.fit.FitHandle;
import application.bootstrap.itempipeline.itemdefinition.EquipmentSide;
import application.bootstrap.itempipeline.itemdefinition.ItemFeatureSwapStruct;
import application.bootstrap.itempipeline.itemdefinition.ItemWornModelStruct;
import application.bootstrap.progressionpipeline.gendermanager.GenderManager;
import application.bootstrap.shaderpipeline.material.MaterialInstance;
import application.bootstrap.shaderpipeline.materialmanager.MaterialManager;
import engine.root.BranchPackage;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.Reference2ReferenceOpenHashMap;

class WornModelBranch extends BranchPackage {

    /*
     * Reads the models an item is worn as from its "worn" list, the way outfit pieces are skinned to the skeleton of
     * the body that wears them: each names a rigged "mesh" skinned to a rig, the "gender" whose body it is fitted to
     * (none for every gender on that rig), the "side" it is worn on (none for either), the "material" it is drawn with
     * (the body's when it names none, else its own clone) and the body bones it "hides" beneath it. The item's
     * "feature_swaps" say, once for all its worn models, what each feature becomes while it is worn: for one "slot" a
     * list of the styles "from" which are shown as the one they turn "to", none leaving the feature off, and the one
     * every other style is shown as "otherwise", none leaving it as it is. Only an item whose fit bends with the body
     * takes worn models, and no two may fit the same rig, gender and side, so which one a character wears is never
     * ambiguous.
     */

    // Internal
    private MeshManager meshManager;
    private MaterialManager materialManager;
    private GenderManager genderManager;
    private FeatureManager featureManager;

    // Internal \\

    @Override
    protected void get() {

        this.meshManager = get(MeshManager.class);
        this.materialManager = get(MaterialManager.class);
        this.genderManager = get(GenderManager.class);
        this.featureManager = get(FeatureManager.class);
    }

    // Parse \\

    ObjectArrayList<ItemWornModelStruct> parse(
            ArpgObjectStruct itemArpg,
            FitHandle fitHandle,
            String itemName) {

        ObjectArrayList<ItemWornModelStruct> wornModels = new ObjectArrayList<>();

        if (!ArpgUtility.hasArray(itemArpg, ItemSetting.ITEM_WORN_FIELD))
            return wornModels;

        if (fitHandle == null || !fitHandle.isWorn())
            throwException("Item '" + itemName + "' names worn models but its fit does not bend with the body — only "
                    + "an item of a worn fit is drawn as a worn model; anything fixed to a point keeps its own model.");

        ArpgArrayStruct wornArray = itemArpg.getAsArray(ItemSetting.ITEM_WORN_FIELD);
        ItemFeatureSwapStruct[] featureSwaps = parseFeatureSwaps(itemArpg, itemName);

        for (int i = 0; i < wornArray.size(); i++) {

            ItemWornModelStruct itemWornModelStruct = parseWornModel(
                    wornArray.get(i).getAsObject(), featureSwaps, itemName);

            if (findFit(wornModels, itemWornModelStruct) != null)
                throwException("Item '" + itemName + "' names two worn models for the rig \""
                        + itemWornModelStruct.getWearerRig().getRigName()
                        + "\" and the same gender and side — each rig, gender and side is worn as one model.");

            wornModels.add(itemWornModelStruct);
        }

        return wornModels;
    }

    private ItemFeatureSwapStruct[] parseFeatureSwaps(ArpgObjectStruct itemArpg, String itemName) {

        if (!ArpgUtility.hasArray(itemArpg, ItemSetting.WORN_MODEL_KEY_FEATURE_SWAPS))
            return new ItemFeatureSwapStruct[0];

        ArpgArrayStruct slotsArray = itemArpg.getAsArray(ItemSetting.WORN_MODEL_KEY_FEATURE_SWAPS);
        ItemFeatureSwapStruct[] featureSwaps = new ItemFeatureSwapStruct[slotsArray.size()];

        for (int i = 0; i < featureSwaps.length; i++)
            featureSwaps[i] = parseFeatureSwap(slotsArray.get(i).getAsObject(), itemName);

        return featureSwaps;
    }

    private ItemFeatureSwapStruct parseFeatureSwap(ArpgObjectStruct slotArpg, String itemName) {

        FeatureSlot featureSlot = ArpgUtility.toEnum(
                ArpgUtility.validateString(slotArpg, ItemSetting.FEATURE_SWAP_KEY_SLOT), FeatureSlot.class);
        Reference2ReferenceOpenHashMap<FeatureHandle, FeatureHandle> featureHandle2ShownFeatureHandle =
                new Reference2ReferenceOpenHashMap<>();

        if (ArpgUtility.hasArray(slotArpg, ItemSetting.FEATURE_SWAP_KEY_SWAPS))
            parseSwaps(slotArpg.getAsArray(ItemSetting.FEATURE_SWAP_KEY_SWAPS), featureSlot,
                    featureHandle2ShownFeatureHandle, itemName);

        return new ItemFeatureSwapStruct(
                featureSlot,
                featureHandle2ShownFeatureHandle,
                resolveFeature(slotArpg, ItemSetting.FEATURE_SWAP_KEY_OTHERWISE, featureSlot, itemName));
    }

    private void parseSwaps(
            ArpgArrayStruct swapsArray,
            FeatureSlot featureSlot,
            Reference2ReferenceOpenHashMap<FeatureHandle, FeatureHandle> featureHandle2ShownFeatureHandle,
            String itemName) {
        for (int i = 0; i < swapsArray.size(); i++) {

            ArpgObjectStruct swapArpg = swapsArray.get(i).getAsObject();
            ArpgArrayStruct fromArray = swapArpg.getAsArray(ItemSetting.FEATURE_SWAP_KEY_FROM);
            FeatureHandle shownFeatureHandle = resolveFeature(
                    swapArpg, ItemSetting.FEATURE_SWAP_KEY_TO, featureSlot, itemName);

            for (int j = 0; j < fromArray.size(); j++) {

                FeatureHandle featureHandle = resolveFeature(fromArray.get(j).getAsString(), featureSlot, itemName);

                if (featureHandle2ShownFeatureHandle.containsKey(featureHandle))
                    throwException("Item '" + itemName + "' swaps the feature \"" + featureHandle.getFeatureName()
                            + "\" twice — each style becomes one other while the item is worn.");

                featureHandle2ShownFeatureHandle.put(featureHandle, shownFeatureHandle);
            }
        }
    }

    private FeatureHandle resolveFeature(
            ArpgObjectStruct arpg,
            String key,
            FeatureSlot featureSlot,
            String itemName) {

        String featureName = ArpgUtility.getString(arpg, key, ItemSetting.FEATURE_SWAP_NONE);

        return featureName.isEmpty() ? null : resolveFeature(featureName, featureSlot, itemName);
    }

    private FeatureHandle resolveFeature(String featureName, FeatureSlot featureSlot, String itemName) {

        FeatureHandle featureHandle = featureManager.getFeatureHandleFromFeatureName(featureName);

        if (featureHandle.getFeatureSlot() != featureSlot)
            throwException("Item '" + itemName + "' swaps the feature \"" + featureName + "\" in the slot "
                    + featureSlot + ", but it is worn in " + featureHandle.getFeatureSlot() + ".");

        return featureHandle;
    }

    private ItemWornModelStruct parseWornModel(
            ArpgObjectStruct wornArpg,
            ItemFeatureSwapStruct[] featureSwaps,
            String itemName) {

        String meshName = ArpgUtility.validateString(wornArpg, ItemSetting.WORN_MODEL_KEY_MESH);
        MeshHandle meshHandle = meshManager.getMeshHandleFromMeshName(meshName);

        if (!meshHandle.hasRig())
            throwException("Item '" + itemName + "' is worn as the mesh \"" + meshName
                    + "\", which has no rig — a worn model is skinned onto the rig of the body wearing it.");

        SkinnedBoneMaskStruct skinnedBoneMaskStruct = new SkinnedBoneMaskStruct();
        RigHandle rigHandle = meshHandle.getRigHandle();
        boolean covers = parseCoveredBones(
                wornArpg, rigHandle.isFollower() ? rigHandle.getLeaderRig() : rigHandle, skinnedBoneMaskStruct,
                itemName);

        return new ItemWornModelStruct(
                meshHandle,
                parseMaterial(wornArpg),
                parseGender(wornArpg),
                ArpgUtility.getEnum(wornArpg, ItemSetting.WORN_MODEL_KEY_SIDE, EquipmentSide.class, EquipmentSide.NONE),
                skinnedBoneMaskStruct,
                covers,
                featureSwaps);
    }

    private short parseGender(ArpgObjectStruct wornArpg) {

        String genderName = ArpgUtility.getString(wornArpg, ItemSetting.WORN_MODEL_KEY_GENDER,
                ItemSetting.ITEM_WORN_GENDER_NONE);

        return genderName.isEmpty()
                ? ItemSetting.ITEM_WORN_GENDER_ANY
                : genderManager.getGenderIDFromGenderName(genderName);
    }

    private MaterialInstance parseMaterial(ArpgObjectStruct wornArpg) {

        String materialName = ArpgUtility.getString(wornArpg, ItemSetting.WORN_MODEL_KEY_MATERIAL,
                ItemSetting.ITEM_WORN_MATERIAL_BODY);

        return materialName.isEmpty() ? null : materialManager.cloneMaterial(materialName);
    }

    private boolean parseCoveredBones(
            ArpgObjectStruct wornArpg,
            RigHandle rigHandle,
            SkinnedBoneMaskStruct skinnedBoneMaskStruct,
            String itemName) {

        skinnedBoneMaskStruct.setMode(SkinnedMaskMode.HIDE);

        if (!ArpgUtility.hasArray(wornArpg, ItemSetting.WORN_MODEL_KEY_HIDES))
            return false;

        ArpgArrayStruct hidesArray = wornArpg.getAsArray(ItemSetting.WORN_MODEL_KEY_HIDES);

        for (int i = 0; i < hidesArray.size(); i++) {

            String boneName = hidesArray.get(i).getAsString();

            if (!rigHandle.hasBone(boneName))
                throwException("Item '" + itemName + "' hides the bone \"" + boneName + "\", which the rig \""
                        + rigHandle.getRigName() + "\" of its worn model does not have.");

            skinnedBoneMaskStruct.addBone(rigHandle.getBoneIndex(boneName));
        }

        return hidesArray.size() > 0;
    }

    // Utility \\

    private static ItemWornModelStruct findFit(
            ObjectArrayList<ItemWornModelStruct> wornModels,
            ItemWornModelStruct itemWornModelStruct) {

        for (int i = 0; i < wornModels.size(); i++)
            if (wornModels.get(i).fits(itemWornModelStruct.getWearerRig())
                    && wornModels.get(i).isFittedTo(itemWornModelStruct.getGenderID())
                    && wornModels.get(i).isOnSide(itemWornModelStruct.getEquipmentSide()))
                return wornModels.get(i);

        return null;
    }
}
