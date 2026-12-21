package editor.bootstrap.imageeditorpipeline.util;

import application.bootstrap.imagepipeline.ImageSetting;
import application.bootstrap.imagepipeline.util.ImageMap;
import application.bootstrap.imagepipeline.util.MapGenerateOption;
import editor.bootstrap.charactereditorpipeline.CharacterEditorSetting;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterViewRowStruct;
import editor.bootstrap.charactereditorpipeline.util.CharacterViewUtility;
import editor.bootstrap.imageeditorpipeline.ImageEditorSetting;
import engine.root.EngineUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class MapRowUtility extends EngineUtility {

    /*
     * Lays out the Maps tab the one way every editor's maps are listed, as
     * the Tools tab lists its tools above their options: an entry per map
     * the image takes, the one picked selected and those generated marked,
     * then the picked map's settings below, each a slider across its range,
     * a switch across its two ends, and the Generate and Clear buttons that
     * make the map from the image's settings or erase it. The albedo is the
     * image's own layers, so it lists no settings.
     */

    // Rows \\

    public static void addMapItems(
            ObjectArrayList<CharacterViewRowStruct> rows,
            String itemKeyName,
            ImageMap[] maps,
            ImageMap selected,
            long generatedMask) {
        for (int i = 0; i < maps.length; i++) {

            ImageMap map = maps[i];
            boolean generated = (generatedMask & toBit(map)) != 0L;

            rows.add(CharacterViewRowStruct.item(
                    CharacterViewUtility.toKey(itemKeyName, i),
                    generated ? map.getLabel() + ImageEditorSetting.MAPS_GENERATED_SUFFIX : map.getLabel(),
                    map == selected));
        }
    }

    public static void addSettingRows(
            ObjectArrayList<CharacterViewRowStruct> rows,
            ImageMap map,
            float[] settings,
            String settingKeyName,
            String generateKey,
            String clearKey) {

        rows.add(CharacterViewRowStruct.header(map.getLabel() + ImageEditorSetting.MAPS_HEADER_SETTINGS_SUFFIX));

        if (!map.isGenerated()) {
            rows.add(CharacterViewRowStruct.header(ImageEditorSetting.MAPS_HEADER_ALBEDO));
            return;
        }

        for (MapGenerateOption option : map.getOptions()) {

            float value = option.get(settings);

            rows.add(CharacterViewRowStruct.ranged(
                    CharacterViewUtility.toKey(settingKeyName, option.ordinal()),
                    option.getLabel(),
                    formatValue(option, value),
                    value,
                    option.getMin(),
                    option.getMax(),
                    option.getStep()));
        }

        rows.add(CharacterViewRowStruct.action(generateKey, ImageEditorSetting.MAPS_LABEL_GENERATE));
        rows.add(CharacterViewRowStruct.action(clearKey, ImageEditorSetting.MAPS_LABEL_CLEAR));
    }

    // Utility \\

    private static String formatValue(MapGenerateOption option, float value) {

        if (!option.isToggle())
            return String.format(ImageEditorSetting.MAP_GENERATE_VALUE_FORMAT, value);

        return value >= ImageSetting.MAP_GENERATE_TOGGLE_ON
                ? CharacterEditorSetting.CHARACTER_VIEW_YES
                : CharacterEditorSetting.CHARACTER_VIEW_NO;
    }

    public static long toBit(ImageMap map) {
        return 1L << map.ordinal();
    }
}
