package engine.assets.image;

import java.util.Arrays;
import java.util.zip.DataFormatException;

import engine.root.EngineSetting;
import engine.root.EngineUtility;

final class PixmapTileUtility extends EngineUtility {

    /*
     * Builds an image's tiles from colors, works out their cells' mean colors,
     * and packs and unpacks their indices. A tile's palette is kept in rising
     * order, so neighbouring greys are neighbouring indices, and its indices
     * are packed as their steps from the row above, which leaves smooth ground
     * almost nothing to store. A tile hanging past its image's edge repeats
     * its first color there.
     */

    // Scratch
    private static final ThreadLocal<PixmapTileScratchStruct> SCRATCH =
            ThreadLocal.withInitial(PixmapTileScratchStruct::new);

    // Build \\

    static PixmapTileStruct buildTile(Pixmap pixmap, int tileIndex) {

        PixmapTileScratchStruct pixmapTileScratchStruct = SCRATCH.get();
        int originX = tileIndex % pixmap.getTileColumns() << EngineSetting.PIXMAP_TILE_SHIFT;
        int originY = tileIndex / pixmap.getTileColumns() << EngineSetting.PIXMAP_TILE_SHIFT;
        int columns = Math.min(EngineSetting.PIXMAP_TILE_SIDE, pixmap.getWidth() - originX);
        int rows = Math.min(EngineSetting.PIXMAP_TILE_SIDE, pixmap.getHeight() - originY);

        Arrays.fill(pixmapTileScratchStruct.colors, pixmap.getPixel(originX, originY));

        for (int y = 0; y < rows; y++)
            for (int x = 0; x < columns; x++)
                pixmapTileScratchStruct.colors[y << EngineSetting.PIXMAP_TILE_SHIFT | x]
                        = pixmap.getPixel(originX + x, originY + y);

        return buildTile(pixmapTileScratchStruct);
    }

    static PixmapTileStruct buildTile(int[] colors, int offset, int stride, int columns, int rows) {

        PixmapTileScratchStruct pixmapTileScratchStruct = SCRATCH.get();

        if (columns < EngineSetting.PIXMAP_TILE_SIDE || rows < EngineSetting.PIXMAP_TILE_SIDE)
            Arrays.fill(pixmapTileScratchStruct.colors, colors[offset]);

        for (int y = 0; y < rows; y++)
            System.arraycopy(
                    colors, offset + y * stride, pixmapTileScratchStruct.colors,
                    y << EngineSetting.PIXMAP_TILE_SHIFT, columns);

        return buildTile(pixmapTileScratchStruct);
    }

    static PixmapTileStruct buildTile(int[] colors) {

        PixmapTileScratchStruct pixmapTileScratchStruct = SCRATCH.get();

        System.arraycopy(colors, 0, pixmapTileScratchStruct.colors, 0, colors.length);

        return buildTile(pixmapTileScratchStruct);
    }

    private static PixmapTileStruct buildTile(PixmapTileScratchStruct pixmapTileScratchStruct) {

        int[] colors = pixmapTileScratchStruct.colors;
        int colorCount = indexColors(pixmapTileScratchStruct);

        if (colorCount == EngineSetting.INDEX_NOT_FOUND)
            return new PixmapTileStruct(colors.clone());

        int[] palette = Arrays.copyOf(pixmapTileScratchStruct.palette, colorCount);

        if (colorCount == 1)
            return new PixmapTileStruct(palette, null);

        Arrays.sort(palette);

        for (int i = 0; i < colorCount; i++)
            pixmapTileScratchStruct.remap[i] =
                    (byte) Arrays.binarySearch(palette, pixmapTileScratchStruct.palette[i]);

        byte[] indices = new byte[EngineSetting.PIXMAP_TILE_PIXELS];

        for (int i = 0; i < indices.length; i++)
            indices[i] = pixmapTileScratchStruct.remap[pixmapTileScratchStruct.indices[i]
                    & EngineSetting.PACKED_COLOR_CHANNEL_MASK];

        return new PixmapTileStruct(palette, indices);
    }

    private static int indexColors(PixmapTileScratchStruct pixmapTileScratchStruct) {

        int[] colors = pixmapTileScratchStruct.colors;
        int first = colors[0];
        int uniform = 1;

        while (uniform < colors.length && colors[uniform] == first)
            uniform++;

        pixmapTileScratchStruct.palette[0] = first;

        if (uniform == colors.length)
            return 1;

        Arrays.fill(pixmapTileScratchStruct.slotIndices, (short) EngineSetting.INDEX_NOT_FOUND);

        int colorCount = 0;
        int lastColor = ~first;
        int lastIndex = 0;

        for (int i = 0; i < colors.length; i++) {

            int color = colors[i];

            if (color != lastColor) {

                int slot = findSlot(pixmapTileScratchStruct, color);

                if (pixmapTileScratchStruct.slotIndices[slot] == EngineSetting.INDEX_NOT_FOUND) {

                    if (colorCount == EngineSetting.PIXMAP_TILE_MAX_COLORS)
                        return EngineSetting.INDEX_NOT_FOUND;

                    pixmapTileScratchStruct.slotColors[slot] = color;
                    pixmapTileScratchStruct.slotIndices[slot] = (short) colorCount;
                    pixmapTileScratchStruct.palette[colorCount++] = color;
                }

                lastColor = color;
                lastIndex = pixmapTileScratchStruct.slotIndices[slot];
            }

            pixmapTileScratchStruct.indices[i] = (byte) lastIndex;
        }

        return colorCount;
    }

    private static int findSlot(PixmapTileScratchStruct pixmapTileScratchStruct, int color) {

        int slot = color * EngineSetting.PIXMAP_TILE_COLOR_HASH >>> EngineSetting.PIXMAP_TILE_COLOR_HASH_SHIFT;

        while (pixmapTileScratchStruct.slotIndices[slot] != EngineSetting.INDEX_NOT_FOUND
                && pixmapTileScratchStruct.slotColors[slot] != color)
            slot = (slot + 1) % EngineSetting.PIXMAP_TILE_COLOR_SLOTS;

        return slot;
    }

    static PixmapTileStruct copyWithColor(PixmapTileStruct pixmapTileStruct, int color) {

        if (pixmapTileStruct.isDirect())
            return new PixmapTileStruct(pixmapTileStruct.getColors().clone());

        int[] palette = pixmapTileStruct.getPalette();
        byte[] indices = pixmapTileStruct.isUniform()
                ? new byte[EngineSetting.PIXMAP_TILE_PIXELS]
                : pixmapTileStruct.unpack().clone();

        if (findColor(palette, color) != EngineSetting.INDEX_NOT_FOUND)
            return new PixmapTileStruct(palette, indices);

        if (palette.length < EngineSetting.PIXMAP_TILE_MAX_COLORS) {

            int[] grown = Arrays.copyOf(palette, palette.length + 1);

            grown[palette.length] = color;
            return new PixmapTileStruct(grown, indices);
        }

        int[] colors = new int[EngineSetting.PIXMAP_TILE_PIXELS];

        for (int i = 0; i < colors.length; i++)
            colors[i] = palette[indices[i] & EngineSetting.PACKED_COLOR_CHANNEL_MASK];

        PixmapTileStruct rebuiltPixmapTileStruct = buildTile(colors);

        return rebuiltPixmapTileStruct.isDirect()
                || rebuiltPixmapTileStruct.getPalette().length == EngineSetting.PIXMAP_TILE_MAX_COLORS
                        ? new PixmapTileStruct(colors)
                        : copyWithColor(rebuiltPixmapTileStruct, color);
    }

    static int findColor(int[] palette, int color) {

        for (int i = 0; i < palette.length; i++)
            if (palette[i] == color)
                return i;

        return EngineSetting.INDEX_NOT_FOUND;
    }

    // Layout \\

    static int toTileCount(int pixels) {
        return (pixels + EngineSetting.PIXMAP_TILE_MASK) >> EngineSetting.PIXMAP_TILE_SHIFT;
    }

    // Cells \\

    static int[] resolveCellColors(PixmapTileStruct pixmapTileStruct) {

        int cells = EngineSetting.PIXMAP_TILE_CELLS_PER_SIDE;
        int taps = EngineSetting.PIXMAP_TILE_CELL_TAPS_PER_SIDE;
        int step = EngineSetting.PIXMAP_TILE_CELL_SIDE / taps;
        int[] cellColors = new int[cells * cells];

        for (int cell = 0; cell < cellColors.length; cell++) {

            int originX = cell % cells * EngineSetting.PIXMAP_TILE_CELL_SIDE + step / EngineSetting.HALVES_PER_WHOLE;
            int originY = cell / cells * EngineSetting.PIXMAP_TILE_CELL_SIDE + step / EngineSetting.HALVES_PER_WHOLE;
            int red = 0;
            int green = 0;
            int blue = 0;
            int alpha = 0;

            for (int tap = 0; tap < taps * taps; tap++) {

                int color = pixmapTileStruct.getColor(
                        originY + tap / taps * step << EngineSetting.PIXMAP_TILE_SHIFT
                                | originX + tap % taps * step);

                red += color >>> EngineSetting.RGBA_RED_SHIFT;
                green += color >>> EngineSetting.RGBA_GREEN_SHIFT & EngineSetting.PACKED_COLOR_CHANNEL_MASK;
                blue += color >>> EngineSetting.RGBA_BLUE_SHIFT & EngineSetting.PACKED_COLOR_CHANNEL_MASK;
                alpha += color & EngineSetting.PACKED_COLOR_CHANNEL_MASK;
            }

            cellColors[cell] = red / (taps * taps) << EngineSetting.RGBA_RED_SHIFT
                    | green / (taps * taps) << EngineSetting.RGBA_GREEN_SHIFT
                    | blue / (taps * taps) << EngineSetting.RGBA_BLUE_SHIFT
                    | alpha / (taps * taps);
        }

        return cellColors;
    }

    // Pack \\

    static byte[] pack(byte[] indices) {

        PixmapTileScratchStruct pixmapTileScratchStruct = SCRATCH.get();
        byte[] steps = pixmapTileScratchStruct.steps;

        System.arraycopy(indices, 0, steps, 0, EngineSetting.PIXMAP_TILE_SIDE);

        for (int i = EngineSetting.PIXMAP_TILE_SIDE; i < steps.length; i++)
            steps[i] = (byte) (indices[i] - indices[i - EngineSetting.PIXMAP_TILE_SIDE]);

        pixmapTileScratchStruct.deflater.reset();
        pixmapTileScratchStruct.deflater.setInput(steps);
        pixmapTileScratchStruct.deflater.finish();

        int length = pixmapTileScratchStruct.deflater.deflate(pixmapTileScratchStruct.packed);

        return Arrays.copyOf(pixmapTileScratchStruct.packed, length);
    }

    static byte[] unpack(byte[] packed) {

        PixmapTileScratchStruct pixmapTileScratchStruct = SCRATCH.get();
        byte[] indices = new byte[EngineSetting.PIXMAP_TILE_PIXELS];

        pixmapTileScratchStruct.inflater.reset();
        pixmapTileScratchStruct.inflater.setInput(packed);

        try {
            pixmapTileScratchStruct.inflater.inflate(indices);
        } catch (DataFormatException e) {
            throwException("An image tile packed in memory could not be unpacked", e);
        }

        for (int i = EngineSetting.PIXMAP_TILE_SIDE; i < indices.length; i++)
            indices[i] += indices[i - EngineSetting.PIXMAP_TILE_SIDE];

        return indices;
    }
}
