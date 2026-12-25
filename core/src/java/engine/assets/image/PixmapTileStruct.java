package engine.assets.image;

import engine.root.EngineSetting;
import engine.root.StructPackage;

public class PixmapTileStruct extends StructPackage {

    /*
     * One square tile of an image: its colors, and which of them each pixel
     * is. A tile of a single color holds nothing more, a tile of more colors
     * than a byte can tell apart holds every pixel's own color, and any other
     * holds a byte a pixel, which it can give up for the same bytes compressed
     * and take back when it is next read. A tile someone has captured is
     * shared, and is never written again: whoever edits it writes a copy
     * instead. The mean colors of its cells let the image be read from afar
     * without unpacking it.
     */

    // Colors
    private final int[] palette;
    private final int[] colors;

    // Indices
    private volatile byte[] indices;
    private volatile byte[] packed;

    // Cells
    private volatile int[] cellColors;

    // State
    private volatile boolean shared;
    private int unpackedSlot;

    // Constructor \\

    PixmapTileStruct(int[] palette, byte[] indices) {

        // Colors
        this.palette = palette;
        this.colors = null;

        // Indices
        this.indices = indices;

        // State
        this.unpackedSlot = EngineSetting.INDEX_NOT_FOUND;
    }

    PixmapTileStruct(int[] colors) {

        // Colors
        this.palette = null;
        this.colors = colors;

        // State
        this.unpackedSlot = EngineSetting.INDEX_NOT_FOUND;
    }

    // Pack \\

    void pack() {

        if (indices == null)
            return;

        getCellColors();

        if (packed == null)
            this.packed = PixmapTileUtility.pack(indices);

        this.indices = null;
    }

    byte[] unpack() {

        byte[] unpacked = indices;

        if (unpacked == null) {
            unpacked = PixmapTileUtility.unpack(packed);
            this.indices = unpacked;
        }

        return unpacked;
    }

    // Write \\

    void write(int pixel, int paletteIndex) {

        indices[pixel] = (byte) paletteIndex;
        this.packed = null;
        this.cellColors = null;
    }

    void writeDirect(int pixel, int color) {

        colors[pixel] = color;
        this.cellColors = null;
    }

    void share() {
        this.shared = true;
    }

    void setUnpackedSlot(int unpackedSlot) {
        this.unpackedSlot = unpackedSlot;
    }

    // Accessible \\

    int getColor(int pixel) {

        if (isUniform())
            return palette[0];

        if (isDirect())
            return colors[pixel];

        return palette[unpack()[pixel] & EngineSetting.PACKED_COLOR_CHANNEL_MASK];
    }

    int[] getCellColors() {

        int[] resolved = cellColors;

        if (resolved == null) {
            resolved = PixmapTileUtility.resolveCellColors(this);
            this.cellColors = resolved;
        }

        return resolved;
    }

    public long getRetainedBytes() {

        if (isUniform())
            return Integer.BYTES;

        return isDirect() ? (long) colors.length * Integer.BYTES : EngineSetting.PIXMAP_TILE_PIXELS;
    }

    public boolean holdsColor(int color) {
        return isDirect() || PixmapTileUtility.findColor(palette, color) != EngineSetting.INDEX_NOT_FOUND;
    }

    public boolean isUniform() {
        return palette != null && palette.length == 1;
    }

    boolean isDirect() {
        return colors != null;
    }

    int[] getPalette() {
        return palette;
    }

    int[] getColors() {
        return colors;
    }

    byte[] getIndices() {
        return indices;
    }

    boolean isShared() {
        return shared;
    }

    int getUnpackedSlot() {
        return unpackedSlot;
    }
}
