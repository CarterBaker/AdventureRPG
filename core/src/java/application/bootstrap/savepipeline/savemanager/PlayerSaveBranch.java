package application.bootstrap.savepipeline.savemanager;

import java.io.File;

import application.bootstrap.entitypipeline.appearance.AppearanceData;
import application.bootstrap.entitypipeline.appearance.AppearanceHandle;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.feature.FeatureSlot;
import application.bootstrap.entitypipeline.inventory.EquipmentSlot;
import application.bootstrap.entitypipeline.inventory.InventoryHandle;
import application.bootstrap.entitypipeline.progression.DiscoveryHandle;
import application.bootstrap.entitypipeline.race.RaceGenderStruct;
import application.bootstrap.geometrypipeline.skinnedbuffer.SkinnedColor;
import application.bootstrap.geometrypipeline.skinnedbuffer.SkinnedDetail;
import application.bootstrap.geometrypipeline.skinnedbuffer.SkinnedOverlay;
import application.bootstrap.geometrypipeline.skinnedbuffer.SkinnedOverlayStruct;
import application.bootstrap.geometrypipeline.skinnedbuffer.SkinnedVariantStruct;
import application.bootstrap.progressionpipeline.gendermanager.GenderManager;
import application.bootstrap.worldpipeline.awaylife.AwayLifeRecordInstance;
import application.bootstrap.worldpipeline.grid.GridInstance;
import application.bootstrap.worldpipeline.util.WorldPlacementArpgUtility;
import application.bootstrap.worldpipeline.util.WorldPositionUtility;
import application.bootstrap.worldpipeline.world.GlobeFrameStruct;
import application.bootstrap.worldpipeline.world.WorldPlacementStruct;
import application.bootstrap.worldpipeline.world.WorldPositionStruct;
import application.bootstrap.worldpipeline.worldstreammanager.WorldStreamManager;
import engine.graphics.color.Color;
import engine.root.BranchPackage;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.mathematics.extras.Coordinate2Long;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class PlayerSaveBranch extends BranchPackage {

    /*
     * Captures a window's player as an ARPG character save and writes it to
     * disk. The character records the race it was made as and its gender, by
     * name, its body size, its weight and, when it has one, its appearance —
     * skin and hair color, head proportion, and the feature worn in every
     * filled slot. The location records the world, the chunk coordinate, and
     * the chunk-local position the player stands at, on a globe as the face
     * cell its grid's chart lays it on, so a save never depends on the path
     * the chart followed. The inventory records the item in every filled
     * equipment slot, how many a stack holds, the slots left hidden, and —
     * for any container item — everything packed inside it with where it
     * rests, however deeply nested. The discoveries record every name the
     * player has found, in the order found. The away life records the game
     * day the character was last seen on and the life it has made while away:
     * the day it began, the days lived and stages reached, and every
     * structure it stood. The look is the character and the inventory alone,
     * without a place, for copying how any being appears.
     */

    // Internal
    private GenderManager genderManager;
    private WorldStreamManager worldStreamManager;
    private ItemArpgBranch itemArpgBranch;

    // Location — scratch for the canonical place a save records
    private WorldPositionStruct canonicalScratch;
    private GlobeFrameStruct frameScratch;

    // Base \\

    @Override
    protected void create() {

        // Location
        this.canonicalScratch = new WorldPositionStruct();
        this.frameScratch = new GlobeFrameStruct();
    }

    @Override
    protected void get() {
        this.genderManager = get(GenderManager.class);
        this.worldStreamManager = get(WorldStreamManager.class);
        this.itemArpgBranch = get(ItemArpgBranch.class);
    }

    // Management \\

    void save(File characterFile, EntityInstance player, AwayLifeRecordInstance awayLifeRecordInstance) {

        ArpgObjectStruct playerArpg = new ArpgObjectStruct();
        playerArpg.add("character", buildCharacter(player));
        playerArpg.add("location", buildLocation(player));
        playerArpg.add("inventory", buildInventory(player.getInventoryHandle()));
        playerArpg.add("discoveries", buildDiscoveries(player.getDiscoveryHandle()));
        playerArpg.add("away", buildAwayLife(awayLifeRecordInstance));

        ArpgUtility.writeObject(characterFile, playerArpg);
    }

    ArpgObjectStruct buildLook(EntityInstance entity) {

        ArpgObjectStruct lookArpg = new ArpgObjectStruct();
        lookArpg.add("character", buildCharacter(entity));
        lookArpg.add("inventory", buildInventory(entity.getInventoryHandle()));
        return lookArpg;
    }

    // Build \\

    private ArpgObjectStruct buildCharacter(EntityInstance player) {

        ArpgObjectStruct characterArpg = new ArpgObjectStruct();
        characterArpg.addProperty("race", player.getRaceData().getRaceName());
        characterArpg.addProperty(
                "gender", genderManager.getGenderHandleFromGenderID(player.getGenderID()).getGenderName());
        characterArpg.add("size", buildVector(player.getSize()));
        characterArpg.addProperty("weight", player.getWeight());

        if (player.hasAppearance())
            characterArpg.add("appearance", buildAppearance(
                    player.getAppearanceHandle(),
                    player.getRaceData().getAppearanceData(),
                    player.getRaceGender()));

        return characterArpg;
    }

    // Every discovery by name, in the order found
    private ArpgArrayStruct buildDiscoveries(DiscoveryHandle discoveryHandle) {

        ArpgArrayStruct discoveriesArpg = new ArpgArrayStruct();
        ObjectArrayList<String> discoveries = discoveryHandle.getDiscoveries();

        for (int i = 0; i < discoveries.size(); i++)
            discoveriesArpg.add(discoveries.get(i));

        return discoveriesArpg;
    }

    // The day last seen and the life made while away, its structures as the world's saves keep them, and what it set
    // down that does not stand yet
    private ArpgObjectStruct buildAwayLife(AwayLifeRecordInstance awayLifeRecordInstance) {

        ArpgObjectStruct awayArpg = new ArpgObjectStruct();
        WorldPlacementStruct[] structures = new WorldPlacementStruct[awayLifeRecordInstance.getStructureCount()];

        for (int i = 0; i < structures.length; i++)
            structures[i] = awayLifeRecordInstance.getStructure(i);

        awayArpg.addProperty("seen_day", awayLifeRecordInstance.getSeenDay());

        if (awayLifeRecordInstance.hasLife()) {
            awayArpg.addProperty("began_day", awayLifeRecordInstance.getBeganDay());
            awayArpg.addProperty("days_lived", awayLifeRecordInstance.getDaysLived());
            awayArpg.addProperty("stages", awayLifeRecordInstance.getStagesReached());
        }

        WorldPlacementArpgUtility.writePlacements(awayArpg, structures);

        if (awayLifeRecordInstance.hasSetDown())
            awayArpg.add("set_down", buildSetDown(awayLifeRecordInstance));

        return awayArpg;
    }

    // The things set down while away not yet standing, and the structure they stand at
    private ArpgObjectStruct buildSetDown(AwayLifeRecordInstance awayLifeRecordInstance) {

        ArpgObjectStruct setDownArpg = new ArpgObjectStruct();
        ArpgArrayStruct itemsArpg = new ArpgArrayStruct();

        WorldPlacementArpgUtility.writePlacements(
                setDownArpg, new WorldPlacementStruct[] { awayLifeRecordInstance.getSetDownAt() });

        for (int i = 0; i < awayLifeRecordInstance.getSetDown().size(); i++)
            itemsArpg.add(itemArpgBranch.buildItem(awayLifeRecordInstance.getSetDown().get(i)));

        setDownArpg.add("items", itemsArpg);

        return setDownArpg;
    }

    private ArpgObjectStruct buildAppearance(
            AppearanceHandle appearanceHandle,
            AppearanceData appearanceData,
            RaceGenderStruct raceGender) {

        ArpgObjectStruct appearanceArpg = new ArpgObjectStruct();
        appearanceArpg.add("colors", buildColors(appearanceHandle));
        appearanceArpg.add("details", buildDetails(appearanceHandle));
        appearanceArpg.add("shapes", buildShapes(appearanceHandle, appearanceData));
        appearanceArpg.add("head_proportion", buildVector(appearanceHandle.getHeadProportion()));
        appearanceArpg.add("features", buildFeatures(appearanceHandle));
        appearanceArpg.add("overlay_styles", buildOverlayStyles(appearanceHandle, raceGender));
        appearanceArpg.add("feature_variants", buildFeatureVariants(appearanceHandle));
        return appearanceArpg;
    }

    // The variant of every worn feature the player chose one for, by name, so it survives the variants' order changing
    private ArpgObjectStruct buildFeatureVariants(AppearanceHandle appearanceHandle) {

        ArpgObjectStruct variantsArpg = new ArpgObjectStruct();

        for (FeatureSlot featureSlot : FeatureSlot.VALUES) {

            int variantIndex = appearanceHandle.getFeatureVariant(featureSlot);

            if (!appearanceHandle.hasFeature(featureSlot) || !appearanceHandle.getFeature(featureSlot).hasVariants())
                continue;

            SkinnedVariantStruct variants = appearanceHandle.getFeature(featureSlot).getVariants();

            if (variantIndex >= 0 && variantIndex < variants.getCount())
                variantsArpg.addProperty(ArpgUtility.toEnumName(featureSlot), variants.getName(variantIndex));
        }

        return variantsArpg;
    }

    // The style of every overlay the player chose one for, by name, so it survives the styles' order changing
    private ArpgObjectStruct buildOverlayStyles(AppearanceHandle appearanceHandle, RaceGenderStruct raceGender) {

        ArpgObjectStruct stylesArpg = new ArpgObjectStruct();

        for (SkinnedOverlay skinnedOverlay : SkinnedOverlay.VALUES) {

            SkinnedOverlayStruct overlay = raceGender.getOverlay(skinnedOverlay);
            int styleIndex = appearanceHandle.getOverlayStyle(skinnedOverlay);

            if (overlay != null && styleIndex >= 0 && styleIndex < overlay.getStyleCount())
                stylesArpg.addProperty(ArpgUtility.toEnumName(skinnedOverlay), overlay.getStyleName(styleIndex));
        }

        return stylesArpg;
    }

    private ArpgObjectStruct buildColors(AppearanceHandle appearanceHandle) {

        ArpgObjectStruct colorsArpg = new ArpgObjectStruct();

        for (SkinnedColor skinnedColor : SkinnedColor.VALUES)
            colorsArpg.add(ArpgUtility.toEnumName(skinnedColor), buildColor(appearanceHandle.getColor(skinnedColor)));

        return colorsArpg;
    }

    private ArpgObjectStruct buildDetails(AppearanceHandle appearanceHandle) {

        ArpgObjectStruct detailsArpg = new ArpgObjectStruct();

        for (SkinnedDetail skinnedDetail : SkinnedDetail.VALUES)
            detailsArpg.addProperty(ArpgUtility.toEnumName(skinnedDetail), appearanceHandle.getDetail(skinnedDetail));

        return detailsArpg;
    }

    // Shapes by their names, so a save survives sliders being added to or reordered in the template
    private ArpgObjectStruct buildShapes(AppearanceHandle appearanceHandle, AppearanceData appearanceData) {

        ArpgObjectStruct shapesArpg = new ArpgObjectStruct();

        for (int i = 0; i < appearanceData.getShapeCount(); i++)
            shapesArpg.addProperty(appearanceData.getShape(i).getShapeName(), appearanceHandle.getShapeValue(i));

        return shapesArpg;
    }

    private ArpgObjectStruct buildFeatures(AppearanceHandle appearanceHandle) {

        ArpgObjectStruct featuresArpg = new ArpgObjectStruct();

        for (FeatureSlot featureSlot : FeatureSlot.VALUES)
            if (appearanceHandle.hasFeature(featureSlot))
                featuresArpg.addProperty(
                        ArpgUtility.toEnumName(featureSlot),
                        appearanceHandle.getFeature(featureSlot).getFeatureName());

        return featuresArpg;
    }

    private ArpgObjectStruct buildInventory(InventoryHandle inventoryHandle) {

        ArpgObjectStruct equipmentArpg = new ArpgObjectStruct();
        ArpgArrayStruct hiddenArpg = new ArpgArrayStruct();

        for (EquipmentSlot equipmentSlot : EquipmentSlot.VALUES) {

            if (inventoryHandle.hasItem(equipmentSlot))
                equipmentArpg.add(
                        ArpgUtility.toEnumName(equipmentSlot),
                        itemArpgBranch.buildItem(inventoryHandle.getItem(equipmentSlot)));

            if (inventoryHandle.isHidden(equipmentSlot))
                hiddenArpg.add(ArpgUtility.toEnumName(equipmentSlot));
        }

        ArpgObjectStruct inventoryArpg = new ArpgObjectStruct();
        inventoryArpg.add("equipment", equipmentArpg);
        inventoryArpg.add("hidden", hiddenArpg);
        return inventoryArpg;
    }

    private ArpgObjectStruct buildLocation(EntityInstance player) {

        WorldPositionStruct worldPositionStruct = resolveSavedPosition(player);
        long chunkCoordinate = worldPositionStruct.getChunkCoordinate();

        ArpgObjectStruct chunkArpg = new ArpgObjectStruct();
        chunkArpg.addProperty("x", Coordinate2Long.unpackX(chunkCoordinate));
        chunkArpg.addProperty("z", Coordinate2Long.unpackY(chunkCoordinate));

        ArpgObjectStruct locationArpg = new ArpgObjectStruct();
        locationArpg.addProperty("world", player.getWorldHandle().getWorldName());
        locationArpg.add("chunk", chunkArpg);
        locationArpg.add("position", buildVector(worldPositionStruct.getPosition()));
        return locationArpg;
    }

    // The position a save records: on a globe the canonical form of where the grid following the player holds it
    private WorldPositionStruct resolveSavedPosition(EntityInstance player) {

        GridInstance grid = worldStreamManager.getGridForFocal(player);

        if (grid == null)
            return player.getWorldPositionStruct();

        WorldPositionUtility.toCanonical(grid, player.getWorldPositionStruct(), frameScratch, canonicalScratch);

        return canonicalScratch;
    }

    // Utility \\

    private ArpgObjectStruct buildVector(Vector3 vector) {

        ArpgObjectStruct vectorArpg = new ArpgObjectStruct();
        vectorArpg.addProperty("x", vector.x);
        vectorArpg.addProperty("y", vector.y);
        vectorArpg.addProperty("z", vector.z);
        return vectorArpg;
    }

    private ArpgObjectStruct buildColor(Color color) {

        ArpgObjectStruct colorArpg = new ArpgObjectStruct();
        colorArpg.addProperty("r", color.r);
        colorArpg.addProperty("g", color.g);
        colorArpg.addProperty("b", color.b);
        return colorArpg;
    }
}