package application.bootstrap.savepipeline.savemanager;

import application.bootstrap.entitypipeline.appearance.AppearanceData;
import application.bootstrap.entitypipeline.appearance.AppearanceHandle;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.feature.FeatureHandle;
import application.bootstrap.entitypipeline.feature.FeatureSlot;
import application.bootstrap.entitypipeline.featuremanager.FeatureManager;
import application.bootstrap.entitypipeline.inventory.EquipmentSlot;
import application.bootstrap.entitypipeline.inventory.InventoryHandle;
import application.bootstrap.entitypipeline.race.RaceData;
import application.bootstrap.entitypipeline.race.RaceGenderStruct;
import application.bootstrap.entitypipeline.racemanager.RaceManager;
import application.bootstrap.geometrypipeline.skinnedbuffer.SkinnedColor;
import application.bootstrap.geometrypipeline.skinnedbuffer.SkinnedDetail;
import application.bootstrap.geometrypipeline.skinnedbuffer.SkinnedOverlay;
import application.bootstrap.geometrypipeline.skinnedbuffer.SkinnedOverlayStruct;
import application.bootstrap.itempipeline.container.ContainerInstance;
import application.bootstrap.itempipeline.item.ItemInstance;
import application.bootstrap.itempipeline.itemdefinitionmanager.ItemDefinitionManager;
import application.bootstrap.itempipeline.itemmanager.ItemManager;
import application.bootstrap.progressionpipeline.gendermanager.GenderManager;
import application.bootstrap.progressionpipeline.progressionmanager.ProgressionManager;
import application.bootstrap.worldpipeline.awaylife.AwayLifeRecordStruct;
import application.bootstrap.worldpipeline.util.WorldPlacementArpgUtility;
import application.bootstrap.worldpipeline.util.WorldWrapUtility;
import application.bootstrap.worldpipeline.world.WorldPlacementStruct;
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
     * fully validated first, so a stale one changes nothing; the location is
     * wrapped into world bounds; inventory restores leniently, logging and
     * skipping items that no longer exist or fit. The race and gender a save
     * names are taken on first, so the appearance restores onto their model;
     * a save older than them keeps the being's own. The discoveries a save
     * holds replace the being's, each recorded through ProgressionManager as
     * it was first found; a save older than them leaves none. The away life a
     * save holds is read into the record given; a save older than it leaves
     * a character never yet seen, which makes nothing of the time before. A
     * look — a character and inventory without a place — restores onto any
     * being the same way.
     */

    // Internal
    private FeatureManager featureManager;
    private ItemDefinitionManager itemDefinitionManager;
    private ItemManager itemManager;
    private RaceManager raceManager;
    private GenderManager genderManager;
    private WorldStreamManager worldStreamManager;
    private ProgressionManager progressionManager;

    // Base \\

    @Override
    protected void get() {
        this.featureManager = get(FeatureManager.class);
        this.itemDefinitionManager = get(ItemDefinitionManager.class);
        this.itemManager = get(ItemManager.class);
        this.raceManager = get(RaceManager.class);
        this.genderManager = get(GenderManager.class);
        this.worldStreamManager = get(WorldStreamManager.class);
        this.progressionManager = get(ProgressionManager.class);
    }

    // Management \\

    boolean restore(ArpgObjectStruct playerArpg, EntityInstance player, AwayLifeRecordStruct awayLife) {

        if (!isPlayerValid(playerArpg, player))
            return false;

        restoreLocation(ArpgUtility.validateObject(playerArpg, "location"), player);
        restoreCharacter(ArpgUtility.validateObject(playerArpg, "character"), player);
        restoreInventory(playerArpg, player.getInventoryHandle());
        restoreDiscoveries(playerArpg, player);
        restoreAwayLife(playerArpg, player, awayLife);

        return true;
    }

    boolean restoreLook(ArpgObjectStruct lookArpg, EntityInstance entity) {

        if (!ArpgUtility.hasObject(lookArpg, "character")
                || !isCharacterValid(lookArpg.getAsObject("character"), entity))
            return false;

        restoreCharacter(lookArpg.getAsObject("character"), entity);
        restoreInventory(lookArpg, entity.getInventoryHandle());

        return true;
    }

    // Location \\

    private void restoreLocation(ArpgObjectStruct locationArpg, EntityInstance player) {

        ArpgObjectStruct chunkArpg = ArpgUtility.validateObject(locationArpg, "chunk");
        long chunkCoordinate = Coordinate2Long.pack(
                ArpgUtility.validateInt(chunkArpg, "x"),
                ArpgUtility.validateInt(chunkArpg, "z"));

        player.setLocation(
                WorldWrapUtility.wrapAroundChunk(parseVector(locationArpg, "position")),
                WorldWrapUtility.wrapAroundWorld(player.getWorldHandle(), chunkCoordinate));
        worldStreamManager.restartChartFor(player);
    }

    // Discoveries \\

    private void restoreDiscoveries(ArpgObjectStruct playerArpg, EntityInstance player) {

        progressionManager.clearDiscoveries(player);

        if (!ArpgUtility.hasArray(playerArpg, "discoveries"))
            return;

        ArpgArrayStruct discoveriesArpg = playerArpg.getAsArray("discoveries");

        for (int i = 0; i < discoveriesArpg.size(); i++)
            progressionManager.discover(player, discoveriesArpg.get(i).getAsString());
    }

    // Away Life \\

    private void restoreAwayLife(ArpgObjectStruct playerArpg, EntityInstance player, AwayLifeRecordStruct awayLife) {

        awayLife.reset();

        if (!ArpgUtility.hasObject(playerArpg, "away"))
            return;

        ArpgObjectStruct awayArpg = playerArpg.getAsObject("away");

        if (!ArpgUtility.hasNumber(awayArpg, "seen_day"))
            return;

        awayLife.restore(
                awayArpg.get("seen_day").getAsDouble(),
                ArpgUtility.hasNumber(awayArpg, "began_day") ? awayArpg.get("began_day").getAsDouble() : Double.NaN,
                ArpgUtility.hasNumber(awayArpg, "days_lived") ? awayArpg.get("days_lived").getAsDouble() : 0.0,
                ArpgUtility.getInt(awayArpg, "stages", 0));

        ObjectArrayList<WorldPlacementStruct> structures = WorldPlacementArpgUtility.parsePlacements(
                awayArpg, player.getWorldHandle().getWorldName());

        for (int i = 0; i < structures.size(); i++)
            awayLife.addStructure(structures.get(i));
    }

    // Character \\

    private void restoreCharacter(ArpgObjectStruct characterArpg, EntityInstance player) {

        player.setRaceData(resolveRace(characterArpg, player));

        if (ArpgUtility.hasString(characterArpg, "gender"))
            player.setGenderID(genderManager.getGenderIDFromGenderName(characterArpg.get("gender").getAsString()));

        player.setSize(parseVector(characterArpg, "size"));
        player.setWeight(ArpgUtility.validateFloat(characterArpg, "weight"));

        if (player.hasAppearance())
            restoreAppearance(
                    ArpgUtility.validateObject(characterArpg, "appearance"),
                    player.getAppearanceHandle(),
                    player.getRaceData().getAppearanceData(),
                    player.getRaceGender());
    }

    // Every color, amount and shape the save holds; anything it leaves out keeps the template's default
    private void restoreAppearance(
            ArpgObjectStruct appearanceArpg,
            AppearanceHandle appearanceHandle,
            AppearanceData appearanceData,
            RaceGenderStruct raceGender) {

        Vector3 headProportion = parseVector(appearanceArpg, "head_proportion");
        ArpgObjectStruct colorsArpg = getBlock(appearanceArpg, "colors");
        ArpgObjectStruct detailsArpg = getBlock(appearanceArpg, "details");
        ArpgObjectStruct shapesArpg = getBlock(appearanceArpg, "shapes");

        appearanceHandle.resetToDefaults();

        for (SkinnedColor skinnedColor : SkinnedColor.VALUES) {

            String key = ArpgUtility.toEnumName(skinnedColor);

            if (!colorsArpg.has(key))
                continue;

            ArpgObjectStruct colorArpg = colorsArpg.getAsObject(key);
            appearanceHandle.setColor(
                    skinnedColor,
                    ArpgUtility.validateFloat(colorArpg, "r"),
                    ArpgUtility.validateFloat(colorArpg, "g"),
                    ArpgUtility.validateFloat(colorArpg, "b"));
        }

        for (SkinnedDetail skinnedDetail : SkinnedDetail.VALUES) {

            String key = ArpgUtility.toEnumName(skinnedDetail);

            if (detailsArpg.has(key))
                appearanceHandle.setDetail(skinnedDetail, ArpgUtility.validateFloat(detailsArpg, key));
        }

        for (String shapeName : shapesArpg.keySet()) {

            int shapeIndex = appearanceData.findShape(shapeName);

            if (shapeIndex != EngineSetting.INDEX_NOT_FOUND)
                appearanceHandle.setShapeValue(shapeIndex, ArpgUtility.validateFloat(shapesArpg, shapeName));
        }

        appearanceHandle.setHeadProportion(headProportion.x, headProportion.y, headProportion.z);

        restoreFeatures(ArpgUtility.validateObject(appearanceArpg, "features"), appearanceHandle);
        restoreOverlayStyles(getBlock(appearanceArpg, "overlay_styles"), appearanceHandle, raceGender);
        restoreFeatureVariants(getBlock(appearanceArpg, "feature_variants"), appearanceHandle);
    }

    // A variant the save names that the worn feature no longer offers leaves the feature in its default
    private void restoreFeatureVariants(ArpgObjectStruct variantsArpg, AppearanceHandle appearanceHandle) {

        for (FeatureSlot featureSlot : FeatureSlot.VALUES) {

            String key = ArpgUtility.toEnumName(featureSlot);

            if (appearanceHandle.hasFeature(featureSlot) && appearanceHandle.getFeature(featureSlot).hasVariants()
                    && ArpgUtility.hasString(variantsArpg, key))
                appearanceHandle.setFeatureVariant(featureSlot, appearanceHandle.getFeature(featureSlot)
                        .getVariants().find(variantsArpg.get(key).getAsString()));
        }
    }

    // A style the save names that the gender's model no longer offers leaves the overlay in its default
    private void restoreOverlayStyles(
            ArpgObjectStruct stylesArpg,
            AppearanceHandle appearanceHandle,
            RaceGenderStruct raceGender) {

        for (SkinnedOverlay skinnedOverlay : SkinnedOverlay.VALUES) {

            String key = ArpgUtility.toEnumName(skinnedOverlay);
            SkinnedOverlayStruct overlay = raceGender.getOverlay(skinnedOverlay);

            if (overlay != null && ArpgUtility.hasString(stylesArpg, key))
                appearanceHandle.setOverlayStyle(skinnedOverlay, overlay.findStyle(stylesArpg.get(key).getAsString()));
        }
    }

    private ArpgObjectStruct getBlock(ArpgObjectStruct arpg, String key) {
        return ArpgUtility.hasObject(arpg, key) ? arpg.getAsObject(key) : new ArpgObjectStruct();
    }

    // A feature a save names that no longer exists leaves the slot as the gender starts it; a slot the save leaves
    // bare stays bare where the player may bare it, and keeps its start otherwise, so a save written before a slot
    // existed takes the gender's eyes and teeth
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

        if (!ArpgUtility.hasObject(playerArpg, "inventory"))
            return;

        ArpgObjectStruct inventoryArpg = playerArpg.getAsObject("inventory");

        if (ArpgUtility.hasObject(inventoryArpg, "equipment"))
            restoreEquipment(inventoryArpg.getAsObject("equipment"), inventoryHandle);

        if (ArpgUtility.hasArray(inventoryArpg, "hidden"))
            restoreHidden(inventoryArpg.getAsArray("hidden"), inventoryHandle);
    }

    private void restoreEquipment(ArpgObjectStruct equipmentArpg, InventoryHandle inventoryHandle) {

        for (EquipmentSlot equipmentSlot : EquipmentSlot.VALUES) {

            String key = ArpgUtility.toEnumName(equipmentSlot);

            if (!ArpgUtility.hasObject(equipmentArpg, key))
                continue;

            ItemInstance itemInstance = restoreItem(equipmentArpg.getAsObject(key));

            if (itemInstance == null)
                continue;

            if (inventoryHandle.canEquip(equipmentSlot, itemInstance))
                inventoryHandle.equip(equipmentSlot, itemInstance);
            else
                errorLog("Saved item '" + itemInstance.getItemDefinitionHandle().getItemName()
                        + "' no longer fits equipment slot '" + key + "' and was left out.");
        }
    }

    private void restoreHidden(ArpgArrayStruct hiddenArpg, InventoryHandle inventoryHandle) {

        for (int i = 0; i < hiddenArpg.size(); i++) {

            ArpgElementStruct slotArpg = hiddenArpg.get(i);

            for (EquipmentSlot equipmentSlot : EquipmentSlot.VALUES)
                if (slotArpg.isValue()
                        && ArpgUtility.toEnumName(equipmentSlot).equals(slotArpg.getAsString()))
                    inventoryHandle.setHidden(equipmentSlot, true);
        }
    }

    private ItemInstance restoreItem(ArpgObjectStruct itemArpg) {

        if (!ArpgUtility.hasString(itemArpg, "item"))
            return null;

        String itemName = itemArpg.get("item").getAsString();

        if (!itemDefinitionManager.hasItem(itemName)) {
            errorLog("Saved item '" + itemName + "' no longer exists and was left out.");
            return null;
        }

        ItemInstance itemInstance = itemManager.createItem(itemName);

        if (ArpgUtility.hasNumber(itemArpg, "count"))
            itemInstance.setStackCount(Math.clamp(
                    itemArpg.get("count").getAsInt(), 1, itemInstance.getItemDefinitionHandle().getStackSize()));

        if (itemInstance.hasContainer() && ArpgUtility.hasArray(itemArpg, "contents"))
            restoreContents(itemArpg.getAsArray("contents"), itemInstance.getContainerInstance());

        return itemInstance;
    }

    private void restoreContents(ArpgArrayStruct contentsArpg, ContainerInstance containerInstance) {

        for (int i = 0; i < contentsArpg.size(); i++) {

            if (!contentsArpg.get(i).isObject())
                continue;

            ArpgObjectStruct slotArpg = contentsArpg.get(i).getAsObject();
            ItemInstance itemInstance = restoreItem(slotArpg);

            if (itemInstance == null)
                continue;

            if (isPlacementValid(slotArpg, itemInstance, containerInstance)) {
                containerInstance.place(
                        itemInstance,
                        slotArpg.get("x").getAsInt(),
                        slotArpg.get("y").getAsInt(),
                        slotArpg.get("z").getAsInt(),
                        slotArpg.get("rotation").getAsInt());
                continue;
            }

            if (containerInstance.autoPlace(itemInstance) == null)
                errorLog("Saved item '" + itemInstance.getItemDefinitionHandle().getItemName()
                        + "' no longer fits its container and was left out.");
        }
    }

    private boolean isPlacementValid(
            ArpgObjectStruct slotArpg,
            ItemInstance itemInstance,
            ContainerInstance containerInstance) {
        return ArpgUtility.hasNumber(slotArpg, "x")
                && ArpgUtility.hasNumber(slotArpg, "y")
                && ArpgUtility.hasNumber(slotArpg, "z")
                && ArpgUtility.hasNumber(slotArpg, "rotation")
                && containerInstance.accepts(itemInstance)
                && containerInstance.fits(
                        itemInstance,
                        slotArpg.get("x").getAsInt(),
                        slotArpg.get("y").getAsInt(),
                        slotArpg.get("z").getAsInt(),
                        slotArpg.get("rotation").getAsInt());
    }

    // Utility \\

    private Vector3 parseVector(ArpgObjectStruct arpg, String key) {

        ArpgObjectStruct vectorArpg = ArpgUtility.validateObject(arpg, key);

        return new Vector3(
                ArpgUtility.validateFloat(vectorArpg, "x"),
                ArpgUtility.validateFloat(vectorArpg, "y"),
                ArpgUtility.validateFloat(vectorArpg, "z"));
    }

    // Validation \\

    private boolean isPlayerValid(ArpgObjectStruct playerArpg, EntityInstance player) {
        return ArpgUtility.hasObject(playerArpg, "location")
                && ArpgUtility.hasObject(playerArpg, "character")
                && isLocationValid(playerArpg.getAsObject("location"), player)
                && isCharacterValid(playerArpg.getAsObject("character"), player);
    }

    private boolean isLocationValid(ArpgObjectStruct locationArpg, EntityInstance player) {

        if (!ArpgUtility.hasString(locationArpg, "world") || !ArpgUtility.hasObject(locationArpg, "chunk"))
            return false;

        ArpgObjectStruct chunkArpg = locationArpg.getAsObject("chunk");

        return locationArpg.get("world").getAsString().equals(player.getWorldHandle().getWorldName())
                && ArpgUtility.hasNumber(chunkArpg, "x")
                && ArpgUtility.hasNumber(chunkArpg, "z")
                && isVectorValid(locationArpg, "position");
    }

    private boolean isCharacterValid(ArpgObjectStruct characterArpg, EntityInstance player) {

        if (!isVectorValid(characterArpg, "size") || !ArpgUtility.hasNumber(characterArpg, "weight"))
            return false;

        if (!isVectorPositive(characterArpg.getAsObject("size")) || characterArpg.get("weight").getAsFloat() <= 0f)
            return false;

        if (!isRaceValid(characterArpg))
            return false;

        RaceData raceData = resolveRace(characterArpg, player);

        if (!isGenderValid(characterArpg, raceData))
            return false;

        if (!raceData.hasAppearance())
            return !ArpgUtility.hasObject(characterArpg, "appearance");

        return ArpgUtility.hasObject(characterArpg, "appearance")
                && isAppearanceValid(characterArpg.getAsObject("appearance"), raceData.getAppearanceData());
    }

    // A race the save names must still exist; a save naming none is of the being's own race
    private boolean isRaceValid(ArpgObjectStruct characterArpg) {

        if (!characterArpg.has("race"))
            return true;

        return ArpgUtility.hasString(characterArpg, "race")
                && raceManager.hasRace(characterArpg.get("race").getAsString());
    }

    private RaceData resolveRace(ArpgObjectStruct characterArpg, EntityInstance player) {
        return ArpgUtility.hasString(characterArpg, "race")
                ? raceManager.getRaceHandleFromRaceName(characterArpg.get("race").getAsString()).getRaceData()
                : player.getRaceData();
    }

    // A gender the save names must be one the race still allows; a save naming none takes the race's default
    private boolean isGenderValid(ArpgObjectStruct characterArpg, RaceData raceData) {

        if (!characterArpg.has("gender"))
            return true;

        if (!ArpgUtility.hasString(characterArpg, "gender"))
            return false;

        String genderName = characterArpg.get("gender").getAsString();

        return genderManager.hasGender(genderName)
                && raceData.allowsGender(genderManager.getGenderIDFromGenderName(genderName));
    }

    // A save's appearance block is valid when every entry it holds is well formed; entries it leaves out, or names the
    // template no longer has, fall back to the template
    private boolean isAppearanceValid(ArpgObjectStruct appearanceArpg, AppearanceData appearanceData) {
        return isVectorValid(appearanceArpg, "head_proportion")
                && isVectorPositive(appearanceArpg.getAsObject("head_proportion"))
                && areColorsValid(getBlock(appearanceArpg, "colors"))
                && areNumbersValid(getBlock(appearanceArpg, "details"))
                && areNumbersValid(getBlock(appearanceArpg, "shapes"))
                && ArpgUtility.hasObject(appearanceArpg, "features")
                && areFeaturesValid(appearanceArpg.getAsObject("features"), appearanceData);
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

        return ArpgUtility.hasNumber(vectorArpg, "x")
                && ArpgUtility.hasNumber(vectorArpg, "y")
                && ArpgUtility.hasNumber(vectorArpg, "z");
    }

    private boolean isVectorPositive(ArpgObjectStruct vectorArpg) {
        return vectorArpg.get("x").getAsFloat() > 0f
                && vectorArpg.get("y").getAsFloat() > 0f
                && vectorArpg.get("z").getAsFloat() > 0f;
    }

    private boolean isColorValid(ArpgObjectStruct arpg, String key) {

        if (!ArpgUtility.hasObject(arpg, key))
            return false;

        ArpgObjectStruct colorArpg = arpg.getAsObject(key);

        return ArpgUtility.hasNumber(colorArpg, "r")
                && ArpgUtility.hasNumber(colorArpg, "g")
                && ArpgUtility.hasNumber(colorArpg, "b");
    }
}