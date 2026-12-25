package application.bootstrap.lootpipeline.loottablemanager;

import application.bootstrap.itempipeline.container.ContainerInstance;
import application.bootstrap.itempipeline.item.ItemInstance;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import application.bootstrap.itempipeline.itemmanager.ItemManager;
import application.bootstrap.lootpipeline.LootSetting;
import application.bootstrap.lootpipeline.loottable.LootEntryStruct;
import application.bootstrap.lootpipeline.loottable.LootTableHandle;
import application.bootstrap.progressionpipeline.ProgressionSetting;
import application.bootstrap.progressionpipeline.progressionmanager.ProgressionManager;
import application.bootstrap.worldpipeline.util.BiomeFieldUtility;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.mathematics.extras.WeightedTableUtility;
import engine.util.registry.RegistryUtility;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class LootTableManager extends ManagerPackage {

    /*
     * Owns the loot table palette and is the one way loot is drawn. Every
     * table is resolved in awake(), before any vehicle enters the world or any
     * chunk generates. drawLoot() turns one draw of a table — every entry it
     * guarantees, then its rolls — into real items through ItemManager, each
     * salted by the seed it is given and the table's name seed, so the same
     * seed always draws the same loot. Every piece of gear a draw gives is
     * forged through ProgressionManager at the level it is drawn for, its tier
     * tilted by the luck of whoever it is drawn for and the table's bias, and
     * salted from the same seed, so it too comes out the same. fillContainer()
     * packs one draw into a container item at a level drawn from the table's
     * own range, topping up the stacks already inside first, and whatever
     * finds no room is left out. Loot table IDs are assigned in registration
     * order.
     */

    // Internal
    private ItemManager itemManager;
    private ProgressionManager progressionManager;

    // Palette
    private Object2IntOpenHashMap<String> lootTableName2LootTableID;
    private ObjectArrayList<LootTableHandle> lootTableID2LootTableHandle;

    // Scratch
    private ObjectArrayList<ItemInstance> lootScratch;

    // Internal \\

    @Override
    protected void create() {

        // Palette
        this.lootTableName2LootTableID = RegistryUtility.createNameIndex();
        this.lootTableID2LootTableHandle = RegistryUtility.createPalette();

        // Scratch
        this.lootScratch = new ObjectArrayList<>();

        create(LootTableLoader.class);
    }

    @Override
    protected void get() {

        this.itemManager = get(ItemManager.class);
        this.progressionManager = get(ProgressionManager.class);
    }

    @Override
    protected void awake() {
        internalLoader.requestAll();
    }

    // Management \\

    short registerLootTableName(String lootTableName) {
        return (short) RegistryUtility.registerID(
                lootTableName2LootTableID, lootTableID2LootTableHandle, lootTableName,
                EngineSetting.REGISTRY_SHORT_ID_COUNT);
    }

    void addLootTableHandle(LootTableHandle lootTableHandle) {

        short lootTableID = lootTableHandle.getLootTableID();

        if (lootTableID2LootTableHandle.get(lootTableID) != null)
            throwException("Duplicate loot table name: '" + lootTableHandle.getLootTableName()
                    + "' was registered more than once");

        lootTableID2LootTableHandle.set(lootTableID, lootTableHandle);
    }

    // On-Demand \\

    public void request(String lootTableName) {
        ((LootTableLoader) internalLoader).request(lootTableName);
    }

    // Draw \\

    public void drawLoot(short lootTableID, long seed, int level, float luck, ObjectArrayList<ItemInstance> out) {

        LootTableHandle lootTableHandle = getLootTableHandleFromLootTableID(lootTableID);
        int nameSeed = lootTableHandle.getNameSeed();
        int start = out.size();

        addGuaranteed(lootTableHandle.getGuaranteedEntries(), seed, nameSeed, out);

        if (lootTableHandle.hasRolls())
            addRolls(lootTableHandle, seed, nameSeed, out);

        for (int i = start; i < out.size(); i++)
            progressionManager.forgeGear(
                    out.get(i),
                    level,
                    luck,
                    lootTableHandle.getTierBias(),
                    BiomeFieldUtility.hashCell(seed ^ ProgressionSetting.GEAR_FORGE_SALT, i - start, nameSeed));
    }

    private void addGuaranteed(
            LootEntryStruct[] guaranteedEntries,
            long seed,
            int nameSeed,
            ObjectArrayList<ItemInstance> out) {
        for (int i = 0; i < guaranteedEntries.length; i++)
            addEntry(
                    guaranteedEntries[i],
                    BiomeFieldUtility.hashCell(seed ^ LootSetting.LOOT_GUARANTEED_SALT, i, nameSeed),
                    out);
    }

    private void addRolls(
            LootTableHandle lootTableHandle,
            long seed,
            int nameSeed,
            ObjectArrayList<ItemInstance> out) {

        LootEntryStruct[] entries = lootTableHandle.getEntries();
        int rolls = drawCount(
                lootTableHandle.getRollsMin(),
                lootTableHandle.getRollsMax(),
                BiomeFieldUtility.hashCell(seed ^ LootSetting.LOOT_ROLLS_SALT, nameSeed, nameSeed));

        for (int roll = 0; roll < rolls; roll++) {

            long rollSeed = BiomeFieldUtility.hashCell(seed ^ LootSetting.LOOT_ROLL_SALT, roll, nameSeed);
            int index = WeightedTableUtility.pick(
                    lootTableHandle.getCumulativeWeights(),
                    BiomeFieldUtility.hash01(rollSeed));

            if (index < entries.length)
                addEntry(entries[index], rollSeed, out);
        }
    }

    private void addEntry(LootEntryStruct lootEntryStruct, long seed, ObjectArrayList<ItemInstance> out) {

        ItemDefinitionHandle itemDefinitionHandle = lootEntryStruct.getItemDefinitionHandle();
        int stackSize = itemDefinitionHandle.getStackSize();
        int count = drawCount(lootEntryStruct.getCountMin(), lootEntryStruct.getCountMax(),
                seed ^ LootSetting.LOOT_COUNT_SALT);

        for (int remaining = count; remaining > 0; remaining -= stackSize)
            out.add(itemManager.createStack(itemDefinitionHandle, Math.min(remaining, stackSize)));
    }

    public void fillContainer(ItemInstance containerItemInstance, short lootTableID, long seed) {

        if (!containerItemInstance.hasContainer())
            return;

        ContainerInstance containerInstance = containerItemInstance.getContainerInstance();
        LootTableHandle lootTableHandle = getLootTableHandleFromLootTableID(lootTableID);
        int level = drawCount(
                lootTableHandle.getLevelMin(),
                lootTableHandle.getLevelMax(),
                seed ^ LootSetting.LOOT_LEVEL_SALT);

        lootScratch.clear();
        drawLoot(lootTableID, seed, level, 0f, lootScratch);

        for (int i = 0; i < lootScratch.size(); i++) {

            ItemInstance itemInstance = lootScratch.get(i);

            if (!containerInstance.mergeStack(itemInstance))
                containerInstance.autoPlace(itemInstance);
        }

        lootScratch.clear();
    }

    private int drawCount(int min, int max, long seed) {

        int span = max - min + 1;

        return min + Math.min(span - 1, (int) (BiomeFieldUtility.hash01(seed) * span));
    }

    // Accessible \\

    public boolean hasLootTable(String lootTableName) {
        return RegistryUtility.getHandle(
                lootTableName2LootTableID, lootTableID2LootTableHandle, lootTableName) != null;
    }

    public LootTableHandle getLootTableHandleFromLootTableName(String lootTableName) {

        LootTableHandle lootTableHandle = RegistryUtility.getHandle(
                lootTableName2LootTableID, lootTableID2LootTableHandle, lootTableName);

        if (lootTableHandle == null) {
            request(lootTableName);
            lootTableHandle = RegistryUtility.getHandle(
                    lootTableName2LootTableID, lootTableID2LootTableHandle, lootTableName);
        }

        if (lootTableHandle == null)
            throwException("Loot table \"" + lootTableName + "\" was not registered after its on-demand load "
                    + "completed — check for a resource-name/path mismatch in the loot table directory.");

        return lootTableHandle;
    }

    public short getLootTableIDFromLootTableName(String lootTableName) {
        return getLootTableHandleFromLootTableName(lootTableName).getLootTableID();
    }

    public short[] getLootTableIDsFromLootTableNames(ArpgArrayStruct lootTableNamesArray) {

        short[] lootTableIDs = new short[lootTableNamesArray.size()];

        for (int i = 0; i < lootTableIDs.length; i++)
            lootTableIDs[i] = getLootTableIDFromLootTableName(lootTableNamesArray.get(i).getAsString());

        return lootTableIDs;
    }

    public LootTableHandle getLootTableHandleFromLootTableID(short lootTableID) {

        LootTableHandle lootTableHandle = RegistryUtility.getHandle(lootTableID2LootTableHandle, lootTableID);

        if (lootTableHandle == null)
            throwException("No handle registered for loot table ID: " + lootTableID);

        return lootTableHandle;
    }
}
