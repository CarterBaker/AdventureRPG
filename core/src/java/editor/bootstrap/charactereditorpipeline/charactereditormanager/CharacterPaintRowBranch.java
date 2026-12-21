package editor.bootstrap.charactereditorpipeline.charactereditormanager;

import editor.bootstrap.charactereditorpipeline.CharacterEditorSetting;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterViewRowStruct;
import editor.bootstrap.charactereditorpipeline.charactermesh.CharacterPaintCanvasInstance;
import editor.bootstrap.charactereditorpipeline.util.CharacterViewUtility;
import editor.bootstrap.imageeditorpipeline.util.MapRowUtility;
import engine.root.BranchPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class CharacterPaintRowBranch extends BranchPackage {

    /*
     * Lists the rows of the Paint tabs: in the Properties tab the texture
     * painted and the layer painted, picked in the Layers tab, with its
     * opacity above the base; in the
     * Color Wheel its hue, saturation and brightness and its red, green and
     * blue, each a slider across 0 to 1; in the Maps tab every map of the
     * texture, the one painted selected, with its settings, Generate and
     * Clear below it. Every value is read through
     * CharacterPaintPropertyBranch, the same path that edits it. A part with
     * no texture lists only why.
     */

    // Internal
    private CharacterPaintPropertyBranch characterPaintPropertyBranch;
    private CharacterMapBranch characterMapBranch;

    // Internal \\

    @Override
    protected void get() {

        this.characterPaintPropertyBranch = get(CharacterPaintPropertyBranch.class);
        this.characterMapBranch = get(CharacterMapBranch.class);
    }

    // Properties \\

    void buildPropertyRows(ObjectArrayList<CharacterViewRowStruct> rows) {

        CharacterPaintCanvasInstance characterPaintCanvasInstance = characterPaintPropertyBranch.getCanvas();

        if (characterPaintCanvasInstance == null) {
            rows.add(CharacterViewRowStruct.header(CharacterEditorSetting.CHARACTER_PAINT_HEADER_NO_TEXTURE));
            return;
        }

        rows.add(CharacterViewRowStruct.header(CharacterEditorSetting.CHARACTER_PAINT_HEADER_PAINT
                + CharacterViewUtility.toResourceLabel(characterPaintCanvasInstance.getTextureName())));
        rows.add(
                CharacterViewRowStruct.header(
                        characterPaintCanvasInstance.getLayerName(characterPaintCanvasInstance.getActiveLayer())));

        if (characterPaintCanvasInstance.getActiveLayer() > 0)
            rows.add(CharacterViewRowStruct.number(
                    CharacterEditorSetting.CHARACTER_PAINT_KEY_OPACITY,
                    CharacterEditorSetting.CHARACTER_PAINT_LABEL_OPACITY,
                    characterPaintPropertyBranch.getValueText(CharacterEditorSetting.CHARACTER_PAINT_KEY_OPACITY)));
    }

    void buildColorRows(ObjectArrayList<CharacterViewRowStruct> rows) {

        rows.add(CharacterViewRowStruct.header(CharacterEditorSetting.CHARACTER_PAINT_HEADER_HSB));
        addChannels(
                rows, CharacterEditorSetting.CHARACTER_PAINT_KEY_HSB, CharacterEditorSetting.CHARACTER_PAINT_HSB_LABELS,
                CharacterEditorSetting.CHARACTER_PAINT_HSB_STEP);
        rows.add(CharacterViewRowStruct.header(CharacterEditorSetting.CHARACTER_PAINT_HEADER_RGB));
        addChannels(
                rows, CharacterEditorSetting.CHARACTER_PAINT_KEY_COLOR,
                CharacterEditorSetting.CHARACTER_PAINT_COLOR_LABELS, CharacterEditorSetting.CHARACTER_PAINT_COLOR_STEP);
    }

    private void addChannels(
            ObjectArrayList<CharacterViewRowStruct> rows,
            String keyName,
            String[] labels,
            float step) {
        for (int channel = 0; channel < labels.length; channel++) {

            String key = CharacterViewUtility.toKey(keyName, channel);
            String text = characterPaintPropertyBranch.getValueText(key);

            rows.add(CharacterViewRowStruct.ranged(
                    key,
                    labels[channel],
                    text,
                    CharacterViewUtility.parseNumber(text),
                    CharacterEditorSetting.CHARACTER_PAINT_CHANNEL_MIN,
                    CharacterEditorSetting.CHARACTER_PAINT_CHANNEL_MAX,
                    step));
        }
    }

    void buildMapRows(ObjectArrayList<CharacterViewRowStruct> rows) {

        CharacterPaintCanvasInstance characterPaintCanvasInstance = characterPaintPropertyBranch.getCanvas();

        if (characterPaintCanvasInstance == null) {
            rows.add(CharacterViewRowStruct.header(CharacterEditorSetting.CHARACTER_PAINT_HEADER_NO_TEXTURE));
            return;
        }

        rows.add(CharacterViewRowStruct.header(CharacterEditorSetting.CHARACTER_PAINT_HEADER_MAPS
                + CharacterViewUtility.toResourceLabel(characterPaintCanvasInstance.getTextureName())));
        MapRowUtility.addMapItems(
                rows,
                CharacterEditorSetting.CHARACTER_PAINT_KEY_MAP_ITEM,
                CharacterEditorSetting.CHARACTER_PAINT_IMAGE_MAPS,
                characterMapBranch.getPaintedMap(),
                0L);
        MapRowUtility.addSettingRows(
                rows,
                characterMapBranch.getPaintedMap(),
                characterMapBranch.getSettings(characterPaintCanvasInstance.getTextureName()),
                CharacterEditorSetting.CHARACTER_PAINT_KEY_MAP_SETTING,
                CharacterEditorSetting.CHARACTER_PAINT_KEY_MAP_GENERATE,
                CharacterEditorSetting.CHARACTER_PAINT_KEY_MAP_CLEAR);
    }
}
