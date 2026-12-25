package engine.assets.image;

import java.util.zip.Deflater;
import java.util.zip.Inflater;

import engine.root.EngineSetting;
import engine.root.StructPackage;

class PixmapTileScratchStruct extends StructPackage {

    /*
     * One thread's workspace for tiles: a tile's own colors, the distinct
     * colors found in it with the open-addressed table that finds them, its
     * indices, and the bytes and coders its indices are packed through.
     */

    // Colors
    final int[] colors;
    final int[] palette;
    final int[] slotColors;
    final short[] slotIndices;

    // Indices
    final byte[] indices;
    final byte[] remap;

    // Pack
    final byte[] steps;
    final byte[] packed;
    final Deflater deflater;
    final Inflater inflater;

    // Constructor \\

    PixmapTileScratchStruct() {

        // Colors
        this.colors = new int[EngineSetting.PIXMAP_TILE_PIXELS];
        this.palette = new int[EngineSetting.PIXMAP_TILE_MAX_COLORS];
        this.slotColors = new int[EngineSetting.PIXMAP_TILE_COLOR_SLOTS];
        this.slotIndices = new short[EngineSetting.PIXMAP_TILE_COLOR_SLOTS];

        // Indices
        this.indices = new byte[EngineSetting.PIXMAP_TILE_PIXELS];
        this.remap = new byte[EngineSetting.PIXMAP_TILE_MAX_COLORS];

        // Pack
        this.steps = new byte[EngineSetting.PIXMAP_TILE_PIXELS];
        this.packed = new byte[EngineSetting.PIXMAP_TILE_PIXELS * EngineSetting.HALVES_PER_WHOLE];
        this.deflater = new Deflater(Deflater.BEST_SPEED, true);
        this.inflater = new Inflater(true);
    }
}
