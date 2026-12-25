package engine.assets.image;

import java.nio.ByteBuffer;
import java.util.Arrays;

import engine.root.EngineSetting;

public class TilePixmap extends Pixmap {

    /*
     * An image too large to hold flat, kept as square tiles: a tile of one
     * color costs a few bytes, and of the others only the ones read lately
     * stay unpacked, the longest unpacked being packed again as others are
     * read. Any thread may read it, an unpacked tile without a lock. It
     * starts, and after a release stands, as one color throughout, and is
     * filled a block at a time from any thread; a block's tiles are built
     * whole where the block covers them. Drawing a pixel writes its tile in
     * place, or a copy of it once someone has captured it, and marks the image
     * modified until whoever saves it says so.
     */

    // Tiles
    private final int emptyColor;
    private final PixmapTileStruct[] pixmapTileStructs;

    // Unpacked
    private final PixmapTileStruct[] unpackedPixmapTileStructs;
    private int unpackedCount;
    private int nextUnpackedSlot;

    // State
    private volatile boolean modified;

    // Constructor \\

    public TilePixmap(int width, int height, int emptyColor) {

        super(width, height);

        // Tiles
        this.emptyColor = emptyColor;
        this.pixmapTileStructs =
                new PixmapTileStruct[getTileColumns() * PixmapTileUtility.toTileCount(height)];

        // Unpacked
        this.unpackedPixmapTileStructs = new PixmapTileStruct[
                Math.min(pixmapTileStructs.length, EngineSetting.PIXMAP_UNPACKED_TILES)];

        Arrays.fill(pixmapTileStructs, new PixmapTileStruct(new int[] { emptyColor }, null));
    }

    // Write \\

    public void writeBlock(int minX, int minY, int columns, int rows, int[] colors) {

        int maxX = minX + columns;
        int maxY = minY + rows;

        for (int tileY = minY >> EngineSetting.PIXMAP_TILE_SHIFT;
                tileY << EngineSetting.PIXMAP_TILE_SHIFT < maxY; tileY++)
            for (int tileX = minX >> EngineSetting.PIXMAP_TILE_SHIFT;
                    tileX << EngineSetting.PIXMAP_TILE_SHIFT < maxX; tileX++) {

                int fromX = tileX << EngineSetting.PIXMAP_TILE_SHIFT;
                int fromY = tileY << EngineSetting.PIXMAP_TILE_SHIFT;
                int toX = Math.min(getWidth(), fromX + EngineSetting.PIXMAP_TILE_SIDE);
                int toY = Math.min(getHeight(), fromY + EngineSetting.PIXMAP_TILE_SIDE);

                if (fromX >= minX && fromY >= minY && toX <= maxX && toY <= maxY)
                    putTile(
                            getTileIndex(fromX, fromY),
                            PixmapTileUtility.buildTile(
                                    colors, (fromY - minY) * columns + fromX - minX, columns, toX - fromX,
                                    toY - fromY));
                else
                    drawBlock(
                            Math.max(minX, fromX), Math.max(minY, fromY), Math.min(maxX, toX), Math.min(maxY, toY),
                            minX, minY, columns, colors);
            }
    }

    private void putTile(int tileIndex, PixmapTileStruct pixmapTileStruct) {

        if (!pixmapTileStruct.isUniform() && !pixmapTileStruct.isDirect() && !admitIfRoom(pixmapTileStruct))
            pixmapTileStruct.pack();

        synchronized (this) {
            pixmapTileStructs[tileIndex] = pixmapTileStruct;
        }
    }

    private void drawBlock(
            int fromX,
            int fromY,
            int toX,
            int toY,
            int originX,
            int originY,
            int stride,
            int[] colors) {
        for (int y = fromY; y < toY; y++)
            for (int x = fromX; x < toX; x++)
                drawPixel(x, y, colors[(y - originY) * stride + x - originX]);
    }

    @Override
    public synchronized void drawPixel(int x, int y, int rgba8888) {

        int tileIndex = getTileIndex(x, y);
        int pixel = toTilePixel(x, y);
        PixmapTileStruct pixmapTileStruct = pixmapTileStructs[tileIndex];

        if (readTile(pixmapTileStruct, pixel) == rgba8888)
            return;

        if (pixmapTileStruct.isShared() || !pixmapTileStruct.holdsColor(rgba8888))
            pixmapTileStruct = replaceTile(tileIndex, pixmapTileStruct, rgba8888);

        if (pixmapTileStruct.isDirect())
            pixmapTileStruct.writeDirect(pixel, rgba8888);
        else
            pixmapTileStruct.write(pixel, PixmapTileUtility.findColor(pixmapTileStruct.getPalette(), rgba8888));

        this.modified = true;
    }

    private PixmapTileStruct replaceTile(int tileIndex, PixmapTileStruct pixmapTileStruct, int color) {

        PixmapTileStruct copyPixmapTileStruct = PixmapTileUtility.copyWithColor(pixmapTileStruct, color);
        int slot = pixmapTileStruct.getUnpackedSlot();

        if (!copyPixmapTileStruct.isDirect()) {
            if (!pixmapTileStruct.isShared()
                    && slot != EngineSetting.INDEX_NOT_FOUND
                    && unpackedPixmapTileStructs[slot] == pixmapTileStruct)
                holdUnpacked(slot, copyPixmapTileStruct);
            else
                admit(copyPixmapTileStruct);
        }

        pixmapTileStructs[tileIndex] = copyPixmapTileStruct;

        return copyPixmapTileStruct;
    }

    public synchronized void fillTile(int tileIndex, int color) {

        pixmapTileStructs[tileIndex] = new PixmapTileStruct(new int[] { color }, null);
        this.modified = true;
    }

    // Tiles \\

    @Override
    public synchronized PixmapTileStruct captureTile(int tileIndex) {

        pixmapTileStructs[tileIndex].share();

        return pixmapTileStructs[tileIndex];
    }

    @Override
    public synchronized void restoreTile(int tileIndex, PixmapTileStruct pixmapTileStruct) {

        pixmapTileStructs[tileIndex] = pixmapTileStruct;
        this.modified = true;
    }

    public synchronized void release() {

        Arrays.fill(pixmapTileStructs, new PixmapTileStruct(new int[] { emptyColor }, null));
        Arrays.fill(unpackedPixmapTileStructs, null);
        this.unpackedCount = 0;
        this.nextUnpackedSlot = 0;
        this.modified = false;
    }

    public void markSaved() {
        this.modified = false;
    }

    // Unpacked \\

    private synchronized boolean admitIfRoom(PixmapTileStruct pixmapTileStruct) {

        if (unpackedCount == unpackedPixmapTileStructs.length)
            return false;

        admit(pixmapTileStruct);

        return true;
    }

    private void admit(PixmapTileStruct pixmapTileStruct) {

        PixmapTileStruct oldestPixmapTileStruct = unpackedPixmapTileStructs[nextUnpackedSlot];

        if (oldestPixmapTileStruct != null)
            oldestPixmapTileStruct.pack();
        else
            this.unpackedCount++;

        holdUnpacked(nextUnpackedSlot, pixmapTileStruct);
        this.nextUnpackedSlot = (nextUnpackedSlot + 1) % unpackedPixmapTileStructs.length;
    }

    private void holdUnpacked(int slot, PixmapTileStruct pixmapTileStruct) {

        unpackedPixmapTileStructs[slot] = pixmapTileStruct;
        pixmapTileStruct.setUnpackedSlot(slot);
    }

    private synchronized byte[] unpackTile(PixmapTileStruct pixmapTileStruct) {

        byte[] indices = pixmapTileStruct.getIndices();

        if (indices != null)
            return indices;

        admit(pixmapTileStruct);

        return pixmapTileStruct.unpack();
    }

    // Read \\

    private int readTile(PixmapTileStruct pixmapTileStruct, int pixel) {

        if (pixmapTileStruct.isUniform())
            return pixmapTileStruct.getPalette()[0];

        byte[] indices = pixmapTileStruct.getIndices();

        if (indices == null) {

            if (pixmapTileStruct.isDirect())
                return pixmapTileStruct.getColors()[pixel];

            indices = unpackTile(pixmapTileStruct);
        }

        return pixmapTileStruct.getPalette()[indices[pixel] & EngineSetting.PACKED_COLOR_CHANNEL_MASK];
    }

    @Override
    public void readPixels(int x, int y, int columns, int rows, ByteBuffer out) {
        for (int row = 0; row < rows; row++)
            for (int column = 0; column < columns; column++) {

                int color = getPixel(x + column, y + row);

                out.put((byte) (color >> EngineSetting.RGBA_RED_SHIFT));
                out.put((byte) (color >> EngineSetting.RGBA_GREEN_SHIFT));
                out.put((byte) (color >> EngineSetting.RGBA_BLUE_SHIFT));
                out.put((byte) color);
            }
    }

    // Utility \\

    private static int toTilePixel(int x, int y) {
        return (y & EngineSetting.PIXMAP_TILE_MASK) << EngineSetting.PIXMAP_TILE_SHIFT
                | x & EngineSetting.PIXMAP_TILE_MASK;
    }

    // Accessible \\

    @Override
    public int getPixel(int x, int y) {
        return readTile(pixmapTileStructs[getTileIndex(x, y)], toTilePixel(x, y));
    }

    public int getCellColor(int x, int y) {

        PixmapTileStruct pixmapTileStruct = pixmapTileStructs[getTileIndex(x, y)];

        if (pixmapTileStruct.isUniform())
            return pixmapTileStruct.getPalette()[0];

        int cellX = (x & EngineSetting.PIXMAP_TILE_MASK) >> EngineSetting.PIXMAP_TILE_CELL_SHIFT;
        int cellY = (y & EngineSetting.PIXMAP_TILE_MASK) >> EngineSetting.PIXMAP_TILE_CELL_SHIFT;

        synchronized (this) {
            return pixmapTileStruct.getCellColors()[cellY * EngineSetting.PIXMAP_TILE_CELLS_PER_SIDE + cellX];
        }
    }

    public boolean isTileUniform(int tileIndex) {
        return pixmapTileStructs[tileIndex].isUniform();
    }

    public int[] getTilePalette(int tileIndex) {
        return pixmapTileStructs[tileIndex].getPalette();
    }

    public boolean isModified() {
        return modified;
    }

    @Override
    public ByteBuffer getPixels() {
        throw new UnsupportedOperationException("A tiled image holds no flat pixels; read them with readPixels");
    }
}
