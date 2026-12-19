package application.bootstrap.worldpipeline.util;

import application.bootstrap.worldpipeline.WorldSetting;
import engine.root.EngineSetting;
import engine.root.EngineUtility;

public class LiquidFlowUtility extends EngineUtility {

    /*
     * The one place the way a column's water runs becomes the code its water
     * faces carry to the water shader: WorldSetting.LIQUID_FLOW_STILL for water that stands, one of
     * LIQUID_FLOW_DIRECTIONS directions round from east toward south for
     * water that runs, WorldSetting.LIQUID_FLOW_CHURN for water a fall pours onto from beside, and
     * WorldSetting.LIQUID_FLOW_FALL for the upright face water pours out through. A
     * direction is the nearest of the ring to the way given, so a river's
     * bends turn its faces' codes a step at a time and long straight reaches
     * still merge into wide faces. It is also the one place the foot of a
     * fall is packed into the word its subchunk keeps for the particles
     * thrown up there: the cell poured onto, the pool face's extents, the
     * drop and the side the water pours from.
     */

    // Code \\

    public static byte toCode(float flowX, float flowZ) {

        if (flowX == 0f && flowZ == 0f)
            return WorldSetting.LIQUID_FLOW_STILL;

        double turns = Math.atan2(flowZ, flowX) / EngineSetting.FULL_TURN_RADIANS_DOUBLE;
        int direction = (int) Math.floorMod(
                Math.round(turns * WorldSetting.LIQUID_FLOW_DIRECTIONS), (long) WorldSetting.LIQUID_FLOW_DIRECTIONS);

        return (byte) (direction + 1);
    }

    public static boolean isRunning(byte code) {
        return code > WorldSetting.LIQUID_FLOW_STILL && code <= WorldSetting.LIQUID_FLOW_DIRECTIONS;
    }

    public static byte turn(byte code, int turns) {

        if (!isRunning(code))
            return code;

        int directions = WorldSetting.LIQUID_FLOW_DIRECTIONS;

        return (byte) (Math.floorMod(code - 1 + turns * (directions / EngineSetting.QUARTERS_PER_TURN), directions)
                + 1);
    }

    // Fall Foot \\

    public static int packFoot(int x, int y, int z, int sizeX, int sizeZ, int drop, int side) {
        return x
                | (y << WorldSetting.LIQUID_FALL_FOOT_Y_SHIFT)
                | (z << WorldSetting.LIQUID_FALL_FOOT_Z_SHIFT)
                | ((sizeX - 1) << WorldSetting.LIQUID_FALL_FOOT_SIZE_X_SHIFT)
                | ((sizeZ - 1) << WorldSetting.LIQUID_FALL_FOOT_SIZE_Z_SHIFT)
                | (clampDrop(drop) << WorldSetting.LIQUID_FALL_FOOT_DROP_SHIFT)
                | (side << WorldSetting.LIQUID_FALL_FOOT_SIDE_SHIFT);
    }

    public static int clampDrop(int drop) {
        return Math.max(1, Math.min(drop, WorldSetting.LIQUID_FALL_MAX_BLOCKS));
    }

    public static int getFootX(int foot) {
        return foot & WorldSetting.LIQUID_FALL_FOOT_CELL_MASK;
    }

    public static int getFootY(int foot) {
        return (foot >>> WorldSetting.LIQUID_FALL_FOOT_Y_SHIFT) & WorldSetting.LIQUID_FALL_FOOT_CELL_MASK;
    }

    public static int getFootZ(int foot) {
        return (foot >>> WorldSetting.LIQUID_FALL_FOOT_Z_SHIFT) & WorldSetting.LIQUID_FALL_FOOT_CELL_MASK;
    }

    public static int getFootSizeX(int foot) {
        return ((foot >>> WorldSetting.LIQUID_FALL_FOOT_SIZE_X_SHIFT) & WorldSetting.LIQUID_FALL_FOOT_CELL_MASK) + 1;
    }

    public static int getFootSizeZ(int foot) {
        return ((foot >>> WorldSetting.LIQUID_FALL_FOOT_SIZE_Z_SHIFT) & WorldSetting.LIQUID_FALL_FOOT_CELL_MASK) + 1;
    }

    public static int getFootDrop(int foot) {
        return (foot >>> WorldSetting.LIQUID_FALL_FOOT_DROP_SHIFT) & WorldSetting.LIQUID_FALL_MAX_BLOCKS;
    }

    public static int getFootSide(int foot) {
        return (foot >>> WorldSetting.LIQUID_FALL_FOOT_SIDE_SHIFT) & WorldSetting.LIQUID_FALL_FOOT_SIDE_MASK;
    }
}
