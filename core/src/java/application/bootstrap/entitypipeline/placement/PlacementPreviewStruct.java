package application.bootstrap.entitypipeline.placement;

import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import engine.root.EngineSetting;
import engine.root.StructPackage;

public class PlacementPreviewStruct extends StructPackage {

    /*
     * What an entity's action would do where it aims, resolved by the same
     * rules the action itself runs, for the preview drawn over the world: a
     * cell, or one octant of it, a piece is laid in or a blow breaks, given
     * by its chunk and its block in that chunk (y counted from the world's
     * floor), or an item's ghost, given by its chunk and the corner and
     * orientation it would stand at, packed as a placed item's are. Whether
     * the game takes it decides its colour. Reused every frame.
     */

    // Kind
    private PlacementPreviewKind kind;
    private boolean valid;

    // Cell
    private long chunkCoordinate;
    private int blockX;
    private int blockY;
    private int blockZ;
    private int octant;

    // Item
    private ItemDefinitionHandle item;
    private long packedPosition;

    // Constructor \\

    public PlacementPreviewStruct() {
        clear();
    }

    // Management \\

    public void clear() {
        this.kind = PlacementPreviewKind.NONE;
        this.item = null;
    }

    // A cell, or the octant of it given (INDEX_NOT_FOUND for the whole cell), framed as a kind
    public void setCell(
            PlacementPreviewKind kind,
            boolean valid,
            long chunkCoordinate,
            int blockX,
            int blockY,
            int blockZ,
            int octant) {

        this.kind = kind;
        this.valid = valid;
        this.chunkCoordinate = chunkCoordinate;
        this.blockX = blockX;
        this.blockY = blockY;
        this.blockZ = blockZ;
        this.octant = octant;
        this.item = null;
    }

    // An item's ghost cornered and turned as a placed item's packed position gives
    public void setItem(boolean valid, ItemDefinitionHandle item, long chunkCoordinate, long packedPosition) {
        this.kind = PlacementPreviewKind.ITEM;
        this.valid = valid;
        this.item = item;
        this.chunkCoordinate = chunkCoordinate;
        this.packedPosition = packedPosition;
    }

    // Accessible \\

    public PlacementPreviewKind getKind() {
        return kind;
    }

    public boolean isValid() {
        return valid;
    }

    public long getChunkCoordinate() {
        return chunkCoordinate;
    }

    public int getBlockX() {
        return blockX;
    }

    public int getBlockY() {
        return blockY;
    }

    public int getBlockZ() {
        return blockZ;
    }

    public boolean hasOctant() {
        return octant != EngineSetting.INDEX_NOT_FOUND;
    }

    public int getOctant() {
        return octant;
    }

    public ItemDefinitionHandle getItem() {
        return item;
    }

    public long getPackedPosition() {
        return packedPosition;
    }
}
