package application.bootstrap.worldpipeline.util;

import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.geometrypipeline.dynamicgeometrymanager.DynamicGeometryType;
import engine.root.EngineSetting;
import engine.root.EngineUtility;
import engine.util.mathematics.extras.Direction3Vector;

public class SubBlockUtility extends EngineUtility {

    /*
     * Octant math for sub-blocks, the eighth-of-a-block cubes a subdivided
     * cell is built from. A cell's sub-blocks are an eight-bit mask, one bit
     * per octant, indexed Y-Z-X exactly like the block palette itself —
     * bit (oy << 2) | (oz << 1) | ox — so the lower layer is the low nibble
     * and the upper layer the high one. Every system that reads or writes a
     * mask (storage, generation, meshing, collision, raycasting, breaking)
     * resolves octants through here, so there is exactly one definition of
     * which bit is which. Building and breaking follow one rule, here, which
     * the game and the editor's game-rule tools share: what mask a cell takes
     * when a block or one octant of it is laid in it, or one is broken out.
     */

    // Settings
    public static final int DIVISIONS = EngineSetting.SUB_BLOCK_DIVISIONS;
    public static final int OCTANT_COUNT = GeometrySetting.SUB_BLOCK_OCTANT_COUNT;
    public static final int MASK_EMPTY = GeometrySetting.SUB_BLOCK_MASK_EMPTY;
    public static final int MASK_FULL = GeometrySetting.SUB_BLOCK_MASK_FULL;
    public static final int MASK_REFUSED = GeometrySetting.SUB_BLOCK_MASK_REFUSED;
    public static final float SIZE = GeometrySetting.SUB_BLOCK_SIZE;

    // Octant \\

    public static int getOctant(int octantX, int octantY, int octantZ) {
        return octantX | (octantZ << 1) | (octantY << 2);
    }

    public static int getOctantX(int octant) {
        return octant & EngineSetting.SUB_BLOCK_AXIS_BIT_X;
    }

    public static int getOctantY(int octant) {
        return (octant & EngineSetting.SUB_BLOCK_AXIS_BIT_Y) >> 2;
    }

    public static int getOctantZ(int octant) {
        return (octant & EngineSetting.SUB_BLOCK_AXIS_BIT_Z) >> 1;
    }

    public static int getOctantBit(int octant) {
        return 1 << octant;
    }

    // Stepping \\

    private static int getAxisBit(Direction3Vector direction) {

        if (direction.x != 0)
            return EngineSetting.SUB_BLOCK_AXIS_BIT_X;

        if (direction.y != 0)
            return EngineSetting.SUB_BLOCK_AXIS_BIT_Y;

        return EngineSetting.SUB_BLOCK_AXIS_BIT_Z;
    }

    // Whether stepping this octant one sub-block along a direction leaves its cell
    public static boolean leavesCell(int octant, Direction3Vector direction) {
        boolean onHighSide = (octant & getAxisBit(direction)) != 0;
        return direction.positive == onHighSide;
    }

    // The neighboring octant one sub-block along a direction, wrapped into the next cell when it leaves this one
    public static int stepOctant(int octant, Direction3Vector direction) {
        return octant ^ getAxisBit(direction);
    }

    // Mask \\

    public static boolean hasOctant(int mask, int octant) {
        return (mask & getOctantBit(octant)) != 0;
    }

    public static boolean isSubdivided(int mask) {
        return mask != MASK_EMPTY && mask != MASK_FULL;
    }

    // Every octant in one layer of a cell, 0 the lower and 1 the upper
    public static int layerMask(int octantY) {

        int mask = MASK_EMPTY;

        for (int octantZ = 0; octantZ < DIVISIONS; octantZ++)
            for (int octantX = 0; octantX < DIVISIONS; octantX++)
                mask |= getOctantBit(getOctant(octantX, octantY, octantZ));

        return mask;
    }

    // Every octant on one horizontal side of a cell
    public static int sideMask(Direction3Vector side) {

        int mask = MASK_EMPTY;

        for (int octant = 0; octant < OCTANT_COUNT; octant++) {

            int octantX = getOctantX(octant);
            int octantZ = getOctantZ(octant);

            boolean onSide = side.x > 0 && octantX == 1
                    || side.x < 0 && octantX == 0
                    || side.z > 0 && octantZ == 1
                    || side.z < 0 && octantZ == 0;

            if (onSide)
                mask |= getOctantBit(octant);
        }

        return mask;
    }

    // Rules \\

    // The mask a cell takes when a block is laid in it, whole or one octant, given the geometry of the block it holds
    // and whether that is the same block; MASK_REFUSED where it may not be laid. A whole block goes into open space
    // (air or liquid) or completes the same block's pieces; an octant, only of a whole-cube block, goes into air or
    // an empty octant of the same block
    public static int resolvePlacedMask(
            DynamicGeometryType currentGeometry,
            boolean sameBlock,
            int currentMask,
            DynamicGeometryType geometry,
            int octant,
            boolean subBlock) {

        if (!subBlock) {

            boolean open = currentGeometry == DynamicGeometryType.NONE
                    || currentGeometry == DynamicGeometryType.LIQUID;

            return (sameBlock ? currentMask != MASK_FULL : open) ? MASK_FULL : MASK_REFUSED;
        }

        if (geometry != DynamicGeometryType.FULL)
            return MASK_REFUSED;

        if (currentGeometry == DynamicGeometryType.NONE)
            return getOctantBit(octant);

        return sameBlock && !hasOctant(currentMask, octant) ? currentMask | getOctantBit(octant) : MASK_REFUSED;
    }

    // The mask a cell is left with when a blow breaks it: one octant out of a subdivided cell, otherwise all of it
    public static int resolveBrokenMask(int currentMask, int octant) {
        return isSubdivided(currentMask) ? currentMask & ~getOctantBit(octant) : MASK_EMPTY;
    }
}
