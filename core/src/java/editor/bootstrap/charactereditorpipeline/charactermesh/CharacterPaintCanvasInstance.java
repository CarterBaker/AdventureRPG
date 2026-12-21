package editor.bootstrap.charactereditorpipeline.charactermesh;

import java.io.File;

import application.bootstrap.imagepipeline.imagelayer.ImageLayerStackInstance;
import application.bootstrap.shaderpipeline.texturemanager.AliasStruct;

public class CharacterPaintCanvasInstance extends ImageLayerStackInstance {

    /*
     * One map of one character texture open for painting: the tile it
     * paints and the alias whose map and channels it fills, the image file
     * it saves to beside the texture, and the shared layered image it is
     * painted as — the first layer the image itself, each above it laid over
     * it by its own alpha and opacity while it is shown, the base keeping
     * its own alpha — whose flattened result the tile is baked from while it
     * is painted.
     */

    // Identity
    private String textureName;
    private int mapIndex;
    private File file;

    // Tile
    private int tileID;
    private AliasStruct aliasStruct;
    private int defaultColor;

    // Constructor \\

    public void constructor(
            String textureName,
            int mapIndex,
            File file,
            int tileID,
            AliasStruct aliasStruct,
            int width,
            int height,
            int defaultColor) {

        super.constructor(width, height, true);

        // Identity
        this.textureName = textureName;
        this.mapIndex = mapIndex;
        this.file = file;

        // Tile
        this.tileID = tileID;
        this.aliasStruct = aliasStruct;
        this.defaultColor = defaultColor;
    }

    // Accessible \\

    public String getTextureName() {
        return textureName;
    }

    public int getMapIndex() {
        return mapIndex;
    }

    public File getFile() {
        return file;
    }

    public int getTileID() {
        return tileID;
    }

    public AliasStruct getAlias() {
        return aliasStruct;
    }

    public int getDefaultColor() {
        return defaultColor;
    }
}
