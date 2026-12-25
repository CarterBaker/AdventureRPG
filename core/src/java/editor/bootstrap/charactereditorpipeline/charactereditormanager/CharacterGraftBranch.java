package editor.bootstrap.charactereditorpipeline.charactereditormanager;

import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.geometrypipeline.mesh.MeshStampStruct;
import application.bootstrap.geometrypipeline.mesh.RiggedMeshStruct;
import application.bootstrap.geometrypipeline.rig.RigHandle;
import application.bootstrap.geometrypipeline.util.PackedNormalUtility;
import application.bootstrap.renderpipeline.RenderSetting;
import editor.bootstrap.charactereditorpipeline.CharacterEditorSetting;
import editor.bootstrap.charactereditorpipeline.charactermesh.CharacterMeshDocumentInstance;
import editor.bootstrap.charactereditorpipeline.charactermesh.CharacterPartPlacementStruct;
import editor.bootstrap.charactereditorpipeline.util.CharacterLoopUtility;
import editor.bootstrap.charactereditorpipeline.util.CharacterMeshUtility;
import editor.bootstrap.charactereditorpipeline.util.CharacterPoseUtility;
import editor.bootstrap.charactereditorpipeline.util.CharacterViewUtility;
import editor.bootstrap.stamppipeline.stamp.StampHandle;
import editor.bootstrap.stamppipeline.stamp.StampSocketStruct;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.mathematics.extras.TransformUtility;
import engine.util.mathematics.matrices.Matrix4;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.booleans.BooleanArrayList;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.ObjectOpenHashSet;

class CharacterGraftBranch extends BranchPackage {

    /*
     * Joins a body part to the character as one edit of its body and rig, the way a modular kit's parts are merged:
     * the part's bones are grafted onto the rig first, each placed in the bind pose where the placement carries it,
     * its top bones under the bone it joins, all renamed for the side they join and numbered past every name the rig
     * holds, with the part's layers and a record of the bones it brought, under the part's name, so the timeline can
     * lay them on a lane of their own; the rig applies live. Then the body opens where the part joins, at the open
     * loop it was aimed at or through a hole cut from the faces within its plug's radius, and the part's vertices
     * and faces come in carried by the placement, weighed onto the grafted bones, with its masks, shape keys,
     * textures, zones, UVs, pins and seams; a mirrored part winds its faces the other way so they still face out.
     * The part's plug loop meets the body's: loops of as many vertices lying close are welded vertex to vertex,
     * blending positions, weights, masks and shape keys; any others are bridged with a strip of faces walked along
     * both rims by length, quads where the rims keep pace and triangles held as quads with one corner doubled where
     * they do not, as edge-loop bridging does. The strip takes the body's texture and UVs, and the edge where the
     * part's own UV island begins is marked as a seam. A root part replaces the whole body. A part whose bones the
     * rig already holds goes back onto them instead: the same part on the body is cut out along its faces, the new
     * one is stood on the rig's own bones, each vertex carried by the bones that weigh it, welded at every rim the
     * two share, and nothing that names those bones, clips, clothes or held items, has to change. A part brings its
     * IK handles, springs and colliders, each left alone where the rig has it, and every face it lays remembers the
     * part. A twin across the body joins in the same edit. Undo takes back the rig and the mesh together. The part's
     * animations then join the rig's clips of their names, through CharacterClipBranch.
     */

    // Internal
    private CharacterEditorManager characterEditorManager;
    private CharacterRigBranch characterRigBranch;
    private CharacterHistoryBranch characterHistoryBranch;
    private CharacterMeshBranch characterMeshBranch;
    private CharacterSculptBranch characterSculptBranch;
    private CharacterWeightBranch characterWeightBranch;
    private CharacterClipBranch characterClipBranch;

    // Placements
    private ObjectArrayList<CharacterPartPlacementStruct> placements;
    private int animated;

    // Rig
    private int number;
    private ObjectOpenHashSet<String> takenNames;
    private ObjectArrayList<Matrix4> graftWorlds;
    private IntArrayList stampBoneRemap;
    private ObjectArrayList<ArpgObjectStruct> graftedParts;
    private ArpgObjectStruct graftedStamp;
    private ObjectArrayList<Matrix4> stampMoves;
    private int graftedStampIndex;

    // Hole
    private BooleanArrayList faceFlags;
    private Long2IntOpenHashMap edgeFaces;
    private IntArrayList faceQueue;

    // Loops
    private LongOpenHashSet directedEdges;
    private IntArrayList loopNext;
    private ObjectArrayList<IntArrayList> loops;
    private ObjectArrayList<IntArrayList> hostLoops;
    private int hostLoopCount;
    private int stampLoopCount;
    private IntArrayList hostLoop;
    private IntArrayList stampLoop;
    private FloatArrayList hostLengths;
    private FloatArrayList stampLengths;

    // Weld
    private IntArrayList vertexReplace;
    private IntArrayList weldVertices;
    private FloatArrayList weldShares;

    // Scratch
    private Vector3 pointScratch;
    private Vector3 centreScratch;
    private Vector3 normalScratch;
    private Vector3 eulerScratch;
    private Vector3 referenceScratch;
    private Matrix4 inverseScratch;
    private Matrix4 localScratch;
    private Matrix4 rotationScratch;
    private Matrix4 blendScratch;

    // Internal \\

    @Override
    protected void create() {

        // Placements
        this.placements = new ObjectArrayList<>();

        // Rig
        this.takenNames = new ObjectOpenHashSet<>();
        this.graftWorlds = new ObjectArrayList<>();
        this.stampBoneRemap = new IntArrayList();
        this.graftedParts = new ObjectArrayList<>();
        this.stampMoves = new ObjectArrayList<>();

        // Hole
        this.faceFlags = new BooleanArrayList();
        this.edgeFaces = new Long2IntOpenHashMap();
        this.edgeFaces.defaultReturnValue(EngineSetting.INDEX_NOT_FOUND);
        this.faceQueue = new IntArrayList();

        // Loops
        this.directedEdges = new LongOpenHashSet();
        this.loopNext = new IntArrayList();
        this.loops = new ObjectArrayList<>();
        this.hostLoops = new ObjectArrayList<>();
        this.hostLoop = new IntArrayList();
        this.stampLoop = new IntArrayList();
        this.hostLengths = new FloatArrayList();
        this.stampLengths = new FloatArrayList();

        // Weld
        this.vertexReplace = new IntArrayList();
        this.weldVertices = new IntArrayList();
        this.weldShares = new FloatArrayList();

        // Scratch
        this.pointScratch = new Vector3();
        this.centreScratch = new Vector3();
        this.normalScratch = new Vector3();
        this.eulerScratch = new Vector3();
        this.referenceScratch = new Vector3();
        this.inverseScratch = new Matrix4();
        this.localScratch = new Matrix4();
        this.rotationScratch = new Matrix4();
        this.blendScratch = new Matrix4();
    }

    @Override
    protected void get() {

        this.characterEditorManager = get(CharacterEditorManager.class);
        this.characterRigBranch = get(CharacterRigBranch.class);
        this.characterHistoryBranch = get(CharacterHistoryBranch.class);
        this.characterMeshBranch = get(CharacterMeshBranch.class);
        this.characterSculptBranch = get(CharacterSculptBranch.class);
        this.characterWeightBranch = get(CharacterWeightBranch.class);
        this.characterClipBranch = get(CharacterClipBranch.class);
    }

    // Graft \\

    void place(
            CharacterMeshDocumentInstance characterMeshDocumentInstance,
            CharacterPartPlacementStruct characterPartPlacementStruct,
            CharacterPartPlacementStruct twinCharacterPartPlacementStruct) {

        boolean swapped = holdsPart(characterMeshDocumentInstance.getMesh(), characterPartPlacementStruct);

        placements.clear();
        placements.add(characterPartPlacementStruct);

        if (twinCharacterPartPlacementStruct != null)
            placements.add(twinCharacterPartPlacementStruct);

        if (graft(characterMeshDocumentInstance, placements))
            characterEditorManager.setStatusMessage((swapped
                    ? CharacterEditorSetting.CHARACTER_STAMP_MESSAGE_SWAPPED
                    : CharacterEditorSetting.CHARACTER_STAMP_MESSAGE_PLACED)
                    + characterPartPlacementStruct.getStampHandle().getDisplayName()
                    + (animated > 0 ? CharacterEditorSetting.CHARACTER_STAMP_MESSAGE_ANIMATED + animated : ""));
    }

    boolean graft(
            CharacterMeshDocumentInstance characterMeshDocumentInstance,
            ObjectArrayList<CharacterPartPlacementStruct> characterPartPlacementStructs) {

        ArpgObjectStruct rigBefore = characterRigBranch.copyRig();

        if (rigBefore == null)
            return false;

        ArpgObjectStruct rigAfter = rigBefore.deepCopy();

        this.number = characterPartPlacementStructs.get(0).isBound()
                ? 0
                : resolveNumber(rigAfter, characterPartPlacementStructs);

        for (int i = 0; i < characterPartPlacementStructs.size(); i++)
            graftRig(
                    rigAfter, characterPartPlacementStructs.get(i),
                    i > 0 && characterPartPlacementStructs.get(i).getStampHandle()
                            == characterPartPlacementStructs.get(i - 1).getStampHandle());

        characterHistoryBranch.begin(characterMeshDocumentInstance, rigBefore, rigAfter);
        characterRigBranch.replaceRig(rigAfter);

        String refusal = characterRigBranch.getRefusal();

        for (int i = 0; i < characterPartPlacementStructs.size() && refusal == null; i++)
            refusal = graftMesh(characterMeshDocumentInstance, characterPartPlacementStructs.get(i));

        if (refusal != null)
            return refuse(characterMeshDocumentInstance, rigBefore, refusal);

        characterSculptBranch.removeOrphans(characterMeshDocumentInstance);
        characterMeshDocumentInstance.getMesh().clearNormalSurfaces();

        if (!characterMeshBranch.finishEdit(characterMeshDocumentInstance)) {
            characterRigBranch.replaceRig(rigBefore);
            return false;
        }

        this.animated = 0;

        for (int i = 0; i < characterPartPlacementStructs.size(); i++)
            this.animated = Math.max(animated, joinClips(characterPartPlacementStructs.get(i)));

        return true;
    }

    private int joinClips(CharacterPartPlacementStruct characterPartPlacementStruct) {
        return characterClipBranch.join(
                characterPartPlacementStruct.getStampHandle(), characterPartPlacementStruct,
                boneName -> rename(boneName, characterPartPlacementStruct));
    }

    RiggedMeshStruct startBody(CharacterPartPlacementStruct characterPartPlacementStruct) {

        ArpgObjectStruct rigBefore = characterRigBranch.copyRig();

        if (rigBefore == null)
            return null;

        StampHandle stampHandle = characterPartPlacementStruct.getStampHandle();
        ArpgObjectStruct rigAfter = rigBefore.deepCopy();

        this.number = characterPartPlacementStruct.isBound()
                ? 0
                : resolveNumber(rigAfter, ObjectArrayList.of(characterPartPlacementStruct));
        graftRig(rigAfter, characterPartPlacementStruct, false);

        if (!rigAfter.equals(rigBefore))
            characterRigBranch.replaceRig(rigAfter);

        if (characterRigBranch.getRefusal() != null) {
            characterRigBranch.replaceRig(rigBefore);
            characterEditorManager.setStatusMessage(characterRigBranch.getRefusal());
            return null;
        }

        RiggedMeshStruct riggedMeshStruct = new RiggedMeshStruct(characterRigBranch.getRigHandle());

        beginPart(riggedMeshStruct, characterPartPlacementStruct);
        appendStamp(riggedMeshStruct, stampHandle.getMesh(), characterPartPlacementStruct);
        resetReplace(riggedMeshStruct);
        appendSeams(riggedMeshStruct, stampHandle.getMesh(), 0);
        joinClips(characterPartPlacementStruct);

        return riggedMeshStruct;
    }

    private boolean holdsPart(
            RiggedMeshStruct riggedMeshStruct,
            CharacterPartPlacementStruct characterPartPlacementStruct) {
        return characterPartPlacementStruct.isBound()
                && CharacterMeshUtility.hasStampFaces(
                        riggedMeshStruct, findPart(riggedMeshStruct, characterPartPlacementStruct));
    }

    private int findPart(
            RiggedMeshStruct riggedMeshStruct,
            CharacterPartPlacementStruct characterPartPlacementStruct) {
        return riggedMeshStruct.findStamp(
                characterPartPlacementStruct.getStampHandle().getPartName(),
                CharacterMeshUtility.toStampSide(characterPartPlacementStruct.getSide()));
    }

    private boolean refuse(
            CharacterMeshDocumentInstance characterMeshDocumentInstance,
            ArpgObjectStruct rigBefore,
            String refusal) {

        characterHistoryBranch.cancel(characterMeshDocumentInstance);
        characterRigBranch.replaceRig(rigBefore);
        characterMeshBranch.upload(characterMeshDocumentInstance);
        characterEditorManager.setStatusMessage(refusal);

        return false;
    }

    // Names \\

    private int resolveNumber(
            ArpgObjectStruct rigArpg,
            ObjectArrayList<CharacterPartPlacementStruct> characterPartPlacementStructs) {

        ArpgArrayStruct bones = ArpgUtility.validateArray(rigArpg, CharacterEditorSetting.CHARACTER_RIG_FIELD_BONES);

        takenNames.clear();

        for (int i = 0; i < bones.size(); i++)
            takenNames.add(
            ArpgUtility.getString(bones.get(i).getAsObject(), CharacterEditorSetting.CHARACTER_RIG_FIELD_NAME,
                    ""));

        int candidate = 0;

        while (!isFree(characterPartPlacementStructs, candidate))
            candidate = candidate == 0 ? CharacterEditorSetting.CHARACTER_STAMP_FIRST_NUMBER : candidate + 1;

        return candidate;
    }

    private boolean isFree(
            ObjectArrayList<CharacterPartPlacementStruct> characterPartPlacementStructs,
            int candidate) {

        for (int p = 0; p < characterPartPlacementStructs.size(); p++) {

            CharacterPartPlacementStruct characterPartPlacementStruct = characterPartPlacementStructs.get(p);
            ArpgArrayStruct stampBones = characterPartPlacementStruct.getStampHandle().getBonesArpg();

            for (int i = 0; i < stampBones.size(); i++)
                if (takenNames.contains(rename(readName(stampBones, i), characterPartPlacementStruct, candidate)))
                    return false;
        }

        return true;
    }

    private String rename(String boneName, CharacterPartPlacementStruct characterPartPlacementStruct, int candidate) {

        String side = CharacterMeshUtility.toSideSuffix(boneName);
        String base = boneName.substring(0, boneName.length() - side.length());
        String joinedSide = side.isEmpty()
                ? characterPartPlacementStruct.getSide()
                : characterPartPlacementStruct.isMirrored() ? CharacterMeshUtility.toMirrorBoneName(side) : side;

        return candidate == 0
                ? base + joinedSide
                : base + CharacterEditorSetting.CHARACTER_STAMP_NUMBER_SEPARATOR + candidate + joinedSide;
    }

    private String rename(String boneName, CharacterPartPlacementStruct characterPartPlacementStruct) {
        return rename(boneName, characterPartPlacementStruct, number);
    }

    private static String readName(ArpgArrayStruct bones, int index) {
        return ArpgUtility.getString(
                bones.get(index).getAsObject(), CharacterEditorSetting.CHARACTER_RIG_FIELD_NAME, "");
    }

    // Rig \\

    private void graftRig(
            ArpgObjectStruct rigArpg,
            CharacterPartPlacementStruct characterPartPlacementStruct,
            boolean twinPass) {

        StampHandle stampHandle = characterPartPlacementStruct.getStampHandle();
        ArpgArrayStruct bones = ArpgUtility.validateArray(rigArpg, CharacterEditorSetting.CHARACTER_RIG_FIELD_BONES);
        ArpgArrayStruct stampBones = stampHandle.getBonesArpg();
        RigHandle stampRigHandle = stampHandle.getRigHandle();
        Matrix4 hostWorld = characterRigBranch.getWorldMatrix(
                Math.max(0, characterRigBranch.findBoneIndex(characterPartPlacementStruct.getHostBoneName())));

        if (!twinPass)
            graftedParts.clear();

        while (graftWorlds.size() < stampBones.size())
            graftWorlds.add(new Matrix4());

        for (int i = 0; i < stampBones.size(); i++) {

            ArpgObjectStruct source = stampBones.get(i).getAsObject();
            String boneName = readName(stampBones, i);
            String parentName = ArpgUtility.getString(source, CharacterEditorSetting.CHARACTER_RIG_FIELD_PARENT, "");
            int parent = findStampBone(stampBones, parentName);
            Matrix4 world = graftWorlds.get(i);

            if (characterPartPlacementStruct.isBound()) {

                int held = characterRigBranch.findBoneIndex(rename(boneName, characterPartPlacementStruct));

                if (held != EngineSetting.INDEX_NOT_FOUND) {
                    world.set(characterRigBranch.getWorldMatrix(held));
                    continue;
                }
            }

            resolveGraftWorld(
                    stampRigHandle.getBindWorldMatrix(stampRigHandle.getBoneIndex(boneName)),
                    characterPartPlacementStruct, world);
            inverseScratch.set(parent == EngineSetting.INDEX_NOT_FOUND ? hostWorld : graftWorlds.get(parent))
                    .inverse();
            localScratch.set(inverseScratch).multiply(world);
            bones.add(writeBone(source, boneName, parent == EngineSetting.INDEX_NOT_FOUND
                    ? characterPartPlacementStruct.getHostBoneName()
                    : rename(parentName, characterPartPlacementStruct), characterPartPlacementStruct));
        }

        graftParts(rigArpg, stampHandle, characterPartPlacementStruct, twinPass);
        graftHandles(rigArpg, stampHandle, characterPartPlacementStruct);
        graftSprings(rigArpg, stampHandle, characterPartPlacementStruct);
        recordStamp(rigArpg, stampHandle, characterPartPlacementStruct, twinPass);
    }

    private void resolveGraftWorld(
            Matrix4 stampWorld,
            CharacterPartPlacementStruct characterPartPlacementStruct,
            Matrix4 out) {

        CharacterPoseUtility.extractRotation(stampWorld, rotationScratch);

        if (characterPartPlacementStruct.isMirrored())
            CharacterPoseUtility.reflectX(rotationScratch, rotationScratch);

        out.set(characterPartPlacementStruct.getRotation()).multiply(rotationScratch);
        TransformUtility.transformPoint(
                characterPartPlacementStruct.getTransform(),
                stampWorld.val[EngineSetting.MATRIX4_TRANSLATION_OFFSET + EngineSetting.AXIS_X],
                stampWorld.val[EngineSetting.MATRIX4_TRANSLATION_OFFSET + EngineSetting.AXIS_Y],
                stampWorld.val[EngineSetting.MATRIX4_TRANSLATION_OFFSET + EngineSetting.AXIS_Z], pointScratch);
        out.val[EngineSetting.MATRIX4_TRANSLATION_OFFSET + EngineSetting.AXIS_X] = pointScratch.x;
        out.val[EngineSetting.MATRIX4_TRANSLATION_OFFSET + EngineSetting.AXIS_Y] = pointScratch.y;
        out.val[EngineSetting.MATRIX4_TRANSLATION_OFFSET + EngineSetting.AXIS_Z] = pointScratch.z;
    }

    private ArpgObjectStruct writeBone(
            ArpgObjectStruct source,
            String boneName,
            String parentName,
            CharacterPartPlacementStruct characterPartPlacementStruct) {

        ArpgObjectStruct boneArpg = source.deepCopy();
        String rotationKey = CharacterEditorSetting.CHARACTER_EDITOR_FIELD_ROTATION;
        String sizeKey = CharacterEditorSetting.CHARACTER_EDITOR_FIELD_SIZE;
        float scale = characterPartPlacementStruct.getScale();

        referenceScratch.set(
                CharacterViewUtility.getComponent(source, rotationKey, 0, 0f),
                CharacterViewUtility.getComponent(source, rotationKey, 1, 0f),
                CharacterViewUtility.getComponent(source, rotationKey, EngineSetting.AXIS_Z, 0f));
        CharacterPoseUtility.extractRotation(localScratch, rotationScratch);
        CharacterPoseUtility.toEuler(rotationScratch, referenceScratch, eulerScratch);

        boneArpg.addProperty(
                CharacterEditorSetting.CHARACTER_RIG_FIELD_NAME, rename(boneName, characterPartPlacementStruct));
        boneArpg.addProperty(CharacterEditorSetting.CHARACTER_RIG_FIELD_PARENT, parentName);
        boneArpg.add(
                CharacterEditorSetting.CHARACTER_EDITOR_FIELD_POSITION,
                CharacterViewUtility.toVector(
                        localScratch.val[EngineSetting.MATRIX4_TRANSLATION_OFFSET + EngineSetting.AXIS_X],
                        localScratch.val[EngineSetting.MATRIX4_TRANSLATION_OFFSET + EngineSetting.AXIS_Y],
                        localScratch.val[EngineSetting.MATRIX4_TRANSLATION_OFFSET + EngineSetting.AXIS_Z]));
        boneArpg.add(rotationKey, CharacterViewUtility.toVector(eulerScratch.x, eulerScratch.y, eulerScratch.z));
        boneArpg.add(
                sizeKey,
                CharacterViewUtility.toVector(
                        CharacterViewUtility.getComponent(
                                source, sizeKey, 0, GeometrySetting.DEFAULT_BONE_SIZE) * scale,
                        CharacterViewUtility.getComponent(
                                source, sizeKey, 1, GeometrySetting.DEFAULT_BONE_SIZE) * scale,
                        CharacterViewUtility.getComponent(
                                source, sizeKey, EngineSetting.AXIS_Z, GeometrySetting.DEFAULT_BONE_SIZE) * scale));

        return boneArpg;
    }

    private void graftParts(
            ArpgObjectStruct rigArpg,
            StampHandle stampHandle,
            CharacterPartPlacementStruct characterPartPlacementStruct,
            boolean twinPass) {

        ArpgArrayStruct stampParts = stampHandle.getPartsArpg();

        if (stampParts.size() == 0)
            return;

        if (!ArpgUtility.hasArray(rigArpg, CharacterEditorSetting.CHARACTER_RIG_FIELD_PARTS))
            rigArpg.add(CharacterEditorSetting.CHARACTER_RIG_FIELD_PARTS, new ArpgArrayStruct());

        ArpgArrayStruct parts = rigArpg.getAsArray(CharacterEditorSetting.CHARACTER_RIG_FIELD_PARTS);

        for (int p = 0; p < stampParts.size(); p++) {

            ArpgObjectStruct source = stampParts.get(p).getAsObject();
            ArpgArrayStruct sourceBones =
                    ArpgUtility.validateArray(source, CharacterEditorSetting.CHARACTER_RIG_FIELD_BONES);
            ArpgObjectStruct partArpg;

            if (characterPartPlacementStruct.isBound())
                partArpg = requirePart(parts, source);
            else if (twinPass)
                partArpg = graftedParts.get(p);
            else {
                partArpg = source.deepCopy();
                partArpg.addProperty(CharacterEditorSetting.CHARACTER_RIG_FIELD_NAME, resolvePartName(parts,
                        ArpgUtility.getString(source, CharacterEditorSetting.CHARACTER_RIG_FIELD_NAME, "")));
                partArpg.add(CharacterEditorSetting.CHARACTER_RIG_FIELD_BONES, new ArpgArrayStruct());
                parts.add(partArpg);
                graftedParts.add(partArpg);
            }

            ArpgArrayStruct partBones = partArpg.getAsArray(CharacterEditorSetting.CHARACTER_RIG_FIELD_BONES);

            for (int b = 0; b < sourceBones.size(); b++)
                addName(partBones, rename(sourceBones.get(b).getAsString(), characterPartPlacementStruct));
        }
    }

    private ArpgObjectStruct requirePart(ArpgArrayStruct parts, ArpgObjectStruct source) {

        String partName = ArpgUtility.getString(source, CharacterEditorSetting.CHARACTER_RIG_FIELD_NAME, "");
        ArpgObjectStruct partArpg = findNamed(parts, partName);

        if (partArpg != null)
            return partArpg;

        partArpg = source.deepCopy();
        partArpg.add(CharacterEditorSetting.CHARACTER_RIG_FIELD_BONES, new ArpgArrayStruct());
        parts.add(partArpg);

        return partArpg;
    }

    private static void addName(ArpgArrayStruct names, String name) {

        for (int i = 0; i < names.size(); i++)
            if (name.equals(names.get(i).getAsString()))
                return;

        names.add(name);
    }

    private static ArpgObjectStruct findNamed(ArpgArrayStruct entries, String name) {

        for (int i = 0; i < entries.size(); i++)
            if (name.equals(readName(entries, i)))
                return entries.get(i).getAsObject();

        return null;
    }

    private void graftHandles(
            ArpgObjectStruct rigArpg,
            StampHandle stampHandle,
            CharacterPartPlacementStruct characterPartPlacementStruct) {

        ArpgArrayStruct stampChains = stampHandle.getIkArpg();

        for (int i = 0; i < stampChains.size(); i++) {

            ArpgObjectStruct source = stampChains.get(i).getAsObject();
            ArpgArrayStruct chainBones = resolveChain(
                    rigArpg, stampHandle, characterPartPlacementStruct,
                    ArpgUtility.validateArray(source, CharacterEditorSetting.CHARACTER_RIG_FIELD_BONES));

            if (chainBones == null)
                continue;

            ArpgArrayStruct chains =
                    CharacterViewUtility.requireArray(rigArpg, CharacterEditorSetting.CHARACTER_RIG_FIELD_IK);
            String chainName = chainBones.get(chainBones.size() - 1).getAsString()
                    + CharacterEditorSetting.CHARACTER_RIG_IK_SUFFIX;

            if (findNamed(chains, chainName) != null)
                continue;

            ArpgObjectStruct chainArpg = source.deepCopy();
            float side = characterPartPlacementStruct.isMirrored() ? -1f : 1f;
            String poleKey = CharacterEditorSetting.CHARACTER_RIG_FIELD_POLE;

            TransformUtility.transformDirection(
                    characterPartPlacementStruct.getRotation(),
                    CharacterViewUtility.getComponent(source, poleKey, EngineSetting.AXIS_X, 0f) * side,
                    CharacterViewUtility.getComponent(source, poleKey, EngineSetting.AXIS_Y, 0f),
                    CharacterViewUtility.getComponent(source, poleKey, EngineSetting.AXIS_Z, 0f), pointScratch);
            chainArpg.addProperty(CharacterEditorSetting.CHARACTER_RIG_FIELD_NAME, chainName);
            chainArpg.add(CharacterEditorSetting.CHARACTER_RIG_FIELD_BONES, chainBones);
            chainArpg.add(poleKey, CharacterViewUtility.toVector(pointScratch.x, pointScratch.y, pointScratch.z));
            chains.add(chainArpg);
        }
    }

    private ArpgArrayStruct resolveChain(
            ArpgObjectStruct rigArpg,
            StampHandle stampHandle,
            CharacterPartPlacementStruct characterPartPlacementStruct,
            ArpgArrayStruct sourceBones) {

        ArpgArrayStruct bones = ArpgUtility.validateArray(rigArpg, CharacterEditorSetting.CHARACTER_RIG_FIELD_BONES);
        String[] names = new String[sourceBones.size()];

        for (int i = names.length - 1; i >= 0; i--) {

            String sourceName = sourceBones.get(i).getAsString();

            names[i] = i == names.length - 1
                    ? rename(sourceName, characterPartPlacementStruct)
                    : ArpgUtility.getString(
                            findNamed(bones, names[i + 1]), CharacterEditorSetting.CHARACTER_RIG_FIELD_PARENT, "");

            if (findNamed(bones, names[i]) == null
                    || findStampBone(stampHandle.getBonesArpg(), sourceName) == EngineSetting.INDEX_NOT_FOUND
                            && !names[i].startsWith(CharacterMeshUtility.toSidedBoneName(sourceName, "")))
                return null;
        }

        ArpgArrayStruct chainBones = new ArpgArrayStruct();

        for (int i = 0; i < names.length; i++)
            chainBones.add(names[i]);

        return chainBones;
    }

    private void graftSprings(
            ArpgObjectStruct rigArpg,
            StampHandle stampHandle,
            CharacterPartPlacementStruct characterPartPlacementStruct) {

        String boneKey = CharacterEditorSetting.CHARACTER_RIG_FIELD_BONE;
        String bonesKey = CharacterEditorSetting.CHARACTER_RIG_FIELD_BONES;
        String collidersKey = CharacterEditorSetting.CHARACTER_RIG_FIELD_COLLIDERS;
        String springsKey = CharacterEditorSetting.CHARACTER_RIG_FIELD_SPRINGS;

        for (int i = 0; i < stampHandle.getCollidersArpg().size(); i++) {

            ArpgObjectStruct colliderArpg = stampHandle.getCollidersArpg().get(i).getAsObject().deepCopy();

            colliderArpg.addProperty(
                    boneKey,
                    rename(ArpgUtility.validateString(colliderArpg, boneKey), characterPartPlacementStruct));

            if (characterPartPlacementStruct.isMirrored())
                for (int k = 0; k < CharacterEditorSetting.CHARACTER_STAMP_COLLIDER_POINTS.length; k++)
                    mirrorPoint(colliderArpg, CharacterEditorSetting.CHARACTER_STAMP_COLLIDER_POINTS[k]);

            addNamed(rigArpg, collidersKey, colliderArpg, characterPartPlacementStruct);
        }

        for (int i = 0; i < stampHandle.getSpringsArpg().size(); i++) {

            ArpgObjectStruct springArpg = stampHandle.getSpringsArpg().get(i).getAsObject().deepCopy();

            springArpg.add(
                    bonesKey, renameAll(springArpg.getAsArray(bonesKey), characterPartPlacementStruct));

            if (ArpgUtility.hasArray(springArpg, collidersKey))
                springArpg.add(
                        collidersKey,
                        renameAll(springArpg.getAsArray(collidersKey), characterPartPlacementStruct));

            addNamed(rigArpg, springsKey, springArpg, characterPartPlacementStruct);
        }
    }

    private void addNamed(
            ArpgObjectStruct rigArpg,
            String key,
            ArpgObjectStruct entryArpg,
            CharacterPartPlacementStruct characterPartPlacementStruct) {

        ArpgArrayStruct entries = CharacterViewUtility.requireArray(rigArpg, key);
        String name = rename(
                ArpgUtility.validateString(entryArpg, CharacterEditorSetting.CHARACTER_RIG_FIELD_NAME),
                characterPartPlacementStruct);

        if (findNamed(entries, name) != null)
            return;

        entryArpg.addProperty(CharacterEditorSetting.CHARACTER_RIG_FIELD_NAME, name);
        entries.add(entryArpg);
    }

    private ArpgArrayStruct renameAll(
            ArpgArrayStruct names,
            CharacterPartPlacementStruct characterPartPlacementStruct) {

        ArpgArrayStruct renamed = new ArpgArrayStruct();

        for (int i = 0; i < names.size(); i++)
            renamed.add(rename(names.get(i).getAsString(), characterPartPlacementStruct));

        return renamed;
    }

    private static void mirrorPoint(ArpgObjectStruct colliderArpg, String key) {
        if (ArpgUtility.hasObject(colliderArpg, key))
            colliderArpg.add(
                    key,
                    CharacterViewUtility.toVector(
                            -CharacterViewUtility.getComponent(colliderArpg, key, EngineSetting.AXIS_X, 0f),
                            CharacterViewUtility.getComponent(colliderArpg, key, EngineSetting.AXIS_Y, 0f),
                            CharacterViewUtility.getComponent(colliderArpg, key, EngineSetting.AXIS_Z, 0f)));
    }

    private void recordStamp(
            ArpgObjectStruct rigArpg,
            StampHandle stampHandle,
            CharacterPartPlacementStruct characterPartPlacementStruct,
            boolean twinPass) {

        ArpgArrayStruct stampBones = stampHandle.getBonesArpg();
        ArpgArrayStruct stamps = CharacterViewUtility.requireArray(
                rigArpg, CharacterEditorSetting.CHARACTER_RIG_FIELD_STAMPS);

        if (!twinPass) {

            this.graftedStamp = characterPartPlacementStruct.isBound()
                    ? findNamed(stamps, stampHandle.getPartName())
                    : null;

            if (graftedStamp == null) {
                this.graftedStamp = new ArpgObjectStruct();
                graftedStamp.addProperty(
                        CharacterEditorSetting.CHARACTER_RIG_FIELD_NAME,
                        resolvePartName(stamps, stampHandle.getPartName()));
                graftedStamp.add(CharacterEditorSetting.CHARACTER_RIG_FIELD_BONES, new ArpgArrayStruct());
                stamps.add(graftedStamp);
            }
        }

        ArpgArrayStruct recordBones = graftedStamp.getAsArray(CharacterEditorSetting.CHARACTER_RIG_FIELD_BONES);

        for (int i = 0; i < stampBones.size(); i++)
            if (!isRecorded(stamps, rename(readName(stampBones, i), characterPartPlacementStruct)))
                recordBones.add(rename(readName(stampBones, i), characterPartPlacementStruct));

        if (recordBones.size() == 0)
            stamps.remove(stamps.size() - 1);
    }

    private static boolean isRecorded(ArpgArrayStruct stamps, String boneName) {

        for (int i = 0; i < stamps.size(); i++) {

            ArpgArrayStruct recordBones =
                    stamps.get(i).getAsObject().getAsArray(CharacterEditorSetting.CHARACTER_RIG_FIELD_BONES);

            for (int b = 0; b < recordBones.size(); b++)
                if (boneName.equals(recordBones.get(b).getAsString()))
                    return true;
        }

        return false;
    }

    private String resolvePartName(ArpgArrayStruct parts, String partName) {

        String candidate = partName;
        int next = Math.max(number, CharacterEditorSetting.CHARACTER_STAMP_FIRST_NUMBER);

        while (findNamed(parts, candidate) != null)
            candidate = partName + CharacterEditorSetting.CHARACTER_STAMP_NUMBER_SEPARATOR + next++;

        return candidate;
    }

    private static int findStampBone(ArpgArrayStruct stampBones, String boneName) {

        if (boneName.isEmpty())
            return EngineSetting.INDEX_NOT_FOUND;

        for (int i = 0; i < stampBones.size(); i++)
            if (readName(stampBones, i).equals(boneName))
                return i;

        return EngineSetting.INDEX_NOT_FOUND;
    }

    // Mesh \\

    private String graftMesh(
            CharacterMeshDocumentInstance characterMeshDocumentInstance,
            CharacterPartPlacementStruct characterPartPlacementStruct) {

        RiggedMeshStruct riggedMeshStruct = characterMeshDocumentInstance.getMesh();
        StampHandle stampHandle = characterPartPlacementStruct.getStampHandle();

        beginPart(riggedMeshStruct, characterPartPlacementStruct);

        if (characterPartPlacementStruct.isBound())
            return bindMesh(riggedMeshStruct, characterPartPlacementStruct);

        if (characterPartPlacementStruct.isRoot()) {

            int rootBase = riggedMeshStruct.getVertexCount();

            flagFaces(riggedMeshStruct, 0, true);
            riggedMeshStruct.removeFaces(faceFlags);
            appendStamp(riggedMeshStruct, stampHandle.getMesh(), characterPartPlacementStruct);
            resetReplace(riggedMeshStruct);
            appendSeams(riggedMeshStruct, stampHandle.getMesh(), rootBase);
            return null;
        }

        if (!characterPartPlacementStruct.isOnLoop() && !cutHole(riggedMeshStruct, characterPartPlacementStruct))
            return CharacterEditorSetting.CHARACTER_STAMP_MESSAGE_NO_HOLE;

        int hostCount = CharacterLoopUtility.collectLoops(riggedMeshStruct, null, directedEdges, loopNext, loops);
        int host = CharacterLoopUtility.findNearestLoop(
                riggedMeshStruct, loops, hostCount, characterPartPlacementStruct.getPoint(), centreScratch);

        if (host == EngineSetting.INDEX_NOT_FOUND)
            return CharacterEditorSetting.CHARACTER_STAMP_MESSAGE_NO_HOLE;

        hostLoop.clear();
        hostLoop.addAll(loops.get(host));

        int faceBase = riggedMeshStruct.getFaceCount();
        int vertexBase = riggedMeshStruct.getVertexCount();

        appendStamp(riggedMeshStruct, stampHandle.getMesh(), characterPartPlacementStruct);
        flagFaces(riggedMeshStruct, faceBase, true);

        Vector3 plug = stampHandle.getPlug().getPosition();

        TransformUtility.transformPoint(
                characterPartPlacementStruct.getTransform(), plug.x, plug.y, plug.z, pointScratch);

        int stampCount = CharacterLoopUtility.collectLoops(riggedMeshStruct, faceFlags, directedEdges, loopNext, loops);
        int stamp =
                CharacterLoopUtility.findNearestLoop(riggedMeshStruct, loops, stampCount, pointScratch, centreScratch);

        if (stamp == EngineSetting.INDEX_NOT_FOUND)
            return CharacterEditorSetting.CHARACTER_STAMP_MESSAGE_NO_LOOP;

        IntArrayList found = loops.get(stamp);

        stampLoop.clear();
        stampLoop.addAll(found);
        CharacterLoopUtility.reverse(stampLoop);

        resetReplace(riggedMeshStruct);
        join(riggedMeshStruct, characterPartPlacementStruct.getRadius(), faceBase);
        appendSeams(riggedMeshStruct, stampHandle.getMesh(), vertexBase);

        return null;
    }

    private String bindMesh(
            RiggedMeshStruct riggedMeshStruct,
            CharacterPartPlacementStruct characterPartPlacementStruct) {

        StampHandle stampHandle = characterPartPlacementStruct.getStampHandle();
        boolean swapped = holdsPart(riggedMeshStruct, characterPartPlacementStruct);
        int part = findPart(riggedMeshStruct, characterPartPlacementStruct);

        if (swapped) {

            flagFaces(riggedMeshStruct, 0, false);

            for (int f = 0; f < riggedMeshStruct.getFaceCount(); f++)
                faceFlags.set(f, riggedMeshStruct.getFaceStamp(f) == part);

            riggedMeshStruct.removeFaces(faceFlags);
        }

        this.hostLoopCount =
                CharacterLoopUtility.collectLoops(riggedMeshStruct, null, directedEdges, loopNext, hostLoops);

        if (!swapped && stampHandle.hasPlug()
                && !chooseLoop(
                        riggedMeshStruct, hostLoops, hostLoopCount, characterPartPlacementStruct.getPoint(),
                        characterPartPlacementStruct.getRadius(), hostLoop)) {

            if (!cutHole(riggedMeshStruct, characterPartPlacementStruct))
                return CharacterEditorSetting.CHARACTER_STAMP_MESSAGE_NO_HOLE;

            this.hostLoopCount =
                    CharacterLoopUtility.collectLoops(riggedMeshStruct, null, directedEdges, loopNext, hostLoops);
        }

        int faceBase = riggedMeshStruct.getFaceCount();
        int vertexBase = riggedMeshStruct.getVertexCount();

        appendStamp(riggedMeshStruct, stampHandle.getMesh(), characterPartPlacementStruct);
        flagFaces(riggedMeshStruct, faceBase, true);
        this.stampLoopCount =
                CharacterLoopUtility.collectLoops(riggedMeshStruct, faceFlags, directedEdges, loopNext, loops);
        resetReplace(riggedMeshStruct);

        if (stampHandle.hasPlug())
            joinAt(riggedMeshStruct, characterPartPlacementStruct, stampHandle.getPlug(), faceBase);

        for (int i = 0; i < stampHandle.getSocketCount(); i++)
            joinAt(riggedMeshStruct, characterPartPlacementStruct, stampHandle.getSocket(i), faceBase);

        appendSeams(riggedMeshStruct, stampHandle.getMesh(), vertexBase);

        return null;
    }

    private void joinAt(
            RiggedMeshStruct riggedMeshStruct,
            CharacterPartPlacementStruct characterPartPlacementStruct,
            StampSocketStruct stampSocketStruct,
            int faceBase) {

        Vector3 position = stampSocketStruct.getPosition();

        TransformUtility.transformPoint(
                stampMoves.get(stampSocketStruct.getBoneIndex()), position.x, position.y, position.z, pointScratch);

        if (!chooseLoop(
                riggedMeshStruct, hostLoops, hostLoopCount, pointScratch, stampSocketStruct.getRadius(), hostLoop)
                || !chooseLoop(
                        riggedMeshStruct, loops, stampLoopCount, pointScratch, stampSocketStruct.getRadius(),
                        stampLoop))
            return;

        CharacterLoopUtility.reverse(stampLoop);
        join(riggedMeshStruct, stampSocketStruct.getRadius(), faceBase);
    }

    private boolean chooseLoop(
            RiggedMeshStruct riggedMeshStruct,
            ObjectArrayList<IntArrayList> choices,
            int count,
            Vector3 point,
            float radius,
            IntArrayList out) {

        int nearest = CharacterLoopUtility.findNearestLoop(riggedMeshStruct, choices, count, point, centreScratch);

        if (nearest == EngineSetting.INDEX_NOT_FOUND)
            return false;

        float reach = radius * CharacterEditorSetting.CHARACTER_STAMP_HOLE_SHARE;

        CharacterLoopUtility.resolveCentre(riggedMeshStruct, choices.get(nearest), centreScratch);

        if (CharacterMeshUtility.distanceSquared(centreScratch, point) > reach * reach)
            return false;

        out.clear();
        out.addAll(choices.get(nearest));

        return true;
    }

    private void beginPart(
            RiggedMeshStruct riggedMeshStruct,
            CharacterPartPlacementStruct characterPartPlacementStruct) {

        StampHandle stampHandle = characterPartPlacementStruct.getStampHandle();
        String recordName = characterPartPlacementStruct.isBound()
                ? stampHandle.getPartName()
                : ArpgUtility.getString(graftedStamp, CharacterEditorSetting.CHARACTER_RIG_FIELD_NAME, "");

        resolveStampBoneRemap(riggedMeshStruct.getRigHandle(), stampHandle, characterPartPlacementStruct);
        resolveStampMoves(riggedMeshStruct.getRigHandle(), stampHandle, characterPartPlacementStruct);
        this.graftedStampIndex = riggedMeshStruct.resolveStamp(
                new MeshStampStruct(
                        recordName,
                        CharacterMeshUtility.toStampSide(characterPartPlacementStruct.getSide()),
                        stampHandle.getStampName()));
    }

    private void resolveStampMoves(
            RigHandle rigHandle,
            StampHandle stampHandle,
            CharacterPartPlacementStruct characterPartPlacementStruct) {

        RigHandle stampRigHandle = stampHandle.getRigHandle();

        while (stampMoves.size() < stampRigHandle.getBoneCount())
            stampMoves.add(new Matrix4());

        for (int i = 0; i < stampRigHandle.getBoneCount(); i++) {

            String boneName = i == 0 ? "" : toBodyBoneName(stampHandle, i, characterPartPlacementStruct);

            if (!characterPartPlacementStruct.isBound() || !rigHandle.hasBone(boneName)) {
                stampMoves.get(i).set(characterPartPlacementStruct.getTransform());
                continue;
            }

            CharacterPoseUtility.resolveBindMove(
                    stampRigHandle.getBindWorldMatrix(i),
                    rigHandle.getBindWorldMatrix(rigHandle.getBoneIndex(boneName)),
                    characterPartPlacementStruct.isMirrored(), stampMoves.get(i), blendScratch);
        }
    }

    private String toBodyBoneName(
            StampHandle stampHandle,
            int stampBone,
            CharacterPartPlacementStruct characterPartPlacementStruct) {

        String boneName = stampHandle.getRigHandle().getBone(stampBone).getName();

        if (findStampBone(stampHandle.getBonesArpg(), boneName) != EngineSetting.INDEX_NOT_FOUND)
            return rename(boneName, characterPartPlacementStruct);

        return characterPartPlacementStruct.isMirrored() ? CharacterMeshUtility.toMirrorBoneName(boneName) : boneName;
    }

    private void resolveStampBoneRemap(
            RigHandle rigHandle,
            StampHandle stampHandle,
            CharacterPartPlacementStruct characterPartPlacementStruct) {

        RigHandle stampRigHandle = stampHandle.getRigHandle();

        stampBoneRemap.clear();

        for (int i = 0; i < stampRigHandle.getBoneCount(); i++) {

            boolean own = findStampBone(
                    stampHandle.getBonesArpg(), stampRigHandle.getBone(i).getName()) != EngineSetting.INDEX_NOT_FOUND;
            String boneName = own || i > 0 && characterPartPlacementStruct.isBound()
                    ? toBodyBoneName(stampHandle, i, characterPartPlacementStruct)
                    : characterPartPlacementStruct.getHostBoneName();

            stampBoneRemap.add(rigHandle.hasBone(boneName) ? rigHandle.getBoneIndex(boneName) : 0);
        }
    }

    private void flagFaces(RiggedMeshStruct riggedMeshStruct, int from, boolean flagged) {

        faceFlags.clear();
        faceFlags.size(riggedMeshStruct.getFaceCount());

        for (int f = 0; f < riggedMeshStruct.getFaceCount(); f++)
            faceFlags.set(f, f >= from == flagged);
    }

    // Hole \\

    private boolean cutHole(
            RiggedMeshStruct riggedMeshStruct,
            CharacterPartPlacementStruct characterPartPlacementStruct) {

        Vector3 point = characterPartPlacementStruct.getPoint();
        Vector3 normal = characterPartPlacementStruct.getNormal();
        float reach = characterPartPlacementStruct.getRadius() * CharacterEditorSetting.CHARACTER_STAMP_HOLE_SHARE;
        int start = EngineSetting.INDEX_NOT_FOUND;
        float nearest = Float.POSITIVE_INFINITY;

        edgeFaces.clear();

        for (int f = 0; f < riggedMeshStruct.getFaceCount(); f++) {

            for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(f); c++) {

                int a = riggedMeshStruct.getFaceVertex(f, c);
                int b = riggedMeshStruct.getFaceVertex(f, riggedMeshStruct.getNextCorner(f, c));

                if (a != b)
                    edgeFaces.put(CharacterLoopUtility.toDirectedKey(a, b), f);
            }

            float distance = measureFace(riggedMeshStruct, f, point);

            if (distance < nearest && normalScratch.dot(normal) > 0f
                    && CharacterLoopUtility.isSurface(riggedMeshStruct, f)) {
                nearest = distance;
                start = f;
            }
        }

        if (start == EngineSetting.INDEX_NOT_FOUND)
            return false;

        flagFaces(riggedMeshStruct, riggedMeshStruct.getFaceCount(), true);
        faceFlags.set(start, true);
        faceQueue.clear();
        faceQueue.add(start);

        for (int q = 0; q < faceQueue.size(); q++)
            for (int c = 0; c < RenderSetting.QUAD_VERTEX_COUNT; c++) {

                int neighbour = findNeighbour(riggedMeshStruct, faceQueue.getInt(q), c);

                if (neighbour == EngineSetting.INDEX_NOT_FOUND || faceFlags.getBoolean(neighbour))
                    continue;

                if (measureFace(riggedMeshStruct, neighbour, point) <= reach && normalScratch.dot(normal) > 0f) {
                    faceFlags.set(neighbour, true);
                    faceQueue.add(neighbour);
                }
            }

        closeHole(riggedMeshStruct);
        flagCards(riggedMeshStruct, point, reach);
        riggedMeshStruct.removeFaces(faceFlags);

        return true;
    }

    private void flagCards(RiggedMeshStruct riggedMeshStruct, Vector3 point, float reach) {

        for (int f = 0; f < riggedMeshStruct.getFaceCount(); f++)
            if (!CharacterLoopUtility.isSurface(riggedMeshStruct, f)
                    && measureFace(riggedMeshStruct, f, point) <= reach)
                faceFlags.set(f, true);
    }

    private void closeHole(RiggedMeshStruct riggedMeshStruct) {

        boolean changed = true;

        while (changed) {

            changed = false;

            for (int f = 0; f < riggedMeshStruct.getFaceCount(); f++) {

                if (faceFlags.getBoolean(f))
                    continue;

                boolean enclosed = true;

                for (int c = 0; c < RenderSetting.QUAD_VERTEX_COUNT && enclosed; c++) {

                    if (riggedMeshStruct.getFaceVertex(
                            f, c) == riggedMeshStruct.getFaceVertex(f, riggedMeshStruct.getNextCorner(f, c)))
                        continue;

                    int neighbour = findNeighbour(riggedMeshStruct, f, c);

                    enclosed = neighbour != EngineSetting.INDEX_NOT_FOUND && faceFlags.getBoolean(neighbour);
                }

                if (enclosed) {
                    faceFlags.set(f, true);
                    changed = true;
                }
            }
        }
    }

    private int findNeighbour(RiggedMeshStruct riggedMeshStruct, int faceIndex, int corner) {

        int a = riggedMeshStruct.getFaceVertex(faceIndex, corner);
        int b = riggedMeshStruct.getFaceVertex(faceIndex, riggedMeshStruct.getNextCorner(faceIndex, corner));

        return a == b ? EngineSetting.INDEX_NOT_FOUND : edgeFaces.get(CharacterLoopUtility.toDirectedKey(b, a));
    }

    private float measureFace(RiggedMeshStruct riggedMeshStruct, int faceIndex, Vector3 point) {

        centreScratch.set(0f, 0f, 0f);
        normalScratch.set(0f, 0f, 0f);

        for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(faceIndex); c++) {

            int a = riggedMeshStruct.getFaceVertex(faceIndex, c);
            int b = riggedMeshStruct.getFaceVertex(faceIndex, riggedMeshStruct.getNextCorner(faceIndex, c));

            centreScratch.add(riggedMeshStruct.getX(a), riggedMeshStruct.getY(a), riggedMeshStruct.getZ(a));
            CharacterMeshUtility.addNewellEdge(riggedMeshStruct, a, b, normalScratch);
        }

        centreScratch.divide(RenderSetting.QUAD_VERTEX_COUNT);

        float dx = centreScratch.x - point.x;
        float dy = centreScratch.y - point.y;
        float dz = centreScratch.z - point.z;

        return (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    // Append \\

    private void appendStamp(
            RiggedMeshStruct riggedMeshStruct,
            RiggedMeshStruct stampRiggedMeshStruct,
            CharacterPartPlacementStruct characterPartPlacementStruct) {

        int vertexBase = riggedMeshStruct.getVertexCount();

        for (int v = 0; v < stampRiggedMeshStruct.getVertexCount(); v++) {

            blendMove(stampRiggedMeshStruct, v);
            TransformUtility.transformPoint(
                    blendScratch, stampRiggedMeshStruct.getX(v), stampRiggedMeshStruct.getY(v),
                    stampRiggedMeshStruct.getZ(v), pointScratch);

            int copy = riggedMeshStruct.addVertex(
                    CharacterMeshUtility.settle(pointScratch.x), CharacterMeshUtility.settle(pointScratch.y),
                    CharacterMeshUtility.settle(pointScratch.z));

            for (int n = 0; n < stampRiggedMeshStruct.getInfluenceCount(v); n++) {

                int bone = stampBoneRemap.getInt(stampRiggedMeshStruct.getInfluenceBone(v, n));
                int existing = riggedMeshStruct.findInfluence(copy, bone);
                float weight = stampRiggedMeshStruct.getInfluenceWeight(v, n);

                if (existing == EngineSetting.INDEX_NOT_FOUND)
                    riggedMeshStruct.addInfluence(copy, bone, weight);
                else
                    riggedMeshStruct.setInfluenceWeight(
                            copy, existing, riggedMeshStruct.getInfluenceWeight(copy, existing) + weight);
            }

            for (int ch = 0; ch < GeometrySetting.RIGGED_MESH_MASK_CHANNELS.length; ch++)
                riggedMeshStruct.setMask(copy, ch, stampRiggedMeshStruct.getMask(v, ch));

            int normal = stampRiggedMeshStruct.getNormal(v);

            if (normal == 0)
                continue;

            TransformUtility.transformDirection(
                    blendScratch, PackedNormalUtility.getAxis(normal, EngineSetting.AXIS_X),
                    PackedNormalUtility.getAxis(normal, EngineSetting.AXIS_Y),
                    PackedNormalUtility.getAxis(normal, EngineSetting.AXIS_Z), pointScratch);
            riggedMeshStruct.setNormal(
                    copy, PackedNormalUtility.pack(pointScratch.x, pointScratch.y, pointScratch.z));
        }

        int[] order = characterPartPlacementStruct.isMirrored()
                ? CharacterEditorSetting.CHARACTER_STAMP_MIRRORED_CORNERS
                : CharacterEditorSetting.CHARACTER_STAMP_CORNERS;

        float[] otherUVs = characterPartPlacementStruct.isMirrored()
                ? characterPartPlacementStruct.getStampHandle().getOtherUVs()
                : null;

        for (int f = 0; f < stampRiggedMeshStruct.getFaceCount(); f++)
            appendFace(riggedMeshStruct, stampRiggedMeshStruct, f, vertexBase, order, otherUVs);

        for (int s = 0; s < stampRiggedMeshStruct.getMorphCount(); s++) {

            String morphName = stampRiggedMeshStruct.getMorphName(s);
            int morph = riggedMeshStruct.resolveMorph(
                    characterPartPlacementStruct.isMirrored()
                            ? CharacterMeshUtility.toMirrorBoneName(morphName)
                            : morphName);

            for (int e = 0; e < stampRiggedMeshStruct.getMorphEntryCount(s); e++) {

                int vertexIndex = stampRiggedMeshStruct.getMorphVertex(s, e);

                blendMove(stampRiggedMeshStruct, vertexIndex);
                TransformUtility.transformDirection(
                        blendScratch, stampRiggedMeshStruct.getMorphDelta(s, e, EngineSetting.AXIS_X),
                        stampRiggedMeshStruct.getMorphDelta(s, e, EngineSetting.AXIS_Y),
                        stampRiggedMeshStruct.getMorphDelta(s, e, EngineSetting.AXIS_Z), pointScratch);
                riggedMeshStruct.setMorphDelta(
                        morph, vertexBase + vertexIndex, pointScratch.x, pointScratch.y, pointScratch.z);
            }
        }
    }

    private void blendMove(RiggedMeshStruct stampRiggedMeshStruct, int vertexIndex) {

        float[] blended = blendScratch.val;
        int influenceCount = stampRiggedMeshStruct.getInfluenceCount(vertexIndex);

        if (influenceCount == 0) {
            blendScratch.set(stampMoves.get(0));
            return;
        }

        float total = 0f;

        for (int n = 0; n < influenceCount; n++)
            total += stampRiggedMeshStruct.getInfluenceWeight(vertexIndex, n);

        for (int k = 0; k < blended.length; k++) {

            float sum = 0f;

            for (int n = 0; n < influenceCount; n++)
                sum += stampMoves.get(stampRiggedMeshStruct.getInfluenceBone(vertexIndex, n)).val[k]
                        * stampRiggedMeshStruct.getInfluenceWeight(vertexIndex, n);

            blended[k] = sum / total;
        }
    }

    private void appendFace(
            RiggedMeshStruct riggedMeshStruct,
            RiggedMeshStruct stampRiggedMeshStruct,
            int faceIndex,
            int vertexBase,
            int[] order,
            float[] otherUVs) {

        int copy = riggedMeshStruct.addFace(
                vertexBase + stampRiggedMeshStruct.getFaceVertex(faceIndex, order[0]),
                vertexBase + stampRiggedMeshStruct.getFaceVertex(faceIndex, order[1]),
                vertexBase + stampRiggedMeshStruct.getFaceVertex(faceIndex, order[2]),
                vertexBase + stampRiggedMeshStruct.getFaceVertex(faceIndex, order[3]),
                riggedMeshStruct.resolveTexture(
                        stampRiggedMeshStruct.getTextureName(stampRiggedMeshStruct.getFaceTexture(faceIndex))));
        int pins = stampRiggedMeshStruct.getFacePins(faceIndex);
        int joinedPins = 0;

        riggedMeshStruct.setFaceStamp(copy, graftedStampIndex);
        riggedMeshStruct.setFaceZone(copy, stampRiggedMeshStruct.getFaceZone(faceIndex));

        for (int c = 0; c < RenderSetting.QUAD_VERTEX_COUNT; c++) {

            int uv = faceIndex * GeometrySetting.MESH_QUAD_UV_FLOATS + order[c] * GeometrySetting.RIGGED_MESH_UV_FLOATS;

            if (otherUVs != null)
                riggedMeshStruct.setFaceUV(copy, c, otherUVs[uv], otherUVs[uv + 1]);
            else if (stampRiggedMeshStruct.hasAuthoredUVs(faceIndex))
                riggedMeshStruct.setFaceUV(
                        copy,
                        c,
                        stampRiggedMeshStruct.getFaceU(faceIndex, order[c]),
                        stampRiggedMeshStruct.getFaceV(faceIndex, order[c]));

            if ((pins >> order[c] & 1) != 0)
                joinedPins |= 1 << c;
        }

        riggedMeshStruct.setFacePins(copy, joinedPins);
    }

    private void appendSeams(
            RiggedMeshStruct riggedMeshStruct,
            RiggedMeshStruct stampRiggedMeshStruct,
            int vertexBase) {

        long[] seams = stampRiggedMeshStruct.getSortedSeams();

        for (int i = 0; i < seams.length; i++)
            riggedMeshStruct.setSeam(
                    vertexReplace.getInt(vertexBase + RiggedMeshStruct.getSeamVertex(seams[i], 0)),
                    vertexReplace.getInt(vertexBase + RiggedMeshStruct.getSeamVertex(seams[i], 1)),
                    true);
    }

    private void resetReplace(RiggedMeshStruct riggedMeshStruct) {

        vertexReplace.clear();

        for (int v = 0; v < riggedMeshStruct.getVertexCount(); v++)
            vertexReplace.add(v);
    }

    // Join \\

    private void join(
            RiggedMeshStruct riggedMeshStruct,
            float radius,
            int faceBase) {

        int hostCount = hostLoop.size();
        int stampCount = stampLoop.size();

        edgeFaces.clear();

        for (int f = 0; f < faceBase; f++)
            for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(f); c++) {

                int a = riggedMeshStruct.getFaceVertex(f, c);
                int b = riggedMeshStruct.getFaceVertex(f, riggedMeshStruct.getNextCorner(f, c));

                if (a != b)
                    edgeFaces.put(CharacterLoopUtility.toDirectedKey(a, b), f);
            }

        if (hostCount != stampCount) {
            bridge(riggedMeshStruct, findNearestStampVertex(riggedMeshStruct, hostLoop.getInt(0)), false);
            return;
        }

        int offset = 0;
        float best = Float.POSITIVE_INFINITY;

        for (int k = 0; k < stampCount; k++) {

            float total = 0f;

            for (int i = 0; i < hostCount && total < best; i++)
                total += CharacterMeshUtility.distanceSquared(
                        riggedMeshStruct, hostLoop.getInt(i), stampLoop.getInt((i + k) % stampCount));

            if (total < best) {
                best = total;
                offset = k;
            }
        }

        float weldReach = radius * CharacterEditorSetting.CHARACTER_STAMP_WELD_SHARE;

        if (Math.sqrt(best / hostCount) <= weldReach) {
            weld(riggedMeshStruct, offset, faceBase);
            return;
        }

        bridge(riggedMeshStruct, offset, true);
    }

    private void weld(RiggedMeshStruct riggedMeshStruct, int offset, int faceBase) {

        int count = hostLoop.size();

        for (int i = 0; i < count; i++) {

            int a = hostLoop.getInt(i);
            int b = stampLoop.getInt((i + offset) % count);

            riggedMeshStruct.setPosition(
                    a,
                    CharacterMeshUtility.settle((riggedMeshStruct.getX(a) + riggedMeshStruct.getX(b)) * 0.5f),
                    CharacterMeshUtility.settle((riggedMeshStruct.getY(a) + riggedMeshStruct.getY(b)) * 0.5f),
                    CharacterMeshUtility.settle((riggedMeshStruct.getZ(a) + riggedMeshStruct.getZ(b)) * 0.5f));

            for (int ch = 0; ch < GeometrySetting.RIGGED_MESH_MASK_CHANNELS.length; ch++)
                riggedMeshStruct.setMask(
                        a, ch, (riggedMeshStruct.getMask(a, ch) + riggedMeshStruct.getMask(b, ch)) * 0.5f);

            blendMorphs(riggedMeshStruct, a, b);
            blendNormals(riggedMeshStruct, a, b);
            weldVertices.clear();
            weldVertices.add(a);
            weldVertices.add(b);
            weldShares.clear();
            weldShares.add(0.5f);
            weldShares.add(0.5f);
            characterWeightBranch.blend(riggedMeshStruct, weldVertices, weldShares, a);
            vertexReplace.set(b, a);
        }

        for (int f = faceBase; f < riggedMeshStruct.getFaceCount(); f++)
            for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(f); c++)
                riggedMeshStruct.setFaceVertex(f, c, vertexReplace.getInt(riggedMeshStruct.getFaceVertex(f, c)));

        for (int f = faceBase; f < riggedMeshStruct.getFaceCount(); f++)
            for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(f); c++)
                markIslandEdge(riggedMeshStruct, f, c);
    }

    private void markIslandEdge(RiggedMeshStruct riggedMeshStruct, int faceIndex, int corner) {

        int next = riggedMeshStruct.getNextCorner(faceIndex, corner);
        int a = riggedMeshStruct.getFaceVertex(faceIndex, corner);
        int b = riggedMeshStruct.getFaceVertex(faceIndex, next);
        int hostFace = edgeFaces.get(CharacterLoopUtility.toDirectedKey(b, a));

        if (a != b && hostFace != EngineSetting.INDEX_NOT_FOUND
                && (!sharesUV(riggedMeshStruct, hostFace, a, faceIndex, corner)
                        || !sharesUV(riggedMeshStruct, hostFace, b, faceIndex, next)))
            riggedMeshStruct.setSeam(a, b, true);
    }

    private static boolean sharesUV(
            RiggedMeshStruct riggedMeshStruct,
            int hostFace,
            int vertexIndex,
            int faceIndex,
            int corner) {

        for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(hostFace); c++)
            if (riggedMeshStruct.getFaceVertex(hostFace, c) == vertexIndex)
                return riggedMeshStruct.getFaceU(hostFace, c) == riggedMeshStruct.getFaceU(faceIndex, corner)
                        && riggedMeshStruct.getFaceV(hostFace, c) == riggedMeshStruct.getFaceV(faceIndex, corner);

        return false;
    }

    private void blendNormals(RiggedMeshStruct riggedMeshStruct, int a, int b) {

        int normalA = riggedMeshStruct.getNormal(a);
        int normalB = riggedMeshStruct.getNormal(b);

        if (normalA != 0 && normalB != 0)
            riggedMeshStruct.setNormal(
                    a,
                    PackedNormalUtility.pack(
                            PackedNormalUtility.getAxis(normalA, EngineSetting.AXIS_X)
                                    + PackedNormalUtility.getAxis(normalB, EngineSetting.AXIS_X),
                            PackedNormalUtility.getAxis(normalA, EngineSetting.AXIS_Y)
                                    + PackedNormalUtility.getAxis(normalB, EngineSetting.AXIS_Y),
                            PackedNormalUtility.getAxis(normalA, EngineSetting.AXIS_Z)
                                    + PackedNormalUtility.getAxis(normalB, EngineSetting.AXIS_Z)));
    }

    private void blendMorphs(RiggedMeshStruct riggedMeshStruct, int a, int b) {

        for (int m = 0; m < riggedMeshStruct.getMorphCount(); m++) {

            int entryA = riggedMeshStruct.findMorphEntry(m, a);
            int entryB = riggedMeshStruct.findMorphEntry(m, b);

            if (entryA == EngineSetting.INDEX_NOT_FOUND && entryB == EngineSetting.INDEX_NOT_FOUND)
                continue;

            riggedMeshStruct.setMorphDelta(
                    m,
                    a,
                    (readDelta(riggedMeshStruct, m, entryA, 0) + readDelta(riggedMeshStruct, m, entryB, 0)) * 0.5f,
                    (readDelta(riggedMeshStruct, m, entryA, 1) + readDelta(riggedMeshStruct, m, entryB, 1)) * 0.5f,
                    (readDelta(riggedMeshStruct, m, entryA, 2) + readDelta(riggedMeshStruct, m, entryB, 2)) * 0.5f);
        }
    }

    private static float readDelta(RiggedMeshStruct riggedMeshStruct, int morph, int entry, int axis) {
        return entry == EngineSetting.INDEX_NOT_FOUND ? 0f : riggedMeshStruct.getMorphDelta(morph, entry, axis);
    }

    private void bridge(RiggedMeshStruct riggedMeshStruct, int offset, boolean even) {

        int hostCount = hostLoop.size();
        int stampCount = stampLoop.size();

        measureRim(riggedMeshStruct, hostLoop, 0, hostLengths);
        measureRim(riggedMeshStruct, stampLoop, offset, stampLengths);

        float hostTotal = Math.max(hostLengths.getFloat(hostCount), CharacterEditorSetting.CHARACTER_VIEW_RAY_EPSILON);
        float stampTotal =
                Math.max(stampLengths.getFloat(stampCount), CharacterEditorSetting.CHARACTER_VIEW_RAY_EPSILON);
        int i = 0;
        int j = 0;

        while (i < hostCount || j < stampCount) {

            int a0 = hostLoop.getInt(i % hostCount);
            int a1 = hostLoop.getInt((i + 1) % hostCount);
            int s0 = stampLoop.getInt((j + offset) % stampCount);
            int s1 = stampLoop.getInt((j + 1 + offset) % stampCount);
            int edge = Math.min(i, hostCount - 1);
            int hostFace = edgeFaces.get(CharacterLoopUtility.toDirectedKey(
                    hostLoop.getInt(edge), hostLoop.getInt((edge + 1) % hostCount)));
            float hostNext = i < hostCount ? hostLengths.getFloat(i + 1) / hostTotal : Float.POSITIVE_INFINITY;
            float stampNext = j < stampCount ? stampLengths.getFloat(j + 1) / stampTotal : Float.POSITIVE_INFINITY;
            float hostStep = i < hostCount ? hostNext - hostLengths.getFloat(i) / hostTotal : 0f;
            float stampStep = j < stampCount ? stampNext - stampLengths.getFloat(j) / stampTotal : 0f;
            boolean together = i < hostCount && j < stampCount
                    && (even || Math.abs(hostNext - stampNext)
                    <= Math.min(hostStep, stampStep) * CharacterEditorSetting.CHARACTER_STAMP_PACE_SHARE);

            if (together) {
                addBridgeFace(riggedMeshStruct, hostFace, a1, a0, s0, s1, a1, a0, a0, a1);
                i++;
                j++;
            } else if (j >= stampCount || i < hostCount && hostNext <= stampNext) {
                addBridgeFace(riggedMeshStruct, hostFace, a1, a0, s0, s0, a1, a0, a0, a0);
                i++;
            } else {
                addBridgeFace(riggedMeshStruct, hostFace, a0, a0, s0, s1, a0, a0, a0, a0);
                j++;
            }
        }

        for (int k = 0; k < stampCount; k++)
            riggedMeshStruct.setSeam(stampLoop.getInt(k), stampLoop.getInt((k + 1) % stampCount), true);
    }

    private void measureRim(RiggedMeshStruct riggedMeshStruct, IntArrayList rim, int offset, FloatArrayList lengths) {

        int count = rim.size();
        float total = 0f;

        lengths.clear();
        lengths.add(0f);

        for (int i = 0; i < count; i++) {
            total += (float) Math.sqrt(CharacterMeshUtility.distanceSquared(
                    riggedMeshStruct, rim.getInt((i + offset) % count), rim.getInt((i + 1 + offset) % count)));
            lengths.add(total);
        }
    }

    private void addBridgeFace(
            RiggedMeshStruct riggedMeshStruct,
            int hostFace,
            int v0,
            int v1,
            int v2,
            int v3,
            int uv0,
            int uv1,
            int uv2,
            int uv3) {

        int face = riggedMeshStruct.addFace(v0, v1, v2, v3, hostFace != EngineSetting.INDEX_NOT_FOUND
                ? riggedMeshStruct.getFaceTexture(hostFace)
                : 0);

        if (hostFace == EngineSetting.INDEX_NOT_FOUND)
            return;

        riggedMeshStruct.copyFaceKind(hostFace, face);

        if (!riggedMeshStruct.hasAuthoredUVs(hostFace))
            return;

        copyCornerUV(riggedMeshStruct, hostFace, uv0, face, 0);
        copyCornerUV(riggedMeshStruct, hostFace, uv1, face, 1);
        copyCornerUV(riggedMeshStruct, hostFace, uv2, face, 2);
        copyCornerUV(riggedMeshStruct, hostFace, uv3, face, 3);
    }

    private static void copyCornerUV(
            RiggedMeshStruct riggedMeshStruct,
            int fromFace,
            int vertexIndex,
            int toFace,
            int corner) {

        for (int c = 0; c < riggedMeshStruct.getFaceCornerCount(fromFace); c++)
            if (riggedMeshStruct.getFaceVertex(fromFace, c) == vertexIndex) {
                riggedMeshStruct.setFaceUV(
                        toFace, corner, riggedMeshStruct.getFaceU(fromFace, c), riggedMeshStruct.getFaceV(fromFace, c));
                return;
            }
    }

    // Utility \\

    private int findNearestStampVertex(RiggedMeshStruct riggedMeshStruct, int vertexIndex) {

        int nearest = 0;
        float best = Float.POSITIVE_INFINITY;

        for (int k = 0; k < stampLoop.size(); k++) {

            float distance = CharacterMeshUtility.distanceSquared(riggedMeshStruct, vertexIndex, stampLoop.getInt(k));

            if (distance < best) {
                best = distance;
                nearest = k;
            }
        }

        return nearest;
    }
}
