package application.bootstrap.entitypipeline.appearance;

import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.entitypipeline.feature.FeatureHandle;
import application.bootstrap.entitypipeline.feature.FeatureSlot;
import application.bootstrap.entitypipeline.util.BoneControlCurveUtility;
import application.bootstrap.geometrypipeline.mesh.MeshHandle;
import application.bootstrap.geometrypipeline.rig.RigHandle;
import application.bootstrap.geometrypipeline.skinnedbuffer.SkinnedBoneMaskStruct;
import application.bootstrap.geometrypipeline.skinnedbuffer.SkinnedColor;
import application.bootstrap.geometrypipeline.skinnedbuffer.SkinnedDetail;
import application.bootstrap.geometrypipeline.skinnedbuffer.SkinnedMaskMode;
import engine.graphics.color.Color;
import engine.root.DataPackage;
import engine.root.EngineSetting;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntArrayList;

public class AppearanceData extends DataPackage {

    /*
     * Immutable appearance of one race: the body meshes its genders wear —
     * in the order the race lists them, every one on the race's rig and
     * carrying the same morphs — with the morph each slider weighs resolved
     * on every body, the expressions its face plays (each a clip of face
     * bones and morph curves, the one named blink played by itself), the default
     * color and palette of every SkinnedColor, the default amount of every
     * SkinnedDetail, the shape sliders, the default feature per slot, each
     * gender's starting preset, the head-shape bone with the mask that hides
     * it and every bone below it from a character's own eyes, and the build
     * curve, with the character creator's layout (its tabs, their sections
     * and the options each lists) and the player flags of every color,
     * detail, overlay and feature.
     * isCompatible() is the one rule for whether a feature can be worn, and
     * isOffered() for whether the player is given an option.
     */

    // Rig
    private final RigHandle rigHandle;
    private final int headBoneIndex;
    private final SkinnedBoneMaskStruct skinnedBoneMaskStruct;
    private final int[] headFocusBones;

    // Bodies
    private final MeshHandle[] bodyMeshes;
    private final int maxMorphCount;

    // Colors
    private final Color[] colors;
    private final Color[][] palettes;

    // Details
    private final float[] details;

    // Shapes
    private final AppearanceShapeStruct[] shapes;
    private final int[][] shapeMorphs;

    // Focus
    private final int[][] shapeFocusBones;

    // Expressions
    private final AppearanceExpressionStruct[] expressions;
    private final int blinkExpression;

    // Features
    private final FeatureHandle[] defaultFeatures;

    // Genders
    private final Int2ObjectOpenHashMap<AppearanceGenderStruct> genderID2Preset;

    // Build
    private final float thinBuildFactor;
    private final float heavyBuildFactor;
    private final float[] girthInfluence;

    // Creator
    private final AppearanceTabStruct[] creatorTabs;
    private final boolean[][] offered;

    // Constructor \\

    public AppearanceData(
            RigHandle rigHandle,
            int headBoneIndex,
            MeshHandle[] bodyMeshes,
            Color[] colors,
            Color[][] palettes,
            float[] details,
            AppearanceShapeStruct[] shapes,
            int[][] shapeMorphs,
            AppearanceExpressionStruct[] expressions,
            FeatureHandle[] defaultFeatures,
            Int2ObjectOpenHashMap<AppearanceGenderStruct> genderID2Preset,
            float thinBuildFactor,
            float heavyBuildFactor,
            float[] girthInfluence,
            AppearanceTabStruct[] creatorTabs,
            boolean[][] offered) {

        // Rig
        this.rigHandle = rigHandle;
        this.headBoneIndex = headBoneIndex;
        this.skinnedBoneMaskStruct = new SkinnedBoneMaskStruct();
        skinnedBoneMaskStruct.setMode(SkinnedMaskMode.HIDE);
        skinnedBoneMaskStruct.addBranch(rigHandle, headBoneIndex);
        this.headFocusBones = new int[] { headBoneIndex };

        // Bodies
        this.bodyMeshes = bodyMeshes;
        this.maxMorphCount = resolveMaxMorphCount(bodyMeshes);

        // Colors
        this.colors = colors;
        this.palettes = palettes;

        // Details
        this.details = details;

        // Shapes
        this.shapes = shapes;
        this.shapeMorphs = shapeMorphs;

        // Focus
        this.shapeFocusBones = resolveShapeFocusBones(shapes);

        // Expressions
        this.expressions = expressions;
        this.blinkExpression = findExpression(EntitySetting.FACE_EXPRESSION_BLINK);

        // Features
        this.defaultFeatures = defaultFeatures;

        // Genders
        this.genderID2Preset = genderID2Preset;

        // Build
        this.thinBuildFactor = thinBuildFactor;
        this.heavyBuildFactor = heavyBuildFactor;
        this.girthInfluence = girthInfluence;

        // Creator
        this.creatorTabs = creatorTabs;
        this.offered = offered;
    }

    private static int[][] resolveShapeFocusBones(AppearanceShapeStruct[] shapes) {

        int[][] focusBones = new int[shapes.length][];
        IntArrayList bones = new IntArrayList();

        for (int i = 0; i < shapes.length; i++) {

            bones.clear();
            addTargetBones(shapes[i], bones);

            for (int d = 0; d < shapes[i].getDriveCount(); d++)
                addTargetBones(shapes[shapes[i].getDrive(d).getSliderIndex()], bones);

            focusBones[i] = bones.toIntArray();
        }

        return focusBones;
    }

    private static void addTargetBones(AppearanceShapeStruct appearanceShapeStruct, IntArrayList bones) {
        for (int t = 0; t < appearanceShapeStruct.getBoneTargetCount(); t++) {

            int bone = appearanceShapeStruct.getBoneTarget(t).getBoneIndex();

            if (!bones.contains(bone))
                bones.add(bone);
        }
    }

    private static int resolveMaxMorphCount(MeshHandle[] bodyMeshes) {

        int count = 0;

        for (int i = 0; i < bodyMeshes.length; i++)
            count = Math.max(count, bodyMeshes[i].getMorphCount());

        return count;
    }

    // Compatibility \\

    public boolean isCompatible(FeatureHandle featureHandle) {
        return featureHandle.getMeshHandle().getRigHandle().isWornOn(rigHandle);
    }

    // Build Factor \\

    public float getBuildFactor(float weightRatio) {
        return thinBuildFactor + (heavyBuildFactor - thinBuildFactor) * weightRatio;
    }

    // Bodies \\

    public int getBodyCount() {
        return bodyMeshes.length;
    }

    public MeshHandle getBodyMesh(int bodyIndex) {
        return bodyMeshes[bodyIndex];
    }

    public int getBodyIndex(short genderID) {

        AppearanceGenderStruct appearanceGenderStruct = genderID2Preset.get(genderID);

        return appearanceGenderStruct != null ? appearanceGenderStruct.getBodyIndex() : 0;
    }

    public int getMaxMorphCount() {
        return maxMorphCount;
    }

    // Shapes \\

    public int getShapeCount() {
        return shapes.length;
    }

    public AppearanceShapeStruct getShape(int shapeIndex) {
        return shapes[shapeIndex];
    }

    public int getShapeMorph(int bodyIndex, int shapeIndex) {
        return shapeMorphs[bodyIndex][shapeIndex];
    }

    public float getStartingShapeValue(short genderID, int shapeIndex) {

        AppearanceGenderStruct appearanceGenderStruct = genderID2Preset.get(genderID);
        float value = appearanceGenderStruct != null ? appearanceGenderStruct.getShapeValue(shapeIndex) : Float.NaN;

        return Math.clamp(
                Float.isNaN(value) ? shapes[shapeIndex].getDefaultValue() : value,
                getShapeMin(genderID, shapeIndex),
                getShapeMax(genderID, shapeIndex));
    }

    public float getShapeMin(short genderID, int shapeIndex) {

        AppearanceGenderStruct appearanceGenderStruct = genderID2Preset.get(genderID);
        float min = appearanceGenderStruct != null ? appearanceGenderStruct.getShapeMin(shapeIndex) : Float.NaN;

        return Float.isNaN(min) ? shapes[shapeIndex].getMin() : min;
    }

    public float getShapeMax(short genderID, int shapeIndex) {

        AppearanceGenderStruct appearanceGenderStruct = genderID2Preset.get(genderID);
        float max = appearanceGenderStruct != null ? appearanceGenderStruct.getShapeMax(shapeIndex) : Float.NaN;

        return Float.isNaN(max) ? shapes[shapeIndex].getMax() : max;
    }

    public float resolvePush(int controlIndex, int driveIndex, float controlValue, float[] scratch) {

        AppearanceShapeStruct controlAppearanceShapeStruct = shapes[controlIndex];
        AppearanceDriveStruct appearanceDriveStruct = controlAppearanceShapeStruct.getDrive(driveIndex);
        AppearanceShapeStruct sliderAppearanceShapeStruct = shapes[appearanceDriveStruct.getSliderIndex()];
        float span = controlAppearanceShapeStruct.getMax() - controlAppearanceShapeStruct.getMin();

        if (span <= 0f)
            return 0f;

        float share = BoneControlCurveUtility.evaluate(appearanceDriveStruct.getKeys(),
                toPlace(controlIndex, controlValue), scratch)
                - BoneControlCurveUtility.evaluate(appearanceDriveStruct.getKeys(), getZeroPlace(controlIndex),
                scratch);

        return (appearanceDriveStruct.isIncrease() ? share : -share)
                * (sliderAppearanceShapeStruct.getMax() - sliderAppearanceShapeStruct.getMin());
    }

    public float toPlace(int shapeIndex, float value) {

        AppearanceShapeStruct appearanceShapeStruct = shapes[shapeIndex];
        float span = appearanceShapeStruct.getMax() - appearanceShapeStruct.getMin();

        return span > 0f ? Math.clamp((value - appearanceShapeStruct.getMin()) / span, 0f, 1f) : 0f;
    }

    public float getZeroPlace(int shapeIndex) {
        return toPlace(shapeIndex, 0f);
    }

    public int findShape(String shapeName) {

        for (int i = 0; i < shapes.length; i++)
            if (shapes[i].getShapeName().equals(shapeName))
                return i;

        return EngineSetting.INDEX_NOT_FOUND;
    }

    // Features \\

    public FeatureHandle getStartingFeature(short genderID, FeatureSlot featureSlot) {

        AppearanceGenderStruct appearanceGenderStruct = genderID2Preset.get(genderID);
        int slotIndex = featureSlot.ordinal();

        return appearanceGenderStruct != null && appearanceGenderStruct.namesFeature(slotIndex)
                ? appearanceGenderStruct.getFeature(slotIndex)
                : defaultFeatures[slotIndex];
    }

    // Accessible \\

    public RigHandle getRigHandle() {
        return rigHandle;
    }

    public int[] getShapeFocusBones(int shapeIndex) {
        return shapeFocusBones[shapeIndex];
    }

    public int[] getHeadFocusBones() {
        return headFocusBones;
    }

    public int getHeadBoneIndex() {
        return headBoneIndex;
    }

    public SkinnedBoneMaskStruct getHeadMask() {
        return skinnedBoneMaskStruct;
    }

    public Color getColor(SkinnedColor skinnedColor) {
        return colors[skinnedColor.ordinal()];
    }

    public Color[] getPalette(SkinnedColor skinnedColor) {
        return palettes[skinnedColor.ordinal()];
    }

    public float getDetail(SkinnedDetail skinnedDetail) {
        return details[skinnedDetail.ordinal()];
    }

    public int getExpressionCount() {
        return expressions.length;
    }

    public AppearanceExpressionStruct getExpression(int expressionIndex) {
        return expressions[expressionIndex];
    }

    public int findExpression(String expressionName) {

        for (int i = 0; i < expressions.length; i++)
            if (expressions[i].getExpressionName().equals(expressionName))
                return i;

        return EngineSetting.INDEX_NOT_FOUND;
    }

    public int getBlinkExpression() {
        return blinkExpression;
    }

    public int getCreatorTabCount() {
        return creatorTabs.length;
    }

    public AppearanceTabStruct getCreatorTab(int index) {
        return creatorTabs[index];
    }

    public boolean isOffered(AppearanceOptionKind kind, int index) {
        return !kind.isFlagged() || offered[kind.ordinal()][index];
    }

    public FeatureHandle getDefaultFeature(FeatureSlot featureSlot) {
        return defaultFeatures[featureSlot.ordinal()];
    }

    public AppearanceGenderStruct getGenderPreset(short genderID) {
        return genderID2Preset.get(genderID);
    }

    public int getBoneCount() {
        return girthInfluence.length;
    }

    public float getGirthInfluence(int boneIndex) {
        return girthInfluence[boneIndex];
    }
}
