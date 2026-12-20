package application.bootstrap.worldpipeline.util;

import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.geometrypipeline.dynamicgeometrymanager.DynamicGeometryType;
import application.bootstrap.worldpipeline.WorldSetting;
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

    // Octant \\

    public static int getOctant(int octantX, int octantY, int octantZ) {
        return octantX | (octantZ << WorldSetting.SUB_BLOCK_AXIS_SHIFT_Z)
                | (octantY << WorldSetting.SUB_BLOCK_AXIS_SHIFT_Y);
    }

    public static int getOctantX(int octant) {
        return octant & WorldSetting.SUB_BLOCK_AXIS_BIT_X;
    }

    public static int getOctantY(int octant) {
        return (octant & WorldSetting.SUB_BLOCK_AXIS_BIT_Y) >> WorldSetting.SUB_BLOCK_AXIS_SHIFT_Y;
    }

    public static int getOctantZ(int octant) {
        return (octant & WorldSetting.SUB_BLOCK_AXIS_BIT_Z) >> WorldSetting.SUB_BLOCK_AXIS_SHIFT_Z;
    }

    public static int getOctantBit(int octant) {
        return 1 << octant;
    }

    // Stepping \\

    private static int getAxisBit(Direction3Vector direction3Vector) {

        if (direction3Vector.x != 0)
            return WorldSetting.SUB_BLOCK_AXIS_BIT_X;

        if (direction3Vector.y != 0)
            return WorldSetting.SUB_BLOCK_AXIS_BIT_Y;

        return WorldSetting.SUB_BLOCK_AXIS_BIT_Z;
    }

    public static boolean leavesCell(int octant, Direction3Vector direction3Vector) {

        boolean onHighSide = (octant & getAxisBit(direction3Vector)) != 0;

        return direction3Vector.positive == onHighSide;
    }

    public static int stepOctant(int octant, Direction3Vector direction3Vector) {
        return octant ^ getAxisBit(direction3Vector);
    }

    // Mask \\

    public static boolean hasOctant(int mask, int octant) {
        return (mask & getOctantBit(octant)) != 0;
    }

    public static boolean isSubdivided(int mask) {
        return mask != GeometrySetting.SUB_BLOCK_MASK_EMPTY && mask != GeometrySetting.SUB_BLOCK_MASK_FULL;
    }

    public static int layerMask(int octantY) {

        int mask = GeometrySetting.SUB_BLOCK_MASK_EMPTY;

        for (int octantZ = 0; octantZ < EngineSetting.SUB_BLOCK_DIVISIONS; octantZ++)
            for (int octantX = 0; octantX < EngineSetting.SUB_BLOCK_DIVISIONS; octantX++)
                mask |= getOctantBit(getOctant(octantX, octantY, octantZ));

        return mask;
    }

    public static int sideMask(Direction3Vector sideDirection3Vector) {

        int mask = GeometrySetting.SUB_BLOCK_MASK_EMPTY;

        for (int octant = 0; octant < GeometrySetting.SUB_BLOCK_OCTANT_COUNT; octant++) {

            int octantX = getOctantX(octant);
            int octantZ = getOctantZ(octant);

            boolean onSide = sideDirection3Vector.x > 0 && octantX == 1
                    || sideDirection3Vector.x < 0 && octantX == 0
                    || sideDirection3Vector.z > 0 && octantZ == 1
                    || sideDirection3Vector.z < 0 && octantZ == 0;

            if (onSide)
                mask |= getOctantBit(octant);
        }

        return mask;
    }

    // Rules \\

    public static int resolvePlacedMask(
            DynamicGeometryType currentDynamicGeometryType,
            boolean sameBlock,
            int currentMask,
            DynamicGeometryType dynamicGeometryType,
            int octant,
            boolean subBlock) {

        if (!subBlock) {

            boolean open = currentDynamicGeometryType == DynamicGeometryType.NONE
                    || currentDynamicGeometryType == DynamicGeometryType.LIQUID;

            return (sameBlock ? currentMask != GeometrySetting.SUB_BLOCK_MASK_FULL : open)
                    ? GeometrySetting.SUB_BLOCK_MASK_FULL : GeometrySetting.SUB_BLOCK_MASK_REFUSED;
        }

        if (dynamicGeometryType != DynamicGeometryType.FULL)
            return GeometrySetting.SUB_BLOCK_MASK_REFUSED;

        if (currentDynamicGeometryType == DynamicGeometryType.NONE)
            return getOctantBit(octant);

        return sameBlock && !hasOctant(currentMask, octant)
                ? currentMask | getOctantBit(octant)
                : GeometrySetting.SUB_BLOCK_MASK_REFUSED;
    }

    public static int resolveBrokenMask(int currentMask, int octant) {
        return isSubdivided(currentMask) ? currentMask & ~getOctantBit(octant) : GeometrySetting.SUB_BLOCK_MASK_EMPTY;
    }
}
