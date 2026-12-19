package application.bootstrap.worldpipeline.constructdraftmanager;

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

    // Base \\

    @Override
    protected void create() {

        // Scratch
        this.bounds = new int[4];
    }

    // Extent and View \\

    // The extent worked out again from what is drawn, and the view fitted to it
    void refresh(ConstructDraftSessionInstance session) {

        int extentU = WorldSetting.CONSTRUCT_DRAFT_MIN_SHEET_CELLS;
        int extentV = WorldSetting.CONSTRUCT_DRAFT_MIN_SHEET_CELLS;

        if (session.getBlueprint().resolveBounds(bounds)) {
            extentU = Math.max(extentU, bounds[2] + 1 + WorldSetting.CONSTRUCT_DRAFT_BORDER_CELLS);
            extentV = Math.max(extentV, bounds[3] + 1 + WorldSetting.CONSTRUCT_DRAFT_BORDER_CELLS);
        }

        session.setExtent(extentU, extentV);
        moveCursor(session, session.getCursorU(), session.getCursorV());
        fitView(session);
    }

    // Moves the cursor onto a cell of the sheet, held inside the extent, the view scrolled to keep it shown
    void moveCursor(ConstructDraftSessionInstance session, int u, int v) {

        if (session.moveCursor(
                Math.max(0, Math.min(session.getExtentU() - 1, u)),
                Math.max(0, Math.min(session.getExtentV() - 1, v))))
            fitView(session);
    }

    // Zooms in toward the cursor or back out, never past the whole extent or the least view
    void zoom(ConstructDraftSessionInstance session, int step) {

        int zoom = Math.max(0, session.getZoom() + step);

        while (zoom > 0 && (resolveFullSpan(session) >> zoom) < WorldSetting.CONSTRUCT_DRAFT_MIN_VIEW_CELLS)
            zoom--;

        session.setZoom(zoom);
        fitView(session);
    }

    private void fitView(ConstructDraftSessionInstance session) {

        int full = resolveFullSpan(session);
        int span = Math.max(WorldSetting.CONSTRUCT_DRAFT_MIN_VIEW_CELLS, full >> session.getZoom());

        if (span >= full) {
            session.setView(0, 0, full);
            return;
        }

        session.setView(
                scroll(session.getViewLeft(), session.getCursorU(), span, session.getExtentU()),
                scroll(session.getViewBottom(), session.getCursorV(), span, session.getExtentV()),
                span);
    }

    // The low edge of a view moved only as far as keeps the cursor in it, held within the extent
    private static int scroll(int low, int cursor, int span, int extent) {

        if (cursor < low)
            low = cursor;
        else if (cursor >= low + span)
            low = cursor - span + 1;

        return Math.max(0, Math.min(Math.max(0, extent - span), low));
    }

    private static int resolveFullSpan(ConstructDraftSessionInstance session) {
        return Math.max(session.getExtentU(), session.getExtentV());
    }

    // Draw \\

    void draw(ConstructDraftSessionInstance session) {

        int span = session.getViewSpan();
        int texels = WorldSetting.CONSTRUCT_DRAFT_SHEET_TEXELS;
        int size = span >= texels ? texels : span * (texels / span);
        int cellTexels = Math.max(1, size / span);
        ConstructBlueprintStruct blueprint = session.getBlueprint();
        ConstructDraftStoreyStruct storey = session.getDrawnStorey();
        ConstructDraftStoreyStruct below = session.getStorey() > 0
                ? blueprint.getStorey(session.getStorey() - 1)
                : null;
        byte[] pixels = session.getSheetPixels();

        session.setSheetSize(size, size);

        for (int y = 0; y < size; y++) {

            int v = session.getViewBottom() + (int) ((long) y * span / size);
            int texelV = y % cellTexels;

            for (int x = 0; x < size; x++) {

                int u = session.getViewLeft() + (int) ((long) x * span / size);
                int color = resolveColor(session, storey, below, u, v, x % cellTexels, texelV, cellTexels);

                writeTexel(pixels, (y * size + x) * EngineSetting.COLOR_CHANNEL_COUNT, color);
            }
        }
    }

    private int resolveColor(
            ConstructDraftSessionInstance session,
            ConstructDraftStoreyStruct storey,
            ConstructDraftStoreyStruct below,
            int u,
            int v,
            int texelU,
            int texelV,
            int cellTexels) {

        int cell = ConstructDraftStoreyStruct.packCell(u, v);

        if (u >= session.getExtentU() || v >= session.getExtentV())
            return WorldSetting.CONSTRUCT_DRAFT_COLOR_BORDER;

        if (storey.findFurniture(cell) != EngineSetting.INDEX_NOT_FOUND)
            return WorldSetting.CONSTRUCT_DRAFT_COLOR_FURNITURE;

        Int2IntOpenHashMap stairs = storey.getLayer(ConstructDraftLayer.STAIRS);

        if (stairs.containsKey(cell))
            return isTread(stairs.get(cell), texelU, texelV, cellTexels)
                    ? WorldSetting.CONSTRUCT_DRAFT_COLOR_STAIR_STEP
                    : WorldSetting.CONSTRUCT_DRAFT_LAYER_COLORS[ConstructDraftLayer.STAIRS.ordinal()];

        int color = resolveLayerColor(storey, cell);

        if (color == EngineSetting.INDEX_NOT_FOUND && isRoofed(storey.getRoofs(), cell))
            color = WorldSetting.CONSTRUCT_DRAFT_COLOR_ROOF;

        if (color == EngineSetting.INDEX_NOT_FOUND)
            color = below != null && resolveLayerColor(below, cell) != EngineSetting.INDEX_NOT_FOUND
                    ? WorldSetting.CONSTRUCT_DRAFT_COLOR_BELOW
                    : resolvePaper(session, u, v, texelU, texelV, cellTexels);

        Int2IntOpenHashMap wear = storey.getLayer(ConstructDraftLayer.WEAR);

        return wear.containsKey(cell) ? darken(color, wear.get(cell)) : color;
    }

    // The color of the first layer holding a cell, a doorway cut through whatever it stands in; INDEX_NOT_FOUND for
    // none
    private static int resolveLayerColor(ConstructDraftStoreyStruct storey, int cell) {

        if (storey.getLayer(ConstructDraftLayer.DOORWAYS).containsKey(cell))
            return WorldSetting.CONSTRUCT_DRAFT_LAYER_COLORS[ConstructDraftLayer.DOORWAYS.ordinal()];

        for (int i = ConstructDraftLayer.WINDOWS.ordinal(); i >= ConstructDraftLayer.FLOORS.ordinal(); i--) {

            ConstructDraftLayer layer = ConstructDraftLayer.VALUES[i];

            if (storey.getLayer(layer).containsKey(cell))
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

    // True for the texels along the side of a stair's cell its turn climbs toward
    private static boolean isTread(int turn, int texelU, int texelV, int cellTexels) {

        if (cellTexels < WorldSetting.CONSTRUCT_DRAFT_GRID_MIN_TEXELS)
            return false;

        int last = cellTexels - 1;

        return switch (turn) {
            case 0 -> texelU == last;
            case 1 -> texelV == last;
            case 2 -> texelU == 0;
            default -> texelV == 0;
        };
    }

    // The paper under nothing drawn: the border tinted, ruled at every block once a cell is large enough
    private static int resolvePaper(
            ConstructDraftSessionInstance session,
            int u,
            int v,
            int texelU,
            int texelV,
            int cellTexels) {

        int border = WorldSetting.CONSTRUCT_DRAFT_BORDER_CELLS;

        if (u < border || v < border || u >= session.getExtentU() - border || v >= session.getExtentV() - border)
            return WorldSetting.CONSTRUCT_DRAFT_COLOR_BORDER;

        boolean ruled = cellTexels >= WorldSetting.CONSTRUCT_DRAFT_GRID_MIN_TEXELS
                && (texelU == 0 && u % EngineSetting.SUB_BLOCK_DIVISIONS == 0
                        || texelV == 0 && v % EngineSetting.SUB_BLOCK_DIVISIONS == 0);

        return ruled ? WorldSetting.CONSTRUCT_DRAFT_COLOR_GRID : WorldSetting.CONSTRUCT_DRAFT_COLOR_PAPER;
    }

    // A color darkened by how worn its cell is
    private static int darken(int color, int wear) {

        float keep = 1f - WorldSetting.CONSTRUCT_DRAFT_WEAR_DARKEN * wear / WorldSetting.CONSTRUCT_DRAWING_WEAR_MAX;
        int red = (int) ((color >>> 24 & 0xFF) * keep);
        int green = (int) ((color >>> 16 & 0xFF) * keep);
        int blue = (int) ((color >>> 8 & 0xFF) * keep);

        return red << 24 | green << 16 | blue << 8 | color & 0xFF;
    }

    private static void writeTexel(byte[] pixels, int index, int color) {
        pixels[index] = (byte) (color >>> 24);
        pixels[index + 1] = (byte) (color >>> 16);
        pixels[index + 2] = (byte) (color >>> 8);
        pixels[index + 3] = (byte) color;
    }
}
