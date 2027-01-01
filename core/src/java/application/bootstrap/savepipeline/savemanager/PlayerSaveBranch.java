package application.bootstrap.savepipeline.savemanager;

import java.io.File;

import application.bootstrap.entitypipeline.appearance.AppearanceData;
import application.bootstrap.entitypipeline.appearance.AppearanceHandle;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.feature.FeatureSlot;
import application.bootstrap.entitypipeline.inventory.EquipmentBoxStruct;
import application.bootstrap.entitypipeline.inventory.InventoryHandle;
import application.bootstrap.entitypipeline.progression.DiscoveryHandle;
import application.bootstrap.entitypipeline.progression.DispositionHandle;
import application.bootstrap.entitypipeline.progression.NourishmentHandle;
import application.bootstrap.entitypipeline.race.RaceGenderStruct;
import application.bootstrap.geometrypipeline.skinnedbuffer.SkinnedOverlayStruct;
import application.bootstrap.geometrypipeline.skinnedbuffer.SkinnedVariantStruct;
import application.bootstrap.progressionpipeline.gendermanager.GenderManager;
import application.bootstrap.savepipeline.SaveSetting;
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
     * Captures a window's player as an ARPG character save and writes it to disk. The character records the race it was
     * made as and its gender, by name, its body size, its weight and, when it has one, its appearance — skin and hair
     * color, head proportion, and the feature worn in every filled slot. The progression records all it has become
     * (ProgressionArpgBranch). The location records the world, the chunk coordinate, and the chunk-local position the
     * player stands at, on a globe as the face cell its grid's chart lays it on, so a save never depends on the path
     * the chart followed. The inventory records the item in every filled equipment box, how many a stack holds, the
     * boxes left hidden, and — for any container item — everything packed inside it with where it rests, however deeply
     * nested. The discoveries record every name the player has found, in the order found, and the notebook everything
     * it was asked for (NotebookArpgBranch). The bookmarks record how far it has read in every book it left part way
     * (BookmarkArpgBranch). The known names record who has given the player their name, by identity. The away life
     * records the game day the character was last seen on and the life it has made while away: the day it began, the
     * days lived and stages reached, and every structure it stood. The look is the character and the inventory alone,
     * without a place, for copying how any being appears.
     */

    // Internal
    private GenderManager genderManager;
    private WorldStreamManager worldStreamManager;
    private ItemArpgBranch itemArpgBranch;
    private ProgressionArpgBranch progressionArpgBranch;
    private NotebookArpgBranch notebookArpgBranch;
    private BookmarkArpgBranch bookmarkArpgBranch;

    // Location
    private WorldPositionStruct canonicalScratchWorldPositionStruct;
    private GlobeFrameStruct frameScratchGlobeFrameStruct;

    // Internal \\

    @Override
    protected void create() {

        // Location
        this.canonicalScratchWorldPositionStruct = new WorldPositionStruct();
        this.frameScratchGlobeFrameStruct = new GlobeFrameStruct();
    }

    @Override
    protected void get() {

        this.genderManager = get(GenderManager.class);
        this.worldStreamManager = get(WorldStreamManager.class);
        this.itemArpgBranch = get(ItemArpgBranch.class);
        this.progressionArpgBranch = get(ProgressionArpgBranch.class);
        this.notebookArpgBranch = get(NotebookArpgBranch.class);
        this.bookmarkArpgBranch = get(BookmarkArpgBranch.class);
    }

    // Management \\

    void save(File characterFile, EntityInstance playerEntityInstance, AwayLifeRecordInstance awayLifeRecordInstance) {

        ArpgObjectStruct playerArpg = new ArpgObjectStruct();

        playerArpg.add(SaveSetting.PLAYER_SAVE_KEY_CHARACTER, buildCharacter(playerEntityInstance));
        playerArpg.add(SaveSetting.PLAYER_SAVE_KEY_PROGRESSION, progressionArpgBranch.build(playerEntityInstance));
        playerArpg.add(SaveSetting.PLAYER_SAVE_KEY_LOCATION, buildLocation(playerEntityInstance));
        playerArpg
                .add(SaveSetting.PLAYER_SAVE_KEY_INVENTORY, buildInventory(playerEntityInstance.getInventoryHandle()));
        playerArpg
                .add(SaveSetting.PLAYER_SAVE_KEY_DISCOVERIES,
                buildDiscoveries(playerEntityInstance.getDiscoveryHandle()));
        playerArpg.add(
                SaveSetting.PLAYER_SAVE_KEY_SERVINGS, buildServings(playerEntityInstance.getNourishmentHandle()));
        playerArpg.add(SaveSetting.PLAYER_SAVE_KEY_NOTEBOOK, notebookArpgBranch.build(playerEntityInstance));
        playerArpg.add(SaveSetting.PLAYER_SAVE_KEY_BOOKMARKS, bookmarkArpgBranch.build(playerEntityInstance));
        playerArpg.add(
                SaveSetting.PLAYER_SAVE_KEY_KNOWN_NAMES,
                buildKnownNames(playerEntityInstance.getDispositionHandle()));
        playerArpg.add(SaveSetting.PLAYER_SAVE_KEY_AWAY, buildAwayLife(awayLifeRecordInstance));

        ArpgUtility.writeObject(characterFile, playerArpg);
    }

    ArpgObjectStruct buildLook(EntityInstance entityInstance) {

        ArpgObjectStruct lookArpg = new ArpgObjectStruct();

        lookArpg.add(SaveSetting.PLAYER_SAVE_KEY_CHARACTER, buildCharacter(entityInstance));
        lookArpg.add(SaveSetting.PLAYER_SAVE_KEY_INVENTORY, buildInventory(entityInstance.getInventoryHandle()));

        return lookArpg;
    }

    // Build \\

    private ArpgObjectStruct buildCharacter(EntityInstance playerEntityInstance) {

        ArpgObjectStruct characterArpg = new ArpgObjectStruct();

        characterArpg.addProperty(SaveSetting.PLAYER_SAVE_KEY_RACE, playerEntityInstance.getRaceData().getRaceName());
        characterArpg.addProperty(
                SaveSetting.PLAYER_SAVE_KEY_GENDER,
                genderManager.getGenderHandleFromGenderID(playerEntityInstance.getGenderID()).getGenderName());
        characterArpg.add(SaveSetting.PLAYER_SAVE_KEY_SIZE, buildVector(playerEntityInstance.getSize()));
        characterArpg.addProperty(SaveSetting.PLAYER_SAVE_KEY_WEIGHT, playerEntityInstance.getWeight());

        if (playerEntityInstance.hasAppearance())
            characterArpg.add(SaveSetting.PLAYER_SAVE_KEY_APPEARANCE, buildAppearance(
                    playerEntityInstance.getAppearanceHandle(),
                    playerEntityInstance.getRaceData().getAppearanceData(),
                    playerEntityInstance.getRaceGender()));

        return characterArpg;
    }

    private ArpgArrayStruct buildDiscoveries(DiscoveryHandle discoveryHandle) {

        ArpgArrayStruct discoveriesArpg = new ArpgArrayStruct();
        ObjectArrayList<String> discoveries = discoveryHandle.getDiscoveries();

        for (int i = 0; i < discoveries.size(); i++)
            discoveriesArpg.add(discoveries.get(i));

        return discoveriesArpg;
    }

    private ArpgArrayStruct buildServings(NourishmentHandle nourishmentHandle) {

        ArpgArrayStruct servingsArpg = new ArpgArrayStruct();

        for (int i = 0; i < nourishmentHandle.getServingCount(); i++) {

            ArpgObjectStruct servingArpg = new ArpgObjectStruct();

            servingArpg.addProperty(
                    SaveSetting.PLAYER_SAVE_KEY_SERVED, nourishmentHandle.getServing(i).getItemName());
            servingArpg.addProperty(SaveSetting.PLAYER_SAVE_KEY_AGE, nourishmentHandle.getAge(i));
            servingsArpg.add(servingArpg);
        }

        return servingsArpg;
    }

    private ArpgArrayStruct buildKnownNames(DispositionHandle dispositionHandle) {

        ArpgArrayStruct knownNamesArpg = new ArpgArrayStruct();

        for (long identity : dispositionHandle.getKnownIdentities())
            knownNamesArpg.add(identity);

        return knownNamesArpg;
    }

    private ArpgObjectStruct buildAwayLife(AwayLifeRecordInstance awayLifeRecordInstance) {

        ArpgObjectStruct awayArpg = new ArpgObjectStruct();
        WorldPlacementStruct[] structures = new WorldPlacementStruct[awayLifeRecordInstance.getStructureCount()];

        for (int i = 0; i < structures.length; i++)
            structures[i] = awayLifeRecordInstance.getStructure(i);

        awayArpg.addProperty(SaveSetting.PLAYER_SAVE_KEY_SEEN_DAY, awayLifeRecordInstance.getSeenDay());

        if (awayLifeRecordInstance.hasLife()) {
            awayArpg.addProperty(SaveSetting.PLAYER_SAVE_KEY_BEGAN_DAY, awayLifeRecordInstance.getBeganDay());
            awayArpg.addProperty(SaveSetting.PLAYER_SAVE_KEY_DAYS_LIVED, awayLifeRecordInstance.getDaysLived());
            awayArpg.addProperty(SaveSetting.PLAYER_SAVE_KEY_STAGES, awayLifeRecordInstance.getStagesReached());
        }

        WorldPlacementArpgUtility.writePlacements(awayArpg, structures);

        if (awayLifeRecordInstance.hasSetDown())
            awayArpg.add(SaveSetting.PLAYER_SAVE_KEY_SET_DOWN, buildSetDown(awayLifeRecordInstance));

        return awayArpg;
    }

    private ArpgObjectStruct buildSetDown(AwayLifeRecordInstance awayLifeRecordInstance) {

        ArpgObjectStruct setDownArpg = new ArpgObjectStruct();
        ArpgArrayStruct itemsArpg = new ArpgArrayStruct();

        WorldPlacementArpgUtility.writePlacements(
                setDownArpg, new WorldPlacementStruct[] { awayLifeRecordInstance.getSetDownAt() });

        for (int i = 0; i < awayLifeRecordInstance.getSetDown().size(); i++)
            itemsArpg.add(itemArpgBranch.buildItem(awayLifeRecordInstance.getSetDown().get(i)));

        setDownArpg.add(SaveSetting.PLAYER_SAVE_KEY_ITEMS, itemsArpg);

        return setDownArpg;
    }

    private ArpgObjectStruct buildAppearance(
            AppearanceHandle appearanceHandle,
            AppearanceData appearanceData,
            RaceGenderStruct raceGenderStruct) {

        ArpgObjectStruct appearanceArpg = new ArpgObjectStruct();

        appearanceArpg.add(SaveSetting.PLAYER_SAVE_KEY_COLORS, buildColors(appearanceHandle));
        appearanceArpg.add(SaveSetting.PLAYER_SAVE_KEY_DETAILS, buildDetails(appearanceHandle));
        appearanceArpg.add(SaveSetting.PLAYER_SAVE_KEY_SHAPES, buildShapes(appearanceHandle, appearanceData));
        appearanceArpg
                .add(SaveSetting.PLAYER_SAVE_KEY_HEAD_PROPORTION, buildVector(appearanceHandle.getHeadProportion()));
        appearanceArpg.add(SaveSetting.PLAYER_SAVE_KEY_FEATURES, buildFeatures(appearanceHandle));
        appearanceArpg
                .add(SaveSetting.PLAYER_SAVE_KEY_OVERLAY_STYLES,
                buildOverlayStyles(appearanceHandle, raceGenderStruct));
        appearanceArpg.add(SaveSetting.PLAYER_SAVE_KEY_FEATURE_VARIANTS, buildFeatureVariants(appearanceHandle));

        return appearanceArpg;
    }

    private ArpgObjectStruct buildFeatureVariants(AppearanceHandle appearanceHandle) {

        ArpgObjectStruct variantsArpg = new ArpgObjectStruct();

        for (FeatureSlot featureSlot : FeatureSlot.VALUES) {

            int variantIndex = appearanceHandle.getFeatureVariant(featureSlot);

            if (!appearanceHandle.hasFeature(featureSlot) || !appearanceHandle.getFeature(featureSlot).hasVariants())
                continue;

            SkinnedVariantStruct skinnedVariantStruct = appearanceHandle.getFeature(featureSlot).getVariants();

            if (variantIndex >= 0 && variantIndex < skinnedVariantStruct.getCount())
                variantsArpg
                        .addProperty(ArpgUtility.toEnumName(featureSlot), skinnedVariantStruct.getName(variantIndex));
        }

        return variantsArpg;
    }

    private ArpgObjectStruct buildOverlayStyles(AppearanceHandle appearanceHandle, RaceGenderStruct raceGenderStruct) {

        ArpgObjectStruct stylesArpg = new ArpgObjectStruct();

        AppearanceData appearanceData = appearanceHandle.getAppearanceData();

        for (int i = 0; i < appearanceData.getLayerCount(); i++) {

            SkinnedOverlayStruct skinnedOverlayStruct = raceGenderStruct.getOverlay(i);
            int styleIndex = appearanceHandle.getOverlayStyle(i);

            if (skinnedOverlayStruct != null && styleIndex >= 0 && styleIndex < skinnedOverlayStruct.getStyleCount())
                stylesArpg.addProperty(
                        appearanceData.getLayer(i).getLayerName(), skinnedOverlayStruct.getStyleName(styleIndex));
        }

        return stylesArpg;
    }

    private ArpgObjectStruct buildColors(AppearanceHandle appearanceHandle) {

        ArpgObjectStruct colorsArpg = new ArpgObjectStruct();

        AppearanceData appearanceData = appearanceHandle.getAppearanceData();

        for (int i = 0; i < appearanceData.getColorCount(); i++)
            colorsArpg.add(appearanceData.getColorName(i), buildColor(appearanceHandle.getColor(i)));

        return colorsArpg;
    }

    private ArpgObjectStruct buildDetails(AppearanceHandle appearanceHandle) {

        ArpgObjectStruct detailsArpg = new ArpgObjectStruct();

        AppearanceData appearanceData = appearanceHandle.getAppearanceData();

        for (int i = 0; i < appearanceData.getDetailCount(); i++)
            detailsArpg.addProperty(appearanceData.getDetailName(i), appearanceHandle.getDetail(i));

        return detailsArpg;
    }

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

        for (EquipmentBoxStruct equipmentBoxStruct : inventoryHandle.getEquipmentBoxes()) {

            if (inventoryHandle.hasItem(equipmentBoxStruct))
                equipmentArpg.add(
                        equipmentBoxStruct.getBoxName(),
                        itemArpgBranch.buildItem(inventoryHandle.getItem(equipmentBoxStruct)));

            if (inventoryHandle.isHidden(equipmentBoxStruct))
                hiddenArpg.add(equipmentBoxStruct.getBoxName());
        }

        ArpgObjectStruct inventoryArpg = new ArpgObjectStruct();

        inventoryArpg.add(SaveSetting.PLAYER_SAVE_KEY_EQUIPMENT, equipmentArpg);
        inventoryArpg.add(SaveSetting.PLAYER_SAVE_KEY_HIDDEN, hiddenArpg);

        return inventoryArpg;
    }

    private ArpgObjectStruct buildLocation(EntityInstance playerEntityInstance) {

        WorldPositionStruct worldPositionStruct = resolveSavedPosition(playerEntityInstance);
        long chunkCoordinate = worldPositionStruct.getChunkCoordinate();

        ArpgObjectStruct chunkArpg = new ArpgObjectStruct();

        chunkArpg.addProperty(SaveSetting.PLAYER_SAVE_KEY_X, Coordinate2Long.unpackX(chunkCoordinate));
        chunkArpg.addProperty(SaveSetting.PLAYER_SAVE_KEY_Z, Coordinate2Long.unpackY(chunkCoordinate));

        ArpgObjectStruct locationArpg = new ArpgObjectStruct();

        locationArpg
                .addProperty(SaveSetting.PLAYER_SAVE_KEY_WORLD, playerEntityInstance.getWorldHandle().getWorldName());
        locationArpg.add(SaveSetting.PLAYER_SAVE_KEY_CHUNK, chunkArpg);
        locationArpg.add(SaveSetting.PLAYER_SAVE_KEY_POSITION, buildVector(worldPositionStruct.getPosition()));

        return locationArpg;
    }

    private WorldPositionStruct resolveSavedPosition(EntityInstance playerEntityInstance) {

        GridInstance gridInstance = worldStreamManager.getGridForFocal(playerEntityInstance);

        if (gridInstance == null)
            return playerEntityInstance.getWorldPositionStruct();

        WorldPositionUtility
                .toCanonical(gridInstance, playerEntityInstance.getWorldPositionStruct(), frameScratchGlobeFrameStruct,
                canonicalScratchWorldPositionStruct);

        return canonicalScratchWorldPositionStruct;
    }

    // Utility \\

    private ArpgObjectStruct buildVector(Vector3 vector) {

        ArpgObjectStruct vectorArpg = new ArpgObjectStruct();

        vectorArpg.addProperty(SaveSetting.PLAYER_SAVE_KEY_X, vector.x);
        vectorArpg.addProperty(SaveSetting.PLAYER_SAVE_KEY_Y, vector.y);
        vectorArpg.addProperty(SaveSetting.PLAYER_SAVE_KEY_Z, vector.z);

        return vectorArpg;
    }

    private ArpgObjectStruct buildColor(Color color) {

        ArpgObjectStruct colorArpg = new ArpgObjectStruct();

        colorArpg.addProperty(SaveSetting.PLAYER_SAVE_KEY_R, color.r);
        colorArpg.addProperty(SaveSetting.PLAYER_SAVE_KEY_G, color.g);
        colorArpg.addProperty(SaveSetting.PLAYER_SAVE_KEY_B, color.b);

        return colorArpg;
    }
}