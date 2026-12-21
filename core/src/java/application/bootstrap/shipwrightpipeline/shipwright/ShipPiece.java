package application.bootstrap.shipwrightpipeline.shipwright;

import application.bootstrap.shipwrightpipeline.ShipwrightSetting;
import application.bootstrap.vehiclepipeline.vehicle.VehiclePartRole;

public enum ShipPiece {

    /*
     * What one octant of a ship drawn at the drafting table is built as. Every piece is laid in the octant grid and
     * merged into as few boxes as its octants allow, then becomes one vehicle part of its own role and texture, named
     * for it, in this order. The planking a hull is shelled in, its bottom, the weather deck that caps it and the
     * bulwarks round every open deck all keep the sea out, so every layer of the hull stays sealed however its decks
     * flare or narrow; floors, walls, stairs, rails and railings are what is walked on and built against. A lip and a
     * gun platform fill only the bottom of their octant, a sill stepped over and a bed a cannon stands on; rails are
     * built as posts under a handrail and window glass as panes reaching to every wall beside them, rather than merged
     * whole (ShipPieceShape). Spars, canvas, rope and fittings rise above the hull's grid and are built as boxes of
     * their own.
     */

    HULL(ShipwrightSetting.SHIP_PART_HULL, VehiclePartRole.HULL, ShipwrightSetting.SHIP_TEXTURE_HULL, false,
            ShipwrightSetting.SHIP_OCTANT_SUB_VOXELS, ShipPieceShape.BLOCKS),
    BOTTOM(ShipwrightSetting.SHIP_PART_BOTTOM, VehiclePartRole.HULL, ShipwrightSetting.SHIP_TEXTURE_DECK, true,
            ShipwrightSetting.SHIP_OCTANT_SUB_VOXELS, ShipPieceShape.BLOCKS),
    WEATHER_DECK(ShipwrightSetting.SHIP_PART_WEATHER_DECK, VehiclePartRole.HULL, ShipwrightSetting.SHIP_TEXTURE_DECK,
    true,
            ShipwrightSetting.SHIP_OCTANT_SUB_VOXELS, ShipPieceShape.BLOCKS),
    BULWARK(ShipwrightSetting.SHIP_PART_BULWARK, VehiclePartRole.HULL, ShipwrightSetting.SHIP_TEXTURE_HULL, false,
            ShipwrightSetting.SHIP_OCTANT_SUB_VOXELS, ShipPieceShape.BLOCKS),
    DECKS(ShipwrightSetting.SHIP_PART_DECKS, VehiclePartRole.DECK, ShipwrightSetting.SHIP_TEXTURE_DECK, true,
            ShipwrightSetting.SHIP_OCTANT_SUB_VOXELS, ShipPieceShape.BLOCKS),
    WALLS(ShipwrightSetting.SHIP_PART_WALLS, VehiclePartRole.STRUCTURE, ShipwrightSetting.SHIP_TEXTURE_HULL, false,
            ShipwrightSetting.SHIP_OCTANT_SUB_VOXELS, ShipPieceShape.BLOCKS),
    STAIRS(ShipwrightSetting.SHIP_PART_STAIRS, VehiclePartRole.STRUCTURE, ShipwrightSetting.SHIP_TEXTURE_DECK, false,
            ShipwrightSetting.SHIP_OCTANT_SUB_VOXELS, ShipPieceShape.BLOCKS),
    RAILS(ShipwrightSetting.SHIP_PART_RAILS, VehiclePartRole.STRUCTURE, ShipwrightSetting.SHIP_TEXTURE_HULL, false,
            ShipwrightSetting.SHIP_OCTANT_SUB_VOXELS, ShipPieceShape.RAILING),
    LIPS(ShipwrightSetting.SHIP_PART_LIPS, VehiclePartRole.STRUCTURE, ShipwrightSetting.SHIP_TEXTURE_HULL, false,
            ShipwrightSetting.SHIP_LIP_SUB_VOXELS, ShipPieceShape.BLOCKS),
    PLATFORMS(ShipwrightSetting.SHIP_PART_GUN_PLATFORMS, VehiclePartRole.STRUCTURE, ShipwrightSetting.SHIP_TEXTURE_WALL,
            false, ShipwrightSetting.SHIP_GUN_PLATFORM_SUB_VOXELS, ShipPieceShape.BLOCKS),
    PANES(ShipwrightSetting.SHIP_PART_GLASS, VehiclePartRole.HULL, ShipwrightSetting.SHIP_TEXTURE_GLASS, false,
            ShipwrightSetting.SHIP_OCTANT_SUB_VOXELS, ShipPieceShape.PANE);

    // Values
    public static final ShipPiece[] VALUES = values();

    // Identity
    private final String partName;
    private final VehiclePartRole role;
    private final String textureName;
    private final boolean floor;

    // Height
    private final int height;
    private final ShipPieceShape shape;

    // Constructor \\

    ShipPiece(
            String partName,
            VehiclePartRole role,
            String textureName,
            boolean floor,
            int height,
            ShipPieceShape shape) {

        // Identity
        this.partName = partName;
        this.role = role;
        this.textureName = textureName;
        this.floor = floor;

        // Shape
        this.height = height;
        this.shape = shape;
    }

    public byte toCell() {
        return (byte) (ordinal() + 1);
    }

    public static ShipPiece fromCell(byte cell) {
        return VALUES[cell - 1];
    }

    // Accessible \\

    public String getPartName() {
        return partName;
    }

    public VehiclePartRole getRole() {
        return role;
    }

    public String getTextureName() {
        return textureName;
    }

    public boolean isFloor() {
        return floor;
    }

    public int getHeight() {
        return height;
    }

    public ShipPieceShape getShape() {
        return shape;
    }

    public boolean isCuttable() {
        return this == HULL || this == BULWARK || this == WALLS;
    }
}
