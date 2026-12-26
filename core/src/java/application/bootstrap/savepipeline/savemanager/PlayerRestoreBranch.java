package application.bootstrap.savepipeline.savemanager;

import application.bootstrap.entitypipeline.appearance.AppearanceData;
import application.bootstrap.entitypipeline.appearance.AppearanceHandle;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.feature.FeatureHandle;
import application.bootstrap.entitypipeline.feature.FeatureSlot;
import application.bootstrap.entitypipeline.featuremanager.FeatureManager;
import application.bootstrap.entitypipeline.inventory.EquipmentBoxStruct;
import application.bootstrap.entitypipeline.inventory.InventoryHandle;
import application.bootstrap.entitypipeline.playermanager.PlayerManager;
import application.bootstrap.entitypipeline.race.RaceData;
import application.bootstrap.entitypipeline.race.RaceGenderStruct;
import application.bootstrap.entitypipeline.racemanager.RaceManager;
import application.bootstrap.geometrypipeline.skinnedbuffer.SkinnedOverlayStruct;
import application.bootstrap.itempipeline.item.ItemInstance;
import application.bootstrap.progressionpipeline.gendermanager.GenderManager;
import application.bootstrap.progressionpipeline.progressionmanager.ProgressionManager;
import application.bootstrap.savepipeline.SaveSetting;
import application.bootstrap.universepipeline.universemanager.UniverseManager;
import application.bootstrap.worldpipeline.awaylife.AwayLifeRecordInstance;
import application.bootstrap.worldpipeline.util.WorldPlacementArpgUtility;
import application.bootstrap.worldpipeline.util.WorldWrapUtility;
import application.bootstrap.worldpipeline.world.WorldPlacementStruct;
import application.bootstrap.worldpipeline.worldmanager.WorldManager;
import application.bootstrap.worldpipeline.worldstreammanager.WorldStreamManager;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgElementStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.mathematics.extras.Coordinate2Long;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class PlayerRestoreBranch extends BranchPackage {

    /*
     * Applies a character save to a window's player in place. The save is
     * fully validated first, so a stale one changes nothing; the player is
     * carried to the planet it was saved on, the location wrapped into its
     * bounds; inventory restores leniently, logging and skipping items that no
     * longer exist or fit, and whatever was worn goes back on
     * even where the being is now too low a level for it. The race and gender a save names are taken on
     * first, so the appearance restores onto their model; a save older than
     * them keeps the being's own. The discoveries a save holds replace the
     * being's, each recorded through ProgressionManager as it was first found;
     * a save older than them leaves none. The away life a save holds is read
     * into the record given; a save older than it leaves a character never yet
     * seen, which makes nothing of the time before. A look — a character and
     * inventory without a place — restores onto any being the same way.
     */

    // Internal
    private FeatureManager featureManager;
    private RaceManager raceManager;
    private GenderManager genderManager;
    private PlayerManager playerManager;
    private UniverseManager universeManager;
    private WorldManager worldManager;
    private WorldStreamManager worldStreamManager;
    private ProgressionManager progressionManager;
    private ItemArpgBranch itemArpgBranch;
    private ProgressionArpgBranch progressionArpgBranch;
    private NotebookArpgBranch notebookArpgBranch;

    // Internal \\

    @Override
    protected void get() {

        this.featureManager = get(FeatureManager.class);
        this.raceManager = get(RaceManager.class);
        this.genderManager = get(GenderManager.class);
        this.playerManager = get(PlayerManager.class);
        this.universeManager = get(UniverseManager.class);
        this.worldManager = get(WorldManager.class);
        this.worldStreamManager = get(WorldStreamManager.class);
        this.progressionManager = get(ProgressionManager.class);
        this.itemArpgBranch = get(ItemArpgBranch.class);
        this.progressionArpgBranch = get(ProgressionArpgBranch.class);
        this.notebookArpgBranch = get(NotebookArpgBranch.class);
    }

    // Management \\

    boolean restore(
            ArpgObjectStruct playerArpg,
            EntityInstance playerEntityInstance,
            AwayLifeRecordInstance awayLifeRecordInstance) {

        if (!isPlayerValid(playerArpg, playerEntityInstance))
            return false;

        restoreLocation(ArpgUtility.validateObject(playerArpg, SaveSetting.PLAYER_SAVE_KEY_LOCATION),
                playerEntityInstance);
        restoreCharacter(ArpgUtility.validateObject(playerArpg, SaveSetting.PLAYER_SAVE_KEY_CHARACTER),
                playerEntityInstance);
        progressionArpgBranch.restore(playerArpg, playerEntityInstance);
        restoreInventory(playerArpg, playerEntityInstance.getInventoryHandle());
        restoreDiscoveries(playerArpg, playerEntityInstance);
        notebookArpgBranch.restore(playerArpg, playerEntityInstance);
        restoreAwayLife(playerArpg, playerEntityInstance, awayLifeRecordInstance);

        return true;
    }

    boolean restoreLook(ArpgObjectStruct lookArpg, EntityInstance entityInstance) {

        if (!ArpgUtility.hasObject(lookArpg, SaveSetting.PLAYER_SAVE_KEY_CHARACTER)
                || !isCharacterValid(lookArpg.getAsObject(SaveSetting.PLAYER_SAVE_KEY_CHARACTER), entityInstance))
            return false;

        restoreCharacter(lookArpg.getAsObject(SaveSetting.PLAYER_SAVE_KEY_CHARACTER), entityInstance);
        restoreInventory(lookArpg, entityInstance.getInventoryHandle());

        return true;
    }

    // Location \\

    private void restoreLocation(ArpgObjectStruct locationArpg, EntityInstance playerEntityInstance) {

        ArpgObjectStruct chunkArpg = ArpgUtility.validateObject(locationArpg, SaveSetting.PLAYER_SAVE_KEY_CHUNK);
        long chunkCoordinate = Coordinate2Long.pack(
                ArpgUtility.validateInt(chunkArpg, SaveSetting.PLAYER_SAVE_KEY_X),
                ArpgUtility.validateInt(chunkArpg, SaveSetting.PLAYER_SAVE_KEY_Z));

        playerManager.enterWorld(playerEntityInstance, worldManager.getWorldHandleFromWorldName(
                ArpgUtility.validateString(locationArpg, SaveSetting.PLAYER_SAVE_KEY_WORLD)));
        playerEntityInstance.setLocation(
                WorldWrapUtility.wrapAroundChunk(parseVector(locationArpg, SaveSetting.PLAYER_SAVE_KEY_POSITION)),
                WorldWrapUtility.wrapAroundWorld(playerEntityInstance.getWorldHandle(), chunkCoordinate));
        worldStreamManager.restartChartFor(playerEntityInstance);
    }

    // Discoveries \\

    private void restoreDiscoveries(ArpgObjectStruct playerArpg, EntityInstance playerEntityInstance) {

        progressionManager.clearDiscoveries(playerEntityInstance);

        if (!ArpgUtility.hasArray(playerArpg, SaveSetting.PLAYER_SAVE_KEY_DISCOVERIES))
            return;

        ArpgArrayStruct discoveriesArpg = playerArpg.getAsArray(SaveSetting.PLAYER_SAVE_KEY_DISCOVERIES);

        for (int i = 0; i < discoveriesArpg.size(); i++)
            progressionManager.discover(playerEntityInstance, discoveriesArpg.get(i).getAsString());
    }

    // Away Life \\

    private void restoreAwayLife(
            ArpgObjectStruct playerArpg,
            EntityInstance playerEntityInstance,
            AwayLifeRecordInstance awayLifeRecordInstance) {

        awayLifeRecordInstance.reset();

        if (!ArpgUtility.hasObject(playerArpg, SaveSetting.PLAYER_SAVE_KEY_AWAY))
            return;

        ArpgObjectStruct awayArpg = playerArpg.getAsObject(SaveSetting.PLAYER_SAVE_KEY_AWAY);

        if (!ArpgUtility.hasNumber(awayArpg, SaveSetting.PLAYER_SAVE_KEY_SEEN_DAY))
            return;

        awayLifeRecordInstance.restore(
                awayArpg.get(SaveSetting.PLAYER_SAVE_KEY_SEEN_DAY).getAsDouble(),
                ArpgUtility.hasNumber(awayArpg, SaveSetting.PLAYER_SAVE_KEY_BEGAN_DAY)
                ? awayArpg.get(SaveSetting.PLAYER_SAVE_KEY_BEGAN_DAY).getAsDouble() : Double.NaN,
                ArpgUtility.hasNumber(awayArpg, SaveSetting.PLAYER_SAVE_KEY_DAYS_LIVED)
                ? awayArpg.get(SaveSetting.PLAYER_SAVE_KEY_DAYS_LIVED).getAsDouble() : 0.0,
                ArpgUtility.getInt(awayArpg, SaveSetting.PLAYER_SAVE_KEY_STAGES, 0));

        ObjectArrayList<WorldPlacementStruct> structures = WorldPlacementArpgUtility.parsePlacements(
                awayArpg, playerEntityInstance.getWorldHandle().getWorldName());

        for (int i = 0; i < structures.size(); i++)
            awayLifeRecordInstance.addStructure(structures.get(i));

        if (ArpgUtility.hasObject(awayArpg, SaveSetting.PLAYER_SAVE_KEY_SET_DOWN))
            restoreSetDown(awayArpg.getAsObject(SaveSetting.PLAYER_SAVE_KEY_SET_DOWN), playerEntityInstance,
                    awayLifeRecordInstance);
    }

    private void restoreSetDown(
            ArpgObjectStruct setDownArpg,
            EntityInstance playerEntityInstance,
            AwayLifeRecordInstance awayLifeRecordInstance) {

        ObjectArrayList<WorldPlacementStruct> at = WorldPlacementArpgUtility.parsePlacements(
                setDownArpg, playerEntityInstance.getWorldHandle().getWorldName());

        if (at.isEmpty() || !ArpgUtility.hasArray(setDownArpg, SaveSetting.PLAYER_SAVE_KEY_ITEMS))
            return;

        ArpgArrayStruct itemsArpg = setDownArpg.getAsArray(SaveSetting.PLAYER_SAVE_KEY_ITEMS);

        for (int i = 0; i < itemsArpg.size(); i++) {

            ItemInstance itemInstance = itemsArpg.get(i).isObject()
                    ? itemArpgBranch.restoreItem(itemsArpg.get(i).getAsObject())
                    : null;

            if (itemInstance != null)
                awayLifeRecordInstance.setDown(at.get(0), itemInstance);
        }
    }

    // Character \\

    private void restoreCharacter(ArpgObjectStruct characterArpg, EntityInstance playerEntityInstance) {

        playerEntityInstance.setRaceData(resolveRace(characterArpg, playerEntityInstance));

        if (ArpgUtility.hasString(characterArpg, SaveSetting.PLAYER_SAVE_KEY_GENDER))
            playerEntityInstance
                    .setGenderID(genderManager
                    .getGenderIDFromGenderName(characterArpg.get(SaveSetting.PLAYER_SAVE_KEY_GENDER).getAsString()));

        playerEntityInstance.setSize(parseVector(characterArpg, SaveSetting.PLAYER_SAVE_KEY_SIZE));
        playerEntityInstance.setWeight(ArpgUtility.validateFloat(characterArpg, SaveSetting.PLAYER_SAVE_KEY_WEIGHT));

        if (playerEntityInstance.hasAppearance())
            restoreAppearance(
                    ArpgUtility.validateObject(characterArpg, SaveSetting.PLAYER_SAVE_KEY_APPEARANCE),
                    playerEntityInstance.getAppearanceHandle(),
                    playerEntityInstance.getRaceData().getAppearanceData(),
                    playerEntityInstance.getRaceGender());
    }

    private void restoreAppearance(
            ArpgObjectStruct appearanceArpg,
            AppearanceHandle appearanceHandle,
            AppearanceData appearanceData,
            RaceGenderStruct raceGenderStruct) {

        Vector3 headProportion = parseVector(appearanceArpg, SaveSetting.PLAYER_SAVE_KEY_HEAD_PROPORTION);
        ArpgObjectStruct colorsArpg = getBlock(appearanceArpg, SaveSetting.PLAYER_SAVE_KEY_COLORS);
        ArpgObjectStruct detailsArpg = getBlock(appearanceArpg, SaveSetting.PLAYER_SAVE_KEY_DETAILS);
        ArpgObjectStruct shapesArpg = getBlock(appearanceArpg, SaveSetting.PLAYER_SAVE_KEY_SHAPES);

        appearanceHandle.resetToDefaults();

        for (String key : colorsArpg.keySet()) {

            int colorIndex = appearanceData.findColor(key);

            if (colorIndex == EngineSetting.INDEX_NOT_FOUND)
                continue;

            ArpgObjectStruct colorArpg = colorsArpg.getAsObject(key);

            appearanceHandle.setColor(
                    colorIndex,
                    ArpgUtility.validateFloat(colorArpg, SaveSetting.PLAYER_SAVE_KEY_R),
                    ArpgUtility.validateFloat(colorArpg, SaveSetting.PLAYER_SAVE_KEY_G),
                    ArpgUtility.validateFloat(colorArpg, SaveSetting.PLAYER_SAVE_KEY_B));
        }

        for (String key : detailsArpg.keySet()) {

            int detailIndex = appearanceData.findDetail(key);

            if (detailIndex != EngineSetting.INDEX_NOT_FOUND)
                appearanceHandle.setDetail(detailIndex, ArpgUtility.validateFloat(detailsArpg, key));
        }

        for (String shapeName : shapesArpg.keySet()) {

            int shapeIndex = appearanceData.findShape(shapeName);

            if (shapeIndex != EngineSetting.INDEX_NOT_FOUND)
                appearanceHandle.setShapeValue(shapeIndex, ArpgUtility.validateFloat(shapesArpg, shapeName));
        }

        appearanceHandle.setHeadProportion(headProportion.x, headProportion.y, headProportion.z);

        restoreFeatures(ArpgUtility.validateObject(appearanceArpg, SaveSetting.PLAYER_SAVE_KEY_FEATURES),
                appearanceHandle);
        restoreOverlayStyles(getBlock(appearanceArpg, SaveSetting.PLAYER_SAVE_KEY_OVERLAY_STYLES), appearanceHandle,
                raceGenderStruct);
        restoreFeatureVariants(getBlock(appearanceArpg, SaveSetting.PLAYER_SAVE_KEY_FEATURE_VARIANTS),
                appearanceHandle);
    }

    private void restoreFeatureVariants(ArpgObjectStruct variantsArpg, AppearanceHandle appearanceHandle) {
        for (FeatureSlot featureSlot : FeatureSlot.VALUES) {

            String key = ArpgUtility.toEnumName(featureSlot);

            if (appearanceHandle.hasFeature(featureSlot) && appearanceHandle.getFeature(featureSlot).hasVariants()
                    && ArpgUtility.hasString(variantsArpg, key))
                appearanceHandle.setFeatureVariant(featureSlot, appearanceHandle.getFeature(featureSlot)
                        .getVariants().find(variantsArpg.get(key).getAsString()));
        }
    }

    private void restoreOverlayStyles(
            ArpgObjectStruct stylesArpg,
            AppearanceHandle appearanceHandle,
            RaceGenderStruct raceGenderStruct) {
        for (String key : stylesArpg.keySet()) {

            int layerIndex = appearanceHandle.getAppearanceData().findLayer(key);
            SkinnedOverlayStruct skinnedOverlayStruct = layerIndex != EngineSetting.INDEX_NOT_FOUND
                    ? raceGenderStruct.getOverlay(layerIndex)
                    : null;

            if (skinnedOverlayStruct != null && ArpgUtility.hasString(stylesArpg, key))
                appearanceHandle.setOverlayStyle(
                        layerIndex, skinnedOverlayStruct.findStyle(stylesArpg.get(key).getAsString()));
        }
    }

    private ArpgObjectStruct getBlock(ArpgObjectStruct arpg, String key) {
        return ArpgUtility.hasObject(arpg, key) ? arpg.getAsObject(key) : new ArpgObjectStruct();
    }

    private void restoreFeatures(ArpgObjectStruct featuresArpg, AppearanceHandle appearanceHandle) {
        for (FeatureSlot featureSlot : FeatureSlot.VALUES) {

            String key = ArpgUtility.toEnumName(featureSlot);

            if (!featuresArpg.has(key)) {

                if (featureSlot.isRemovable())
                    appearanceHandle.clearFeature(featureSlot);

                continue;
            }

            String featureName = ArpgUtility.validateString(featuresArpg, key);

            if (featureManager.isFeatureAvailable(featureName))
                appearanceHandle.setFeature(featureManager.getFeatureHandleFromFeatureName(featureName));
        }
    }

    // Inventory \\

    private void restoreInventory(ArpgObjectStruct playerArpg, InventoryHandle inventoryHandle) {

        inventoryHandle.clear();

        if (!ArpgUtility.hasObject(playerArpg, SaveSetting.PLAYER_SAVE_KEY_INVENTORY))
            return;

        ArpgObjectStruct inventoryArpg = playerArpg.getAsObject(SaveSetting.PLAYER_SAVE_KEY_INVENTORY);

        if (ArpgUtility.hasObject(inventoryArpg, SaveSetting.PLAYER_SAVE_KEY_EQUIPMENT))
            restoreEquipment(inventoryArpg.getAsObject(SaveSetting.PLAYER_SAVE_KEY_EQUIPMENT), inventoryHandle);

        if (ArpgUtility.hasArray(inventoryArpg, SaveSetting.PLAYER_SAVE_KEY_HIDDEN))
            restoreHidden(inventoryArpg.getAsArray(SaveSetting.PLAYER_SAVE_KEY_HIDDEN), inventoryHandle);
    }

    private void restoreEquipment(ArpgObjectStruct equipmentArpg, InventoryHandle inventoryHandle) {
        for (EquipmentBoxStruct equipmentBoxStruct : inventoryHandle.getEquipmentBoxes()) {

            String key = equipmentBoxStruct.getBoxName();

            if (!ArpgUtility.hasObject(equipmentArpg, key))
                continue;

            ItemInstance itemInstance = itemArpgBranch.restoreItem(equipmentArpg.getAsObject(key));

            if (itemInstance == null)
                continue;

            if (!inventoryHandle.restore(equipmentBoxStruct, itemInstance))
                errorLog("Saved item '" + itemInstance.getItemDefinitionHandle().getItemName()
                        + "' no longer fits equipment box '" + key + "' and was left out.");
        }
    }

    private void restoreHidden(ArpgArrayStruct hiddenArpg, InventoryHandle inventoryHandle) {
        for (int i = 0; i < hiddenArpg.size(); i++) {

            ArpgElementStruct boxArpg = hiddenArpg.get(i);
            EquipmentBoxStruct equipmentBoxStruct = boxArpg.isValue()
                    ? inventoryHandle.findBox(boxArpg.getAsString())
                    : null;

            if (equipmentBoxStruct != null)
                inventoryHandle.setHidden(equipmentBoxStruct, true);
        }
    }

    // Validation \\

    private boolean isPlayerValid(ArpgObjectStruct playerArpg, EntityInstance playerEntityInstance) {
        return ArpgUtility.hasObject(playerArpg, SaveSetting.PLAYER_SAVE_KEY_LOCATION)
                && ArpgUtility.hasObject(playerArpg, SaveSetting.PLAYER_SAVE_KEY_CHARACTER)
                && isLocationValid(playerArpg.getAsObject(SaveSetting.PLAYER_SAVE_KEY_LOCATION))
                && progressionArpgBranch.isValid(playerArpg)
                && ArpgUtility.hasArray(playerArpg, SaveSetting.PLAYER_SAVE_KEY_NOTEBOOK)
                && isCharacterValid(playerArpg.getAsObject(SaveSetting.PLAYER_SAVE_KEY_CHARACTER),
                        playerEntityInstance);
    }

    private boolean isLocationValid(ArpgObjectStruct locationArpg) {

        if (!ArpgUtility.hasString(locationArpg, SaveSetting.PLAYER_SAVE_KEY_WORLD)
                || !ArpgUtility.hasObject(locationArpg, SaveSetting.PLAYER_SAVE_KEY_CHUNK))
            return false;

        ArpgObjectStruct chunkArpg = locationArpg.getAsObject(SaveSetting.PLAYER_SAVE_KEY_CHUNK);

        String worldName = locationArpg.get(SaveSetting.PLAYER_SAVE_KEY_WORLD).getAsString();

        return universeManager.hasPlanet(worldName) && worldManager.hasPlanetFile(worldName)
                && ArpgUtility.hasNumber(chunkArpg, SaveSetting.PLAYER_SAVE_KEY_X)
                && ArpgUtility.hasNumber(chunkArpg, SaveSetting.PLAYER_SAVE_KEY_Z)
                && isVectorValid(locationArpg, SaveSetting.PLAYER_SAVE_KEY_POSITION);
    }

    private boolean isCharacterValid(ArpgObjectStruct characterArpg, EntityInstance playerEntityInstance) {

        if (!isVectorValid(characterArpg, SaveSetting.PLAYER_SAVE_KEY_SIZE)
                || !ArpgUtility.hasNumber(characterArpg, SaveSetting.PLAYER_SAVE_KEY_WEIGHT))
            return false;

        if (!isVectorPositive(characterArpg.getAsObject(SaveSetting.PLAYER_SAVE_KEY_SIZE))
                || characterArpg.get(SaveSetting.PLAYER_SAVE_KEY_WEIGHT).getAsFloat() <= 0f)
            return false;

        if (!isRaceValid(characterArpg))
            return false;

        RaceData raceData = resolveRace(characterArpg, playerEntityInstance);

        if (!isGenderValid(characterArpg, raceData))
            return false;

        if (!raceData.hasAppearance())
            return !ArpgUtility.hasObject(characterArpg, SaveSetting.PLAYER_SAVE_KEY_APPEARANCE);

        return ArpgUtility.hasObject(characterArpg, SaveSetting.PLAYER_SAVE_KEY_APPEARANCE)
                && isAppearanceValid(characterArpg.getAsObject(SaveSetting.PLAYER_SAVE_KEY_APPEARANCE),
                        raceData.getAppearanceData());
    }

    private boolean isRaceValid(ArpgObjectStruct characterArpg) {

        if (!characterArpg.has(SaveSetting.PLAYER_SAVE_KEY_RACE))
            return true;

        return ArpgUtility.hasString(characterArpg, SaveSetting.PLAYER_SAVE_KEY_RACE)
                && raceManager.hasRace(characterArpg.get(SaveSetting.PLAYER_SAVE_KEY_RACE).getAsString());
    }

    private RaceData resolveRace(ArpgObjectStruct characterArpg, EntityInstance playerEntityInstance) {
        return ArpgUtility.hasString(characterArpg, SaveSetting.PLAYER_SAVE_KEY_RACE)
                ? raceManager
                        .getRaceHandleFromRaceName(characterArpg.get(SaveSetting.PLAYER_SAVE_KEY_RACE).getAsString())
                        .getRaceData()
                : playerEntityInstance.getRaceData();
    }

    private boolean isGenderValid(ArpgObjectStruct characterArpg, RaceData raceData) {

        if (!characterArpg.has(SaveSetting.PLAYER_SAVE_KEY_GENDER))
            return true;

        if (!ArpgUtility.hasString(characterArpg, SaveSetting.PLAYER_SAVE_KEY_GENDER))
            return false;

        String genderName = characterArpg.get(SaveSetting.PLAYER_SAVE_KEY_GENDER).getAsString();

        return genderManager.hasGender(genderName)
                && raceData.allowsGender(genderManager.getGenderIDFromGenderName(genderName));
    }

    private boolean isAppearanceValid(ArpgObjectStruct appearanceArpg, AppearanceData appearanceData) {
        return isVectorValid(appearanceArpg, SaveSetting.PLAYER_SAVE_KEY_HEAD_PROPORTION)
                && isVectorPositive(appearanceArpg.getAsObject(SaveSetting.PLAYER_SAVE_KEY_HEAD_PROPORTION))
                && areColorsValid(getBlock(appearanceArpg, SaveSetting.PLAYER_SAVE_KEY_COLORS))
                && areNumbersValid(getBlock(appearanceArpg, SaveSetting.PLAYER_SAVE_KEY_DETAILS))
                && areNumbersValid(getBlock(appearanceArpg, SaveSetting.PLAYER_SAVE_KEY_SHAPES))
                && ArpgUtility.hasObject(appearanceArpg, SaveSetting.PLAYER_SAVE_KEY_FEATURES)
                && areFeaturesValid(appearanceArpg.getAsObject(SaveSetting.PLAYER_SAVE_KEY_FEATURES), appearanceData);
    }

    private boolean areColorsValid(ArpgObjectStruct colorsArpg) {

        for (String key : colorsArpg.keySet())
            if (!isColorValid(colorsArpg, key))
                return false;

        return true;
    }

    private boolean areNumbersValid(ArpgObjectStruct numbersArpg) {

        for (String key : numbersArpg.keySet())
            if (!ArpgUtility.hasNumber(numbersArpg, key))
                return false;

        return true;
    }

    private boolean areFeaturesValid(ArpgObjectStruct featuresArpg, AppearanceData appearanceData) {

        for (FeatureSlot featureSlot : FeatureSlot.VALUES) {

            String key = ArpgUtility.toEnumName(featureSlot);

            if (featuresArpg.has(key) && !isFeatureValid(featuresArpg, key, featureSlot, appearanceData))
                return false;
        }

        return true;
    }

    private boolean isFeatureValid(
            ArpgObjectStruct featuresArpg,
            String key,
            FeatureSlot featureSlot,
            AppearanceData appearanceData) {

        if (!ArpgUtility.hasString(featuresArpg, key))
            return false;

        String featureName = featuresArpg.get(key).getAsString();

        if (!featureManager.isFeatureAvailable(featureName))
            return false;

        FeatureHandle featureHandle = featureManager.getFeatureHandleFromFeatureName(featureName);

        return featureHandle.getFeatureSlot() == featureSlot && appearanceData.isCompatible(featureHandle);
    }

    private boolean isVectorValid(ArpgObjectStruct arpg, String key) {

        if (!ArpgUtility.hasObject(arpg, key))
            return false;

        ArpgObjectStruct vectorArpg = arpg.getAsObject(key);

        return ArpgUtility.hasNumber(vectorArpg, SaveSetting.PLAYER_SAVE_KEY_X)
                && ArpgUtility.hasNumber(vectorArpg, SaveSetting.PLAYER_SAVE_KEY_Y)
                && ArpgUtility.hasNumber(vectorArpg, SaveSetting.PLAYER_SAVE_KEY_Z);
    }

    private boolean isVectorPositive(ArpgObjectStruct vectorArpg) {
        return vectorArpg.get(SaveSetting.PLAYER_SAVE_KEY_X).getAsFloat() > 0f
                && vectorArpg.get(SaveSetting.PLAYER_SAVE_KEY_Y).getAsFloat() > 0f
                && vectorArpg.get(SaveSetting.PLAYER_SAVE_KEY_Z).getAsFloat() > 0f;
    }

    private boolean isColorValid(ArpgObjectStruct arpg, String key) {

        if (!ArpgUtility.hasObject(arpg, key))
            return false;

        ArpgObjectStruct colorArpg = arpg.getAsObject(key);

        return ArpgUtility.hasNumber(colorArpg, SaveSetting.PLAYER_SAVE_KEY_R)
                && ArpgUtility.hasNumber(colorArpg, SaveSetting.PLAYER_SAVE_KEY_G)
                && ArpgUtility.hasNumber(colorArpg, SaveSetting.PLAYER_SAVE_KEY_B);
    }

    // Utility \\

    private Vector3 parseVector(ArpgObjectStruct arpg, String key) {

        ArpgObjectStruct vectorArpg = ArpgUtility.validateObject(arpg, key);

        return new Vector3(
                ArpgUtility.validateFloat(vectorArpg, SaveSetting.PLAYER_SAVE_KEY_X),
                ArpgUtility.validateFloat(vectorArpg, SaveSetting.PLAYER_SAVE_KEY_Y),
                ArpgUtility.validateFloat(vectorArpg, SaveSetting.PLAYER_SAVE_KEY_Z));
    }
}
