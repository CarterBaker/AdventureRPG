package editor.bootstrap.imageeditorpipeline.imageeditormanager;

import application.bootstrap.imagepipeline.imagelayer.ImageLayerStackInstance;
import application.bootstrap.imagepipeline.util.ImageMap;
import application.bootstrap.imagepipeline.util.MapGenerateOption;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterViewRowStruct;
import editor.bootstrap.charactereditorpipeline.util.CharacterViewUtility;
import editor.bootstrap.imageeditorpipeline.ImageEditorSetting;
import editor.bootstrap.imageeditorpipeline.imageproject.ImageProjectInstance;
import editor.bootstrap.imageeditorpipeline.util.MapRowUtility;
import engine.root.BranchPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class ImageEditorRowBranch extends BranchPackage {

    /*
     * The one place the Image Editor's rows are listed and every value they
     * show is read, stepped, typed, cycled or acted on, by the key its row
     * carries: in the Properties tab the image worked, stepped through every
     * image saved or open, its size, and the layer painted with its name and
     * opacity; in the Maps tab every map, the one shown selected and those
     * made marked, with its settings, Generate and Clear below. The status
     * closes both lists. Nothing here acts with no image open but the step
     * through the images.
     */

    // Internal
    private ImageEditorManager imageEditorManager;
    private ImageEditorLayerBranch imageEditorLayerBranch;
    private ImageEditorMapBranch imageEditorMapBranch;

    // Internal \\

    @Override
    protected void get() {

        this.imageEditorManager = get(ImageEditorManager.class);
        this.imageEditorLayerBranch = get(ImageEditorLayerBranch.class);
        this.imageEditorMapBranch = get(ImageEditorMapBranch.class);
    }

    // Rows \\

    void buildPropertyRows(ImageProjectInstance imageProjectInstance, ObjectArrayList<CharacterViewRowStruct> rows) {

        rows.add(CharacterViewRowStruct.choice(
                ImageEditorSetting.IMAGE_EDITOR_KEY_IMAGE,
                ImageEditorSetting.IMAGE_EDITOR_LABEL_IMAGE,
                imageProjectInstance != null ? imageProjectInstance.getImageName()
                : ImageEditorSetting.IMAGE_EDITOR_VALUE_NO_IMAGE));

        if (imageProjectInstance == null) {
            rows.add(CharacterViewRowStruct.header(ImageEditorSetting.IMAGE_EDITOR_HEADER_NO_IMAGE));
            addStatus(rows);
            return;
        }

        ImageLayerStackInstance imageLayerStackInstance = imageProjectInstance.getStack();

        rows
                .add(CharacterViewRowStruct
                .header(ImageEditorSetting.IMAGE_EDITOR_HEADER_SIZE + imageProjectInstance.getWidth()
                + ImageEditorSetting.IMAGE_EDITOR_SIZE_SEPARATOR + imageProjectInstance.getHeight()
                + (imageProjectInstance.isDirty() ? ImageEditorSetting.IMAGE_EDITOR_UNSAVED_SUFFIX : "")));
        rows.add(CharacterViewRowStruct.header(ImageEditorSetting.IMAGE_EDITOR_HEADER_LAYER));
        rows.add(CharacterViewRowStruct.text(
                ImageEditorSetting.IMAGE_EDITOR_KEY_LAYER_NAME,
                ImageEditorSetting.IMAGE_EDITOR_LABEL_LAYER_NAME,
                imageLayerStackInstance.getLayerName(imageLayerStackInstance.getActiveLayer())));

        float opacity = imageLayerStackInstance.getOpacity(imageLayerStackInstance.getActiveLayer());

        rows.add(CharacterViewRowStruct.ranged(
                ImageEditorSetting.IMAGE_EDITOR_KEY_OPACITY,
                ImageEditorSetting.IMAGE_EDITOR_LABEL_OPACITY,
                CharacterViewUtility.formatNumber(opacity),
                opacity,
                ImageEditorSetting.IMAGE_EDITOR_OPACITY_MIN,
                ImageEditorSetting.IMAGE_EDITOR_OPACITY_MAX,
                ImageEditorSetting.IMAGE_EDITOR_OPACITY_STEP));
        addStatus(rows);
    }

    void buildMapRows(ImageProjectInstance imageProjectInstance, ObjectArrayList<CharacterViewRowStruct> rows) {

        if (imageProjectInstance == null) {
            rows.add(CharacterViewRowStruct.header(ImageEditorSetting.IMAGE_EDITOR_HEADER_NO_IMAGE));
            return;
        }

        rows
                .add(CharacterViewRowStruct
                .header(ImageEditorSetting.IMAGE_EDITOR_HEADER_MAPS + imageProjectInstance.getImageName()));
        MapRowUtility.addMapItems(
                rows,
                ImageEditorSetting.IMAGE_EDITOR_KEY_MAP_ITEM,
                ImageMap.VALUES,
                imageProjectInstance.getShownMap(),
                imageEditorMapBranch.getGeneratedMask(imageProjectInstance));
        MapRowUtility.addSettingRows(
                rows,
                imageProjectInstance.getShownMap(),
                imageProjectInstance.getMapSettings(imageProjectInstance.getShownMap()),
                ImageEditorSetting.IMAGE_EDITOR_KEY_MAP_SETTING,
                ImageEditorSetting.IMAGE_EDITOR_KEY_MAP_GENERATE,
                ImageEditorSetting.IMAGE_EDITOR_KEY_MAP_CLEAR);
        addStatus(rows);
    }

    private void addStatus(ObjectArrayList<CharacterViewRowStruct> rows) {
        rows.add(CharacterViewRowStruct.header(imageEditorManager.getStatusMessage()));
    }

    // Keys \\

    void select(ImageProjectInstance imageProjectInstance, String key) {
        if (imageProjectInstance != null
                && CharacterViewUtility.getKeyName(key).equals(ImageEditorSetting.IMAGE_EDITOR_KEY_MAP_ITEM))
            imageEditorMapBranch.showMap(imageProjectInstance, ImageMap.VALUES[CharacterViewUtility.getKeyIndex(key)]);
    }

    void cycle(ImageProjectInstance imageProjectInstance, String key, int direction) {
        if (CharacterViewUtility.getKeyName(key).equals(ImageEditorSetting.IMAGE_EDITOR_KEY_IMAGE))
            imageEditorManager.cycleImage(direction);
    }

    void step(ImageProjectInstance imageProjectInstance, String key, int steps) {

        if (imageProjectInstance == null)
            return;

        String keyName = CharacterViewUtility.getKeyName(key);

        if (keyName.equals(ImageEditorSetting.IMAGE_EDITOR_KEY_OPACITY))
            write(imageProjectInstance, key,
                    getNumber(imageProjectInstance, key) + steps * ImageEditorSetting.IMAGE_EDITOR_OPACITY_STEP);
        else if (keyName.equals(ImageEditorSetting.IMAGE_EDITOR_KEY_MAP_SETTING))
            write(imageProjectInstance, key, getNumber(imageProjectInstance, key) + steps * toOption(key).getStep());
        else if (keyName.equals(ImageEditorSetting.IMAGE_EDITOR_KEY_IMAGE))
            imageEditorManager.cycleImage(steps);
    }

    void act(ImageProjectInstance imageProjectInstance, String key) {

        if (imageProjectInstance == null) {
            imageEditorManager.setStatusMessage(ImageEditorSetting.IMAGE_EDITOR_MESSAGE_NO_IMAGE);
            return;
        }

        switch (CharacterViewUtility.getKeyName(key)) {
            case ImageEditorSetting.IMAGE_EDITOR_KEY_MAP_GENERATE ->
                    imageEditorMapBranch.generate(imageProjectInstance);
            case ImageEditorSetting.IMAGE_EDITOR_KEY_MAP_CLEAR -> imageEditorMapBranch.clear(imageProjectInstance);
            default -> {
            }
        }
    }

    // Values \\

    String getValueText(ImageProjectInstance imageProjectInstance, String key) {

        if (imageProjectInstance == null)
            return "";

        String keyName = CharacterViewUtility.getKeyName(key);

        if (keyName.equals(ImageEditorSetting.IMAGE_EDITOR_KEY_LAYER_NAME))
            return imageProjectInstance.getStack().getLayerName(imageProjectInstance.getStack().getActiveLayer());

        if (isNumberKey(keyName))
            return CharacterViewUtility.formatNumber(getNumber(imageProjectInstance, key));

        return "";
    }

    boolean isValueValid(ImageProjectInstance imageProjectInstance, String key, String text) {

        if (imageProjectInstance == null || text == null)
            return false;

        String keyName = CharacterViewUtility.getKeyName(key);

        if (keyName.equals(ImageEditorSetting.IMAGE_EDITOR_KEY_LAYER_NAME))
            return !text.isBlank();

        return isNumberKey(keyName) && CharacterViewUtility.isNumber(text);
    }

    void setValue(ImageProjectInstance imageProjectInstance, String key, String text) {

        if (!isValueValid(imageProjectInstance, key, text))
            return;

        if (CharacterViewUtility.getKeyName(key).equals(ImageEditorSetting.IMAGE_EDITOR_KEY_LAYER_NAME)) {
            imageEditorLayerBranch.renameLayer(imageProjectInstance, text);
            return;
        }

        write(imageProjectInstance, key, CharacterViewUtility.parseNumber(text));
    }

    private void write(ImageProjectInstance imageProjectInstance, String key, float value) {
        if (CharacterViewUtility.getKeyName(key).equals(ImageEditorSetting.IMAGE_EDITOR_KEY_OPACITY))
            imageEditorLayerBranch.setOpacity(imageProjectInstance, value);
        else
            imageEditorMapBranch.setValue(imageProjectInstance, toOption(key), value);
    }

    private float getNumber(ImageProjectInstance imageProjectInstance, String key) {

        if (CharacterViewUtility.getKeyName(key).equals(ImageEditorSetting.IMAGE_EDITOR_KEY_OPACITY))
            return imageProjectInstance.getStack().getOpacity(imageProjectInstance.getStack().getActiveLayer());

        return toOption(key).get(imageProjectInstance.getMapSettings(imageProjectInstance.getShownMap()));
    }

    // Utility \\

    private boolean isNumberKey(String keyName) {
        return keyName.equals(ImageEditorSetting.IMAGE_EDITOR_KEY_OPACITY)
                || keyName.equals(ImageEditorSetting.IMAGE_EDITOR_KEY_MAP_SETTING);
    }

    private MapGenerateOption toOption(String key) {
        return MapGenerateOption.VALUES[CharacterViewUtility.getKeyIndex(key)];
    }
}
