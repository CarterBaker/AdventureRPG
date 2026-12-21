package editor.bootstrap.charactereditorpipeline.charactereditormanager;

import application.bootstrap.animationpipeline.AnimationSetting;
import application.bootstrap.entitypipeline.feature.FeatureSlot;
import application.bootstrap.geometrypipeline.mesh.RiggedMeshStruct;
import application.bootstrap.geometrypipeline.rig.RigData;
import application.bootstrap.geometrypipeline.rig.RigHandle;
import application.bootstrap.geometrypipeline.rig.RigPartStruct;
import editor.bootstrap.charactereditorpipeline.CharacterEditorSetting;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterEditorSide;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterRegionStruct;
import editor.bootstrap.charactereditorpipeline.charactermesh.CharacterMeshDocumentInstance;
import editor.bootstrap.charactereditorpipeline.util.CharacterMeshUtility;
import editor.bootstrap.propertiespipeline.util.LabelUtility;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.arpg.ArpgUtility;
import it.unimi.dsi.fastutil.booleans.BooleanArrayList;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class CharacterRegionBranch extends BranchPackage {

    /*
     * How far each vertex of a mesh being modelled belongs to a region, the
     * share every pick, box, brush, transform and mirror of a focused tab is
     * held to. On the body, a region's share is the weight the vertex puts on
     * the bones the rig names for the region's part and every bone below
     * them, so a stroke fades out across the wrist, the ankle or the edge of
     * the socket; a vertex weighing at least the pick share on them is picked
     * and selected there. The region's own worn feature is held whole, but a
     * root-pinned one's share is how far along its card the vertex stands,
     * root to tip, so a stroke leaves the roots on the scalp. A mesh that is
     * not a part the region edits holds none of it (a negative share). Shares
     * are kept per region and worked out again only once the mesh changes. A
     * region's bones are the ones below its part's, or the ones it names as
     * its own, the hair's spring chains and the head they hang from; a part
     * whose every bone has a twin across the body is sided, shown and framed
     * one side at a time. The regions themselves are the rig's: the whole
     * character, one for every part the rig names, in its order, and the
     * worn hair, made again only once the rig's data is replaced.
     */

    // Internal
    private CharacterEditorManager characterEditorManager;
    private CharacterRigBranch characterRigBranch;

    // Regions
    private CharacterRegionStruct wholeCharacterRegionStruct;
    private ObjectArrayList<CharacterRegionStruct> regions;
    private RigData regionsRigData;
    private int regionsRevision;

    // Shares
    private ObjectArrayList<FloatArrayList> region2Shares;
    private ObjectArrayList<CharacterRegionStruct> region2SharesRegion;
    private ObjectArrayList<CharacterMeshDocumentInstance> region2Document;
    private IntArrayList region2Revision;

    // Scratch
    private BooleanArrayList regionBones;

    // Internal \\

    @Override
    protected void create() {

        // Regions
        this.wholeCharacterRegionStruct = new CharacterRegionStruct(
                AnimationSetting.RIG_PART_RESERVED_WHOLE,
                CharacterEditorSetting.CHARACTER_REGION_LABEL_WHOLE,
                0,
                null,
                new int[0],
                new String[0],
                false,
                false,
                false,
                CharacterEditorSetting.CHARACTER_REGION_NO_PREFIX,
                new FeatureSlot[0]);
        this.regions = new ObjectArrayList<>();
        this.regions.add(wholeCharacterRegionStruct);

        // Shares
        this.region2Shares = new ObjectArrayList<>();
        this.region2SharesRegion = new ObjectArrayList<>();
        this.region2Document = new ObjectArrayList<>();
        this.region2Revision = new IntArrayList();

        // Scratch
        this.regionBones = new BooleanArrayList();
    }

    @Override
    protected void get() {

        this.characterEditorManager = get(CharacterEditorManager.class);
        this.characterRigBranch = get(CharacterRigBranch.class);
    }

    // Regions \\

    ObjectArrayList<CharacterRegionStruct> resolveRegions(RigHandle rigHandle) {

        RigData rigData = rigHandle != null ? rigHandle.getRigData() : null;

        if (rigData == regionsRigData)
            return regions;

        this.regionsRigData = rigData;
        this.regionsRevision++;
        regions.clear();
        regions.add(wholeCharacterRegionStruct);

        if (rigHandle == null)
            return regions;

        for (int p = 0; p < rigHandle.getPartCount(); p++)
            regions.add(buildPartRegion(rigHandle, rigHandle.getPart(p), regions.size()));

        regions.add(buildHairRegion(regions.size()));

        for (int i = 1; i < regions.size(); i++)
            regions.get(i).setParent(resolveParent(rigHandle, regions.get(i)));

        return regions;
    }

    private CharacterRegionStruct buildPartRegion(RigHandle rigHandle, RigPartStruct rigPartStruct, int index) {

        String[] shownSlots = rigPartStruct.getShownSlots();
        FeatureSlot[] shownFeatures = new FeatureSlot[shownSlots.length];

        for (int i = 0; i < shownSlots.length; i++)
            shownFeatures[i] = ArpgUtility.toEnum(shownSlots[i], FeatureSlot.class);

        return new CharacterRegionStruct(
                rigPartStruct.getName(),
                LabelUtility.toWords(rigPartStruct.getName()),
                index,
                rigPartStruct.holdsSlot() ? ArpgUtility.toEnum(rigPartStruct.getHeldSlot(), FeatureSlot.class) : null,
                rigPartStruct.getBones(),
                resolvePartBoneNames(rigHandle, rigPartStruct.getBones()),
                false,
                resolveSided(rigHandle, rigPartStruct.getBones()),
                rigPartStruct.takesFace(),
                CharacterEditorSetting.CHARACTER_REGION_NO_PREFIX,
                shownFeatures);
    }

    private String[] resolvePartBoneNames(RigHandle rigHandle, int[] partBones) {

        String[] names = new String[partBones.length];

        for (int i = 0; i < partBones.length; i++)
            names[i] = rigHandle.getBone(partBones[i]).getName();

        return names;
    }

    private CharacterRegionStruct buildHairRegion(int index) {
        return new CharacterRegionStruct(
                AnimationSetting.RIG_PART_RESERVED_HAIR,
                CharacterEditorSetting.CHARACTER_REGION_LABEL_HAIR,
                index,
                FeatureSlot.HAIR,
                new int[0],
                new String[0],
                true,
                false,
                false,
                CharacterEditorSetting.CHARACTER_HAIR_LOCK_PREFIX,
                new FeatureSlot[0]);
    }

    private CharacterRegionStruct resolveParent(RigHandle rigHandle, CharacterRegionStruct characterRegionStruct) {

        if (!characterRegionStruct.holdsBody()) {

            for (int i = 1; i < regions.size(); i++)
                if (regions.get(i) != characterRegionStruct
                        && regions.get(i).showsFeature(characterRegionStruct.getFeatureSlot()))
                    return regions.get(i);

            return wholeCharacterRegionStruct;
        }

        for (int bone = rigHandle.getBone(characterRegionStruct.getPartBones()[0]).getParentIndex();
                bone != EngineSetting.INDEX_NOT_FOUND;
                bone = rigHandle.getBone(bone).getParentIndex())
            for (int i = 1; i < regions.size(); i++)

                if (regions.get(i) != characterRegionStruct && namesPartBone(regions.get(i), bone))
                    return regions.get(i);

        return wholeCharacterRegionStruct;
    }

    private boolean namesPartBone(CharacterRegionStruct characterRegionStruct, int boneIndex) {

        int[] partBones = characterRegionStruct.getPartBones();

        for (int i = 0; i < partBones.length; i++)
            if (partBones[i] == boneIndex)
                return true;

        return false;
    }

    CharacterRegionStruct findRegion(RigHandle rigHandle, String key) {

        ObjectArrayList<CharacterRegionStruct> listed = resolveRegions(rigHandle);

        for (int i = 0; i < listed.size(); i++)
            if (listed.get(i).getKey().equals(key))
                return listed.get(i);

        return wholeCharacterRegionStruct;
    }

    int getRegionsRevision() {
        return regionsRevision;
    }

    // Shares \\

    float getShare(
            CharacterMeshDocumentInstance characterMeshDocumentInstance,
            CharacterRegionStruct characterRegionStruct,
            int vertexIndex) {
        return characterRegionStruct.isWhole()
                ? 1f
                : resolveShares(characterMeshDocumentInstance, characterRegionStruct).getFloat(vertexIndex);
    }

    boolean holds(
            CharacterMeshDocumentInstance characterMeshDocumentInstance,
            CharacterRegionStruct characterRegionStruct,
            int vertexIndex) {

        if (characterRegionStruct.isWhole())
            return true;

        float share = resolveShares(characterMeshDocumentInstance, characterRegionStruct).getFloat(vertexIndex);

        return characterRegionStruct.isRootPinned()
                ? share >= 0f
                : share >= CharacterEditorSetting.CHARACTER_REGION_PICK_SHARE;
    }

    private FloatArrayList resolveShares(
            CharacterMeshDocumentInstance characterMeshDocumentInstance,
            CharacterRegionStruct characterRegionStruct) {

        int slot = characterRegionStruct.getIndex();

        while (region2Shares.size() <= slot) {
            region2Shares.add(new FloatArrayList());
            region2SharesRegion.add(null);
            region2Document.add(null);
            region2Revision.add(EngineSetting.INDEX_NOT_FOUND);
        }

        FloatArrayList shares = region2Shares.get(slot);

        if (region2SharesRegion.get(slot) == characterRegionStruct
                && region2Document.get(slot) == characterMeshDocumentInstance
                && region2Revision.getInt(slot) == characterMeshDocumentInstance.getRevision()
                && shares.size() == characterMeshDocumentInstance.getMesh().getVertexCount())
            return shares;

        region2SharesRegion.set(slot, characterRegionStruct);
        region2Document.set(slot, characterMeshDocumentInstance);
        region2Revision.set(slot, characterMeshDocumentInstance.getRevision());
        fillShares(characterMeshDocumentInstance, characterRegionStruct, shares);

        return shares;
    }

    private void fillShares(
            CharacterMeshDocumentInstance characterMeshDocumentInstance,
            CharacterRegionStruct characterRegionStruct,
            FloatArrayList shares) {

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();
        int vertexCount = riggedMeshStruct.getVertexCount();

        shares.clear();
        shares.ensureCapacity(vertexCount);

        if (!characterEditorManager.isRegionPart(characterMeshDocumentInstance, characterRegionStruct)) {

            for (int v = 0; v < vertexCount; v++)
                shares.add(-1f);

            return;
        }

        if (!characterEditorManager.isRegionFeatureOpen(characterRegionStruct))
            fillBoneShares(riggedMeshStruct, characterRegionStruct, shares);
        else if (characterRegionStruct.isRootPinned())
            fillCardShares(riggedMeshStruct, shares);
        else
            for (int v = 0; v < vertexCount; v++)
                shares.add(1f);
    }

    private void fillCardShares(RiggedMeshStruct riggedMeshStruct, FloatArrayList shares) {

        for (int v = 0; v < riggedMeshStruct.getVertexCount(); v++)
            shares.add(-1f);

        for (int f = 0; f < riggedMeshStruct.getFaceCount(); f++)
            for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(f); c++) {

                int vertexIndex = riggedMeshStruct.getFaceVertex(f, c);
                float along =
                        riggedMeshStruct.hasAuthoredUVs(f)
                                ? Math.clamp(riggedMeshStruct.getFaceStrand(f, c), 0f, 1f)
                                : 1f;

                shares.set(vertexIndex, Math.max(shares.getFloat(vertexIndex), along));
            }

        for (int v = 0; v < shares.size(); v++)
            if (shares.getFloat(v) < 0f)
                shares.set(v, 1f);
    }

    private void fillBoneShares(
            RiggedMeshStruct riggedMeshStruct,
            CharacterRegionStruct characterRegionStruct,
            FloatArrayList shares) {

        resolveRegionBones(riggedMeshStruct.getRigHandle(), characterRegionStruct);

        for (int v = 0; v < riggedMeshStruct.getVertexCount(); v++) {

            float share = 0f;

            for (int i = 0; i < riggedMeshStruct.getInfluenceCount(v); i++)
                if (regionBones.getBoolean(riggedMeshStruct.getInfluenceBone(v, i)))
                    share += riggedMeshStruct.getInfluenceWeight(v, i);

            shares.add(share);
        }
    }

    // Bones \\

    private void resolveRegionBones(RigHandle rigHandle, CharacterRegionStruct characterRegionStruct) {

        regionBones.clear();

        for (int i = 0; i < rigHandle.getBoneCount(); i++) {

            int parent = rigHandle.getBone(i).getParentIndex();

            regionBones.add(isRoot(characterRegionStruct, rigHandle.getBone(i).getName())
                    || (parent != EngineSetting.INDEX_NOT_FOUND && regionBones.getBoolean(parent)));
        }
    }

    boolean holdsBone(CharacterRegionStruct characterRegionStruct, RigHandle rigHandle, int boneIndex) {

        if (characterRegionStruct.isWhole() || characterRegionStruct.namesBone(rigHandle.getBone(boneIndex).getName()))
            return true;

        if (!characterRegionStruct.holdsBody())
            return false;

        for (int bone = boneIndex;
                bone != EngineSetting.INDEX_NOT_FOUND;
                bone = rigHandle.getBone(bone).getParentIndex())
            if (isRoot(characterRegionStruct, rigHandle.getBone(bone).getName()))
                return true;

        return false;
    }

    boolean holdsRigBone(CharacterRegionStruct characterRegionStruct, int boneIndex) {

        if (characterRegionStruct.isWhole()
                || characterRegionStruct.namesBone(characterRigBranch.getBoneName(boneIndex)))
            return true;

        RigHandle rigHandle = characterRigBranch.getRigHandle();

        if (!characterRegionStruct.holdsBody() || rigHandle == null)
            return false;

        for (int bone = boneIndex; bone != EngineSetting.INDEX_NOT_FOUND; bone = characterRigBranch.getParent(bone))
            if (isRoot(characterRegionStruct, characterRigBranch.getBoneName(bone)))
                return true;

        return false;
    }

    private boolean isRoot(CharacterRegionStruct characterRegionStruct, String boneName) {
        return characterRegionStruct.holdsBody() && characterRegionStruct.isPartBone(boneName);
    }

    // Sides \\

    private boolean resolveSided(RigHandle rigHandle, int[] partBones) {

        for (int i = 0; i < partBones.length; i++)
            if (CharacterMeshUtility.toSideSuffix(rigHandle.getBone(partBones[i]).getName()).isEmpty())
                return false;

        return true;
    }

    int resolveFrameBone(CharacterRegionStruct characterRegionStruct, CharacterEditorSide side, RigHandle rigHandle) {

        if (characterRegionStruct.hasBonePrefix())
            return rigHandle.getBoneIndex(CharacterEditorSetting.CHARACTER_REGION_HAIR_FRAME);

        if (!characterRegionStruct.holdsBody())
            return EngineSetting.INDEX_NOT_FOUND;

        String[] partBoneNames = characterRegionStruct.getPartBoneNames();
        boolean sided = characterRegionStruct.isSided();

        for (int i = 0; i < partBoneNames.length; i++)
            if (rigHandle.hasBone(partBoneNames[i]) && (!sided || side.namesBone(partBoneNames[i])))
                return rigHandle.getBoneIndex(partBoneNames[i]);

        return EngineSetting.INDEX_NOT_FOUND;
    }

    // Accessible \\

    CharacterRegionStruct getWholeRegion() {
        return wholeCharacterRegionStruct;
    }
}
