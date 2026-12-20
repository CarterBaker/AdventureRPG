package application.bootstrap.savepipeline.chunkedit;

import engine.root.StructPackage;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;

public class ChunkEditRegionStruct extends StructPackage {

    /*
     * One region of a world's saved edits, a square of chunks kept in one file as a world's regions are: every edited
     * chunk in it by its canonical coordinate, and whether it changed since it was last written.
     */

    // Chunks
    private final Long2ObjectOpenHashMap<ChunkEditStruct> chunk2Edits;

    // State
    private boolean dirty;

    // Constructor \\

    public ChunkEditRegionStruct() {
        this.chunk2Edits = new Long2ObjectOpenHashMap<>();
    }

    // Management \\

    public ChunkEditStruct resolveEdits(long chunkCoordinate) {

        ChunkEditStruct chunkEditStruct = chunk2Edits.get(chunkCoordinate);

        if (chunkEditStruct == null) {
            chunkEditStruct = new ChunkEditStruct();
            chunk2Edits.put(chunkCoordinate, chunkEditStruct);
        }

        return chunkEditStruct;
    }

    public void markDirty() {
        this.dirty = true;
    }

    public void clearDirty() {
        this.dirty = false;
    }

    // Accessible \\

    public ChunkEditStruct getEdits(long chunkCoordinate) {
        return chunk2Edits.get(chunkCoordinate);
    }

    public Long2ObjectOpenHashMap<ChunkEditStruct> getChunk2Edits() {
        return chunk2Edits;
    }

    public boolean isDirty() {
        return dirty;
    }
}
