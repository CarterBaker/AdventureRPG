package engine.assets.image;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.zip.CRC32;
import java.util.zip.Deflater;
import java.util.zip.Inflater;
import java.util.zip.InflaterInputStream;

import engine.root.EngineSetting;
import engine.root.EngineUtility;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;

public final class PngUtility extends EngineUtility {

    /*
     * Reads a PNG into part of a tiled image and writes part of one back, a
     * band of rows at a time, so an image far larger than memory could hold
     * flat never stands whole anywhere. Reading takes every ordinary PNG:
     * grey, color or indexed, at any bit depth, with or without transparency,
     * but not an interlaced one, whose rows do not come in order. Writing
     * stores greys as greys, up to two hundred and fifty-six colors as indices
     * and anything else as full color. Any thread; a failure is thrown to the
     * caller.
     */

    // Read \\

    public static PngHeaderStruct readHeader(File file) throws IOException {
        try (DataInputStream dataInputStream = open(file)) {
            return readHeader(dataInputStream, file);
        }
    }

    public static void readTiles(File file, TilePixmap tilePixmap, int originX, int originY) throws IOException {
        try (DataInputStream dataInputStream = open(file)) {

            PngHeaderStruct pngHeaderStruct = readHeader(dataInputStream, file);
            Inflater inflater = new Inflater();

            if (pngHeaderStruct.isInterlaced())
                throw new IOException("PNG \"" + file.getPath() + "\" is interlaced — save it without interlacing");

            try (InputStream inputStream = new InflaterInputStream(
                    new PngDataInputStream(dataInputStream, seekData(dataInputStream, pngHeaderStruct)),
                    inflater,
                    EngineSetting.PNG_STREAM_BUFFER_BYTES)) {
                readBands(inputStream, pngHeaderStruct, tilePixmap, originX, originY);
            } finally {
                inflater.end();
            }
        }
    }

    private static DataInputStream open(File file) throws IOException {
        return new DataInputStream(
                new BufferedInputStream(new FileInputStream(file), EngineSetting.PNG_STREAM_BUFFER_BYTES));
    }

    private static PngHeaderStruct readHeader(DataInputStream dataInputStream, File file) throws IOException {

        if (dataInputStream.readLong() != EngineSetting.PNG_SIGNATURE
                || dataInputStream.readInt() != EngineSetting.PNG_HEADER_BYTES
                || dataInputStream.readInt() != EngineSetting.PNG_CHUNK_HEADER)
            throw new IOException("File \"" + file.getPath() + "\" is not a PNG image");

        PngHeaderStruct pngHeaderStruct = new PngHeaderStruct(dataInputStream);

        dataInputStream.skipNBytes(EngineSetting.PNG_CHECKSUM_BYTES);

        return pngHeaderStruct;
    }

    private static int seekData(DataInputStream dataInputStream, PngHeaderStruct pngHeaderStruct)
            throws IOException {
        while (true) {

            int length = dataInputStream.readInt();
            int chunk = dataInputStream.readInt();

            switch (chunk) {
                case EngineSetting.PNG_CHUNK_DATA -> {
                    return length;
                }
                case EngineSetting.PNG_CHUNK_END -> throw new EOFException("The image holds no pixels");
                case EngineSetting.PNG_CHUNK_PALETTE -> pngHeaderStruct.readPalette(dataInputStream, length);
                case EngineSetting.PNG_CHUNK_TRANSPARENCY -> pngHeaderStruct.readTransparency(dataInputStream, length);
                default -> dataInputStream.skipNBytes(length);
            }

            dataInputStream.skipNBytes(EngineSetting.PNG_CHECKSUM_BYTES);
        }
    }

    private static void readBands(
            InputStream inputStream,
            PngHeaderStruct pngHeaderStruct,
            TilePixmap tilePixmap,
            int originX,
            int originY) throws IOException {

        int width = pngHeaderStruct.getWidth();
        int height = pngHeaderStruct.getHeight();
        int[] colors = new int[width * EngineSetting.PIXMAP_TILE_SIDE];
        byte[] row = new byte[pngHeaderStruct.getRowBytes()];
        byte[] previousRow = new byte[row.length];
        int bandRows = 0;

        for (int y = 0; y < height; y++) {

            int filter = inputStream.read();

            if (filter < 0 || inputStream.readNBytes(row, 0, row.length) != row.length)
                throw new EOFException("The image ends before its last row");

            unfilter(filter, row, previousRow, pngHeaderStruct.getPixelBytes());
            toColors(row, pngHeaderStruct, colors, bandRows * width);
            bandRows++;

            if ((originY + y + 1 & EngineSetting.PIXMAP_TILE_MASK) == 0 || y == height - 1) {
                tilePixmap.writeBlock(originX, originY + y + 1 - bandRows, width, bandRows, colors);
                bandRows = 0;
            }

            byte[] swapped = previousRow;

            previousRow = row;
            row = swapped;
        }
    }

    private static void unfilter(int filter, byte[] row, byte[] previousRow, int pixelBytes) throws IOException {
        switch (filter) {
            case EngineSetting.PNG_FILTER_NONE -> {
            }
            case EngineSetting.PNG_FILTER_SUB -> {
                for (int i = pixelBytes; i < row.length; i++)
                    row[i] += row[i - pixelBytes];
            }
            case EngineSetting.PNG_FILTER_UP -> {
                for (int i = 0; i < row.length; i++)
                    row[i] += previousRow[i];
            }
            case EngineSetting.PNG_FILTER_AVERAGE -> {
                for (int i = 0; i < row.length; i++)
                    row[i] += (byte) ((toLeft(row, i, pixelBytes) + Byte.toUnsignedInt(previousRow[i])) >> 1);
            }
            case EngineSetting.PNG_FILTER_PAETH -> {
                for (int i = 0; i < row.length; i++)
                    row[i] += (byte) predictPaeth(
                            toLeft(row, i, pixelBytes),
                            Byte.toUnsignedInt(previousRow[i]),
                            toLeft(previousRow, i, pixelBytes));
            }
            default -> throw new IOException("The image has an unknown row filter " + filter);
        }
    }

    private static int toLeft(byte[] row, int index, int pixelBytes) {
        return index < pixelBytes ? 0 : Byte.toUnsignedInt(row[index - pixelBytes]);
    }

    private static int predictPaeth(int left, int up, int upLeft) {

        int leftDistance = Math.abs(up - upLeft);
        int upDistance = Math.abs(left - upLeft);
        int upLeftDistance = Math.abs(left + up - upLeft - upLeft);

        if (leftDistance <= upDistance && leftDistance <= upLeftDistance)
            return left;

        return upDistance <= upLeftDistance ? up : upLeft;
    }

    private static void toColors(byte[] row, PngHeaderStruct pngHeaderStruct, int[] colors, int offset) {

        int width = pngHeaderStruct.getWidth();
        int stride = pngHeaderStruct.getPixelBytes();
        int sampleBytes = Math.max(1, pngHeaderStruct.getBitDepth() / Byte.SIZE);

        switch (pngHeaderStruct.getColorType()) {
            case EngineSetting.PNG_COLOR_INDEXED -> {
                for (int x = 0; x < width; x++)
                    colors[offset + x] = pngHeaderStruct.getPalette()[
                            toPackedSample(row, x, pngHeaderStruct.getBitDepth())];
            }
            case EngineSetting.PNG_COLOR_GREY -> {

                int levels = (1 << Math.min(Byte.SIZE, pngHeaderStruct.getBitDepth())) - 1;

                for (int x = 0; x < width; x++) {
                    int sample = pngHeaderStruct.getBitDepth() > Byte.SIZE
                            ? Byte.toUnsignedInt(row[x * stride])
                            : toPackedSample(row, x, pngHeaderStruct.getBitDepth());

                    colors[offset + x] = toGrey(
                            sample * EngineSetting.PACKED_COLOR_CHANNEL_MASK / levels,
                            EngineSetting.PACKED_COLOR_CHANNEL_MASK);
                }
            }
            case EngineSetting.PNG_COLOR_GREY_ALPHA -> {
                for (int x = 0; x < width; x++)
                    colors[offset + x] = toGrey(
                            Byte.toUnsignedInt(row[x * stride]), Byte.toUnsignedInt(row[x * stride + sampleBytes]));
            }
            default -> {

                boolean transparent = pngHeaderStruct.getColorType() == EngineSetting.PNG_COLOR_RGB_ALPHA;

                for (int x = 0, index = 0; x < width; x++, index += stride)
                    colors[offset + x] = Byte.toUnsignedInt(row[index]) << EngineSetting.RGBA_RED_SHIFT
                            | Byte.toUnsignedInt(row[index + sampleBytes]) << EngineSetting.RGBA_GREEN_SHIFT
                            | Byte.toUnsignedInt(row[index + sampleBytes * EngineSetting.RGBA_BLUE_OFFSET])
                                    << EngineSetting.RGBA_BLUE_SHIFT
                            | (
                                    transparent
                                            ? Byte.toUnsignedInt(
                                                    row[index + sampleBytes * EngineSetting.RGBA_ALPHA_OFFSET])
                                            : EngineSetting.PACKED_COLOR_CHANNEL_MASK);
            }
        }
    }

    private static int toPackedSample(byte[] row, int x, int bitDepth) {

        int bit = x * bitDepth;

        return Byte.toUnsignedInt(row[bit / Byte.SIZE]) >> Byte.SIZE - bitDepth - bit % Byte.SIZE
                & (1 << bitDepth) - 1;
    }

    private static int toGrey(int level, int alpha) {
        return level << EngineSetting.RGBA_RED_SHIFT | level << EngineSetting.RGBA_GREEN_SHIFT
                | level << EngineSetting.RGBA_BLUE_SHIFT | alpha;
    }

    // Write \\

    public static void writeTiles(
            File file,
            TilePixmap tilePixmap,
            int originX,
            int originY,
            int width,
            int height) throws IOException {

        int[] palette = collectPalette(tilePixmap, originX, originY, width, height);
        int colorType = resolveColorType(palette);

        try (DataOutputStream dataOutputStream = new DataOutputStream(
                new BufferedOutputStream(new FileOutputStream(file), EngineSetting.PNG_STREAM_BUFFER_BYTES))) {

            dataOutputStream.writeLong(EngineSetting.PNG_SIGNATURE);
            writeHeader(dataOutputStream, width, height, colorType);

            if (colorType == EngineSetting.PNG_COLOR_INDEXED)
                writePalette(dataOutputStream, palette);

            writeRows(dataOutputStream, tilePixmap, originX, originY, width, height, colorType, palette);
            writeChunk(dataOutputStream, EngineSetting.PNG_CHUNK_END, new byte[0], 0);
        }
    }

    private static int[] collectPalette(TilePixmap tilePixmap, int originX, int originY, int width, int height) {

        IntOpenHashSet colors = new IntOpenHashSet();
        int side = EngineSetting.PIXMAP_TILE_SIDE;
        int[] lastPalette = null;

        for (int y = originY & ~EngineSetting.PIXMAP_TILE_MASK; y < originY + height; y += side)
            for (int x = originX & ~EngineSetting.PIXMAP_TILE_MASK; x < originX + width; x += side) {

                int[] palette = tilePixmap.getTilePalette(tilePixmap.getTileIndex(x, y));

                if (palette == null)
                    return null;

                if (palette == lastPalette)
                    continue;

                for (int color : palette)
                    colors.add(color);

                lastPalette = palette;
            }

        int[] palette = colors.toIntArray();

        Arrays.sort(palette);

        return palette;
    }

    private static int resolveColorType(int[] palette) {

        if (palette == null)
            return EngineSetting.PNG_COLOR_RGB_ALPHA;

        boolean grey = true;
        boolean opaque = true;

        for (int color : palette) {

            int alpha = color & EngineSetting.PACKED_COLOR_CHANNEL_MASK;

            opaque &= alpha == EngineSetting.PACKED_COLOR_CHANNEL_MASK;
            grey &= color == toGrey(color >>> EngineSetting.RGBA_RED_SHIFT, alpha);
        }

        if (!opaque)
            return EngineSetting.PNG_COLOR_RGB_ALPHA;

        if (grey)
            return EngineSetting.PNG_COLOR_GREY;

        return palette.length <= EngineSetting.PIXMAP_TILE_MAX_COLORS
                ? EngineSetting.PNG_COLOR_INDEXED
                : EngineSetting.PNG_COLOR_RGB;
    }

    private static void writeHeader(DataOutputStream dataOutputStream, int width, int height, int colorType)
            throws IOException {

        byte[] header = new byte[EngineSetting.PNG_HEADER_BYTES];

        ByteBuffer.wrap(header)
                .putInt(width)
                .putInt(height)
                .put((byte) EngineSetting.PNG_BIT_DEPTH)
                .put((byte) colorType);
        writeChunk(dataOutputStream, EngineSetting.PNG_CHUNK_HEADER, header, header.length);
    }

    private static void writePalette(DataOutputStream dataOutputStream, int[] palette) throws IOException {

        byte[] entries = new byte[palette.length * EngineSetting.COLOR_RGB_CHANNEL_COUNT];

        for (int i = 0; i < palette.length; i++)
            putColor(entries, i * EngineSetting.COLOR_RGB_CHANNEL_COUNT, palette[i], EngineSetting.PNG_COLOR_RGB);

        writeChunk(dataOutputStream, EngineSetting.PNG_CHUNK_PALETTE, entries, entries.length);
    }

    private static void writeRows(
            DataOutputStream dataOutputStream,
            TilePixmap tilePixmap,
            int originX,
            int originY,
            int width,
            int height,
            int colorType,
            int[] palette) throws IOException {

        int pixelBytes = toPixelBytes(colorType);
        boolean filtered = colorType != EngineSetting.PNG_COLOR_INDEXED;
        byte[] row = new byte[width * pixelBytes];
        byte[] previousRow = new byte[row.length];
        byte[] filteredRow = new byte[row.length + 1];
        byte[] packed = new byte[EngineSetting.PNG_STREAM_BUFFER_BYTES];
        Deflater deflater = new Deflater();

        for (int y = 0; y < height; y++) {

            for (int x = 0; x < width; x++) {
                int color = tilePixmap.getPixel(originX + x, originY + y);

                if (filtered)
                    putColor(row, x * pixelBytes, color, colorType);
                else
                    row[x] = (byte) Arrays.binarySearch(palette, color);
            }

            filteredRow[0] = (byte) (filtered ? EngineSetting.PNG_FILTER_UP : EngineSetting.PNG_FILTER_NONE);

            for (int i = 0; i < row.length; i++)
                filteredRow[i + 1] = (byte) (filtered ? row[i] - previousRow[i] : row[i]);

            deflater.setInput(filteredRow);

            if (y == height - 1)
                deflater.finish();

            drain(dataOutputStream, deflater, packed);

            byte[] swapped = previousRow;

            previousRow = row;
            row = swapped;
        }

        deflater.end();
    }

    private static void drain(DataOutputStream dataOutputStream, Deflater deflater, byte[] packed)
            throws IOException {

        int length = deflater.deflate(packed);

        while (length > 0) {
            writeChunk(dataOutputStream, EngineSetting.PNG_CHUNK_DATA, packed, length);
            length = deflater.deflate(packed);
        }
    }

    private static void putColor(byte[] out, int index, int color, int colorType) {

        out[index] = (byte) (color >> EngineSetting.RGBA_RED_SHIFT);

        if (colorType == EngineSetting.PNG_COLOR_GREY)
            return;

        out[index + EngineSetting.RGBA_GREEN_OFFSET] = (byte) (color >> EngineSetting.RGBA_GREEN_SHIFT);
        out[index + EngineSetting.RGBA_BLUE_OFFSET] = (byte) (color >> EngineSetting.RGBA_BLUE_SHIFT);

        if (colorType == EngineSetting.PNG_COLOR_RGB_ALPHA)
            out[index + EngineSetting.RGBA_ALPHA_OFFSET] = (byte) color;
    }

    private static int toPixelBytes(int colorType) {
        return switch (colorType) {
            case EngineSetting.PNG_COLOR_RGB -> EngineSetting.COLOR_RGB_CHANNEL_COUNT;
            case EngineSetting.PNG_COLOR_RGB_ALPHA -> EngineSetting.COLOR_CHANNEL_COUNT;
            default -> 1;
        };
    }

    private static void writeChunk(DataOutputStream dataOutputStream, int chunk, byte[] data, int length)
            throws IOException {

        CRC32 crc32 = new CRC32();

        for (int shift = EngineSetting.PACKED_COLOR_ALPHA_SHIFT; shift >= 0; shift -= Byte.SIZE)
            crc32.update(chunk >> shift);

        crc32.update(data, 0, length);
        dataOutputStream.writeInt(length);
        dataOutputStream.writeInt(chunk);
        dataOutputStream.write(data, 0, length);
        dataOutputStream.writeInt((int) crc32.getValue());
    }
}
