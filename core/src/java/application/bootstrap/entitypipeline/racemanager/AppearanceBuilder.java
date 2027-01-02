package application.bootstrap.entitypipeline.racemanager;

import java.util.Arrays;

import application.bootstrap.animationpipeline.animation.AnimationClipHandle;
import application.bootstrap.animationpipeline.animationmanager.AnimationManager;
import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.entitypipeline.appearance.AppearanceBoneTargetStruct;
import application.bootstrap.entitypipeline.appearance.AppearanceData;
import application.bootstrap.entitypipeline.appearance.AppearanceDriveStruct;
import application.bootstrap.entitypipeline.appearance.AppearanceExpressionStruct;
import application.bootstrap.entitypipeline.appearance.AppearanceGenderStruct;
import application.bootstrap.entitypipeline.appearance.AppearanceLayerStruct;
import application.bootstrap.entitypipeline.appearance.AppearanceOptionKind;
import application.bootstrap.entitypipeline.appearance.AppearanceOptionStruct;
import application.bootstrap.entitypipeline.appearance.AppearanceSectionStruct;
import application.bootstrap.entitypipeline.appearance.AppearanceShapeStruct;
import application.bootstrap.entitypipeline.appearance.AppearanceTabStruct;
import application.bootstrap.entitypipeline.appearance.AppearanceViewStruct;
import application.bootstrap.entitypipeline.bonecontrol.BoneControlDriveStruct;
import application.bootstrap.entitypipeline.bonecontrol.BoneControlHandle;
import application.bootstrap.entitypipeline.bonecontrol.BoneControlStruct;
import application.bootstrap.entitypipeline.bonecontrolmanager.BoneControlManager;
import application.bootstrap.entitypipeline.feature.FeatureHandle;
import application.bootstrap.entitypipeline.feature.FeatureSlot;
import application.bootstrap.entitypipeline.featuremanager.FeatureManager;
import application.bootstrap.entitypipeline.race.RaceGenderStruct;
import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.geometrypipeline.mesh.MeshHandle;
import application.bootstrap.geometrypipeline.rig.BoneSliderChannel;
import application.bootstrap.geometrypipeline.rig.RigBoneStruct;
import application.bootstrap.geometrypipeline.rig.RigHandle;
import application.bootstrap.geometrypipeline.skinnedbuffer.SkinnedInput;
import application.bootstrap.geometrypipeline.skinnedbuffer.SkinnedLayerBlend;
import application.bootstrap.geometrypipeline.skinnedbuffer.SkinnedLayerSource;
import application.bootstrap.geometrypipeline.skinnedbuffer.SkinnedLayerStruct;
import engine.graphics.color.Color;
import engine.root.BuilderPackage;
import engine.root.EngineSetting;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgElementStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class AppearanceBuilder extends BuilderPackage {

    /*
     * Parses a race's "appearance" block into an AppearanceData, resolved against the race's rig and the body mesh
     * each of its genders wears. "colors" names every color the race is painted in, each an object of its "default"
     * [r, g, b] and the "label" it is shown by, "palettes" the tones the creator offers for any of them, and "details"
     * every amount, each an object of its "default", its "min" and "max" and its "label"; every one is the race's own,
     * none known by name to the engine. "layers" lists the painted layers in the order they are laid on, up to
     * SKINNED_LAYER_MAX: each its "name", the "color" and "detail" (amount) it is painted in, its "source" (image, the
     * default, or spots), its "blend" (paint, the default, or tint), the "mask" channel of the body's mask texture
     * that limits it (none when left out), for spots their "cells", "density" and "strength", and whether it is
     * "adult", never shown or offered unless EntitySetting.APPEARANCE_ADULT_LAYERS_SHOWN is on, nor any color only
     * such layers read; each gender's "overlays" places the image layers. "shading" binds each shading model's inputs
     * (SkinnedInput) to one of the race's colors or amounts by name, an input left unbound reading neutral. The
     * sliders come from the character itself: a bone slider for each channel the rig's bones offer, a control for each
     * of the rig's controls (BoneControlManager) and a shape key for each morph of the bodies that no expression
     * plays; "sliders" gives any of them, by name, its "group", "min", "max", "default" and whether the "player" is
     * offered it, and lists them in the order a creator shows them. "expressions" names the clip each of the face's
     * expressions plays, made for the race's rig, its bones the face bones it moves and its morph curves the morphs it
     * weighs, the one named blink played by itself. The race's "genders" give each gender its starting "shapes", by
     * name, and "features", on the body it wears; a feature named "" wears nothing in its slot, so a gender can go
     * bald under a race whose default gives hair. Every body must carry every morph the sliders and expressions name.
     * Every default feature must sit in the slot it is declared under and fit the rig. A palette left out holds only
     * its color's default, and the build curve defaults to a flat 1.0. "player" flags each color, detail, layer and
     * feature the player is offered, every one offered unless it says otherwise, and "creator" lays out the game's
     * creator: its tabs, each with its sections, each listing options by "kind" and "name"; an offered option or
     * slider group the layout leaves out gains a section of its kind in the last tab, so nothing the player is offered
     * is lost, and a race without "creator" is shown a Body tab (race, gender, build, head shape) and a Look tab
     * holding the rest. Bootstrap-only, apart from an editor's preview builds.
     */

    // Internal
    private FeatureManager featureManager;
    private BoneControlManager boneControlManager;
    private AnimationManager animationManager;

    // Internal \\

    @Override
    protected void get() {

        this.featureManager = get(FeatureManager.class);
        this.boneControlManager = get(BoneControlManager.class);
        this.animationManager = get(AnimationManager.class);
    }

    // Build \\

    AppearanceData build(
            ArpgObjectStruct appearanceArpg,
            ArpgObjectStruct gendersArpg,
            RaceGenderStruct[] genders,
            String sourceName) {

        RigHandle rigHandle = genders[0].getRigHandle();
        String headBoneName = ArpgUtility.validateString(appearanceArpg, EntitySetting.APPEARANCE_KEY_HEAD_BONE);

        if (!rigHandle.hasBone(headBoneName))
            throwException("Appearance \"head_bone\" \"" + headBoneName
                    + "\" is not a bone of the character rig. Source: " + sourceName);

        ArpgObjectStruct colorsArpg = findBlock(appearanceArpg, EntitySetting.APPEARANCE_KEY_COLORS);
        ArpgObjectStruct detailsArpg = findBlock(appearanceArpg, EntitySetting.APPEARANCE_KEY_DETAILS);
        String[] colorNames = colorsArpg.keySet().toArray(new String[0]);
        String[] detailNames = detailsArpg.keySet().toArray(new String[0]);
        Color[] colors = parseColors(colorsArpg, colorNames);
        AppearanceLayerStruct[] layers = parseLayers(appearanceArpg, colorNames, detailNames, sourceName);
        ArpgObjectStruct buildArpg = ArpgUtility.hasObject(appearanceArpg, EntitySetting.APPEARANCE_KEY_BUILD)
                ? appearanceArpg.getAsObject(EntitySetting.APPEARANCE_KEY_BUILD)
                : new ArpgObjectStruct();

        MeshHandle[] bodyMeshes = parseBodies(genders);
        AppearanceExpressionStruct[] expressions = parseExpressions(appearanceArpg, rigHandle, bodyMeshes, sourceName);
        AppearanceShapeStruct[] shapes = parseShapes(appearanceArpg, rigHandle, bodyMeshes, expressions, sourceName);
        FeatureHandle[] defaultFeatures = parseFeatures(appearanceArpg, sourceName);
        String[][] members = resolveMembers(colorNames, detailNames, layers);
        boolean[][] offered = parseOffered(appearanceArpg, members, layers, detailNames, sourceName);
        AppearanceData appearanceData = new AppearanceData(
                rigHandle,
                rigHandle.getBoneIndex(headBoneName),
                bodyMeshes,
                colorNames,
                colors,
                parseLabels(colorsArpg, colorNames),
                parsePalettes(appearanceArpg, colorNames, colors, sourceName),
                detailNames,
                parseDetails(detailsArpg, detailNames, EntitySetting.APPEARANCE_KEY_DEFAULT, 0f),
                parseDetails(detailsArpg, detailNames, EntitySetting.APPEARANCE_KEY_MIN,
                        EntitySetting.APPEARANCE_DETAIL_MIN),
                parseDetails(detailsArpg, detailNames, EntitySetting.APPEARANCE_KEY_MAX,
                        EntitySetting.APPEARANCE_DETAIL_MAX),
                parseLabels(detailsArpg, detailNames),
                layers,
                parseShading(appearanceArpg, colorNames, detailNames, sourceName),
                shapes,
                resolveShapeMorphs(bodyMeshes, shapes, sourceName),
                expressions,
                defaultFeatures,
                parseGenders(gendersArpg, genders, bodyMeshes, shapes, defaultFeatures, sourceName),
                ArpgUtility.getFloat(buildArpg, EntitySetting.APPEARANCE_KEY_THIN, EntitySetting.DEFAULT_BUILD_FACTOR),
                ArpgUtility.getFloat(buildArpg, EntitySetting.APPEARANCE_KEY_HEAVY, EntitySetting.DEFAULT_BUILD_FACTOR),
                parseGirthInfluence(buildArpg, rigHandle, sourceName),
                parseCreator(appearanceArpg, rigHandle, shapes, members, offered, layers, detailNames, sourceName),
                offered);

        for (FeatureSlot featureSlot : FeatureSlot.VALUES) {

            FeatureHandle featureHandle = appearanceData.getDefaultFeature(featureSlot);

            if (featureHandle != null && !appearanceData.isCompatible(featureHandle))
                throwException("Default feature \"" + featureHandle.getFeatureName()
                        + "\" does not fit this character — its mesh must use the character's rig. Source: "
                        + sourceName);
        }

        return appearanceData;
    }

    // Colors \\

    private ArpgObjectStruct findBlock(ArpgObjectStruct appearanceArpg, String key) {
        return ArpgUtility.hasObject(appearanceArpg, key) ? appearanceArpg.getAsObject(key) : new ArpgObjectStruct();
    }

    private Color[] parseColors(ArpgObjectStruct colorsArpg, String[] colorNames) {

        Color[] colors = new Color[colorNames.length];

        for (int i = 0; i < colorNames.length; i++)
            colors[i] = toColor(ArpgUtility.validateArray(
                    ArpgUtility.validateObject(colorsArpg, colorNames[i]), EntitySetting.APPEARANCE_KEY_DEFAULT,
                    EngineSetting.COLOR_RGB_CHANNEL_COUNT));

        return colors;
    }

    private Color[][] parsePalettes(
            ArpgObjectStruct appearanceArpg,
            String[] colorNames,
            Color[] colors,
            String sourceName) {

        Color[][] palettes = new Color[colorNames.length][];
        ArpgObjectStruct palettesArpg = findBlock(appearanceArpg, EntitySetting.APPEARANCE_KEY_PALETTES);

        validateKeys(palettesArpg, colorNames, EntitySetting.APPEARANCE_KEY_PALETTES, sourceName);

        for (int i = 0; i < colorNames.length; i++)
            palettes[i] = parsePalette(palettesArpg, colorNames[i], colors[i], sourceName);

        return palettes;
    }

    private Color[] parsePalette(ArpgObjectStruct palettesArpg, String key, Color defaultColor, String sourceName) {

        if (!ArpgUtility.hasArray(palettesArpg, key))
            return new Color[] { new Color(defaultColor) };

        ArpgArrayStruct paletteArpg = palettesArpg.getAsArray(key);

        if (paletteArpg.size() == 0)
            throwException("Appearance palette \"" + key + "\" must list at least one color. Source: " + sourceName);

        Color[] palette = new Color[paletteArpg.size()];

        for (int i = 0; i < palette.length; i++) {

            ArpgArrayStruct color = paletteArpg.get(i).getAsArray();

            if (color.size() != EngineSetting.COLOR_RGB_CHANNEL_COUNT)
                throwException("Appearance palette \"" + key + "\" entry " + i + " must be [r, g, b]. Source: "
                        + sourceName);

            palette[i] = toColor(color);
        }

        return palette;
    }

    private Color toColor(ArpgArrayStruct color) {
        return new Color(
                color.get(EngineSetting.RGBA_RED_OFFSET).getAsFloat(),
                color.get(EngineSetting.RGBA_GREEN_OFFSET).getAsFloat(),
                color.get(EngineSetting.RGBA_BLUE_OFFSET).getAsFloat());
    }

    // Details \\

    private float[] parseDetails(ArpgObjectStruct detailsArpg, String[] detailNames, String key, float fallback) {

        float[] values = new float[detailNames.length];

        for (int i = 0; i < detailNames.length; i++)
            values[i] = ArpgUtility.getFloat(ArpgUtility.validateObject(detailsArpg, detailNames[i]), key, fallback);

        return values;
    }

    private String[] parseLabels(ArpgObjectStruct blockArpg, String[] names) {

        String[] labels = new String[names.length];

        for (int i = 0; i < names.length; i++)
            labels[i] = ArpgUtility.getString(ArpgUtility.validateObject(blockArpg, names[i]),
                    EntitySetting.APPEARANCE_KEY_LABEL, names[i]);

        return labels;
    }

    // Layers \\

    private AppearanceLayerStruct[] parseLayers(
            ArpgObjectStruct appearanceArpg,
            String[] colorNames,
            String[] detailNames,
            String sourceName) {

        if (!ArpgUtility.hasArray(appearanceArpg, EntitySetting.APPEARANCE_KEY_LAYERS))
            return new AppearanceLayerStruct[0];

        ArpgArrayStruct layersArpg = appearanceArpg.getAsArray(EntitySetting.APPEARANCE_KEY_LAYERS);

        if (layersArpg.size() > GeometrySetting.SKINNED_LAYER_MAX)
            throwException("Appearance lists " + layersArpg.size() + " layers, more than the "
                    + GeometrySetting.SKINNED_LAYER_MAX + " a character can be painted with. Source: " + sourceName);

        AppearanceLayerStruct[] layers = new AppearanceLayerStruct[layersArpg.size()];

        for (int i = 0; i < layers.length; i++) {

            layers[i] = parseLayer(layersArpg.get(i).getAsObject(), colorNames, detailNames, sourceName);

            for (int j = 0; j < i; j++)
                if (layers[j].getLayerName().equals(layers[i].getLayerName()))
                    throwException("Appearance names the layer \"" + layers[i].getLayerName() + "\" twice. Source: "
                            + sourceName);
        }

        return layers;
    }

    private AppearanceLayerStruct parseLayer(
            ArpgObjectStruct layerArpg,
            String[] colorNames,
            String[] detailNames,
            String sourceName) {

        String layerName = ArpgUtility.validateString(layerArpg, EntitySetting.APPEARANCE_KEY_NAME);
        int maskChannel = ArpgUtility.getInt(
                layerArpg, EntitySetting.APPEARANCE_KEY_LAYER_MASK, GeometrySetting.SKINNED_LAYER_MASK_NONE);

        if (maskChannel < GeometrySetting.SKINNED_LAYER_MASK_NONE || maskChannel >= EngineSetting.COLOR_CHANNEL_COUNT)
            throwException("Appearance layer \"" + layerName + "\" names mask channel " + maskChannel
                    + ", which a mask texture does not have. Source: " + sourceName);

        return new AppearanceLayerStruct(
                layerName,
                requireName(colorNames, ArpgUtility.validateString(layerArpg, EntitySetting.APPEARANCE_KEY_LAYER_COLOR),
                        EntitySetting.APPEARANCE_KEY_COLORS, layerName, sourceName),
                requireName(detailNames,
                        ArpgUtility.validateString(layerArpg, EntitySetting.APPEARANCE_KEY_LAYER_DETAIL),
                        EntitySetting.APPEARANCE_KEY_DETAILS, layerName, sourceName),
                new SkinnedLayerStruct(
                        ArpgUtility.getEnum(layerArpg, EntitySetting.APPEARANCE_KEY_LAYER_SOURCE,
                                SkinnedLayerSource.class, SkinnedLayerSource.IMAGE),
                        ArpgUtility.getEnum(layerArpg, EntitySetting.APPEARANCE_KEY_LAYER_BLEND,
                                SkinnedLayerBlend.class, SkinnedLayerBlend.PAINT),
                        maskChannel,
                        ArpgUtility.getFloat(layerArpg, EntitySetting.APPEARANCE_KEY_LAYER_CELLS, 0f),
                        ArpgUtility.getFloat(layerArpg, EntitySetting.APPEARANCE_KEY_LAYER_DENSITY, 0f),
                        ArpgUtility.getFloat(layerArpg, EntitySetting.APPEARANCE_KEY_LAYER_STRENGTH, 0f)),
                !EntitySetting.APPEARANCE_ADULT_LAYERS_SHOWN
                        && ArpgUtility.getBoolean(layerArpg, EntitySetting.APPEARANCE_KEY_LAYER_ADULT, false));
    }

    private int requireName(String[] names, String name, String blockName, String ownerName, String sourceName) {

        for (int i = 0; i < names.length; i++)
            if (names[i].equals(name))
                return i;

        throwException("Appearance \"" + ownerName + "\" names \"" + name + "\", which \"" + blockName
                + "\" does not declare. Source: " + sourceName);

        return EngineSetting.INDEX_NOT_FOUND;
    }

    // Shading \\

    private int[] parseShading(
            ArpgObjectStruct appearanceArpg,
            String[] colorNames,
            String[] detailNames,
            String sourceName) {

        int[] inputSources = new int[SkinnedInput.VALUES.length];
        ArpgObjectStruct shadingArpg = findBlock(appearanceArpg, EntitySetting.APPEARANCE_KEY_SHADING);

        Arrays.fill(inputSources, EngineSetting.INDEX_NOT_FOUND);

        for (String modelName : shadingArpg.keySet()) {

            ArpgObjectStruct modelArpg = ArpgUtility.validateObject(shadingArpg, modelName);

            for (String inputName : modelArpg.keySet()) {

                SkinnedInput skinnedInput = findInput(modelName, inputName, sourceName);
                String ownerName = modelName + EntitySetting.APPEARANCE_KEY_PATH_SEPARATOR + inputName;
                String name = ArpgUtility.validateString(modelArpg, inputName);

                if (name.isEmpty())
                    continue;

                inputSources[skinnedInput.ordinal()] = skinnedInput.isColor()
                        ? requireName(colorNames, name, EntitySetting.APPEARANCE_KEY_COLORS, ownerName, sourceName)
                        : requireName(detailNames, name, EntitySetting.APPEARANCE_KEY_DETAILS, ownerName, sourceName);
            }
        }

        return inputSources;
    }

    private SkinnedInput findInput(String modelName, String inputName, String sourceName) {

        for (SkinnedInput skinnedInput : SkinnedInput.VALUES)
            if (skinnedInput.getModelName().equals(modelName) && skinnedInput.getInputName().equals(inputName))
                return skinnedInput;

        throwException("Appearance \"shading\" binds \"" + modelName + EntitySetting.APPEARANCE_KEY_PATH_SEPARATOR
                + inputName + "\", which no shading model reads. Source: " + sourceName);

        return null;
    }

    // Bodies \\

    private MeshHandle[] parseBodies(RaceGenderStruct[] genders) {

        ObjectArrayList<MeshHandle> bodies = new ObjectArrayList<>();

        for (int i = 0; i < genders.length; i++)
            if (!bodies.contains(genders[i].getMeshHandle()))
                bodies.add(genders[i].getMeshHandle());

        return bodies.toArray(new MeshHandle[0]);
    }

    // Shapes \\

    private AppearanceShapeStruct[] parseShapes(
            ArpgObjectStruct appearanceArpg,
            RigHandle rigHandle,
            MeshHandle[] bodyMeshes,
            AppearanceExpressionStruct[] expressions,
            String sourceName) {

        ArpgObjectStruct slidersArpg = ArpgUtility.hasObject(appearanceArpg, EntitySetting.APPEARANCE_KEY_SLIDERS)
                ? appearanceArpg.getAsObject(EntitySetting.APPEARANCE_KEY_SLIDERS)
                : new ArpgObjectStruct();
        ObjectArrayList<String> names = new ObjectArrayList<>();
        ObjectArrayList<AppearanceBoneTargetStruct[]> targets = new ObjectArrayList<>();
        ObjectArrayList<BoneControlStruct> controls = new ObjectArrayList<>();
        ObjectArrayList<String> morphs = new ObjectArrayList<>();

        collectBoneSliders(rigHandle, names, targets, controls, morphs);
        collectControls(rigHandle, names, targets, controls, morphs);
        collectShapeKeys(expressions, bodyMeshes, names, targets, controls, morphs);

        for (String key : slidersArpg.keySet())
            if (!names.contains(key))
                throwException("Appearance \"sliders\" names \"" + key + "\", which is no bone slider, control or "
                        + "shape key of this character. Source: " + sourceName);

        int[] order = resolveOrder(slidersArpg, names);
        AppearanceShapeStruct[] shapes = new AppearanceShapeStruct[order.length];

        for (int i = 0; i < order.length; i++)
            shapes[i] = buildShape(
                    slidersArpg,
                    names.get(order[i]),
                    targets.get(order[i]),
                    controls.get(order[i]),
                    morphs.get(order[i]),
                    sourceName);

        return resolveDrives(shapes, controls, order, sourceName);
    }

    private void collectBoneSliders(
            RigHandle rigHandle,
            ObjectArrayList<String> names,
            ObjectArrayList<AppearanceBoneTargetStruct[]> targets,
            ObjectArrayList<BoneControlStruct> controls,
            ObjectArrayList<String> morphs) {
        for (int b = 0; b < rigHandle.getBoneCount(); b++) {

            RigBoneStruct rigBoneStruct = rigHandle.getBone(b);
            String boneName = rigBoneStruct.getName();
            int twin = findTwin(rigHandle, boneName);
            boolean right = boneName.endsWith(EntitySetting.BONE_SIDE_SUFFIX_RIGHT);

            for (BoneSliderChannel channel : BoneSliderChannel.VALUES) {

                if (!rigBoneStruct.offersSlider(channel))
                    continue;

                boolean paired = twin != EngineSetting.INDEX_NOT_FOUND && rigHandle.getBone(twin).offersSlider(channel);

                if (paired && right)
                    continue;

                String baseName = paired ? boneName.substring(0, boneName.length()
                        - EntitySetting.BONE_SIDE_SUFFIX_LEFT.length()) : boneName;
                AppearanceBoneTargetStruct[] boneTargets = paired
                        ? new AppearanceBoneTargetStruct[] {
                                toChannelTarget(b, channel, 1f),
                                toChannelTarget(twin, channel, channel.getMirrorSign()) }
                        : new AppearanceBoneTargetStruct[] { toChannelTarget(b, channel, 1f) };

                addCandidate(names, targets, controls, morphs,
                        baseName + EntitySetting.BONE_SLIDER_NAME_SEPARATOR + ArpgUtility.toEnumName(channel),
                        boneTargets, null, null);
            }
        }
    }

    private int findTwin(RigHandle rigHandle, String boneName) {

        String left = EntitySetting.BONE_SIDE_SUFFIX_LEFT;
        String right = EntitySetting.BONE_SIDE_SUFFIX_RIGHT;
        String twinName = boneName.endsWith(left)
                ? boneName.substring(0, boneName.length() - left.length()) + right
                : boneName.endsWith(right) ? boneName.substring(0, boneName.length() - right.length()) + left : null;

        return twinName != null && rigHandle.hasBone(twinName)
                ? rigHandle.getBoneIndex(twinName)
                : EngineSetting.INDEX_NOT_FOUND;
    }

    private AppearanceBoneTargetStruct toChannelTarget(int boneIndex, BoneSliderChannel channel, float sign) {

        int axis = channel.getAxis();
        Vector3 unit = new Vector3(
                axis == EngineSetting.AXIS_X ? sign : 0f,
                axis == EngineSetting.AXIS_Y ? sign : 0f,
                axis == EngineSetting.AXIS_Z ? sign : 0f);
        int kind = channel.getKind();

        return new AppearanceBoneTargetStruct(
                boneIndex,
                kind == GeometrySetting.BONE_SLIDER_KIND_MOVE ? unit : new Vector3(),
                kind == GeometrySetting.BONE_SLIDER_KIND_TURN ? unit : new Vector3(),
                kind == GeometrySetting.BONE_SLIDER_KIND_SIZE ? unit : new Vector3());
    }

    private void collectControls(
            RigHandle rigHandle,
            ObjectArrayList<String> names,
            ObjectArrayList<AppearanceBoneTargetStruct[]> targets,
            ObjectArrayList<BoneControlStruct> controls,
            ObjectArrayList<String> morphs) {

        BoneControlHandle boneControlHandle = boneControlManager.getBoneControlHandle(rigHandle.getRigName());

        if (boneControlHandle == null)
            return;

        for (int c = 0; c < boneControlHandle.getControlCount(); c++)
            addCandidate(names, targets, controls, morphs, boneControlHandle.getControl(c).getControlName(),
                    new AppearanceBoneTargetStruct[0], boneControlHandle.getControl(c), null);
    }

    private void collectShapeKeys(
            AppearanceExpressionStruct[] expressions,
            MeshHandle[] bodyMeshes,
            ObjectArrayList<String> names,
            ObjectArrayList<AppearanceBoneTargetStruct[]> targets,
            ObjectArrayList<BoneControlStruct> controls,
            ObjectArrayList<String> morphs) {

        MeshHandle meshHandle = bodyMeshes[0];

        for (int m = 0; m < meshHandle.getMorphCount(); m++) {

            String morphName = meshHandle.getMorphName(m);

            if (!playsExpression(expressions, morphName))
                addCandidate(names, targets, controls, morphs, morphName, new AppearanceBoneTargetStruct[0], null,
                        morphName);
        }
    }

    private boolean playsExpression(AppearanceExpressionStruct[] expressions, String morphName) {

        for (int i = 0; i < expressions.length; i++)
            if (expressions[i].playsMorph(morphName))
                return true;

        return false;
    }

    private void addCandidate(
            ObjectArrayList<String> names,
            ObjectArrayList<AppearanceBoneTargetStruct[]> targets,
            ObjectArrayList<BoneControlStruct> controls,
            ObjectArrayList<String> morphs,
            String name,
            AppearanceBoneTargetStruct[] boneTargets,
            BoneControlStruct boneControlStruct,
            String morphName) {

        if (names.contains(name))
            throwException("Appearance slider \"" + name + "\" is offered twice: a control or shape key shares its "
                    + "name with another slider");

        names.add(name);
        targets.add(boneTargets);
        controls.add(boneControlStruct);
        morphs.add(morphName);
    }

    private int[] resolveOrder(ArpgObjectStruct slidersArpg, ObjectArrayList<String> names) {

        int[] order = new int[names.size()];
        boolean[] placed = new boolean[names.size()];
        int count = 0;

        for (String key : slidersArpg.keySet()) {

            int index = names.indexOf(key);

            order[count++] = index;
            placed[index] = true;
        }

        for (int i = 0; i < names.size(); i++)
            if (!placed[i])
                order[count++] = i;

        return order;
    }

    private AppearanceShapeStruct buildShape(
            ArpgObjectStruct slidersArpg,
            String name,
            AppearanceBoneTargetStruct[] boneTargets,
            BoneControlStruct boneControlStruct,
            String morphName,
            String sourceName) {

        ArpgObjectStruct sliderArpg = ArpgUtility.hasObject(slidersArpg, name)
                ? slidersArpg.getAsObject(name)
                : new ArpgObjectStruct();
        float range = boneTargets.length > 0 ? resolveChannelRange(name) : 0f;
        float min = ArpgUtility.getFloat(sliderArpg, EntitySetting.APPEARANCE_KEY_MIN,
                boneTargets.length > 0 ? -range : EntitySetting.APPEARANCE_SHAPE_MIN);
        float max = ArpgUtility.getFloat(sliderArpg, EntitySetting.APPEARANCE_KEY_MAX,
                boneTargets.length > 0 ? range : EntitySetting.APPEARANCE_SHAPE_MAX);
        float defaultValue = ArpgUtility.getFloat(sliderArpg, EntitySetting.APPEARANCE_KEY_DEFAULT,
                EntitySetting.APPEARANCE_SHAPE_DEFAULT);
        String defaultGroup = boneControlStruct != null ? boneControlStruct.getGroupName()
                : EntitySetting.APPEARANCE_SHAPE_GROUP_DEFAULT;

        if (max <= min || defaultValue < min || defaultValue > max)
            throwException("Appearance slider \"" + name + "\" must have min below max and its default between them. "
                    + "Source: " + sourceName);

        return new AppearanceShapeStruct(
                name,
                ArpgUtility.getString(sliderArpg, EntitySetting.APPEARANCE_KEY_GROUP, defaultGroup),
                morphName,
                boneTargets,
                new AppearanceDriveStruct[0],
                min,
                max,
                defaultValue,
                ArpgUtility.getBoolean(sliderArpg, EntitySetting.APPEARANCE_KEY_PLAYER, true));
    }

    private float resolveChannelRange(String name) {

        String channelName = name.substring(name.lastIndexOf(EntitySetting.BONE_SLIDER_NAME_SEPARATOR)
                + EntitySetting.BONE_SLIDER_NAME_SEPARATOR.length());

        return ArpgUtility.toEnum(channelName, BoneSliderChannel.class).getDefaultRange();
    }

    private AppearanceShapeStruct[] resolveDrives(
            AppearanceShapeStruct[] shapes,
            ObjectArrayList<BoneControlStruct> controls,
            int[] order,
            String sourceName) {

        for (int i = 0; i < shapes.length; i++) {

            BoneControlStruct boneControlStruct = controls.get(order[i]);

            if (boneControlStruct == null)
                continue;

            AppearanceDriveStruct[] drives = new AppearanceDriveStruct[boneControlStruct.getDriveCount()];

            for (int d = 0; d < drives.length; d++) {

                BoneControlDriveStruct boneControlDriveStruct = boneControlStruct.getDrive(d);
                int sliderIndex = findShapeIndex(shapes, boneControlDriveStruct.getSliderName());

                if (sliderIndex == EngineSetting.INDEX_NOT_FOUND || !shapes[sliderIndex].hasBoneTargets())
                    throwException("Control \"" + boneControlStruct.getControlName() + "\" drives \""
                            + boneControlDriveStruct.getSliderName()
                            + "\", which is no bone slider of this character's rig. Source: " + sourceName);

                drives[d] = new AppearanceDriveStruct(sliderIndex, boneControlDriveStruct.isIncrease(),
                        boneControlDriveStruct.getKeys());
            }

            AppearanceShapeStruct appearanceShapeStruct = shapes[i];

            shapes[i] = new AppearanceShapeStruct(
                    appearanceShapeStruct.getShapeName(),
                    appearanceShapeStruct.getGroupName(),
                    appearanceShapeStruct.getMorphName(),
                    new AppearanceBoneTargetStruct[0],
                    drives,
                    appearanceShapeStruct.getMin(),
                    appearanceShapeStruct.getMax(),
                    appearanceShapeStruct.getDefaultValue(),
                    appearanceShapeStruct.isShownToPlayer());
        }

        return shapes;
    }

    private int[][] resolveShapeMorphs(MeshHandle[] bodyMeshes, AppearanceShapeStruct[] shapes, String sourceName) {

        int[][] shapeMorphs = new int[bodyMeshes.length][shapes.length];

        for (int b = 0; b < bodyMeshes.length; b++)
            for (int i = 0; i < shapes.length; i++)
                shapeMorphs[b][i] = shapes[i].hasMorph()
                        ? resolveMorph(bodyMeshes[b], shapes[i].getMorphName(), sourceName)
                        : EngineSetting.INDEX_NOT_FOUND;

        return shapeMorphs;
    }

    // Expressions \\

    private AppearanceExpressionStruct[] parseExpressions(
            ArpgObjectStruct appearanceArpg,
            RigHandle rigHandle,
            MeshHandle[] bodyMeshes,
            String sourceName) {

        String key = EntitySetting.APPEARANCE_FIELD_EXPRESSIONS;
        ArpgObjectStruct expressionsArpg = ArpgUtility.hasObject(appearanceArpg, key)
                ? appearanceArpg.getAsObject(key)
                : new ArpgObjectStruct();
        AppearanceExpressionStruct[] expressions = new AppearanceExpressionStruct[expressionsArpg.size()];
        int index = 0;

        for (String expressionName : expressionsArpg.keySet()) {

            String clipName = ArpgUtility.validateString(expressionsArpg, expressionName);
            AnimationClipHandle animationClipHandle = animationManager.getClipHandleFromClipName(clipName);

            if (animationClipHandle.getRigHandle() != rigHandle)
                throwException("Appearance expression \"" + expressionName + "\" plays clip \"" + clipName
                        + "\", which is made for another rig than the race's. Source: " + sourceName);

            int[][] trackMorphs = new int[bodyMeshes.length][animationClipHandle.getMorphTrackCount()];

            for (int b = 0; b < bodyMeshes.length; b++)
                for (int t = 0; t < animationClipHandle.getMorphTrackCount(); t++)
                    trackMorphs[b][t] = resolveMorph(bodyMeshes[b], animationClipHandle.getMorphTrack(t).getMorphName(),
                            sourceName);

            expressions[index++] = new AppearanceExpressionStruct(expressionName, animationClipHandle, trackMorphs);
        }

        return expressions;
    }

    private int resolveMorph(MeshHandle meshHandle, String morphName, String sourceName) {

        int morphIndex = meshHandle.getMorphIndex(morphName);

        if (morphIndex == EngineSetting.INDEX_NOT_FOUND)
            throwException("Appearance names morph \"" + morphName + "\" but the body mesh \""
                    + meshHandle.getMeshName() + "\" has no morph of that name — every body must carry every morph "
                    + "the sliders and expressions name. Source: " + sourceName);

        return morphIndex;
    }

    // Genders \\

    private Int2ObjectOpenHashMap<AppearanceGenderStruct> parseGenders(
            ArpgObjectStruct gendersArpg,
            RaceGenderStruct[] genders,
            MeshHandle[] bodyMeshes,
            AppearanceShapeStruct[] shapes,
            FeatureHandle[] defaultFeatures,
            String sourceName) {

        Int2ObjectOpenHashMap<AppearanceGenderStruct> genderID2Preset = new Int2ObjectOpenHashMap<>();
        int index = 0;

        for (String genderName : gendersArpg.keySet()) {

            ArpgObjectStruct presetArpg = gendersArpg.getAsObject(genderName);
            RaceGenderStruct raceGenderStruct = genders[index++];
            float[] shapeValues = new float[shapes.length];
            ArpgObjectStruct shapesArpg = ArpgUtility.hasObject(presetArpg, EntitySetting.APPEARANCE_KEY_SHAPES)
                    ? presetArpg.getAsObject(EntitySetting.APPEARANCE_KEY_SHAPES)
                    : new ArpgObjectStruct();

            for (int i = 0; i < shapes.length; i++)
                shapeValues[i] = ArpgUtility.getFloat(shapesArpg, shapes[i].getShapeName(), Float.NaN);

            for (String shapeName : shapesArpg.keySet())
                if (!hasShape(shapes, shapeName))
                    throwException("Race gender \"" + genderName + "\" sets \"" + shapeName
                            + "\", which is not a shape slider. Source: " + sourceName);

            float[] shapeMins = new float[shapes.length];
            float[] shapeMaxes = new float[shapes.length];

            FeatureHandle[] features = parseFeatures(presetArpg, sourceName);
            boolean[] namedFeatures = parseNamedFeatures(presetArpg);

            parseRanges(presetArpg, genderName, shapes, shapeMins, shapeMaxes, sourceName);
            genderID2Preset.put(
                    raceGenderStruct.getGenderID(),
                    new AppearanceGenderStruct(
                            resolveBodyIndex(raceGenderStruct.getMeshHandle(), bodyMeshes),
                            shapeValues,
                            shapeMins,
                            shapeMaxes,
                            features,
                            namedFeatures,
                            parseFeatureVariants(
                                    presetArpg, features, namedFeatures, defaultFeatures, genderName, sourceName)));
        }

        return genderID2Preset;
    }

    private void parseRanges(
            ArpgObjectStruct presetArpg,
            String genderName,
            AppearanceShapeStruct[] shapes,
            float[] shapeMins,
            float[] shapeMaxes,
            String sourceName) {

        Arrays.fill(shapeMins, Float.NaN);
        Arrays.fill(shapeMaxes, Float.NaN);

        if (!ArpgUtility.hasObject(presetArpg, EntitySetting.APPEARANCE_KEY_RANGES))
            return;

        ArpgObjectStruct rangesArpg = presetArpg.getAsObject(EntitySetting.APPEARANCE_KEY_RANGES);

        for (String shapeName : rangesArpg.keySet()) {

            int shapeIndex = findShapeIndex(shapes, shapeName);
            ArpgObjectStruct rangeArpg = rangesArpg.getAsObject(shapeName);

            if (shapeIndex == EngineSetting.INDEX_NOT_FOUND)
                throwException("Race gender \"" + genderName + "\" ranges \"" + shapeName
                        + "\", which is not a shape slider. Source: " + sourceName);

            AppearanceShapeStruct appearanceShapeStruct = shapes[shapeIndex];
            float min = ArpgUtility.validateFloat(rangeArpg, EntitySetting.APPEARANCE_KEY_MIN);
            float max = ArpgUtility.validateFloat(rangeArpg, EntitySetting.APPEARANCE_KEY_MAX);

            if (min >= max || min < appearanceShapeStruct.getMin() || max > appearanceShapeStruct.getMax())
                throwException("Race gender \"" + genderName + "\" ranges \"" + shapeName + "\" from " + min + " to "
                        + max + ", which must rise within the slider's own " + appearanceShapeStruct.getMin() + " to "
                        + appearanceShapeStruct.getMax() + ". Source: " + sourceName);

            shapeMins[shapeIndex] = min;
            shapeMaxes[shapeIndex] = max;
        }
    }

    private int findShapeIndex(AppearanceShapeStruct[] shapes, String shapeName) {

        for (int i = 0; i < shapes.length; i++)
            if (shapes[i].getShapeName().equals(shapeName))
                return i;

        return EngineSetting.INDEX_NOT_FOUND;
    }

    private int resolveBodyIndex(MeshHandle meshHandle, MeshHandle[] bodyMeshes) {

        for (int i = 0; i < bodyMeshes.length; i++)
            if (bodyMeshes[i] == meshHandle)
                return i;

        return 0;
    }

    private boolean hasShape(AppearanceShapeStruct[] shapes, String shapeName) {

        for (AppearanceShapeStruct shape : shapes)
            if (shape.getShapeName().equals(shapeName))
                return true;

        return false;
    }

    // Features \\

    private FeatureHandle[] parseFeatures(ArpgObjectStruct arpg, String sourceName) {

        FeatureHandle[] features = new FeatureHandle[FeatureSlot.VALUES.length];

        if (!ArpgUtility.hasObject(arpg, EntitySetting.APPEARANCE_KEY_FEATURES))
            return features;

        ArpgObjectStruct featuresArpg = arpg.getAsObject(EntitySetting.APPEARANCE_KEY_FEATURES);

        validateKeys(featuresArpg, FeatureSlot.class, EntitySetting.APPEARANCE_KEY_FEATURES, sourceName);

        for (FeatureSlot featureSlot : FeatureSlot.VALUES) {

            String key = ArpgUtility.toEnumName(featureSlot);

            if (!ArpgUtility.hasString(featuresArpg, key))
                continue;

            String featureName = featuresArpg.get(key).getAsString();

            if (featureName.equals(EntitySetting.APPEARANCE_FEATURE_NONE))
                continue;

            FeatureHandle featureHandle = featureManager.getFeatureHandleFromFeatureName(featureName);

            if (featureHandle.getFeatureSlot() != featureSlot)
                throwException("Feature \"" + featureHandle.getFeatureName() + "\" is a "
                        + featureHandle.getFeatureSlot() + " feature but is declared under \"" + key
                        + "\". Source: " + sourceName);

            features[featureSlot.ordinal()] = featureHandle;
        }

        return features;
    }

    private int[] parseFeatureVariants(
            ArpgObjectStruct presetArpg,
            FeatureHandle[] features,
            boolean[] namedFeatures,
            FeatureHandle[] defaultFeatures,
            String genderName,
            String sourceName) {

        int[] featureVariants = new int[FeatureSlot.VALUES.length];

        Arrays.fill(featureVariants, EngineSetting.INDEX_NOT_FOUND);

        if (!ArpgUtility.hasObject(presetArpg, EntitySetting.APPEARANCE_KEY_FEATURE_VARIANTS))
            return featureVariants;

        ArpgObjectStruct variantsArpg = presetArpg.getAsObject(EntitySetting.APPEARANCE_KEY_FEATURE_VARIANTS);

        validateKeys(variantsArpg, FeatureSlot.class, EntitySetting.APPEARANCE_KEY_FEATURE_VARIANTS, sourceName);

        for (FeatureSlot featureSlot : FeatureSlot.VALUES) {

            String key = ArpgUtility.toEnumName(featureSlot);

            if (!ArpgUtility.hasString(variantsArpg, key))
                continue;

            int slotIndex = featureSlot.ordinal();
            FeatureHandle featureHandle = namedFeatures[slotIndex] ? features[slotIndex] : defaultFeatures[slotIndex];
            String variantName = variantsArpg.get(key).getAsString();
            int variantIndex = featureHandle != null && featureHandle.hasVariants()
                    ? featureHandle.getVariants().find(variantName)
                    : EngineSetting.INDEX_NOT_FOUND;

            if (variantIndex == EngineSetting.INDEX_NOT_FOUND)
                throwException("Race gender \"" + genderName + "\" starts its " + key + " in variant \""
                        + variantName + "\", which the " + key + " it wears does not offer. Source: " + sourceName);

            featureVariants[slotIndex] = variantIndex;
        }

        return featureVariants;
    }

    private boolean[] parseNamedFeatures(ArpgObjectStruct arpg) {

        boolean[] namedFeatures = new boolean[FeatureSlot.VALUES.length];

        if (!ArpgUtility.hasObject(arpg, EntitySetting.APPEARANCE_KEY_FEATURES))
            return namedFeatures;

        ArpgObjectStruct featuresArpg = arpg.getAsObject(EntitySetting.APPEARANCE_KEY_FEATURES);

        for (FeatureSlot featureSlot : FeatureSlot.VALUES)
            namedFeatures[featureSlot.ordinal()] = ArpgUtility.hasString(
                    featuresArpg,
                    ArpgUtility.toEnumName(featureSlot));

        return namedFeatures;
    }

    // Keys \\

    // Creator \\

    private String[][] resolveMembers(String[] colorNames, String[] detailNames, AppearanceLayerStruct[] layers) {

        String[][] members = new String[AppearanceOptionKind.VALUES.length][];
        String[] layerNames = new String[layers.length];
        String[] featureNames = new String[FeatureSlot.VALUES.length];

        for (int i = 0; i < layers.length; i++)
            layerNames[i] = layers[i].getLayerName();

        for (int i = 0; i < featureNames.length; i++)
            featureNames[i] = ArpgUtility.toEnumName(FeatureSlot.VALUES[i]);

        members[AppearanceOptionKind.COLOR.ordinal()] = colorNames;
        members[AppearanceOptionKind.DETAIL.ordinal()] = detailNames;
        members[AppearanceOptionKind.OVERLAY.ordinal()] = layerNames;
        members[AppearanceOptionKind.FEATURE.ordinal()] = featureNames;

        return members;
    }

    private boolean[][] parseOffered(
            ArpgObjectStruct appearanceArpg,
            String[][] members,
            AppearanceLayerStruct[] layers,
            String[] detailNames,
            String sourceName) {

        boolean[][] offered = new boolean[AppearanceOptionKind.VALUES.length][];
        ArpgObjectStruct playerArpg = findBlock(appearanceArpg, EntitySetting.APPEARANCE_KEY_PLAYER);

        for (String key : playerArpg.keySet())
            if (findFlaggedKind(key) == null)
                throwException("Appearance \"player\" declares unknown block \"" + key + "\". Source: " + sourceName);

        for (AppearanceOptionKind kind : AppearanceOptionKind.VALUES) {

            if (!kind.isFlagged())
                continue;

            String[] kindMembers = members[kind.ordinal()];
            ArpgObjectStruct blockArpg = findBlock(playerArpg, kind.getFlagBlock());

            validateKeys(
                    blockArpg,
                    kindMembers,
                    EntitySetting.APPEARANCE_KEY_PLAYER + EntitySetting.APPEARANCE_KEY_PATH_SEPARATOR
                    + kind.getFlagBlock(),
                    sourceName);

            if (kind == AppearanceOptionKind.DETAIL)
                validateFreeDetails(blockArpg, layers, detailNames, sourceName);

            offered[kind.ordinal()] = new boolean[kindMembers.length];

            for (int i = 0; i < kindMembers.length; i++)
                offered[kind.ordinal()][i] = ArpgUtility.getBoolean(blockArpg, kindMembers[i], true);
        }

        hideAdultMembers(offered, layers);

        return offered;
    }

    private void hideAdultMembers(boolean[][] offered, AppearanceLayerStruct[] layers) {

        boolean[] offeredColors = offered[AppearanceOptionKind.COLOR.ordinal()];
        boolean[] offeredLayers = offered[AppearanceOptionKind.OVERLAY.ordinal()];

        for (int i = 0; i < layers.length; i++) {

            if (!layers[i].isHidden())
                continue;

            offeredLayers[i] = false;

            if (!paintsShownLayer(layers, layers[i].getColorIndex()))
                offeredColors[layers[i].getColorIndex()] = false;
        }
    }

    private boolean paintsShownLayer(AppearanceLayerStruct[] layers, int colorIndex) {

        for (int i = 0; i < layers.length; i++)
            if (!layers[i].isHidden() && layers[i].getColorIndex() == colorIndex)
                return true;

        return false;
    }

    private void validateFreeDetails(
            ArpgObjectStruct detailsArpg,
            AppearanceLayerStruct[] layers,
            String[] detailNames,
            String sourceName) {
        for (int i = 0; i < detailNames.length; i++)
            if (detailsArpg.has(detailNames[i]) && isLayerAmount(layers, i))
                throwException("Appearance \"player.details\" flags \"" + detailNames[i]
                        + "\", the amount of a layer, which is offered with its layer under \"player.overlays\". "
                        + "Source: " + sourceName);
    }

    private boolean isLayerAmount(AppearanceLayerStruct[] layers, int detailIndex) {

        for (int i = 0; i < layers.length; i++)
            if (layers[i].getDetailIndex() == detailIndex)
                return true;

        return false;
    }

    private AppearanceOptionKind findFlaggedKind(String flagBlock) {

        for (AppearanceOptionKind kind : AppearanceOptionKind.VALUES)
            if (kind.isFlagged() && kind.getFlagBlock().equals(flagBlock))
                return kind;

        return null;
    }

    private AppearanceTabStruct[] parseCreator(
            ArpgObjectStruct appearanceArpg,
            RigHandle rigHandle,
            AppearanceShapeStruct[] shapes,
            String[][] members,
            boolean[][] offered,
            AppearanceLayerStruct[] layers,
            String[] detailNames,
            String sourceName) {

        ObjectArrayList<AppearanceTabStruct> tabs = new ObjectArrayList<>();

        if (ArpgUtility.hasArray(appearanceArpg, EntitySetting.APPEARANCE_KEY_CREATOR))
            for (ArpgElementStruct tabElement : appearanceArpg.getAsArray(EntitySetting.APPEARANCE_KEY_CREATOR))
                tabs.add(parseTab(tabElement.getAsObject(), rigHandle, shapes, members, sourceName));
        else
            addDefaultTabs(tabs);

        if (tabs.isEmpty())
            throwException("Appearance \"creator\" must list at least one tab. Source: " + sourceName);

        ObjectArrayList<AppearanceSectionStruct> leftovers = new ObjectArrayList<>();

        collectLeftoverGroups(tabs, shapes, leftovers);
        collectLeftoverMembers(tabs, members, offered, layers, leftovers);

        if (leftovers.isEmpty())
            return tabs.toArray(new AppearanceTabStruct[0]);

        AppearanceTabStruct appearanceTabStruct = tabs.get(tabs.size() - 1);
        AppearanceSectionStruct[] sections = new AppearanceSectionStruct[appearanceTabStruct.getSectionCount()
                + leftovers.size()];

        for (int i = 0; i < appearanceTabStruct.getSectionCount(); i++)
            sections[i] = appearanceTabStruct.getSection(i);

        for (int i = 0; i < leftovers.size(); i++)
            sections[appearanceTabStruct.getSectionCount() + i] = leftovers.get(i);

        tabs.set(tabs.size() - 1, new AppearanceTabStruct(
                appearanceTabStruct.getTabName(), appearanceTabStruct.getView(), sections));

        return tabs.toArray(new AppearanceTabStruct[0]);
    }

    private AppearanceTabStruct parseTab(
            ArpgObjectStruct tabArpg,
            RigHandle rigHandle,
            AppearanceShapeStruct[] shapes,
            String[][] members,
            String sourceName) {

        String tabName = ArpgUtility.validateString(tabArpg, EntitySetting.APPEARANCE_KEY_NAME);
        ArpgArrayStruct sectionsArpg = ArpgUtility.validateArray(tabArpg, EntitySetting.APPEARANCE_KEY_SECTIONS);
        AppearanceSectionStruct[] sections = new AppearanceSectionStruct[sectionsArpg.size()];

        for (int i = 0; i < sections.length; i++)
            sections[i] = parseSection(
                    sectionsArpg.get(i).getAsObject(), rigHandle, shapes, members, tabName, sourceName);

        return new AppearanceTabStruct(tabName, parseView(tabArpg, rigHandle, tabName, sourceName), sections);
    }

    private AppearanceViewStruct parseView(
            ArpgObjectStruct viewArpg,
            RigHandle rigHandle,
            String viewPath,
            String sourceName) {

        boolean focused = ArpgUtility.hasArray(viewArpg, EntitySetting.APPEARANCE_KEY_FOCUS);
        boolean turned = ArpgUtility.hasNumber(viewArpg, EntitySetting.APPEARANCE_KEY_SIDE);

        if (!focused && !turned)
            return null;

        int[] bones = new int[focused ? viewArpg.getAsArray(EntitySetting.APPEARANCE_KEY_FOCUS).size() : 0];

        for (int i = 0; i < bones.length; i++) {

            String boneName = viewArpg.getAsArray(EntitySetting.APPEARANCE_KEY_FOCUS).get(i).getAsString();

            if (!rigHandle.hasBone(boneName))
                throwException("Creator \"" + viewPath + "\" focuses on bone \"" + boneName
                        + "\", which the rig does not have. Source: " + sourceName);

            bones[i] = rigHandle.getBoneIndex(boneName);
        }

        return new AppearanceViewStruct(
                bones, turned, ArpgUtility.getFloat(viewArpg, EntitySetting.APPEARANCE_KEY_SIDE, 0f));
    }

    private AppearanceSectionStruct parseSection(
            ArpgObjectStruct sectionArpg,
            RigHandle rigHandle,
            AppearanceShapeStruct[] shapes,
            String[][] members,
            String tabName,
            String sourceName) {

        String sectionName = ArpgUtility.validateString(sectionArpg, EntitySetting.APPEARANCE_KEY_NAME);
        ArpgArrayStruct optionsArpg = ArpgUtility.validateArray(sectionArpg, EntitySetting.APPEARANCE_KEY_OPTIONS);
        AppearanceOptionStruct[] options = new AppearanceOptionStruct[optionsArpg.size()];
        String sectionPath = tabName + " / " + sectionName;

        for (int i = 0; i < options.length; i++)
            options[i] = parseOption(optionsArpg.get(i).getAsObject(), shapes, members, sectionPath, sourceName);

        return new AppearanceSectionStruct(
                sectionName, parseView(sectionArpg, rigHandle, sectionPath, sourceName), options);
    }

    private AppearanceOptionStruct parseOption(
            ArpgObjectStruct optionArpg,
            AppearanceShapeStruct[] shapes,
            String[][] members,
            String sectionPath,
            String sourceName) {

        AppearanceOptionKind kind = ArpgUtility.toEnum(
                ArpgUtility.validateString(optionArpg, EntitySetting.APPEARANCE_KEY_KIND), AppearanceOptionKind.class);
        String name = ArpgUtility.getString(optionArpg, EntitySetting.APPEARANCE_KEY_NAME, "");

        if (kind.isFlagged())
            return new AppearanceOptionStruct(
                    kind, findMember(kind, members[kind.ordinal()], name, sectionPath, sourceName), null);

        if (kind != AppearanceOptionKind.SLIDERS)
            return new AppearanceOptionStruct(kind, EngineSetting.INDEX_NOT_FOUND, null);

        if (!hasGroup(shapes, name))
            throwException("Creator section \"" + sectionPath + "\" lists slider group \"" + name
                    + "\", which no slider of this character is in. Source: " + sourceName);

        return new AppearanceOptionStruct(kind, EngineSetting.INDEX_NOT_FOUND, name);
    }

    private int findMember(
            AppearanceOptionKind kind,
            String[] kindMembers,
            String name,
            String sectionPath,
            String sourceName) {

        for (int i = 0; i < kindMembers.length; i++)
            if (kindMembers[i].equals(name))
                return i;

        throwException("Creator section \"" + sectionPath + "\" lists " + ArpgUtility.toEnumName(kind) + " \""
                + name + "\", which is not one. Source: " + sourceName);

        return EngineSetting.INDEX_NOT_FOUND;
    }

    private boolean hasGroup(AppearanceShapeStruct[] shapes, String groupName) {

        for (int i = 0; i < shapes.length; i++)
            if (shapes[i].getGroupName().equals(groupName))
                return true;

        return false;
    }

    private void addDefaultTabs(ObjectArrayList<AppearanceTabStruct> tabs) {

        tabs.add(new AppearanceTabStruct(EntitySetting.APPEARANCE_CREATOR_TAB_BODY, null, new AppearanceSectionStruct[] {
                toSingleSection(EntitySetting.APPEARANCE_CREATOR_SECTION_BUILD, AppearanceOptionKind.BUILD),
                toSingleSection(EntitySetting.APPEARANCE_CREATOR_SECTION_HEAD, AppearanceOptionKind.HEAD) }));
        tabs.add(new AppearanceTabStruct(
                EntitySetting.APPEARANCE_CREATOR_TAB_LOOK, null, new AppearanceSectionStruct[0]));
    }

    private AppearanceSectionStruct toSingleSection(String sectionName, AppearanceOptionKind kind) {
        return new AppearanceSectionStruct(sectionName, null, new AppearanceOptionStruct[] {
                new AppearanceOptionStruct(kind, EngineSetting.INDEX_NOT_FOUND, null) });
    }

    private void collectLeftoverGroups(
            ObjectArrayList<AppearanceTabStruct> tabs,
            AppearanceShapeStruct[] shapes,
            ObjectArrayList<AppearanceSectionStruct> leftovers) {

        ObjectArrayList<String> groups = new ObjectArrayList<>();

        for (int i = 0; i < shapes.length; i++) {

            String groupName = shapes[i].getGroupName();

            if (shapes[i].isShownToPlayer() && !groups.contains(groupName) && !listsGroup(tabs, groupName))
                groups.add(groupName);
        }

        for (int i = 0; i < groups.size(); i++)
            leftovers.add(new AppearanceSectionStruct(groups.get(i), null, new AppearanceOptionStruct[] {
                    new AppearanceOptionStruct(AppearanceOptionKind.SLIDERS, EngineSetting.INDEX_NOT_FOUND,
                            groups.get(i)) }));
    }

    private boolean listsGroup(ObjectArrayList<AppearanceTabStruct> tabs, String groupName) {

        for (int t = 0; t < tabs.size(); t++)
            for (int s = 0; s < tabs.get(t).getSectionCount(); s++) {

                AppearanceSectionStruct appearanceSectionStruct = tabs.get(t).getSection(s);

                for (int o = 0; o < appearanceSectionStruct.getOptionCount(); o++)
                    if (appearanceSectionStruct.getOption(o).getKind() == AppearanceOptionKind.SLIDERS
                            && appearanceSectionStruct.getOption(o).getGroupName().equals(groupName))
                        return true;
            }

        return false;
    }

    private void collectLeftoverMembers(
            ObjectArrayList<AppearanceTabStruct> tabs,
            String[][] members,
            boolean[][] offered,
            AppearanceLayerStruct[] layers,
            ObjectArrayList<AppearanceSectionStruct> leftovers) {

        ObjectArrayList<AppearanceOptionStruct> options = new ObjectArrayList<>();

        for (AppearanceOptionKind kind : AppearanceOptionKind.VALUES) {

            if (!kind.isFlagged())
                continue;

            options.clear();

            for (int i = 0; i < members[kind.ordinal()].length; i++)
                if (offered[kind.ordinal()][i] && !listsMember(tabs, kind, i)
                        && !(kind == AppearanceOptionKind.DETAIL && isLayerAmount(layers, i)))
                    options.add(new AppearanceOptionStruct(kind, i, null));

            if (!options.isEmpty())
                leftovers.add(new AppearanceSectionStruct(
                        kind.getLeftoverSection(), null, options.toArray(new AppearanceOptionStruct[0])));
        }
    }

    private boolean listsMember(ObjectArrayList<AppearanceTabStruct> tabs, AppearanceOptionKind kind, int index) {

        for (int t = 0; t < tabs.size(); t++)
            for (int s = 0; s < tabs.get(t).getSectionCount(); s++) {

                AppearanceSectionStruct appearanceSectionStruct = tabs.get(t).getSection(s);

                for (int o = 0; o < appearanceSectionStruct.getOptionCount(); o++)
                    if (appearanceSectionStruct.getOption(o).getKind() == kind
                            && appearanceSectionStruct.getOption(o).getIndex() == index)
                        return true;
            }

        return false;
    }

    private <E extends Enum<E>> void validateKeys(
            ArpgObjectStruct blockArpg,
            Class<E> enumClass,
            String blockName,
            String sourceName) {

        E[] constants = enumClass.getEnumConstants();
        String[] names = new String[constants.length];

        for (int i = 0; i < constants.length; i++)
            names[i] = ArpgUtility.toEnumName(constants[i]);

        validateKeys(blockArpg, names, blockName, sourceName);
    }

    private void validateKeys(
            ArpgObjectStruct blockArpg,
            String[] names,
            String blockName,
            String sourceName) {
        for (String key : blockArpg.keySet()) {

            boolean known = false;

            for (String name : names)
                known |= name.equals(key);

            if (!known)
                throwException("Appearance \"" + blockName + "\" declares unknown key \"" + key + "\". Source: "
                        + sourceName);
        }
    }

    // Build Curve \\

    private float[] parseGirthInfluence(ArpgObjectStruct buildArpg, RigHandle rigHandle, String sourceName) {

        float[] girthInfluence = new float[rigHandle.getBoneCount()];

        if (!ArpgUtility.hasObject(buildArpg, EntitySetting.APPEARANCE_KEY_BONES))
            return girthInfluence;

        ArpgObjectStruct bonesArpg = buildArpg.getAsObject(EntitySetting.APPEARANCE_KEY_BONES);

        for (String boneName : bonesArpg.keySet()) {

            if (!rigHandle.hasBone(boneName))
                throwException("Appearance build references unknown bone \"" + boneName + "\". Source: "
                        + sourceName);

            girthInfluence[rigHandle.getBoneIndex(boneName)] = bonesArpg.get(boneName).getAsFloat();
        }

        return girthInfluence;
    }
}
