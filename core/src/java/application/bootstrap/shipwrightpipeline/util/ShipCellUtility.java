package application.bootstrap.shipwrightpipeline.util;

import application.bootstrap.shipwrightpipeline.ShipwrightSetting;
import application.bootstrap.worldpipeline.WorldSetting;
import engine.root.EngineSetting;
import engine.root.EngineUtility;

public class ShipCellUtility extends EngineUtility {

    /*
     * The one packing of a drafting-table cell into an int, shared by every placement a ship blueprint keeps: the deck
     * it stands on, its octant along the length and across the full breadth, and its quarter turn. Packed cells sort by
     * level, then length, then breadth, so a sorted list of them writes the same bytes every time it is saved. Also the
     * one mapping between the breadth across the whole sheet and the half-breadth a mirrored deck is drawn on.
     */

    // Pack \\

    public static int pack(int level, int x, int z, int spin) {
        return (level << ShipwrightSetting.SHIP_CELL_LEVEL_SHIFT)
                | (x << ShipwrightSetting.SHIP_CELL_X_SHIFT)
                | (z << ShipwrightSetting.SHIP_CELL_Z_SHIFT)
                | (spin & ShipwrightSetting.SHIP_CELL_SPIN_MASK);
    }

    public static int unpackLevel(int cell) {
        return (cell >>> ShipwrightSetting.SHIP_CELL_LEVEL_SHIFT) & ShipwrightSetting.SHIP_CELL_LEVEL_MASK;
    }

    public static int unpackX(int cell) {
        return (cell >>> ShipwrightSetting.SHIP_CELL_X_SHIFT) & ShipwrightSetting.SHIP_CELL_X_MASK;
    }

    public static int unpackZ(int cell) {
        return (cell >>> ShipwrightSetting.SHIP_CELL_Z_SHIFT) & ShipwrightSetting.SHIP_CELL_Z_MASK;
    }

    public static int unpackSpin(int cell) {
        return cell & ShipwrightSetting.SHIP_CELL_SPIN_MASK;
    }

    public static int toPlace(int cell) {
        return cell & ~ShipwrightSetting.SHIP_CELL_SPIN_MASK;
    }

    // Mirror \\

    public static int toHalfBreadth(int z) {

        int halfBreadth = ShipwrightSetting.SHIP_SHEET_HALF_BREADTH;

        return z >= halfBreadth ? z - halfBreadth : halfBreadth - 1 - z;
    }

    public static int toSide(int z) {
        return z >= ShipwrightSetting.SHIP_SHEET_HALF_BREADTH ? ShipwrightSetting.SHIP_SIDE_STARBOARD
                : ShipwrightSetting.SHIP_SIDE_PORT;
    }

    public static int toStarboard(int halfZ) {
        return ShipwrightSetting.SHIP_SHEET_HALF_BREADTH + halfZ;
    }

    public static int toPort(int halfZ) {
        return ShipwrightSetting.SHIP_SHEET_HALF_BREADTH - 1 - halfZ;
    }

    // Spin \\

    public static int toItemSpin(int spin) {
        return Math.floorMod(-spin, WorldSetting.ENCODED_FACE_SPIN_COUNT);
    }

    public static int stepX(int spin) {
        return EngineSetting.QUARTER_TURN_COSINES[spin];
    }

    public static int stepZ(int spin) {
        return EngineSetting.QUARTER_TURN_SINES[spin];
    }
}
