package application.bootstrap.savepipeline.savemanager;

import java.io.File;

import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.itempipeline.itemdefinitionmanager.ItemDefinitionManager;
import application.bootstrap.itempipeline.itemrotationmanager.ItemRotationBufferSystem;
import application.bootstrap.itempipeline.util.ItemRegistryUtility;
import application.bootstrap.lootpipeline.LootSetting;
import application.bootstrap.savepipeline.worlditemrecord.WorldItemRecordKind;
import application.bootstrap.savepipeline.worlditemrecord.WorldItemRecordStruct;
import application.bootstrap.savepipeline.worlditemrecord.WorldItemRecordTableStruct;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.chunk.ChunkInstance;
import application.bootstrap.worldpipeline.construct.ConstructHandle;
import application.bootstrap.worldpipeline.constructmanager.ConstructManager;
import application.bootstrap.worldpipeline.settlementmanager.SettlementManager;
import application.bootstrap.worldpipeline.subchunk.SubChunkInstance;
import application.bootstrap.worldpipeline.util.BiomeFieldUtility;
import application.bootstrap.worldpipeline.util.ConstructPlacementUtility;
import application.bootstrap.worldpipeline.util.GlobeUtility;
import application.bootstrap.worldpipeline.util.WorldWrapUtility;
import application.bootstrap.worldpipeline.world.GlobeFrameStruct;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.world.WorldPlacementStruct;
import application.bootstrap.worldpipeline.worlditem.WorldItemInstance;
import application.bootstrap.worldpipeline.worlditem.WorldItemOrigin;
import application.bootstrap.worldpipeline.worlditem.WorldItemPaletteHandle;
import application.bootstrap.worldpipeline.worlditem.WorldItemStruct;
import application.bootstrap.worldpipeline.worldmanager.WorldManager;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.mathematics.extras.Coordinate2Long;
import engine.util.mathematics.extras.Coordinate4Long;
import engine.util.registry.RegistryUtility;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.Reference2ObjectMap;
import it.unimi.dsi.fastutil.objects.Reference2ObjectOpenHashMap;

class WorldItemBranch extends BranchPackage {

    /*
     * Every item a player changed in a world, for SaveManager, kept once per
     * world and shared by every character in it; everything else about the
     * world's items is derived again on every load. An item generation stands
     * that a player took is kept as taken and never stood again; one whose
     * real item a player opened, generation's or a household's, is kept as
     * changed, its real item laid back over it; one set down in play is kept
     * whole, until the day someone takes it by formula — never inside a
     * structure of a player's, after WORLD_ITEM_SETTLEMENT_LINGER_DAYS in a
     * settlement, after WORLD_ITEM_WILD_LINGER_DAYS anywhere else. Setting an
     * item back where generation stood it, as it stood, forgets its taking.
     * Records are kept in their chunk's canonical axes, so a globe's turned
     * charts find them again, read from the world's saves on the main thread
     * as the world is first asked about and laid back over every chunk
     * generated on the streaming threads. A real item standing in the world is
     * kept as it is each time the saves are written, and as its chunk is
     * generated again. Every record is changed under the table's lock.
     */

    // Internal
    private SaveManager saveManager;
    private ClockManager clockManager;
    private ItemDefinitionManager itemDefinitionManager;
    private ItemRotationBufferSystem itemRotationBufferSystem;
    private SettlementManager settlementManager;
    private WorldManager worldManager;
    private ConstructManager constructManager;
    private ItemArpgBranch itemArpgBranch;

    // Tables — every world's records read so far, guarded by world2Table
    private Reference2ObjectOpenHashMap<WorldHandle, WorldItemRecordTableStruct> world2Table;

    // Settings
    private int span;

    // Base \\

    @Override
    protected void create() {

        // Tables
        this.world2Table = new Reference2ObjectOpenHashMap<>();

        // Settings
        this.span = EngineSetting.CHUNK_SIZE * EngineSetting.SUB_VOXEL_RESOLUTION;
    }

    @Override
    protected void get() {
        this.saveManager = get(SaveManager.class);
        this.clockManager = get(ClockManager.class);
        this.itemDefinitionManager = get(ItemDefinitionManager.class);
        this.itemRotationBufferSystem = get(ItemRotationBufferSystem.class);
        this.settlementManager = get(SettlementManager.class);
        this.worldManager = get(WorldManager.class);
        this.constructManager = get(ConstructManager.class);
        this.itemArpgBranch = get(ItemArpgBranch.class);
    }

    // Table \\

    // Main thread — a world's records, read from its saves the first time it is asked about, before any of its
    // chunks generate
    void resolve(WorldHandle worldHandle) {
        synchronized (world2Table) {
            if (!world2Table.containsKey(worldHandle))
                world2Table.put(worldHandle, read(worldHandle));
        }
    }

    // Keep \\

    // Main thread — an item set down in play: kept whole until someone takes it, or, set back where generation stood
    // it, its taking forgotten and only what it holds kept
    void keepPlaced(ChunkInstance chunk, WorldItemInstance item) {

        synchronized (world2Table) {

            WorldItemRecordTableStruct table = world2Table.get(chunk.getWorldHandle());

            if (table == null)
                return;

            long chunkCoordinate = toCanonicalChunk(chunk);
            long packedPosition = toCanonical(item.getPackedPosition(), chunk.getFrame().getTurns());
            int itemID = resolveItemID(item.getPackedItem());
            WorldItemRecordStruct taken = table.find(
                    chunkCoordinate, packedPosition, itemID, WorldItemRecordKind.TAKEN);

            if (taken != null) {

                table.remove(taken);
                item.setOrigin(WorldItemOrigin.GENERATED);

                if (item.getItemInstance().hasContainer())
                    keepChanged(table, chunkCoordinate, packedPosition, item);

                return;
            }

            WorldItemRecordStruct placed = new WorldItemRecordStruct(
                    WorldItemRecordKind.PLACED,
                    chunkCoordinate,
                    packedPosition,
                    item.getItemDefinitionHandle().getItemName(),
                    itemID,
                    itemArpgBranch.buildItem(item.getItemInstance()),
                    resolveGoneDay(chunk.getWorldHandle(), chunkCoordinate, packedPosition, item));

            placed.setLive(item.getItemInstance());
            table.add(placed);
        }
    }

    // Main thread — an item a player took up: one generation stood kept as taken, one set down in play forgotten,
    // and what was kept of what either held let go
    void keepTaken(ChunkInstance chunk, WorldItemInstance item) {

        synchronized (world2Table) {

            WorldItemRecordTableStruct table = world2Table.get(chunk.getWorldHandle());

            if (table == null)
                return;

            long chunkCoordinate = toCanonicalChunk(chunk);
            long packedPosition = toCanonical(item.getPackedPosition(), chunk.getFrame().getTurns());
            int itemID = resolveItemID(item.getPackedItem());

            forget(table, chunkCoordinate, packedPosition, itemID, WorldItemRecordKind.CHANGED);
            forget(table, chunkCoordinate, packedPosition, itemID, WorldItemRecordKind.PLACED);

            if (item.getOrigin() == WorldItemOrigin.GENERATED)
                table.add(new WorldItemRecordStruct(
                        WorldItemRecordKind.TAKEN,
                        chunkCoordinate,
                        packedPosition,
                        item.getItemDefinitionHandle().getItemName(),
                        itemID,
                        null,
                        Double.POSITIVE_INFINITY));
        }
    }

    // Main thread — an item whose real item was just made, so a player may change what it holds: kept from the real
    // item standing there from now on
    void keepOpened(ChunkInstance chunk, WorldItemInstance item) {

        synchronized (world2Table) {

            WorldItemRecordTableStruct table = world2Table.get(chunk.getWorldHandle());

            if (table == null)
                return;

            long chunkCoordinate = toCanonicalChunk(chunk);
            long packedPosition = toCanonical(item.getPackedPosition(), chunk.getFrame().getTurns());

            if (item.getOrigin() == WorldItemOrigin.PLACED) {

                WorldItemRecordStruct placed = table.find(
                        chunkCoordinate, packedPosition, resolveItemID(item.getPackedItem()),
                        WorldItemRecordKind.PLACED);

                if (placed != null)
                    placed.setLive(item.getItemInstance());

                return;
            }

            keepChanged(table, chunkCoordinate, packedPosition, item);
        }
    }

    // What an item generation or a household stands holds, kept from its real item standing there
    private void keepChanged(
            WorldItemRecordTableStruct table,
            long chunkCoordinate,
            long packedPosition,
            WorldItemInstance item) {

        int itemID = resolveItemID(item.getPackedItem());
        WorldItemRecordStruct changed = table.find(
                chunkCoordinate, packedPosition, itemID, WorldItemRecordKind.CHANGED);

        if (changed == null) {
            changed = new WorldItemRecordStruct(
                    WorldItemRecordKind.CHANGED,
                    chunkCoordinate,
                    packedPosition,
                    item.getItemDefinitionHandle().getItemName(),
                    itemID,
                    itemArpgBranch.buildItem(item.getItemInstance()),
                    Double.POSITIVE_INFINITY);
            table.add(changed);
        }

        changed.setLive(item.getItemInstance());
    }

    private static void forget(
            WorldItemRecordTableStruct table,
            long chunkCoordinate,
            long packedPosition,
            int itemID,
            WorldItemRecordKind kind) {

        WorldItemRecordStruct record = table.find(chunkCoordinate, packedPosition, itemID, kind);

        if (record != null)
            table.remove(record);
    }

    // Lay Back \\

    // Any thread, under the chunk's lock — every record of a chunk just generated laid back over what generation
    // stood: an item taken left out, an item changed given what it holds, an item placed stood again unless someone
    // has taken it by now, its record then forgotten
    void lay(WorldHandle worldHandle, GlobeFrameStruct frame, SubChunkInstance[] subChunks) {

        long chunkCoordinate = WorldWrapUtility.wrapAroundWorld(worldHandle, frame.getCanonicalCoordinate());
        int turns = frame.getTurns();
        double today = clockManager.getCalendarDay();

        synchronized (world2Table) {

            WorldItemRecordTableStruct table = world2Table.get(worldHandle);
            ObjectArrayList<WorldItemRecordStruct> records = table != null ? table.getRecords(chunkCoordinate) : null;

            if (records == null)
                return;

            for (int i = records.size() - 1; i >= 0; i--) {

                WorldItemRecordStruct record = records.get(i);
                long packedPosition = toLocal(record.getPackedPosition(), turns);
                WorldItemPaletteHandle palette = resolvePalette(subChunks, packedPosition);

                settle(record);

                switch (record.getKind()) {
                    case TAKEN -> removeStruct(palette, packedPosition, record.getItemID());
                    case CHANGED -> keepStruct(palette, packedPosition, record);
                    case PLACED -> {
                        if (record.getGoneDay() <= today)
                            table.remove(record);
                        else
                            palette.addItem(new WorldItemStruct(
                                    packedPosition,
                                    record.getItemID(),
                                    LootSetting.LOOT_TABLE_NONE,
                                    WorldItemOrigin.PLACED,
                                    record.getKept(),
                                    null));
                    }
                }
            }
        }
    }

    // Main thread — what a player left changed in a thing a household stands laid over it as it comes to stand
    void layDerived(ChunkInstance chunk, WorldItemStruct struct) {

        synchronized (world2Table) {

            WorldItemRecordTableStruct table = world2Table.get(chunk.getWorldHandle());

            if (table == null)
                return;

            WorldItemRecordStruct changed = table.find(
                    toCanonicalChunk(chunk),
                    toCanonical(struct.packedPosition, chunk.getFrame().getTurns()),
                    resolveItemID(struct.packedItem),
                    WorldItemRecordKind.CHANGED);

            if (changed == null)
                return;

            settle(changed);
            struct.kept = changed.getKept();
        }
    }

    // A record kept as the real item it was kept from stands now, that item let go
    private void settle(WorldItemRecordStruct record) {

        if (record.getLive() == null)
            return;

        record.setKept(itemArpgBranch.buildItem(record.getLive()));
        record.setLive(null);
    }

    private static WorldItemPaletteHandle resolvePalette(SubChunkInstance[] subChunks, long packedPosition) {
        return subChunks[Coordinate4Long.unpackY(packedPosition) / EngineSetting.SUB_VOXEL_RESOLUTION
                / EngineSetting.CHUNK_SIZE].getWorldItemPaletteHandle();
    }

    private static void removeStruct(WorldItemPaletteHandle palette, long packedPosition, int itemID) {

        WorldItemStruct struct = findStruct(palette, packedPosition, itemID);

        if (struct != null)
            palette.removeItem(struct);
    }

    private static void keepStruct(WorldItemPaletteHandle palette, long packedPosition, WorldItemRecordStruct record) {

        WorldItemStruct struct = findStruct(palette, packedPosition, record.getItemID());

        if (struct != null)
            struct.kept = record.getKept();
    }

    private static WorldItemStruct findStruct(WorldItemPaletteHandle palette, long packedPosition, int itemID) {

        ObjectArrayList<WorldItemStruct> items = palette.getItems();

        for (int i = 0; i < items.size(); i++)
            if (items.get(i).packedPosition == packedPosition && resolveItemID(items.get(i).packedItem) == itemID)
                return items.get(i);

        return null;
    }

    // Linger \\

    // The day someone takes an item set down in play, drawn by its place and name from the day it was set down: never
    // inside a structure of a player's, sooner in a settlement than in the wild
    private double resolveGoneDay(
            WorldHandle worldHandle,
            long chunkCoordinate,
            long packedPosition,
            WorldItemInstance item) {

        long blockX = (long) Coordinate2Long.unpackX(chunkCoordinate) * EngineSetting.CHUNK_SIZE
                + Coordinate4Long.unpackX(packedPosition) / EngineSetting.SUB_VOXEL_RESOLUTION;
        long blockZ = (long) Coordinate2Long.unpackY(chunkCoordinate) * EngineSetting.CHUNK_SIZE
                + Coordinate4Long.unpackZ(packedPosition) / EngineSetting.SUB_VOXEL_RESOLUTION;

        if (isSheltered(worldHandle, blockX, blockZ))
            return Double.POSITIVE_INFINITY;

        float[] linger = settlementManager.isClaimed(worldHandle, blockX, blockZ, 0.0)
                ? WorldSetting.WORLD_ITEM_SETTLEMENT_LINGER_DAYS
                : WorldSetting.WORLD_ITEM_WILD_LINGER_DAYS;
        float roll = BiomeFieldUtility.hash01(BiomeFieldUtility.hashCell(
                chunkCoordinate ^ WorldSetting.WORLD_ITEM_LINGER_SALT
                        ^ RegistryUtility.toNameSeed(item.getItemDefinitionHandle().getItemName()),
                (int) packedPosition,
                (int) (packedPosition >>> Integer.SIZE)));
        double today = clockManager.getCalendarDay();

        return today + linger[0] + roll * (linger[1] - linger[0]);
    }

    // True when a world block lies within the footprint of a structure a player stood
    private boolean isSheltered(WorldHandle worldHandle, long blockX, long blockZ) {

        WorldPlacementStruct[] placements = worldManager.getStructurePlacements(worldHandle);

        for (int i = 0; i < placements.length; i++) {

            WorldPlacementStruct placement = placements[i];
            ConstructHandle construct = constructManager.getConstructHandleFromConstructName(placement.getName());
            int turns = placement.getQuarterTurns();
            long deltaX = WorldWrapUtility.wrappedBlockDeltaX(worldHandle, blockX, placement.getWorldX());
            long deltaZ = WorldWrapUtility.wrappedBlockDeltaZ(worldHandle, blockZ, placement.getWorldZ());

            if (deltaX >= ConstructPlacementUtility.resolveTurnedMinX(construct, turns)
                    && deltaX <= ConstructPlacementUtility.resolveTurnedMaxX(construct, turns)
                    && deltaZ >= ConstructPlacementUtility.resolveTurnedMinZ(construct, turns)
                    && deltaZ <= ConstructPlacementUtility.resolveTurnedMaxZ(construct, turns))
                return true;
        }

        return false;
    }

    // Axes \\

    private long toCanonicalChunk(ChunkInstance chunk) {
        return WorldWrapUtility.wrapAroundWorld(chunk.getWorldHandle(), chunk.getFrame().getCanonicalCoordinate());
    }

    // A packed place and turn in a chunk's own axes turned into its canonical ones, the chart's turns undone
    private long toCanonical(long packedPosition, int turns) {
        return turnPacked(packedPosition, turns);
    }

    // A packed place and turn kept in canonical axes turned into a chunk's own
    private long toLocal(long packedPosition, int turns) {
        return turnPacked(packedPosition, -turns);
    }

    // A packed place turned about its chunk's middle, as a chart turns onto its face, and its turn with it
    private long turnPacked(long packedPosition, int turns) {

        int doubledX = 2 * Coordinate4Long.unpackX(packedPosition) + 1 - span;
        int doubledZ = 2 * Coordinate4Long.unpackZ(packedPosition) + 1 - span;

        return Coordinate4Long.pack(
                (GlobeUtility.turnX(doubledX, doubledZ, turns) + span - 1) / 2,
                Coordinate4Long.unpackY(packedPosition),
                (GlobeUtility.turnZ(doubledX, doubledZ, turns) + span - 1) / 2,
                itemRotationBufferSystem.turnOrientation(Coordinate4Long.unpackW(packedPosition), -turns));
    }

    private static int resolveItemID(int packedItem) {
        return ItemRegistryUtility.toItemID(ItemRegistryUtility.toItemIndex(packedItem));
    }

    // Read \\

    // A world's records as its saves keep them, none when it has none or they cannot be read; a record of an item
    // the game no longer has is passed over
    private WorldItemRecordTableStruct read(WorldHandle worldHandle) {

        WorldItemRecordTableStruct table = new WorldItemRecordTableStruct();
        File file = resolveFile(worldHandle);

        if (!file.isFile())
            return table;

        ArpgObjectStruct itemsArpg = ArpgUtility.tryLoadObject(file);

        if (itemsArpg == null || !ArpgUtility.hasArray(itemsArpg, WorldSetting.WORLD_ITEM_KEY_ITEMS))
            return table;

        ArpgArrayStruct recordsArpg = itemsArpg.getAsArray(WorldSetting.WORLD_ITEM_KEY_ITEMS);

        for (int i = 0; i < recordsArpg.size(); i++)
            if (recordsArpg.get(i).isObject())
                readRecord(recordsArpg.get(i).getAsObject(), table);

        table.clearDirty();

        return table;
    }

    private void readRecord(ArpgObjectStruct recordArpg, WorldItemRecordTableStruct table) {

        String itemName = ArpgUtility.getString(recordArpg, WorldSetting.WORLD_ITEM_KEY_ITEM, null);

        if (itemName == null || !itemDefinitionManager.hasItem(itemName)) {
            errorLog("A world item '" + itemName + "' the saves keep no longer exists and was left out.");
            return;
        }

        table.add(new WorldItemRecordStruct(
                ArpgUtility.getEnum(recordArpg, WorldSetting.WORLD_ITEM_KEY_KIND, WorldItemRecordKind.class,
                        WorldItemRecordKind.TAKEN),
                Coordinate2Long.pack(
                        ArpgUtility.getInt(recordArpg, WorldSetting.WORLD_ITEM_KEY_X, 0),
                        ArpgUtility.getInt(recordArpg, WorldSetting.WORLD_ITEM_KEY_Z, 0)),
                Coordinate4Long.pack(
                        ArpgUtility.getInt(recordArpg, WorldSetting.WORLD_ITEM_KEY_SUB_X, 0),
                        ArpgUtility.getInt(recordArpg, WorldSetting.WORLD_ITEM_KEY_SUB_Y, 0),
                        ArpgUtility.getInt(recordArpg, WorldSetting.WORLD_ITEM_KEY_SUB_Z, 0),
                        ArpgUtility.getInt(recordArpg, WorldSetting.WORLD_ITEM_KEY_TURN, 0)),
                itemName,
                itemDefinitionManager.getItemIDFromItemName(itemName),
                ArpgUtility.hasObject(recordArpg, WorldSetting.WORLD_ITEM_KEY_KEPT)
                        ? recordArpg.getAsObject(WorldSetting.WORLD_ITEM_KEY_KEPT)
                        : null,
                ArpgUtility.hasNumber(recordArpg, WorldSetting.WORLD_ITEM_KEY_GONE)
                        ? recordArpg.get(WorldSetting.WORLD_ITEM_KEY_GONE).getAsDouble()
                        : Double.POSITIVE_INFINITY));
    }

    // Write \\

    // Every world's records, each real item standing in the world kept as it is now, written to its saves; false
    // when any could not be
    boolean flush() {

        boolean written = true;

        synchronized (world2Table) {

            for (Reference2ObjectMap.Entry<WorldHandle, WorldItemRecordTableStruct> entry
                    : world2Table.reference2ObjectEntrySet()) {

                WorldItemRecordTableStruct table = entry.getValue();

                keepLive(table);

                if (!table.isDirty())
                    continue;

                if (write(entry.getKey(), table))
                    table.clearDirty();
                else
                    written = false;
            }
        }

        return written;
    }

    // Every record kept from a real item standing in the world kept as that item is now
    private void keepLive(WorldItemRecordTableStruct table) {

        for (Long2ObjectMap.Entry<ObjectArrayList<WorldItemRecordStruct>> entry
                : table.getChunk2Records().long2ObjectEntrySet()) {

            ObjectArrayList<WorldItemRecordStruct> records = entry.getValue();

            for (int i = 0; i < records.size(); i++) {

                WorldItemRecordStruct record = records.get(i);

                if (record.getLive() == null)
                    continue;

                record.setKept(itemArpgBranch.buildItem(record.getLive()));
                table.markDirty();
            }
        }
    }

    private boolean write(WorldHandle worldHandle, WorldItemRecordTableStruct table) {

        ArpgArrayStruct recordsArpg = new ArpgArrayStruct();

        for (Long2ObjectMap.Entry<ObjectArrayList<WorldItemRecordStruct>> entry
                : table.getChunk2Records().long2ObjectEntrySet()) {

            ObjectArrayList<WorldItemRecordStruct> records = entry.getValue();

            for (int i = 0; i < records.size(); i++)
                recordsArpg.add(buildRecord(records.get(i)));
        }

        ArpgObjectStruct itemsArpg = new ArpgObjectStruct();
        itemsArpg.add(WorldSetting.WORLD_ITEM_KEY_ITEMS, recordsArpg);

        File file = resolveFile(worldHandle);
        file.getParentFile().mkdirs();

        return ArpgUtility.tryWriteObject(file, itemsArpg);
    }

    private static ArpgObjectStruct buildRecord(WorldItemRecordStruct record) {

        long chunkCoordinate = record.getChunkCoordinate();
        long packedPosition = record.getPackedPosition();
        ArpgObjectStruct recordArpg = new ArpgObjectStruct();

        recordArpg.addProperty(WorldSetting.WORLD_ITEM_KEY_KIND, ArpgUtility.toEnumName(record.getKind()));
        recordArpg.addProperty(WorldSetting.WORLD_ITEM_KEY_X, Coordinate2Long.unpackX(chunkCoordinate));
        recordArpg.addProperty(WorldSetting.WORLD_ITEM_KEY_Z, Coordinate2Long.unpackY(chunkCoordinate));
        recordArpg.addProperty(WorldSetting.WORLD_ITEM_KEY_SUB_X, Coordinate4Long.unpackX(packedPosition));
        recordArpg.addProperty(WorldSetting.WORLD_ITEM_KEY_SUB_Y, Coordinate4Long.unpackY(packedPosition));
        recordArpg.addProperty(WorldSetting.WORLD_ITEM_KEY_SUB_Z, Coordinate4Long.unpackZ(packedPosition));
        recordArpg.addProperty(WorldSetting.WORLD_ITEM_KEY_TURN, Coordinate4Long.unpackW(packedPosition));
        recordArpg.addProperty(WorldSetting.WORLD_ITEM_KEY_ITEM, record.getItemName());

        if (record.getKept() != null)
            recordArpg.add(WorldSetting.WORLD_ITEM_KEY_KEPT, record.getKept());

        if (record.getGoneDay() != Double.POSITIVE_INFINITY)
            recordArpg.addProperty(WorldSetting.WORLD_ITEM_KEY_GONE, record.getGoneDay());

        return recordArpg;
    }

    private File resolveFile(WorldHandle worldHandle) {
        return ArpgUtility.resolveFile(
                saveManager.resolveWorldDirectory(worldHandle), EngineSetting.WORLD_SAVE_ITEMS_FILE);
    }
}
