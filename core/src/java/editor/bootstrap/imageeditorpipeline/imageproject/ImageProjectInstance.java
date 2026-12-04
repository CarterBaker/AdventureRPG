package editor.bootstrap.imageeditorpipeline.imageproject;

import java.io.File;

import application.bootstrap.imagepipeline.imagedocument.ImageDocumentInstance;
import application.bootstrap.imagepipeline.imagelayer.ImageLayeredInstance;
import application.bootstrap.imagepipeline.util.ImageMap;
import application.bootstrap.imagepipeline.util.MapGenerateOption;
import editor.runtime.EditorSetting;

public class ImageProjectInstance extends ImageLayeredInstance {

    /*
     * One image open in the Image Editor, as a painting tool's document is:
     * a layered image, as every one is, its documents named under the
     * editor's prefix, and beside it every map it may carry — each an image
     * document of its own once generated, absent until then, a special layer
     * the Layers tab never lists — with each map's own settings and the map
     * shown, the albedo being the layers. Its undo and redo steps run across
     * its maps as across its layers, and it keeps whether its maps changed
     * since it was saved.
     */

    // Maps — by ImageMap ordinal, null where not generated
    private ImageDocumentInstance[] maps;
    private float[][] mapSettings;
    private ImageMap shownMap;
    private boolean mapsChanged;

    // Internal \\

    @Override
    protected void create() {

        super.create();

        // Maps
        this.maps = new ImageDocumentInstance[ImageMap.VALUES.length];
        this.mapSettings = new float[ImageMap.VALUES.length][];

        for (int i = 0; i < mapSettings.length; i++)
            mapSettings[i] = MapGenerateOption.createDefaults();

        this.shownMap = ImageMap.ALBEDO;
    }

    // Constructor \\

    public void constructor(String imageName, File file, int width, int height) {
        constructor(imageName, file, EditorSetting.IMAGE_EDITOR_DOCUMENT_PREFIX, width, height);
    }

    // Maps \\

    public void setMap(ImageMap map, ImageDocumentInstance document) {
        maps[map.ordinal()] = document;
    }

    public void setShownMap(ImageMap shownMap) {
        this.shownMap = shownMap;
    }

    public void markMapsChanged(boolean mapsChanged) {
        this.mapsChanged = mapsChanged;
    }

    // State \\

    // Whether anything painted, layered, generated or set has not yet been saved
    @Override
    public boolean isDirty() {

        if (mapsChanged || super.isDirty())
            return true;

        for (ImageDocumentInstance map : maps)
            if (map != null && map.isDirty())
                return true;

        return false;
    }

    // Accessible \\

    public ImageDocumentInstance getMap(ImageMap map) {
        return maps[map.ordinal()];
    }

    public float[] getMapSettings(ImageMap map) {
        return mapSettings[map.ordinal()];
    }

    public ImageMap getShownMap() {
        return shownMap;
    }

    public boolean isMapsChanged() {
        return mapsChanged;
    }
}
