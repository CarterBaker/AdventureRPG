package engine.assets.image;

import java.io.DataInputStream;
import java.io.IOException;

import engine.root.EngineSetting;
import engine.root.StructPackage;

public class PngHeaderStruct extends StructPackage {

    /*
     * What a PNG file says of itself before its pixels: its size, how each
     * pixel is stored, and, for an indexed one, the colors its indices stand
     * for, transparency included.
     */

    // Size
    private final int width;
    private final int height;

    // Format
    private final int bitDepth;
    private final int colorType;
    private final boolean interlaced;

    // Palette
    private int[] palette;

    // Constructor \\

    PngHeaderStruct(DataInputStream dataInputStream) throws IOException {

        // Size
        this.width = dataInputStream.readInt();
        this.height = dataInputStream.readInt();

        // Format
        this.bitDepth = dataInputStream.readUnsignedByte();
        this.colorType = dataInputStream.readUnsignedByte();
        dataInputStream.readUnsignedShort();
        this.interlaced = dataInputStream.readUnsignedByte() != 0;
    }

    // Management \\

    void readPalette(DataInputStream dataInputStream, int length) throws IOException {

        this.palette = new int[EngineSetting.PIXMAP_TILE_MAX_COLORS];

        for (int i = 0; i < length / EngineSetting.COLOR_RGB_CHANNEL_COUNT; i++)
            palette[i] = dataInputStream.readUnsignedByte() << EngineSetting.RGBA_RED_SHIFT
                    | dataInputStream.readUnsignedByte() << EngineSetting.RGBA_GREEN_SHIFT
                    | dataInputStream.readUnsignedByte() << EngineSetting.RGBA_BLUE_SHIFT
                    | EngineSetting.PACKED_COLOR_CHANNEL_MASK;
    }

    void readTransparency(DataInputStream dataInputStream, int length) throws IOException {
        for (int i = 0; i < length; i++) {

            int alpha = dataInputStream.readUnsignedByte();

            if (palette != null)
                palette[i] = palette[i] & ~EngineSetting.PACKED_COLOR_CHANNEL_MASK | alpha;
        }
    }

    // Accessible \\

    int getChannelCount() {
        return switch (colorType) {
            case EngineSetting.PNG_COLOR_RGB -> EngineSetting.COLOR_RGB_CHANNEL_COUNT;
            case EngineSetting.PNG_COLOR_GREY_ALPHA -> EngineSetting.PNG_GREY_ALPHA_CHANNELS;
            case EngineSetting.PNG_COLOR_RGB_ALPHA -> EngineSetting.COLOR_CHANNEL_COUNT;
            default -> 1;
        };
    }

    int getRowBytes() {
        return (int) (((long) width * getChannelCount() * bitDepth + Byte.SIZE - 1) / Byte.SIZE);
    }

    int getPixelBytes() {
        return Math.max(1, getChannelCount() * bitDepth / Byte.SIZE);
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    int getBitDepth() {
        return bitDepth;
    }

    int getColorType() {
        return colorType;
    }

    boolean isInterlaced() {
        return interlaced;
    }

    int[] getPalette() {
        return palette;
    }
}
