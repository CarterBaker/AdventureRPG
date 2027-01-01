package application.bootstrap.entitypipeline.appearance;

import java.util.Arrays;

import application.bootstrap.animationpipeline.animation.AnimationClipHandle;
import application.bootstrap.animationpipeline.animation.AnimationClipUtility;
import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.entitypipeline.animationtree.AnimationFollowerStruct;
import application.bootstrap.entitypipeline.animationtree.AnimationStateHandle;
import application.bootstrap.entitypipeline.feature.FeatureHandle;
import application.bootstrap.entitypipeline.feature.FeatureSlot;
import application.bootstrap.entitypipeline.inventory.EquipmentBoxStruct;
import application.bootstrap.entitypipeline.inventory.InventoryHandle;
import application.bootstrap.entitypipeline.race.RaceGenderStruct;
import application.bootstrap.geometrypipeline.mesh.MeshHandle;
import application.bootstrap.geometrypipeline.rig.RigHandle;
import application.bootstrap.geometrypipeline.rig.RigSpringChainStruct;
import application.bootstrap.geometrypipeline.skinnedbuffer.SkinnedAppearanceStruct;
import application.bootstrap.geometrypipeline.skinnedbuffer.SkinnedBoneMaskStruct;
import application.bootstrap.geometrypipeline.skinnedbuffer.SkinnedInput;
import application.bootstrap.geometrypipeline.skinnedbuffer.SkinnedMaskMode;
import application.bootstrap.geometrypipeline.skinnedbuffer.SkinnedTileSwapStruct;
import application.bootstrap.itempipeline.item.ItemInstance;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import application.bootstrap.itempipeline.itemdefinition.ItemFeatureSwapStruct;
import application.bootstrap.itempipeline.itemdefinition.ItemWornModelStruct;
import application.bootstrap.worldpipeline.util.BiomeFieldUtility;
import engine.graphics.color.Color;
import engine.root.EngineSetting;
import engine.root.HandlePackage;
import engine.util.mathematics.matrices.Matrix4;
import engine.util.mathematics.vectors.Vector3;

public class AppearanceHandle extends HandlePackage {

    /*
     * Per-entity appearance: the body its gender wears, its colors and amounts (the race's, by index), shape slider
     * values, worn features, the style each image layer is painted in, body build and head shape. Seeded from the race
     * and edited in place. Slider values are kept as the weights of the body's morphs, beside the weights of the morphs
     * the face's expressions play — each expression a clip of face bones and morph curves at a phase and a level,
     * fading toward the level asked of it, the blink playing by itself once in an interval of its own while the face is
     * animated, its bones laid on the pose as its face layer — and as the moves, turns and scales of the bones they
     * drive, each bone slider taking every control's push along its curve on top of its own value. applyProportions()
     * is the one path that writes bone proportions and shaping and re-poses the entity, writeAppearance() the one path
     * that hands the lot to a skinned draw, each shading model input fed from the color or amount its race binds, and
     * each painted layer in its color, amount and style where the gender places it, and resetToDefaults() returns
     * everything to the race and the gender's preset, while copyLook() takes on another's look whole. wear() takes on
     * the gear an inventory shows, each body slot's item as the model it is worn as on this rig and gender in the
     * finishes of its own look, the body bones those models cover gathered into one mask cut from the body, and each
     * feature shown as the one the gear turns it into, as hair lies flat beneath a helmet, while the feature chosen for
     * the character stays what it is and returns when the gear comes off. The first piece in the body's box order that
     * turns a feature has its way, so a hat worn over a hairband decides the hair. resolveSprings() runs each of the
     * rig's spring chains only while the body, a feature or a worn model weighs onto it, so long hair and a cape swing
     * and a bald, bare body simulates nothing. A feature or worn model skinned to a rig of its own that follows the
     * body's — a hair style's or a cloak's own skeleton, bones and spring chains and all — is posed by a follower of
     * that rig (the leader pose approach), laid over the body's pose once the body has animated (followPose) and
     * simulating its own chains in the body's frame. Every array is allocated once in constructor(). Lives on
     * EntityInstance.
     */

    // Internal
    private AppearanceData appearanceData;
    private AnimationStateHandle animationStateHandle;

    // Colors
    private Color[] colors;

    // Details
    private float[] details;

    // Shapes
    private float[] shapeValues;
    private float[] morphWeights;

    // Gender
    private short genderID;
    private int bodyIndex;

    // Face
    private float faceTime;
    private long blinkSeed;
    private boolean faceAnimated;
    private AnimationClipHandle[] expressionClips;
    private float[] expressionTargets;
    private float[] expressionLevels;
    private float[] expressionPhases;

    // Features
    private FeatureHandle[] features;

    // Feature Variants
    private int[] featureVariants;

    // Overlay Styles
    private int[] overlayStyles;

    // Worn
    private ItemWornModelStruct[] wornModels;
    private SkinnedTileSwapStruct[] wornTileSwaps;
    private SkinnedBoneMaskStruct skinnedBoneMaskStruct;
    private boolean bodyCovered;
    private FeatureHandle[] shownFeatures;
    private int wornRevision;
    private short wornGenderID;

    // Followers
    private AnimationFollowerStruct[] featureFollowers;
    private AnimationFollowerStruct[] wornFollowers;

    // Proportions
    private float weightRatio;
    private Vector3 headProportion;

    // Bone Shaping
    private Vector3[] boneMoves;
    private Vector3[] boneTurns;
    private Vector3[] boneScales;
    private float[] sliderTotals;
    private float[] curveScratch;

    // Constructor \\

    public void constructor(
            AppearanceData appearanceData,
            AnimationStateHandle animationStateHandle,
            float weightRatio,
            int equipmentBoxCount) {

        // Internal
        this.appearanceData = appearanceData;
        this.animationStateHandle = animationStateHandle;

        // Colors
        this.colors = new Color[appearanceData.getColorCount()];

        for (int i = 0; i < colors.length; i++)
            colors[i] = new Color();

        // Details
        this.details = new float[appearanceData.getDetailCount()];

        // Shapes
        this.shapeValues = new float[appearanceData.getShapeCount()];
        this.morphWeights = new float[appearanceData.getMaxMorphCount()];

        // Face
        int expressionCount = appearanceData.getExpressionCount();

        this.blinkSeed = Double.doubleToLongBits(Math.random());
        this.faceAnimated = true;
        this.expressionClips = new AnimationClipHandle[expressionCount];
        this.expressionTargets = new float[expressionCount];
        this.expressionLevels = new float[expressionCount];
        this.expressionPhases = new float[expressionCount];

        for (int i = 0; i < expressionCount; i++)
            expressionClips[i] = appearanceData.getExpression(i).getClip();

        // Features
        this.features = new FeatureHandle[FeatureSlot.VALUES.length];
        this.featureVariants = new int[FeatureSlot.VALUES.length];
        this.overlayStyles = new int[appearanceData.getLayerCount()];

        // Worn
        this.wornModels = new ItemWornModelStruct[equipmentBoxCount];
        this.wornTileSwaps = new SkinnedTileSwapStruct[equipmentBoxCount];
        this.skinnedBoneMaskStruct = new SkinnedBoneMaskStruct();
        this.shownFeatures = new FeatureHandle[FeatureSlot.VALUES.length];
        this.wornRevision = EngineSetting.INDEX_NOT_FOUND;

        for (int i = 0; i < equipmentBoxCount; i++)
            wornTileSwaps[i] = new SkinnedTileSwapStruct();

        // Followers
        this.featureFollowers = new AnimationFollowerStruct[FeatureSlot.VALUES.length];
        this.wornFollowers = new AnimationFollowerStruct[equipmentBoxCount];

        // Proportions
        this.weightRatio = weightRatio;
        this.headProportion = new Vector3();

        // Bone Shaping
        int boneCount = appearanceData.getBoneCount();

        this.boneMoves = new Vector3[boneCount];
        this.boneTurns = new Vector3[boneCount];
        this.boneScales = new Vector3[boneCount];

        for (int i = 0; i < boneCount; i++) {
            boneMoves[i] = new Vector3();
            boneTurns[i] = new Vector3();
            boneScales[i] = new Vector3(1f, 1f, 1f);
        }

        this.sliderTotals = new float[appearanceData.getShapeCount()];
        this.curveScratch = new float[EntitySetting.BONE_CONTROL_CURVE_SCRATCH_FLOATS];

        resetToDefaults();
    }

    // Defaults \\

    public void resetToDefaults() {

        for (int i = 0; i < colors.length; i++)
            colors[i].set(appearanceData.getColor(i));

        for (int i = 0; i < details.length; i++)
            details[i] = appearanceData.getDetail(i);

        Arrays.fill(overlayStyles, EngineSetting.INDEX_NOT_FOUND);
        Arrays.fill(featureVariants, EngineSetting.INDEX_NOT_FOUND);

        Arrays.fill(morphWeights, 0f);

        for (int i = 0; i < shapeValues.length; i++)
            writeShapeValue(i, appearanceData.getShape(i).getDefaultValue());

        for (FeatureSlot featureSlot : FeatureSlot.VALUES)
            features[featureSlot.ordinal()] = appearanceData.getDefaultFeature(featureSlot);

        applyGenderPreset();
        headProportion.set(1f, 1f, 1f);

        applyProportions();
        resolveSprings();
        animationStateHandle.setExpressionLayer(expressionClips, expressionPhases, expressionLevels);
    }

    public void copyLook(AppearanceHandle sourceAppearanceHandle) {

        this.genderID = sourceAppearanceHandle.genderID;
        this.bodyIndex = sourceAppearanceHandle.bodyIndex;
        this.weightRatio = sourceAppearanceHandle.weightRatio;

        for (int i = 0; i < colors.length; i++)
            colors[i].set(sourceAppearanceHandle.colors[i]);

        System.arraycopy(sourceAppearanceHandle.details, 0, details, 0, details.length);
        System.arraycopy(sourceAppearanceHandle.shapeValues, 0, shapeValues, 0, shapeValues.length);
        System.arraycopy(sourceAppearanceHandle.morphWeights, 0, morphWeights, 0, morphWeights.length);
        System.arraycopy(sourceAppearanceHandle.features, 0, features, 0, features.length);
        System.arraycopy(sourceAppearanceHandle.featureVariants, 0, featureVariants, 0, featureVariants.length);
        System.arraycopy(sourceAppearanceHandle.overlayStyles, 0, overlayStyles, 0, overlayStyles.length);
        headProportion.set(sourceAppearanceHandle.headProportion);
        applyProportions();
        resolveWorn();
    }

    // Gender \\

    public void setGender(short genderID) {

        this.genderID = genderID;
        this.bodyIndex = appearanceData.getBodyIndex(genderID);
        resetToDefaults();
    }

    public short getGenderID() {
        return genderID;
    }

    public MeshHandle getBodyMesh() {
        return appearanceData.getBodyMesh(bodyIndex);
    }

    private void applyGenderPreset() {

        AppearanceGenderStruct appearanceGenderStruct = appearanceData.getGenderPreset(genderID);

        if (appearanceGenderStruct == null)
            return;

        for (int i = 0; i < shapeValues.length; i++)
            if (!Float.isNaN(appearanceGenderStruct.getShapeValue(i)))
                writeShapeValue(i, appearanceGenderStruct.getShapeValue(i));

        for (FeatureSlot featureSlot : FeatureSlot.VALUES) {

            if (appearanceGenderStruct.namesFeature(featureSlot.ordinal()))
                features[featureSlot.ordinal()] = appearanceGenderStruct.getFeature(featureSlot.ordinal());

            featureVariants[featureSlot.ordinal()] = appearanceGenderStruct.getFeatureVariant(featureSlot.ordinal());
        }
    }

    // Race \\

    public AppearanceData getAppearanceData() {
        return appearanceData;
    }

    // Colors \\

    public Color getColor(int colorIndex) {
        return colors[colorIndex];
    }

    public void setColor(int colorIndex, float r, float g, float b) {
        colors[colorIndex].set(r, g, b, 1f);
    }

    // Overlay Styles \\

    public int getOverlayStyle(int layerIndex) {
        return overlayStyles[layerIndex];
    }

    public void setOverlayStyle(int layerIndex, int styleIndex) {
        overlayStyles[layerIndex] = styleIndex;
    }

    // Details \\

    public float getDetail(int detailIndex) {
        return details[detailIndex];
    }

    public void setDetail(int detailIndex, float amount) {
        details[detailIndex] = amount;
    }

    // Shapes \\

    public float getShapeValue(int shapeIndex) {
        return shapeValues[shapeIndex];
    }

    public void setShapeValue(int shapeIndex, float value) {

        if (shapeValues[shapeIndex] == appearanceData.getShape(shapeIndex).clamp(value))
            return;

        writeShapeValue(shapeIndex, value);

        if (appearanceData.getShape(shapeIndex).shapesBones())
            applyProportions();
    }

    public void stageShapeValue(int shapeIndex, float value) {
        writeShapeValue(shapeIndex, value);
    }

    private void writeShapeValue(int shapeIndex, float value) {

        float clamped = appearanceData.getShape(shapeIndex).clamp(value);
        int morphIndex = appearanceData.getShapeMorph(bodyIndex, shapeIndex);

        shapeValues[shapeIndex] = clamped;

        if (morphIndex != EngineSetting.INDEX_NOT_FOUND)
            morphWeights[morphIndex] = clamped;
    }

    // Face \\

    public void updateFace(float deltaTime) {

        if (!faceAnimated)
            return;

        this.faceTime += deltaTime;

        int blink = appearanceData.getBlinkExpression();

        for (int i = 0; i < expressionClips.length; i++)
            if (i != blink)
                advanceExpression(i, deltaTime);

        if (blink != EngineSetting.INDEX_NOT_FOUND)
            placeBlink(blink);

        writeExpressions();
    }

    private void advanceExpression(int expressionIndex, float deltaTime) {

        float step = deltaTime / EntitySetting.FACE_EXPRESSION_FADE;
        float level = expressionLevels[expressionIndex];
        float target = expressionTargets[expressionIndex];
        AnimationClipHandle animationClipHandle = expressionClips[expressionIndex];

        level = level < target ? Math.min(target, level + step) : Math.max(target, level - step);
        expressionLevels[expressionIndex] = level;

        if (level <= 0f) {
            expressionPhases[expressionIndex] = 0f;
            return;
        }

        float phase = expressionPhases[expressionIndex] + deltaTime / animationClipHandle.getDuration();

        expressionPhases[expressionIndex] = animationClipHandle.isLooping() ? phase - (float) Math.floor(phase)
                : Math.min(1f, phase);
    }

    private void placeBlink(int blink) {

        float range = EntitySetting.FACE_BLINK_INTERVAL_MAX - EntitySetting.FACE_BLINK_INTERVAL_MIN;
        float interval = EntitySetting.FACE_BLINK_INTERVAL_MIN + range * BiomeFieldUtility.hash01(blinkSeed);
        float duration = expressionClips[blink].getDuration();
        long cycle = (long) Math.floor(faceTime / interval);
        float start = BiomeFieldUtility.hash01(blinkSeed ^ EntitySetting.FACE_BLINK_SALT ^ cycle)
                * Math.max(0f, interval - duration);
        float local = faceTime - cycle * interval - start;
        boolean playing = local >= 0f && local <= duration;

        expressionLevels[blink] = playing ? 1f : 0f;
        expressionPhases[blink] = playing ? local / duration : 0f;
    }

    public void setFaceAnimated(boolean faceAnimated) {
        this.faceAnimated = faceAnimated;
    }

    public void poseExpression(int expressionIndex, float phase, float level) {

        expressionTargets[expressionIndex] = level;
        expressionLevels[expressionIndex] = level;
        expressionPhases[expressionIndex] = Math.max(0f, Math.min(1f, phase));
        writeExpressions();
    }

    public void setBlink(float closed) {

        int blink = appearanceData.getBlinkExpression();

        if (blink != EngineSetting.INDEX_NOT_FOUND)
            poseExpression(blink, closed * EntitySetting.FACE_BLINK_CLOSED_PHASE, 1f);
    }

    private void writeExpressions() {

        for (int e = 0; e < expressionClips.length; e++) {

            AppearanceExpressionStruct appearanceExpressionStruct = appearanceData.getExpression(e);

            for (int t = 0; t < appearanceExpressionStruct.getTrackCount(); t++)
                morphWeights[appearanceExpressionStruct.getTrackMorph(bodyIndex, t)] = 0f;
        }

        for (int e = 0; e < expressionClips.length; e++) {

            float level = expressionLevels[e];

            if (level <= 0f)
                continue;

            AppearanceExpressionStruct appearanceExpressionStruct = appearanceData.getExpression(e);

            for (int t = 0; t < appearanceExpressionStruct.getTrackCount(); t++)
                morphWeights[appearanceExpressionStruct.getTrackMorph(bodyIndex, t)] +=
                        AnimationClipUtility.sampleMorph(expressionClips[e], t, expressionPhases[e]) * level;
        }
    }

    // Features \\

    public FeatureHandle getFeature(FeatureSlot featureSlot) {
        return features[featureSlot.ordinal()];
    }

    public boolean hasFeature(FeatureSlot featureSlot) {
        return features[featureSlot.ordinal()] != null;
    }

    public void setFeature(FeatureHandle featureHandle) {

        if (!appearanceData.isCompatible(featureHandle))
            throwException("Feature \"" + featureHandle.getFeatureName()
                    + "\" does not fit this character — its mesh must use the character's rig.");

        features[featureHandle.getFeatureSlot().ordinal()] = featureHandle;
        featureVariants[featureHandle.getFeatureSlot().ordinal()] = EngineSetting.INDEX_NOT_FOUND;
        resolveSprings();
    }

    public void clearFeature(FeatureSlot featureSlot) {

        features[featureSlot.ordinal()] = null;
        featureVariants[featureSlot.ordinal()] = EngineSetting.INDEX_NOT_FOUND;
        resolveSprings();
    }

    public int getFeatureVariant(FeatureSlot featureSlot) {
        return featureVariants[featureSlot.ordinal()];
    }

    public void setFeatureVariant(FeatureSlot featureSlot, int variantIndex) {
        featureVariants[featureSlot.ordinal()] = variantIndex;
    }

    // Worn \\

    public void wear(InventoryHandle inventoryHandle) {

        if (inventoryHandle.getRevision() == wornRevision && genderID == wornGenderID)
            return;

        this.wornRevision = inventoryHandle.getRevision();
        this.wornGenderID = genderID;

        EquipmentBoxStruct[] equipmentBoxes = inventoryHandle.getEquipmentBoxes();

        int boxCount = Math.min(wornModels.length, equipmentBoxes.length);

        for (int i = 0; i < boxCount; i++)
            wearBox(i, equipmentBoxes[i], inventoryHandle);

        resolveWorn();
    }

    private void wearBox(int boxIndex, EquipmentBoxStruct equipmentBoxStruct, InventoryHandle inventoryHandle) {

        wornModels[boxIndex] = null;
        wornTileSwaps[boxIndex].clear();

        if (equipmentBoxStruct.isHand() || !inventoryHandle.isShown(equipmentBoxStruct))
            return;

        ItemInstance itemInstance = inventoryHandle.getItem(equipmentBoxStruct);
        ItemDefinitionHandle itemDefinitionHandle = itemInstance.getItemDefinitionHandle();

        wornModels[boxIndex] = itemDefinitionHandle.getWornModel(
                appearanceData.getRigHandle(), genderID, equipmentBoxStruct.getEquipmentSide());

        if (wornModels[boxIndex] != null && itemDefinitionHandle.hasItemPattern())
            itemDefinitionHandle.getItemPatternHandle().writeTileSwaps(
                    itemInstance.getLook(), wornTileSwaps[boxIndex]);
    }

    public void setWornModel(int boxIndex, ItemWornModelStruct itemWornModelStruct) {
        wornModels[boxIndex] = itemWornModelStruct;
    }

    public void resolveWorn() {

        this.bodyCovered = false;
        skinnedBoneMaskStruct.clear();
        skinnedBoneMaskStruct.setMode(SkinnedMaskMode.HIDE);

        for (ItemWornModelStruct wornModel : wornModels) {

            if (wornModel == null || !wornModel.covers())
                continue;

            skinnedBoneMaskStruct.addBones(wornModel.getCoveredBones());
            this.bodyCovered = true;
        }

        resolveSprings();
    }

    public ItemWornModelStruct getWornModel(int boxIndex) {
        return wornModels[boxIndex];
    }

    public SkinnedTileSwapStruct getWornTileSwaps(int boxIndex) {
        return wornTileSwaps[boxIndex];
    }

    public int getWornModelCount() {
        return wornModels.length;
    }

    public boolean isBodyCovered() {
        return bodyCovered;
    }

    public SkinnedBoneMaskStruct getCoveredBones() {
        return skinnedBoneMaskStruct;
    }

    // Shown Features \\

    private void resolveShownFeatures() {

        System.arraycopy(features, 0, shownFeatures, 0, features.length);

        for (ItemWornModelStruct wornModel : wornModels)
            if (wornModel != null)
                for (ItemFeatureSwapStruct itemFeatureSwapStruct : wornModel.getFeatureSwaps())
                    swapShownFeature(itemFeatureSwapStruct);
    }

    private void swapShownFeature(ItemFeatureSwapStruct itemFeatureSwapStruct) {

        int slotIndex = itemFeatureSwapStruct.getFeatureSlot().ordinal();

        if (features[slotIndex] == null || shownFeatures[slotIndex] != features[slotIndex])
            return;

        FeatureHandle featureHandle = itemFeatureSwapStruct.getShownFeature(features[slotIndex]);

        shownFeatures[slotIndex] = featureHandle != null && appearanceData.isCompatible(featureHandle)
                ? featureHandle
                : null;
    }

    public FeatureHandle getShownFeature(FeatureSlot featureSlot) {
        return shownFeatures[featureSlot.ordinal()];
    }

    public int getShownFeatureVariant(FeatureSlot featureSlot) {
        return shownFeatures[featureSlot.ordinal()] == features[featureSlot.ordinal()]
                ? featureVariants[featureSlot.ordinal()]
                : EngineSetting.INDEX_NOT_FOUND;
    }

    // Springs \\

    public void resolveSprings() {

        resolveShownFeatures();

        RigHandle rigHandle = appearanceData.getRigHandle();

        for (int c = 0; c < rigHandle.getSpringChainCount(); c++)
            animationStateHandle.setSpringActive(c, isWorn(rigHandle.getSpringChain(c)));

        for (int i = 0; i < shownFeatures.length; i++)
            featureFollowers[i] = resolveFollower(featureFollowers[i],
                    shownFeatures[i] != null ? shownFeatures[i].getMeshHandle() : null);

        for (int i = 0; i < wornModels.length; i++)
            wornFollowers[i] = resolveFollower(wornFollowers[i],
                    wornModels[i] != null ? wornModels[i].getMeshHandle() : null);
    }

    private boolean isWorn(RigSpringChainStruct rigSpringChainStruct) {

        for (int j = 0; j < rigSpringChainStruct.getBoneCount(); j++)
            if (weighsOnto(rigSpringChainStruct.getBone(j)))
                return true;

        return false;
    }

    private boolean weighsOnto(int boneIndex) {

        if (getBodyMesh().weighsOnto(boneIndex))
            return true;

        RigHandle rigHandle = appearanceData.getRigHandle();

        for (FeatureSlot featureSlot : FeatureSlot.VALUES)
            if (shownFeatures[featureSlot.ordinal()] != null
                    && shownFeatures[featureSlot.ordinal()].getMeshHandle().getRigHandle() == rigHandle
                    && shownFeatures[featureSlot.ordinal()].getMeshHandle().weighsOnto(boneIndex))
                return true;

        for (ItemWornModelStruct wornModel : wornModels)
            if (wornModel != null && wornModel.getMeshHandle().getRigHandle() == rigHandle
                    && wornModel.getMeshHandle().weighsOnto(boneIndex))
                return true;

        return false;
    }

    // Followers \\

    private AnimationFollowerStruct resolveFollower(
            AnimationFollowerStruct currentAnimationFollowerStruct,
            MeshHandle meshHandle) {

        if (meshHandle == null || !meshHandle.hasRig() || !meshHandle.getRigHandle().isFollower())
            return null;

        RigHandle rigHandle = meshHandle.getRigHandle();
        AnimationFollowerStruct animationFollowerStruct = currentAnimationFollowerStruct != null
                && currentAnimationFollowerStruct.getRigHandle() == rigHandle
                && currentAnimationFollowerStruct.isCurrent()
                ? currentAnimationFollowerStruct
                : new AnimationFollowerStruct(rigHandle);

        for (int c = 0; c < rigHandle.getSpringChainCount(); c++)
            animationFollowerStruct.setActive(c, weighsOnChain(meshHandle, rigHandle.getSpringChain(c)));

        return animationFollowerStruct;
    }

    private static boolean weighsOnChain(MeshHandle meshHandle, RigSpringChainStruct rigSpringChainStruct) {

        for (int j = 0; j < rigSpringChainStruct.getBoneCount(); j++)
            if (meshHandle.weighsOnto(rigSpringChainStruct.getBone(j)))
                return true;

        return false;
    }

    public void followPose(float deltaTime) {

        if (isFollowerStale(featureFollowers) || isFollowerStale(wornFollowers))
            resolveSprings();

        for (int i = 0; i < featureFollowers.length; i++)
            if (featureFollowers[i] != null)
                featureFollowers[i].follow(animationStateHandle, deltaTime);

        for (int i = 0; i < wornFollowers.length; i++)
            if (wornFollowers[i] != null)
                wornFollowers[i].follow(animationStateHandle, deltaTime);
    }

    private static boolean isFollowerStale(AnimationFollowerStruct[] followers) {

        for (int i = 0; i < followers.length; i++)
            if (followers[i] != null && !followers[i].isCurrent())
                return true;

        return false;
    }

    public void setSpringFrame(Matrix4 bodyFrame, float travelX, float travelY, float travelZ) {

        for (int i = 0; i < featureFollowers.length; i++)
            if (featureFollowers[i] != null)
                featureFollowers[i].setFrame(bodyFrame, travelX, travelY, travelZ);

        for (int i = 0; i < wornFollowers.length; i++)
            if (wornFollowers[i] != null)
                wornFollowers[i].setFrame(bodyFrame, travelX, travelY, travelZ);
    }

    public void setSpringWind(float x, float y, float z) {

        for (int i = 0; i < featureFollowers.length; i++)
            if (featureFollowers[i] != null)
                featureFollowers[i].setWind(x, y, z);

        for (int i = 0; i < wornFollowers.length; i++)
            if (wornFollowers[i] != null)
                wornFollowers[i].setWind(x, y, z);
    }

    public void resetFollowerSprings() {

        for (int i = 0; i < featureFollowers.length; i++)
            if (featureFollowers[i] != null)
                featureFollowers[i].reset();

        for (int i = 0; i < wornFollowers.length; i++)
            if (wornFollowers[i] != null)
                wornFollowers[i].reset();
    }

    public AnimationFollowerStruct getFeatureFollower(FeatureSlot featureSlot) {
        return featureFollowers[featureSlot.ordinal()];
    }

    public AnimationFollowerStruct getWornFollower(int boxIndex) {
        return wornFollowers[boxIndex];
    }

    public AnimationFollowerStruct findFollower(RigHandle rigHandle) {

        for (int i = 0; i < featureFollowers.length; i++)
            if (featureFollowers[i] != null && featureFollowers[i].getRigHandle() == rigHandle)
                return featureFollowers[i];

        for (int i = 0; i < wornFollowers.length; i++)
            if (wornFollowers[i] != null && wornFollowers[i].getRigHandle() == rigHandle)
                return wornFollowers[i];

        return null;
    }

    // Draw \\

    public void writeAppearance(SkinnedAppearanceStruct skinnedAppearanceStruct, RaceGenderStruct raceGenderStruct) {

        for (SkinnedInput skinnedInput : SkinnedInput.VALUES) {

            int source = appearanceData.getInputSource(skinnedInput);

            boolean bound = source != EngineSetting.INDEX_NOT_FOUND;

            if (skinnedInput.isColor())
                skinnedAppearanceStruct.setInputColor(skinnedInput, bound ? colors[source] : EngineSetting.COLOR_WHITE);
            else
                skinnedAppearanceStruct.setInputAmount(
                        skinnedInput, bound ? details[source] : skinnedInput.getNeutral());
        }

        skinnedAppearanceStruct.setLayerCount(appearanceData.getLayerCount());

        for (int i = 0; i < appearanceData.getLayerCount(); i++) {

            AppearanceLayerStruct appearanceLayerStruct = appearanceData.getLayer(i);

            skinnedAppearanceStruct.setLayer(
                    i,
                    appearanceLayerStruct.getSkinnedLayerStruct(),
                    raceGenderStruct.getOverlay(i),
                    overlayStyles[i],
                    colors[appearanceLayerStruct.getColorIndex()],
                    appearanceLayerStruct.isHidden() ? 0f : details[appearanceLayerStruct.getDetailIndex()]);
        }

        skinnedAppearanceStruct.setMorphWeights(getBodyMesh(), morphWeights);
    }

    // Proportions \\

    public float getWeightRatio() {
        return weightRatio;
    }

    public void setWeightRatio(float weightRatio) {

        this.weightRatio = weightRatio;
        applyProportions();
    }

    public Vector3 getHeadProportion() {
        return headProportion;
    }

    public void setHeadProportion(float width, float height, float depth) {

        headProportion.set(width, height, depth);
        applyProportions();
    }

    private void applyProportions() {

        float buildFactor = appearanceData.getBuildFactor(weightRatio);
        int headBoneIndex = appearanceData.getHeadBoneIndex();
        int boneCount = appearanceData.getBoneCount();

        accumulateBoneShaping();

        for (int i = 0; i < boneCount; i++) {

            float girth = 1f + (buildFactor - 1f) * appearanceData.getGirthInfluence(i);
            Vector3 scale = boneScales[i];

            if (i == headBoneIndex)
                animationStateHandle.setBoneProportion(
                        i,
                        girth * headProportion.x * scale.x,
                        headProportion.y * scale.y,
                        girth * headProportion.z * scale.z);
            else
                animationStateHandle.setBoneProportion(i, girth * scale.x, scale.y, girth * scale.z);

            animationStateHandle.setBoneShape(i, boneMoves[i], boneTurns[i]);
        }

        animationStateHandle.refreshPose();
        followPose(0f);
    }

    private void accumulateBoneShaping() {

        for (int i = 0; i < boneMoves.length; i++) {
            boneMoves[i].set(0f, 0f, 0f);
            boneTurns[i].set(0f, 0f, 0f);
            boneScales[i].set(1f, 1f, 1f);
        }

        System.arraycopy(shapeValues, 0, sliderTotals, 0, shapeValues.length);

        for (int s = 0; s < shapeValues.length; s++)
            if (appearanceData.getShape(s).isControl())
                pushControl(s);

        for (int s = 0; s < shapeValues.length; s++) {

            AppearanceShapeStruct appearanceShapeStruct = appearanceData.getShape(s);
            float value = appearanceShapeStruct.clamp(sliderTotals[s]);

            for (int t = 0; t < appearanceShapeStruct.getBoneTargetCount(); t++) {

                AppearanceBoneTargetStruct appearanceBoneTargetStruct = appearanceShapeStruct.getBoneTarget(t);
                Vector3 move = appearanceBoneTargetStruct.getMove();
                Vector3 turn = appearanceBoneTargetStruct.getTurn();
                Vector3 scale = appearanceBoneTargetStruct.getScale();
                int boneIndex = appearanceBoneTargetStruct.getBoneIndex();

                boneMoves[boneIndex].add(move.x * value, move.y * value, move.z * value);
                boneTurns[boneIndex].add(turn.x * value, turn.y * value, turn.z * value);
                boneScales[boneIndex].add(scale.x * value, scale.y * value, scale.z * value);
            }
        }

        float least = EntitySetting.APPEARANCE_BONE_SCALE_MIN;

        for (int i = 0; i < boneScales.length; i++)
            boneScales[i].set(
                    Math.max(least, boneScales[i].x),
                    Math.max(least, boneScales[i].y),
                    Math.max(least, boneScales[i].z));
    }

    private void pushControl(int controlIndex) {

        AppearanceShapeStruct appearanceShapeStruct = appearanceData.getShape(controlIndex);

        for (int d = 0; d < appearanceShapeStruct.getDriveCount(); d++)
            sliderTotals[appearanceShapeStruct.getDrive(d).getSliderIndex()] += appearanceData.resolvePush(
                    controlIndex, d, shapeValues[controlIndex], curveScratch);
    }
}
