package editor.bootstrap.charactereditorpipeline.charactereditormanager;

import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.geometrypipeline.mesh.MeshStampStruct;
import application.bootstrap.geometrypipeline.mesh.RiggedMeshStruct;
import application.bootstrap.geometrypipeline.meshmanager.MeshManager;
import application.bootstrap.geometrypipeline.rig.RigHandle;
import application.bootstrap.geometrypipeline.rigmanager.RigManager;
import application.bootstrap.renderpipeline.RenderSetting;
import editor.bootstrap.animationeditorpipeline.AnimationEditorSetting;
import editor.bootstrap.charactereditorpipeline.CharacterEditorSetting;
import editor.bootstrap.charactereditorpipeline.charactermesh.CharacterMeshDocumentInstance;
import editor.bootstrap.charactereditorpipeline.charactermesh.CharacterPartPlacementStruct;
import editor.bootstrap.charactereditorpipeline.util.CharacterLoopUtility;
import editor.bootstrap.charactereditorpipeline.util.CharacterMeshUtility;
import editor.bootstrap.charactereditorpipeline.util.CharacterPoseUtility;
import editor.bootstrap.charactereditorpipeline.util.CharacterViewUtility;
import editor.bootstrap.infopipeline.InfoSetting;
import editor.bootstrap.infopipeline.infoentry.InfoEntryStruct;
import editor.bootstrap.infopipeline.infomanager.InfoManager;
import editor.bootstrap.propertiespipeline.util.LabelUtility;
import editor.bootstrap.stamppipeline.StampSetting;
import editor.bootstrap.stamppipeline.stampmanager.StampManager;
import editor.bootstrap.stamppipeline.util.StampCategory;
import editor.bootstrap.stamppipeline.util.StampRigUtility;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.io.FileUtility;
import engine.util.mathematics.extras.TransformUtility;
import engine.util.mathematics.matrices.Matrix4;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.booleans.BooleanArrayList;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class CharacterStampBranch extends BranchPackage {

    /*
     * Turns a body into the stamps it is made of and back. Every face of a body belongs to a part, named by the rig
     * record that lists its bones: naming the selected faces' part marks them, with the faces across the body where
     * Mirror is on, and gives the rig its record, holding every bone that moves the part more than any other. Saving
     * a part cuts it out along its faces into a stamp file, standing on its own top joint: its faces with their
     * textures, zones, UVs for either side, pins, seams, masks, shape keys and authored normals, its bones with
     * their sliders, its layers, IK handles, springs and colliders, the body's bones around the cut its skin leans
     * on, its rim toward its parent as the plug and every other rim as a socket, and its share of every clip the rig
     * plays. A part on both sides is cut from its left one, with each side's own motion. Updating puts each part's
     * stamp back in its place, through CharacterGraftBranch.
     */

    // Internal
    private CharacterEditorManager characterEditorManager;
    private CharacterMeshBranch characterMeshBranch;
    private CharacterHistoryBranch characterHistoryBranch;
    private CharacterRigBranch characterRigBranch;
    private CharacterSelectionBranch characterSelectionBranch;
    private CharacterPlacementBranch characterPlacementBranch;
    private CharacterGraftBranch characterGraftBranch;
    private InfoManager infoManager;
    private MeshManager meshManager;
    private RigManager rigManager;
    private StampManager stampManager;

    // Parts
    private BooleanArrayList partFlags;

    // Cut
    private BooleanArrayList ownBones;
    private BooleanArrayList neighbourBones;
    private IntArrayList stampBones;
    private IntArrayList vertexRemap;
    private Vector3 origin;

    // Other Side
    private Long2IntOpenHashMap otherFaces;

    // Loops
    private LongOpenHashSet directedEdges;
    private IntArrayList loopNext;
    private ObjectArrayList<IntArrayList> loops;
    private IntArrayList vertexParts;

    // Scratch
    private Vector3 centreScratch;
    private Vector3 normalScratch;
    private Vector3 eulerScratch;
    private Matrix4 rotationScratch;
    private float[] boneTotals;

    // Internal \\

    @Override
    protected void create() {

        // Parts
        this.partFlags = new BooleanArrayList();

        // Cut
        this.ownBones = new BooleanArrayList();
        this.neighbourBones = new BooleanArrayList();
        this.stampBones = new IntArrayList();
        this.vertexRemap = new IntArrayList();
        this.origin = new Vector3();

        // Other Side
        this.otherFaces = new Long2IntOpenHashMap();
        otherFaces.defaultReturnValue(EngineSetting.INDEX_NOT_FOUND);

        // Loops
        this.directedEdges = new LongOpenHashSet();
        this.loopNext = new IntArrayList();
        this.loops = new ObjectArrayList<>();
        this.vertexParts = new IntArrayList();

        // Scratch
        this.centreScratch = new Vector3();
        this.normalScratch = new Vector3();
        this.eulerScratch = new Vector3();
        this.rotationScratch = new Matrix4();
        this.boneTotals = new float[0];
    }

    @Override
    protected void get() {

        this.characterEditorManager = get(CharacterEditorManager.class);
        this.characterMeshBranch = get(CharacterMeshBranch.class);
        this.characterHistoryBranch = get(CharacterHistoryBranch.class);
        this.characterRigBranch = get(CharacterRigBranch.class);
        this.characterSelectionBranch = get(CharacterSelectionBranch.class);
        this.characterPlacementBranch = get(CharacterPlacementBranch.class);
        this.characterGraftBranch = get(CharacterGraftBranch.class);
        this.infoManager = get(InfoManager.class);
        this.meshManager = get(MeshManager.class);
        this.rigManager = get(RigManager.class);
        this.stampManager = get(StampManager.class);
    }

    // Parts \\

    String getPartText(CharacterMeshDocumentInstance characterMeshDocumentInstance) {

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();
        BooleanArrayList selection = characterMeshDocumentInstance.getSelection();
        String partName = null;

        for (int f = 0; f < riggedMeshStruct.getFaceCount(); f++) {

            if (!CharacterMeshUtility.isFaceSelected(riggedMeshStruct, f, selection))
                continue;

            int stampIndex = riggedMeshStruct.getFaceStamp(f);
            String faceName = stampIndex != EngineSetting.INDEX_NOT_FOUND
                    ? riggedMeshStruct.getStamp(stampIndex).getRecordName()
                    : "";

            if (partName != null && !partName.equals(faceName))
                return CharacterEditorSetting.CHARACTER_PART_MIXED;

            partName = faceName;
        }

        return partName;
    }

    void selectParts(CharacterMeshDocumentInstance characterMeshDocumentInstance) {

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();
        BooleanArrayList selection = characterMeshDocumentInstance.getSelection();

        if (flagSelectedParts(characterMeshDocumentInstance) == 0) {
            characterEditorManager.setStatusMessage(CharacterEditorSetting.CHARACTER_PART_MESSAGE_NONE);
            return;
        }

        for (int f = 0; f < riggedMeshStruct.getFaceCount(); f++)
            if (isPartFlagged(riggedMeshStruct.getFaceStamp(f)))
                for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(f); c++)
                    selection.set(riggedMeshStruct.getFaceVertex(f, c), true);

        characterSelectionBranch.changed(characterMeshDocumentInstance);
    }

    private boolean isPartFlagged(int stampIndex) {
        return stampIndex != EngineSetting.INDEX_NOT_FOUND && partFlags.getBoolean(stampIndex);
    }

    private int flagSelectedParts(CharacterMeshDocumentInstance characterMeshDocumentInstance) {

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();
        BooleanArrayList selection = characterMeshDocumentInstance.getSelection();
        int flagged = 0;

        partFlags.clear();
        partFlags.size(riggedMeshStruct.getStampCount());

        for (int f = 0; f < riggedMeshStruct.getFaceCount(); f++) {

            int stampIndex = riggedMeshStruct.getFaceStamp(f);

            if (stampIndex == EngineSetting.INDEX_NOT_FOUND || partFlags.getBoolean(stampIndex)
                    || !CharacterMeshUtility.isFaceSelected(riggedMeshStruct, f, selection))
                continue;

            partFlags.set(stampIndex, true);
            flagged++;
        }

        return flagged;
    }

    void setPart(CharacterMeshDocumentInstance characterMeshDocumentInstance, String partName) {

        if (!characterEditorManager.syncRig())
            return;

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();
        BooleanArrayList selection = characterMeshDocumentInstance.getSelection();
        ArpgObjectStruct rigBefore = characterRigBranch.copyRig();

        if (characterEditorManager.isMirror())
            characterSelectionBranch.extendMirror(characterMeshDocumentInstance);

        String stampName = toStampName(characterMeshDocumentInstance.getMeshName(), partName);
        boolean crossing = crossesCentre(riggedMeshStruct, selection);

        characterHistoryBranch.begin(characterMeshDocumentInstance);

        for (int f = 0; f < riggedMeshStruct.getFaceCount(); f++) {

            if (!CharacterMeshUtility.isFaceSelected(riggedMeshStruct, f, selection))
                continue;

            String side = crossing ? "" : resolveSide(riggedMeshStruct, f);

            riggedMeshStruct.setFaceStamp(
                    f,
                    partName.isEmpty()
                            ? EngineSetting.INDEX_NOT_FOUND
                            : riggedMeshStruct.resolveStamp(new MeshStampStruct(partName, side, stampName)));
        }

        if (!characterMeshBranch.finishEdit(characterMeshDocumentInstance) || rigBefore == null)
            return;

        ArpgObjectStruct rigAfter = rigBefore.deepCopy();

        writeRecords(riggedMeshStruct, rigAfter);

        if (!rigAfter.equals(rigBefore))
            characterRigBranch.replaceRig(rigAfter);
    }

    private static String toStampName(String meshName, String partName) {

        int folderEnd = meshName.lastIndexOf(InfoSetting.INFO_FOLDER_SEPARATOR);
        String folder = folderEnd > 0 ? FileUtility.getFileName(meshName.substring(0, folderEnd)) : "";
        String stem = FileUtility.getFileName(meshName);

        if (stem.endsWith(CharacterEditorSetting.CHARACTER_HAIR_MESH_SUFFIX))
            stem = stem.substring(0, stem.length() - CharacterEditorSetting.CHARACTER_HAIR_MESH_SUFFIX.length());

        return folder.isEmpty()
                ? stem + partName
                : folder + InfoSetting.INFO_FOLDER_SEPARATOR + stem + partName;
    }

    private static boolean crossesCentre(RiggedMeshStruct riggedMeshStruct, BooleanArrayList selection) {

        for (int f = 0; f < riggedMeshStruct.getFaceCount(); f++) {

            if (!CharacterMeshUtility.isFaceSelected(riggedMeshStruct, f, selection))
                continue;

            float low = Float.POSITIVE_INFINITY;
            float high = Float.NEGATIVE_INFINITY;

            for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(f); c++) {
                low = Math.min(low, riggedMeshStruct.getX(riggedMeshStruct.getFaceVertex(f, c)));
                high = Math.max(high, riggedMeshStruct.getX(riggedMeshStruct.getFaceVertex(f, c)));
            }

            if (low <= 0f && high >= 0f)
                return true;
        }

        return false;
    }

    private static String resolveSide(RiggedMeshStruct riggedMeshStruct, int faceIndex) {
        return CharacterMeshUtility.toStampSide(
                riggedMeshStruct.getX(riggedMeshStruct.getFaceVertex(faceIndex, 0)) > 0f
                        ? CharacterEditorSetting.CHARACTER_MESH_BONE_SUFFIX_LEFT
                        : CharacterEditorSetting.CHARACTER_MESH_BONE_SUFFIX_RIGHT);
    }

    // Records \\

    private void writeRecords(RiggedMeshStruct riggedMeshStruct, ArpgObjectStruct rigArpg) {

        RigHandle rigHandle = riggedMeshStruct.getRigHandle();
        int partCount = riggedMeshStruct.getStampCount();

        if (partCount == 0)
            return;

        int boneCount = rigHandle.getBoneCount();
        int total = boneCount * partCount;

        if (boneTotals.length < total)
            this.boneTotals = new float[total];

        for (int i = 0; i < total; i++)
            boneTotals[i] = 0f;

        for (int f = 0; f < riggedMeshStruct.getFaceCount(); f++) {

            int part = riggedMeshStruct.getFaceStamp(f);

            for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(f)
                    && part != EngineSetting.INDEX_NOT_FOUND; c++) {

                int v = riggedMeshStruct.getFaceVertex(f, c);

                for (int n = 0; n < riggedMeshStruct.getInfluenceCount(v); n++)
                    boneTotals[riggedMeshStruct.getInfluenceBone(v, n) * partCount + part] +=
                            riggedMeshStruct.getInfluenceWeight(v, n);
            }
        }

        ArpgArrayStruct previous = ArpgUtility.hasArray(rigArpg, CharacterEditorSetting.CHARACTER_RIG_FIELD_STAMPS)
                ? rigArpg.getAsArray(CharacterEditorSetting.CHARACTER_RIG_FIELD_STAMPS)
                : new ArpgArrayStruct();
        ArpgArrayStruct stamps = new ArpgArrayStruct();

        for (int p = 0; p < partCount; p++)
            if (CharacterMeshUtility.hasStampFaces(riggedMeshStruct, p))
                requireRecord(stamps, riggedMeshStruct.getStamp(p).getRecordName());

        for (int b = 0; b < boneCount; b++) {

            String recordName = findStrongest(riggedMeshStruct, b);

            if (recordName == null)
                recordName = findRecordName(previous, rigHandle.getBone(b).getName());

            if (recordName == null)
                recordName = rigHandle.getBone(b).getParentIndex() != EngineSetting.INDEX_NOT_FOUND
                        ? findRecordName(
                                stamps, rigHandle.getBone(rigHandle.getBone(b).getParentIndex()).getName())
                        : null;

            if (recordName != null)
                requireRecord(stamps, recordName)
                        .getAsArray(CharacterEditorSetting.CHARACTER_RIG_FIELD_BONES)
                        .add(rigHandle.getBone(b).getName());
        }

        for (int i = stamps.size() - 1; i >= 0; i--)
            if (stamps.get(i).getAsObject().getAsArray(
                    CharacterEditorSetting.CHARACTER_RIG_FIELD_BONES).size() == 0)
                stamps.remove(i);

        rigArpg.add(CharacterEditorSetting.CHARACTER_RIG_FIELD_STAMPS, stamps);
    }

    private String findStrongest(RiggedMeshStruct riggedMeshStruct, int boneIndex) {

        int partCount = riggedMeshStruct.getStampCount();
        int strongest = EngineSetting.INDEX_NOT_FOUND;
        float best = 0f;

        for (int p = 0; p < partCount; p++)
            if (boneTotals[boneIndex * partCount + p] > best) {
                best = boneTotals[boneIndex * partCount + p];
                strongest = p;
            }

        return strongest != EngineSetting.INDEX_NOT_FOUND
                ? riggedMeshStruct.getStamp(strongest).getRecordName()
                : null;
    }

    private static ArpgObjectStruct requireRecord(ArpgArrayStruct stamps, String recordName) {

        for (int i = 0; i < stamps.size(); i++)
            if (recordName.equals(readName(stamps.get(i).getAsObject())))
                return stamps.get(i).getAsObject();

        ArpgObjectStruct recordArpg = new ArpgObjectStruct();

        recordArpg.addProperty(CharacterEditorSetting.CHARACTER_RIG_FIELD_NAME, recordName);
        recordArpg.add(CharacterEditorSetting.CHARACTER_RIG_FIELD_BONES, new ArpgArrayStruct());
        stamps.add(recordArpg);

        return recordArpg;
    }

    private static String findRecordName(ArpgArrayStruct stamps, String boneName) {

        for (int i = 0; i < stamps.size(); i++)
            if (holdsName(
                    stamps.get(i).getAsObject().getAsArray(CharacterEditorSetting.CHARACTER_RIG_FIELD_BONES),
                    boneName))
                return readName(stamps.get(i).getAsObject());

        return null;
    }

    private static boolean holdsName(ArpgArrayStruct names, String name) {

        for (int i = 0; i < names.size(); i++)
            if (name.equals(names.get(i).getAsString()))
                return true;

        return false;
    }

    private static String readName(ArpgObjectStruct entryArpg) {
        return ArpgUtility.getString(entryArpg, CharacterEditorSetting.CHARACTER_RIG_FIELD_NAME, "");
    }

    // Save \\

    void saveParts(CharacterMeshDocumentInstance characterMeshDocumentInstance) {

        if (!characterEditorManager.syncRig())
            return;

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();

        characterMeshBranch.endShapeEdits();
        meshManager.settleRiggedNormals(riggedMeshStruct);

        if (!flagPartsToWork(characterMeshDocumentInstance))
            return;

        int saved = 0;

        for (int p = 0; p < riggedMeshStruct.getStampCount(); p++) {

            if (!partFlags.getBoolean(p) || !CharacterMeshUtility.hasStampFaces(riggedMeshStruct, p)
                    || hasFlaggedLeft(riggedMeshStruct, p))
                continue;

            MeshStampStruct meshStampStruct = riggedMeshStruct.getStamp(p);
            String stampName = meshStampStruct.getStampName().isEmpty()
                    ? toStampName(characterMeshDocumentInstance.getMeshName(), meshStampStruct.getRecordName())
                    : meshStampStruct.getStampName();
            ArpgObjectStruct stampArpg = cut(characterMeshDocumentInstance, p, stampName);

            if (stampArpg == null) {
                characterEditorManager.setStatusMessage(
                        CharacterEditorSetting.CHARACTER_PART_MESSAGE_NO_BONES + meshStampStruct.getRecordName());
                return;
            }

            if (!infoManager.writeDocument(InfoSetting.INFO_SCHEMA_STAMPS, stampName, stampArpg)) {
                characterEditorManager.setStatusMessage(infoManager.getRefusal());
                return;
            }

            saved++;
        }

        characterEditorManager.setStatusMessage(saved + CharacterEditorSetting.CHARACTER_PART_MESSAGE_SAVED);
    }

    private boolean flagPartsToWork(CharacterMeshDocumentInstance characterMeshDocumentInstance) {

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();

        if (flagSelectedParts(characterMeshDocumentInstance) > 0)
            return true;

        for (int p = 0; p < partFlags.size(); p++)
            partFlags.set(p, true);

        if (riggedMeshStruct.getStampCount() > 0)
            return true;

        characterEditorManager.setStatusMessage(CharacterEditorSetting.CHARACTER_PART_MESSAGE_NONE);

        return false;
    }

    private boolean hasFlaggedLeft(RiggedMeshStruct riggedMeshStruct, int part) {

        MeshStampStruct meshStampStruct = riggedMeshStruct.getStamp(part);
        String left = CharacterMeshUtility.toStampSide(CharacterEditorSetting.CHARACTER_MESH_BONE_SUFFIX_LEFT);

        if (meshStampStruct.getSide().isEmpty() || meshStampStruct.getSide().equals(left))
            return false;

        int leftPart = riggedMeshStruct.findStamp(meshStampStruct.getRecordName(), left);

        return leftPart != EngineSetting.INDEX_NOT_FOUND && partFlags.getBoolean(leftPart)
                && CharacterMeshUtility.hasStampFaces(riggedMeshStruct, leftPart);
    }

    // Cut \\

    private ArpgObjectStruct cut(
            CharacterMeshDocumentInstance characterMeshDocumentInstance,
            int part,
            String stampName) {

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();
        RigHandle rigHandle = riggedMeshStruct.getRigHandle();
        ArpgObjectStruct rigArpg = characterRigBranch.copyRig();
        MeshStampStruct meshStampStruct = riggedMeshStruct.getStamp(part);
        String side = CharacterMeshUtility.toBoneSide(meshStampStruct.getSide());

        if (rigArpg == null || !collectOwnBones(rigHandle, rigArpg, meshStampStruct.getRecordName(), side))
            return null;

        collectNeighbours(riggedMeshStruct, rigArpg, part);

        int top = 0;

        while (!ownBones.getBoolean(top) || isOwn(rigHandle.getBone(top).getParentIndex()))
            top++;

        TransformUtility.getTranslation(rigHandle.getBindWorldMatrix(top), origin);
        origin.set(
                CharacterViewUtility.round(origin.x), CharacterViewUtility.round(origin.y),
                CharacterViewUtility.round(origin.z));

        ArpgObjectStruct stampArpg = new ArpgObjectStruct();

        stampArpg.addProperty(
                StampSetting.STAMP_FIELD_DISPLAY_NAME,
                toDisplayName(stampName, meshStampStruct.getRecordName()));
        stampArpg.addProperty(StampSetting.STAMP_FIELD_PART, meshStampStruct.getRecordName());
        stampArpg.addProperty(StampSetting.STAMP_FIELD_CATEGORY, toCategoryName(meshStampStruct.getRecordName()));

        writeBones(rigHandle, rigArpg, stampArpg);
        writeLayers(rigArpg, stampArpg);
        writeHandles(rigHandle, rigArpg, stampArpg);

        RigHandle stampRigHandle = rigManager.buildDetachedRig(
                StampSetting.STAMP_RIG_PREFIX + stampName, StampRigUtility.toRigArpg(stampArpg, stampName));
        RiggedMeshStruct stampRiggedMeshStruct = copyPart(riggedMeshStruct, stampRigHandle, part);

        writeOtherUVs(characterMeshDocumentInstance, stampRiggedMeshStruct, part, stampArpg);
        writeJoints(riggedMeshStruct, stampRiggedMeshStruct, part, stampArpg);
        writeAnimations(side, stampArpg);

        return meshManager.toRiggedMeshArpg(stampRiggedMeshStruct, stampArpg);
    }

    private boolean isOwn(int boneIndex) {
        return boneIndex != EngineSetting.INDEX_NOT_FOUND && ownBones.getBoolean(boneIndex);
    }

    private boolean isKept(int boneIndex) {
        return boneIndex != EngineSetting.INDEX_NOT_FOUND
                && (ownBones.getBoolean(boneIndex) || neighbourBones.getBoolean(boneIndex));
    }

    private boolean collectOwnBones(RigHandle rigHandle, ArpgObjectStruct rigArpg, String recordName, String side) {

        ArpgArrayStruct stamps = ArpgUtility.hasArray(rigArpg, CharacterEditorSetting.CHARACTER_RIG_FIELD_STAMPS)
                ? rigArpg.getAsArray(CharacterEditorSetting.CHARACTER_RIG_FIELD_STAMPS)
                : new ArpgArrayStruct();
        boolean found = false;

        ownBones.clear();
        ownBones.size(rigHandle.getBoneCount());

        for (int b = 0; b < rigHandle.getBoneCount(); b++) {

            String boneName = rigHandle.getBone(b).getName();
            boolean own = recordName.equals(findRecordName(stamps, boneName))
                    && (side.isEmpty() || side.equals(CharacterMeshUtility.toSideSuffix(boneName)));

            ownBones.set(b, own);
            found |= own;
        }

        return found;
    }

    private void collectNeighbours(RiggedMeshStruct riggedMeshStruct, ArpgObjectStruct rigArpg, int part) {

        RigHandle rigHandle = riggedMeshStruct.getRigHandle();

        neighbourBones.clear();
        neighbourBones.size(rigHandle.getBoneCount());

        for (int f = 0; f < riggedMeshStruct.getFaceCount(); f++)
            if (riggedMeshStruct.getFaceStamp(f) == part)
                for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(f); c++) {

                    int v = riggedMeshStruct.getFaceVertex(f, c);

                    for (int n = 0; n < riggedMeshStruct.getInfluenceCount(v); n++)
                        noteNeighbour(riggedMeshStruct.getInfluenceBone(v, n));
                }

        for (int b = 0; b < rigHandle.getBoneCount(); b++)
            if (ownBones.getBoolean(b))
                noteNeighbour(rigHandle.getBone(b).getParentIndex());

        ArpgArrayStruct chains = readArray(rigArpg, CharacterEditorSetting.CHARACTER_RIG_FIELD_IK);

        for (int i = 0; i < chains.size(); i++) {

            ArpgArrayStruct chainBones =
                    chains.get(i).getAsObject().getAsArray(CharacterEditorSetting.CHARACTER_RIG_FIELD_BONES);

            if (isOwnChain(rigHandle, chainBones))
                for (int b = 0; b < chainBones.size(); b++)
                    noteNeighbour(rigHandle.getBoneIndex(chainBones.get(b).getAsString()));
        }
    }

    private boolean isOwnChain(RigHandle rigHandle, ArpgArrayStruct chainBones) {
        return isOwn(rigHandle.getBoneIndex(chainBones.get(chainBones.size() - 1).getAsString()));
    }

    private void noteNeighbour(int boneIndex) {
        if (boneIndex != EngineSetting.INDEX_NOT_FOUND && !ownBones.getBoolean(boneIndex))
            neighbourBones.set(boneIndex, true);
    }

    private static ArpgArrayStruct readArray(ArpgObjectStruct arpg, String key) {
        return ArpgUtility.hasArray(arpg, key) ? arpg.getAsArray(key) : new ArpgArrayStruct();
    }

    // Rig \\

    private void writeBones(RigHandle rigHandle, ArpgObjectStruct rigArpg, ArpgObjectStruct stampArpg) {

        ArpgArrayStruct bones = rigArpg.getAsArray(CharacterEditorSetting.CHARACTER_RIG_FIELD_BONES);
        ArpgArrayStruct own = new ArpgArrayStruct();
        ArpgArrayStruct neighbours = new ArpgArrayStruct();

        for (int b = 0; b < rigHandle.getBoneCount(); b++) {

            if (!isKept(b))
                continue;

            ArpgObjectStruct boneArpg = bones.get(b).getAsObject().deepCopy();
            int parent = rigHandle.getBone(b).getParentIndex();

            if (!isKept(parent) || neighbourBones.getBoolean(b) && ownBones.getBoolean(parent))
                standAlone(rigHandle.getBindWorldMatrix(b), boneArpg);

            if (neighbourBones.getBoolean(b)) {
                boneArpg.remove(CharacterEditorSetting.CHARACTER_RIG_FIELD_SLIDERS);
                neighbours.add(boneArpg);
            } else
                own.add(boneArpg);
        }

        stampArpg.add(StampSetting.STAMP_FIELD_BONES, own);

        if (neighbours.size() > 0)
            stampArpg.add(StampSetting.STAMP_FIELD_NEIGHBOURS, neighbours);
    }

    private void standAlone(Matrix4 world, ArpgObjectStruct boneArpg) {

        ArpgObjectStruct position = new ArpgObjectStruct();

        TransformUtility.getTranslation(world, centreScratch);
        position.addProperty(EngineSetting.AXIS_KEYS[EngineSetting.AXIS_X], centreScratch.x - origin.x);
        position.addProperty(EngineSetting.AXIS_KEYS[EngineSetting.AXIS_Y], centreScratch.y - origin.y);
        position.addProperty(EngineSetting.AXIS_KEYS[EngineSetting.AXIS_Z], centreScratch.z - origin.z);
        boneArpg.remove(CharacterEditorSetting.CHARACTER_RIG_FIELD_PARENT);
        boneArpg.add(CharacterEditorSetting.CHARACTER_EDITOR_FIELD_POSITION, position);
        CharacterPoseUtility.extractRotation(world, rotationScratch);
        normalScratch.set(0f, 0f, 0f);
        CharacterPoseUtility.toEuler(rotationScratch, normalScratch, eulerScratch);
        boneArpg.add(
                CharacterEditorSetting.CHARACTER_EDITOR_FIELD_ROTATION,
                CharacterViewUtility.toVector(eulerScratch.x, eulerScratch.y, eulerScratch.z));
    }

    private void writeLayers(ArpgObjectStruct rigArpg, ArpgObjectStruct stampArpg) {

        ArpgArrayStruct layers = readArray(rigArpg, CharacterEditorSetting.CHARACTER_RIG_FIELD_PARTS);
        ArpgArrayStruct ownNames = toNames(stampArpg.getAsArray(StampSetting.STAMP_FIELD_BONES));
        ArpgArrayStruct kept = new ArpgArrayStruct();

        for (int i = 0; i < layers.size(); i++) {

            ArpgObjectStruct layerArpg = layers.get(i).getAsObject().deepCopy();
            ArpgArrayStruct layerBones = layerArpg.getAsArray(CharacterEditorSetting.CHARACTER_RIG_FIELD_BONES);
            ArpgArrayStruct keptBones = new ArpgArrayStruct();

            for (int b = 0; b < layerBones.size(); b++)
                if (holdsName(ownNames, layerBones.get(b).getAsString()))
                    keptBones.add(layerBones.get(b).getAsString());

            if (keptBones.size() == 0)
                continue;

            layerArpg.add(CharacterEditorSetting.CHARACTER_RIG_FIELD_BONES, keptBones);
            kept.add(layerArpg);
        }

        if (kept.size() > 0)
            stampArpg.add(StampSetting.STAMP_FIELD_PARTS, kept);
    }

    private static ArpgArrayStruct toNames(ArpgArrayStruct entries) {

        ArpgArrayStruct names = new ArpgArrayStruct();

        for (int i = 0; i < entries.size(); i++)
            names.add(readName(entries.get(i).getAsObject()));

        return names;
    }

    private void writeHandles(RigHandle rigHandle, ArpgObjectStruct rigArpg, ArpgObjectStruct stampArpg) {

        ArpgArrayStruct chains = readArray(rigArpg, CharacterEditorSetting.CHARACTER_RIG_FIELD_IK);
        ArpgArrayStruct colliders = readArray(rigArpg, CharacterEditorSetting.CHARACTER_RIG_FIELD_COLLIDERS);
        ArpgArrayStruct springs = readArray(rigArpg, CharacterEditorSetting.CHARACTER_RIG_FIELD_SPRINGS);
        ArpgArrayStruct keptChains = new ArpgArrayStruct();
        ArpgArrayStruct keptColliders = new ArpgArrayStruct();
        ArpgArrayStruct keptSprings = new ArpgArrayStruct();

        for (int i = 0; i < chains.size(); i++)
            if (isOwnChain(
                    rigHandle,
                    chains.get(i).getAsObject().getAsArray(CharacterEditorSetting.CHARACTER_RIG_FIELD_BONES)))
                keptChains.add(chains.get(i).getAsObject().deepCopy());

        for (int i = 0; i < colliders.size(); i++)
            if (isOwn(rigHandle.getBoneIndex(ArpgUtility.validateString(
                    colliders.get(i).getAsObject(), CharacterEditorSetting.CHARACTER_RIG_FIELD_BONE))))
                keptColliders.add(colliders.get(i).getAsObject().deepCopy());

        for (int i = 0; i < springs.size(); i++) {

            ArpgObjectStruct springArpg = springs.get(i).getAsObject().deepCopy();

            if (!isOwnChain(rigHandle, springArpg.getAsArray(CharacterEditorSetting.CHARACTER_RIG_FIELD_BONES)))
                continue;

            keepColliders(springArpg, toNames(keptColliders));
            keptSprings.add(springArpg);
        }

        addFilled(stampArpg, StampSetting.STAMP_FIELD_IK, keptChains);
        addFilled(stampArpg, StampSetting.STAMP_FIELD_COLLIDERS, keptColliders);
        addFilled(stampArpg, StampSetting.STAMP_FIELD_SPRINGS, keptSprings);
    }

    private static void keepColliders(ArpgObjectStruct springArpg, ArpgArrayStruct colliderNames) {

        ArpgArrayStruct names = readArray(springArpg, CharacterEditorSetting.CHARACTER_RIG_FIELD_COLLIDERS);
        ArpgArrayStruct kept = new ArpgArrayStruct();

        for (int i = 0; i < names.size(); i++)
            if (holdsName(colliderNames, names.get(i).getAsString()))
                kept.add(names.get(i).getAsString());

        if (names.size() > 0)
            springArpg.add(CharacterEditorSetting.CHARACTER_RIG_FIELD_COLLIDERS, kept);
    }

    private static void addFilled(ArpgObjectStruct stampArpg, String key, ArpgArrayStruct entries) {
        if (entries.size() > 0)
            stampArpg.add(key, entries);
    }

    // Mesh \\

    private RiggedMeshStruct copyPart(RiggedMeshStruct riggedMeshStruct, RigHandle stampRigHandle, int part) {

        RigHandle rigHandle = riggedMeshStruct.getRigHandle();
        RiggedMeshStruct stampRiggedMeshStruct = new RiggedMeshStruct(stampRigHandle);

        stampBones.clear();

        for (int b = 0; b < rigHandle.getBoneCount(); b++)
            stampBones.add(isKept(b) ? stampRigHandle.getBoneIndex(rigHandle.getBone(b).getName()) : 0);

        vertexRemap.clear();

        for (int v = 0; v < riggedMeshStruct.getVertexCount(); v++)
            vertexRemap.add(EngineSetting.INDEX_NOT_FOUND);

        for (int f = 0; f < riggedMeshStruct.getFaceCount(); f++)
            if (riggedMeshStruct.getFaceStamp(f) == part)
                copyFace(riggedMeshStruct, stampRiggedMeshStruct, f);

        copyMorphs(riggedMeshStruct, stampRiggedMeshStruct);

        long[] seams = riggedMeshStruct.getSortedSeams();

        for (int i = 0; i < seams.length; i++) {

            int a = vertexRemap.getInt(RiggedMeshStruct.getSeamVertex(seams[i], 0));
            int b = vertexRemap.getInt(RiggedMeshStruct.getSeamVertex(seams[i], 1));

            if (a != EngineSetting.INDEX_NOT_FOUND && b != EngineSetting.INDEX_NOT_FOUND)
                stampRiggedMeshStruct.setSeam(a, b, true);
        }

        return stampRiggedMeshStruct;
    }

    private void copyFace(RiggedMeshStruct riggedMeshStruct, RiggedMeshStruct stampRiggedMeshStruct, int faceIndex) {

        int texture = stampRiggedMeshStruct.resolveTexture(
                riggedMeshStruct.getTextureName(riggedMeshStruct.getFaceTexture(faceIndex)));
        int first = copyVertex(
                riggedMeshStruct, stampRiggedMeshStruct,
                riggedMeshStruct.getFaceVertex(faceIndex, GeometrySetting.QUAD_CORNER_FIRST));
        int second = copyVertex(
                riggedMeshStruct, stampRiggedMeshStruct,
                riggedMeshStruct.getFaceVertex(faceIndex, GeometrySetting.QUAD_CORNER_SECOND));
        int third = copyVertex(
                riggedMeshStruct, stampRiggedMeshStruct,
                riggedMeshStruct.getFaceVertex(faceIndex, GeometrySetting.QUAD_CORNER_THIRD));
        int copy = riggedMeshStruct.isTriangle(faceIndex)
                ? stampRiggedMeshStruct.addTriangle(first, second, third, texture)
                : stampRiggedMeshStruct.addFace(
                        first, second, third,
                        copyVertex(
                                riggedMeshStruct, stampRiggedMeshStruct,
                                riggedMeshStruct.getFaceVertex(faceIndex, GeometrySetting.QUAD_CORNER_FOURTH)),
                        texture);

        stampRiggedMeshStruct.setFaceZone(copy, riggedMeshStruct.getFaceZone(faceIndex));

        if (riggedMeshStruct.hasAuthoredUVs(faceIndex))
            for (int c = 0; c < RenderSetting.QUAD_VERTEX_COUNT; c++)
                stampRiggedMeshStruct.setFaceUV(
                        copy, c, riggedMeshStruct.getFaceU(faceIndex, c), riggedMeshStruct.getFaceV(faceIndex, c));

        stampRiggedMeshStruct.setFacePins(copy, riggedMeshStruct.getFacePins(faceIndex));
    }

    private int copyVertex(RiggedMeshStruct riggedMeshStruct, RiggedMeshStruct stampRiggedMeshStruct, int vertexIndex) {

        int copy = vertexRemap.getInt(vertexIndex);

        if (copy != EngineSetting.INDEX_NOT_FOUND)
            return copy;

        copy = stampRiggedMeshStruct.addVertex(
                CharacterMeshUtility.settle(riggedMeshStruct.getX(vertexIndex) - origin.x),
                CharacterMeshUtility.settle(riggedMeshStruct.getY(vertexIndex) - origin.y),
                CharacterMeshUtility.settle(riggedMeshStruct.getZ(vertexIndex) - origin.z));
        vertexRemap.set(vertexIndex, copy);

        for (int n = 0; n < riggedMeshStruct.getInfluenceCount(vertexIndex); n++)
            stampRiggedMeshStruct.addInfluence(
                    copy, stampBones.getInt(riggedMeshStruct.getInfluenceBone(vertexIndex, n)),
                    riggedMeshStruct.getInfluenceWeight(vertexIndex, n));

        for (int ch = 0; ch < GeometrySetting.RIGGED_MESH_MASK_CHANNELS.length; ch++)
            stampRiggedMeshStruct.setMask(copy, ch, riggedMeshStruct.getMask(vertexIndex, ch));

        stampRiggedMeshStruct.setNormal(copy, riggedMeshStruct.getNormal(vertexIndex));

        return copy;
    }

    private void copyMorphs(RiggedMeshStruct riggedMeshStruct, RiggedMeshStruct stampRiggedMeshStruct) {
        for (int m = 0; m < riggedMeshStruct.getMorphCount(); m++)
            for (int e = 0; e < riggedMeshStruct.getMorphEntryCount(m); e++) {

                int vertexIndex = vertexRemap.getInt(riggedMeshStruct.getMorphVertex(m, e));

                if (vertexIndex != EngineSetting.INDEX_NOT_FOUND)
                    stampRiggedMeshStruct.setMorphDelta(
                            stampRiggedMeshStruct.resolveMorph(riggedMeshStruct.getMorphName(m)), vertexIndex,
                            riggedMeshStruct.getMorphDelta(m, e, EngineSetting.AXIS_X),
                            riggedMeshStruct.getMorphDelta(m, e, EngineSetting.AXIS_Y),
                            riggedMeshStruct.getMorphDelta(m, e, EngineSetting.AXIS_Z));
            }
    }

    // Other Side \\

    private void writeOtherUVs(
            CharacterMeshDocumentInstance characterMeshDocumentInstance,
            RiggedMeshStruct stampRiggedMeshStruct,
            int part,
            ArpgObjectStruct stampArpg) {

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();
        MeshStampStruct meshStampStruct = riggedMeshStruct.getStamp(part);

        if (meshStampStruct.getSide().isEmpty())
            return;

        int other = CharacterMeshUtility.resolveTwinStamp(riggedMeshStruct, part);
        IntArrayList mirrorVertices = characterSelectionBranch.resolveMirror(characterMeshDocumentInstance);

        otherFaces.clear();

        for (int f = 0; f < riggedMeshStruct.getFaceCount(); f++)
            if (riggedMeshStruct.getFaceStamp(f) == other)
                for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(f); c++)
                    otherFaces.put(
                            CharacterLoopUtility.toDirectedKey(
                                    riggedMeshStruct.getFaceVertex(f, c),
                                    riggedMeshStruct.getFaceVertex(f, riggedMeshStruct.getNextCorner(f, c))),
                            f);

        float[] otherUVs = new float[stampRiggedMeshStruct.getFaceCount() * GeometrySetting.MESH_QUAD_UV_FLOATS];
        int written = 0;

        for (int f = 0; f < riggedMeshStruct.getFaceCount(); f++) {

            if (riggedMeshStruct.getFaceStamp(f) != part)
                continue;

            int otherFace = findOtherFace(riggedMeshStruct, mirrorVertices, f);

            if (otherFace == EngineSetting.INDEX_NOT_FOUND)
                return;

            for (int c = 0; c < RenderSetting.QUAD_VERTEX_COUNT; c++) {

                int corner = findCorner(
                        riggedMeshStruct, otherFace, mirrorVertices.getInt(riggedMeshStruct.getFaceVertex(f, c)));

                if (corner == EngineSetting.INDEX_NOT_FOUND)
                    return;

                otherUVs[written++] = riggedMeshStruct.getFaceU(otherFace, corner);
                otherUVs[written++] = riggedMeshStruct.getFaceV(otherFace, corner);
            }
        }

        stampArpg.add(StampSetting.STAMP_FIELD_OTHER_UVS, ArpgUtility.toBuffer(otherUVs, written));
    }

    private int findOtherFace(RiggedMeshStruct riggedMeshStruct, IntArrayList mirrorVertices, int faceIndex) {

        int from = mirrorVertices.getInt(riggedMeshStruct.getFaceVertex(faceIndex, GeometrySetting.QUAD_CORNER_SECOND));
        int to = mirrorVertices.getInt(riggedMeshStruct.getFaceVertex(faceIndex, GeometrySetting.QUAD_CORNER_FIRST));

        if (from == EngineSetting.INDEX_NOT_FOUND || to == EngineSetting.INDEX_NOT_FOUND)
            return EngineSetting.INDEX_NOT_FOUND;

        int otherFace = otherFaces.get(CharacterLoopUtility.toDirectedKey(from, to));

        return otherFace != EngineSetting.INDEX_NOT_FOUND && riggedMeshStruct.hasAuthoredUVs(otherFace)
                ? otherFace
                : EngineSetting.INDEX_NOT_FOUND;
    }

    private static int findCorner(RiggedMeshStruct riggedMeshStruct, int faceIndex, int vertexIndex) {

        for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(faceIndex); c++)
            if (riggedMeshStruct.getFaceVertex(faceIndex, c) == vertexIndex)
                return c;

        return EngineSetting.INDEX_NOT_FOUND;
    }

    // Joints \\

    private void writeJoints(
            RiggedMeshStruct riggedMeshStruct,
            RiggedMeshStruct stampRiggedMeshStruct,
            int part,
            ArpgObjectStruct stampArpg) {

        RigHandle rigHandle = riggedMeshStruct.getRigHandle();
        RigHandle stampRigHandle = stampRiggedMeshStruct.getRigHandle();

        vertexParts.clear();

        for (int v = 0; v < stampRiggedMeshStruct.getVertexCount(); v++)
            vertexParts.add(EngineSetting.INDEX_NOT_FOUND);

        for (int f = 0; f < riggedMeshStruct.getFaceCount(); f++) {

            int other = riggedMeshStruct.getFaceStamp(f);

            if (other == part || other == EngineSetting.INDEX_NOT_FOUND)
                continue;

            for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(f); c++) {

                int copy = vertexRemap.getInt(riggedMeshStruct.getFaceVertex(f, c));

                if (copy != EngineSetting.INDEX_NOT_FOUND)
                    vertexParts.set(copy, other);
            }
        }

        if (boneTotals.length < stampRigHandle.getBoneCount())
            this.boneTotals = new float[stampRigHandle.getBoneCount()];

        int loopCount =
                CharacterLoopUtility.collectLoops(stampRiggedMeshStruct, null, directedEdges, loopNext, loops);
        int hostPart = findHostPart(riggedMeshStruct, rigHandle);
        ArpgArrayStruct sockets = new ArpgArrayStruct();

        for (int i = 0; i < loopCount; i++) {

            IntArrayList loop = loops.get(i);
            int other = vertexParts.getInt(loop.getInt(0));

            if (other == EngineSetting.INDEX_NOT_FOUND)
                continue;

            ArpgObjectStruct jointArpg = writeJoint(stampRiggedMeshStruct, loop);

            if (other == hostPart) {
                stampArpg.add(StampSetting.STAMP_FIELD_PLUG, jointArpg);
                continue;
            }

            MeshStampStruct otherMeshStampStruct = riggedMeshStruct.getStamp(other);

            jointArpg.addProperty(
                    StampSetting.STAMP_FIELD_NAME,
                    otherMeshStampStruct.getRecordName()
                            + CharacterMeshUtility.toBoneSide(otherMeshStampStruct.getSide()));
            jointArpg.addProperty(
                    StampSetting.STAMP_FIELD_BONE,
                    findOwnBone(
                            rigHandle,
                            stampRigHandle.getBone(
                                    CharacterLoopUtility.resolveHeaviestBone(
                                            stampRiggedMeshStruct, loop, boneTotals)).getName()));
            sockets.add(jointArpg);
        }

        addFilled(stampArpg, StampSetting.STAMP_FIELD_SOCKETS, sockets);
    }

    private String findOwnBone(RigHandle rigHandle, String boneName) {

        int own = rigHandle.getBoneIndex(boneName);

        while (own != EngineSetting.INDEX_NOT_FOUND && !ownBones.getBoolean(own))
            own = rigHandle.getBone(own).getParentIndex();

        return rigHandle.getBone(own != EngineSetting.INDEX_NOT_FOUND ? own : ownBones.indexOf(true)).getName();
    }

    private int findHostPart(RiggedMeshStruct riggedMeshStruct, RigHandle rigHandle) {

        ArpgArrayStruct stamps =
                readArray(characterRigBranch.copyRig(), CharacterEditorSetting.CHARACTER_RIG_FIELD_STAMPS);

        for (int b = 0; b < rigHandle.getBoneCount(); b++) {

            int parent = rigHandle.getBone(b).getParentIndex();

            if (!ownBones.getBoolean(b) || parent == EngineSetting.INDEX_NOT_FOUND || isOwn(parent))
                continue;

            String boneName = rigHandle.getBone(parent).getName();
            String recordName = findRecordName(stamps, boneName);

            if (recordName == null)
                continue;

            int sided = riggedMeshStruct.findStamp(
                    recordName, CharacterMeshUtility.toStampSide(CharacterMeshUtility.toSideSuffix(boneName)));

            return sided != EngineSetting.INDEX_NOT_FOUND ? sided : riggedMeshStruct.findStamp(recordName, "");
        }

        return EngineSetting.INDEX_NOT_FOUND;
    }

    private ArpgObjectStruct writeJoint(RiggedMeshStruct stampRiggedMeshStruct, IntArrayList loop) {

        ArpgObjectStruct jointArpg = new ArpgObjectStruct();

        CharacterLoopUtility.resolveCentre(stampRiggedMeshStruct, loop, centreScratch);
        CharacterLoopUtility.resolveNormal(stampRiggedMeshStruct, loop, normalScratch);
        jointArpg.add(
                StampSetting.STAMP_FIELD_POSITION,
                CharacterViewUtility.toVector(centreScratch.x, centreScratch.y, centreScratch.z));
        jointArpg.add(
                StampSetting.STAMP_FIELD_NORMAL,
                CharacterViewUtility.toVector(-normalScratch.x, -normalScratch.y, -normalScratch.z));
        jointArpg.addProperty(
                StampSetting.STAMP_FIELD_RADIUS,
                CharacterViewUtility.round(
                        CharacterLoopUtility.resolveRadius(stampRiggedMeshStruct, loop, centreScratch)));

        return jointArpg;
    }

    // Animations \\

    private void writeAnimations(String side, ArpgObjectStruct stampArpg) {

        ObjectArrayList<InfoEntryStruct> clips = infoManager.getEntries(InfoSetting.INFO_SCHEMA_ANIMATIONS);
        String rigName = characterEditorManager.getActiveRigName();
        ArpgArrayStruct boneNames = toNames(stampArpg.getAsArray(StampSetting.STAMP_FIELD_BONES));
        ArpgObjectStruct animationsArpg = new ArpgObjectStruct();

        for (int i = 0; i < clips.size(); i++) {

            ArpgObjectStruct clipArpg = clips.get(i).getArpg();

            if (!rigName.equals(ArpgUtility.getString(clipArpg, AnimationEditorSetting.ANIMATION_EDITOR_FIELD_RIG, "")))
                continue;

            ArpgObjectStruct shareArpg = new ArpgObjectStruct();

            if (side.isEmpty())
                writeTracks(clipArpg, boneNames, "", StampSetting.STAMP_FIELD_TRACKS, shareArpg);
            else {
                writeTracks(
                        clipArpg, boneNames, CharacterEditorSetting.CHARACTER_MESH_BONE_SUFFIX_LEFT,
                        StampSetting.STAMP_FIELD_LEFT, shareArpg);
                writeTracks(
                        clipArpg, boneNames, CharacterEditorSetting.CHARACTER_MESH_BONE_SUFFIX_RIGHT,
                        StampSetting.STAMP_FIELD_RIGHT, shareArpg);
            }

            if (shareArpg.size() > 0)
                animationsArpg.add(clips.get(i).getEntryName(), shareArpg);
        }

        if (animationsArpg.size() > 0)
            stampArpg.add(StampSetting.STAMP_FIELD_ANIMATIONS, animationsArpg);
    }

    private static void writeTracks(
            ArpgObjectStruct clipArpg,
            ArpgArrayStruct boneNames,
            String side,
            String group,
            ArpgObjectStruct shareArpg) {

        ArpgObjectStruct tracksArpg = new ArpgObjectStruct();
        ArpgObjectStruct partsArpg =
                CharacterViewUtility.findObject(clipArpg, AnimationEditorSetting.ANIMATION_EDITOR_FIELD_PARTS);

        copyTracks(clipArpg, boneNames, side, tracksArpg);

        if (partsArpg != null)
            for (String partName : partsArpg.keySet())
                copyTracks(partsArpg.getAsObject(partName), boneNames, side, tracksArpg);

        if (tracksArpg.size() > 0)
            shareArpg.add(group, tracksArpg);
    }

    private static void copyTracks(
            ArpgObjectStruct layerArpg,
            ArpgArrayStruct boneNames,
            String side,
            ArpgObjectStruct tracksArpg) {

        ArpgObjectStruct layerTracksArpg =
                CharacterViewUtility.findObject(layerArpg, AnimationEditorSetting.ANIMATION_EDITOR_FIELD_TRACKS);

        for (int b = 0; b < boneNames.size() && layerTracksArpg != null; b++) {

            String boneName = boneNames.get(b).getAsString();
            ArpgObjectStruct trackArpg = CharacterViewUtility.findObject(
                    layerTracksArpg,
                    side.isEmpty() ? boneName : CharacterMeshUtility.toSidedBoneName(boneName, side));

            if (trackArpg != null)
                tracksArpg.add(boneName, trackArpg.deepCopy());
        }
    }

    // Names \\

    private static String toDisplayName(String stampName, String recordName) {

        String fileName = FileUtility.getFileName(stampName);
        int folderEnd = stampName.indexOf(InfoSetting.INFO_FOLDER_SEPARATOR);

        if (folderEnd > 0 && folderEnd < fileName.length()
                && fileName.regionMatches(true, 0, stampName, 0, folderEnd))
            fileName = fileName.substring(folderEnd);

        if (fileName.length() > recordName.length() && fileName.endsWith(recordName))
            fileName = recordName + fileName.substring(0, fileName.length() - recordName.length());

        return LabelUtility.splitWords(fileName);
    }

    private static String toCategoryName(String recordName) {

        for (int i = 0; i < StampCategory.VALUES.length; i++)
            if (StampCategory.VALUES[i].name().equalsIgnoreCase(recordName))
                return ArpgUtility.toEnumName(StampCategory.VALUES[i]);

        return ArpgUtility.toEnumName(StampCategory.OTHER);
    }

    // Update \\

    void updateParts(CharacterMeshDocumentInstance characterMeshDocumentInstance) {

        if (!characterEditorManager.syncRig())
            return;

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();

        characterMeshBranch.endShapeEdits();

        if (!flagPartsToWork(characterMeshDocumentInstance))
            return;

        ObjectArrayList<CharacterPartPlacementStruct> placements = new ObjectArrayList<>();

        for (int p = 0; p < riggedMeshStruct.getStampCount(); p++) {

            MeshStampStruct meshStampStruct = riggedMeshStruct.getStamp(p);

            if (!partFlags.getBoolean(p) || !CharacterMeshUtility.hasStampFaces(riggedMeshStruct, p)
                    || !stampManager.hasStamp(meshStampStruct.getStampName()))
                continue;

            CharacterPartPlacementStruct characterPartPlacementStruct = new CharacterPartPlacementStruct();

            characterPlacementBranch.resolvePart(
                    riggedMeshStruct, stampManager.getStampHandleFromStampName(meshStampStruct.getStampName()),
                    CharacterMeshUtility.toBoneSide(meshStampStruct.getSide()), characterPartPlacementStruct);

            if (characterPartPlacementStruct.isValid())
                placements.add(characterPartPlacementStruct);
        }

        if (placements.isEmpty()) {
            characterEditorManager.setStatusMessage(CharacterEditorSetting.CHARACTER_PART_MESSAGE_NO_STAMP);
            return;
        }

        if (characterGraftBranch.graft(characterMeshDocumentInstance, placements))
            characterEditorManager.setStatusMessage(
                    placements.size() + CharacterEditorSetting.CHARACTER_PART_MESSAGE_UPDATED);
    }
}
