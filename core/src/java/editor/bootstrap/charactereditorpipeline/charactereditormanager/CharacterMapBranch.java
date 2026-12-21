package editor.bootstrap.charactereditorpipeline.charactereditormanager;

import java.util.Arrays;

import application.bootstrap.imagepipeline.imagemanager.ImageManager;
import application.bootstrap.imagepipeline.util.ImageMap;
import application.bootstrap.imagepipeline.util.MapGenerateOption;
import editor.bootstrap.charactereditorpipeline.CharacterEditorSetting;
import editor.bootstrap.charactereditorpipeline.charactermesh.CharacterPaintCanvasInstance;
import editor.bootstrap.imageeditorpipeline.ImageEditorSetting;
import engine.assets.image.Pixmap;
import engine.root.BranchPackage;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;

class CharacterMapBranch extends BranchPackage {

    /*
     * The Maps tab's work on a character's texture, the same work the Image
     * Editor does on an image, through the same generators: each map of a
     * texture keeps its own settings (MapGenerateOption) for the session,
     * Generate works the map painted out of the texture's albedo as painted,
     * layers and all, at the texture's own size, and Clear lays the map's
     * default back; either paints over the map's layer as one undo step, so
     * Save writes and bakes it and Undo takes it back. The albedo is the
     * layers themselves and is never generated.
     */

    // Internal
    private CharacterEditorManager characterEditorManager;
    private CharacterPaintBranch characterPaintBranch;
    private ImageManager imageManager;

    // Settings
    private Object2ObjectOpenHashMap<String, float[][]> textureName2Settings;

    // Internal \\

    @Override
    protected void create() {
        this.textureName2Settings = new Object2ObjectOpenHashMap<>();
    }

    @Override
    protected void get() {

        this.characterEditorManager = get(CharacterEditorManager.class);
        this.characterPaintBranch = get(CharacterPaintBranch.class);
        this.imageManager = get(ImageManager.class);
    }

    // Settings \\

    float[] getSettings(String textureName) {

        float[][] settings = textureName2Settings.get(textureName);

        if (settings == null) {

            settings = new float[ImageMap.VALUES.length][];

            for (int i = 0; i < settings.length; i++)
                settings[i] = MapGenerateOption.createDefaults();

            textureName2Settings.put(textureName, settings);
        }

        return settings[getPaintedMap().ordinal()];
    }

    void setValue(String textureName, MapGenerateOption option, float value) {

        getSettings(textureName)[option.ordinal()] = option.clamp(value);
        characterEditorManager.notifyChanged();
    }

    ImageMap getPaintedMap() {
        return CharacterEditorSetting.CHARACTER_PAINT_IMAGE_MAPS[characterPaintBranch.getMapIndex()];
    }

    // Generate \\

    void generate(String textureName) {

        ImageMap map = getPaintedMap();

        if (!map.isGenerated()) {
            characterEditorManager.setStatusMessage(ImageEditorSetting.MAPS_MESSAGE_ALBEDO);
            return;
        }

        Pixmap albedo = characterPaintBranch.resolveCanvas(textureName, 0).getComposite();
        int[] pixels = new int[albedo.getWidth() * albedo.getHeight()];

        imageManager.generateMap(map, albedo, getSettings(textureName), pixels);
        characterPaintBranch.writeMap(textureName, characterPaintBranch.getMapIndex(), pixels);
        characterEditorManager.setStatusMessage(ImageEditorSetting.MAPS_MESSAGE_GENERATED + map.getLabel());
    }

    void clear(String textureName) {

        ImageMap map = getPaintedMap();

        if (!map.isGenerated()) {
            characterEditorManager.setStatusMessage(ImageEditorSetting.MAPS_MESSAGE_ALBEDO);
            return;
        }

        CharacterPaintCanvasInstance characterPaintCanvasInstance = characterPaintBranch.resolveCanvas(
                textureName,
                characterPaintBranch.getMapIndex());
        int[] pixels = new int[characterPaintCanvasInstance.getWidth() * characterPaintCanvasInstance.getHeight()];

        Arrays.fill(pixels, characterPaintCanvasInstance.getDefaultColor());
        characterPaintBranch.writeMap(textureName, characterPaintBranch.getMapIndex(), pixels);
        characterEditorManager.setStatusMessage(ImageEditorSetting.MAPS_MESSAGE_CLEARED + map.getLabel());
    }
}
