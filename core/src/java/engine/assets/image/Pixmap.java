package engine.assets.image;

import engine.root.EngineSetting;
import engine.util.memory.BufferUtility;
import javax.imageio.ImageIO;

import engine.graphics.color.Color;
import engine.root.EngineUtility;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;

public class Pixmap {

    /*
     * CPU-side RGBA8888 pixel buffer. Loaded from file or allocated blank.
     * Owns a direct ByteBuffer ready for GPU upload. Dispose is a no-op —
     * GC handles the direct buffer at session end.
     */

    public enum Format {
        RGBA8888
    }

    // Dimensions
    private final int width;
    private final int height;

    // Pixels
    private final ByteBuffer pixels;

    // Constructor \\

    public Pixmap(int width, int height, Format format) {

        this.width = width;
        this.height = height;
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

    public Color getPixelColor(int x, int y) {

        int rgba = getPixel(x, y);
        float r = ((rgba >> EngineSetting.RGBA_RED_SHIFT) & EngineSetting.PACKED_COLOR_CHANNEL_MASK)
                / EngineSetting.COLOR_CHANNEL_BYTE_MAX;
        float g = ((rgba >> EngineSetting.RGBA_GREEN_SHIFT) & EngineSetting.PACKED_COLOR_CHANNEL_MASK)
                / EngineSetting.COLOR_CHANNEL_BYTE_MAX;
        float b = ((rgba >> EngineSetting.RGBA_BLUE_SHIFT) & EngineSetting.PACKED_COLOR_CHANNEL_MASK)
                / EngineSetting.COLOR_CHANNEL_BYTE_MAX;
        float a = (rgba & EngineSetting.PACKED_COLOR_CHANNEL_MASK) / EngineSetting.COLOR_CHANNEL_BYTE_MAX;

        return new Color(r, g, b, a);
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    public ByteBuffer getPixels() {
        return pixels;
    }

    public void dispose() {
    }
}