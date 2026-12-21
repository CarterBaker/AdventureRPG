package editor.bootstrap.charactereditorpipeline.charactereditormanager;

import application.bootstrap.imagepipeline.util.MapGenerateOption;
import editor.bootstrap.charactereditorpipeline.CharacterEditorSetting;
import editor.bootstrap.charactereditorpipeline.charactermesh.CharacterPaintCanvasInstance;
import editor.bootstrap.charactereditorpipeline.util.CharacterViewUtility;
import editor.bootstrap.layerspipeline.layers.LayerEdit;
import engine.graphics.color.Color;
import engine.root.BranchPackage;
import engine.root.EngineSetting;

class CharacterPaintPropertyBranch extends BranchPackage {

    /*
     * The one place every value of the Paint panel is read, stepped, typed,
     * cycled or acted on, by the key its row carries, for
     * CharacterPropertyBranch to hand those keys to: the
     * opacity of the layer painted on the canvas of the active part's
     * texture, the layer itself picked in the Layers tab, and the colour's red, green and blue and its hue, saturation
     * and brightness (a grey keeps the hue last chosen, as a colour wheel
     * does); a map picked from the list, the settings of the map painted and
     * its Generate and Clear in the Maps tab; the actions add and remove
     * layers. Nothing here acts while a stroke is under way.
     */

    // Internal
    private CharacterEditorManager characterEditorManager;
    private CharacterPaintBranch characterPaintBranch;
    private CharacterMapBranch characterMapBranch;

    // Scratch
    private Color colorScratch;

    // Internal \\

    @Override
    protected void create() {
        this.colorScratch = new Color();
    }

    @Override
    protected void get() {

        this.characterEditorManager = get(CharacterEditorManager.class);
        this.characterPaintBranch = get(CharacterPaintBranch.class);
        this.characterMapBranch = get(CharacterMapBranch.class);
    }

    // Keys \\

    boolean handles(String keyName) {
        return switch (keyName) {
            case CharacterEditorSetting.CHARACTER_PAINT_KEY_OPACITY,
                    CharacterEditorSetting.CHARACTER_PAINT_KEY_COLOR,
                    CharacterEditorSetting.CHARACTER_PAINT_KEY_HSB,
                    CharacterEditorSetting.CHARACTER_PAINT_KEY_MAP_ITEM,
                    CharacterEditorSetting.CHARACTER_PAINT_KEY_MAP_SETTING,
                    CharacterEditorSetting.CHARACTER_PAINT_KEY_MAP_GENERATE,
                    CharacterEditorSetting.CHARACTER_PAINT_KEY_MAP_CLEAR -> true;
            default -> false;
        };
    }

    // Values \\

    String getValueText(String key) {

        CharacterPaintCanvasInstance characterPaintCanvasInstance = getCanvas();

        return switch (CharacterViewUtility.getKeyName(key)) {
            case CharacterEditorSetting.CHARACTER_PAINT_KEY_OPACITY ->
                    characterPaintCanvasInstance != null
                            ? CharacterViewUtility.formatNumber(
                                    characterPaintCanvasInstance.getOpacity(
                                            characterPaintCanvasInstance.getActiveLayer()))
                            : "";
            case CharacterEditorSetting.CHARACTER_PAINT_KEY_COLOR -> CharacterViewUtility.formatNumber(
                    characterPaintBranch.getColor(CharacterViewUtility.getKeyIndex(key)));
            case CharacterEditorSetting.CHARACTER_PAINT_KEY_HSB -> CharacterViewUtility.formatNumber(
                    getHSB(CharacterViewUtility.getKeyIndex(key)));
            case CharacterEditorSetting.CHARACTER_PAINT_KEY_MAP_SETTING -> characterPaintCanvasInstance != null
                    ? CharacterViewUtility.formatNumber(toOption(key).get(
                            characterMapBranch.getSettings(characterPaintCanvasInstance.getTextureName())))
                    : "";
            default -> "";
        };
    }

    float getHSB(int index) {

        colorScratch.set(
                characterPaintBranch.getColor(EngineSetting.RGBA_RED_OFFSET),
                characterPaintBranch.getColor(EngineSetting.RGBA_GREEN_OFFSET),
                characterPaintBranch.getColor(EngineSetting.RGBA_BLUE_OFFSET));

        return switch (index) {
            case 0 -> colorScratch.getSaturation() > 0f ? colorScratch.getHue() : characterPaintBranch.getHue();
            case 1 -> colorScratch.getSaturation();
            default -> colorScratch.getBrightness();
        };
    }

    void setHSB(float hue, float saturation, float brightness) {

        colorScratch.setHSB(hue, Math.clamp(saturation, 0f, 1f), Math.clamp(brightness, 0f, 1f));
        characterPaintBranch.setColor(colorScratch.r, colorScratch.g, colorScratch.b, hue);
    }

    boolean isValueValid(String key, String text) {

        String keyName = CharacterViewUtility.getKeyName(key);

        return isIdle() && CharacterViewUtility.isNumber(text)
                && (keyName.equals(CharacterEditorSetting.CHARACTER_PAINT_KEY_COLOR)
                        || keyName.equals(CharacterEditorSetting.CHARACTER_PAINT_KEY_HSB)
                        || (keyName.equals(CharacterEditorSetting.CHARACTER_PAINT_KEY_OPACITY)
                                || keyName.equals(CharacterEditorSetting.CHARACTER_PAINT_KEY_MAP_SETTING))
                                && getCanvas() != null);
    }

    void setValue(String key, String text) {

        if (!isValueValid(key, text))
            return;

        write(key, CharacterViewUtility.parseNumber(text));
    }

    void step(String key, int direction) {

        if (!isIdle())
            return;

        String keyName = CharacterViewUtility.getKeyName(key);
        CharacterPaintCanvasInstance characterPaintCanvasInstance = getCanvas();

        if (keyName.equals(CharacterEditorSetting.CHARACTER_PAINT_KEY_COLOR))
            write(key, characterPaintBranch.getColor(CharacterViewUtility.getKeyIndex(key))
                    + direction * CharacterEditorSetting.CHARACTER_PAINT_COLOR_STEP);
        else if (keyName.equals(CharacterEditorSetting.CHARACTER_PAINT_KEY_HSB))
            write(key, getHSB(CharacterViewUtility.getKeyIndex(key))
                    + direction * CharacterEditorSetting.CHARACTER_PAINT_HSB_STEP);
        else if (
                keyName.equals(CharacterEditorSetting.CHARACTER_PAINT_KEY_OPACITY)
                        && characterPaintCanvasInstance != null)
            write(key, characterPaintCanvasInstance.getOpacity(characterPaintCanvasInstance.getActiveLayer())
                    + direction * CharacterEditorSetting.CHARACTER_PAINT_OPACITY_STEP);
        else if (
                keyName.equals(CharacterEditorSetting.CHARACTER_PAINT_KEY_MAP_SETTING)
                        && characterPaintCanvasInstance != null)
            write(key, toOption(key).get(characterMapBranch.getSettings(characterPaintCanvasInstance.getTextureName()))
                    + direction * toOption(key).getStep());
    }

    private void write(String key, float value) {

        String keyName = CharacterViewUtility.getKeyName(key);
        int index = CharacterViewUtility.getKeyIndex(key);

        if (keyName.equals(CharacterEditorSetting.CHARACTER_PAINT_KEY_COLOR))
            characterPaintBranch.setColor(index, value);
        else if (keyName.equals(CharacterEditorSetting.CHARACTER_PAINT_KEY_HSB))
            setHSB(
                    index == CharacterEditorSetting.CHARACTER_PAINT_HSB_HUE
                            ? value
                            : getHSB(CharacterEditorSetting.CHARACTER_PAINT_HSB_HUE),
                    index == CharacterEditorSetting.CHARACTER_PAINT_HSB_SATURATION
                            ? value
                            : getHSB(CharacterEditorSetting.CHARACTER_PAINT_HSB_SATURATION),
                    index == CharacterEditorSetting.CHARACTER_PAINT_HSB_BRIGHTNESS
                            ? value
                            : getHSB(CharacterEditorSetting.CHARACTER_PAINT_HSB_BRIGHTNESS));
        else if (keyName.equals(CharacterEditorSetting.CHARACTER_PAINT_KEY_MAP_SETTING))
            characterMapBranch.setValue(getCanvas().getTextureName(), toOption(key), value);
        else
            characterPaintBranch.setOpacity(getCanvas(), value);
    }

    // Selection \\

    void select(String key) {
        if (isIdle()
                && CharacterViewUtility.getKeyName(key).equals(CharacterEditorSetting.CHARACTER_PAINT_KEY_MAP_ITEM))
            characterPaintBranch.setMapIndex(CharacterViewUtility.getKeyIndex(key));
    }

    // Layers \\

    void selectLayer(int layerIndex) {

        CharacterPaintCanvasInstance characterPaintCanvasInstance = getCanvas();

        if (isIdle() && characterPaintCanvasInstance != null)
            characterPaintBranch.selectLayer(characterPaintCanvasInstance, layerIndex);
    }

    void toggleLayerVisible(int layerIndex) {

        CharacterPaintCanvasInstance characterPaintCanvasInstance = getCanvas();

        if (isIdle() && characterPaintCanvasInstance != null)
            characterPaintBranch.toggleLayerVisible(characterPaintCanvasInstance, layerIndex);
    }

    void editLayers(LayerEdit edit) {

        CharacterPaintCanvasInstance characterPaintCanvasInstance = getCanvas();

        if (!isIdle() || characterPaintCanvasInstance == null)
            return;

        switch (edit) {
            case ADD -> characterPaintBranch.addLayer(characterPaintCanvasInstance);
            case REMOVE -> characterPaintBranch.removeLayer(characterPaintCanvasInstance);
            case MOVE_UP -> characterPaintBranch.moveLayer(characterPaintCanvasInstance, 1);
            case MOVE_DOWN -> characterPaintBranch.moveLayer(characterPaintCanvasInstance, -1);
            default -> {
            }
        }
    }

    void renameLayer(String layerName) {

        CharacterPaintCanvasInstance characterPaintCanvasInstance = getCanvas();

        if (isIdle() && characterPaintCanvasInstance != null)
            characterPaintBranch.renameLayer(characterPaintCanvasInstance, layerName);
    }

    String getLayerName() {

        CharacterPaintCanvasInstance characterPaintCanvasInstance = getCanvas();

        return characterPaintCanvasInstance != null
                ? characterPaintCanvasInstance.getLayerName(characterPaintCanvasInstance.getActiveLayer())
                : "";
    }

    boolean canRenameLayer() {

        CharacterPaintCanvasInstance characterPaintCanvasInstance = getCanvas();

        if (characterPaintCanvasInstance == null)
            return false;

        if (characterPaintCanvasInstance.getActiveLayer() == 0)
            characterEditorManager.setStatusMessage(CharacterEditorSetting.CHARACTER_PAINT_MESSAGE_LAYER_BASE);

        return characterPaintCanvasInstance.getActiveLayer() > 0;
    }

    // Actions \\

    void act(String key) {

        CharacterPaintCanvasInstance characterPaintCanvasInstance = getCanvas();

        if (!isIdle() || characterPaintCanvasInstance == null)
            return;

        switch (CharacterViewUtility.getKeyName(key)) {
            case CharacterEditorSetting.CHARACTER_PAINT_KEY_MAP_GENERATE ->
                    characterMapBranch.generate(characterPaintCanvasInstance.getTextureName());
            case CharacterEditorSetting.CHARACTER_PAINT_KEY_MAP_CLEAR ->
                    characterMapBranch.clear(characterPaintCanvasInstance.getTextureName());
            default -> {
            }
        }
    }

    // Utility \\

    CharacterPaintCanvasInstance getCanvas() {
        return characterPaintBranch.resolveActiveCanvas(characterEditorManager.getActiveMeshDocument());
    }

    private MapGenerateOption toOption(String key) {
        return MapGenerateOption.VALUES[CharacterViewUtility.getKeyIndex(key)];
    }

    private boolean isIdle() {
        return !characterPaintBranch.isStroking();
    }
}
