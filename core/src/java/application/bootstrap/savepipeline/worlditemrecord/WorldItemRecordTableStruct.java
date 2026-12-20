package application.bootstrap.savepipeline.worlditemrecord;

import engine.root.StructPackage;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class WorldItemRecordTableStruct extends StructPackage {

    /*
     * Every item a player changed in one world, by its chunk in canonical axes, and whether anything changed since the
     * table was last written. Guarded by the branch that holds it.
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

    public void add(WorldItemRecordStruct worldItemRecordStruct) {

        ObjectArrayList<WorldItemRecordStruct> records = chunk2Records.get(worldItemRecordStruct.getChunkCoordinate());

        if (records == null) {
            records = new ObjectArrayList<>();
            chunk2Records.put(worldItemRecordStruct.getChunkCoordinate(), records);
        }

        records.add(worldItemRecordStruct);
        this.dirty = true;
    }

    public void remove(WorldItemRecordStruct worldItemRecordStruct) {

        ObjectArrayList<WorldItemRecordStruct> records = chunk2Records.get(worldItemRecordStruct.getChunkCoordinate());

        if (records == null || !records.remove(worldItemRecordStruct))
            return;

        if (records.isEmpty())
            chunk2Records.remove(worldItemRecordStruct.getChunkCoordinate());

        this.dirty = true;
    }

    public void markDirty() {
        this.dirty = true;
    }

    public void clearDirty() {
        this.dirty = false;
    }

    // Accessible \\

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
