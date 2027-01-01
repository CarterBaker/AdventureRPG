package application.bootstrap.geometrypipeline.skinnedbuffer;

import java.util.Arrays;

import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.shaderpipeline.texture.TextureTileSetStruct;
import engine.root.EngineSetting;
import engine.root.StructPackage;

public class SkinnedTileSwapStruct extends StructPackage {

    /*
     * The tiles one part of a character shows in place of those it was painted with, as a worn coat shows the colors
     * it was dyed in: a few pairs, each the tile shown and the tile it stands in for, laid out as the draw's variant
     * texel holds them. Filled again whenever what is worn changes.
     */

    // Swaps
    private final float[] channels;
    private int swapCount;

    // Constructor \\

    public SkinnedTileSwapStruct() {
        this.channels = new float[GeometrySetting.SKINNED_VARIANT_TEXELS * EngineSetting.COLOR_CHANNEL_COUNT];
    }

    // Management \\

    public void clear() {

        Arrays.fill(channels, 0f);
        this.swapCount = 0;
    }

    public void add(int paintedTile, int shownTile) {

        if (swapCount == GeometrySetting.SKINNED_TILE_SWAP_MAX)
            throwException("A worn part swaps more than " + GeometrySetting.SKINNED_TILE_SWAP_MAX + " textures.");

        int base = swapCount * GeometrySetting.SKINNED_TILE_SWAP_CHANNELS;

        channels[base] = shownTile;
        channels[base + GeometrySetting.SKINNED_TILE_SWAP_PAINTED_CHANNEL] = paintedTile;
        swapCount++;
    }

    // Write \\

    void write(float[] out, int offset) {
        System.arraycopy(channels, 0, out, offset, channels.length);
    }

    // Accessible \\

    public void collectTiles(TextureTileSetStruct textureTileSetStruct) {
        for (int i = 0; i < swapCount; i++)
            textureTileSetStruct.add((int) channels[i * GeometrySetting.SKINNED_TILE_SWAP_CHANNELS]);
    }
}
