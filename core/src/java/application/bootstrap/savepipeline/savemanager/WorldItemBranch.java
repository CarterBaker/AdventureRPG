package application.bootstrap.savepipeline.savemanager;

import java.io.File;

import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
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
     * Every item a player changed in a world, for SaveManager, kept once per world and shared by every character in it;
     * everything else about the world's items is derived again on every load. An item generation stands that a player
     * took is kept as taken and never stood again; one whose real item a player opened, generation's or a household's,
     * is kept as changed, its real item laid back over it; one set down in play is kept whole, until the day someone
     * takes it by formula — never inside a structure of a player's, after WORLD_ITEM_SETTLEMENT_LINGER_DAYS in a
     * settlement, after WORLD_ITEM_WILD_LINGER_DAYS anywhere else. Setting an item back where generation stood it, as
     * it stood, forgets its taking. Records are kept in their chunk's canonical axes, so a globe's turned charts find
     * them again, read from the world's saves on the main thread as the world is first asked about and laid back over
     * every chunk generated on the streaming threads. What a filling laid for a while only is kept as taken just as
     * long, and whatever took its place since is left out where a player set something down or took the furniture away
     * from under it. A real item standing in the world is kept as it is each time the
     * saves are written, and as its chunk is generated again. Every record is changed under the table's lock.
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

    // Tables
    private Reference2ObjectOpenHashMap<WorldHandle, WorldItemRecordTableStruct> world2Table;

    // Settings
    private int span;

    // Internal \\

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

    void resolve(WorldHandle worldHandle) {
        synchronized (world2Table) {
            if (!world2Table.containsKey(worldHandle))
                world2Table.put(worldHandle, read(worldHandle));
        }
    }

    // Keep \\

    void keepPlaced(ChunkInstance chunkInstance, WorldItemInstance worldItemInstance) {
        synchronized (world2Table) {

            WorldItemRecordTableStruct worldItemRecordTableStruct = world2Table.get(chunkInstance.getWorldHandle());

            if (worldItemRecordTableStruct == null)
                return;

            long chunkCoordinate = toCanonicalChunk(chunkInstance);
            long packedPosition =
                    toCanonical(worldItemInstance.getPackedPosition(), chunkInstance.getFrame().getTurns());
            int itemID = resolveItemID(worldItemInstance.getPackedItem());
            WorldItemRecordStruct takenWorldItemRecordStruct = worldItemRecordTableStruct.find(
                    chunkCoordinate, packedPosition, itemID, WorldItemRecordKind.TAKEN);

            if (takenWorldItemRecordStruct != null) {

                worldItemRecordTableStruct.remove(takenWorldItemRecordStruct);
                worldItemInstance.setOrigin(WorldItemOrigin.GENERATED);

                if (worldItemInstance.getItemInstance().hasContainer())
                    keepChanged(worldItemRecordTableStruct, chunkCoordinate, packedPosition, worldItemInstance);

                return;
            }

            WorldItemRecordStruct placedWorldItemRecordStruct = new WorldItemRecordStruct(
                    WorldItemRecordKind.PLACED,
                    chunkCoordinate,
                    packedPosition,
                    worldItemInstance.getItemDefinitionHandle().getItemName(),
                    itemID,
                    itemArpgBranch.buildItem(worldItemInstance.getItemInstance()),
                    resolveGoneDay(chunkInstance.getWorldHandle(), chunkCoordinate, packedPosition, worldItemInstance));

            placedWorldItemRecordStruct.setLive(worldItemInstance.getItemInstance());
            worldItemRecordTableStruct.add(placedWorldItemRecordStruct);
        }
    }

    void keepTaken(ChunkInstance chunkInstance, WorldItemInstance worldItemInstance) {
        synchronized (world2Table) {

            WorldItemRecordTableStruct worldItemRecordTableStruct = world2Table.get(chunkInstance.getWorldHandle());

            if (worldItemRecordTableStruct == null)
                return;

            long chunkCoordinate = toCanonicalChunk(chunkInstance);
            long packedPosition =
                    toCanonical(worldItemInstance.getPackedPosition(), chunkInstance.getFrame().getTurns());
            int itemID = resolveItemID(worldItemInstance.getPackedItem());

            forget(worldItemRecordTableStruct, chunkCoordinate, packedPosition, itemID, WorldItemRecordKind.CHANGED);
            forget(worldItemRecordTableStruct, chunkCoordinate, packedPosition, itemID, WorldItemRecordKind.PLACED);

            if (worldItemInstance.getOrigin() == WorldItemOrigin.GENERATED)
                worldItemRecordTableStruct.add(new WorldItemRecordStruct(
                        WorldItemRecordKind.TAKEN,
                        chunkCoordinate,
                        packedPosition,
                        worldItemInstance.getItemDefinitionHandle().getItemName(),
                        itemID,
                        null,
                        worldItemInstance.getRenewDay()));
        }
    }

    void keepOpened(ChunkInstance chunkInstance, WorldItemInstance worldItemInstance) {
        synchronized (world2Table) {

            WorldItemRecordTableStruct worldItemRecordTableStruct = world2Table.get(chunkInstance.getWorldHandle());

            if (worldItemRecordTableStruct == null)
                return;

            long chunkCoordinate = toCanonicalChunk(chunkInstance);
            long packedPosition =
                    toCanonical(worldItemInstance.getPackedPosition(), chunkInstance.getFrame().getTurns());

            if (worldItemInstance.getOrigin() == WorldItemOrigin.PLACED) {

                WorldItemRecordStruct placedWorldItemRecordStruct = worldItemRecordTableStruct.find(
                        chunkCoordinate, packedPosition, resolveItemID(worldItemInstance.getPackedItem()),
                        WorldItemRecordKind.PLACED);

                if (placedWorldItemRecordStruct != null)
                    placedWorldItemRecordStruct.setLive(worldItemInstance.getItemInstance());

                return;
            }

            keepChanged(worldItemRecordTableStruct, chunkCoordinate, packedPosition, worldItemInstance);
        }
    }

    private void keepChanged(
            WorldItemRecordTableStruct worldItemRecordTableStruct,
            long chunkCoordinate,
            long packedPosition,
            WorldItemInstance worldItemInstance) {

        int itemID = resolveItemID(worldItemInstance.getPackedItem());
        WorldItemRecordStruct changedWorldItemRecordStruct = worldItemRecordTableStruct.find(
                chunkCoordinate, packedPosition, itemID, WorldItemRecordKind.CHANGED);

        if (changedWorldItemRecordStruct == null) {
            changedWorldItemRecordStruct = new WorldItemRecordStruct(
                    WorldItemRecordKind.CHANGED,
                    chunkCoordinate,
                    packedPosition,
                    worldItemInstance.getItemDefinitionHandle().getItemName(),
                    itemID,
                    itemArpgBranch.buildItem(worldItemInstance.getItemInstance()),
                    Double.POSITIVE_INFINITY);
            worldItemRecordTableStruct.add(changedWorldItemRecordStruct);
        }

        changedWorldItemRecordStruct.setLive(worldItemInstance.getItemInstance());
    }

    private static void forget(
            WorldItemRecordTableStruct worldItemRecordTableStruct,
            long chunkCoordinate,
            long packedPosition,
            int itemID,
            WorldItemRecordKind kind) {

        WorldItemRecordStruct worldItemRecordStruct =
                worldItemRecordTableStruct.find(chunkCoordinate, packedPosition, itemID, kind);

        if (worldItemRecordStruct != null)
            worldItemRecordTableStruct.remove(worldItemRecordStruct);
    }

    // Lay Back \\

    void lay(WorldHandle worldHandle, GlobeFrameStruct globeFrameStruct, SubChunkInstance[] subChunks) {

        long chunkCoordinate = WorldWrapUtility.wrapAroundWorld(worldHandle, globeFrameStruct.getCanonicalCoordinate());
        int turns = globeFrameStruct.getTurns();
        double today = clockManager.getCalendarDay();

        synchronized (world2Table) {

            WorldItemRecordTableStruct worldItemRecordTableStruct = world2Table.get(worldHandle);

            if (worldItemRecordTableStruct != null && !worldItemRecordTableStruct.getChunk2Records().isEmpty())
                clearRenewed(worldHandle, worldItemRecordTableStruct, chunkCoordinate, turns, subChunks);

            ObjectArrayList<WorldItemRecordStruct> records =
                    worldItemRecordTableStruct != null ? worldItemRecordTableStruct.getRecords(chunkCoordinate) : null;

            if (records == null)
                return;

            for (int i = records.size() - 1; i >= 0; i--) {

                WorldItemRecordStruct worldItemRecordStruct = records.get(i);
                long packedPosition = toLocal(worldItemRecordStruct.getPackedPosition(), turns);
                WorldItemPaletteHandle worldItemPaletteHandle = resolvePalette(subChunks, packedPosition);

                if (worldItemRecordStruct.getGoneDay() <= today) {
                    worldItemRecordTableStruct.remove(worldItemRecordStruct);
                    continue;
                }

                settle(worldItemRecordStruct);

                switch (worldItemRecordStruct.getKind()) {
                    case TAKEN ->
                            removeStruct(worldItemPaletteHandle, packedPosition, worldItemRecordStruct.getItemID());
                    case CHANGED -> keepStruct(worldItemPaletteHandle, packedPosition, worldItemRecordStruct);
                    case PLACED -> worldItemPaletteHandle.addItem(new WorldItemStruct(
                            packedPosition,
                            worldItemRecordStruct.getItemID(),
                            LootSetting.LOOT_TABLE_NONE,
                            WorldItemOrigin.PLACED,
                            worldItemRecordStruct.getKept(),
                            null));
                }
            }
        }
    }

    boolean isTaken(ChunkInstance chunkInstance, WorldItemStruct worldItemStruct) {
        synchronized (world2Table) {

            WorldItemRecordTableStruct worldItemRecordTableStruct = world2Table.get(chunkInstance.getWorldHandle());
            WorldItemRecordStruct takenWorldItemRecordStruct = worldItemRecordTableStruct == null
                    ? null
                    : worldItemRecordTableStruct.find(
                            toCanonicalChunk(chunkInstance),
                            toCanonical(worldItemStruct.packedPosition, chunkInstance.getFrame().getTurns()),
                            resolveItemID(worldItemStruct.packedItem),
                            WorldItemRecordKind.TAKEN);

            return takenWorldItemRecordStruct != null
                    && takenWorldItemRecordStruct.getGoneDay() > clockManager.getCalendarDay();
        }
    }

    void layDerived(ChunkInstance chunkInstance, WorldItemStruct worldItemStruct) {
        synchronized (world2Table) {

            WorldItemRecordTableStruct worldItemRecordTableStruct = world2Table.get(chunkInstance.getWorldHandle());

            if (worldItemRecordTableStruct == null)
                return;

            WorldItemRecordStruct changedWorldItemRecordStruct = worldItemRecordTableStruct.find(
                    toCanonicalChunk(chunkInstance),
                    toCanonical(worldItemStruct.packedPosition, chunkInstance.getFrame().getTurns()),
                    resolveItemID(worldItemStruct.packedItem),
                    WorldItemRecordKind.CHANGED);

            if (changedWorldItemRecordStruct == null)
                return;

            settle(changedWorldItemRecordStruct);
            worldItemStruct.kept = changedWorldItemRecordStruct.getKept();
        }
    }

    private void settle(WorldItemRecordStruct worldItemRecordStruct) {

        if (worldItemRecordStruct.getLive() == null)
            return;

        worldItemRecordStruct.setKept(itemArpgBranch.buildItem(worldItemRecordStruct.getLive()));
        worldItemRecordStruct.setLive(null);
    }

    private static WorldItemPaletteHandle resolvePalette(SubChunkInstance[] subChunks, long packedPosition) {
        return subChunks[Coordinate4Long.unpackY(packedPosition) / EngineSetting.SUB_VOXEL_RESOLUTION
                / EngineSetting.CHUNK_SIZE].getWorldItemPaletteHandle();
    }

    private static void removeStruct(WorldItemPaletteHandle worldItemPaletteHandle, long packedPosition, int itemID) {

        WorldItemStruct worldItemStruct = findStruct(worldItemPaletteHandle, packedPosition, itemID);

        if (worldItemStruct != null)
            worldItemPaletteHandle.removeItem(worldItemStruct);
    }

    private static void keepStruct(
            WorldItemPaletteHandle worldItemPaletteHandle,
            long packedPosition,
            WorldItemRecordStruct worldItemRecordStruct) {

        WorldItemStruct worldItemStruct =
                findStruct(worldItemPaletteHandle, packedPosition, worldItemRecordStruct.getItemID());

        if (worldItemStruct != null)
            worldItemStruct.kept = worldItemRecordStruct.getKept();
    }

    private static WorldItemStruct findStruct(
            WorldItemPaletteHandle worldItemPaletteHandle,
            long packedPosition,
            int itemID) {

        ObjectArrayList<WorldItemStruct> items = worldItemPaletteHandle.getItems();

        for (int i = 0; i < items.size(); i++)
            if (items.get(i).packedPosition == packedPosition && resolveItemID(items.get(i).packedItem) == itemID)
                return items.get(i);

        return null;
    }

    // Renewed \\

    private void clearRenewed(
            WorldHandle worldHandle,
            WorldItemRecordTableStruct worldItemRecordTableStruct,
            long chunkCoordinate,
            int turns,
            SubChunkInstance[] subChunks) {
        for (int i = 0; i < subChunks.length; i++) {

            WorldItemPaletteHandle worldItemPaletteHandle = subChunks[i].getWorldItemPaletteHandle();
            ObjectArrayList<WorldItemStruct> items = worldItemPaletteHandle.getItems();

            for (int j = items.size() - 1; j >= 0; j--)
                if (items.get(j).renewDay != Double.POSITIVE_INFINITY && isPlaceChanged(
                        worldHandle, worldItemRecordTableStruct, chunkCoordinate,
                        toCanonical(items.get(j).packedPosition, turns), resolveItemID(items.get(j).packedItem)))
                    worldItemPaletteHandle.removeItem(items.get(j));
        }
    }

    private boolean isPlaceChanged(
            WorldHandle worldHandle,
            WorldItemRecordTableStruct worldItemRecordTableStruct,
            long chunkCoordinate,
            long packedPosition,
            int itemID) {

        for (int offsetZ = -1; offsetZ <= 1; offsetZ++)
            for (int offsetX = -1; offsetX <= 1; offsetX++) {

                ObjectArrayList<WorldItemRecordStruct> records = worldItemRecordTableStruct.getRecords(
                        WorldWrapUtility.wrapAroundWorld(
                                worldHandle, Coordinate2Long.add(chunkCoordinate, offsetX, offsetZ)));

                if (records == null)
                    continue;

                for (int i = 0; i < records.size(); i++)
                    if (isChangedBy(records.get(i), offsetX * span, offsetZ * span, packedPosition, itemID))
                        return true;
            }

        return false;
    }

    private boolean isChangedBy(
            WorldItemRecordStruct worldItemRecordStruct,
            int offsetX,
            int offsetZ,
            long packedPosition,
            int itemID) {

        ItemDefinitionHandle itemDefinitionHandle =
                itemDefinitionManager.getItemHandleFromItemID(worldItemRecordStruct.getItemID());
        boolean taken = worldItemRecordStruct.getKind() == WorldItemRecordKind.TAKEN;

        if (worldItemRecordStruct.getKind() == WorldItemRecordKind.CHANGED
                || taken && !itemDefinitionHandle.hasSurfaces())
            return false;

        int headroom = taken ? EngineSetting.SUB_VOXEL_RESOLUTION : 0;
        ItemDefinitionHandle renewedItemDefinitionHandle = itemDefinitionManager.getItemHandleFromItemID(itemID);

        return overlaps(itemDefinitionHandle, worldItemRecordStruct.getPackedPosition(), offsetX,
                renewedItemDefinitionHandle, packedPosition, EngineSetting.AXIS_X, 0)
                && overlaps(itemDefinitionHandle, worldItemRecordStruct.getPackedPosition(), 0,
                renewedItemDefinitionHandle, packedPosition, EngineSetting.AXIS_Y, headroom)
                && overlaps(itemDefinitionHandle, worldItemRecordStruct.getPackedPosition(), offsetZ,
                renewedItemDefinitionHandle, packedPosition, EngineSetting.AXIS_Z, 0);
    }

    private boolean overlaps(
            ItemDefinitionHandle itemDefinitionHandle,
            long packedPosition,
            int offset,
            ItemDefinitionHandle otherItemDefinitionHandle,
            long otherPackedPosition,
            int axis,
            int headroom) {

        int orientation = Coordinate4Long.unpackW(packedPosition);
        int otherOrientation = Coordinate4Long.unpackW(otherPackedPosition);
        int corner = Coordinate4Long.unpack(packedPosition, axis) + offset;
        int otherCorner = Coordinate4Long.unpack(otherPackedPosition, axis);

        return corner + itemRotationBufferSystem.getShapeMin(itemDefinitionHandle.getShape(), orientation, axis)
                <= otherCorner + itemRotationBufferSystem.getShapeMax(
                        otherItemDefinitionHandle.getShape(), otherOrientation, axis)
                && otherCorner + itemRotationBufferSystem.getShapeMin(
                        otherItemDefinitionHandle.getShape(), otherOrientation, axis)
                <= corner + headroom
                        + itemRotationBufferSystem.getShapeMax(itemDefinitionHandle.getShape(), orientation, axis);
    }

    // Linger \\

    private double resolveGoneDay(
            WorldHandle worldHandle,
            long chunkCoordinate,
            long packedPosition,
            WorldItemInstance worldItemInstance) {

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
                        ^ RegistryUtility.toNameSeed(worldItemInstance.getItemDefinitionHandle().getItemName()),
                (int) packedPosition,
                (int) (packedPosition >>> Integer.SIZE)));
        double today = clockManager.getCalendarDay();

        return today + linger[0] + roll * (linger[1] - linger[0]);
    }

    private boolean isSheltered(WorldHandle worldHandle, long blockX, long blockZ) {

        WorldPlacementStruct[] placements = worldManager.getStructurePlacements(worldHandle);

        for (int i = 0; i < placements.length; i++) {

            WorldPlacementStruct worldPlacementStruct = placements[i];
            ConstructHandle constructHandle =
                    constructManager.getConstructHandleFromConstructName(worldPlacementStruct.getName());
            int turns = worldPlacementStruct.getQuarterTurns();
            long deltaX = WorldWrapUtility.wrappedBlockDeltaX(worldHandle, blockX, worldPlacementStruct.getWorldX());
            long deltaZ = WorldWrapUtility.wrappedBlockDeltaZ(worldHandle, blockZ, worldPlacementStruct.getWorldZ());

            if (deltaX >= ConstructPlacementUtility.resolveTurnedMinX(constructHandle, turns)
                    && deltaX <= ConstructPlacementUtility.resolveTurnedMaxX(constructHandle, turns)
                    && deltaZ >= ConstructPlacementUtility.resolveTurnedMinZ(constructHandle, turns)
                    && deltaZ <= ConstructPlacementUtility.resolveTurnedMaxZ(constructHandle, turns))
                return true;
        }

        return false;
    }

    // Axes \\

    private long toCanonicalChunk(ChunkInstance chunkInstance) {
        return WorldWrapUtility
                .wrapAroundWorld(chunkInstance.getWorldHandle(), chunkInstance.getFrame().getCanonicalCoordinate());
    }

    private long toCanonical(long packedPosition, int turns) {
        return turnPacked(packedPosition, turns);
    }

    private long toLocal(long packedPosition, int turns) {
        return turnPacked(packedPosition, -turns);
    }

    private long turnPacked(long packedPosition, int turns) {

        int doubledX = EngineSetting.HALVES_PER_WHOLE * Coordinate4Long.unpackX(packedPosition) + 1 - span;
        int doubledZ = EngineSetting.HALVES_PER_WHOLE * Coordinate4Long.unpackZ(packedPosition) + 1 - span;

        return Coordinate4Long.pack(
                (GlobeUtility.turnX(doubledX, doubledZ, turns) + span - 1) / EngineSetting.HALVES_PER_WHOLE,
                Coordinate4Long.unpackY(packedPosition),
                (GlobeUtility.turnZ(doubledX, doubledZ, turns) + span - 1) / EngineSetting.HALVES_PER_WHOLE,
                itemRotationBufferSystem.turnOrientation(Coordinate4Long.unpackW(packedPosition), -turns));
    }

    private static int resolveItemID(int packedItem) {
        return ItemRegistryUtility.toItemID(ItemRegistryUtility.toItemIndex(packedItem));
    }

    // Read \\

    private WorldItemRecordTableStruct read(WorldHandle worldHandle) {

        WorldItemRecordTableStruct worldItemRecordTableStruct = new WorldItemRecordTableStruct();
        File file = resolveFile(worldHandle);

        if (!file.isFile())
            return worldItemRecordTableStruct;

        ArpgObjectStruct itemsArpg = ArpgUtility.tryLoadObject(file);

        if (itemsArpg == null || !ArpgUtility.hasArray(itemsArpg, WorldSetting.WORLD_ITEM_KEY_ITEMS))
            return worldItemRecordTableStruct;

        ArpgArrayStruct recordsArpg = itemsArpg.getAsArray(WorldSetting.WORLD_ITEM_KEY_ITEMS);

        for (int i = 0; i < recordsArpg.size(); i++)
            if (recordsArpg.get(i).isObject())
                readRecord(recordsArpg.get(i).getAsObject(), worldItemRecordTableStruct);

        worldItemRecordTableStruct.clearDirty();

        return worldItemRecordTableStruct;
    }

    private void readRecord(ArpgObjectStruct recordArpg, WorldItemRecordTableStruct worldItemRecordTableStruct) {

        String itemName = ArpgUtility.getString(recordArpg, WorldSetting.WORLD_ITEM_KEY_ITEM, null);

        if (itemName == null || !itemDefinitionManager.hasItem(itemName)) {
            errorLog("A world item '" + itemName + "' the saves keep no longer exists and was left out.");
            return;
        }

        worldItemRecordTableStruct.add(new WorldItemRecordStruct(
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

    boolean flush() {

        boolean written = true;

        synchronized (world2Table) {

            for (Reference2ObjectMap.Entry<WorldHandle, WorldItemRecordTableStruct> entry
                    : world2Table.reference2ObjectEntrySet()) {

                WorldItemRecordTableStruct worldItemRecordTableStruct = entry.getValue();

                keepLive(worldItemRecordTableStruct);

                if (!worldItemRecordTableStruct.isDirty())
                    continue;

                if (write(entry.getKey(), worldItemRecordTableStruct))
                    worldItemRecordTableStruct.clearDirty();
                else
                    written = false;
            }
        }

        return written;
    }

    private void keepLive(WorldItemRecordTableStruct worldItemRecordTableStruct) {
        for (Long2ObjectMap.Entry<ObjectArrayList<WorldItemRecordStruct>> entry
                : worldItemRecordTableStruct.getChunk2Records().long2ObjectEntrySet()) {

            ObjectArrayList<WorldItemRecordStruct> records = entry.getValue();

            for (int i = 0; i < records.size(); i++) {

                WorldItemRecordStruct worldItemRecordStruct = records.get(i);

                if (worldItemRecordStruct.getLive() == null)
                    continue;

                worldItemRecordStruct.setKept(itemArpgBranch.buildItem(worldItemRecordStruct.getLive()));
                worldItemRecordTableStruct.markDirty();
            }
        }
    }

    private boolean write(WorldHandle worldHandle, WorldItemRecordTableStruct worldItemRecordTableStruct) {

        ArpgArrayStruct recordsArpg = new ArpgArrayStruct();

        for (Long2ObjectMap.Entry<ObjectArrayList<WorldItemRecordStruct>> entry
                : worldItemRecordTableStruct.getChunk2Records().long2ObjectEntrySet()) {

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

    private static ArpgObjectStruct buildRecord(WorldItemRecordStruct worldItemRecordStruct) {

        long chunkCoordinate = worldItemRecordStruct.getChunkCoordinate();
        long packedPosition = worldItemRecordStruct.getPackedPosition();
        ArpgObjectStruct recordArpg = new ArpgObjectStruct();

        recordArpg
                .addProperty(WorldSetting.WORLD_ITEM_KEY_KIND, ArpgUtility.toEnumName(worldItemRecordStruct.getKind()));
        recordArpg.addProperty(WorldSetting.WORLD_ITEM_KEY_X, Coordinate2Long.unpackX(chunkCoordinate));
        recordArpg.addProperty(WorldSetting.WORLD_ITEM_KEY_Z, Coordinate2Long.unpackY(chunkCoordinate));
        recordArpg.addProperty(WorldSetting.WORLD_ITEM_KEY_SUB_X, Coordinate4Long.unpackX(packedPosition));
        recordArpg.addProperty(WorldSetting.WORLD_ITEM_KEY_SUB_Y, Coordinate4Long.unpackY(packedPosition));
        recordArpg.addProperty(WorldSetting.WORLD_ITEM_KEY_SUB_Z, Coordinate4Long.unpackZ(packedPosition));
        recordArpg.addProperty(WorldSetting.WORLD_ITEM_KEY_TURN, Coordinate4Long.unpackW(packedPosition));
        recordArpg.addProperty(WorldSetting.WORLD_ITEM_KEY_ITEM, worldItemRecordStruct.getItemName());

        if (worldItemRecordStruct.getKept() != null)
            recordArpg.add(WorldSetting.WORLD_ITEM_KEY_KEPT, worldItemRecordStruct.getKept());

        if (worldItemRecordStruct.getGoneDay() != Double.POSITIVE_INFINITY)
            recordArpg.addProperty(WorldSetting.WORLD_ITEM_KEY_GONE, worldItemRecordStruct.getGoneDay());

        return recordArpg;
    }

    private File resolveFile(WorldHandle worldHandle) {
        return ArpgUtility.resolveFile(
                saveManager.resolveWorldDirectory(worldHandle), EngineSetting.WORLD_SAVE_ITEMS_FILE);
    }
}
