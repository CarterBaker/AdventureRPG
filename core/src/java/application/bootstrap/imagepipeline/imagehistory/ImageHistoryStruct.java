package application.bootstrap.imagepipeline.imagehistory;

import application.bootstrap.imagepipeline.imageregion.ImageRegionStruct;
import engine.assets.image.PixmapTileStruct;
import engine.root.StructPackage;

public class ImageHistoryStruct extends StructPackage {

    /*
     * One undo step of an image: every tile a stroke or fill changed, as it
     * was before and after, and the region of pixels changed in them, so undo
     * and redo each put one side back. A tile of one color costs next to
     * nothing, so flooding a whole planet is as cheap to undo as a stroke.
     */

    // Tiles
    private final int[] tileIndices;
    private final PixmapTileStruct[] beforeTiles;
    private final PixmapTileStruct[] afterTiles;
    private final long retainedBytes;

    // Region
    private final ImageRegionStruct imageRegionStruct;

    // Constructor \\

    public ImageHistoryStruct(
            int[] tileIndices,
            PixmapTileStruct[] beforeTiles,
            PixmapTileStruct[] afterTiles,
            ImageRegionStruct imageRegionStruct) {

        // Tiles
        this.tileIndices = tileIndices;
        this.beforeTiles = beforeTiles;
        this.afterTiles = afterTiles;
        this.retainedBytes = sumBytes(beforeTiles) + sumBytes(afterTiles);

        // Region
        this.imageRegionStruct = new ImageRegionStruct();
        this.imageRegionStruct.set(imageRegionStruct);
    }

    private static long sumBytes(PixmapTileStruct[] tiles) {

        long bytes = 0L;

        for (int i = 0; i < tiles.length; i++)
            bytes += tiles[i].getRetainedBytes();

        return bytes;
    }

    // Accessible \\

    public int getTileCount() {
        return tileIndices.length;
    }

    public int getTileIndex(int index) {
        return tileIndices[index];
    }

    public PixmapTileStruct getBeforeTile(int index) {
        return beforeTiles[index];
    }

    public PixmapTileStruct getAfterTile(int index) {
        return afterTiles[index];
    }

    public long getRetainedBytes() {
        return retainedBytes;
    }

    public ImageRegionStruct getRegion() {
        return imageRegionStruct;
    }
}
