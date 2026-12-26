package application.bootstrap.worldpipeline.macrostreammanager;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.layout.LayoutSurfaceKind;
import application.bootstrap.worldpipeline.layout.LayoutSurfaceStruct;
import application.bootstrap.worldpipeline.layoutmanager.LayoutManager;
import application.bootstrap.worldpipeline.settlementmanager.SettlementManager;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.BranchPackage;
import engine.root.EngineSetting;

public class MacroSettlementBranch extends BranchPackage {

    /*
     * Async — the settlements and roads distant macro terrain shows, judged
     * per lattice point without laying a single block. The layouts reaching
     * a tile are gathered once, and only while its lattice is fine enough to
     * show a building; every point then asks them what stands there, every
     * road, wall and lot widened by half a cell so the lattice still catches
     * them. A road on the land recolors the ground in its surface; a
     * construct, a wall or a bridge rises over it as its own layer in its
     * own colors, and clears any canopy the point carried, so woods never
     * grow through a village seen from afar. A passage open to the sky sinks
     * the land itself, so a canyon is seen across the plain it is cut in.
     */

    // Internal
    private SettlementManager settlementManager;
    private LayoutManager layoutManager;

    // Internal \\

    @Override
    protected void get() {

        this.settlementManager = get(SettlementManager.class);
        this.layoutManager = get(LayoutManager.class);
    }

    // Gather \\

    // Worker
    void gatherLayouts(
            MacroBuildAsyncContainer macroBuildAsyncContainer,
            WorldHandle worldHandle,
            double centerX,
            double centerZ,
            float cellSizeBlocks) {

        macroBuildAsyncContainer.layouts.clear();

        if (cellSizeBlocks > WorldSetting.SETTLEMENT_MACRO_MAX_CELL_BLOCKS)
            return;

        double reach = (WorldSetting.MACRO_TILE_SIZE_BLOCKS + cellSizeBlocks) * EngineSetting.HALF;

        settlementManager.collectLayouts(
                worldHandle,
                centerX - reach, centerZ - reach,
                centerX + reach, centerZ + reach,
                macroBuildAsyncContainer.layouts);
    }

    // Sample \\

    // Worker
    void sampleSettlement(
            MacroBuildAsyncContainer macroBuildAsyncContainer,
            WorldHandle worldHandle,
            int index,
            double x,
            double z,
            float cellSizeBlocks) {

        macroBuildAsyncContainer.constructHeights[index] = 0f;

        if (macroBuildAsyncContainer.layouts.isEmpty())
            return;

        LayoutSurfaceStruct layoutSurfaceStruct = macroBuildAsyncContainer.layoutSurfaceStruct;

        layoutManager.sampleSurface(worldHandle, macroBuildAsyncContainer.layouts, x, z,
                cellSizeBlocks * EngineSetting.HALF, layoutSurfaceStruct);

        if (!layoutSurfaceStruct.isFound())
            return;

        macroBuildAsyncContainer.canopyHeights[index] = 0f;

        if (layoutSurfaceStruct.getKind() == LayoutSurfaceKind.GROUND) {

            if (!macroBuildAsyncContainer.openWater[index])
                macroBuildAsyncContainer.topColors[index] = layoutSurfaceStruct.getTopColor();

            return;
        }

        if (layoutSurfaceStruct.getKind() == LayoutSurfaceKind.SUNKEN) {
            sink(macroBuildAsyncContainer, index,
                    layoutSurfaceStruct.getHeightBlocks() + WorldSetting.MACRO_SURFACE_OFFSET_BLOCKS);
            return;
        }

        float raised = layoutSurfaceStruct.getHeightBlocks() + WorldSetting.MACRO_SURFACE_OFFSET_BLOCKS
                - macroBuildAsyncContainer.heightBlocks[index];

        if (raised <= 0f)
            return;

        macroBuildAsyncContainer.constructHeights[index] = raised;
        macroBuildAsyncContainer.constructTopColors[index] = layoutSurfaceStruct.getTopColor();
        macroBuildAsyncContainer.constructSideColors[index] = layoutSurfaceStruct.getSideColor();
        macroBuildAsyncContainer.constructCount++;
    }

    private void sink(MacroBuildAsyncContainer macroBuildAsyncContainer, int index, float heightBlocks) {

        if (heightBlocks >= macroBuildAsyncContainer.heightBlocks[index])
            return;

        macroBuildAsyncContainer.heightBlocks[index] = heightBlocks;
        macroBuildAsyncContainer.minHeightBlocks = Math.min(macroBuildAsyncContainer.minHeightBlocks, heightBlocks);
        macroBuildAsyncContainer.topColors[index] = macroBuildAsyncContainer.sideColors[index];
    }
}
