package editor.bootstrap.charactereditorpipeline.charactereditor;

import application.bootstrap.animationpipeline.AnimationSetting;
import application.bootstrap.entitypipeline.feature.FeatureSlot;
import editor.bootstrap.charactereditorpipeline.CharacterEditorSetting;
import engine.root.StructPackage;

public class CharacterRegionStruct extends StructPackage {

    /*
     * What part of a character a Character Editor layer works on, each a
     * group of layers in the Layers tab nested under the region that holds
     * it. The regions are the rig's own: the whole character, the Body, then
     * one for every part the rig names, the way a rig groups its bones into
     * collections, and the worn hair. A part's region is the body where it
     * weighs on the part's bones and every bone below them, framed on them
     * and sided when every one has a twin across the body; it may hold a worn
     * part beside the body (eyes in their sockets, teeth in the mouth), show
     * others with it (hair on a head) and take the face's controls, as the
     * rig says. Hair is the worn hair alone, its card roots held to the scalp
     * so every stroke combs from the root out, with the spring chains its
     * locks hang on, every bone named with the hair prefix and the head they
     * hang from. A region is listed under the part whose bones its own hang
     * below, the hair under the part that shows it. A region names its key,
     * stable across runs, its label, the region it is listed under, the worn
     * part it holds, the bones it holds on the body (by their place in the
     * rig it was made for and by name, so another copy of the rig, its bones
     * in another order, still finds them), whether its roots are
     * pinned and it is sided, whether it takes the face, the prefix naming
     * its own bones, which new bones there take, and the worn parts it shows
     * beside its own.
     */

    // Identity
    private final String key;
    private final String label;
    private final int index;
    private final boolean whole;

    // Layout
    private CharacterRegionStruct parentCharacterRegionStruct;

    // Holds
    private final FeatureSlot featureSlot;
    private final int[] partBones;
    private final String[] partBoneNames;
    private final boolean rootPinned;
    private final boolean sided;
    private final boolean facial;
    private final String bonePrefix;
    private final FeatureSlot[] shownFeatures;

    // Constructor \\

    public CharacterRegionStruct(
            String key,
            String label,
            int index,
            FeatureSlot featureSlot,
            int[] partBones,
            String[] partBoneNames,
            boolean rootPinned,
            boolean sided,
            boolean facial,
            String bonePrefix,
            FeatureSlot[] shownFeatures) {

        // Identity
        this.key = key;
        this.label = label;
        this.index = index;
        this.whole = key.equals(AnimationSetting.RIG_PART_RESERVED_WHOLE);

        // Holds
        this.featureSlot = featureSlot;
        this.partBones = partBones;
        this.partBoneNames = partBoneNames;
        this.rootPinned = rootPinned;
        this.sided = sided;
        this.facial = facial;
        this.bonePrefix = bonePrefix;
        this.shownFeatures = shownFeatures;
    }

    // Layout \\

    public void setParent(CharacterRegionStruct parentCharacterRegionStruct) {
        this.parentCharacterRegionStruct = parentCharacterRegionStruct;
    }

    // Accessible \\

    public String getKey() {
        return key;
    }

    public String getLabel() {
        return label;
    }

    public int getIndex() {
        return index;
    }

    public CharacterRegionStruct getParent() {
        return parentCharacterRegionStruct;
    }

    public boolean isWhole() {
        return whole;
    }

    public boolean holdsFeature() {
        return featureSlot != null;
    }

    public FeatureSlot getFeatureSlot() {
        return featureSlot;
    }

    public boolean holdsBody() {
        return partBones.length > 0;
    }

    public int[] getPartBones() {
        return partBones;
    }

    public String[] getPartBoneNames() {
        return partBoneNames;
    }

    public boolean isPartBone(String boneName) {

        for (int i = 0; i < partBoneNames.length; i++)
            if (partBoneNames[i].equals(boneName))
                return true;

        return false;
    }

    public boolean isRootPinned() {
        return rootPinned;
    }

    public boolean isSided() {
        return sided;
    }

    public boolean takesFace() {
        return facial;
    }

    public boolean hasBonePrefix() {
        return !bonePrefix.isEmpty();
    }

    public String getBonePrefix() {
        return bonePrefix;
    }

    public boolean namesBone(String boneName) {
        return hasBonePrefix()
                && (
                        boneName.startsWith(bonePrefix)
                                || boneName.equals(CharacterEditorSetting.CHARACTER_REGION_HAIR_FRAME));
    }

    public boolean showsFeature(FeatureSlot slot) {

        if (slot == featureSlot)
            return true;

        for (int i = 0; i < shownFeatures.length; i++)
            if (shownFeatures[i] == slot)
                return true;

        return false;
    }
}
