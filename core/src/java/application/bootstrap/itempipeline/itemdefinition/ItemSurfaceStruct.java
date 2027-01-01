package application.bootstrap.itempipeline.itemdefinition;

import application.bootstrap.itempipeline.ItemSetting;
import engine.root.EngineSetting;
import engine.root.StructPackage;
import engine.util.mathematics.vectors.Vector3Int;

public class ItemSurfaceStruct extends StructPackage {

    /*
     * The empty room over one top or board of a piece of furniture, in its model's own sub-voxels: the corner it
     * starts at, whose height is the first cell clear of the board, and how far it reaches, the kind of place it is,
     * as a board or a seat, which decides what a filling lays there, and whether a shop sets its goods out in it.
     * Whatever is bound with a spine stands on end on a board.
     */

    // Box
    private final int minX;
    private final int minY;
    private final int minZ;
    private final int sizeX;
    private final int sizeY;
    private final int sizeZ;

    // Kind
    private final String kind;
    private final boolean board;
    private final boolean goods;

    // Constructor \\

    public ItemSurfaceStruct(Vector3Int offset, Vector3Int size, String kind, boolean goods) {

        // Box
        this.minX = offset.x;
        this.minY = offset.y;
        this.minZ = offset.z;
        this.sizeX = size.x;
        this.sizeY = size.y;
        this.sizeZ = size.z;

        // Kind
        this.kind = kind;
        this.board = kind.equals(ItemSetting.ITEM_SURFACE_KIND_BOARD);
        this.goods = goods;
    }

    // Accessible \\

    public int getMinX() {
        return minX;
    }

    public int getMinY() {
        return minY;
    }

    public int getMinZ() {
        return minZ;
    }

    public int getSizeX() {
        return sizeX;
    }

    public int getSizeY() {
        return sizeY;
    }

    public int getSizeZ() {
        return sizeZ;
    }

    public int getSize(int axis) {

        if (axis == EngineSetting.AXIS_X)
            return sizeX;

        return axis == EngineSetting.AXIS_Y ? sizeY : sizeZ;
    }

    public int getLengthAxis() {
        return sizeX >= sizeZ ? EngineSetting.AXIS_X : EngineSetting.AXIS_Z;
    }

    public int getDepthAxis() {
        return sizeX >= sizeZ ? EngineSetting.AXIS_Z : EngineSetting.AXIS_X;
    }

    public String getKind() {
        return kind;
    }

    public boolean isBoard() {
        return board;
    }

    public boolean holdsGoods() {
        return goods;
    }
}
