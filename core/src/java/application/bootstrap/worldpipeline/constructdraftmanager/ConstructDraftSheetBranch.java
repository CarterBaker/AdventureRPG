package application.bootstrap.worldpipeline.constructdraftmanager;

import application.bootstrap.furnishingpipeline.FurnishingSetting;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.constructdraft.ConstructBlueprintStruct;
import application.bootstrap.worldpipeline.constructdraft.ConstructDraftLayer;
import application.bootstrap.worldpipeline.constructdraft.ConstructDraftRoofStruct;
import application.bootstrap.worldpipeline.constructdraft.ConstructDraftSessionInstance;
import application.bootstrap.worldpipeline.constructdraft.ConstructDraftStoreyStruct;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class ConstructDraftSheetBranch extends BranchPackage {

    /*
     * The structure drafting table's sheet, for ConstructDraftManager. The
     * sheet's extent always holds everything drawn with the border clear
     * beyond it, never smaller than the least sheet, so drawing in the border
     * grows it. The view shows the whole extent, or, zoomed in, a square
     * around the cursor halved at every step down to a single room, scrolled
     * only as far as keeps the cursor in it. The storey drawn is laid into
     * the session's pixels over a faint copy of the one below: every layer
     * in its color, the doorways cut through, wear darkening what it crumbles,
     * roofs, stairs with their tread toward their turn and furniture, on
     * paper ruled at every block once a cell is large enough. Nothing is
     * allocated as it draws.
     */

    // Scratch
    private int[] bounds;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.bounds = new int[WorldSetting.DRAFT_BOUNDS];
    }

    // Extent and View \\

    void refresh(ConstructDraftSessionInstance constructDraftSessionInstance) {

        int extentU = WorldSetting.CONSTRUCT_DRAFT_MIN_SHEET_CELLS;
        int extentV = WorldSetting.CONSTRUCT_DRAFT_MIN_SHEET_CELLS;

        if (constructDraftSessionInstance.getBlueprint().resolveBounds(bounds)) {
            extentU = Math.max(extentU, bounds[WorldSetting.DRAFT_BOUND_MAX_U] + 1
                    + WorldSetting.CONSTRUCT_DRAFT_BORDER_CELLS);
            extentV = Math.max(extentV, bounds[WorldSetting.DRAFT_BOUND_MAX_V] + 1
                    + WorldSetting.CONSTRUCT_DRAFT_BORDER_CELLS);
        }

        constructDraftSessionInstance.setExtent(extentU, extentV);
        moveCursor(constructDraftSessionInstance, constructDraftSessionInstance.getCursorU(),
                constructDraftSessionInstance.getCursorV());
        fitView(constructDraftSessionInstance);
    }

    void moveCursor(ConstructDraftSessionInstance constructDraftSessionInstance, int u, int v) {
        if (constructDraftSessionInstance.moveCursor(
                Math.max(0, Math.min(constructDraftSessionInstance.getExtentU() - 1, u)),
                Math.max(0, Math.min(constructDraftSessionInstance.getExtentV() - 1, v))))
            fitView(constructDraftSessionInstance);
    }

    void zoom(ConstructDraftSessionInstance constructDraftSessionInstance, int step) {

        int zoom = Math.max(0, constructDraftSessionInstance.getZoom() + step);

        while (zoom > 0
                && (resolveFullSpan(
                constructDraftSessionInstance) >> zoom) < WorldSetting.CONSTRUCT_DRAFT_MIN_VIEW_CELLS)
            zoom--;

        constructDraftSessionInstance.setZoom(zoom);
        fitView(constructDraftSessionInstance);
    }

    private void fitView(ConstructDraftSessionInstance constructDraftSessionInstance) {

        int full = resolveFullSpan(constructDraftSessionInstance);
        int span = Math.max(WorldSetting.CONSTRUCT_DRAFT_MIN_VIEW_CELLS,
                full >> constructDraftSessionInstance.getZoom());

        if (span >= full) {
            constructDraftSessionInstance.setView(0, 0, full);
            return;
        }

        constructDraftSessionInstance.setView(
                scroll(constructDraftSessionInstance.getViewLeft(), constructDraftSessionInstance.getCursorU(), span,
                constructDraftSessionInstance.getExtentU()),
                scroll(constructDraftSessionInstance.getViewBottom(), constructDraftSessionInstance.getCursorV(), span,
                constructDraftSessionInstance.getExtentV()),
                span);
    }

    private static int scroll(int low, int cursor, int span, int extent) {

        if (cursor < low)
            low = cursor;
        else if (cursor >= low + span)
            low = cursor - span + 1;

        return Math.max(0, Math.min(Math.max(0, extent - span), low));
    }

    private static int resolveFullSpan(ConstructDraftSessionInstance constructDraftSessionInstance) {
        return Math.max(constructDraftSessionInstance.getExtentU(), constructDraftSessionInstance.getExtentV());
    }

    // Draw \\

    void draw(ConstructDraftSessionInstance constructDraftSessionInstance) {

        int span = constructDraftSessionInstance.getViewSpan();
        int texels = WorldSetting.CONSTRUCT_DRAFT_SHEET_TEXELS;
        int size = span >= texels ? texels : span * (texels / span);
        int cellTexels = Math.max(1, size / span);
        ConstructBlueprintStruct constructBlueprintStruct = constructDraftSessionInstance.getBlueprint();
        ConstructDraftStoreyStruct constructDraftStoreyStruct = constructDraftSessionInstance.getDrawnStorey();
        ConstructDraftStoreyStruct belowConstructDraftStoreyStruct = constructDraftSessionInstance.getStorey() > 0
                ? constructBlueprintStruct.getStorey(constructDraftSessionInstance.getStorey() - 1)
                : null;
        byte[] pixels = constructDraftSessionInstance.getSheetPixels();

        constructDraftSessionInstance.setSheetSize(size, size);

        for (int y = 0; y < size; y++) {

            int v = constructDraftSessionInstance.getViewBottom() + (int) ((long) y * span / size);
            int texelV = y % cellTexels;

            for (int x = 0; x < size; x++) {

                int u = constructDraftSessionInstance.getViewLeft() + (int) ((long) x * span / size);
                int color = resolveColor(constructDraftSessionInstance, constructDraftStoreyStruct,
                        belowConstructDraftStoreyStruct, u, v, x % cellTexels, texelV, cellTexels);

                writeTexel(pixels, (y * size + x) * EngineSetting.COLOR_CHANNEL_COUNT, color);
            }
        }
    }

    private int resolveColor(
            ConstructDraftSessionInstance constructDraftSessionInstance,
            ConstructDraftStoreyStruct constructDraftStoreyStruct,
            ConstructDraftStoreyStruct belowConstructDraftStoreyStruct,
            int u,
            int v,
            int texelU,
            int texelV,
            int cellTexels) {

        int cell = ConstructDraftStoreyStruct.packCell(u, v);

        if (u >= constructDraftSessionInstance.getExtentU() || v >= constructDraftSessionInstance.getExtentV())
            return WorldSetting.CONSTRUCT_DRAFT_COLOR_BORDER;

        int furnitureIndex = constructDraftStoreyStruct.findFurniture(cell);

        if (furnitureIndex != EngineSetting.INDEX_NOT_FOUND)
            return constructDraftStoreyStruct.getFurniture().get(furnitureIndex).getFillingName().equals(
                    FurnishingSetting.FILLING_NAME_NONE)
                    ? WorldSetting.CONSTRUCT_DRAFT_COLOR_FURNITURE
                    : WorldSetting.CONSTRUCT_DRAFT_COLOR_FURNITURE_FILLED;

        Int2IntOpenHashMap stairs = constructDraftStoreyStruct.getLayer(ConstructDraftLayer.STAIRS);

        if (stairs.containsKey(cell))
            return isTread(stairs.get(cell), texelU, texelV, cellTexels)
                    ? WorldSetting.CONSTRUCT_DRAFT_COLOR_STAIR_STEP
                    : WorldSetting.CONSTRUCT_DRAFT_LAYER_COLORS[ConstructDraftLayer.STAIRS.ordinal()];

        int color = resolveLayerColor(constructDraftStoreyStruct, cell);

        if (color == EngineSetting.INDEX_NOT_FOUND && isRoofed(constructDraftStoreyStruct.getRoofs(), cell))
            color = WorldSetting.CONSTRUCT_DRAFT_COLOR_ROOF;

        if (color == EngineSetting.INDEX_NOT_FOUND)
            color = belowConstructDraftStoreyStruct != null
                    && resolveLayerColor(belowConstructDraftStoreyStruct, cell) != EngineSetting.INDEX_NOT_FOUND
                    ? WorldSetting.CONSTRUCT_DRAFT_COLOR_BELOW
                    : resolvePaper(constructDraftSessionInstance, u, v, texelU, texelV, cellTexels);

        Int2IntOpenHashMap wear = constructDraftStoreyStruct.getLayer(ConstructDraftLayer.WEAR);

        return wear.containsKey(cell) ? darken(color, wear.get(cell)) : color;
    }

    private static int resolveLayerColor(ConstructDraftStoreyStruct constructDraftStoreyStruct, int cell) {

        if (constructDraftStoreyStruct.getLayer(ConstructDraftLayer.DOORWAYS).containsKey(cell))
            return WorldSetting.CONSTRUCT_DRAFT_LAYER_COLORS[ConstructDraftLayer.DOORWAYS.ordinal()];

        for (int i = ConstructDraftLayer.WINDOWS.ordinal(); i >= ConstructDraftLayer.FLOORS.ordinal(); i--) {

            ConstructDraftLayer layer = ConstructDraftLayer.VALUES[i];

            if (constructDraftStoreyStruct.getLayer(layer).containsKey(cell))
                return WorldSetting.CONSTRUCT_DRAFT_LAYER_COLORS[i];
        }

        return EngineSetting.INDEX_NOT_FOUND;
    }

    private static boolean isRoofed(ObjectArrayList<ConstructDraftRoofStruct> roofs, int cell) {

        for (int i = 0; i < roofs.size(); i++)
            if (roofs.get(i).getCells().contains(cell))
                return true;

        return false;
    }

    private static boolean isTread(int turn, int texelU, int texelV, int cellTexels) {

        if (cellTexels < WorldSetting.CONSTRUCT_DRAFT_GRID_MIN_TEXELS)
            return false;

        int last = cellTexels - 1;

        return switch (turn) {
            case 0 -> texelU == last;
            case 1 -> texelV == last;
            case EngineSetting.HALF_TURN_QUARTERS -> texelU == 0;
            default -> texelV == 0;
        };
    }

    private static int resolvePaper(
            ConstructDraftSessionInstance constructDraftSessionInstance,
            int u,
            int v,
            int texelU,
            int texelV,
            int cellTexels) {

        int border = WorldSetting.CONSTRUCT_DRAFT_BORDER_CELLS;

        if (u < border || v < border || u >= constructDraftSessionInstance.getExtentU() - border
                || v >= constructDraftSessionInstance.getExtentV() - border)
            return WorldSetting.CONSTRUCT_DRAFT_COLOR_BORDER;

        boolean ruled = cellTexels >= WorldSetting.CONSTRUCT_DRAFT_GRID_MIN_TEXELS
                && (texelU == 0 && u % EngineSetting.SUB_BLOCK_DIVISIONS == 0
                        || texelV == 0 && v % EngineSetting.SUB_BLOCK_DIVISIONS == 0);

        return ruled ? WorldSetting.CONSTRUCT_DRAFT_COLOR_GRID : WorldSetting.CONSTRUCT_DRAFT_COLOR_PAPER;
    }

    private static int darken(int color, int wear) {

        float keep = 1f - WorldSetting.CONSTRUCT_DRAFT_WEAR_DARKEN * wear / WorldSetting.CONSTRUCT_DRAWING_WEAR_MAX;
        int red = (int) ((color >>> EngineSetting.RGBA_RED_SHIFT & EngineSetting.UNSIGNED_BYTE_MASK) * keep);
        int green = (int) ((color >>> EngineSetting.RGBA_GREEN_SHIFT & EngineSetting.UNSIGNED_BYTE_MASK) * keep);
        int blue = (int) ((color >>> EngineSetting.RGBA_BLUE_SHIFT & EngineSetting.UNSIGNED_BYTE_MASK) * keep);

        return red << EngineSetting.RGBA_RED_SHIFT | green << EngineSetting.RGBA_GREEN_SHIFT
                | blue << EngineSetting.RGBA_BLUE_SHIFT | color & EngineSetting.UNSIGNED_BYTE_MASK;
    }

    private static void writeTexel(byte[] pixels, int index, int color) {

        pixels[index + EngineSetting.RGBA_RED_OFFSET] = (byte) (color >>> EngineSetting.RGBA_RED_SHIFT);
        pixels[index + EngineSetting.RGBA_GREEN_OFFSET] = (byte) (color >>> EngineSetting.RGBA_GREEN_SHIFT);
        pixels[index + EngineSetting.RGBA_BLUE_OFFSET] = (byte) (color >>> EngineSetting.RGBA_BLUE_SHIFT);
        pixels[index + EngineSetting.RGBA_ALPHA_OFFSET] = (byte) color;
    }
}
