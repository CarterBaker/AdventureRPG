package application.bootstrap.savepipeline.worlditemrecord;

import engine.root.StructPackage;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class WorldItemRecordTableStruct extends StructPackage {

    /*
     * Every item a player changed in one world, by its chunk in canonical
     * axes, and whether anything changed since the table was last written.
     * Guarded by the branch that holds it.
     */

    // Records
    private final Long2ObjectOpenHashMap<ObjectArrayList<WorldItemRecordStruct>> chunk2Records;
    private boolean dirty;

    // Constructor \\

    public WorldItemRecordTableStruct() {

        // Records
        this.chunk2Records = new Long2ObjectOpenHashMap<>();
    }

    // Management \\

    public void add(WorldItemRecordStruct record) {

        ObjectArrayList<WorldItemRecordStruct> records = chunk2Records.get(record.getChunkCoordinate());

        if (records == null) {
            records = new ObjectArrayList<>();
            chunk2Records.put(record.getChunkCoordinate(), records);
        }

        records.add(record);
        this.dirty = true;
    }

    public void remove(WorldItemRecordStruct record) {

        ObjectArrayList<WorldItemRecordStruct> records = chunk2Records.get(record.getChunkCoordinate());

        if (records == null || !records.remove(record))
            return;

        if (records.isEmpty())
            chunk2Records.remove(record.getChunkCoordinate());

        this.dirty = true;
    }

    public void markDirty() {
        this.dirty = true;
    }

    public void clearDirty() {
        this.dirty = false;
    }

    // Accessible \\

    // The record kept of an item at a place in a chunk, of a kind, none when none is
    public WorldItemRecordStruct find(
            long chunkCoordinate,
            long packedPosition,
            int itemID,
            WorldItemRecordKind kind) {

        ObjectArrayList<WorldItemRecordStruct> records = chunk2Records.get(chunkCoordinate);

        if (records == null)
            return null;

        for (int i = 0; i < records.size(); i++)
            if (records.get(i).getKind() == kind && records.get(i).isOf(packedPosition, itemID))
                return records.get(i);

        return null;
    }

    // Every record of a chunk, none when it has none
    public ObjectArrayList<WorldItemRecordStruct> getRecords(long chunkCoordinate) {
        return chunk2Records.get(chunkCoordinate);
    }

    public Long2ObjectOpenHashMap<ObjectArrayList<WorldItemRecordStruct>> getChunk2Records() {
        return chunk2Records;
    }

    public boolean isDirty() {
        return dirty;
    }
}
