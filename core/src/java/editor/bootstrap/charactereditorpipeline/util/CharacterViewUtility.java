package editor.bootstrap.charactereditorpipeline.util;

import java.math.BigDecimal;

import editor.bootstrap.charactereditorpipeline.CharacterEditorSetting;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterEditorColorStruct;
import engine.root.EngineSetting;
import engine.root.EngineUtility;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgElementStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.arpg.ArpgValueStruct;
import it.unimi.dsi.fastutil.objects.Object2ObjectMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class CharacterViewUtility extends EngineUtility {

    /*
     * Stateless helpers the character tools share. Row keys pair a name with
     * an argument — an index, or a bone, slot or node name — so one panel
     * button names exactly what it edits. Every number a tool writes is
     * rounded to a fixed precision first, so files never fill with float
     * noise, and reads and writes the x, y and z of a vector whether it is
     * stored as an { x, y, z } object or a three-value array. Enum names read
     * back from a file being edited fall back rather than fail, so a value
     * typed wrong elsewhere never takes a tool down. A race's equipment
     * anchors sit inside its boxes, and the tools number them as one list,
     * box by box, which the anchor helpers read and edit.
     */

    // Keys \\

    public static String toKey(String name, int index) {
        return name + CharacterEditorSetting.CHARACTER_VIEW_KEY_SEPARATOR + index;
    }

    public static String toKey(String name, String argument) {
        return name + CharacterEditorSetting.CHARACTER_VIEW_KEY_SEPARATOR + argument;
    }

    public static String getKeyName(String key) {

        int separator = key.indexOf(CharacterEditorSetting.CHARACTER_VIEW_KEY_SEPARATOR);

        return separator == EngineSetting.INDEX_NOT_FOUND ? key : key.substring(0, separator);
    }

    public static String getKeyArgument(String key) {

        int separator = key.indexOf(CharacterEditorSetting.CHARACTER_VIEW_KEY_SEPARATOR);

        return separator == EngineSetting.INDEX_NOT_FOUND
                ? ""
                : key.substring(separator + CharacterEditorSetting.CHARACTER_VIEW_KEY_SEPARATOR.length());
    }

    public static int getKeyIndex(String key) {

        String argument = getKeyArgument(key);

        try {
            return argument.isEmpty() ? EngineSetting.INDEX_NOT_FOUND : Integer.parseInt(argument);
        } catch (NumberFormatException e) {
            return EngineSetting.INDEX_NOT_FOUND;
        }
    }

    // Numbers \\

    public static String toResourceLabel(String resourceName) {

        String name =
                resourceName.substring(
                resourceName.lastIndexOf(CharacterEditorSetting.CHARACTER_VIEW_RESOURCE_SEPARATOR) + 1);
        StringBuilder stringBuilder =
                new StringBuilder(name.length() + CharacterEditorSetting.CHARACTER_VIEW_LABEL_SLACK);

        for (int i = 0; i < name.length(); i++) {

            char c = name.charAt(i);
            boolean wordStart = i > 0 && Character.isUpperCase(c)
                    && (Character.isLowerCase(name.charAt(i - 1))
                    || i + 1 < name.length() && Character.isLowerCase(name.charAt(i + 1)));

            if (wordStart)
                stringBuilder.append(CharacterEditorSetting.CHARACTER_VIEW_WORD_SEPARATOR);

            stringBuilder.append(c);
        }

        return stringBuilder.toString();
    }

    public static float round(float value) {

        float scale = CharacterEditorSetting.CHARACTER_VIEW_DECIMAL_SCALE;

        return Math.signum(value) * Math.round(Math.abs(value) * scale) / scale;
    }

    public static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }

    public static String formatNumber(float value) {

        float rounded = round(value);

        if (rounded == 0f)
            return CharacterEditorSetting.CHARACTER_VIEW_ZERO_TEXT;

        return new BigDecimal(Float.toString(rounded)).stripTrailingZeros().toPlainString();
    }

    public static float parseNumber(String text) {
        try {
            float value = Float.parseFloat(text.trim());
            return Float.isFinite(value) ? value : Float.NaN;
        } catch (NumberFormatException e) {
            return Float.NaN;
        }
    }

    public static boolean isNumber(String text) {
        return !Float.isNaN(parseNumber(text));
    }

    // Enums \\

    public static <E extends Enum<E>> E toEnumOrDefault(String name, Class<E> enumClass, E fallback) {

        if (name == null)
            return fallback;

        for (E constant : enumClass.getEnumConstants())
            if (constant.name().equalsIgnoreCase(name))
                return constant;

        return fallback;
    }

    // Trees \\

    public static ArpgObjectStruct requireObject(ArpgObjectStruct arpg, String key) {

        if (!ArpgUtility.hasObject(arpg, key))
            arpg.add(key, new ArpgObjectStruct());

        return arpg.getAsObject(key);
    }

    public static ArpgArrayStruct requireArray(ArpgObjectStruct arpg, String key) {

        if (!ArpgUtility.hasArray(arpg, key))
            arpg.add(key, new ArpgArrayStruct());

        return arpg.getAsArray(key);
    }

    public static ArpgObjectStruct findObject(ArpgObjectStruct arpg, String key) {
        return arpg != null && ArpgUtility.hasObject(arpg, key) ? arpg.getAsObject(key) : null;
    }

    // Colors \\

    public static CharacterEditorColorStruct findEditorColor(String keyName) {

        if (!keyName.startsWith(CharacterEditorSetting.CHARACTER_EDITOR_KEY_COLOR_PREFIX))
            return null;

        for (String suffix : CharacterEditorSetting.CHARACTER_EDITOR_COLOR_KEY_SUFFIXES)
            if (keyName.endsWith(suffix)
                    && keyName.length() > CharacterEditorSetting.CHARACTER_EDITOR_KEY_COLOR_PREFIX.length()
                    + suffix.length())
                return new CharacterEditorColorStruct(keyName.substring(
                        CharacterEditorSetting.CHARACTER_EDITOR_KEY_COLOR_PREFIX.length(),
                        keyName.length() - suffix.length()));

        return null;
    }

    // Equipment Anchors \\

    public static int countBoxAnchors(ArpgArrayStruct boxesArpg, int boxIndex) {

        ArpgObjectStruct boxArpg = boxesArpg.get(boxIndex).getAsObject();

        return ArpgUtility.hasArray(boxArpg, CharacterEditorSetting.CHARACTER_EDITOR_FIELD_ANCHORS)
                ? boxArpg.getAsArray(CharacterEditorSetting.CHARACTER_EDITOR_FIELD_ANCHORS).size()
                : 0;
    }

    public static int countAnchorsBefore(ArpgArrayStruct boxesArpg, int boxIndex) {

        int count = 0;

        for (int i = 0; i < boxIndex; i++)
            count += countBoxAnchors(boxesArpg, i);

        return count;
    }

    public static int countAnchors(ArpgArrayStruct boxesArpg) {
        return boxesArpg != null ? countAnchorsBefore(boxesArpg, boxesArpg.size()) : 0;
    }

    public static int findAnchorBox(ArpgArrayStruct boxesArpg, int anchorIndex) {

        int remaining = anchorIndex;

        for (int i = 0; boxesArpg != null && i < boxesArpg.size(); i++) {

            int boxAnchors = countBoxAnchors(boxesArpg, i);

            if (remaining < boxAnchors)
                return i;

            remaining -= boxAnchors;
        }

        return EngineSetting.INDEX_NOT_FOUND;
    }

    public static ArpgObjectStruct findAnchor(ArpgArrayStruct boxesArpg, int anchorIndex) {

        int boxIndex = findAnchorBox(boxesArpg, anchorIndex);

        if (boxIndex == EngineSetting.INDEX_NOT_FOUND)
            return null;

        return boxesArpg.get(boxIndex).getAsObject()
                .getAsArray(CharacterEditorSetting.CHARACTER_EDITOR_FIELD_ANCHORS)
                .get(anchorIndex - countAnchorsBefore(boxesArpg, boxIndex))
                .getAsObject();
    }

    public static ArpgObjectStruct removeAnchor(ArpgArrayStruct boxesArpg, int anchorIndex) {

        int boxIndex = findAnchorBox(boxesArpg, anchorIndex);
        ArpgObjectStruct anchorArpg = findAnchor(boxesArpg, anchorIndex);

        boxesArpg.get(boxIndex).getAsObject().getAsArray(CharacterEditorSetting.CHARACTER_EDITOR_FIELD_ANCHORS)
                .remove(anchorIndex - countAnchorsBefore(boxesArpg, boxIndex));

        return anchorArpg;
    }

    public static void replaceObject(ArpgObjectStruct targetArpg, ArpgObjectStruct sourceArpg) {

        ObjectArrayList<String> keys = new ObjectArrayList<>(targetArpg.keySet());

        for (int i = 0; i < keys.size(); i++)
            targetArpg.remove(keys.get(i));

        for (Object2ObjectMap.Entry<String, ArpgElementStruct> entry : sourceArpg.entrySet())
            targetArpg.add(entry.getKey(), entry.getValue().deepCopy());
    }

    // Vectors \\

    public static ArpgObjectStruct toVector(float x, float y, float z) {

        ArpgObjectStruct vector = new ArpgObjectStruct();

        vector.addProperty(CharacterEditorSetting.CHARACTER_VIEW_AXIS_NAMES[0], round(x));
        vector.addProperty(CharacterEditorSetting.CHARACTER_VIEW_AXIS_NAMES[1], round(y));
        vector.addProperty(CharacterEditorSetting.CHARACTER_VIEW_AXIS_NAMES[EngineSetting.AXIS_Z], round(z));

        return vector;
    }

    public static float getComponent(ArpgObjectStruct arpg, String key, int axis, float defaultValue) {

        if (arpg == null)
            return defaultValue;

        if (ArpgUtility.hasArray(arpg, key)) {

            ArpgArrayStruct vector = arpg.getAsArray(key);
            return axis < vector.size() ? vector.get(axis).getAsFloat() : defaultValue;
        }

        if (ArpgUtility.hasObject(arpg, key))
            return ArpgUtility.getFloat(
                    arpg.getAsObject(key),
                    CharacterEditorSetting.CHARACTER_VIEW_AXIS_NAMES[axis],
                    defaultValue);

        return defaultValue;
    }

    public static void setArrayComponent(
            ArpgObjectStruct arpg,
            String key,
            int axis,
            float value,
            float defaultValue) {

        ArpgArrayStruct vector = ArpgUtility.hasArray(arpg, key) ? arpg.getAsArray(key) : new ArpgArrayStruct();

        while (vector.size() < CharacterEditorSetting.CHARACTER_VIEW_AXIS_NAMES.length)
            vector.add(defaultValue);

        vector.set(axis, new ArpgValueStruct(round(value)));
        arpg.add(key, vector);
    }

    public static void setObjectComponent(
            ArpgObjectStruct arpg,
            String key,
            int axis,
            float value,
            float defaultValue) {

        ArpgObjectStruct vector = ArpgUtility.hasObject(arpg, key) ? arpg.getAsObject(key) : new ArpgObjectStruct();

        for (String axisName : CharacterEditorSetting.CHARACTER_VIEW_AXIS_NAMES)
            if (!vector.has(axisName))
                vector.addProperty(axisName, defaultValue);

        vector.addProperty(CharacterEditorSetting.CHARACTER_VIEW_AXIS_NAMES[axis], round(value));
        arpg.add(key, vector);
    }

    public static ArpgArrayStruct toArray(float x, float y, float z) {

        ArpgArrayStruct vector = new ArpgArrayStruct();

        vector.add(round(x));
        vector.add(round(y));
        vector.add(round(z));

        return vector;
    }
}
