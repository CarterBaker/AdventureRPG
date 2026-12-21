package application.bootstrap.shaderpipeline.uniforms;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;

import application.bootstrap.shaderpipeline.ShaderSetting;
import engine.root.EngineUtility;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;

public class ShaderSettingUtility extends EngineUtility {

    /*
     * The one bridge from the Setting classes into shader-side assets. Shaders name a setting with an ENGINE_ token
     * and UBO descriptors name one as an array count; both resolve by field name through the index this builds once
     * over every class in SHADER_TOKEN_SETTING_CLASSES, which ShaderManager keeps, so each value shared between Java
     * and GLSL is written once. A name two classes hold, an unknown name and a value GLSL cannot hold fail loudly.
     */

    // Index \\

    public static Object2ObjectOpenHashMap<String, Object> indexSettings() {

        Object2ObjectOpenHashMap<String, Object> settingName2SettingValue = new Object2ObjectOpenHashMap<>();

        for (Class<?> settingClass : ShaderSetting.SHADER_TOKEN_SETTING_CLASSES)
            for (Field field : settingClass.getFields()) {

                if (!Modifier.isStatic(field.getModifiers()))
                    continue;

                if (settingName2SettingValue.put(field.getName(), readSetting(field)) != null)
                    throwException("Setting held by two shader token Setting classes: " + field.getName());
            }

        return settingName2SettingValue;
    }

    private static Object readSetting(Field field) {
        try {
            return field.get(null);
        } catch (IllegalAccessException exception) {
            return throwException("Setting could not be read for shader assets: " + field.getName(), exception);
        }
    }

    // Resolution \\

    public static int resolveInt(
            Object2ObjectOpenHashMap<String,
            Object> settingName2SettingValue,
            String settingName) {

        Object value = resolveValue(settingName2SettingValue, settingName);

        if (!(value instanceof Integer integer))
            return throwException("Setting is not an int: " + settingName);

        return integer;
    }

    public static String resolveLiteral(
            Object2ObjectOpenHashMap<String, Object> settingName2SettingValue,
            String settingName) {

        Object value = resolveValue(settingName2SettingValue, settingName);

        if (value instanceof Integer || value instanceof Short || value instanceof Byte || value instanceof Boolean)
            return value.toString();

        if (value instanceof Float floatValue && Float.isFinite(floatValue))
            return Float.toString(floatValue);

        if (value instanceof Double doubleValue && Double.isFinite(doubleValue))
            return Float.toString(doubleValue.floatValue());

        return throwException("Setting has no GLSL literal form: " + settingName);
    }

    private static Object resolveValue(
            Object2ObjectOpenHashMap<String, Object> settingName2SettingValue,
            String settingName) {

        Object value = settingName2SettingValue.get(settingName);

        if (value == null)
            return throwException("Unknown setting referenced by a shader asset: " + settingName);

        return value;
    }
}
