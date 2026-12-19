package application.bootstrap.worldpipeline.util;

import application.bootstrap.oceanpipeline.OceanSetting;
import application.bootstrap.worldpipeline.WorldSetting;
import engine.root.EngineUtility;

public final class TideUtility extends EngineUtility {

    /*
     * Block-space arithmetic for the tidal ocean surface. A surface is carried
     * as an integer count of liquid levels measured from world Y 0 — block Y
     * times LIQUID_LEVEL_MAX plus the fill of the cell the surface sits in —
     * quantized to OCEAN_TIDE_LEVEL_STEP, so world generation and the tide
     * pass resolve the same cell to the same level for the same tide. The
     * tide band is every cell whose fill can differ between the lowest and
     * the highest tide: cells beneath it are always full, cells above it are
     * never reached. The voxel surface is held a lead above the live one and
     * never past the band, so the cells always cover the drawn sea.
     */

    // Surface \\

    public static int toSurfaceLevels(double surfaceHeightBlocks) {

        int step = OceanSetting.OCEAN_TIDE_LEVEL_STEP;

        return (int) Math.round(surfaceHeightBlocks * WorldSetting.LIQUID_LEVEL_MAX / step) * step;
    }

    public static int toVoxelSurfaceLevels(double surfaceHeightBlocks) {
        return Math.min(
                toSurfaceLevels(surfaceHeightBlocks + OceanSetting.OCEAN_TIDE_VOXEL_LEAD_BLOCKS),
                OceanSetting.OCEAN_TIDE_MAX_SURFACE_LEVELS);
    }

    public static int getTopWaterY(int surfaceLevels) {
        return (surfaceLevels - 1) / WorldSetting.LIQUID_LEVEL_MAX;
    }

    // Cell \\

    public static short getFillLevel(int surfaceLevels, int worldY) {

        int fill = surfaceLevels - worldY * WorldSetting.LIQUID_LEVEL_MAX;

        if (fill <= WorldSetting.LIQUID_LEVEL_EMPTY)
            return WorldSetting.LIQUID_LEVEL_EMPTY;

        if (fill >= WorldSetting.LIQUID_LEVEL_MAX)
            return WorldSetting.LIQUID_LEVEL_MAX;

        return (short) fill;
    }
}
