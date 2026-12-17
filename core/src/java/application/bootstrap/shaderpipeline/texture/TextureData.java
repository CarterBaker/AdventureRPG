package application.bootstrap.shaderpipeline.texture;

import engine.root.DataPackage;

public class TextureData extends DataPackage {

    /*
     * Persistent tile record. Holds tile identity, parent array identity,
     * the GPU handle and normalised UV region of a font glyph within its
     * atlas, the tile's pixel size, the tile's average albedo as a packed
     * 0xRRGGBB color, and its reveal, null for a tile no image source baked
     * (a font glyph). A streamed tile fills its own layer of the tile pools,
     * so its region spans the whole layer and it has no handle of its own;
     * shaders reach it by its tile ID.
     * Owned by TextureHandle for the full engine session — nothing is discarded.
     */

    // Tile Identity
    private final String tileName;
    private final int tileID;

    // Array Identity
    private final int arrayID;
    private final String arrayName;

    // GPU
    private final int gpuHandle;
    private final int tileWidth;
    private final int tileHeight;

    // UV
    private final float u0;
    private final float v0;
    private final float u1;
    private final float v1;

    // Average
    private final int averageColor;
    private final TextureRevealStruct textureRevealStruct;

    // Constructor \\

    public TextureData(
            String tileName,
            int tileID,
            int arrayID,
            String arrayName,
            int gpuHandle,
            int tileWidth,
            int tileHeight,
            float u0, float v0,
            float u1, float v1,
            int averageColor,
            TextureRevealStruct textureRevealStruct) {

        this.tileName = tileName;
        this.tileID = tileID;
        this.arrayID = arrayID;
        this.arrayName = arrayName;
        this.gpuHandle = gpuHandle;
        this.tileWidth = tileWidth;
        this.tileHeight = tileHeight;
        this.u0 = u0;
        this.v0 = v0;
        this.u1 = u1;
        this.v1 = v1;
        this.averageColor = averageColor;
        this.textureRevealStruct = textureRevealStruct;
    }

    // Accessible \\

    public String getTileName() {
        return tileName;
    }

    public int getTileID() {
        return tileID;
    }

    public int getArrayID() {
        return arrayID;
    }

    public String getArrayName() {
        return arrayName;
    }

    public int getGpuHandle() {
        return gpuHandle;
    }

    public int getTileWidth() {
        return tileWidth;
    }

    public int getTileHeight() {
        return tileHeight;
    }

    public float getU0() {
        return u0;
    }

    public float getV0() {
        return v0;
    }

    public float getU1() {
        return u1;
    }

    public float getV1() {
        return v1;
    }

    public int getAverageColor() {
        return averageColor;
    }

    public TextureRevealStruct getReveal() {
        return textureRevealStruct;
    }
}
