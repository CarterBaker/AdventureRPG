package application.bootstrap.geometrypipeline.rigmanager;

import java.io.File;

import application.bootstrap.animationpipeline.AnimationSetting;
import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.geometrypipeline.rig.BoneSliderChannel;
import application.bootstrap.geometrypipeline.rig.RigBoneStruct;
import application.bootstrap.geometrypipeline.rig.RigColliderShape;
import application.bootstrap.geometrypipeline.rig.RigColliderStruct;
import application.bootstrap.geometrypipeline.rig.RigData;
import application.bootstrap.geometrypipeline.rig.RigHandle;
import application.bootstrap.geometrypipeline.rig.RigIkChainStruct;
import application.bootstrap.geometrypipeline.rig.RigPartStruct;
import application.bootstrap.geometrypipeline.rig.RigSpringChainStruct;
import engine.root.BuilderPackage;
import engine.root.EngineSetting;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectOpenHashSet;

class RigBuilder extends BuilderPackage {

    /*
     * Parses a rig ARPG file into a RigData and wraps it in a RigHandle, or parses a rig's ARPG as it stands in memory
     * into a RigData alone, for its handle to take in place when its bind pose is edited. Bones appear parent before
     * child, each parent resolved against the bones before it, and the first bone is the root, naming no parent. The
     * optional ik handles each name three bones, root, middle and end, each the parent of the next, and the pole their
     * middle joint bends toward. The optional springs each name at least two bones, each the parent of the next, the
     * first hung from a bone the body moves, none in another chain or an IK handle, with the stiffness, damping,
     * gravity and drag the runtime simulates them by, each within its range, an optional radius for how thick its bones
     * are and the colliders they rest against. The optional colliders each name the bone they ride, a shape (a sphere
     * about its offset, or a capsule from its start to its end, in the bone's bind frame) and a positive radius, every
     * name its own. The optional parts list the parts of the body its editors work on closely, each with a name of its
     * own (never the editor's own whole or hair layers), the bones it holds and optionally the worn slot it holds, the
     * worn slots it shows and whether the face is shaped there; the optional poses name the animation clips its editors
     * strike as poses. The optional follows names the rig this one follows, as a worn piece's or a hair style's own
     * skeleton follows the body it is worn on (the leader pose approach): its bones open with the leader's first bones,
     * by the same names under the same parents in the same order, which the leader poses, and every bone after them is
     * its own, named as none of the leader's is; a rig that follows another is never followed itself.
     */

    // Internal
    private RigManager rigManager;

    // Internal \\

    @Override
    protected void get() {
        this.rigManager = get(RigManager.class);
    }

    // Build \\

    RigHandle build(File file, String rigName) {

        RigData rigData = buildData(ArpgUtility.loadObject(file), rigName, file.getName());

        RigHandle rigHandle = create(RigHandle.class);

        rigHandle.constructor(rigData);

        return rigHandle;
    }

    RigHandle buildDetached(ArpgObjectStruct arpg, String rigName) {

        RigHandle rigHandle = create(RigHandle.class);

        rigHandle.constructor(buildData(arpg, rigName, rigName));

        return rigHandle;
    }

    RigData buildData(ArpgObjectStruct arpg, String rigName, String sourceName) {

        ArpgArrayStruct bonesArray = ArpgUtility.validateArray(arpg, GeometrySetting.RIG_KEY_BONES);

        if (bonesArray.size() == 0)
            throwException("Rig has no bones: " + sourceName);

        if (bonesArray.size() > GeometrySetting.SKINNED_BONE_MASK_CAPACITY)
            throwException("Rig has " + bonesArray.size() + " bones, more than the "
                    + GeometrySetting.SKINNED_BONE_MASK_CAPACITY + " a skinned draw can mask: " + sourceName);

        RigBoneStruct[] bones = new RigBoneStruct[bonesArray.size()];
        Object2IntOpenHashMap<String> boneName2Index = new Object2IntOpenHashMap<>();

        boneName2Index.defaultReturnValue(EngineSetting.INDEX_NOT_FOUND);

        for (int i = 0; i < bonesArray.size(); i++)
            bones[i] = parseBone(bonesArray.get(i).getAsObject(), i, boneName2Index, sourceName);

        RigIkChainStruct[] ikChains = parseIkChains(arpg, bones, boneName2Index, sourceName);
        RigColliderStruct[] colliders = parseColliders(arpg, boneName2Index, sourceName);
        RigSpringChainStruct[] springChains = parseSpringChains(
                arpg, bones, boneName2Index, ikChains, colliders, sourceName);
        RigHandle leaderRigHandle = parseLeader(arpg, rigName, sourceName);

        return new RigData(
                rigName,
                bones,
                boneName2Index,
                ikChains,
                springChains,
                colliders,
                parseParts(arpg, boneName2Index, sourceName),
                parsePoses(arpg),
                leaderRigHandle,
                leaderRigHandle != null ? resolveSharedBones(bones, leaderRigHandle, sourceName) : 0);
    }

    // Leader \\

    private RigHandle parseLeader(ArpgObjectStruct arpg, String rigName, String sourceName) {

        if (!ArpgUtility.hasString(arpg, GeometrySetting.RIG_KEY_FOLLOWS))
            return null;

        String leaderName = arpg.get(GeometrySetting.RIG_KEY_FOLLOWS).getAsString();

        if (leaderName.equals(rigName))
            throwException("Rig follows itself: " + sourceName);

        RigHandle leaderRigHandle = rigManager.getRigHandleFromRigName(leaderName);

        if (leaderRigHandle.isFollower())
            throwException("Rig follows \"" + leaderName + "\", which follows another rig itself: " + sourceName);

        return leaderRigHandle;
    }

    private int resolveSharedBones(RigBoneStruct[] bones, RigHandle leaderRigHandle, String sourceName) {

        int shared = 0;

        while (shared < bones.length && shared < leaderRigHandle.getBoneCount()
                && bones[shared].getName().equals(leaderRigHandle.getBone(shared).getName())) {

            if (bones[shared].getParentIndex() != leaderRigHandle.getBone(shared).getParentIndex())
                throwException("Bone \"" + bones[shared].getName() + "\" hangs from another parent than in the rig it "
                        + "follows, \"" + leaderRigHandle.getRigName() + "\": " + sourceName);

            shared++;
        }

        if (shared == 0)
            throwException("Rig follows \"" + leaderRigHandle.getRigName()
            + "\" but does not open with its root bone \""
                    + leaderRigHandle.getBone(0).getName() + "\": " + sourceName);

        for (int i = shared; i < bones.length; i++)
            if (leaderRigHandle.hasBone(bones[i].getName()))
                throwException("Bone \"" + bones[i].getName() + "\" is the leader's but stands among the rig's own; "
                        + "the bones shared with \"" + leaderRigHandle.getRigName()
                        + "\" must open the rig in its order: "
                        + sourceName);

        return shared;
    }

    // Parse \\

    private RigBoneStruct parseBone(
            ArpgObjectStruct boneArpg,
            int boneIndex,
            Object2IntOpenHashMap<String> boneName2Index,
            String sourceName) {

        String name = ArpgUtility.validateString(boneArpg, GeometrySetting.RIG_KEY_NAME);

        if (boneName2Index.containsKey(name))
            throwException("Duplicate bone name \"" + name + "\" in rig: " + sourceName);

        int parentIndex = parseParentIndex(boneArpg, boneIndex, name, boneName2Index, sourceName);
        Vector3 position = parseVector3(boneArpg, GeometrySetting.RIG_KEY_POSITION, sourceName, true);
        Vector3 rotation = parseVector3(boneArpg, GeometrySetting.RIG_KEY_ROTATION, sourceName, false);
        Vector3 size = parseSize(boneArpg, sourceName);

        boneName2Index.put(name, boneIndex);

        return new RigBoneStruct(name, parentIndex, position, rotation, size, parseSliders(boneArpg, name, sourceName));
    }

    private int parseSliders(ArpgObjectStruct boneArpg, String boneName, String sourceName) {

        if (!ArpgUtility.hasArray(boneArpg, GeometrySetting.RIG_KEY_SLIDERS))
            return 0;

        ArpgArrayStruct slidersArpg = boneArpg.getAsArray(GeometrySetting.RIG_KEY_SLIDERS);
        int channels = 0;

        for (int i = 0; i < slidersArpg.size(); i++) {

            BoneSliderChannel channel = ArpgUtility.toEnum(slidersArpg.get(i).getAsString(), BoneSliderChannel.class);

            if ((channels & channel.getBit()) != 0)
                throwException("Bone \"" + boneName + "\" names slider \"" + ArpgUtility.toEnumName(channel)
                        + "\" twice in rig: " + sourceName);

            channels |= channel.getBit();
        }

        return channels;
    }

    private int parseParentIndex(
            ArpgObjectStruct boneArpg,
            int boneIndex,
            String name,
            Object2IntOpenHashMap<String> boneName2Index,
            String sourceName) {

        boolean hasParent = boneArpg.has(GeometrySetting.RIG_KEY_PARENT)
                && !boneArpg.get(GeometrySetting.RIG_KEY_PARENT).isNull();

        if (!hasParent) {

            if (boneIndex != 0)
                throwException("Only the first bone may omit \"parent\" (root). Offending bone: \""
                        + name + "\" in rig: " + sourceName);

            return EngineSetting.INDEX_NOT_FOUND;
        }

        if (boneIndex == 0)
            throwException("Root bone \"" + name + "\" must not declare a \"parent\" in rig: " + sourceName);

        String parentName = boneArpg.get(GeometrySetting.RIG_KEY_PARENT).getAsString();
        int parentIndex = boneName2Index.getInt(parentName);

        if (parentIndex == EngineSetting.INDEX_NOT_FOUND)
            throwException("Bone \"" + name + "\" references parent \"" + parentName
                    + "\" which is not yet defined. Bones must be declared parent-before-child. Rig: "
                    + sourceName);

        return parentIndex;
    }

    // IK \\

    private RigIkChainStruct[] parseIkChains(
            ArpgObjectStruct arpg,
            RigBoneStruct[] bones,
            Object2IntOpenHashMap<String> boneName2Index,
            String sourceName) {

        if (!ArpgUtility.hasArray(arpg, GeometrySetting.RIG_KEY_IK))
            return new RigIkChainStruct[0];

        ArpgArrayStruct chainsArray = arpg.getAsArray(GeometrySetting.RIG_KEY_IK);
        RigIkChainStruct[] chains = new RigIkChainStruct[chainsArray.size()];

        for (int i = 0; i < chains.length; i++) {

            chains[i] = parseIkChain(chainsArray.get(i).getAsObject(), bones, boneName2Index, sourceName);

            for (int j = 0; j < i; j++)
                if (chains[j].getName().equals(chains[i].getName()))
                    throwException("Duplicate IK handle name \"" + chains[i].getName() + "\" in rig: " + sourceName);
        }

        return chains;
    }

    private RigIkChainStruct parseIkChain(
            ArpgObjectStruct chainArpg,
            RigBoneStruct[] bones,
            Object2IntOpenHashMap<String> boneName2Index,
            String sourceName) {

        String name = ArpgUtility.validateString(chainArpg, GeometrySetting.RIG_KEY_NAME);
        ArpgArrayStruct bonesArray = ArpgUtility.validateArray(chainArpg, GeometrySetting.RIG_KEY_BONES);

        if (bonesArray.size() != GeometrySetting.RIG_IK_CHAIN_BONES)
            throwException("IK handle \"" + name + "\" must name exactly " + GeometrySetting.RIG_IK_CHAIN_BONES
                    + " bones, root to end, in rig: " + sourceName);

        int[] chain = new int[GeometrySetting.RIG_IK_CHAIN_BONES];

        for (int i = 0; i < chain.length; i++) {

            String boneName = bonesArray.get(i).getAsString();

            chain[i] = boneName2Index.getInt(boneName);

            if (chain[i] == EngineSetting.INDEX_NOT_FOUND)
                throwException("IK handle \"" + name + "\" names unknown bone \"" + boneName + "\" in rig: "
                        + sourceName);

            if (i > 0 && bones[chain[i]].getParentIndex() != chain[i - 1])
                throwException("IK handle \"" + name + "\" bone \"" + boneName
                        + "\" is not the child of the bone before it in rig: " + sourceName);
        }

        Vector3 pole = parseVector3(chainArpg, GeometrySetting.RIG_KEY_POLE, sourceName, true);

        if (pole.length() <= 0f)
            throwException("IK handle \"" + name + "\" has no pole direction in rig: " + sourceName);

        return new RigIkChainStruct(
                name, chain[GeometrySetting.RIG_IK_ROOT], chain[GeometrySetting.RIG_IK_MIDDLE],
                chain[GeometrySetting.RIG_IK_END],
                pole.divide(pole.length()));
    }

    // Springs \\

    private RigSpringChainStruct[] parseSpringChains(
            ArpgObjectStruct arpg,
            RigBoneStruct[] bones,
            Object2IntOpenHashMap<String> boneName2Index,
            RigIkChainStruct[] ikChains,
            RigColliderStruct[] colliders,
            String sourceName) {

        if (!ArpgUtility.hasArray(arpg, GeometrySetting.RIG_KEY_SPRINGS))
            return new RigSpringChainStruct[0];

        ArpgArrayStruct chainsArray = arpg.getAsArray(GeometrySetting.RIG_KEY_SPRINGS);
        RigSpringChainStruct[] chains = new RigSpringChainStruct[chainsArray.size()];
        boolean[] sprung = new boolean[bones.length];

        for (int i = 0; i < chains.length; i++) {

            chains[i] = parseSpringChain(
                    chainsArray.get(i).getAsObject(), bones, boneName2Index, ikChains, colliders, sprung, sourceName);

            for (int j = 0; j < i; j++)
                if (chains[j].getName().equals(chains[i].getName()))
                    throwException("Duplicate spring chain name \"" + chains[i].getName() + "\" in rig: "
                            + sourceName);
        }

        return chains;
    }

    private RigSpringChainStruct parseSpringChain(
            ArpgObjectStruct chainArpg,
            RigBoneStruct[] bones,
            Object2IntOpenHashMap<String> boneName2Index,
            RigIkChainStruct[] ikChains,
            RigColliderStruct[] colliders,
            boolean[] sprung,
            String sourceName) {

        String name = ArpgUtility.validateString(chainArpg, GeometrySetting.RIG_KEY_NAME);
        ArpgArrayStruct bonesArray = ArpgUtility.validateArray(chainArpg, GeometrySetting.RIG_KEY_BONES);

        if (bonesArray.size() < AnimationSetting.RIG_SPRING_MIN_BONES)
            throwException("Spring chain \"" + name + "\" must name at least " + AnimationSetting.RIG_SPRING_MIN_BONES
                    + " bones, root to tip, in rig: " + sourceName);

        int[] chain = new int[bonesArray.size()];
        int[][] carried = new int[chain.length][];

        for (int i = 0; i < chain.length; i++) {

            String boneName = bonesArray.get(i).getAsString();

            chain[i] = boneName2Index.getInt(boneName);

            if (chain[i] == EngineSetting.INDEX_NOT_FOUND)
                throwException("Spring chain \"" + name + "\" names unknown bone \"" + boneName + "\" in rig: "
                        + sourceName);

            if (i == 0 && bones[chain[i]].isRoot())
                throwException("Spring chain \"" + name + "\" cannot start at the root bone \"" + boneName
                        + "\" — it must hang from a bone the body moves. Rig: " + sourceName);

            if (i > 0 && bones[chain[i]].getParentIndex() != chain[i - 1])
                throwException("Spring chain \"" + name + "\" bone \"" + boneName
                        + "\" is not the child of the bone before it in rig: " + sourceName);

            if (sprung[chain[i]])
                throwException("Bone \"" + boneName + "\" belongs to more than one spring chain in rig: "
                        + sourceName);

            if (isIkBone(ikChains, chain[i]))
                throwException("Spring chain \"" + name + "\" bone \"" + boneName
                        + "\" is also posed by an IK handle in rig: " + sourceName);

            sprung[chain[i]] = true;
            carried[i] = resolveCarried(bones, chain[i]);
        }

        return new RigSpringChainStruct(
                name,
                chain,
                carried,
                parseSpringValue(chainArpg, GeometrySetting.RIG_KEY_STIFFNESS,
                        AnimationSetting.RIG_SPRING_STIFFNESS_MAX, name, sourceName),
                parseSpringValue(chainArpg, GeometrySetting.RIG_KEY_DAMPING, AnimationSetting.RIG_SPRING_DAMPING_MAX,
                        name, sourceName),
                parseSpringValue(chainArpg, GeometrySetting.RIG_KEY_GRAVITY, AnimationSetting.RIG_SPRING_GRAVITY_MAX,
                        name, sourceName),
                parseSpringValue(chainArpg, GeometrySetting.RIG_KEY_DRAG, AnimationSetting.RIG_SPRING_DRAG_MAX,
                        name, sourceName),
                parseSpringRadius(chainArpg, name, sourceName),
                parseChainColliders(chainArpg, colliders, name, sourceName));
    }

    private float parseSpringRadius(ArpgObjectStruct chainArpg, String name, String sourceName) {

        float radius = ArpgUtility.getFloat(chainArpg, GeometrySetting.RIG_KEY_RADIUS,
                AnimationSetting.RIG_SPRING_RADIUS_DEFAULT);

        if (radius < 0f || radius > AnimationSetting.RIG_SPRING_RADIUS_MAX)
            throwException("Spring chain \"" + name + "\" \"radius\" must lie between 0 and "
                    + AnimationSetting.RIG_SPRING_RADIUS_MAX + ", found " + radius + " in rig: " + sourceName);

        return radius;
    }

    private int[] parseChainColliders(
            ArpgObjectStruct chainArpg,
            RigColliderStruct[] colliders,
            String name,
            String sourceName) {

        if (!ArpgUtility.hasArray(chainArpg, GeometrySetting.RIG_KEY_COLLIDERS))
            return new int[0];

        ArpgArrayStruct namesArray = chainArpg.getAsArray(GeometrySetting.RIG_KEY_COLLIDERS);
        int[] indices = new int[namesArray.size()];

        for (int i = 0; i < indices.length; i++) {

            String colliderName = namesArray.get(i).getAsString();

            indices[i] = findCollider(colliders, colliderName);

            if (indices[i] == EngineSetting.INDEX_NOT_FOUND)
                throwException("Spring chain \"" + name + "\" names unknown collider \"" + colliderName
                        + "\" in rig: " + sourceName);

            for (int j = 0; j < i; j++)
                if (indices[j] == indices[i])
                    throwException("Spring chain \"" + name + "\" names collider \"" + colliderName
                            + "\" more than once in rig: " + sourceName);
        }

        return indices;
    }

    private int findCollider(RigColliderStruct[] colliders, String colliderName) {

        for (int i = 0; i < colliders.length; i++)
            if (colliders[i].getName().equals(colliderName))
                return i;

        return EngineSetting.INDEX_NOT_FOUND;
    }

    private float parseSpringValue(ArpgObjectStruct chainArpg, String key, float max, String name, String sourceName) {

        float value = ArpgUtility.validateFloat(chainArpg, key);

        if (value < 0f || value > max)
            throwException("Spring chain \"" + name + "\" \"" + key + "\" must lie between 0 and " + max
                    + ", found " + value + " in rig: " + sourceName);

        return value;
    }

    private boolean isIkBone(RigIkChainStruct[] ikChains, int boneIndex) {

        for (RigIkChainStruct rigIkChainStruct : ikChains)
            if (rigIkChainStruct.getRootBone() == boneIndex || rigIkChainStruct.getMiddleBone() == boneIndex
                    || rigIkChainStruct.getEndBone() == boneIndex)
                return true;

        return false;
    }

    private int[] resolveCarried(RigBoneStruct[] bones, int boneIndex) {

        boolean[] below = new boolean[bones.length];
        int count = 1;

        below[boneIndex] = true;

        for (int i = boneIndex + 1; i < bones.length; i++)
            if (!bones[i].isRoot() && below[bones[i].getParentIndex()]) {
                below[i] = true;
                count++;
            }

        int[] carried = new int[count];
        int next = 0;

        for (int i = boneIndex; i < bones.length; i++)
            if (below[i])
                carried[next++] = i;

        return carried;
    }

    // Colliders \\

    private RigColliderStruct[] parseColliders(
            ArpgObjectStruct arpg,
            Object2IntOpenHashMap<String> boneName2Index,
            String sourceName) {

        if (!ArpgUtility.hasArray(arpg, GeometrySetting.RIG_KEY_COLLIDERS))
            return new RigColliderStruct[0];

        ArpgArrayStruct collidersArray = arpg.getAsArray(GeometrySetting.RIG_KEY_COLLIDERS);

        if (collidersArray.size() > AnimationSetting.RIG_COLLIDER_MAX)
            throwException("Rig has " + collidersArray.size() + " colliders, more than the "
                    + AnimationSetting.RIG_COLLIDER_MAX + " a rig may carry: " + sourceName);

        RigColliderStruct[] colliders = new RigColliderStruct[collidersArray.size()];

        for (int i = 0; i < colliders.length; i++) {

            colliders[i] = parseCollider(collidersArray.get(i).getAsObject(), boneName2Index, sourceName);

            if (findCollider(colliders, colliders[i].getName()) != i)
                throwException("Duplicate collider name \"" + colliders[i].getName() + "\" in rig: " + sourceName);
        }

        return colliders;
    }

    private RigColliderStruct parseCollider(
            ArpgObjectStruct colliderArpg,
            Object2IntOpenHashMap<String> boneName2Index,
            String sourceName) {

        String name = ArpgUtility.validateString(colliderArpg, GeometrySetting.RIG_KEY_NAME);
        String boneName = ArpgUtility.validateString(colliderArpg, GeometrySetting.RIG_KEY_BONE);
        int boneIndex = boneName2Index.getInt(boneName);

        if (boneIndex == EngineSetting.INDEX_NOT_FOUND)
            throwException("Collider \"" + name + "\" names unknown bone \"" + boneName + "\" in rig: " + sourceName);

        RigColliderShape shape = ArpgUtility.toEnum(
                ArpgUtility.validateString(colliderArpg, GeometrySetting.RIG_KEY_SHAPE), RigColliderShape.class);
        float radius = ArpgUtility.validateFloat(colliderArpg, GeometrySetting.RIG_KEY_RADIUS);

        if (radius <= 0f || radius > AnimationSetting.RIG_COLLIDER_RADIUS_MAX)
            throwException("Collider \"" + name + "\" \"radius\" must lie above 0 and at most "
                    + AnimationSetting.RIG_COLLIDER_RADIUS_MAX + ", found " + radius + " in rig: " + sourceName);

        if (shape == RigColliderShape.SPHERE) {

            Vector3 offset = parseColliderPoint(colliderArpg, GeometrySetting.RIG_KEY_OFFSET, name, sourceName);
            return new RigColliderStruct(name, boneIndex, shape, offset, new Vector3(offset), radius);
        }

        return new RigColliderStruct(
                name,
                boneIndex,
                shape,
                parseColliderPoint(colliderArpg, GeometrySetting.RIG_KEY_START, name, sourceName),
                parseColliderPoint(colliderArpg, GeometrySetting.RIG_KEY_END, name, sourceName),
                radius);
    }

    private Vector3 parseColliderPoint(ArpgObjectStruct colliderArpg, String key, String name, String sourceName) {

        if (!ArpgUtility.hasObject(colliderArpg, key))
            throwException("Collider \"" + name + "\" is missing \"" + key + "\" in rig: " + sourceName);

        return parseVector3(colliderArpg, key, sourceName, true);
    }

    // Parts \\

    private RigPartStruct[] parseParts(
            ArpgObjectStruct arpg,
            Object2IntOpenHashMap<String> boneName2Index,
            String sourceName) {

        if (!ArpgUtility.hasArray(arpg, GeometrySetting.RIG_KEY_PARTS))
            return new RigPartStruct[0];

        ArpgArrayStruct partsArray = arpg.getAsArray(GeometrySetting.RIG_KEY_PARTS);
        RigPartStruct[] parts = new RigPartStruct[partsArray.size()];
        ObjectOpenHashSet<String> names = new ObjectOpenHashSet<>();

        for (int p = 0; p < parts.length; p++) {

            ArpgObjectStruct partArpg = partsArray.get(p).getAsObject();
            String name = ArpgUtility.validateString(partArpg, GeometrySetting.RIG_KEY_NAME);

            if (name.equals(AnimationSetting.RIG_PART_RESERVED_WHOLE)
                    || name.equals(AnimationSetting.RIG_PART_RESERVED_HAIR)
                    || !names.add(name))
                throwException("Rig part \"" + name + "\" is reserved or named twice in rig: " + sourceName);

            parts[p] = new RigPartStruct(
                    name,
                    parsePartBones(partArpg, name, boneName2Index, sourceName),
                    ArpgUtility.getString(partArpg, GeometrySetting.RIG_KEY_HOLDS, ""),
                    parseNames(partArpg, GeometrySetting.RIG_KEY_SHOWS),
                    ArpgUtility.getBoolean(partArpg, GeometrySetting.RIG_KEY_FACE, false));
        }

        return parts;
    }

    private int[] parsePartBones(
            ArpgObjectStruct partArpg,
            String partName,
            Object2IntOpenHashMap<String> boneName2Index,
            String sourceName) {

        ArpgArrayStruct boneNames = ArpgUtility.validateArray(partArpg, GeometrySetting.RIG_KEY_BONES);
        int[] boneIndices = new int[boneNames.size()];

        if (boneIndices.length == 0)
            throwException("Rig part \"" + partName + "\" names no bones in rig: " + sourceName);

        for (int i = 0; i < boneNames.size(); i++) {

            boneIndices[i] = boneName2Index.getInt(boneNames.get(i).getAsString());

            if (boneIndices[i] == EngineSetting.INDEX_NOT_FOUND)
                throwException("Rig part \"" + partName + "\" names unknown bone \""
                        + boneNames.get(i).getAsString() + "\": " + sourceName);
        }

        return boneIndices;
    }

    private String[] parseNames(ArpgObjectStruct arpg, String key) {

        if (!ArpgUtility.hasArray(arpg, key))
            return new String[0];

        ArpgArrayStruct namesArray = arpg.getAsArray(key);
        String[] names = new String[namesArray.size()];

        for (int i = 0; i < names.length; i++)
            names[i] = namesArray.get(i).getAsString();

        return names;
    }

    private String[] parsePoses(ArpgObjectStruct arpg) {

        if (!ArpgUtility.hasArray(arpg, GeometrySetting.RIG_KEY_POSES))
            return new String[0];

        ArpgArrayStruct posesArray = arpg.getAsArray(GeometrySetting.RIG_KEY_POSES);
        String[] poseNames = new String[posesArray.size()];

        for (int i = 0; i < posesArray.size(); i++)
            poseNames[i] = posesArray.get(i).getAsString();

        return poseNames;
    }

    // Vector Parsing \\

    private Vector3 parseVector3(ArpgObjectStruct arpg, String key, String sourceName, boolean required) {

        if (!arpg.has(key) || arpg.get(key).isNull()) {

            if (required)
                throwException("Bone missing required \"" + key + "\" in rig: " + sourceName);

            return new Vector3(0f, 0f, 0f);
        }

        ArpgObjectStruct vector = arpg.getAsObject(key);

        return new Vector3(
                vector.has(EngineSetting.AXIS_KEYS[EngineSetting.AXIS_X])
                ? vector.get(EngineSetting.AXIS_KEYS[EngineSetting.AXIS_X]).getAsFloat() : 0f,
                vector.has(EngineSetting.AXIS_KEYS[EngineSetting.AXIS_Y])
                ? vector.get(EngineSetting.AXIS_KEYS[EngineSetting.AXIS_Y]).getAsFloat() : 0f,
                vector.has(EngineSetting.AXIS_KEYS[EngineSetting.AXIS_Z])
                ? vector.get(EngineSetting.AXIS_KEYS[EngineSetting.AXIS_Z]).getAsFloat() : 0f);
    }

    private Vector3 parseSize(ArpgObjectStruct arpg, String sourceName) {

        if (!arpg.has(GeometrySetting.RIG_KEY_SIZE) || arpg.get(GeometrySetting.RIG_KEY_SIZE).isNull())
            return new Vector3(
                    EngineSetting.DEFAULT_BONE_SIZE,
                    EngineSetting.DEFAULT_BONE_SIZE,
                    EngineSetting.DEFAULT_BONE_SIZE);

        ArpgObjectStruct size = arpg.getAsObject(GeometrySetting.RIG_KEY_SIZE);

        return new Vector3(
                size.has(EngineSetting.AXIS_KEYS[EngineSetting.AXIS_X])
                ? size.get(EngineSetting.AXIS_KEYS[EngineSetting.AXIS_X]).getAsFloat()
                : EngineSetting.DEFAULT_BONE_SIZE,
                size.has(EngineSetting.AXIS_KEYS[EngineSetting.AXIS_Y])
                ? size.get(EngineSetting.AXIS_KEYS[EngineSetting.AXIS_Y]).getAsFloat()
                : EngineSetting.DEFAULT_BONE_SIZE,
                size.has(EngineSetting.AXIS_KEYS[EngineSetting.AXIS_Z])
                ? size.get(EngineSetting.AXIS_KEYS[EngineSetting.AXIS_Z]).getAsFloat()
                : EngineSetting.DEFAULT_BONE_SIZE);
    }
}