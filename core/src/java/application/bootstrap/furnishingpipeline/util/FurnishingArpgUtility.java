package application.bootstrap.furnishingpipeline.util;

import application.bootstrap.furnishingpipeline.FurnishingSetting;
import application.bootstrap.furnishingpipeline.furnishing.FurnishingSlotStruct;
import application.bootstrap.furnishingpipeline.fillingmanager.FillingManager;
import application.bootstrap.furnishingpipeline.furnishingmanager.FurnishingManager;
import application.bootstrap.lootpipeline.LootSetting;
import application.bootstrap.lootpipeline.loottablemanager.LootTableManager;
import application.bootstrap.worldpipeline.WorldSetting;
import engine.root.EngineSetting;
import engine.root.EngineUtility;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public final class FurnishingArpgUtility extends EngineUtility {

    /*
     * The one reader of a furnished owner's places, shared by every builder
     * whose content comes furnished. Each place names the "furnishing" table
     * it draws from, the "corner" of the item's model grid in the owner's
     * sub-voxels, its "spin" in quarter turns about the vertical, the
     * "chance" it is furnished at all, and the optional "loot" table a
     * container drawn there is found filled from, and the optional "filling"
     * the generated world lays on what stands there. Every table is resolved
     * here, so an owner naming an unknown table fails at boot. createSlot()
     * is the one way a place is made, so a place drawn at the drafting table
     * is checked exactly as one read from a file.
     */

    // Slots \\

    public static ObjectArrayList<FurnishingSlotStruct> parseSlots(
            ArpgObjectStruct ownerArpg,
            String key,
            String ownerName,
            FurnishingManager furnishingManager,
            LootTableManager lootTableManager,
            FillingManager fillingManager) {

        ObjectArrayList<FurnishingSlotStruct> slots = new ObjectArrayList<>();

        if (!ArpgUtility.hasArray(ownerArpg, key))
            return slots;

        ArpgArrayStruct slotsArpg = ownerArpg.getAsArray(key);

        for (int i = 0; i < slotsArpg.size(); i++)
            slots.add(parseSlot(slotsArpg.get(i).getAsObject(), ownerName, furnishingManager, lootTableManager,
                    fillingManager));

        return slots;
    }

    private static FurnishingSlotStruct parseSlot(
            ArpgObjectStruct slotArpg,
            String ownerName,
            FurnishingManager furnishingManager,
            LootTableManager lootTableManager,
            FillingManager fillingManager) {

        ArpgArrayStruct cornerArpg = ArpgUtility.validateArray(slotArpg, FurnishingSetting.FURNISHING_KEY_CORNER,
                EngineSetting.AXIS_COUNT);

        return createSlot(
                ownerName,
                ArpgUtility.validateString(slotArpg, FurnishingSetting.FURNISHING_KEY_FURNISHING),
                cornerArpg.get(0).getAsInt(),
                cornerArpg.get(1).getAsInt(),
                cornerArpg.get(EngineSetting.AXIS_Z).getAsInt(),
                ArpgUtility.getInt(slotArpg, FurnishingSetting.FURNISHING_KEY_SPIN, 0),
                ArpgUtility.getFloat(slotArpg, FurnishingSetting.FURNISHING_KEY_CHANCE, 1f),
                ArpgUtility.getString(slotArpg, FurnishingSetting.FURNISHING_KEY_LOOT,
                LootSetting.LOOT_TABLE_NAME_NONE),
                fillingManager.getFillingIDFromFillingName(ArpgUtility.getString(
                        slotArpg, FurnishingSetting.FURNISHING_KEY_FILLING, FurnishingSetting.FILLING_NAME_NONE)),
                furnishingManager,
                lootTableManager);
    }

    public static FurnishingSlotStruct createSlot(
            String ownerName,
            String furnishingName,
            int cornerX,
            int cornerY,
            int cornerZ,
            int spin,
            float chance,
            String lootTableName,
            short fillingID,
            FurnishingManager furnishingManager,
            LootTableManager lootTableManager) {

        if (spin < 0 || spin >= WorldSetting.ENCODED_FACE_SPIN_COUNT)
            throwException("\"" + ownerName + "\" furnishes from '" + furnishingName + "' turned " + spin
                    + " quarter turns, outside 0 to " + (WorldSetting.ENCODED_FACE_SPIN_COUNT - 1) + ".");

        if (chance < 0f || chance > 1f)
            throwException("\"" + ownerName + "\" furnishes from '" + furnishingName
                    + "' with a chance outside 0 to 1.");

        return new FurnishingSlotStruct(
                furnishingName,
                furnishingManager.getFurnishingIDFromFurnishingName(furnishingName),
                cornerX,
                cornerY,
                cornerZ,
                WorldSetting.DEFAULT_BLOCK_ORIENTATION + spin,
                chance,
                lootTableName,
                lootTableName.isEmpty()
                        ? LootSetting.LOOT_TABLE_NONE
                        : lootTableManager.getLootTableIDFromLootTableName(lootTableName),
                fillingID);
    }
}
