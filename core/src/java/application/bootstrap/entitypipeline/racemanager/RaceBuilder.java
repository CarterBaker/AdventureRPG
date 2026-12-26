package application.bootstrap.entitypipeline.racemanager;

import java.io.File;

import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.entitypipeline.animationtree.AnimationParameter;
import application.bootstrap.entitypipeline.animationtree.AnimationTreeHandle;
import application.bootstrap.entitypipeline.animationtreemanager.AnimationTreeManager;
import application.bootstrap.entitypipeline.appearance.AppearanceData;
import application.bootstrap.entitypipeline.inventory.EquipmentAnchorStruct;
import application.bootstrap.entitypipeline.inventory.EquipmentBoard;
import application.bootstrap.entitypipeline.inventory.EquipmentBoxStruct;
import application.bootstrap.entitypipeline.race.BodyPartStruct;
import application.bootstrap.entitypipeline.race.RaceData;
import application.bootstrap.entitypipeline.race.RaceGenderStruct;
import application.bootstrap.entitypipeline.race.RaceHandle;
import application.bootstrap.entitypipeline.speciesmanager.SpeciesManager;
import application.bootstrap.geometrypipeline.mesh.MeshHandle;
import application.bootstrap.geometrypipeline.meshmanager.MeshManager;
import application.bootstrap.geometrypipeline.rig.RigHandle;
import application.bootstrap.geometrypipeline.rigmanager.RigManager;
import application.bootstrap.geometrypipeline.skinnedbuffer.SkinnedOverlayStruct;
import application.bootstrap.geometrypipeline.skinnedbuffer.SkinnedVariantUtility;
import application.bootstrap.itempipeline.bodyslotmanager.BodySlotManager;
import application.bootstrap.itempipeline.itemdefinition.EquipmentSide;
import application.bootstrap.progressionpipeline.gendermanager.GenderManager;
import application.bootstrap.shaderpipeline.material.MaterialInstance;
import application.bootstrap.shaderpipeline.materialmanager.MaterialManager;
import application.bootstrap.shaderpipeline.texturemanager.TextureManager;
import engine.root.BuilderPackage;
import engine.root.EngineSetting;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;

class RaceBuilder extends BuilderPackage {

    /*
     * Parses race ARPG into RaceData wrapped in a RaceHandle. "genders" maps
     * every gender the race may be made as, at least one, the first its
     * default, to the character model it requires: a rigged "mesh", the "rig"
     * that mesh is skinned to, the "material" it is drawn with and the
     * "animation_tree" it moves by, on that rig, beside the "shapes" and
     * "features" it starts with. Every gender must be on one rig, the race's,
     * since its "equipment" boxes' anchors, its optional "appearance" and every
     * clip it plays are laid out by those bones. Genders naming one material
     * share one clone. "playable" (true unless it says otherwise) offers the
     * race in the game's creator. "species" names what its bodies breathe and
     * bear. "life" holds how long a being of the race lives: its "lifespan" and
     * the "spread" a life strays from it either way, and the "adult" age it
     * comes of age at, each in calendar years, the "child_scale" a newborn
     * stands of a grown one's height, and the "age_shape", a slider of its
     * appearance a child's youth is weighed on, the engine's defaults for any
     * left out. "equipment" lists the body's equipment boxes in the order the
     * board shows them: each its "name", "label", the body "slots" it stands
     * for, whether it is a "hand" or the "pack", whether it is "hideable" (true
     * unless it says otherwise), its "side", its "board" and the "anchors" a
     * piece is fixed at, each a "bone" with a "position", "rotation", "size"
     * and whether it is a "hold". "body" lists the parts a body of the race
     * lies in once dead, the trunk first and every part after the one it hangs
     * on: each its "name", the "bone" it hangs from, its share of the body's
     * "mass", the "points" its flesh is felt at from that bone's joint, each
     * with a "radius", and the "limits" its joint bends to, a "min" and a "max"
     * in degrees about each axis. A part that comes off has a "toughness" and
     * the radius it is "cut" across. Its "container" is the item it is searched
     * as and its "equipment" the boxes whose gear goes with it. Bootstrap only,
     * apart from the unregistered preview builds an editor makes of a race it
     * is changing.
     */

    // Internal
    private MeshManager meshManager;
    private RigManager rigManager;
    private MaterialManager materialManager;
    private TextureManager textureManager;
    private AnimationTreeManager animationTreeManager;
    private GenderManager genderManager;
    private BodySlotManager bodySlotManager;
    private SpeciesManager speciesManager;
    private AppearanceBuilder appearanceBuilder;

    // Internal \\

    @Override
    protected void get() {

        // Internal
        this.meshManager = get(MeshManager.class);
        this.rigManager = get(RigManager.class);
        this.materialManager = get(MaterialManager.class);
        this.textureManager = get(TextureManager.class);
        this.animationTreeManager = get(AnimationTreeManager.class);
        this.genderManager = get(GenderManager.class);
        this.bodySlotManager = get(BodySlotManager.class);
        this.speciesManager = get(SpeciesManager.class);
        this.appearanceBuilder = get(AppearanceBuilder.class);
    }

    // Build \\

    RaceHandle build(File file, String raceName) {
        return build(ArpgUtility.loadObject(file), raceName);
    }

    RaceHandle build(ArpgObjectStruct arpg, String raceName) {

        ArpgObjectStruct gendersArpg = ArpgUtility.validateObject(arpg, EntitySetting.RACE_KEY_GENDERS);
        RaceGenderStruct[] genders = parseGenders(gendersArpg, readLayerNames(arpg), raceName);
        RigHandle rigHandle = genders[0].getRigHandle();
        EquipmentBoxStruct[] equipmentBoxes = ArpgUtility.hasArray(arpg, EntitySetting.RACE_KEY_EQUIPMENT)
                ? parseEquipmentBoxes(arpg.getAsArray(EntitySetting.RACE_KEY_EQUIPMENT), rigHandle, raceName)
                : new EquipmentBoxStruct[0];

        AppearanceData appearanceData = ArpgUtility.hasObject(arpg, EntitySetting.RACE_KEY_APPEARANCE)
                ? appearanceBuilder.build(arpg.getAsObject(EntitySetting.RACE_KEY_APPEARANCE), gendersArpg, genders,
                raceName)
                : null;

        ArpgObjectStruct lifeArpg = ArpgUtility.hasObject(arpg, EntitySetting.RACE_KEY_LIFE)
                ? arpg.getAsObject(EntitySetting.RACE_KEY_LIFE)
                : new ArpgObjectStruct();
        float lifespanYears = ArpgUtility.getFloat(lifeArpg, EntitySetting.RACE_KEY_LIFESPAN,
                EntitySetting.DEFAULT_RACE_LIFESPAN_YEARS);
        float spreadYears = ArpgUtility.getFloat(
                lifeArpg, EntitySetting.RACE_KEY_SPREAD, EntitySetting.DEFAULT_RACE_LIFESPAN_SPREAD_YEARS);
        float adultYears = ArpgUtility.getFloat(lifeArpg, EntitySetting.RACE_KEY_ADULT,
                EntitySetting.DEFAULT_RACE_ADULT_YEARS);
        float childScale = ArpgUtility.getFloat(
                lifeArpg, EntitySetting.RACE_KEY_CHILD_SCALE, EntitySetting.DEFAULT_RACE_CHILD_SCALE);
        int ageShapeIndex = resolveAgeShape(
                ArpgUtility.getString(lifeArpg, EntitySetting.RACE_KEY_AGE_SHAPE, EntitySetting.RACE_AGE_SHAPE_NONE),
                appearanceData,
                raceName);

        validateLife(lifespanYears, spreadYears, adultYears, raceName);

        if (childScale <= 0f || childScale > 1f)
            throwException("Race \"life\" \"child_scale\" " + childScale
                    + " — a newborn stands above 0 and at most 1 of a grown one's height. Source: " + raceName);

        RaceHandle raceHandle = create(RaceHandle.class);

        raceHandle.constructor(new RaceData(
                raceName,
                ArpgUtility.getBoolean(arpg, EntitySetting.RACE_KEY_PLAYABLE, true),
                speciesManager.getSpeciesHandleFromSpeciesID(
                        speciesManager.getSpeciesIDFromSpeciesName(
                                ArpgUtility.validateString(arpg, EntitySetting.RACE_KEY_SPECIES))),
                rigHandle,
                genders,
                appearanceData,
                equipmentBoxes,
                parseBody(ArpgUtility.validateArray(arpg, EntitySetting.RACE_KEY_BODY), rigHandle, equipmentBoxes,
                        raceName),
                lifespanYears,
                spreadYears,
                adultYears,
                childScale,
                ageShapeIndex));

        return raceHandle;
    }

    // Life \\

    private void validateLife(float lifespanYears, float spreadYears, float adultYears, String raceName) {

        if (adultYears < 0f || spreadYears < 0f)
            throwException("Race \"life\" needs an \"adult\" age and a \"spread\" of at least 0. Source: "
                    + raceName);

        if (lifespanYears - spreadYears <= adultYears)
            throwException("Race \"life\" has a \"lifespan\" of " + lifespanYears + " years straying "
                    + spreadYears + " either way, so a being of it may die before coming of age at " + adultYears
                    + ". Source: " + raceName);
    }

    private int resolveAgeShape(String shapeName, AppearanceData appearanceData, String raceName) {

        if (shapeName.isEmpty())
            return EngineSetting.INDEX_NOT_FOUND;

        int shapeIndex = appearanceData != null ? appearanceData.findShape(shapeName) : EngineSetting.INDEX_NOT_FOUND;

        if (shapeIndex == EngineSetting.INDEX_NOT_FOUND)
            throwException("Race \"life\" \"age_shape\" names \"" + shapeName
                    + "\", which is no slider of the race's appearance. Source: " + raceName);

        return shapeIndex;
    }

    // Genders \\

    private String[] readLayerNames(ArpgObjectStruct arpg) {

        ArpgObjectStruct appearanceArpg = ArpgUtility.hasObject(arpg, EntitySetting.RACE_KEY_APPEARANCE)
                ? arpg.getAsObject(EntitySetting.RACE_KEY_APPEARANCE)
                : new ArpgObjectStruct();

        if (!ArpgUtility.hasArray(appearanceArpg, EntitySetting.APPEARANCE_KEY_LAYERS))
            return new String[0];

        ArpgArrayStruct layersArpg = appearanceArpg.getAsArray(EntitySetting.APPEARANCE_KEY_LAYERS);
        String[] layerNames = new String[layersArpg.size()];

        for (int i = 0; i < layerNames.length; i++)
            layerNames[i] = ArpgUtility.validateString(
                    layersArpg.get(i).getAsObject(), EntitySetting.APPEARANCE_KEY_NAME);

        return layerNames;
    }

    private RaceGenderStruct[] parseGenders(ArpgObjectStruct gendersArpg, String[] layerNames, String raceName) {

        if (gendersArpg.size() == 0)
            throwException("Race must list at least one gender under \"genders\". Source: " + raceName);

        RaceGenderStruct[] genders = new RaceGenderStruct[gendersArpg.size()];
        Object2ObjectOpenHashMap<String, MaterialInstance> materialName2Material = new Object2ObjectOpenHashMap<>();
        int index = 0;

        for (String genderName : gendersArpg.keySet()) {

            RaceGenderStruct raceGenderStruct = parseGender(
                    genderName,
                    gendersArpg.getAsObject(genderName),
                    materialName2Material,
                    layerNames,
                    raceName);

            if (index > 0 && raceGenderStruct.getRigHandle() != genders[0].getRigHandle())
                throwException("Race gender \"" + genderName + "\" is on rig \""
                        + raceGenderStruct.getRigHandle().getRigName() + "\" but the race is on \""
                        + genders[0].getRigHandle().getRigName()
                        + "\" — every gender of a race must share one rig, since its sliders, anchors and clips "
                        + "are laid out by its bones. Source: " + raceName);

            genders[index++] = raceGenderStruct;
        }

        return genders;
    }

    private RaceGenderStruct parseGender(
            String genderName,
            ArpgObjectStruct genderArpg,
            Object2ObjectOpenHashMap<String, MaterialInstance> materialName2Material,
            String[] layerNames,
            String raceName) {

        String meshName = ArpgUtility.validateString(genderArpg, EntitySetting.RACE_KEY_MESH);
        String rigName = ArpgUtility.validateString(genderArpg, EntitySetting.RACE_KEY_RIG);
        String materialName = ArpgUtility.validateString(genderArpg, EntitySetting.RACE_KEY_MATERIAL);
        String treeName = ArpgUtility.validateString(genderArpg, EntitySetting.RACE_KEY_ANIMATION_TREE);

        MeshHandle meshHandle = meshManager.getMeshHandleFromMeshName(meshName);
        RigHandle rigHandle = rigManager.getRigHandleFromRigName(rigName);
        AnimationTreeHandle animationTreeHandle = animationTreeManager.getAnimationTreeHandleFromTreeName(treeName);

        if (!meshHandle.hasRig() || meshHandle.getRigHandle() != rigHandle)
            throwException("Race gender \"" + genderName + "\" wears mesh \"" + meshName
                    + "\", which is not skinned to its rig \"" + rigName + "\". Source: " + raceName);

        if (animationTreeHandle.getRigHandle() != rigHandle)
            throwException("Race gender \"" + genderName + "\" moves by animation tree \"" + treeName
                    + "\", which targets a different rig than its rig \"" + rigName + "\". Source: " + raceName);

        MaterialInstance materialInstance = materialName2Material.get(materialName);

        if (materialInstance == null) {
            materialInstance = materialManager.cloneMaterial(materialName);
            materialName2Material.put(materialName, materialInstance);
        }

        return new RaceGenderStruct(
                genderManager.getGenderIDFromGenderName(genderName),
                meshHandle,
                rigHandle,
                materialInstance,
                animationTreeHandle,
                parseOverlays(genderArpg, layerNames, genderName, raceName));
    }

    // Overlays \\

    private SkinnedOverlayStruct[] parseOverlays(
            ArpgObjectStruct genderArpg,
            String[] layerNames,
            String genderName,
            String raceName) {

        SkinnedOverlayStruct[] overlays = new SkinnedOverlayStruct[layerNames.length];

        if (!ArpgUtility.hasObject(genderArpg, EntitySetting.RACE_KEY_OVERLAYS))
            return overlays;

        ArpgObjectStruct overlaysArpg = genderArpg.getAsObject(EntitySetting.RACE_KEY_OVERLAYS);

        for (String key : overlaysArpg.keySet()) {

            int layerIndex = findLayer(layerNames, key);

            if (layerIndex == EngineSetting.INDEX_NOT_FOUND)
                throwException("Race gender \"" + genderName + "\" places overlay \"" + key
                        + "\", which the race's appearance does not list as a layer. Source: " + raceName);

            ArpgObjectStruct overlayArpg = overlaysArpg.getAsObject(key);

            overlays[layerIndex] = new SkinnedOverlayStruct(
                    SkinnedVariantUtility.parse(overlayArpg, EntitySetting.RACE_KEY_STYLES, textureManager, genderName
                    + " " + key,
                            raceName),
                    parseOverlayRegion(overlayArpg, genderName, key, raceName));
        }

        return overlays;
    }

    private int findLayer(String[] layerNames, String layerName) {

        for (int i = 0; i < layerNames.length; i++)
            if (layerNames[i].equals(layerName))
                return i;

        return EngineSetting.INDEX_NOT_FOUND;
    }

    private float[] parseOverlayRegion(ArpgObjectStruct overlayArpg, String genderName, String key, String raceName) {

        ArpgArrayStruct regionArpg = ArpgUtility.validateArray(
                overlayArpg,
                EntitySetting.RACE_KEY_REGION,
                EntitySetting.RACE_REGION_FLOATS);
        float[] region = new float[EntitySetting.RACE_REGION_FLOATS];

        for (int i = 0; i < region.length; i++)
            region[i] = regionArpg.get(i).getAsFloat();

        float minU = region[EntitySetting.RACE_REGION_MIN_U];
        float minV = region[EntitySetting.RACE_REGION_MIN_V];
        float maxU = region[EntitySetting.RACE_REGION_MAX_U];
        float maxV = region[EntitySetting.RACE_REGION_MAX_V];

        if (minU < 0f || minV < 0f || maxU > 1f || maxV > 1f || maxU <= minU || maxV <= minV)
            throwException("Race gender \"" + genderName + "\" gives overlay \"" + key
                    + "\" a region outside the UV layout or of no size. Source: " + raceName);

        return region;
    }

    // Equipment \\

    private EquipmentBoxStruct[] parseEquipmentBoxes(ArpgArrayStruct boxesArpg, RigHandle rigHandle, String raceName) {

        EquipmentBoxStruct[] equipmentBoxes = new EquipmentBoxStruct[boxesArpg.size()];

        for (int i = 0; i < equipmentBoxes.length; i++) {

            ArpgObjectStruct boxArpg = boxesArpg.get(i).getAsObject();
            String boxName = ArpgUtility.validateString(boxArpg, EntitySetting.RACE_KEY_BOX_NAME);

            for (int j = 0; j < i; j++)
                if (equipmentBoxes[j].getBoxName().equals(boxName))
                    throwException("Race names the equipment box \"" + boxName + "\" twice. Source: " + raceName);

            equipmentBoxes[i] = new EquipmentBoxStruct(
                    boxName,
                    ArpgUtility.getString(boxArpg, EntitySetting.RACE_KEY_BOX_LABEL, boxName),
                    i,
                    bodySlotManager.resolveMask(
                            ArpgUtility.validateArray(boxArpg, EntitySetting.RACE_KEY_BOX_SLOTS),
                            raceName + " box " + boxName),
                    ArpgUtility.getBoolean(boxArpg, EntitySetting.RACE_KEY_BOX_HAND, false),
                    ArpgUtility.getBoolean(boxArpg, EntitySetting.RACE_KEY_BOX_PACK, false),
                    ArpgUtility.getBoolean(boxArpg, EntitySetting.RACE_KEY_BOX_HIDEABLE, true),
                    ArpgUtility.getEnum(boxArpg, EntitySetting.RACE_KEY_BOX_SIDE, EquipmentSide.class,
                            EquipmentSide.NONE),
                    ArpgUtility.getEnum(boxArpg, EntitySetting.RACE_KEY_BOX_BOARD, EquipmentBoard.class,
                            EquipmentBoard.NONE),
                    parseEquipmentAnchors(boxArpg, rigHandle, boxName, raceName));

            if (equipmentBoxes[i].getSlotMask() == 0L)
                throwException("Race equipment box \"" + boxName + "\" stands for no body slot. Source: "
                        + raceName);
        }

        return equipmentBoxes;
    }

    private EquipmentAnchorStruct[] parseEquipmentAnchors(
            ArpgObjectStruct boxArpg,
            RigHandle rigHandle,
            String boxName,
            String raceName) {

        if (!ArpgUtility.hasArray(boxArpg, EntitySetting.RACE_KEY_BOX_ANCHORS))
            return new EquipmentAnchorStruct[0];

        ArpgArrayStruct anchorsArpg = boxArpg.getAsArray(EntitySetting.RACE_KEY_BOX_ANCHORS);
        EquipmentAnchorStruct[] anchors = new EquipmentAnchorStruct[anchorsArpg.size()];

        for (int i = 0; i < anchors.length; i++) {

            ArpgObjectStruct anchorArpg = anchorsArpg.get(i).getAsObject();
            String boneName = ArpgUtility.validateString(anchorArpg, EntitySetting.RACE_KEY_BONE);

            if (!rigHandle.hasBone(boneName))
                throwException("Race equipment box \"" + boxName + "\" is anchored to bone \"" + boneName
                        + "\", which its rig does not have. Source: " + raceName);

            anchors[i] = new EquipmentAnchorStruct(
                    rigHandle.getBoneIndex(boneName),
                    parseAnchorVector(anchorArpg, EntitySetting.RACE_KEY_POSITION, 0f),
                    parseAnchorVector(anchorArpg, EntitySetting.RACE_KEY_ROTATION, 0f),
                    parseAnchorVector(anchorArpg, EntitySetting.RACE_KEY_SIZE, EntitySetting.DEFAULT_ENTITY_SIZE),
                    ArpgUtility.getBoolean(anchorArpg, EntitySetting.RACE_KEY_HOLD, false),
                    ArpgUtility.getEnum(anchorArpg, EntitySetting.RACE_KEY_GRIP, AnimationParameter.class, null));
        }

        return anchors;
    }

    private Vector3 parseAnchorVector(ArpgObjectStruct anchorArpg, String key, float defaultValue) {

        if (!ArpgUtility.hasArray(anchorArpg, key))
            return new Vector3(defaultValue);

        return toVector3(ArpgUtility.validateArray(anchorArpg, key, EngineSetting.VECTOR3_COMPONENT_COUNT));
    }

    private Vector3 toVector3(ArpgArrayStruct vectorArpg) {
        return new Vector3(
                vectorArpg.get(EngineSetting.AXIS_X).getAsFloat(),
                vectorArpg.get(EngineSetting.AXIS_Y).getAsFloat(),
                vectorArpg.get(EngineSetting.AXIS_Z).getAsFloat());
    }

    // Body \\

    private BodyPartStruct[] parseBody(
            ArpgArrayStruct bodyArpg,
            RigHandle rigHandle,
            EquipmentBoxStruct[] equipmentBoxes,
            String raceName) {

        if (bodyArpg.isEmpty())
            throwException("Race \"body\" lists no parts. Source: " + raceName);

        BodyPartStruct[] bodyParts = new BodyPartStruct[bodyArpg.size()];

        for (int i = 0; i < bodyParts.length; i++)
            bodyParts[i] = parseBodyPart(bodyArpg.get(i).getAsObject(), bodyParts, i, rigHandle, equipmentBoxes,
                    raceName);

        return bodyParts;
    }

    private BodyPartStruct parseBodyPart(
            ArpgObjectStruct partArpg,
            BodyPartStruct[] bodyParts,
            int partIndex,
            RigHandle rigHandle,
            EquipmentBoxStruct[] equipmentBoxes,
            String raceName) {

        String partName = ArpgUtility.validateString(partArpg, EntitySetting.RACE_KEY_PART_NAME);
        String boneName = ArpgUtility.validateString(partArpg, EntitySetting.RACE_KEY_BONE);

        if (!rigHandle.hasBone(boneName))
            throwException("Race body part \"" + partName + "\" hangs from bone \"" + boneName
                    + "\", which its rig does not have. Source: " + raceName);

        int boneIndex = rigHandle.getBoneIndex(boneName);
        int parentIndex = findParentPart(bodyParts, partIndex, rigHandle, boneIndex);

        if (partIndex > 0 && parentIndex == EngineSetting.INDEX_NOT_FOUND)
            throwException("Race body part \"" + partName
                    + "\" hangs on no part listed before it. Source: " + raceName);

        float mass = ArpgUtility.validateFloat(partArpg, EntitySetting.RACE_KEY_PART_MASS);
        float toughness = ArpgUtility.getFloat(partArpg, EntitySetting.RACE_KEY_PART_TOUGHNESS,
                EntitySetting.RACE_PART_TOUGHNESS_NONE);

        if (mass <= 0f || toughness < 0f)
            throwException("Race body part \"" + partName
                    + "\" needs a \"mass\" above 0 and a \"toughness\" of at least 0. Source: " + raceName);

        ArpgObjectStruct limitsArpg = partIndex > 0
                ? ArpgUtility.validateObject(partArpg, EntitySetting.RACE_KEY_PART_LIMITS)
                : null;

        return new BodyPartStruct(
                partName,
                boneIndex,
                parentIndex,
                mass,
                parsePoints(
                        ArpgUtility.validateArray(partArpg, EntitySetting.RACE_KEY_PART_POINTS), partName, raceName),
                parseLimit(limitsArpg, EntitySetting.RACE_KEY_PART_LIMIT_MIN),
                parseLimit(limitsArpg, EntitySetting.RACE_KEY_PART_LIMIT_MAX),
                toughness,
                toughness > 0f ? ArpgUtility.validateFloat(partArpg, EntitySetting.RACE_KEY_PART_CUT) : 0f,
                ArpgUtility.validateString(partArpg, EntitySetting.RACE_KEY_PART_CONTAINER),
                parsePartEquipment(
                        ArpgUtility.validateArray(partArpg, EntitySetting.RACE_KEY_PART_EQUIPMENT), equipmentBoxes,
                        partName, raceName));
    }

    private static int findParentPart(
            BodyPartStruct[] bodyParts,
            int partCount,
            RigHandle rigHandle,
            int boneIndex) {

        int bone = boneIndex;

        while (!rigHandle.getBone(bone).isRoot()) {

            bone = rigHandle.getBone(bone).getParentIndex();

            for (int i = 0; i < partCount; i++)
                if (bodyParts[i].getBoneIndex() == bone)
                    return i;
        }

        return EngineSetting.INDEX_NOT_FOUND;
    }

    private float[] parsePoints(ArpgArrayStruct pointsArpg, String partName, String raceName) {

        if (pointsArpg.isEmpty())
            throwException("Race body part \"" + partName + "\" has no \"points\". Source: " + raceName);

        float[] points = new float[pointsArpg.size() * EntitySetting.BODY_POINT_FLOATS];

        for (int i = 0; i < pointsArpg.size(); i++) {

            ArpgObjectStruct pointArpg = pointsArpg.get(i).getAsObject();
            int base = i * EntitySetting.BODY_POINT_FLOATS;

            points[base + EngineSetting.AXIS_X] = ArpgUtility.validateFloat(pointArpg, EntitySetting.RACE_KEY_X);
            points[base + EngineSetting.AXIS_Y] = ArpgUtility.validateFloat(pointArpg, EntitySetting.RACE_KEY_Y);
            points[base + EngineSetting.AXIS_Z] = ArpgUtility.validateFloat(pointArpg, EntitySetting.RACE_KEY_Z);
            points[base + EntitySetting.BODY_POINT_RADIUS] = ArpgUtility.validateFloat(
                    pointArpg, EntitySetting.RACE_KEY_PART_RADIUS);
        }

        return points;
    }

    private Vector3 parseLimit(ArpgObjectStruct limitsArpg, String key) {

        if (limitsArpg == null)
            return new Vector3();

        ArpgObjectStruct limitArpg = ArpgUtility.validateObject(limitsArpg, key);

        return new Vector3(
                ArpgUtility.validateFloat(limitArpg, EntitySetting.RACE_KEY_X),
                ArpgUtility.validateFloat(limitArpg, EntitySetting.RACE_KEY_Y),
                ArpgUtility.validateFloat(limitArpg, EntitySetting.RACE_KEY_Z));
    }

    private int[] parsePartEquipment(
            ArpgArrayStruct equipmentArpg,
            EquipmentBoxStruct[] equipmentBoxes,
            String partName,
            String raceName) {

        int[] boxIndexes = new int[equipmentArpg.size()];

        for (int i = 0; i < boxIndexes.length; i++) {

            String boxName = equipmentArpg.get(i).getAsString();

            boxIndexes[i] = EngineSetting.INDEX_NOT_FOUND;

            for (EquipmentBoxStruct equipmentBoxStruct : equipmentBoxes)
                if (equipmentBoxStruct.getBoxName().equals(boxName))
                    boxIndexes[i] = equipmentBoxStruct.getBoxIndex();

            if (boxIndexes[i] == EngineSetting.INDEX_NOT_FOUND)
                throwException("Race body part \"" + partName + "\" carries the equipment box \"" + boxName
                        + "\", which the race does not have. Source: " + raceName);
        }

        return boxIndexes;
    }
}
