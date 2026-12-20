package editor.bootstrap.charactereditorpipeline.charactermesh;

import java.io.File;

import application.bootstrap.shaderpipeline.texturemanager.AliasStruct;
import application.bootstrap.imagepipeline.imagelayer.ImageLayerStackInstance;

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

    // Tile — the tile painted, the alias the map is, and what the map holds where nothing paints it
    private int tileID;
    private AliasStruct alias;
    private int defaultColor;

    // Constructor \

    public void constructor(
            String textureName,
            int mapIndex,
            File file,
            int tileID,
            AliasStruct alias,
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
        this.alias = alias;
        this.defaultColor = defaultColor;
    }

    // Accessible \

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
        return alias;
    }

    // What the map holds where nothing paints it, RGBA8888
    public int getDefaultColor() {
        return defaultColor;
    }
}
