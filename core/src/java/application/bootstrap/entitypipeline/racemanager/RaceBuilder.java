package application.bootstrap.entitypipeline.racemanager;

import java.io.File;

import application.bootstrap.entitypipeline.animationtree.AnimationTreeHandle;
import application.bootstrap.entitypipeline.animationtreemanager.AnimationTreeManager;
import application.bootstrap.entitypipeline.appearance.AppearanceData;
import application.bootstrap.entitypipeline.inventory.EquipmentAnchorStruct;
import application.bootstrap.entitypipeline.inventory.EquipmentSlot;
import application.bootstrap.entitypipeline.race.RaceData;
import application.bootstrap.entitypipeline.race.RaceGenderStruct;
import application.bootstrap.entitypipeline.race.RaceHandle;
import application.bootstrap.geometrypipeline.mesh.MeshHandle;
import application.bootstrap.geometrypipeline.meshmanager.MeshManager;
import application.bootstrap.geometrypipeline.rig.RigHandle;
import application.bootstrap.geometrypipeline.rigmanager.RigManager;
import application.bootstrap.geometrypipeline.skinnedbuffer.SkinnedOverlay;
import application.bootstrap.geometrypipeline.skinnedbuffer.SkinnedOverlayStruct;
import application.bootstrap.geometrypipeline.skinnedbuffer.SkinnedVariantUtility;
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
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class RaceBuilder extends BuilderPackage {

    /*
     * Parses race ARPG into RaceData wrapped in a RaceHandle. "genders" maps
     * every gender the race may be made as, at least one, the first its
     * default, to the character model it requires: a rigged "mesh", the
     * "rig" that mesh is skinned to, the "material" it is drawn with and the
     * "animation_tree" it moves by, on that rig, beside the "shapes" and
     * "features" it starts with. Every gender must be on one rig, the race's,
     * since its "equipment" anchors, its optional "appearance" and every clip
     * it plays are laid out by those bones. Genders naming one material share
     * one clone. "playable" (true unless it says otherwise) offers the race
     * in the game's creator. "life" holds how long a being of the race lives:
     * its "lifespan" and the "spread" a life strays from it either way, and
     * the "adult" age it comes of age at, each in calendar years, the
     * "child_scale" a newborn stands of a grown one's height, and the
     * "age_shape", a slider of its appearance a child's youth is weighed
     * on, the engine's defaults for any left out. Bootstrap only, apart from the unregistered preview builds
     * an editor makes of a race it is changing.
     */

    // Internal
    private MeshManager meshManager;
    private RigManager rigManager;
    private MaterialManager materialManager;
    private TextureManager textureManager;
    private AnimationTreeManager animationTreeManager;
    private GenderManager genderManager;
    private AppearanceBuilder appearanceBuilder;

    // Base \\

    @Override
    protected void get() {

        // Internal
        this.meshManager = get(MeshManager.class);
        this.rigManager = get(RigManager.class);
        this.materialManager = get(MaterialManager.class);
        this.textureManager = get(TextureManager.class);
        this.animationTreeManager = get(AnimationTreeManager.class);
        this.genderManager = get(GenderManager.class);
        this.appearanceBuilder = get(AppearanceBuilder.class);
    }

    // Build \\

    RaceHandle build(File file, String raceName) {
        return build(ArpgUtility.loadObject(file), raceName);
    }

    RaceHandle build(ArpgObjectStruct arpg, String raceName) {

        ArpgObjectStruct gendersArpg = ArpgUtility.validateObject(arpg, "genders");
        RaceGenderStruct[] genders = parseGenders(gendersArpg, raceName);
        RigHandle rigHandle = genders[0].getRigHandle();
        ObjectArrayList<EquipmentAnchorStruct> equipmentAnchors = new ObjectArrayList<>();

        if (ArpgUtility.hasArray(arpg, "equipment"))
            parseEquipmentAnchors(arpg.getAsArray("equipment"), rigHandle, equipmentAnchors, raceName);

        AppearanceData appearanceData = ArpgUtility.hasObject(arpg, "appearance")
                ? appearanceBuilder.build(arpg.getAsObject("appearance"), gendersArpg, genders, raceName)
                : null;

        ArpgObjectStruct lifeArpg = ArpgUtility.hasObject(arpg, "life")
                ? arpg.getAsObject("life")
                : new ArpgObjectStruct();
        float lifespanYears = ArpgUtility.getFloat(lifeArpg, "lifespan", EngineSetting.DEFAULT_RACE_LIFESPAN_YEARS);
        float spreadYears = ArpgUtility.getFloat(
                lifeArpg, "spread", EngineSetting.DEFAULT_RACE_LIFESPAN_SPREAD_YEARS);
        float adultYears = ArpgUtility.getFloat(lifeArpg, "adult", EngineSetting.DEFAULT_RACE_ADULT_YEARS);
        float childScale = ArpgUtility.getFloat(
                lifeArpg, "child_scale", EngineSetting.DEFAULT_RACE_CHILD_SCALE);
        int ageShapeIndex = resolveAgeShape(
                ArpgUtility.getString(lifeArpg, "age_shape", EngineSetting.RACE_AGE_SHAPE_NONE),
                appearanceData,
                raceName);

        validateLife(lifespanYears, spreadYears, adultYears, raceName);

        if (childScale <= 0f || childScale > 1f)
            throwException("Race \"life\" \"child_scale\" " + childScale
                    + " — a newborn stands above 0 and at most 1 of a grown one's height. Source: " + raceName);

        RaceHandle raceHandle = create(RaceHandle.class);
        raceHandle.constructor(new RaceData(
                raceName,
                ArpgUtility.getBoolean(arpg, "playable", true),
                rigHandle,
                genders,
                appearanceData,
                equipmentAnchors,
                lifespanYears,
                spreadYears,
                adultYears,
                childScale,
                ageShapeIndex));

        return raceHandle;
    }

    // Life \\

    // A life must outlast coming of age even at its shortest, or no being of the race could ever hold a spot
    private void validateLife(float lifespanYears, float spreadYears, float adultYears, String raceName) {

        if (adultYears < 0f || spreadYears < 0f)
            throwException("Race \"life\" needs an \"adult\" age and a \"spread\" of at least 0. Source: "
                    + raceName);

        if (lifespanYears - spreadYears <= adultYears)
            throwException("Race \"life\" has a \"lifespan\" of " + lifespanYears + " years straying "
                    + spreadYears + " either way, so a being of it may die before coming of age at " + adultYears
                    + ". Source: " + raceName);
    }

    // The slider a race's young weigh their youth on, none when it names none; a name no slider has is an error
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

    // Every gender in the order listed, each on the first's rig
    private RaceGenderStruct[] parseGenders(ArpgObjectStruct gendersArpg, String raceName) {

        if (gendersArpg.size() == 0)
            throwException("Race must list at least one gender under \"genders\". Source: " + raceName);

        RaceGenderStruct[] genders = new RaceGenderStruct[gendersArpg.size()];
        Object2ObjectOpenHashMap<String, MaterialInstance> materialName2Material = new Object2ObjectOpenHashMap<>();
        int index = 0;

        for (String genderName : gendersArpg.keySet()) {

            RaceGenderStruct gender = parseGender(
                    genderName,
                    gendersArpg.getAsObject(genderName),
                    materialName2Material,
                    raceName);

            if (index > 0 && gender.getRigHandle() != genders[0].getRigHandle())
                throwException("Race gender \"" + genderName + "\" is on rig \"" + gender.getRigHandle().getRigName()
                        + "\" but the race is on \"" + genders[0].getRigHandle().getRigName()
                        + "\" — every gender of a race must share one rig, since its sliders, anchors and clips "
                        + "are laid out by its bones. Source: " + raceName);

            genders[index++] = gender;
        }

        return genders;
    }

    private RaceGenderStruct parseGender(
            String genderName,
            ArpgObjectStruct genderArpg,
            Object2ObjectOpenHashMap<String, MaterialInstance> materialName2Material,
            String raceName) {

        String meshName = ArpgUtility.validateString(genderArpg, "mesh");
        String rigName = ArpgUtility.validateString(genderArpg, "rig");
        String materialName = ArpgUtility.validateString(genderArpg, "material");
        String treeName = ArpgUtility.validateString(genderArpg, "animation_tree");

        MeshHandle meshHandle = meshManager.getMeshHandleFromMeshName(meshName);
        RigHandle rigHandle = rigManager.getRigHandleFromRigName(rigName);
        AnimationTreeHandle animationTreeHandle = animationTreeManager.getAnimationTreeHandleFromTreeName(treeName);

        if (!meshHandle.hasRig() || meshHandle.getRigHandle() != rigHandle)
            throwException("Race gender \"" + genderName + "\" wears mesh \"" + meshName
                    + "\", which is not skinned to its rig \"" + rigName + "\". Source: " + raceName);

        if (animationTreeHandle.getRigHandle() != rigHandle)
            throwException("Race gender \"" + genderName + "\" moves by animation tree \"" + treeName
                    + "\", which targets a different rig than its rig \"" + rigName + "\". Source: " + raceName);

        MaterialInstance material = materialName2Material.get(materialName);

        if (material == null) {
            material = materialManager.cloneMaterial(materialName);
            materialName2Material.put(materialName, material);
        }

        return new RaceGenderStruct(
                genderManager.getGenderIDFromGenderName(genderName),
                meshHandle,
                rigHandle,
                material,
                animationTreeHandle,
                parseOverlays(genderArpg, genderName, raceName));
    }

    // Overlays \\

    // Where each overlay the gender's model names lies on it: the "region" of the model's UV layout its images cover
    // (u0, v0, u1, v1) and the "styles" it offers with the one worn by "default" (SkinnedVariantUtility)
    private SkinnedOverlayStruct[] parseOverlays(ArpgObjectStruct genderArpg, String genderName, String raceName) {

        SkinnedOverlayStruct[] overlays = new SkinnedOverlayStruct[SkinnedOverlay.VALUES.length];

        if (!ArpgUtility.hasObject(genderArpg, "overlays"))
            return overlays;

        ArpgObjectStruct overlaysArpg = genderArpg.getAsObject("overlays");

        for (String key : overlaysArpg.keySet()) {

            SkinnedOverlay skinnedOverlay = ArpgUtility.toEnum(key, SkinnedOverlay.class);
            ArpgObjectStruct overlayArpg = overlaysArpg.getAsObject(key);

            overlays[skinnedOverlay.ordinal()] = new SkinnedOverlayStruct(
                    SkinnedVariantUtility.parse(overlayArpg, "styles", textureManager, genderName + " " + key,
                            raceName),
                    parseOverlayRegion(overlayArpg, genderName, key, raceName));
        }

        return overlays;
    }

    private float[] parseOverlayRegion(ArpgObjectStruct overlayArpg, String genderName, String key, String raceName) {

        ArpgArrayStruct regionArpg = ArpgUtility.validateArray(overlayArpg, "region", EngineSetting.COLOR_CHANNEL_COUNT);
        float[] region = new float[EngineSetting.COLOR_CHANNEL_COUNT];

        for (int i = 0; i < region.length; i++)
            region[i] = regionArpg.get(i).getAsFloat();

        if (region[0] < 0f || region[1] < 0f || region[2] > 1f || region[3] > 1f
                || region[2] <= region[0] || region[3] <= region[1])
            throwException("Race gender \"" + genderName + "\" gives overlay \"" + key
                    + "\" a region outside the UV layout or of no size. Source: " + raceName);

        return region;
    }

    // Equipment \\

    private void parseEquipmentAnchors(
            ArpgArrayStruct anchorsArpg,
            RigHandle rigHandle,
            ObjectArrayList<EquipmentAnchorStruct> equipmentAnchors,
            String raceName) {

        for (int i = 0; i < anchorsArpg.size(); i++) {

            ArpgObjectStruct anchorArpg = anchorsArpg.get(i).getAsObject();
            EquipmentSlot equipmentSlot = ArpgUtility.toEnum(
                    ArpgUtility.validateString(anchorArpg, "slot"), EquipmentSlot.class);
            String boneName = ArpgUtility.validateString(anchorArpg, "bone");

            if (!rigHandle.hasBone(boneName))
                throwException("Race equipment anchor for slot \"" + equipmentSlot
                        + "\" names bone \"" + boneName + "\", which its rig does not have. Source: " + raceName);

            equipmentAnchors.add(new EquipmentAnchorStruct(
                    equipmentSlot,
                    rigHandle.getBoneIndex(boneName),
                    parseAnchorVector(anchorArpg, "position", 0f),
                    parseAnchorVector(anchorArpg, "rotation", 0f),
                    parseAnchorVector(anchorArpg, "size", EngineSetting.DEFAULT_ENTITY_SIZE),
                    ArpgUtility.getBoolean(anchorArpg, "hold", false)));
        }
    }

    private Vector3 parseAnchorVector(ArpgObjectStruct anchorArpg, String key, float defaultValue) {

        if (!ArpgUtility.hasArray(anchorArpg, key))
            return new Vector3(defaultValue);

        return toVector3(ArpgUtility.validateArray(anchorArpg, key, 3));
    }

    private Vector3 toVector3(ArpgArrayStruct vectorArpg) {
        return new Vector3(
                vectorArpg.get(0).getAsFloat(),
                vectorArpg.get(1).getAsFloat(),
                vectorArpg.get(2).getAsFloat());
    }
}
