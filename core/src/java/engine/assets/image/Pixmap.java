package engine.assets.image;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import javax.imageio.ImageIO;

import engine.root.EngineSetting;
import engine.root.EngineUtility;
import engine.util.memory.BufferUtility;

public class Pixmap {

    /*
     * CPU-side RGBA8888 pixel buffer. Loaded from file or allocated blank.
     * Owns a direct ByteBuffer ready for GPU upload. Dispose is a no-op — GC
     * handles the direct buffer at session end. The image can also be read and
     * put back a square tile at a time, which is how an edit's history keeps
     * the pixels it changed. An image too large to hold flat is a TilePixmap,
     * which keeps no buffer of its own.
     */

    public enum Format {
        RGBA8888
    }

    // Dimensions
    private final int width;
    private final int height;
    private final int tileColumns;

    // Pixels
    private final ByteBuffer pixels;

    // Constructor \\

    protected Pixmap(int width, int height) {

        // Dimensions
        this.width = width;
        this.height = height;
        this.tileColumns = PixmapTileUtility.toTileCount(width);

        // Pixels
        this.pixels = null;
    }

    public Pixmap(int width, int height, Format format) {

        this.width = width;
        this.height = height;
        this.tileColumns = PixmapTileUtility.toTileCount(width);
        this.pixels = BufferUtility.newByteBuffer(width * height * EngineSetting.COLOR_CHANNEL_COUNT);
    }

    public Pixmap(File file) {

        BufferedImage image;

        try {
            image = ImageIO.read(file);
        } catch (IOException e) {
            image = EngineUtility.throwException("Failed loading image: " + file.getPath(), e);
        }

        this.width = image.getWidth();
        this.height = image.getHeight();
        this.tileColumns = PixmapTileUtility.toTileCount(width);
        this.pixels = BufferUtility.newByteBuffer(width * height * EngineSetting.COLOR_CHANNEL_COUNT);

        PixmapUtility.writeRGBA(image, false, pixels);
    }

    // Draw \\

    public void drawPixel(int x, int y, int rgba8888) {

        int index = (y * width + x) * EngineSetting.BYTES_PER_PIXEL_RGBA;

        pixels.put(index + EngineSetting.RGBA_RED_OFFSET, (byte) (rgba8888 >> EngineSetting.RGBA_RED_SHIFT));
        pixels.put(index + EngineSetting.RGBA_GREEN_OFFSET, (byte) (rgba8888 >> EngineSetting.RGBA_GREEN_SHIFT));
        pixels.put(index + EngineSetting.RGBA_BLUE_OFFSET, (byte) (rgba8888 >> EngineSetting.RGBA_BLUE_SHIFT));
        pixels.put(index + EngineSetting.RGBA_ALPHA_OFFSET, (byte) rgba8888);
    }

    // Tiles \\

    public PixmapTileStruct captureTile(int tileIndex) {
        return PixmapTileUtility.buildTile(this, tileIndex);
    }

    public void restoreTile(int tileIndex, PixmapTileStruct pixmapTileStruct) {

        int originX = tileIndex % tileColumns << EngineSetting.PIXMAP_TILE_SHIFT;
        int originY = tileIndex / tileColumns << EngineSetting.PIXMAP_TILE_SHIFT;
        int columns = Math.min(EngineSetting.PIXMAP_TILE_SIDE, width - originX);
        int rows = Math.min(EngineSetting.PIXMAP_TILE_SIDE, height - originY);

        for (int y = 0; y < rows; y++)
            for (int x = 0; x < columns; x++)
                drawPixel(originX + x, originY + y,
                        pixmapTileStruct.getColor(y << EngineSetting.PIXMAP_TILE_SHIFT | x));
    }

    // Read \\

    public void readPixels(int x, int y, int columns, int rows, ByteBuffer out) {

        int rowBytes = columns * EngineSetting.BYTES_PER_PIXEL_RGBA;

        for (int row = 0; row < rows; row++) {
            out.put(
                    out.position(), pixels, ((y + row) * width + x) * EngineSetting.BYTES_PER_PIXEL_RGBA, rowBytes);
            out.position(out.position() + rowBytes);
        }
    }

    // Accessible \\

    public int getPixel(int x, int y) {

        int index = (y * width + x) * EngineSetting.BYTES_PER_PIXEL_RGBA;
        int r = pixels.get(index + EngineSetting.RGBA_RED_OFFSET) & EngineSetting.PACKED_COLOR_CHANNEL_MASK;
        int g = pixels.get(index + EngineSetting.RGBA_GREEN_OFFSET) & EngineSetting.PACKED_COLOR_CHANNEL_MASK;
        int b = pixels.get(index + EngineSetting.RGBA_BLUE_OFFSET) & EngineSetting.PACKED_COLOR_CHANNEL_MASK;
        int a = pixels.get(index + EngineSetting.RGBA_ALPHA_OFFSET) & EngineSetting.PACKED_COLOR_CHANNEL_MASK;

        return (r << EngineSetting.RGBA_RED_SHIFT) | (g << EngineSetting.RGBA_GREEN_SHIFT)
                | (b << EngineSetting.RGBA_BLUE_SHIFT) | a;
    }

    public int getPixelRGB(int x, int y) {
        return getPixel(x, y) >>> EngineSetting.RGBA_RGB_SHIFT;
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    public int getTileColumns() {
        return tileColumns;
    }

    public int getTileIndex(int x, int y) {
        return (y >> EngineSetting.PIXMAP_TILE_SHIFT) * tileColumns + (x >> EngineSetting.PIXMAP_TILE_SHIFT);
    }

    public ByteBuffer getPixels() {
        return pixels;
    }

    public void dispose() {
    }
}
